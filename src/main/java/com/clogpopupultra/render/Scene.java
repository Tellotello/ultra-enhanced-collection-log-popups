package com.clogpopupultra.render;

import com.clogpopupultra.model.PopupModel;
import net.runelite.client.util.AsyncBufferedImage;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;

/**
 * One popup on screen: its card plus every effect layer, drawn in the right order for a moment in time. Used by the
 * overlay each frame and by the offline previews.
 */
public class Scene
{
	/** Entry pop length in seconds. */
	public static final double ENTRY = 0.5;

	private final LiveCard card;
	private final PopupDesign design;
	private final float scale;
	private final boolean instant;
	private final boolean still;
	private java.util.List<Hotspot> hotspots;
	private TierColors colors;
	private final Effects effects;
	private final GrandEffects grand;

	/**
	 * @param instant draw the card complete and opaque from the first frame (the effects still animate), so plugins
	 *                that screenshot the next frame after a new slot catch the whole popup
	 * @param effectIntensity 0 also stops all motion: the card appears whole and still, and only fades out
	 */
	public Scene(PopupDesign design, PopupModel model, Style style, float scale, float effectIntensity, boolean instant)
	{
		this.design = design;
		this.scale = scale;
		this.still = effectIntensity <= 0;
		this.instant = instant || still;
		this.card = new LiveCard(design, model, style, scale, this.instant, still);
		// Item sprites load asynchronously; repaint the card as each arrives so no frame keeps a blank icon.
		whenLoaded(model.getIcon());
		if (model.getPageSlots() != null)
		{
			for (PopupModel.PageSlot s : model.getPageSlots())
			{
				whenLoaded(s.getIcon());
			}
		}
		this.colors = style.colors(model.getTier());
		this.effects = new Effects(colors, effectIntensity, card.getIconRadius());
		this.grand = design.grandEffects() && effectIntensity > 0
			? new GrandEffects(colors, effectIntensity, card.getIconRadius()) : null;
	}

	private void whenLoaded(java.awt.image.BufferedImage img)
	{
		if (img instanceof AsyncBufferedImage)
		{
			((AsyncBufferedImage) img).onLoaded(card::invalidate);
		}
	}

	/** The card has landed and the optional item entrance and counters are finished. */
	public boolean revealed(double t)
	{
		return t >= ENTRY && card.revealed(t);
	}

	/** Repaint just the card during live editing. The overlay refreshes the effect images after the drag. */
	public void previewColor(java.awt.Color color)
	{
		colors = TierColors.of(getModel().getTier(), color);
		card.recolor(colors);
	}

	public TierColors getColors()
	{
		return colors;
	}

	public int getWidth()
	{
		return card.getWidth();
	}

	public int getHeight()
	{
		return card.getHeight();
	}

	/** How far effects can spill outside the card on each side. */
	public int margin()
	{
		return Math.max(0, effects.reach() - Math.min(card.getIconX(), card.getIconY()));
	}

	public PopupModel getModel()
	{
		return card.getModel();
	}

	/** Hover areas, worked out once per popup (only needed while the mouse is over it). */
	public java.util.List<Hotspot> hotspots()
	{
		if (hotspots == null)
		{
			hotspots = design.hotspots(card.getModel());
		}
		return hotspots;
	}

	public float getScale()
	{
		return scale;
	}

	/**
	 * @param x       card top-left on screen
	 * @param t       seconds since the popup opened
	 * @param closing 0 while shown, rising to 1 as it leaves
	 */
	public void draw(Graphics2D g, int x, int y, double t, double closing)
	{
		draw(g, x, y, t, closing, 1f);
	}

	/** @param opacity extra fade on top of the animation, e.g. while a menu is open over the popup */
	public void draw(Graphics2D g, int x, int y, double t, double closing, float opacity)
	{
		final double in = Math.min(1, Math.max(0, t / ENTRY));
		final double out = Math.min(1, Math.max(0, closing));
		final float alpha = (float) ((instant ? 1 : Math.min(1, t / 0.25)) * (1 - out)) * opacity;
		if (alpha <= 0)
		{
			return;
		}
		// Ease-out-back pop in, gentle shrink on the way out.
		final double pop = 1 + 2.4 * Math.pow(in - 1, 3) + 1.4 * Math.pow(in - 1, 2);
		// Instant: a small pop that starts at 97% so the first frame already shows the whole card.
		final double scale = still ? 1 : (instant ? 0.97 + 0.03 * pop : 0.86 + 0.14 * pop) * (1 - 0.06 * out);
		final double cx = x + card.getWidth() / 2.0;
		final double cy = y + card.getHeight() / 2.0;

		final Graphics2D gg = (Graphics2D) g.create();
		try
		{
			gg.translate(cx, cy);
			gg.scale(scale, scale);
			gg.translate(-cx, -cy);
			gg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

			final int ix = x + card.getIconX();
			final int iy = y + card.getIconY();
			if (grand != null)
			{
				grand.paintBehindCard(gg, x, y, card.getWidth(), card.getHeight(), t, alpha);
			}
			effects.paintBehind(gg, ix, iy, t, alpha);

			final Graphics2D cg = (Graphics2D) gg.create();
			Gfx.composite(cg, alpha);
			cg.drawImage(card.image(t), x, y, null);
			cg.dispose();

			if (grand != null)
			{
				grand.paintBehindHero(gg, ix, iy, t, alpha);
			}
			card.paintHero(gg, x, y, t, alpha);
			final Shape outline = AffineTransform.getTranslateInstance(x, y).createTransformedShape(card.getOutline());
			effects.paintFront(gg, ix, iy, outline, t, alpha);
			if (grand != null)
			{
				grand.paintFront(gg, ix, iy, x, y, card.getWidth(), card.getHeight(), t, alpha);
			}
		}
		finally
		{
			gg.dispose();
		}
	}
}
