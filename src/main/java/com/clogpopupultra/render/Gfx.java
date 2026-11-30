package com.clogpopupultra.render;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Drawing helpers shared by the designs. Text is drawn the way the game draws it: pixel fonts without antialiasing and
 * a 1px black drop shadow, scaled with the font size so it stays crisp at large sizes.
 */
public final class Gfx
{
	public static final Color SHADOW = new Color(0, 0, 0, 220);
	/** The game's interface orange, used for titles in its own windows. */
	public static final Color OSRS_ORANGE = new Color(0xFF981F);
	public static final Color OSRS_YELLOW = new Color(0xFFFF00);
	public static final Color OSRS_GREEN = new Color(0x0DC10D);
	public static final Color OSRS_RED = new Color(0xFF0000);
	public static final Color TEXT_LIGHT = new Color(0xF2EDE2);
	public static final Color TEXT_DIM = new Color(0xA9A091);

	private Gfx()
	{
	}

	public static BufferedImage newImage(int w, int h)
	{
		return new BufferedImage(Math.max(1, w), Math.max(1, h), BufferedImage.TYPE_INT_ARGB);
	}

	/** Shapes antialiased, text not (pixel fonts look best hard-edged). */
	public static void hints(Graphics2D g)
	{
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
	}

	/** Shadow offset that grows with the font: 1px at 16pt, 2px at 32pt, 3px at 48pt. */
	private static int shadowOffset(Font f)
	{
		return Math.max(1, Math.round(f.getSize2D() / 16f));
	}

	/** Draws text with the game's drop shadow; returns its width. */
	public static int text(Graphics2D g, String s, int x, int baseline, Font f, Color c)
	{
		if (s == null || s.isEmpty())
		{
			return 0;
		}
		g.setFont(f);
		final int o = shadowOffset(f);
		g.setColor(new Color(0, 0, 0, Math.min(220, c.getAlpha())));
		g.drawString(s, x + o, baseline + o);
		g.setColor(c);
		g.drawString(s, x, baseline);
		return g.getFontMetrics().stringWidth(s);
	}

	public static void textCentered(Graphics2D g, String s, int cx, int baseline, Font f, Color c)
	{
		g.setFont(f);
		text(g, s, cx - g.getFontMetrics().stringWidth(s) / 2, baseline, f, c);
	}

	public static void textRight(Graphics2D g, String s, int right, int baseline, Font f, Color c)
	{
		g.setFont(f);
		text(g, s, right - g.getFontMetrics().stringWidth(s), baseline, f, c);
	}

	/** Text filled with a vertical gradient (top to bottom), with the shadow underneath. */
	public static void gradientText(Graphics2D g, String s, int x, int baseline, Font f, Color top, Color bottom)
	{
		g.setFont(f);
		final FontMetrics fm = g.getFontMetrics();
		final int o = shadowOffset(f);
		g.setColor(SHADOW);
		g.drawString(s, x + o, baseline + o);
		g.setPaint(new GradientPaint(0, baseline - fm.getAscent() * 0.8f, top, 0, baseline, bottom));
		g.drawString(s, x, baseline);
		g.setPaint(null);
	}

	public static void gradientTextCentered(Graphics2D g, String s, int cx, int baseline, Font f, Color top, Color bottom)
	{
		g.setFont(f);
		gradientText(g, s, cx - g.getFontMetrics().stringWidth(s) / 2, baseline, f, top, bottom);
	}

	/** Width of text with extra spacing between letters. */
	public static int spacedWidth(Graphics2D g, String s, Font f, int spacing)
	{
		return g.getFontMetrics(f).stringWidth(s) + Math.max(0, s.length() - 1) * spacing;
	}

	/** Letter-spaced text centred on cx, for small all-caps captions. */
	public static void spacedCentered(Graphics2D g, String s, int cx, int baseline, Font f, Color c, int spacing)
	{
		int x = cx - spacedWidth(g, s, f, spacing) / 2;
		final FontMetrics fm = g.getFontMetrics(f);
		for (int i = 0; i < s.length(); i++)
		{
			final String ch = s.substring(i, i + 1);
			text(g, ch, x, baseline, f, c);
			x += fm.stringWidth(ch) + spacing;
		}
	}

	public static void spaced(Graphics2D g, String s, int x, int baseline, Font f, Color c, int spacing)
	{
		final FontMetrics fm = g.getFontMetrics(f);
		for (int i = 0; i < s.length(); i++)
		{
			final String ch = s.substring(i, i + 1);
			text(g, ch, x, baseline, f, c);
			x += fm.stringWidth(ch) + spacing;
		}
	}

	/** The largest of {@code sizes} (descending) at which {@code s} fits in {@code maxWidth}. */
	public static Font fit(Graphics2D g, String s, Font base, float[] sizes, int maxWidth)
	{
		Font f = base;
		for (float size : sizes)
		{
			f = base.deriveFont(size);
			if (g.getFontMetrics(f).stringWidth(s) <= maxWidth)
			{
				return f;
			}
		}
		return f;
	}

	/** Greedy word wrap into at most {@code maxLines} lines; the last line is cut with "..." if needed. */
	public static List<String> wrap(Graphics2D g, String s, Font f, int maxWidth, int maxLines)
	{
		final FontMetrics fm = g.getFontMetrics(f);
		final List<String> lines = new ArrayList<>();
		final String[] words = s.split(" ");
		StringBuilder line = new StringBuilder();
		for (String w : words)
		{
			final String candidate = line.length() == 0 ? w : line + " " + w;
			if (fm.stringWidth(candidate) <= maxWidth || line.length() == 0)
			{
				line = new StringBuilder(candidate);
			}
			else
			{
				lines.add(line.toString());
				line = new StringBuilder(w);
			}
		}
		lines.add(line.toString());
		if (lines.size() > maxLines)
		{
			final List<String> cut = new ArrayList<>(lines.subList(0, maxLines));
			String last = cut.get(maxLines - 1);
			while (last.length() > 1 && fm.stringWidth(last + "...") > maxWidth)
			{
				last = last.substring(0, last.length() - 1);
			}
			cut.set(maxLines - 1, last + "...");
			return cut;
		}
		return lines;
	}

	public static Color alpha(Color c, int a)
	{
		return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a)));
	}

	public static Color alpha(Color c, float a)
	{
		return alpha(c, Math.round(a * 255));
	}

	/** Mix two colours, t=0 gives a, t=1 gives b. */
	public static Color mix(Color a, Color b, float t)
	{
		t = Math.max(0, Math.min(1, t));
		return new Color(
			Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
			Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
			Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t),
			Math.round(a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t));
	}

	public static Color darker(Color c, float t)
	{
		return mix(c, Color.BLACK, t);
	}

	public static Color lighter(Color c, float t)
	{
		return mix(c, Color.WHITE, t);
	}

	public static Shape round(double x, double y, double w, double h, double r)
	{
		return new RoundRectangle2D.Double(x, y, w, h, r * 2, r * 2);
	}

	/** A rectangle with its corners cut at 45 degrees, the shape of the game's stone buttons and banners. */
	public static Shape chamfer(double x, double y, double w, double h, double c)
	{
		final Path2D p = new Path2D.Double();
		p.moveTo(x + c, y);
		p.lineTo(x + w - c, y);
		p.lineTo(x + w, y + c);
		p.lineTo(x + w, y + h - c);
		p.lineTo(x + w - c, y + h);
		p.lineTo(x + c, y + h);
		p.lineTo(x, y + h - c);
		p.lineTo(x, y + c);
		p.closePath();
		return p;
	}

	/** A small four-pointed star, used for sparkles and frame ornaments. */
	public static Shape star(double cx, double cy, double r, double inner)
	{
		final Path2D p = new Path2D.Double();
		for (int i = 0; i < 8; i++)
		{
			final double a = Math.PI / 4 * i - Math.PI / 2;
			final double rr = i % 2 == 0 ? r : r * inner;
			final double px = cx + Math.cos(a) * rr;
			final double py = cy + Math.sin(a) * rr;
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
		return p;
	}

	public static void composite(Graphics2D g, float alpha)
	{
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0, Math.min(1, alpha))));
	}

	/** 950, 12.5K, 3.21M, 1.05B. */
	public static String shortGp(long v)
	{
		if (v >= 1_000_000_000L)
		{
			return trim(v / 1e9) + "B";
		}
		if (v >= 1_000_000L)
		{
			return trim(v / 1e6) + "M";
		}
		if (v >= 10_000L)
		{
			return trim(v / 1e3) + "K";
		}
		return String.format("%,d", v);
	}

	private static String trim(double d)
	{
		if (d >= 100)
		{
			return String.format("%.0f", d);
		}
		if (d >= 10)
		{
			return String.format("%.1f", d);
		}
		return String.format("%.2f", d);
	}

	public static String number(long v)
	{
		return String.format("%,d", v);
	}

	public static String date(long millis)
	{
		return new SimpleDateFormat("d MMM yyyy", Locale.ENGLISH).format(new Date(millis));
	}

	public static String time(long millis)
	{
		return new SimpleDateFormat("HH:mm", Locale.ENGLISH).format(new Date(millis));
	}

	public static String percent(double p)
	{
		if (p >= 99.5)
		{
			return ">99%";
		}
		if (p > 0 && p < 0.1)
		{
			return "<0.1%";
		}
		return String.format(p >= 10 ? "%.0f%%" : "%.1f%%", p);
	}
}
