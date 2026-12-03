package com.clogpopupultra.render;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.LinearGradientPaint;
import java.awt.Paint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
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

	/** RuneScape Small at its native size, for labels that end up small on screen; null if fonts are unavailable. */
	private static final Font SMALL = smallFont();

	private Gfx()
	{
	}

	private static Font smallFont()
	{
		try
		{
			return net.runelite.client.ui.FontManager.getRunescapeSmallFont().deriveFont(16f);
		}
		catch (RuntimeException | LinkageError e)
		{
			return null;
		}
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

	/**
	 * Draws a string at its real on-screen size. Cards are painted in base coordinates under a scale transform; letting
	 * Java scale pixel fonts mangles them, so the font is instead derived at the device size and drawn without the
	 * scale. Sizes that are whole multiples of the fonts' 16px grid stay hard-edged like the game; any other size is
	 * antialiased so it stays readable. {@code shadow} is the drop shadow offset in device pixels, 0 for none; the
	 * outline flag adds a 1px dark outline.
	 */
	public static void crisp(Graphics2D g, String s, float x, float baseline, Font f, Paint paint, boolean shadow,
		boolean outline)
	{
		if (s == null || s.isEmpty())
		{
			return;
		}
		final AffineTransform t = g.getTransform();
		final Point2D d = t.transform(new Point2D.Float(x, baseline), null);
		final Font df = deviceFont(f, t.getScaleX());
		final float size = df.getSize2D();
		// Draw straight on g with its state saved and restored: cheaper than g.create() per string.
		final Graphics2D gg = g;
		final Paint oldPaint = g.getPaint();
		final Font oldFont = g.getFont();
		final Object oldAa = g.getRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING);
		final Object oldFm = g.getRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS);
		try
		{
			gg.setTransform(IDENTITY);
			final boolean native16 = size % 16 == 0;
			gg.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
				native16 ? RenderingHints.VALUE_TEXT_ANTIALIAS_OFF : RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			gg.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
			gg.setFont(df);
			final int px = Math.round((float) d.getX());
			final int py = Math.round((float) d.getY());
			final int o = Math.max(1, Math.round(size / 16f));
			final int alpha = paint instanceof Color ? Math.min(230, ((Color) paint).getAlpha()) : 230;
			gg.setColor(alpha == 230 ? SHADOW_230 : new Color(0, 0, 0, alpha));
			if (outline)
			{
				final int w = Math.max(1, Math.round(size / 32f));
				for (int ox = -w; ox <= w; ox++)
				{
					for (int oy = -w; oy <= w; oy++)
					{
						if (ox != 0 || oy != 0)
						{
							gg.drawString(s, px + ox, py + oy);
						}
					}
				}
			}
			if (shadow)
			{
				gg.drawString(s, px + o, py + o);
			}
			gg.setPaint(toDevice(paint, t));
			gg.drawString(s, px, py);
		}
		finally
		{
			g.setTransform(t);
			g.setPaint(oldPaint);
			g.setFont(oldFont);
			if (oldAa != null)
			{
				g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, oldAa);
			}
			if (oldFm != null)
			{
				g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, oldFm);
			}
		}
	}

	/**
	 * The font a string is really drawn in at scale {@code sx}: the base font at the device size, or the game's own small
	 * font for labels that would land at ~11-14px, where a scaled font is soft and the small one is pixel-sharp at its
	 * native 16px. It is wider than the font it stands in for, so measure text with {@link #width}.
	 */
	private static Font deviceFont(Font f, double sx)
	{
		final float size = Math.max(6, Math.round(f.getSize2D() * (float) sx));
		if (f.getSize2D() <= 16.5f && size >= 10.5f && size < 14.5f && SMALL != null)
		{
			return SMALL;
		}
		return derived(f, size);
	}

	/** The width of {@code s} as {@link #crisp} draws it on {@code g}, in g's (unscaled) coordinates. */
	public static int width(Graphics2D g, String s, Font f)
	{
		if (s == null || s.isEmpty())
		{
			return 0;
		}
		final double sx = g.getTransform().getScaleX();
		if (sx <= 0)
		{
			return g.getFontMetrics(f).stringWidth(s);
		}
		final Font df = deviceFont(f, sx);
		// Measured with crisp's own antialiasing: sizes off the 16px grid are drawn smoothed, which spaces letters differently.
		final FontRenderContext frc = df.getSize2D() % 16 == 0 ? FRC_SHARP : FRC_SMOOTH;
		return (int) Math.ceil(df.getStringBounds(s, frc).getWidth() / sx);
	}

	private static final FontRenderContext FRC_SHARP = new FontRenderContext(null, false, false);
	private static final FontRenderContext FRC_SMOOTH = new FontRenderContext(null, true, false);
	private static final AffineTransform IDENTITY = new AffineTransform();
	private static final Color SHADOW_230 = new Color(0, 0, 0, 230);
	/** Derived fonts by name, style and size: deriving one per string is slow, and only a handful of sizes exist. */
	private static final java.util.Map<String, Font> FONTS = new java.util.concurrent.ConcurrentHashMap<>();

	static Font derived(Font f, float size)
	{
		if (f.getSize2D() == size)
		{
			return f;
		}
		return FONTS.computeIfAbsent(f.getName() + "|" + f.getStyle() + "|" + size, k -> f.deriveFont(size));
	}

	/** Gradient paints are defined in base coordinates; move them to device space with the text. */
	private static Paint toDevice(Paint p, AffineTransform t)
	{
		if (p instanceof GradientPaint)
		{
			final GradientPaint gp = (GradientPaint) p;
			return new GradientPaint(t.transform(gp.getPoint1(), null), gp.getColor1(), t.transform(gp.getPoint2(), null),
				gp.getColor2(), gp.isCyclic());
		}
		if (p instanceof LinearGradientPaint)
		{
			final LinearGradientPaint lp = (LinearGradientPaint) p;
			return new LinearGradientPaint(t.transform(lp.getStartPoint(), null), t.transform(lp.getEndPoint(), null),
				lp.getFractions(), lp.getColors(), lp.getCycleMethod());
		}
		return p;
	}

	/** Draws text with the game's drop shadow; returns its width in base units. */
	public static int text(Graphics2D g, String s, int x, int baseline, Font f, Color c)
	{
		if (s == null || s.isEmpty())
		{
			return 0;
		}
		crisp(g, s, x, baseline, f, c, true, false);
		return width(g, s, f);
	}

	public static void textCentered(Graphics2D g, String s, int cx, int baseline, Font f, Color c)
	{
		text(g, s, cx - width(g, s, f) / 2, baseline, f, c);
	}

	public static void textRight(Graphics2D g, String s, int right, int baseline, Font f, Color c)
	{
		text(g, s, right - width(g, s, f), baseline, f, c);
	}

	/** Text filled with a vertical gradient (top to bottom), with the shadow underneath. */
	public static void gradientText(Graphics2D g, String s, int x, int baseline, Font f, Color top, Color bottom)
	{
		final FontMetrics fm = g.getFontMetrics(f);
		crisp(g, s, x, baseline, f, new GradientPaint(0, baseline - fm.getAscent() * 0.8f, top, 0, baseline, bottom),
			true, false);
	}

	/**
	 * Letter-spaced, all-caps caption centred on cx that always fits {@code maxWidth}: spacing shrinks first, then the
	 * font, then the text is cut.
	 */
	public static void caption(Graphics2D g, String s, int cx, int baseline, Font f, Color c, int spacing, int maxWidth)
	{
		Font font = f;
		int sp = spacing;
		while (spacedWidth(g, s, font, sp) > maxWidth && sp > 0)
		{
			sp--;
		}
		while (spacedWidth(g, s, font, sp) > maxWidth && font.getSize2D() > 12)
		{
			font = derived(font, font.getSize2D() - 2);
		}
		String text = s;
		while (spacedWidth(g, text, font, sp) > maxWidth && text.length() > 2)
		{
			text = text.substring(0, text.length() - 2) + ".";
		}
		spacedCentered(g, text, cx, baseline, font, c, sp);
	}

	/** Like {@link #caption} but left-aligned. */
	public static void captionLeft(Graphics2D g, String s, int x, int baseline, Font f, Color c, int spacing, int maxWidth)
	{
		final int w = Math.min(maxWidth, spacedWidth(g, s, f, spacing));
		caption(g, s, x + w / 2, baseline, f, c, spacing, maxWidth);
	}

	/** Text shrunk to fit {@code maxWidth} (down to 12pt), then cut with "..." if it still doesn't. */
	public static String fitText(Graphics2D g, String s, Font f, int maxWidth)
	{
		if (s == null || width(g, s, f) <= maxWidth)
		{
			return s;
		}
		String t = s;
		while (t.length() > 1 && width(g, t + "...", f) > maxWidth)
		{
			t = t.substring(0, t.length() - 1);
		}
		return t.trim() + "...";
	}

	/** Width of text with extra spacing between letters. */
	public static int spacedWidth(Graphics2D g, String s, Font f, int spacing)
	{
		int w = 0;
		for (int i = 0; i < s.length(); i++)
		{
			w += width(g, s.substring(i, i + 1), f);
		}
		return w + Math.max(0, s.length() - 1) * spacing;
	}

	/** Letter-spaced text centred on cx, for small all-caps captions. */
	public static void spacedCentered(Graphics2D g, String s, int cx, int baseline, Font f, Color c, int spacing)
	{
		int x = cx - spacedWidth(g, s, f, spacing) / 2;
		for (int i = 0; i < s.length(); i++)
		{
			final String ch = s.substring(i, i + 1);
			text(g, ch, x, baseline, f, c);
			x += width(g, ch, f) + spacing;
		}
	}

	/** Letter-spaced text from x; returns its width. */
	public static int spaced(Graphics2D g, String s, int x, int baseline, Font f, Color c, int spacing)
	{
		final int x0 = x;
		for (int i = 0; i < s.length(); i++)
		{
			final String ch = s.substring(i, i + 1);
			text(g, ch, x, baseline, f, c);
			x += width(g, ch, f) + spacing;
		}
		return x - x0;
	}

	/** The largest of {@code sizes} (descending) at which {@code s} fits in {@code maxWidth}. */
	public static Font fit(Graphics2D g, String s, Font base, float[] sizes, int maxWidth)
	{
		Font f = base;
		for (float size : sizes)
		{
			f = derived(base, size);
			if (width(g, s, f) <= maxWidth)
			{
				return f;
			}
		}
		return f;
	}

	/** Greedy word wrap into at most {@code maxLines} lines; the last line is cut with "..." if needed. */
	public static List<String> wrap(Graphics2D g, String s, Font f, int maxWidth, int maxLines)
	{
		final List<String> lines = new ArrayList<>();
		final String[] words = s.split(" ");
		StringBuilder line = new StringBuilder();
		for (String w : words)
		{
			final String candidate = line.length() == 0 ? w : line + " " + w;
			if (width(g, candidate, f) <= maxWidth || line.length() == 0)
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
			while (last.length() > 1 && width(g, last + "...", f) > maxWidth)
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
