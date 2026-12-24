package com.clogpopupultra.render;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;

/**
 * Screen-wide confetti for page completions and pets. Stateless: each piece's path is a function of time and its index.
 */
public final class Confetti
{
	private static final int PIECES = 110;
	private static final double LENGTH = 5.5;

	private Confetti()
	{
	}

	public static boolean isActive(double t)
	{
		return t < LENGTH;
	}

	/**
	 * @param w, h screen size
	 * @param t    seconds since the popup opened
	 */
	public static void paint(Graphics2D g, int w, int h, TierColors colors, boolean rainbow, double t, float alpha)
	{
		if (t < 0.2 || t > LENGTH)
		{
			return;
		}
		final Graphics2D gg = (Graphics2D) g.create();
		try
		{
			gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			final double fade = Math.min(1, (LENGTH - t) / 1.2);
			final Color[] palette = {colors.getPrimary(), Gfx.lighter(colors.getGlow(), 0.5f), Color.WHITE,
				colors.isCustom() ? colors.getText() : new Color(0xFFD54A), colors.getSecondary()};
			final double unit = Math.max(4, h / 160.0);
			for (int i = 0; i < PIECES; i++)
			{
				final double start = 0.2 + hash(i) * 0.9;
				final double age = t - start;
				if (age < 0)
				{
					continue;
				}
				// Thrown up from two cannons at the bottom corners, then falling with drag and sway.
				final boolean left = i % 2 == 0;
				final double x0 = left ? w * 0.05 : w * 0.95;
				final double vx = (left ? 1 : -1) * w * (0.12 + hash(i + 31) * 0.3);
				final double vy = -h * (0.9 + hash(i + 57) * 0.6);
				final double gravity = h * 1.1;
				final double drag = 1 - Math.exp(-age * 1.6);
				final double x = x0 + vx * drag / 1.6 + Math.sin(age * (2 + hash(i + 3) * 3) + i) * unit * 3;
				final double y = h + vy * drag / 1.6 + 0.5 * gravity * age * age * 0.35;
				if (y > h + 20 || x < -20 || x > w + 20)
				{
					continue;
				}
				final Color c = rainbow && !colors.isCustom() ? Color.getHSBColor((float) ((i * 0.077 + t * 0.2) % 1), 0.65f, 1f)
					: palette[i % palette.length];
				final AffineTransform at = gg.getTransform();
				gg.translate(x, y);
				gg.rotate(age * (3 + hash(i + 9) * 6) + i);
				// Flip effect: squash one axis over time like a tumbling paper.
				gg.scale(1, Math.abs(Math.cos(age * (4 + hash(i + 11) * 4))) + 0.15);
				Gfx.composite(gg, (float) (alpha * fade));
				gg.setColor(c);
				gg.fill(new Rectangle2D.Double(-unit, -unit * 0.5, unit * 2, unit));
				gg.setTransform(at);
			}
		}
		finally
		{
			gg.dispose();
		}
	}

	private static double hash(int i)
	{
		final double v = Math.sin(i * 12.9898 + 78.233) * 43758.5453;
		return v - Math.floor(v);
	}
}
