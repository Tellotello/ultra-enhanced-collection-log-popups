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
import com.clogpopupultra.render.TierColors;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Singleton;
import javax.swing.SwingUtilities;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Point;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.input.MouseAdapter;
import net.runelite.client.input.MouseListener;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.plugins.screenshot.ScreenshotConfig;
import net.runelite.client.plugins.screenshot.ScreenshotPlugin;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayPriority;
import net.runelite.client.ui.overlay.components.TooltipComponent;
import net.runelite.client.util.ImageCapture;

/**
 * Draws the popups, one at a time from a queue. The only input it takes is a left click on the popup itself, which
 * closes it (see {@link #getMouse()}); every other click goes through to the game. It also reads the mouse position to
 * pause previews and show hover details.
 * <p>
 * RuneLite's overlay hotkey (Alt by default) moves and resizes the popup like any other overlay: the bounds given back
 * to RuneLite are the card's. Until it is moved, the Position setting places it. Resizing changes the Scale setting.
 * <p>
 * Nothing is drawn and nothing is computed when no popup is queued.
 */
@lombok.extern.slf4j.Slf4j
@Singleton
public class PopupOverlay extends Overlay
{
	private static final double CLOSE_SECONDS = 0.6;
	private static final double AFTER_PICKER_SECONDS = 1.0;
	private static final long PICKER_FRAME_NANOS = 80_000_000L;
	private static final long PICKER_IDLE_NANOS = 200_000_000L;
	/** Time for item sprites to load before a popup is painted. */
	private static final long SETTLE_MILLIS = 0;
	private static final int MAX_QUEUE = 20;

	private final Client client;
	private final ClogPopupUltraConfig config;
	private final SoundPlayer sounds;
	private final OverlayManager overlayManager;
	private final ConfigManager configManager;
	private final PluginManager pluginManager;
	private final ImageCapture imageCapture;
	private final boolean developerMode;

	private final Deque<Pending> queue = new ArrayDeque<>();
	private Scene scene;
	private int sceneCanvasW;
	private int sceneCanvasH;
	/** The largest scale that fits the game view in this design. */
	private float maxScale;
	private double elapsed;
	/** Time on screen that counts towards closing; stops while hovered. */
	private double shown;
	private double closing;
	private long lastNanos;
	private boolean hovered;
	private Rectangle cardOnScreen;
	private volatile boolean dirty;
	/** Only colour samples use the picker's temporary value. A real unlock always takes priority. */
	private PopupModel colorSample;
	private AtomicReference<Color> liveColor;
	private long lastRecolor;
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
	// The screenshot is taken on the frame after the game's popup has opened, usually 2 seconds after the drop (its
	// opening alone takes 1.4). From this long after it, a click may close ours; it never waits longer than the limit.
	static final long CLICK_QUIET_MILLIS = 250;
	static final double CLICK_WAIT = 3.0;
	/** Last time the game's own popup was opening; its opening animation runs a script every client cycle. */
	private long gamePopupMillis;
	/** When this popup was queued, and whether the game's own popup for the same slot may still have to open. */
	private long queuedMillis;
	private boolean gamePopupToCome;
	/** Belongs to the queued unlock, so rebuilding the scene on a resize never takes a second shot. */
	private boolean screenshotPending;
	/** Whether something was attacking the player, and the game tick it was looked up in. */
	private boolean inFight;
	private int inFightTick = -1;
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
	/** After the last drag of the popup or its edges, it counts as being moved for this long. */
	private static final long MOVE_MILLIS = 1_000;
	/** The last position and size RuneLite set while dragging, and when they last changed. */
	private java.awt.Point lastLocation;
	private Dimension lastSize;
	private long movedMillis;
	/** The card's size and scale when its edge was grabbed; null when it isn't being resized. */
	private Dimension resizeFrom;
	private float resizeFromScale;
	/** Scale in percent while it is being resized. */
	private int resizePercent;
	/** The mouse moved with no button held, so a resize is over. Set on the AWT thread. */
	private volatile boolean resizeOver;

	/**
	 * Closes the popup on a left click on it, and keeps that click from the game. Registered by the plugin. Clicks with
	 * the overlay hotkey held never get here: RuneLite takes them to move the popup.
	 */
	@Getter
	private final MouseListener mouse = new MouseAdapter()
	{
		@Override
		public MouseEvent mouseMoved(MouseEvent e)
		{
			resizeOver = true;
			return e;
		}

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
		/** It waited for the Chambers chest, so the game's own popup has been and gone. */
		final boolean held;

		Pending(PopupModel model, long at, boolean held)
		{
			this.model = model;
			this.at = at;
			this.held = held;
		}
	}

	@Inject
	PopupOverlay(Client client, ClogPopupUltraConfig config, SoundPlayer sounds, OverlayManager overlayManager,
		ConfigManager configManager, PluginManager pluginManager, ImageCapture imageCapture,
		@Named("developerMode") boolean developerMode)
	{
		this.developerMode = developerMode;
		this.client = client;
		this.config = config;
		this.sounds = sounds;
		this.overlayManager = overlayManager;
		this.configManager = configManager;
		this.pluginManager = pluginManager;
		this.imageCapture = imageCapture;
		// Movable anywhere, but not into the corners where RuneLite stacks its panels.
		setPosition(OverlayPosition.DETACHED);
		// Above every other overlay (infoboxes, boosts, panels). This layer also covers the right-click menu, so the
		// popup fades right down while a menu is open over it; its own tooltips are drawn here too.
		setLayer(OverlayLayer.ALWAYS_ON_TOP);
		setPriority(OverlayPriority.HIGHEST);
		setResizable(true);
	}

	/** RuneLite saves the popup's position under this name: never change it. */
	@Override
	public String getName()
	{
		return "UltraCollectionLogPopup";
	}

	/** Back to where the Position setting puts it. */
	public void resetPosition()
	{
		if (getPreferredLocation() != null)
		{
			overlayManager.resetOverlay(this);
		}
	}

	public void enqueue(PopupModel m)
	{
		enqueue(m, false);
	}

	/** Queues a popup that waited for the Chambers chest. */
	public void enqueueHeld(PopupModel m)
	{
		enqueue(m, true);
	}

	/** A colour change never clears real unlocks, even when one is still waiting in the queue. */
	void previewColor(PopupModel sample, AtomicReference<Color> picker)
	{
		if (!sample.isPreview() || !clearRequested && (scene != null && !scene.getModel().isPreview()
			|| queue.stream().anyMatch(p -> !p.model.isPreview())))
		{
			return;
		}
		clear();
		enqueue(sample);
		colorSample = sample;
		liveColor = picker;
	}

	private void enqueue(PopupModel m, boolean held)
	{
		if (clearRequested || colorSample != null)
		{
			// A real unlock or a manual preview replaces the silent sample immediately.
			clearRequested = false;
			colorSample = null;
			liveColor = null;
			closeRequested = false;
			clickArea = null;
			hovered = false;
			queue.clear();
			scene = null;
		}
		if (queue.size() < MAX_QUEUE)
		{
			queue.addLast(new Pending(m, System.currentTimeMillis(), held));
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
					Confetti.paint(g, 640, 400, s.getColors(), true, t, 1f);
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
			return renderPopup(g, System.nanoTime());
		}
		// Developer mode: report any popup frame slow enough to show as a stutter.
		final long start = System.nanoTime();
		final Dimension d = renderPopup(g, start);
		final long ms = (System.nanoTime() - start) / 1_000_000;
		if (ms >= 30 && scene != null)
		{
			log.debug("[clog] slow popup frame: {} ms at t={}s ({})", ms, String.format("%.2f", elapsed), scene.getModel().getItemName());
		}
		return d;
	}

	Dimension renderPopup(Graphics2D g, long now)
	{
		if (clearRequested)
		{
			clearRequested = false;
			queue.clear();
			scene = null;
			colorSample = null;
			liveColor = null;
			hovered = false;
		}
		final boolean resized = resize();
		if (scene == null && queue.isEmpty())
		{
			clickArea = null;
			closeRequested = false;
			lastNanos = 0;
			return null;
		}
		final double dt = lastNanos == 0 ? 0 : Math.min(0.1, (now - lastNanos) / 1e9);
		lastNanos = now;

		final int cw = client.getCanvasWidth();
		final int ch = client.getCanvasHeight();
		final Rectangle area = popupArea(cw, ch);
		final boolean rebuild = dirty;
		dirty = false;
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
			queuedMillis = p.at;
			gamePopupToCome = !p.held && !p.model.isPreview();
			screenshotPending = p.held && !p.model.isPreview();
			fadesWhenHit = p.model == colorSample || fadesWhenHit(p.model);
			hitBeforeOpen = fadesWhenHit && lastDamageMillis > 0
				&& sceneStartMillis - lastDamageMillis <= DAMAGE_LOOKBACK_MILLIS && Combat.underAttack(client);
			log.debug("[clog] popup on screen: {} (tick {})", p.model.getItemName(), client.getTickCount());
			elapsed = 0;
			shown = 0;
			closing = 0;
			lastLocation = getPreferredLocation();
			lastSize = getPreferredSize();
			movedMillis = 0;
			if (p.model != colorSample)
			{
				sounds.play(p.model.getTier());
			}
		}
		else if (rebuild || resized || area.width != sceneCanvasW || area.height != sceneCanvasH || recolor(now))
		{
			scene = build(scene.getModel(), area.width, area.height);
		}

		// The animation keeps running even while the time towards closing is paused.
		elapsed += dt;
		final boolean moving = beingMoved();
		// Hit while it shows (or just before): it fades right down and every click goes to the game, for the rest of its time.
		final boolean aside = config.fadeOnDamage() && fadesWhenHit
			&& (hitBeforeOpen || lastFightHitMillis >= sceneStartMillis);
		// A live sample stays up only while its picker is open. The mouse may still be over the popup when
		// the picker closes. Only a regular preview should wait for the player to move it away.
		final boolean editing = liveColor != null && liveColor.get() != null;
		final boolean inspect = colorSample == null && scene.getModel().isPreview() && hovered && elapsed > Scene.ENTRY;
		final boolean pause = closing == 0 && (moving && elapsed > Scene.ENTRY || !aside && (editing || inspect));
		if (!pause)
		{
			final double duration = liveColor != null && !editing ? AFTER_PICKER_SECONDS : config.duration();
			if (shown >= duration)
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
			colorSample = null;
			liveColor = null;
			hovered = false;
			clickArea = null;
			return null;
		}

		final PopupModel m = scene.getModel();
		// RuneLite shifted the drawing to the overlay's last position; everything here is in canvas pixels, so shift it back.
		final Rectangle bounds = getBounds();
		g.translate(-bounds.x, -bounds.y);
		final java.awt.Point at = getPreferredLocation() != null
			? onScreen(bounds.x, bounds.y, scene.getWidth(), scene.getHeight(), cw, ch)
			: placed(config.anchor(), area, scene.getWidth(), scene.getHeight(), scene.margin());
		final int x = at.x;
		final int y = at.y;
		bounds.setLocation(x, y);
		cardOnScreen = new Rectangle(x, y, scene.getWidth(), scene.getHeight());
		// Not while it is still opening or other plugins have yet to take their screenshot of it: until then clicks go to
		// the game, so picking up the loot behind it doesn't close it by accident. In a fight it can always be closed.
		clickArea = !aside && closing == 0 && elapsed >= Scene.ENTRY
			&& (clickCloses(elapsed, System.currentTimeMillis(), queuedMillis, gamePopupMillis, gamePopupToCome && gamePopupOn())
			|| inFight()) ? cardOnScreen : null;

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
			Confetti.paint(g, cw, ch, scene.getColors(), m.isPet(), elapsed, (1f - (float) closing) * (menuOpen ? MENU_FADE : 1f));
		}
		// Request this frame after painting the reveal, without a tooltip even if a menu delayed it.
		if (screenshotPending && closing == 0 && !menuOpen && scene.revealed(elapsed))
		{
			screenshotPending = false;
			captureChambersReveal(m);
		}
		else
		{
			hover(g, opacity, moving);
		}
		return new Dimension(scene.getWidth(), scene.getHeight());
	}

	/** RuneLite already captured Olm's death. Follow the player's current screenshot preferences for the reveal. */
	private void captureChambersReveal(PopupModel m)
	{
		// Opening a bank can also release a held popup. Don't photograph the bank.
		final Widget bank = client.getWidget(InterfaceID.Bankmain.ITEMS);
		if (client.getGameState() != GameState.LOGGED_IN || bank != null && !bank.isHidden())
		{
			return;
		}
		for (Plugin plugin : pluginManager.getPlugins())
		{
			if (plugin instanceof ScreenshotPlugin && pluginManager.isPluginActive(plugin))
			{
				final ScreenshotConfig settings = configManager.getConfig(ScreenshotConfig.class);
				if (settings.screenshotCollectionLogEntries())
				{
					imageCapture.takeScreenshot("Collection Log", "Collection log (" + m.getItemName() + ") - Chambers",
						settings.includeFrame(), settings.notifyWhenTaken(), settings.copyToClipboard());
				}
				return;
			}
		}
	}

	/** Where the Position setting puts a card of this size in the game view. */
	static java.awt.Point placed(ClogPopupUltraConfig.Anchor anchor, Rectangle area, int w, int h, int margin)
	{
		final int x = area.x + (area.width - w) / 2;
		switch (anchor)
		{
			case TOP:
				return new java.awt.Point(x, area.y + Math.max(margin / 3, (int) (area.height * 0.05)));
			case BOTTOM:
				return new java.awt.Point(x, area.y + area.height - h - (int) (area.height * 0.08));
			default:
				return new java.awt.Point(x, area.y + (area.height - h) / 2);
		}
	}

	/** Keeps a moved card inside the window. RuneLite does too, but with the size it had a frame ago. */
	static java.awt.Point onScreen(int x, int y, int w, int h, int cw, int ch)
	{
		return new java.awt.Point(Math.max(0, Math.min(x, cw - w)), Math.max(0, Math.min(y, ch - h)));
	}

	/**
	 * Follows a drag on the popup's edge. RuneLite gives the size it was dragged to; the card keeps its proportions, so
	 * that becomes a scale, saved as the Scale setting once the drag is over.
	 *
	 * @return whether the scale changed
	 */
	private boolean resize()
	{
		final Dimension wanted = getPreferredSize();
		if (resizeFrom != null && resizeOver)
		{
			resizeFrom = null;
			setPreferredSize(null);
			overlayManager.saveOverlay(this);
			if (config.fillScreen())
			{
				configManager.setConfiguration(ClogPopupUltraConfig.GROUP, "fillScreen", false);
			}
			configManager.setConfiguration(ClogPopupUltraConfig.GROUP, "popupScale", resizePercent);
			return false;
		}
		if (wanted == null || scene == null)
		{
			return false;
		}
		if (resizeFrom == null)
		{
			resizeOver = false;
			resizeFrom = new Dimension(scene.getWidth(), scene.getHeight());
			resizeFromScale = scene.getScale();
			resizePercent = 0;
		}
		final int percent = draggedPercent(resizeFrom, resizeFromScale, wanted, maxScale);
		final boolean changed = percent != resizePercent;
		resizePercent = percent;
		return changed;
	}

	/**
	 * The scale, in percent, for a card dragged from one size to another. An edge changes one side only, a corner both:
	 * the side that changed most decides. Stays within the Scale setting's range and the game window.
	 */
	static int draggedPercent(Dimension from, float fromScale, Dimension to, float maxScale)
	{
		final double w = to.width / (double) from.width;
		final double h = to.height / (double) from.height;
		final double ratio = Math.abs(w - 1) >= Math.abs(h - 1) ? w : h;
		final int max = Math.max(ClogPopupUltraConfig.MIN_SCALE,
			Math.min(ClogPopupUltraConfig.MAX_SCALE, (int) (maxScale * 100)));
		return (int) Math.max(ClogPopupUltraConfig.MIN_SCALE, Math.min(max, Math.round(fromScale * ratio * 100)));
	}

	/** Whether the popup is being moved or resized, or was a moment ago. It stays open and shows no hover details then. */
	private boolean beingMoved()
	{
		// RuneLite sets a new object on every step of a drag.
		final java.awt.Point location = getPreferredLocation();
		final Dimension size = getPreferredSize();
		if ((location != lastLocation && location != null) || (size != lastSize && size != null))
		{
			movedMillis = System.currentTimeMillis();
		}
		lastLocation = location;
		lastSize = size;
		return System.currentTimeMillis() - movedMillis < MOVE_MILLIS;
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

	private void hover(Graphics2D g, float opacity, boolean moving)
	{
		final Point mouse = client.getMouseCanvasPosition();
		hovered = mouse != null && cardOnScreen != null && cardOnScreen.contains(mouse.getX(), mouse.getY());
		if (!hovered || moving || !config.hoverDetails() || opacity < 1f || !detailsReady(elapsed, System.currentTimeMillis(),
			sceneStartMillis, gamePopupMillis, gamePopupToCome && gamePopupOn()))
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

	/**
	 * Whether a click on the popup may close it yet. With the game's popup turned on, not before that has opened: that is
	 * when screenshots are taken, and a popup clicked just before would be fading out in them.
	 */
	static boolean clickCloses(double elapsed, long now, long queued, long gamePopup, boolean waitForGamePopup)
	{
		return !waitForGamePopup || elapsed >= CLICK_WAIT || gamePopup >= queued && now - gamePopup >= CLICK_QUIET_MILLIS;
	}

	/** Whether something is attacking the player. Looked up once per game tick, and only while clicks wait. */
	private boolean inFight()
	{
		final int tick = client.getTickCount();
		if (tick != inFightTick)
		{
			inFightTick = tick;
			inFight = Combat.underAttack(client);
		}
		return inFight;
	}

	/** Whether the game setting shows its own popup for new slots (bit 1 is the chat line, bit 2 the popup). */
	private boolean gamePopupOn()
	{
		return (client.getVarbitValue(VarbitID.OPTION_COLLECTION_NEW_ITEM) & 2) != 0;
	}

	/** The game's own popup (any, not just the collection log's) is opening: hover details and clicks wait for it. */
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
	 * Where the popup goes: the game view. That is the whole window in resizable mode, and the part left of the inventory
	 * and above the chat in fixed mode. Plugins that give resizable mode a fixed side panel (Fixed Resizable Hybrid) make
	 * the game view smaller too, so the popup is centred in what is left.
	 */
	private Rectangle popupArea(int cw, int ch)
	{
		final Rectangle view = new Rectangle(client.getViewportXOffset(), client.getViewportYOffset(),
			client.getViewportWidth(), client.getViewportHeight());
		return view.isEmpty() ? new Rectangle(0, 0, cw, ch) : view;
	}

	/** Reuse the card during a drag. Rebuild the glow and other effect images once the colour settles. */
	private boolean recolor(long now)
	{
		if (liveColor == null || now - lastRecolor < PICKER_FRAME_NANOS)
		{
			return false;
		}
		final Color c = liveColor.get();
		if (c != null && !c.equals(scene.getColors().getPrimary()))
		{
			scene.previewColor(c);
			lastRecolor = now;
		}
		return lastRecolor != 0 && now - lastRecolor >= PICKER_IDLE_NANOS;
	}

	private Scene build(PopupModel m, int cw, int ch)
	{
		lastRecolor = 0;
		sceneCanvasW = cw;
		sceneCanvasH = ch;
		final PopupDesign design = design(config.design());
		// No cap beyond the game window itself (a little margin so the frame and glow stay on screen).
		final float max = Math.min(cw / (float) design.width(m), ch / (float) design.height(m)) * 0.96f;
		final float wanted = resizeFrom != null ? resizePercent / 100f : config.fillScreen() ? max : config.scale() / 100f;
		maxScale = max;
		final float scale = Math.max(0.2f, Math.min(wanted, max));
		final Color picked = liveColor == null ? null : liveColor.get();
		final Style style = Style.builder()
			.bold(FontManager.getRunescapeBoldFont())
			.plain(FontManager.getRunescapeFont())
			.small(FontManager.getRunescapeSmallFont())
			.smoothIcons(config.smoothIcons())
			.backgroundOpacity(config.backgroundOpacity())
			.palette(picked == null ? TierColors.from(m.getTier(), config) : TierColors.of(m.getTier(), picked))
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
