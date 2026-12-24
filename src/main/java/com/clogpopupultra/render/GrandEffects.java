package com.clogpopupultra.render;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

/**
 * The flagship's ambient show: aurora behind the card, a light pillar and two counter-rotating rune circles behind the
 * item, an entry flash with a lens streak, and dust motes drifting up. Images are drawn once per popup; per frame they
 * are only rotated, moved and faded.
 */
public final class GrandEffects
{
	private final TierColors colors;
	private final float intensity;
	private final int r;
	private final BufferedImage outerRing;
	private final BufferedImage innerRing;
	private final BufferedImage pillar;
	private final BufferedImage aurora;
	private final BufferedImage aurora2;
	private final BufferedImage flash;
	private final BufferedImage streak;

	public GrandEffects(TierColors colors, float intensity, int iconRadius)
	{
		this.colors = colors;
		this.intensity = intensity;
		this.r = Math.max(20, iconRadius);
		final Color c = colors.getGlow();
		outerRing = ring(c, (int) (r * 1.12), 36, true);
		innerRing = ring(c, (int) (r * 0.84), 12, false);
		pillar = pillar(c, (int) (r * 2.4), (int) (r * 2.6));
		aurora = blob(c, r * 3);
		aurora2 = blob(colors.isCustom() ? Gfx.lighter(c, 0.3f) : Color.getHSBColor(hue(c) + 0.08f, 0.6f, 1f), (int) (r * 2.4));
		flash = blob(Color.WHITE, (int) (r * 1.6));
		streak = streak(Gfx.lighter(c, 0.5f), r * 7, Math.max(6, r / 10));
	}

	private static float hue(Color c)
	{
		return Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null)[0];
	}

	/** Behind the card: two aurora blobs drifting around its edges. {@code bx, by, bw, bh}: card bounds. */
	public void paintBehindCard(Graphics2D g, int bx, int by, int bw, int bh, double t, float alpha)
	{
		if (intensity <= 0)
		{
			return;
		}
		final Graphics2D gg = (Graphics2D) g.create();
		try
		{
			final float in = (float) Math.min(1, t / 0.8);
			Gfx.composite(gg, alpha * intensity * in * 0.55f);
			final double ax = bx + bw * (0.25 + 0.12 * Math.sin(t * 0.4));
			final double ay = by + bh * (0.15 + 0.1 * Math.cos(t * 0.5));
			gg.drawImage(aurora, (int) ax - aurora.getWidth() / 2, (int) ay - aurora.getHeight() / 2, null);
			Gfx.composite(gg, alpha * intensity * in * 0.45f);
			final double bx2 = bx + bw * (0.78 + 0.1 * Math.cos(t * 0.33));
			final double by2 = by + bh * (0.85 + 0.08 * Math.sin(t * 0.45));
			gg.drawImage(aurora2, (int) bx2 - aurora2.getWidth() / 2, (int) by2 - aurora2.getHeight() / 2, null);
		}
		finally
		{
			gg.dispose();
		}
	}

	/** Over the card, under the item: light pillar and rune circles around {@code cx, cy}. */
	public void paintBehindHero(Graphics2D g, int cx, int cy, double t, float alpha)
	{
		if (intensity <= 0)
		{
			return;
		}
		final Graphics2D gg = (Graphics2D) g.create();
		try
		{
			gg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			final float in = (float) Math.min(1, Math.max(0, (t - 0.15) / 0.8));
			final float a = alpha * intensity * in;
			Gfx.composite(gg, a * (0.55f + 0.15f * (float) Math.sin(t * 2.4)));
			gg.drawImage(pillar, cx - pillar.getWidth() / 2, cy - pillar.getHeight() + r, null);

			// Rings grow in from a smaller size, then turn slowly in opposite directions.
			final double grow = 0.7 + 0.3 * (1 - Math.pow(1 - in, 3));
			Gfx.composite(gg, a * 0.85f);
			drawRotated(gg, outerRing, cx, cy, t * 0.18, grow);
			Gfx.composite(gg, a * 0.7f);
			drawRotated(gg, innerRing, cx, cy, -t * 0.35, grow);
		}
		finally
		{
			gg.dispose();
		}
	}

	/** In front of everything: entry flash, lens streak, dust motes. */
	public void paintFront(Graphics2D g, int cx, int cy, int bx, int by, int bw, int bh, double t, float alpha)
	{
		if (intensity <= 0)
		{
			return;
		}
		final Graphics2D gg = (Graphics2D) g.create();
		try
		{
			gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			if (t > 0.15 && t < 1.2)
			{
				final double p = (t - 0.15) / 1.05;
				final float fa = (float) (p < 0.15 ? p / 0.15 : 1 - (p - 0.15) / 0.85);
				Gfx.composite(gg, alpha * intensity * fa * 0.85f);
				gg.drawImage(flash, cx - flash.getWidth() / 2, cy - flash.getHeight() / 2, null);
				final AffineTransform st = new AffineTransform();
				st.translate(cx, cy);
				st.scale(0.4 + p * 0.8, 1);
				st.translate(-streak.getWidth() / 2.0, -streak.getHeight() / 2.0);
				Gfx.composite(gg, alpha * intensity * fa);
				gg.drawImage(streak, st, null);
			}
			// Motes rise through the whole card, slowly, each on its own loop.
			final int n = Math.round(34 * intensity);
			for (int i = 0; i < n; i++)
			{
				final double h1 = hash(i * 3 + 1);
				final double h2 = hash(i * 3 + 2);
				final double period = 5 + h2 * 5;
				final double p = (t / period + h1) % 1.0;
				final double x = bx + bw * (0.05 + 0.9 * h2) + Math.sin(t * (0.6 + h1) + i) * 10;
				final double y = by + bh * (1.0 - p);
				final double life = Math.sin(Math.PI * p);
				final double size = (1.2 + hash(i * 3 + 3) * 2.2) * (r / 90.0);
				Gfx.composite(gg, (float) (alpha * intensity * life * 0.8 * Math.min(1, t / 1.0)));
				gg.setColor(i % 4 == 0 ? Color.WHITE : Gfx.lighter(colors.getGlow(), 0.45f));
				gg.fill(new Ellipse2D.Double(x - size, y - size, size * 2, size * 2));
			}
		}
		finally
		{
			gg.dispose();
		}
	}

	private static void drawRotated(Graphics2D g, BufferedImage img, int cx, int cy, double angle, double scale)
	{
		final AffineTransform at = new AffineTransform();
		at.translate(cx, cy);
		at.rotate(angle);
		at.scale(scale, scale);
		at.translate(-img.getWidth() / 2.0, -img.getHeight() / 2.0);
		g.drawImage(img, at, null);
	}

	private static double hash(int i)
	{
		final double v = Math.sin(i * 91.7 + 47.3) * 24634.6345;
		return v - Math.floor(v);
	}

	/** A magic circle: two rings, tick marks and small rune-like glyphs between them. */
	private static BufferedImage ring(Color c, int radius, int marks, boolean glyphs)
	{
		final int size = radius * 2 + 8;
		final BufferedImage img = Gfx.newImage(size, size);
		final Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		final double o = size / 2.0;
		final Color line = Gfx.alpha(Gfx.lighter(c, 0.3f), 190);
		g.setColor(line);
		g.setStroke(new BasicStroke(1.5f));
		g.draw(new Ellipse2D.Double(o - radius, o - radius, radius * 2, radius * 2));
		final double inner = radius * (glyphs ? 0.86 : 0.8);
		g.setStroke(new BasicStroke(1f));
		g.draw(new Ellipse2D.Double(o - inner, o - inner, inner * 2, inner * 2));
		for (int i = 0; i < marks; i++)
		{
			final double a = Math.PI * 2 * i / marks;
			final double cos = Math.cos(a);
			final double sin = Math.sin(a);
			if (glyphs)
			{
				// A tiny angular glyph in the band, different for each mark.
				final double mid = (radius + inner) / 2;
				final double gx = o + cos * mid;
				final double gy = o + sin * mid;
				final double gs = (radius - inner) * 0.32;
				final int k = (int) (hash(i + 17) * 4);
				final Path2D p = new Path2D.Double();
				p.moveTo(gx - sin * gs, gy + cos * gs);
				p.lineTo(gx + sin * gs, gy - cos * gs);
				if (k == 0)
				{
					p.moveTo(gx - cos * gs * 0.8, gy - sin * gs * 0.8);
					p.lineTo(gx + sin * gs, gy - cos * gs);
				}
				else if (k == 1)
				{
					p.moveTo(gx - cos * gs * 0.8 - sin * gs * 0.2, gy - sin * gs * 0.8 + cos * gs * 0.2);
					p.lineTo(gx + cos * gs * 0.8 - sin * gs * 0.2, gy + sin * gs * 0.8 + cos * gs * 0.2);
				}
				else if (k == 2)
				{
					p.moveTo(gx + cos * gs * 0.8, gy + sin * gs * 0.8);
					p.lineTo(gx - sin * gs, gy + cos * gs);
				}
				g.setColor(line);
				g.draw(p);
			}
			else
			{
				g.setColor(line);
				g.fill(Gfx.star(o + cos * radius, o + sin * radius, 4, 0.3));
				g.draw(new Line2D.Double(o + cos * inner, o + sin * inner, o + cos * (inner + 6), o + sin * (inner + 6)));
			}
		}
		if (!glyphs)
		{
			// A hexagram inside the inner ring.
			for (int tri = 0; tri < 2; tri++)
			{
				final Path2D p = new Path2D.Double();
				for (int i = 0; i < 3; i++)
				{
					final double a = Math.PI * 2 * i / 3 + tri * Math.PI / 3 - Math.PI / 2;
					final double px = o + Math.cos(a) * inner;
					final double py = o + Math.sin(a) * inner;
					if (i == 0)
					{
						p.moveTo(px, py);
					}
					else
					{
						p.lineTo(px, py);
					}
				}
				p.closePath();
				g.setColor(Gfx.alpha(c, 70));
				g.draw(p);
			}
		}
		g.dispose();
		return img;
	}

	/** A soft vertical beam, brightest at the bottom where the item floats. */
	private static BufferedImage pillar(Color c, int w, int h)
	{
		final BufferedImage img = Gfx.newImage(w, h);
		final Graphics2D g = img.createGraphics();
		g.setPaint(new LinearGradientPaint(0, 0, w, 0, new float[]{0f, 0.5f, 1f},
			new Color[]{Gfx.alpha(c, 0), Gfx.alpha(Gfx.lighter(c, 0.5f), 150), Gfx.alpha(c, 0)},
			MultipleGradientPaint.CycleMethod.NO_CYCLE));
		final Path2D beam = new Path2D.Double();
		beam.moveTo(w * 0.3, 0);
		beam.lineTo(w * 0.7, 0);
		beam.lineTo(w, h);
		beam.lineTo(0, h);
		beam.closePath();
		g.fill(beam);
		g.setComposite(java.awt.AlphaComposite.DstIn);
		g.setPaint(new GradientPaint(0, 0, new Color(0, 0, 0, 0), 0, h, new Color(0, 0, 0, 255)));
		g.fillRect(0, 0, w, h);
		g.dispose();
		return img;
	}

	private static BufferedImage blob(Color c, int radius)
	{
		final BufferedImage img = Gfx.newImage(radius * 2, radius * 2);
		final Graphics2D g = img.createGraphics();
		g.setPaint(new RadialGradientPaint(new Point2D.Float(radius, radius), radius, new float[]{0f, 0.4f, 1f},
			new Color[]{Gfx.alpha(c, 170), Gfx.alpha(c, 70), Gfx.alpha(c, 0)}));
		g.fillRect(0, 0, radius * 2, radius * 2);
		g.dispose();
		return img;
	}

	/** A thin horizontal lens streak. */
	private static BufferedImage streak(Color c, int w, int h)
	{
		final BufferedImage img = Gfx.newImage(w, h);
		final Graphics2D g = img.createGraphics();
		g.setPaint(new LinearGradientPaint(0, 0, w, 0, new float[]{0f, 0.5f, 1f},
			new Color[]{Gfx.alpha(c, 0), Color.WHITE, Gfx.alpha(c, 0)}, MultipleGradientPaint.CycleMethod.NO_CYCLE));
		g.fillRect(0, h / 2 - Math.max(1, h / 6), w, Math.max(2, h / 3));
		g.setComposite(java.awt.AlphaComposite.SrcOver);
		g.setPaint(new LinearGradientPaint(0, 0, w, 0, new float[]{0.3f, 0.5f, 0.7f},
			new Color[]{Gfx.alpha(c, 0), Gfx.alpha(c, 110), Gfx.alpha(c, 0)}, MultipleGradientPaint.CycleMethod.NO_CYCLE));
		g.fillRect(0, 0, w, h);
		g.dispose();
		return img;
	}
}
