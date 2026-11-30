package com.clogpopupultra.render;

import java.awt.Color;
import java.awt.image.BufferedImage;

/**
 * Upscales the game's tiny 36x32 item sprites. Pixel mode is plain nearest neighbour; smooth mode runs the EPX
 * (Scale2x) pixel-art filter, which rounds off diagonal staircases without blurring. Done once per popup, never per
 * frame.
 */
public final class IconScaler
{
	private IconScaler()
	{
	}

	/**
	 * @param factor whole-number scale; smooth mode uses Scale2x passes for the powers of two in it and nearest
	 *               neighbour for the rest
	 */
	public static BufferedImage scale(BufferedImage src, int factor, boolean smooth)
	{
		if (src == null || factor <= 1)
		{
			return src;
		}
		BufferedImage img = toArgb(src);
		int remaining = factor;
		if (smooth)
		{
			while (remaining % 2 == 0)
			{
				img = scale2x(img);
				remaining /= 2;
			}
		}
		return remaining > 1 ? nearest(img, remaining) : img;
	}

	/** Copies the image so pixel access is cheap and the source (the client's cached sprite) is never changed. */
	static BufferedImage toArgb(BufferedImage src)
	{
		final BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
		out.getGraphics().drawImage(src, 0, 0, null);
		return out;
	}

	static BufferedImage nearest(BufferedImage src, int f)
	{
		final int w = src.getWidth();
		final int h = src.getHeight();
		final int[] in = src.getRGB(0, 0, w, h, null, 0, w);
		final int[] out = new int[w * f * h * f];
		for (int y = 0; y < h * f; y++)
		{
			for (int x = 0; x < w * f; x++)
			{
				out[y * w * f + x] = in[(y / f) * w + x / f];
			}
		}
		final BufferedImage img = new BufferedImage(w * f, h * f, BufferedImage.TYPE_INT_ARGB);
		img.setRGB(0, 0, w * f, h * f, out, 0, w * f);
		return img;
	}

	/** EPX / Scale2x by Andrea Mazzoleni: each pixel becomes four, copying a neighbour where two neighbours agree. */
	static BufferedImage scale2x(BufferedImage src)
	{
		final int w = src.getWidth();
		final int h = src.getHeight();
		final int[] in = src.getRGB(0, 0, w, h, null, 0, w);
		final int ow = w * 2;
		final int[] out = new int[ow * h * 2];
		for (int y = 0; y < h; y++)
		{
			for (int x = 0; x < w; x++)
			{
				final int p = in[y * w + x];
				final int a = y > 0 ? in[(y - 1) * w + x] : p;
				final int b = x < w - 1 ? in[y * w + x + 1] : p;
				final int c = x > 0 ? in[y * w + x - 1] : p;
				final int d = y < h - 1 ? in[(y + 1) * w + x] : p;
				int e0 = p;
				int e1 = p;
				int e2 = p;
				int e3 = p;
				if (c == a && c != d && a != b)
				{
					e0 = a;
				}
				if (a == b && a != c && b != d)
				{
					e1 = b;
				}
				if (d == c && d != b && c != a)
				{
					e2 = c;
				}
				if (b == d && b != a && d != c)
				{
					e3 = d;
				}
				final int o = (y * 2) * ow + x * 2;
				out[o] = e0;
				out[o + 1] = e1;
				out[o + ow] = e2;
				out[o + ow + 1] = e3;
			}
		}
		final BufferedImage img = new BufferedImage(ow, h * 2, BufferedImage.TYPE_INT_ARGB);
		img.setRGB(0, 0, ow, h * 2, out, 0, ow);
		return img;
	}

	/** A copy of the sprite in one flat colour, for silhouettes (locked slots) and glow outlines. */
	public static BufferedImage silhouette(BufferedImage src, Color c)
	{
		final int w = src.getWidth();
		final int h = src.getHeight();
		final int[] px = src.getRGB(0, 0, w, h, null, 0, w);
		final int rgb = c.getRGB() & 0xFFFFFF;
		for (int i = 0; i < px.length; i++)
		{
			final int a = (px[i] >>> 24) * c.getAlpha() / 255;
			px[i] = (a << 24) | rgb;
		}
		final BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		out.setRGB(0, 0, w, h, px, 0, w);
		return out;
	}
}
