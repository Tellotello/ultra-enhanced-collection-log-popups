package com.clogpopupultra.render;

import com.clogpopupultra.RarityTier;
import com.clogpopupultra.data.LuckMath;
import com.clogpopupultra.model.PopupModel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Building blocks the designs share: medallions, stat tiles, chips, bars. All drawn in base coordinates. */
final class Parts
{
	static final Color LUCKY = new Color(0x3DDC84);
	static final Color NEUTRAL = new Color(0xF4D03F);
	static final Color DRY = new Color(0xFF5A4F);

	private Parts()
	{
	}

	/** A round medallion with a tier-coloured ring and glow, and the icon upscaled in the middle. */
	static void medallion(Graphics2D g, PopupModel m, Style s, int cx, int cy, int r, int iconScale)
	{
		final RarityTier t = m.getTier();
		g.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy), r,
			new float[]{0f, 0.55f, 1f},
			new Color[]{Gfx.alpha(t.getPrimary(), 120), Gfx.alpha(t.getSecondary(), 60), Gfx.alpha(Color.BLACK, 140)}));
		g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
		g.setStroke(new BasicStroke(3f));
		g.setPaint(new GradientPaint(cx, cy - r, Gfx.lighter(t.getPrimary(), 0.35f), cx, cy + r, t.getSecondary()));
		g.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
		g.setStroke(new BasicStroke(1f));
		g.setColor(Gfx.alpha(t.getPrimary(), 90));
		g.draw(new Ellipse2D.Double(cx - r + 7, cy - r + 7, (r - 7) * 2, (r - 7) * 2));
		// Tick marks around the ring, like a dial.
		for (int i = 0; i < 24; i++)
		{
			final double a = Math.PI * 2 * i / 24;
			final double r1 = r - (i % 6 == 0 ? 6 : 3);
			g.setColor(Gfx.alpha(t.getPrimary(), i % 6 == 0 ? 200 : 110));
			g.draw(new java.awt.geom.Line2D.Double(cx + Math.cos(a) * r1, cy + Math.sin(a) * r1,
				cx + Math.cos(a) * (r - 1), cy + Math.sin(a) * (r - 1)));
		}
		icon(g, m.getIcon(), s, cx, cy, iconScale);
	}

	/** The item sprite upscaled by a whole factor and centred on cx,cy, with a soft shadow below it. */
	static void icon(Graphics2D g, BufferedImage icon, Style s, int cx, int cy, int scale)
	{
		if (icon == null)
		{
			return;
		}
		final BufferedImage big = IconScaler.scale(icon, scale, s.isSmoothIcons());
		final BufferedImage shadow = IconScaler.silhouette(big, new Color(0, 0, 0, 110));
		final int x = cx - big.getWidth() / 2;
		final int y = cy - big.getHeight() / 2;
		final Object old = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
		g.drawImage(shadow, x + scale, y + scale * 2, null);
		g.drawImage(big, x, y, null);
		if (old != null)
		{
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, old);
		}
	}

	/** A dark tile with a small caption above a bigger value. */
	static void statTile(Graphics2D g, Style s, RarityTier t, int x, int y, int w, int h, String label, String value,
		Color valueColor)
	{
		g.setColor(new Color(0, 0, 0, 120));
		g.fill(Gfx.round(x, y, w, h, 4));
		g.setColor(Gfx.alpha(t.getPrimary(), 70));
		g.setStroke(new BasicStroke(1f));
		g.draw(Gfx.round(x + 0.5, y + 0.5, w - 1, h - 1, 4));
		Gfx.textCentered(g, label, x + w / 2, y + 17, s.small(16f), Gfx.TEXT_DIM);
		final Font vf = Gfx.fit(g, value, s.getBold(), new float[]{24f, 16f}, w - 8);
		Gfx.textCentered(g, value, x + w / 2, y + h - 10, vf, valueColor);
	}

	/** A small pill with a label, e.g. "PET" or "PAGE COMPLETE". Returns its width. */
	static int chip(Graphics2D g, Style s, int x, int y, String label, Color c)
	{
		final Font f = s.small(16f);
		final int w = g.getFontMetrics(f).stringWidth(label) + 14;
		g.setColor(Gfx.alpha(Gfx.darker(c, 0.6f), 220));
		g.fill(Gfx.round(x, y, w, 18, 9));
		g.setColor(c);
		g.setStroke(new BasicStroke(1f));
		g.draw(Gfx.round(x + 0.5, y + 0.5, w - 1, 17, 8.5));
		Gfx.text(g, label, x + 7, y + 14, f, Gfx.lighter(c, 0.4f));
		return w;
	}

	/** The badges a model earns, in display order. */
	static List<String[]> badges(PopupModel m)
	{
		final List<String[]> out = new ArrayList<>();
		if (m.isPet())
		{
			out.add(new String[]{"PET", "pet"});
		}
		if (m.isPageComplete())
		{
			out.add(new String[]{"PAGE COMPLETE", "complete"});
		}
		else if (m.isFirstOnPage())
		{
			out.add(new String[]{"NEW PAGE", "first"});
		}
		if (m.hasDropChance() && m.hasKillCount() && LuckMath.ratesUsed(m.getDropChance(), m.getKillCount()) < 0.25)
		{
			out.add(new String[]{"SPOON", "spoon"});
		}
		if (m.isPreview())
		{
			out.add(new String[]{"PREVIEW", "preview"});
		}
		return out;
	}

	static Color badgeColor(String kind, RarityTier t)
	{
		switch (kind)
		{
			case "pet":
				return RarityTier.PET.getPrimary();
			case "complete":
				return new Color(0x3DDC84);
			case "first":
				return new Color(0x5BC0FF);
			case "spoon":
				return new Color(0xFFD54A);
			default:
				return new Color(0x9A9A9A);
		}
	}

	/** Draws the badges centred on cx. */
	static void badgesCentered(Graphics2D g, Style s, PopupModel m, int cx, int y)
	{
		final List<String[]> b = badges(m);
		if (b.isEmpty())
		{
			return;
		}
		final Font f = s.small(16f);
		int total = -6;
		for (String[] x : b)
		{
			total += g.getFontMetrics(f).stringWidth(x[0]) + 14 + 6;
		}
		int x = cx - total / 2;
		for (String[] it : b)
		{
			x += chip(g, s, x, y, it[0], badgeColor(it[1], m.getTier())) + 6;
		}
	}

	/** Plain progress bar with a darker track. */
	static void bar(Graphics2D g, int x, int y, int w, int h, double frac, Color fill)
	{
		g.setColor(new Color(0, 0, 0, 150));
		g.fill(Gfx.round(x, y, w, h, h / 2.0));
		final int fw = (int) Math.round(w * Math.max(0, Math.min(1, frac)));
		if (fw > 0)
		{
			g.setPaint(new GradientPaint(x, y, Gfx.lighter(fill, 0.3f), x, y + h, Gfx.darker(fill, 0.25f)));
			g.fill(Gfx.round(x, y, Math.max(h, fw), h, h / 2.0));
		}
		g.setColor(new Color(255, 255, 255, 40));
		g.setStroke(new BasicStroke(1f));
		g.draw(Gfx.round(x + 0.5, y + 0.5, w - 1, h - 1, h / 2.0));
	}

	/**
	 * The luck meter: green (lucky, left) to red (dry, right), with a marker where this drop landed among all
	 * players. Position = share of players who would already have it at this kill count.
	 */
	static void luckBar(Graphics2D g, Style s, PopupModel m, int x, int y, int w)
	{
		final double had = LuckMath.chanceWithin(m.getDropChance(), m.getKillCount());
		final int h = 12;
		g.setPaint(new LinearGradientPaint(x, 0, x + w, 0, new float[]{0f, 0.5f, 1f},
			new Color[]{LUCKY, NEUTRAL, DRY}, MultipleGradientPaint.CycleMethod.NO_CYCLE));
		g.fill(Gfx.round(x, y, w, h, h / 2.0));
		g.setColor(new Color(0, 0, 0, 90));
		g.setStroke(new BasicStroke(1f));
		g.draw(Gfx.round(x + 0.5, y + 0.5, w - 1, h - 1, h / 2.0));
		// Quartile ticks.
		g.setColor(new Color(0, 0, 0, 80));
		for (int i = 1; i < 4; i++)
		{
			g.fillRect(x + w * i / 4, y + 2, 1, h - 4);
		}
		final int mx = x + (int) Math.round(w * had);
		final Path2D tri = new Path2D.Double();
		tri.moveTo(mx, y + h + 1);
		tri.lineTo(mx - 7, y + h + 10);
		tri.lineTo(mx + 7, y + h + 10);
		tri.closePath();
		g.setColor(Color.WHITE);
		g.fill(tri);
		g.setColor(Color.BLACK);
		g.draw(tri);
		g.setColor(Color.WHITE);
		g.fillRect(mx - 1, y - 3, 3, h + 6);
		g.setColor(Color.BLACK);
		g.drawRect(mx - 2, y - 4, 4, h + 7);
	}

	static Color luckColor(PopupModel m)
	{
		final double had = LuckMath.chanceWithin(m.getDropChance(), m.getKillCount());
		return had < 0.5 ? Gfx.mix(LUCKY, NEUTRAL, (float) (had * 2)) : Gfx.mix(NEUTRAL, DRY, (float) ((had - 0.5) * 2));
	}

	/** "Luckier than 82% of players" or "Drier than 64% of players". */
	static String luckSentence(PopupModel m)
	{
		final double had = LuckMath.chanceWithin(m.getDropChance(), m.getKillCount());
		if (had <= 0.5)
		{
			return "Luckier than " + Gfx.percent(100 * (1 - had)) + " of players";
		}
		return "Drier than " + Gfx.percent(100 * had) + " of players";
	}

	/** "0.41x the drop rate" */
	static String ratesSentence(PopupModel m)
	{
		final double used = LuckMath.ratesUsed(m.getDropChance(), m.getKillCount());
		return String.format(used >= 10 ? "%.0fx the drop rate" : "%.2fx the drop rate", used);
	}

	/** Faint speckle so flat fills read as stone or parchment. Same seed, same pattern, every time. */
	static void noise(Graphics2D g, Shape clip, int w, int h, int seed, int alpha)
	{
		final Shape old = g.getClip();
		g.clip(clip);
		final Random r = new Random(seed);
		for (int i = 0; i < w * h / 18; i++)
		{
			final int v = r.nextInt(2) == 0 ? 0 : 255;
			g.setColor(new Color(v, v, v, r.nextInt(alpha + 1)));
			g.fillRect(r.nextInt(w), r.nextInt(h), 1, 1);
		}
		g.setClip(old);
	}

	/** "Bosses  >  Zulrah", or whatever part is known. */
	static String sourceLine(PopupModel m)
	{
		if (m.getPageName() == null)
		{
			return m.getTabName() == null ? "Collection log" : m.getTabName();
		}
		return m.getTabName() == null ? m.getPageName() : m.getTabName() + "  >  " + m.getPageName();
	}

	static String valueText(PopupModel m)
	{
		if (m.getValue() <= 0)
		{
			return "-";
		}
		return Gfx.shortGp(m.getValue()) + (m.isValueIsAlch() ? " HA" : "");
	}

	static Color valueColor(long v)
	{
		// The game's stack colours: yellow below 100K, white to 10M, green above.
		if (v >= 10_000_000)
		{
			return new Color(0x00FF80);
		}
		if (v >= 100_000)
		{
			return Color.WHITE;
		}
		return new Color(0xFFFF00);
	}
}
