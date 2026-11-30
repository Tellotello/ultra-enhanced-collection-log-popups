package com.clogpopupultra.render;

import com.clogpopupultra.RarityTier;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

/**
 * The animated layer around a card: glow, light rays, sparkles, an opening burst and a shimmer sweep. Everything is a
 * pure function of the time since the popup opened, so there is no per-particle state, and the heavy parts (the glow
 * and ray images) are drawn once per popup and only rotated or faded per frame.
 */
public final class Effects
{
	/** What a tier gets; rarer tiers get more. */
	static final class Profile
	{
		final float glow;
		final int rays;
		final int sparkles;
		final int burst;
		final boolean shimmer;
		final boolean rainbow;

		Profile(float glow, int rays, int sparkles, int burst, boolean shimmer, boolean rainbow)
		{
			this.glow = glow;
			this.rays = rays;
			this.sparkles = sparkles;
			this.burst = burst;
			this.shimmer = shimmer;
			this.rainbow = rainbow;
		}
	}

	static Profile profile(RarityTier t)
	{
		switch (t)
		{
			case UNCOMMON:
				return new Profile(0.45f, 0, 6, 0, false, false);
			case RARE:
				return new Profile(0.65f, 0, 12, 16, true, false);
			case VERY_RARE:
				return new Profile(0.8f, 12, 18, 24, true, false);
			case LEGENDARY:
				return new Profile(1f, 16, 26, 36, true, false);
			case PET:
				return new Profile(1f, 14, 30, 40, true, true);
			default:
				return new Profile(0.2f, 0, 0, 0, false, false);
		}
	}

	private final RarityTier tier;
	private final Profile profile;
	private final float intensity;
	private final int radius;
	private final BufferedImage glowImage;
	private final BufferedImage raysImage;

	/**
	 * @param intensity 0 turns effects off, 1 is full
	 * @param radius    icon radius in screen pixels; effects size from it
	 */
	public Effects(RarityTier tier, float intensity, int radius)
	{
		this.tier = tier;
		this.profile = profile(tier);
		this.intensity = intensity;
		this.radius = Math.max(16, radius);
		this.glowImage = profile.glow > 0 && intensity > 0 ? glow(tier.getPrimary(), this.radius * 2) : null;
		this.raysImage = profile.rays > 0 && intensity > 0 ? rays(tier.getPrimary(), profile.rays, this.radius * 3) : null;
	}

	/** How far effects reach past the icon centre, so the overlay can reserve room. */
	public int reach()
	{
		return raysImage != null ? radius * 3 : radius * 2;
	}

	public boolean isEmpty()
	{
		return intensity <= 0 || (glowImage == null && raysImage == null && profile.sparkles == 0);
	}

	/** Behind the card: glow and rotating rays. {@code t} is seconds since the popup opened. */
	public void paintBehind(Graphics2D g, int cx, int cy, double t, float alpha)
	{
		if (intensity <= 0)
		{
			return;
		}
		final Graphics2D gg = (Graphics2D) g.create();
		try
		{
			gg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			if (raysImage != null)
			{
				final float in = (float) Math.min(1, t / 0.6);
				Gfx.composite(gg, alpha * intensity * in * (0.75f + 0.25f * (float) Math.sin(t * 2.2)));
				final AffineTransform at = new AffineTransform();
				at.translate(cx, cy);
				at.rotate(t * 0.35);
				at.translate(-raysImage.getWidth() / 2.0, -raysImage.getHeight() / 2.0);
				gg.drawImage(raysImage, at, null);
				if (tier.getLevel() >= RarityTier.LEGENDARY.getLevel())
				{
					final AffineTransform at2 = new AffineTransform();
					at2.translate(cx, cy);
					at2.rotate(-t * 0.22 + 0.3);
					at2.scale(0.7, 0.7);
					at2.translate(-raysImage.getWidth() / 2.0, -raysImage.getHeight() / 2.0);
					Gfx.composite(gg, alpha * intensity * in * 0.6f);
					gg.drawImage(raysImage, at2, null);
				}
			}
			if (glowImage != null)
			{
				final float pulse = 0.8f + 0.2f * (float) Math.sin(t * 3);
				Gfx.composite(gg, alpha * intensity * profile.glow * pulse);
				gg.drawImage(glowImage, cx - glowImage.getWidth() / 2, cy - glowImage.getHeight() / 2, null);
			}
		}
		finally
		{
			gg.dispose();
		}
	}

	/**
	 * In front of the card: sparkles drifting around the icon, the opening burst and the shimmer sweep across the
	 * card. {@code outline} is the card shape in screen coordinates.
	 */
	public void paintFront(Graphics2D g, int cx, int cy, Shape outline, double t, float alpha)
	{
		if (intensity <= 0)
		{
			return;
		}
		final Graphics2D gg = (Graphics2D) g.create();
		try
		{
			gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			sparkles(gg, cx, cy, t, alpha);
			burst(gg, cx, cy, t, alpha);
			if (profile.shimmer && outline != null)
			{
				shimmer(gg, outline, t, alpha);
			}
		}
		finally
		{
			gg.dispose();
		}
	}

	private Color colorAt(int i, double t)
	{
		if (profile.rainbow)
		{
			return Color.getHSBColor((float) ((i * 0.13 + t * 0.25) % 1.0), 0.55f, 1f);
		}
		return i % 3 == 0 ? Color.WHITE : Gfx.lighter(tier.getPrimary(), 0.3f);
	}

	private void sparkles(Graphics2D g, int cx, int cy, double t, float alpha)
	{
		final int n = Math.round(profile.sparkles * intensity);
		for (int i = 0; i < n; i++)
		{
			final double seed = hash(i);
			final double period = 1.6 + seed * 1.8;
			final double phase = (t / period + seed * 7) % 1.0;
			final double life = Math.sin(Math.PI * phase);
			final double ang = seed * Math.PI * 2 + t * (0.15 + seed * 0.2);
			final double dist = radius * (0.55 + hash(i + 99) * 1.1) + phase * radius * 0.25;
			final double x = cx + Math.cos(ang) * dist;
			final double y = cy + Math.sin(ang) * dist - phase * radius * 0.3;
			final double size = (2.5 + hash(i + 7) * 5) * (radius / 80.0) * life;
			if (size < 0.5)
			{
				continue;
			}
			Gfx.composite(g, (float) (alpha * life));
			g.setColor(colorAt(i, t));
			g.fill(Gfx.star(x, y, size, 0.28));
		}
	}

	private void burst(Graphics2D g, int cx, int cy, double t, float alpha)
	{
		final double dur = 1.1;
		final double start = 0.25;
		if (profile.burst == 0 || t < start || t > start + dur)
		{
			return;
		}
		final double p = (t - start) / dur;
		final double ease = 1 - Math.pow(1 - p, 3);
		final int n = Math.round(profile.burst * intensity);
		for (int i = 0; i < n; i++)
		{
			final double ang = Math.PI * 2 * i / n + hash(i + 3) * 0.4;
			final double dist = radius * (0.6 + ease * (1.6 + hash(i + 5) * 1.4));
			final double x = cx + Math.cos(ang) * dist;
			final double y = cy + Math.sin(ang) * dist + p * p * radius * 0.5;
			final double size = (3 + hash(i + 11) * 4) * (radius / 80.0) * (1 - p);
			Gfx.composite(g, (float) (alpha * (1 - p)));
			g.setColor(colorAt(i, t));
			g.fill(Gfx.star(x, y, size, 0.3));
		}
		// Expanding ring.
		final double rr = radius * (0.9 + ease * 1.8);
		Gfx.composite(g, (float) (alpha * (1 - p) * 0.6));
		g.setColor(Gfx.lighter(tier.getPrimary(), 0.4f));
		g.setStroke(new java.awt.BasicStroke((float) Math.max(1, 4 * (1 - p))));
		g.draw(new java.awt.geom.Ellipse2D.Double(cx - rr, cy - rr, rr * 2, rr * 2));
	}

	/** A diagonal band of light that crosses the card every few seconds. */
	private void shimmer(Graphics2D g, Shape outline, double t, float alpha)
	{
		final double period = 3.2;
		final double p = ((t - 0.6) % period) / 1.1;
		if (t < 0.6 || p > 1)
		{
			return;
		}
		final java.awt.Rectangle b = outline.getBounds();
		final double x = b.x - b.height + (b.width + b.height * 2) * p;
		g.clip(outline);
		final Path2D band = new Path2D.Double();
		final double bw = Math.max(30, b.width * 0.12);
		band.moveTo(x, b.y + b.height);
		band.lineTo(x + b.height * 0.6, b.y);
		band.lineTo(x + b.height * 0.6 + bw, b.y);
		band.lineTo(x + bw, b.y + b.height);
		band.closePath();
		final double mid = x + b.height * 0.3 + bw / 2;
		g.setPaint(new GradientPaint((float) (mid - bw), 0, new Color(255, 255, 255, 0),
			(float) mid, 0, new Color(255, 255, 255, 70), true));
		Gfx.composite(g, alpha);
		g.fill(band);
	}

	private static double hash(int i)
	{
		final double v = Math.sin(i * 127.1 + 311.7) * 43758.5453;
		return v - Math.floor(v);
	}

	private static BufferedImage glow(Color c, int r)
	{
		final BufferedImage img = Gfx.newImage(r * 2, r * 2);
		final Graphics2D g = img.createGraphics();
		g.setPaint(new RadialGradientPaint(new Point2D.Float(r, r), r, new float[]{0f, 0.35f, 1f},
			new Color[]{Gfx.alpha(Gfx.lighter(c, 0.3f), 200), Gfx.alpha(c, 90), Gfx.alpha(c, 0)}));
		g.fillRect(0, 0, r * 2, r * 2);
		g.dispose();
		return img;
	}

	private static BufferedImage rays(Color c, int n, int r)
	{
		final BufferedImage img = Gfx.newImage(r * 2, r * 2);
		final Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setPaint(new RadialGradientPaint(new Point2D.Float(r, r), r, new float[]{0f, 0.25f, 1f},
			new Color[]{Gfx.alpha(Gfx.lighter(c, 0.5f), 230), Gfx.alpha(c, 140), Gfx.alpha(c, 0)}));
		for (int i = 0; i < n; i++)
		{
			final double a = Math.PI * 2 * i / n;
			final double half = Math.PI / n * (i % 2 == 0 ? 0.45 : 0.25);
			final Path2D p = new Path2D.Double();
			p.moveTo(r, r);
			p.lineTo(r + Math.cos(a - half) * r, r + Math.sin(a - half) * r);
			p.lineTo(r + Math.cos(a + half) * r, r + Math.sin(a + half) * r);
			p.closePath();
			g.fill(p);
		}
		g.dispose();
		return img;
	}
}
