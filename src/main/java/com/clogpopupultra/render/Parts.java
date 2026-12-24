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
	// Green and red, nudged toward teal and a darker vermilion so the two ends still differ for colourblind players (a
	// pure green and red both read as olive to them).
	static final Color LUCKY = new Color(0x2CCFD2);
	static final Color NEUTRAL = new Color(0xF4D03F);
	static final Color DRY = new Color(0xD8432A);
	/** Shown on the first few popups ever, so nobody is stuck behind one. */
	static final String CLOSE_HINT = "Click to close";

	private Parts()
	{
	}

	/** A round medallion with a tier-coloured ring and glow, and the icon upscaled in the middle. */
	static void medallion(Graphics2D g, PopupModel m, Style s, int cx, int cy, int r, int iconScale)
	{
		final TierColors t = s.colors(m.getTier());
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
		final BufferedImage[] pair = scaledWithShadow(icon, scale, s.isSmoothIcons());
		final BufferedImage big = pair[0];
		final BufferedImage shadow = pair[1];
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

	/**
	 * Upscaled icon and its shadow, cached by the sprite's pixels: the same sprite is not scaled twice, and a sprite
	 * that finishes loading later (new pixels) is scaled again. Weak keys, so popups that are gone free their icons.
	 */
	private static final java.util.Map<BufferedImage, java.util.Map<String, BufferedImage[]>> ICONS =
		java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

	static BufferedImage[] scaledWithShadow(BufferedImage icon, int scale, boolean smooth)
	{
		final int w = icon.getWidth();
		final int h = icon.getHeight();
		final int[] px = icon.getRGB(0, 0, w, h, null, 0, w);
		final String key = java.util.Arrays.hashCode(px) + ":" + scale + ":" + smooth;
		return ICONS.computeIfAbsent(icon, k -> new java.util.concurrent.ConcurrentHashMap<>()).computeIfAbsent(key, k ->
		{
			final BufferedImage big = IconScaler.scale(icon, scale, smooth);
			return new BufferedImage[]{big, IconScaler.silhouette(big, new Color(0, 0, 0, 110))};
		});
	}

	/** A pill with a label, e.g. "PAGE COMPLETE", 22 high. Returns its width. */
	static int chip(Graphics2D g, Style s, int x, int y, String label, Color c)
	{
		final Font f = s.bold(16f);
		final int w = Gfx.spacedWidth(g, label, f, 1) + 18;
		g.setColor(Gfx.alpha(Gfx.darker(c, 0.65f), 230));
		g.fill(Gfx.round(x, y, w, 22, 11));
		g.setColor(c);
		g.setStroke(new BasicStroke(1f));
		g.draw(Gfx.round(x + 0.5, y + 0.5, w - 1, 21, 10.5));
		Gfx.spaced(g, label, x + 9, y + 16, f, Gfx.lighter(c, 0.45f), 1);
		return w;
	}

	/** The badges a model earns, in display order. */
	static List<String[]> badges(PopupModel m)
	{
		final List<String[]> out = new ArrayList<>();
		if (m.isPageComplete())
		{
			out.add(new String[]{"PAGE COMPLETE", "complete"});
		}
		else if (m.isFirstOnPage())
		{
			out.add(new String[]{"NEW PAGE", "first"});
		}
		if (m.hasLuck() && LuckMath.ratesUsed(m.getDropChance(), m.getKillCount()) < 0.25)
		{
			out.add(new String[]{"SPOON", "spoon"});
		}
		if (m.isPreview())
		{
			out.add(new String[]{"PREVIEW", "preview"});
		}
		return out;
	}

	static Color badgeColor(Style s, String kind)
	{
		switch (kind)
		{
			case "pet":
				return s.colors(RarityTier.PET).getText();
			case "complete":
				return new Color(0x3DDC84);
			case "first":
				return new Color(0x5BC0FF);
			case "spoon":
			case "record":
				return new Color(0xFFD54A);
			default:
				return new Color(0x9A9A9A);
		}
	}

	/** Draws the badges centred on cx. */
	static void badgesCentered(Graphics2D g, Style s, PopupModel m, int cx, int y)
	{
		chipsCentered(g, s, badges(m), cx, y);
	}

	/** Chips ({label, kind} pairs, see {@link #badgeColor}) side by side, centred on cx. */
	static void chipsCentered(Graphics2D g, Style s, List<String[]> b, int cx, int y)
	{
		if (b.isEmpty())
		{
			return;
		}
		final Font f = s.bold(16f);
		int total = -10;
		for (String[] x : b)
		{
			total += Gfx.spacedWidth(g, x[0], f, 1) + 18 + 10;
		}
		int x = cx - total / 2;
		for (String[] it : b)
		{
			x += chip(g, s, x, y, it[0], badgeColor(s, it[1])) + 10;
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
	static void luckBar(Graphics2D g, Style s, PopupModel m, int x, int y, int w, int h)
	{
		final double had = LuckMath.chanceWithin(m.getDropChance(), m.getKillCount());
		g.setPaint(new LinearGradientPaint(x, 0, x + w, 0, new float[]{0f, (float) LuckMath.ON_RATE, 1f},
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
		tri.lineTo(mx - h * 0.6, y + h * 1.8);
		tri.lineTo(mx + h * 0.6, y + h * 1.8);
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
		final double on = LuckMath.ON_RATE;
		return had < on ? Gfx.mix(LUCKY, NEUTRAL, (float) (had / on)) : Gfx.mix(NEUTRAL, DRY, (float) ((had - on) / (1 - on)));
	}

	/**
	 * "Luckier than 82% of players" before the drop rate, "Drier than 64% of players" after it; "at 190k" where the
	 * raids before may have had another one.
	 */
	static String luckSentence(PopupModel m)
	{
		return luckShort(m) + (m.getRaidOdds() == null ? " of players" : " at " + m.getRaidOdds().getShortAt());
	}

	/** The same, short enough for a panel line: "Luckier than 81%". */
	static String luckShort(PopupModel m)
	{
		final double had = LuckMath.chanceWithin(m.getDropChance(), m.getKillCount());
		return LuckMath.lucky(m.getDropChance(), m.getKillCount()) ? "Luckier than " + Gfx.percent(100 * (1 - had)) : "Drier than " + Gfx.percent(100 * had);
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
		// One small speckle tile, made once and repeated: same look as scattering pixels over the card, a fraction
		// of the cost.
		final BufferedImage tile = NOISE.computeIfAbsent(seed * 1000 + alpha, k -> noiseTile(seed, alpha));
		final java.awt.Paint old = g.getPaint();
		g.setPaint(new java.awt.TexturePaint(tile, new java.awt.geom.Rectangle2D.Double(0, 0, NOISE_TILE, NOISE_TILE)));
		g.fill(clip);
		g.setPaint(old);
	}

	private static final int NOISE_TILE = 96;
	private static final java.util.Map<Integer, BufferedImage> NOISE = new java.util.concurrent.ConcurrentHashMap<>();

	private static BufferedImage noiseTile(int seed, int alpha)
	{
		final BufferedImage img = Gfx.newImage(NOISE_TILE, NOISE_TILE);
		final Random r = new Random(seed);
		for (int i = 0; i < NOISE_TILE * NOISE_TILE / 18; i++)
		{
			final int v = r.nextInt(2) == 0 ? 0 : 255;
			img.setRGB(r.nextInt(NOISE_TILE), r.nextInt(NOISE_TILE), (r.nextInt(alpha + 1) << 24) | (v << 16) | (v << 8) | v);
		}
		return img;
	}

	/** A drop chance on this popup, e.g. "1/12.5"; whole on a raid's page. */
	static String rate(PopupModel m, double chance)
	{
		return "raid".equals(m.getCountUnit()) ? LuckMath.formatRaidRate(chance) : LuckMath.formatRate(chance);
	}

	/** "1/512", "1/137 at 190k points", "~1/27 per raid", "1/24.4 per run", "Guaranteed" or "1/43 to 1/129"; null without a rate. */
	static String rateText(PopupModel m)
	{
		if (!m.hasDropChance())
		{
			// Several monsters drop it at different rates and the one killed is not known.
			return m.hasRateRange()
				? LuckMath.formatRate(m.getRateHigh()) + " to " + LuckMath.formatRate(m.getRateLow()) : null;
		}
		if (m.getDropChance() >= 1)
		{
			return "Guaranteed";
		}
		return (m.isRateEstimated() ? "~" : "") + rate(m, m.getDropChance())
			+ (m.getRaidOdds() != null ? " at " + m.getRaidOdds().getAt() : "kill".equals(m.getRatePer()) ? "" : " per " + m.getRatePer());
	}

	/** "1 kill", "1,400 kills", or raids on a raid's page. */
	static String count(PopupModel m, long n)
	{
		return Gfx.number(n) + " " + m.getCountUnit() + (n == 1 ? "" : "s");
	}

	/** "~1/512", and where the rate changes every raid what it holds for: "1/137 at 190k". */
	static String shortRate(PopupModel m)
	{
		return (m.isRateEstimated() ? "~" : "") + rate(m, m.getDropChance())
			+ (m.getRaidOdds() == null ? "" : " at " + m.getRaidOdds().getShortAt());
	}

	/** "1,400 kills past rate" or "200 kills early"; null without luck. */
	static String pastRate(PopupModel m)
	{
		if (!m.hasLuck())
		{
			return null;
		}
		final int diff = m.getKillCount() - (int) Math.round(1 / m.getDropChance());
		return diff <= 0 ? count(m, -diff) + " early" : count(m, diff) + " past rate";
	}

	/**
	 * The page's slots in log order, except that when only the first {@code visible} fit, the new slot takes the last
	 * visible place so it is always on show.
	 */
	static List<PopupModel.PageSlot> shown(PopupModel m, int visible)
	{
		final List<PopupModel.PageSlot> list = m.getPageSlots();
		if (list == null || visible <= 0 || list.size() <= visible)
		{
			return list;
		}
		for (int i = visible; i < list.size(); i++)
		{
			if (list.get(i).getItemId() == m.getItemId())
			{
				final List<PopupModel.PageSlot> out = new ArrayList<>(list);
				out.add(visible - 1, out.remove(i));
				return out;
			}
		}
		return list;
	}

	/**
	 * A page slot's sprite drawn at any size (smaller than the 36x32 sprite, for slot strips), centred on cx,cy. Missing
	 * slots fade like in the game; when progress is unknown every slot stays bright.
	 */
	static void slotIcon(Graphics2D g, PopupModel m, PopupModel.PageSlot slot, int cx, int cy, int w, int h)
	{
		if (slot.getIcon() == null)
		{
			return;
		}
		final boolean isNew = slot.getItemId() == m.getItemId();
		final Graphics2D ig = (Graphics2D) g.create();
		if (!isNew && m.hasPageProgress() && !slot.isObtained())
		{
			Gfx.composite(ig, 0.25f);
		}
		ig.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		ig.drawImage(slot.getIcon(), cx - w / 2, cy - h / 2, w, h, null);
		ig.dispose();
	}

	/** "Bosses  >  Zulrah", or whatever part is known. */
	/** "37 Spiked Turoth kills this trip", for a monster with no kill count (Slayer); null otherwise. */
	static String trip(PopupModel m)
	{
		if (m.hasKillCount() || !m.hasSession())
		{
			return null;
		}
		return Gfx.number(m.getSessionKills()) + (m.getDropSource() == null ? "" : " " + m.getDropSource())
			+ (m.getSessionKills() == 1 ? " kill" : " kills") + " this trip";
	}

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
