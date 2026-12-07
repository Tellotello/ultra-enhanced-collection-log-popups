package com.clogpopupultra;

import com.clogpopupultra.model.PopupModel;
import com.clogpopupultra.render.BannerDesign;
import com.clogpopupultra.render.CardDesign;
import com.clogpopupultra.render.ClassicShowcaseDesign;
import com.clogpopupultra.render.Confetti;
import com.clogpopupultra.render.Hotspot;
import com.clogpopupultra.render.MinimalDesigns;
import com.clogpopupultra.render.NativeDesign;
import com.clogpopupultra.render.PopupDesign;
import com.clogpopupultra.render.Scene;
import com.clogpopupultra.render.ShowcaseDesign;
import com.clogpopupultra.render.Style;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Singleton;
import javax.swing.SwingUtilities;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.Point;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.input.MouseAdapter;
import net.runelite.client.input.MouseListener;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayPriority;
import net.runelite.client.ui.overlay.components.TooltipComponent;

/**
 * Draws the popups, one at a time from a queue. The overlay covers the whole game view but adds no menu entries. The
 * only input it takes is a left click on the popup itself, which closes it (see {@link #getMouse()}); every other click
 * goes through to the game. It also reads the mouse position to pause previews and show hover details.
 * <p>
 * Nothing is drawn and nothing is computed when no popup is queued.
 */
@lombok.extern.slf4j.Slf4j
@Singleton
public class PopupOverlay extends Overlay
{
	private static final double CLOSE_SECONDS = 0.6;
	/** Time for item sprites to load before a popup is painted. */
	private static final long SETTLE_MILLIS = 0;
	private static final int MAX_QUEUE = 20;

	private final Client client;
	private final ClogPopupUltraConfig config;
	private final SoundPlayer sounds;
	private final boolean developerMode;

	private final Deque<Pending> queue = new ArrayDeque<>();
	private Scene scene;
	private int sceneCanvasW;
	private int sceneCanvasH;
	private double elapsed;
	/** Time on screen that counts towards closing; stops while hovered. */
	private double shown;
	private double closing;
	private long lastNanos;
	private boolean hovered;
	private Rectangle cardOnScreen;
	private boolean dirty;
	private final TooltipComponent tooltip = new TooltipComponent();
	/** Popup opacity while the right-click menu is open over it. */
	private static final float MENU_FADE = 0.15f;
	// Hover details wait this long, so a mouse already over the popup stays out of screenshots taken as it opens.
	static final double HOVER_DELAY = 2.0;
	// Other plugins (RuneLite's Screenshot plugin, Dink) take their screenshot once the game's own popup has opened,
	// which can be 3 seconds after ours: hover details wait for that moment and this long after it.
	static final long GAME_POPUP_QUIET_MILLIS = 1_000;
	// With the game's popup turned on, hover details wait for it this long at most.
	static final double GAME_POPUP_WAIT = 6.0;
	/** Last time the game's own popup was opening; its opening animation runs a script every client cycle. */
	private long gamePopupMillis;
	// Damage taken this long before a popup opens, or any time while it shows, puts it aside, if something is still
	// attacking the player then. Raid slots never step aside: the raid is over when they come.
	private static final long DAMAGE_LOOKBACK_MILLIS = 5_000;
	/** Any damage to the player. */
	private long lastDamageMillis;
	/** Damage while a popup shows, with something attacking the player. */
	private long lastFightHitMillis;
	/** This popup opened in a fight: hit just before, and still under attack. */
	private boolean hitBeforeOpen;
	private boolean fadesWhenHit;
	private long sceneStartMillis;
	private volatile boolean clearRequested;
	/** Where a click closes the popup, in canvas pixels; null when nothing can be closed. Read on the AWT thread. */
	private volatile Rectangle clickArea;
	private volatile boolean closeRequested;
	/** A press on the popup was taken; its release and click are taken too. AWT thread only. */
	private boolean swallowing;

	/** Closes the popup on a left click on it, and keeps that click from the game. Registered by the plugin. */
	@Getter
	private final MouseListener mouse = new MouseAdapter()
	{
		@Override
		public MouseEvent mousePressed(MouseEvent e)
		{
			swallowing = SwingUtilities.isLeftMouseButton(e) && overPopup();
			if (swallowing)
			{
				closeRequested = true;
				e.consume();
			}
			return e;
		}

		@Override
		public MouseEvent mouseReleased(MouseEvent e)
		{
			if (swallowing && SwingUtilities.isLeftMouseButton(e))
			{
				e.consume();
			}
			return e;
		}

		@Override
		public MouseEvent mouseClicked(MouseEvent e)
		{
			if (swallowing && SwingUtilities.isLeftMouseButton(e))
			{
				e.consume();
			}
			return e;
		}
	};

	private static final class Pending
	{
		final PopupModel model;
		final long at;

		Pending(PopupModel model, long at)
		{
			this.model = model;
			this.at = at;
		}
	}

	@Inject
	PopupOverlay(Client client, ClogPopupUltraConfig config, SoundPlayer sounds,
		@Named("developerMode") boolean developerMode)
	{
		this.developerMode = developerMode;
		this.client = client;
		this.config = config;
		this.sounds = sounds;
		setPosition(OverlayPosition.DYNAMIC);
		// Above every other overlay (infoboxes, boosts, panels). This layer also covers the right-click menu, so the
		// popup fades right down while a menu is open over it; its own tooltips are drawn here too.
		setLayer(OverlayLayer.ALWAYS_ON_TOP);
		setPriority(OverlayPriority.HIGHEST);
		setMovable(false);
		setResettable(false);
	}

	public void enqueue(PopupModel m)
	{
		if (clearRequested)
		{
			// A clear asked for before this enqueue (preview replacing a popup): apply it first.
			clearRequested = false;
			queue.clear();
			scene = null;
		}
		if (queue.size() < MAX_QUEUE)
		{
			queue.addLast(new Pending(m, System.currentTimeMillis()));
		}
	}

	public boolean isActive()
	{
		return !clearRequested && (scene != null || !queue.isEmpty());
	}

	/** Whether a popup is on screen right now (not just queued). */
	public boolean isShowing()
	{
		return !clearRequested && scene != null;
	}

	/**
	 * Drops everything queued and on screen. Safe from any thread: the work is done at the start of the next frame on
	 * the client thread, so a popup is never cleared while it is being drawn (plugin stop runs on the Swing thread).
	 */
	public void clear()
	{
		clearRequested = true;
	}

	/**
	 * Draws a throwaway popup off screen, so the drawing code is compiled before the first real drop instead of
	 * stuttering the game the first time. Call from a background thread; touches no game state.
	 */
	public static void warmUp()
	{
		final Style style = Style.builder()
			.bold(FontManager.getRunescapeBoldFont())
			.plain(FontManager.getRunescapeFont())
			.small(FontManager.getRunescapeSmallFont())
			.smoothIcons(true)
			.backgroundOpacity(100)
			.build();
		final java.awt.image.BufferedImage icon = new java.awt.image.BufferedImage(36, 32, java.awt.image.BufferedImage.TYPE_INT_ARGB);
		final PopupModel m = PopupModel.builder().itemId(1).itemName("Warm up").icon(icon).tier(RarityTier.PET)
			.pageName("Warm up").tabName("Other").pageObtained(1).pageTotal(2)
			.pageSlots(java.util.Arrays.asList(new PopupModel.PageSlot(1, "a", true, icon, 0.01),
				new PopupModel.PageSlot(2, "b", false, icon, 0.01)))
			.killCount(10).killCountLabel("Warm up kills").dropChance(0.01).value(1000).logObtained(1).logTotal(2)
			.timestampMillis(System.currentTimeMillis()).build();
		final java.awt.image.BufferedImage canvas = new java.awt.image.BufferedImage(640, 400, java.awt.image.BufferedImage.TYPE_INT_ARGB);
		for (PopupDesign d : new PopupDesign[]{new NativeDesign(), new ShowcaseDesign(), new ClassicShowcaseDesign(), new CardDesign(), new BannerDesign(), new MinimalDesigns.Plaque()})
		{
			for (boolean instant : new boolean[]{true, false})
			{
				final Scene s = new Scene(d, m, style, 0.75f, 1f, instant);
				for (double t : new double[]{0, 0.3, 1.0, 2.0})
				{
					final Graphics2D g = canvas.createGraphics();
					s.draw(g, 0, 0, t, 0);
					Confetti.paint(g, 640, 400, m.getTier(), true, t, 1f);
					g.dispose();
				}
			}
		}
	}

	public void markDirty()
	{
		dirty = true;
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		if (!developerMode)
		{
			return renderPopup(g);
		}
		// Developer mode: report any popup frame slow enough to show as a stutter.
		final long start = System.nanoTime();
		final Dimension d = renderPopup(g);
		final long ms = (System.nanoTime() - start) / 1_000_000;
		if (ms >= 30 && scene != null)
		{
			log.debug("[clog] slow popup frame: {} ms at t={}s ({})", ms, String.format("%.2f", elapsed), scene.getModel().getItemName());
		}
		return d;
	}

	private Dimension renderPopup(Graphics2D g)
	{
		if (clearRequested)
		{
			clearRequested = false;
			queue.clear();
			scene = null;
			hovered = false;
		}
		if (scene == null && queue.isEmpty())
		{
			clickArea = null;
			closeRequested = false;
			lastNanos = 0;
			return null;
		}
		final long now = System.nanoTime();
		final double dt = lastNanos == 0 ? 0 : Math.min(0.1, (now - lastNanos) / 1e9);
		lastNanos = now;

		final int cw = client.getCanvasWidth();
		final int ch = client.getCanvasHeight();
		final Rectangle area = popupArea(cw, ch);
		if (scene == null)
		{
			final Pending p = queue.peekFirst();
			if (System.currentTimeMillis() - p.at < SETTLE_MILLIS)
			{
				return null;
			}
			queue.removeFirst();
			scene = build(p.model, area.width, area.height);
			sceneStartMillis = System.currentTimeMillis();
			fadesWhenHit = fadesWhenHit(p.model);
			hitBeforeOpen = fadesWhenHit && lastDamageMillis > 0
				&& sceneStartMillis - lastDamageMillis <= DAMAGE_LOOKBACK_MILLIS && Combat.underAttack(client);
			log.debug("[clog] popup on screen: {} (tick {})", p.model.getItemName(), client.getTickCount());
			elapsed = 0;
			shown = 0;
			closing = 0;
			sounds.play(p.model.getTier());
		}
		else if (dirty || area.width != sceneCanvasW || area.height != sceneCanvasH)
		{
			scene = build(scene.getModel(), area.width, area.height);
		}
		dirty = false;

		// Two clocks: the animation always runs (effects, confetti, the floating item never freeze). The time towards
		// closing pauses on hover only for previews, so they can be inspected; real popups always close on time.
		elapsed += dt;
		final boolean pause = hovered && scene.getModel().isPreview() && elapsed > Scene.ENTRY && closing == 0;
		if (!pause)
		{
			if (shown >= config.duration())
			{
				closing += dt / CLOSE_SECONDS;
			}
			shown += dt;
		}
		if (closeRequested)
		{
			// Clicked: fade out now, as if its time were up. A started close also ends a hovered preview's pause.
			closeRequested = false;
			shown = Math.max(shown, config.duration());
			if (closing == 0)
			{
				closing = 1e-6;
			}
		}
		if (closing >= 1)
		{
			scene = null;
			hovered = false;
			clickArea = null;
			return null;
		}

		final PopupModel m = scene.getModel();
		final int x = area.x + (area.width - scene.getWidth()) / 2;
		final int y;
		switch (config.anchor())
		{
			case TOP:
				y = area.y + Math.max(scene.margin() / 3, (int) (area.height * 0.05));
				break;
			case BOTTOM:
				y = area.y + area.height - scene.getHeight() - (int) (area.height * 0.08);
				break;
			default:
				y = area.y + (area.height - scene.getHeight()) / 2;
		}
		cardOnScreen = new Rectangle(x, y, scene.getWidth(), scene.getHeight());
		// Hit while it shows (or just before): it fades right down and every click goes to the game, for the rest of its time.
		final boolean aside = config.fadeOnDamage() && fadesWhenHit
			&& (hitBeforeOpen || lastFightHitMillis >= sceneStartMillis);
		// Not while it is still opening, so a click already on its way to the game doesn't close it by accident.
		clickArea = !aside && elapsed >= Scene.ENTRY && closing == 0 ? cardOnScreen : null;

		// Any open right-click menu stays readable: the whole show (dim, card, confetti) fades right down.
		final boolean menuOpen = client.isMenuOpen() || aside;
		final float opacity = aside || menuOverlaps() ? MENU_FADE : 1f;
		final float life = (float) (Math.min(1, elapsed / 0.4) * (1 - closing));
		if (config.effects() > 0 && config.cinematicFrom().includes(m.getTier()) && !menuOpen)
		{
			cinematic(g, cw, ch, life);
		}
		scene.draw(g, x, y, elapsed, closing, opacity);
		if (config.effects() > 0 && config.confetti() && (m.isPageComplete() || m.isPet()) && Confetti.isActive(elapsed))
		{
			Confetti.paint(g, cw, ch, m.getTier(), m.isPet(), elapsed, (1f - (float) closing) * (menuOpen ? MENU_FADE : 1f));
		}
		hover(g, opacity);
		return null;
	}

	/** Lightly dims the game and fades the top and bottom edges darker, like a cutscene vignette. */
	private void cinematic(Graphics2D g, int w, int h, float life)
	{
		final float ease = 1 - (float) Math.pow(1 - life, 3);
		g.setColor(new Color(0, 0, 0, Math.round(55 * ease)));
		g.fillRect(0, 0, w, h);
		final int band = Math.round(h * 0.16f);
		final Color edge = new Color(0, 0, 0, Math.round(120 * ease));
		final Color clear = new Color(0, 0, 0, 0);
		g.setPaint(new GradientPaint(0, 0, edge, 0, band, clear));
		g.fillRect(0, 0, w, band);
		g.setPaint(new GradientPaint(0, h - band, clear, 0, h, edge));
		g.fillRect(0, h - band, w, band);
		g.setPaint(null);
	}

	/** A left click here would close the popup: one is fully open, the setting is on and no menu is open. */
	private boolean overPopup()
	{
		final Rectangle area = clickArea;
		if (area == null || !config.clickToClose() || client.isMenuOpen())
		{
			return false;
		}
		final Point p = client.getMouseCanvasPosition();
		return p != null && area.contains(p.getX(), p.getY());
	}

	/** Whether the game's right-click menu is open over the popup. */
	private boolean menuOverlaps()
	{
		if (!client.isMenuOpen() || cardOnScreen == null)
		{
			return false;
		}
		final net.runelite.api.Menu menu = client.getMenu();
		return cardOnScreen.intersects(menu.getMenuX(), menu.getMenuY(), menu.getMenuWidth(), menu.getMenuHeight());
	}

	private void hover(Graphics2D g, float opacity)
	{
		final Point mouse = client.getMouseCanvasPosition();
		hovered = mouse != null && cardOnScreen != null && cardOnScreen.contains(mouse.getX(), mouse.getY());
		if (!hovered || !config.hoverDetails() || opacity < 1f || !detailsReady(elapsed, System.currentTimeMillis(),
			sceneStartMillis, gamePopupMillis, !scene.getModel().isPreview() && gamePopupOn()))
		{
			return;
		}
		final double s = scene.getScale();
		final double bx = (mouse.getX() - cardOnScreen.x) / s;
		final double by = (mouse.getY() - cardOnScreen.y) / s;
		for (Hotspot h : scene.hotspots())
		{
			final Rectangle r = h.getBounds();
			if (r.contains(bx, by))
			{
				final List<String> lines = h.getText().apply((bx - r.x) / Math.max(1, r.width));
				if (lines != null && !lines.isEmpty())
				{
					// Drawn here rather than through the tooltip manager, whose layer is below this one.
					tooltip.setText(String.join("</br>", lines));
					tooltip.setPosition(new java.awt.Point(mouse.getX() + 14, mouse.getY() + 18));
					tooltip.render(g);
				}
				return;
			}
		}
	}

	/**
	 * Whether hover details may show yet: not while screenshots of the new slot may still be taken. That is the first
	 * 2 seconds, and while the game's own popup is opening or has just opened. With the game's popup turned on, details
	 * also wait for it to open for this slot (a few seconds at most).
	 */
	static boolean detailsReady(double elapsed, long now, long sceneStart, long gamePopup, boolean waitForGamePopup)
	{
		if (elapsed < HOVER_DELAY || now - gamePopup < GAME_POPUP_QUIET_MILLIS)
		{
			return false;
		}
		return !waitForGamePopup || gamePopup >= sceneStart || elapsed >= GAME_POPUP_WAIT;
	}

	/** Whether the game setting shows its own popup for new slots (bit 1 is the chat line, bit 2 the popup). */
	private boolean gamePopupOn()
	{
		return (client.getVarbitValue(VarbitID.OPTION_COLLECTION_NEW_ITEM) & 2) != 0;
	}

	/** The game's own popup (any, not just the collection log's) is opening: hover details wait until it has opened. */
	public void onGamePopupOpening()
	{
		gamePopupMillis = System.currentTimeMillis();
	}

	/**
	 * The local player took damage. In a fight (something attacking them), the popup on screen steps aside; a popup
	 * opening within a few seconds does too if the fight is still on then.
	 */
	public void onDamage(boolean inFight)
	{
		lastDamageMillis = System.currentTimeMillis();
		if (inFight)
		{
			lastFightHitMillis = lastDamageMillis;
		}
	}

	/** Raid slots never step aside: they come when the raid is won (or at its reward chest), when nothing can hurt. */
	static boolean fadesWhenHit(PopupModel m)
	{
		return m.getTabName() == null || !"Raids".equalsIgnoreCase(m.getTabName().trim());
	}

	/**
	 * Where the popup goes: the whole window in resizable mode, the game view in fixed mode, so it stays off the inventory,
	 * prayer and tabs there.
	 */
	private Rectangle popupArea(int cw, int ch)
	{
		if (client.isResized() || client.getViewportWidth() <= 0 || client.getViewportHeight() <= 0)
		{
			return new Rectangle(0, 0, cw, ch);
		}
		return new Rectangle(client.getViewportXOffset(), client.getViewportYOffset(), client.getViewportWidth(),
			client.getViewportHeight());
	}

	private Scene build(PopupModel m, int cw, int ch)
	{
		sceneCanvasW = cw;
		sceneCanvasH = ch;
		final PopupDesign design = design(config.design());
		final float fit = Math.min(cw / (float) design.width(m), ch / (float) design.height(m));
		// No cap beyond the game window itself (a little margin so the frame and glow stay on screen).
		float scale = config.fillScreen() ? fit * 0.96f : Math.min(config.scale() / 100f, fit * 0.96f);
		scale = Math.max(0.2f, scale);
		final Style style = Style.builder()
			.bold(FontManager.getRunescapeBoldFont())
			.plain(FontManager.getRunescapeFont())
			.small(FontManager.getRunescapeSmallFont())
			.smoothIcons(config.smoothIcons())
			.backgroundOpacity(config.backgroundOpacity())
			.build();
		return new Scene(design, m, style, scale, config.effects() / 100f, !config.animateReveal());
	}

	static PopupDesign design(ClogPopupUltraConfig.Design d)
	{
		switch (d)
		{
			case SHOWCASE:
				return new ShowcaseDesign();
			case CLASSIC_SHOWCASE:
				return new ClassicShowcaseDesign();
			case CARD:
				return new CardDesign();
			case BANNER:
				return new BannerDesign();
			case PLAQUE:
				return new MinimalDesigns.Plaque();
			default:
				return new NativeDesign();
		}
	}

}
