package com.clogpopupultra.render;

import com.clogpopupultra.model.PopupModel;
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
	private final Effects effects;
	private final GrandEffects grand;

	public Scene(PopupDesign design, PopupModel model, Style style, float scale, float effectIntensity)
	{
		this.design = design;
		this.scale = scale;
		this.card = new LiveCard(design, model, style, scale);
		this.effects = new Effects(model.getTier(), effectIntensity, card.getIconRadius());
		this.grand = design.grandEffects() && effectIntensity > 0
			? new GrandEffects(model.getTier(), effectIntensity, card.getIconRadius()) : null;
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

	public PopupDesign getDesign()
	{
		return design;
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
		final double in = Math.min(1, Math.max(0, t / ENTRY));
		final double out = Math.min(1, Math.max(0, closing));
		final float alpha = (float) (Math.min(1, t / 0.25) * (1 - out));
		if (alpha <= 0)
		{
			return;
		}
		// Ease-out-back pop in, gentle shrink on the way out.
		final double pop = 1 + 2.4 * Math.pow(in - 1, 3) + 1.4 * Math.pow(in - 1, 2);
		final double scale = (0.86 + 0.14 * pop) * (1 - 0.06 * out);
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
