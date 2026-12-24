package com.clogpopupultra.render;

import com.clogpopupultra.model.PopupModel;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import lombok.Getter;

/**
 * One popup's artwork at screen scale. The background is painted once; content is repainted only while its reveal
 * animation runs, then frozen, so a settled popup costs one image draw. A live hero icon (designs that float the item)
 * is pre-scaled once together with its reflection.
 */
public class LiveCard
{
	private final PopupDesign design;
	private final PopupModel model;
	private Style style;
	private final float scale;

	@Getter
	private final int width;
	@Getter
	private final int height;
	@Getter
	private final Shape outline;
	@Getter
	private final int iconX;
	@Getter
	private final int iconY;
	@Getter
	private final int iconRadius;

	/** Painted once; dropped when the content settles, as the frame then already holds it. */
	private BufferedImage background;
	private BufferedImage frame;
	private boolean settled;

	private BufferedImage hero;
	private BufferedImage reflection;
	/** Draw everything finished from the first frame (no type-in or count-up), so screenshots catch it whole. */
	private final boolean instant;
	private final boolean still;
	private boolean heroDirty;

	public LiveCard(PopupDesign design, PopupModel model, Style style, float scale, boolean instant, boolean still)
	{
		this.instant = instant;
		this.still = still;
		this.design = design;
		this.model = model;
		this.style = style;
		this.scale = scale;
		this.width = Math.max(1, Math.round(design.width(model) * scale));
		this.height = Math.max(1, Math.round(design.height(model) * scale));
		this.outline = AffineTransform.getScaleInstance(scale, scale).createTransformedShape(design.outline(model));
		final Point c = design.iconCenter(model);
		this.iconX = Math.round(c.x * scale);
		this.iconY = Math.round(c.y * scale);
		this.iconRadius = Math.round(design.iconRadius(model) * scale);

		buildHero();
	}

	/** A picker drag changes the paint, but not the geometry, sprite or reflection. */
	void recolor(TierColors colors)
	{
		style = style.withPalette(colors);
		background = null;
		settled = false;
	}

	private void paintBackground(BufferedImage target)
	{
		final Graphics2D g = target.createGraphics();
		try
		{
			Gfx.hints(g);
			g.scale(scale, scale);
			design.paintBackground(g, model, style);
		}
		finally
		{
			g.dispose();
		}
	}

	private void buildHero()
	{
		if (design.liveHero() && model.getIcon() != null)
		{
			final int factor = Math.max(1, Math.round(design.heroScale() * scale));
			hero = IconScaler.scale(model.getIcon(), factor, style.isSmoothIcons());
			reflection = reflect(hero);
		}
	}

	/** An icon finished loading: repaint the content (and the floating item) on the next frame. */
	public void invalidate()
	{
		// Cheap: callbacks for icons that are already loaded fire straight away, so only flag the work here.
		heroDirty = true;
		settled = false;
	}

	public PopupModel getModel()
	{
		return model;
	}

	/**
	 * The card at {@code t} seconds after opening. Repaints content while the reveal runs; afterwards returns the same
	 * image every time.
	 */
	public BufferedImage image(double t)
	{
		if (settled)
		{
			return frame;
		}
		final float secs = design.revealSeconds();
		final float reveal = instant || secs <= 0 ? 1f : (float) Math.min(1, Math.max(0, t / secs));
		if (frame == null)
		{
			frame = Gfx.newImage(width, height);
		}
		final Graphics2D g = frame.createGraphics();
		try
		{
			g.setComposite(AlphaComposite.Clear);
			g.fillRect(0, 0, width, height);
			g.setComposite(AlphaComposite.SrcOver);
			// Only an unfinished reveal needs a separate copy of the background for the next frame.
			if (background == null && reveal >= 1f)
			{
				paintBackground(frame);
			}
			else
			{
				if (background == null)
				{
					background = Gfx.newImage(width, height);
					paintBackground(background);
				}
				g.drawImage(background, 0, 0, null);
			}
			Gfx.hints(g);
			g.scale(scale, scale);
			design.paintContent(g, model, style, reveal);
		}
		finally
		{
			g.dispose();
		}
		settled = reveal >= 1f;
		if (settled)
		{
			// The frame now holds the background too; free the separate copy.
			background = null;
		}
		return frame;
	}

	boolean revealed(double t)
	{
		return settled && (hero == null || heroEntrance(t) >= 1);
	}

	private double heroEntrance(double t)
	{
		return instant ? 1 : Math.min(1, Math.max(0, (t - 0.1) / 0.7));
	}

	/**
	 * Draws the floating item and its reflection. {@code x, y} is the card's top-left on screen.
	 */
	public void paintHero(Graphics2D g, int x, int y, double t, float alpha)
	{
		if (heroDirty)
		{
			heroDirty = false;
			buildHero();
		}
		if (hero == null)
		{
			return;
		}
		// Drops in from above with a little overshoot, then bobs.
		final double in = heroEntrance(t);
		final double back = 1 + 2.2 * Math.pow(in - 1, 3) + 1.2 * Math.pow(in - 1, 2);
		final double bob = still ? 0 : Math.sin(t * 1.8) * 5 * scale;
		final double drop = (1 - back) * -60 * scale;
		final double s = 0.6 + 0.4 * back;
		final int cx = x + iconX;
		final int cy = y + iconY;

		final Graphics2D gg = (Graphics2D) g.create();
		try
		{
			gg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
			final float a = alpha * (float) Math.min(1, in * 2.5);
			// Reflection sits on the pedestal and moves the opposite way.
			final double floor = cy + hero.getHeight() / 2.0 + 8 * scale;
			Gfx.composite(gg, a * 0.32f);
			final AffineTransform rt = new AffineTransform();
			rt.translate(cx, floor - bob * 0.5);
			rt.scale(s, s * 0.5);
			rt.translate(-reflection.getWidth() / 2.0, 0);
			gg.drawImage(reflection, rt, null);
			// Shadow.
			Gfx.composite(gg, a * 0.35f);
			gg.setColor(Color.BLACK);
			final double sw = hero.getWidth() * 0.55 * (1 - bob / (40 * scale));
			gg.fill(new java.awt.geom.Ellipse2D.Double(cx - sw / 2, floor - 6 * scale, sw, 10 * scale));
			// The item.
			Gfx.composite(gg, a);
			final AffineTransform ht = new AffineTransform();
			ht.translate(cx, cy + bob + drop);
			ht.scale(s, s);
			ht.translate(-hero.getWidth() / 2.0, -hero.getHeight() / 2.0);
			gg.drawImage(hero, ht, null);
		}
		finally
		{
			gg.dispose();
		}
	}

	/** Upside-down copy that fades out downwards. */
	private static BufferedImage reflect(BufferedImage src)
	{
		final int w = src.getWidth();
		final int h = src.getHeight();
		final BufferedImage out = Gfx.newImage(w, h);
		final Graphics2D g = out.createGraphics();
		g.drawImage(src, 0, h, w, -h, null);
		g.setComposite(AlphaComposite.DstIn);
		g.setPaint(new GradientPaint(0, 0, new Color(0, 0, 0, 255), 0, h * 0.7f, new Color(0, 0, 0, 0)));
		g.fillRect(0, 0, w, h);
		g.dispose();
		return out;
	}
}
