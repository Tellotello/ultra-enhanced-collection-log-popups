package com.clogpopupultra.render;

import com.clogpopupultra.data.LuckMath;
import com.clogpopupultra.model.PopupModel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.MultipleGradientPaint;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * "Grand showcase (classic)": the first showcase layout, kept for players who prefer it. A stage for the middle of
 * the screen. The item floats over a glowing pedestal inside a turning rune circle; its name types itself in, with
 * the kill count as the headline under it. Left: the drop (rate, luck meter and curve, records). Right: the page with
 * every slot. Bottom: trip, value, log slot and tab tiles.
 * <p>
 * At 100% every string uses the game fonts' own sizes (16, 32 and 48 px), so text is as crisp as the game's.
 */
public class ClassicShowcaseDesign implements PopupDesign
{
	static final int W = 760;
	static final int H = 496;
	private static final int CX = W / 2;
	private static final int HERO_Y = 286;
	private static final int HERO_R = 76;
	private static final int PED_Y = 360;

	private static final int PANEL_Y = 136;
	private static final int PANEL_H = 268;
	private static final int PANEL_W = 214;
	private static final int LEFT_X = 24;
	private static final int RIGHT_X = W - 24 - PANEL_W;
	private static final int PAD = 14;
	private static final int ROW0 = PANEL_Y + 52;

	private static final int TILE_Y = 414;
	private static final int TILE_H = 66;
	private static final int TILE_GAP = 10;

	private static final int LUCK_Y = ROW0 + 60;
	private static final int CURVE_Y = LUCK_Y + 60;
	private static final int CURVE_H = 40;
	private static final int SLOTS_Y = ROW0 + 84;

	@Override
	public int width(PopupModel m)
	{
		return W;
	}

	@Override
	public int height(PopupModel m)
	{
		return H;
	}

	@Override
	public Shape outline(PopupModel m)
	{
		return Gfx.chamfer(0, 0, W, H, 20);
	}

	@Override
	public Point iconCenter(PopupModel m)
	{
		return new Point(CX, HERO_Y);
	}

	@Override
	public int iconRadius(PopupModel m)
	{
		return HERO_R;
	}

	@Override
	public float revealSeconds()
	{
		return 1.8f;
	}

	@Override
	public boolean liveHero()
	{
		return true;
	}

	@Override
	public int heroScale()
	{
		return 4;
	}

	@Override
	public boolean grandEffects()
	{
		return true;
	}

	@Override
	public void paint(Graphics2D g, PopupModel m, Style s)
	{
		paintBackground(g, m, s);
		paintContent(g, m, s, 1f);
	}

	// ---------------------------------------------------------------- background

	@Override
	public void paintBackground(Graphics2D g, PopupModel m, Style s)
	{
		final TierColors t = s.colors(m.getTier());
		final Shape body = outline(m);
		final float bg = s.getBackgroundOpacity() / 100f;

		g.setPaint(new GradientPaint(0, 0, Gfx.alpha(Gfx.darker(t.getSecondary(), 0.8f), bg),
			0, H, Gfx.alpha(new Color(0x07060A), bg)));
		g.fill(body);
		g.setPaint(new RadialGradientPaint(new Point2D.Float(CX, HERO_Y), 290, new float[]{0f, 0.5f, 1f},
			new Color[]{Gfx.alpha(t.getSecondary(), 0.55f * bg), Gfx.alpha(t.getSecondary(), 0.15f * bg),
				Gfx.alpha(t.getSecondary(), 0f)}));
		g.fill(body);
		Parts.noise(g, body, W, H, 23, 18);

		g.setStroke(new BasicStroke(3f));
		g.setPaint(new GradientPaint(0, 0, Gfx.lighter(t.getPrimary(), 0.45f), 0, H, t.getSecondary()));
		g.draw(Gfx.chamfer(1.5, 1.5, W - 3, H - 3, 19));
		g.setStroke(new BasicStroke(1f));
		g.setColor(Gfx.alpha(t.getPrimary(), 100));
		g.draw(Gfx.chamfer(9.5, 9.5, W - 19, H - 19, 14));
		corners(g, t);
		crest(g, t, CX, 3, 14);

		// Pedestal.
		g.setPaint(new RadialGradientPaint(new Point2D.Float(CX, PED_Y), 118, new float[]{0f, 1f},
			new Color[]{Gfx.alpha(t.getPrimary(), 110), Gfx.alpha(t.getPrimary(), 0)}));
		g.fill(new Ellipse2D.Double(CX - 118, PED_Y - 24, 236, 48));
		g.setColor(new Color(0, 0, 0, 120));
		g.fill(new Ellipse2D.Double(CX - 82, PED_Y - 11, 164, 22));
		g.setStroke(new BasicStroke(2f));
		g.setColor(Gfx.alpha(t.getPrimary(), 210));
		g.draw(new Ellipse2D.Double(CX - 82, PED_Y - 11, 164, 22));
		g.setStroke(new BasicStroke(1f));
		g.setColor(Gfx.alpha(t.getPrimary(), 90));
		g.draw(new Ellipse2D.Double(CX - 100, PED_Y - 16, 200, 32));

		panel(g, s, t, LEFT_X, "THE DROP");
		panel(g, s, t, RIGHT_X, "THE PAGE");
		final int n = tileKinds(m).size();
		for (int i = 0; i < n; i++)
		{
			tile(g, t, tileX(i, n), tileW(n));
		}
	}

	/** What the bottom row shows, left to right. Nothing that repeats the header or the panels (the date is up top). */
	private enum TileKind
	{
		TRIP, VALUE, LOG, TAB
	}

	private static List<TileKind> tileKinds(PopupModel m)
	{
		final List<TileKind> k = new ArrayList<>();
		if (m.hasTrip())
		{
			k.add(TileKind.TRIP);
		}
		// A GE price says something; an untradeable's alchemy value rarely does.
		if (m.isPet() || m.getValue() > 0 && !m.isValueIsAlch())
		{
			k.add(TileKind.VALUE);
		}
		// The game fills its slot counters in later in some sessions: a tile with nothing to count is left out.
		if (m.hasLogProgress())
		{
			k.add(TileKind.LOG);
		}
		if (m.hasTabProgress() && m.getTabName() != null)
		{
			k.add(TileKind.TAB);
		}
		return k;
	}

	private static int tileW(int n)
	{
		return (W - 48 - (n - 1) * TILE_GAP) / Math.max(1, n);
	}

	private static int tileX(int i, int n)
	{
		return 24 + i * (tileW(n) + TILE_GAP);
	}

	private static void corners(Graphics2D g, TierColors t)
	{
		g.setColor(t.getPrimary());
		g.setStroke(new BasicStroke(2f));
		final int l = 26;
		final int i = 16;
		final int[][] cs = {{i, i, 1, 1}, {W - i, i, -1, 1}, {i, H - i, 1, -1}, {W - i, H - i, -1, -1}};
		for (int[] c : cs)
		{
			g.draw(new Line2D.Double(c[0], c[1] + c[3] * 7, c[0], c[1] + c[3] * l));
			g.draw(new Line2D.Double(c[0] + c[2] * 7, c[1], c[0] + c[2] * l, c[1]));
			g.fill(Gfx.star(c[0], c[1], 5, 0.3));
		}
		g.setStroke(new BasicStroke(1f));
	}

	/** A cut gem on the frame with thin wings either side. */
	private static void crest(Graphics2D g, TierColors t, int cx, int cy, int r)
	{
		g.setPaint(new LinearGradientPaint(cx - 140, 0, cx + 140, 0, new float[]{0f, 0.5f, 1f},
			new Color[]{Gfx.alpha(t.getPrimary(), 0), t.getPrimary(), Gfx.alpha(t.getPrimary(), 0)},
			MultipleGradientPaint.CycleMethod.NO_CYCLE));
		g.fillRect(cx - 140, cy - 1, 280, 2);
		final Path2D gem = diamond(cx, cy, r);
		g.setColor(new Color(0x0B0A0D));
		g.fill(gem);
		g.setPaint(new GradientPaint(cx, cy - r, Gfx.lighter(t.getPrimary(), 0.6f), cx, cy + r, t.getSecondary()));
		g.fill(diamond(cx, cy, r * 0.62));
		g.setColor(Gfx.lighter(t.getPrimary(), 0.3f));
		g.setStroke(new BasicStroke(1.5f));
		g.draw(gem);
		g.setStroke(new BasicStroke(1f));
	}

	private static Path2D diamond(double cx, double cy, double r)
	{
		final Path2D p = new Path2D.Double();
		p.moveTo(cx, cy - r);
		p.lineTo(cx + r * 0.8, cy);
		p.lineTo(cx, cy + r);
		p.lineTo(cx - r * 0.8, cy);
		p.closePath();
		return p;
	}

	private static void panel(Graphics2D g, Style s, TierColors t, int x, String title)
	{
		g.setColor(new Color(0, 0, 0, 125));
		g.fill(Gfx.chamfer(x, PANEL_Y, PANEL_W, PANEL_H, 8));
		g.setColor(Gfx.alpha(t.getPrimary(), 80));
		g.draw(Gfx.chamfer(x + 0.5, PANEL_Y + 0.5, PANEL_W - 1, PANEL_H - 1, 8));
		final Font f = s.bold(16f);
		g.setColor(t.getPrimary());
		g.fill(Gfx.star(x + PAD + 2, PANEL_Y + 21, 5, 0.35));
		Gfx.spaced(g, title, x + PAD + 12, PANEL_Y + 27, f, Gfx.lighter(t.getPrimary(), 0.55f), 2);
		final int tw = Gfx.spacedWidth(g, title, f, 2);
		g.setPaint(new GradientPaint(x + PAD + 20 + tw, 0, Gfx.alpha(t.getPrimary(), 160), x + PANEL_W - PAD, 0,
			Gfx.alpha(t.getPrimary(), 0)));
		g.fillRect(x + PAD + 20 + tw, PANEL_Y + 21, PANEL_W - 2 * PAD - 20 - tw, 1);
	}

	private static void tile(Graphics2D g, TierColors t, int x, int w)
	{
		g.setColor(new Color(0, 0, 0, 125));
		g.fill(Gfx.chamfer(x, TILE_Y, w, TILE_H, 7));
		g.setColor(Gfx.alpha(t.getPrimary(), 70));
		g.draw(Gfx.chamfer(x + 0.5, TILE_Y + 0.5, w - 1, TILE_H - 1, 7));
		g.setPaint(new LinearGradientPaint(x, 0, x + w, 0, new float[]{0f, 0.5f, 1f},
			new Color[]{Gfx.alpha(t.getPrimary(), 0), t.getPrimary(), Gfx.alpha(t.getPrimary(), 0)},
			MultipleGradientPaint.CycleMethod.NO_CYCLE));
		g.fillRect(x + 8, TILE_Y, w - 16, 2);
	}

	// ---------------------------------------------------------------- content

	@Override
	public void paintContent(Graphics2D g, PopupModel m, Style s, float reveal)
	{
		final TierColors t = s.colors(m.getTier());
		final float r = clamp(reveal);
		final float count = ease(clamp((r - 0.15f) / 0.75f));

		Gfx.caption(g, m.isPreview() ? "PREVIEW - NEW COLLECTION LOG SLOT" : "NEW COLLECTION LOG SLOT", CX, 36,
			s.bold(16f), Gfx.OSRS_ORANGE, 2, 330);
		corner(g, m, s);
		title(g, m, s, clamp(r / 0.55f));
		ribbon(g, s, t, alpha(r, 0.25f, 0.5f));
		headline(g, m, s, alpha(r, 0.3f, 0.6f), count);

		drop(g, m, s, count);
		page(g, m, s, count);
		tiles(g, m, s, count);

		final Graphics2D b = (Graphics2D) g.create();
		Gfx.composite(b, alpha(r, 0.6f, 0.9f));
		Parts.badgesCentered(b, s, m, CX, 382);
		b.dispose();
	}

	/** Name and world top left, date and time top right, like a trophy plate. */
	private static void corner(Graphics2D g, PopupModel m, Style s)
	{
		final Font f = s.bold(16f);
		final String left = m.isCloseHint() ? Parts.CLOSE_HINT : (m.getPlayerName() != null ? m.getPlayerName() : "")
			+ (m.getWorld() > 0 ? (m.getPlayerName() != null ? " - " : "") + "W" + m.getWorld() : "");
		if (!left.isEmpty())
		{
			Gfx.text(g, Gfx.fitText(g, left, f, 170), 32, 36, f, Gfx.TEXT_DIM);
		}
		Gfx.textRight(g, Gfx.date(m.getTimestampMillis()) + " " + Gfx.time(m.getTimestampMillis()), W - 32, 36, f,
			Gfx.TEXT_DIM);
	}

	/** The name in big metallic letters, typed in left to right. */
	private static void title(Graphics2D g, PopupModel m, Style s, float r)
	{
		final TierColors t = s.colors(m.getTier());
		final int maxW = W - 200;
		final Font f = Gfx.fit(g, m.getItemName(), s.getBold(), new float[]{48f, 40f, 32f}, maxW);
		final String name = Gfx.fitText(g, m.getItemName(), f, maxW);
		final FontMetrics fm = g.getFontMetrics(f);
		final int x0 = CX - Gfx.width(g, name, f) / 2;
		final int base = 86;
		final LinearGradientPaint metal = metal(t, base, fm.getAscent());
		final int n = name.length();
		for (int i = 0; i < n; i++)
		{
			final float a = clamp(r * (n + 4) / 4f - i / 4f);
			if (a <= 0)
			{
				break;
			}
			final Graphics2D cg = (Graphics2D) g.create();
			Gfx.composite(cg, a);
			Gfx.crisp(cg, name.substring(i, i + 1), x0 + Gfx.width(g, name.substring(0, i), f),
				base - Math.round((1 - a) * 8), f, metal, true, true);
			cg.dispose();
		}
		final float ra = clamp(r * 1.5f - 0.5f);
		if (ra > 0)
		{
			final int gap = Gfx.width(g, name, f) / 2 + 18;
			final int len = Math.round(70 * ra);
			for (int side = -1; side <= 1; side += 2)
			{
				final int sx = CX + side * gap;
				g.setPaint(new GradientPaint(sx, 0, t.getPrimary(), sx + side * len, 0, Gfx.alpha(t.getPrimary(), 0)));
				g.fillRect(Math.min(sx, sx + side * len), base - 16, len, 2);
				g.setColor(Gfx.lighter(t.getPrimary(), 0.4f));
				g.fill(Gfx.star(sx, base - 15, 5, 0.3));
			}
		}
	}

	private static LinearGradientPaint metal(TierColors t, int base, int ascent)
	{
		return new LinearGradientPaint(0, base - ascent * 0.8f, 0, base, new float[]{0f, 0.45f, 0.55f, 1f},
			new Color[]{Color.WHITE, Gfx.lighter(t.getPrimary(), 0.6f), Gfx.lighter(t.getText(), 0.2f),
				Gfx.lighter(t.getPrimary(), 0.75f)}, MultipleGradientPaint.CycleMethod.NO_CYCLE);
	}

	/** Tier name on a ribbon with notched tails. */
	private static void ribbon(Graphics2D g, Style s, TierColors t, float a)
	{
		if (a <= 0)
		{
			return;
		}
		final Graphics2D rg = (Graphics2D) g.create();
		Gfx.composite(rg, a);
		final String label = t.getLabel().toUpperCase();
		final Font f = s.bold(16f);
		final int w = Gfx.spacedWidth(rg, label, f, 3) + 56;
		final int x = CX - w / 2;
		final int y = 98;
		final int h = 24;
		for (int side = -1; side <= 1; side += 2)
		{
			final Path2D tail = new Path2D.Double();
			final int tx = side < 0 ? x - 6 : x + w + 6;
			tail.moveTo(tx, y + 5);
			tail.lineTo(tx + side * 28, y + 5);
			tail.lineTo(tx + side * 20, y + 5 + h / 2.0);
			tail.lineTo(tx + side * 28, y + 5 + h);
			tail.lineTo(tx, y + 5 + h);
			tail.closePath();
			rg.setColor(Gfx.darker(t.getSecondary(), 0.35f));
			rg.fill(tail);
			rg.setColor(Gfx.alpha(t.getPrimary(), 170));
			rg.draw(tail);
		}
		final Shape band = Gfx.chamfer(x, y, w, h, 5);
		rg.setPaint(new GradientPaint(0, y, Gfx.lighter(t.getSecondary(), 0.15f), 0, y + h, Gfx.darker(t.getSecondary(), 0.3f)));
		rg.fill(band);
		rg.setColor(Gfx.lighter(t.getPrimary(), 0.3f));
		rg.draw(band);
		Gfx.spacedCentered(rg, label, CX, y + 18, f, Color.WHITE, 3);
		rg.dispose();
	}

	/** The kill count as a headline, counting up; the source line when there is no count. */
	private static void headline(Graphics2D g, PopupModel m, Style s, float a, float c)
	{
		if (a <= 0)
		{
			return;
		}
		final Graphics2D hg = (Graphics2D) g.create();
		Gfx.composite(hg, a);
		if (m.hasKillCount())
		{
			final String label = (m.getKillCountLabel() == null ? "KILL COUNT" : m.getKillCountLabel()).toUpperCase();
			Gfx.caption(hg, label, CX, 146, s.bold(16f), Gfx.TEXT_LIGHT, 2, PANEL_W + 60);
			final Font f = s.bold(48f);
			final String n = Gfx.number(Math.max(1, Math.round(m.getKillCount() * c)));
			final FontMetrics fm = hg.getFontMetrics(f);
			Gfx.crisp(hg, n, CX - Gfx.width(hg, n, f) / 2f, 190, f, metal(s.colors(m.getTier()), 190, fm.getAscent()), true, true);
		}
		else
		{
			Gfx.caption(hg, Parts.sourceLine(m).toUpperCase(), CX, 160, s.bold(16f), Gfx.TEXT_LIGHT, 2, PANEL_W + 60);
		}
		hg.dispose();
	}

	private static void drop(Graphics2D g, PopupModel m, Style s, float c)
	{
		final int x = LEFT_X + PAD;
		final int w = PANEL_W - 2 * PAD;
		final Font label = s.bold(16f);
		Gfx.text(g, "DROP RATE", x, ROW0, label, Gfx.TEXT_DIM);
		if (!m.hasDropChance())
		{
			final String range = Parts.rateText(m);
			final String big = range == null ? "No fixed rate" : range;
			final String why = range == null ? "Rewards, shops and minigames have no per-kill rate."
				: m.getRateNote() != null ? m.getRateNote() : "Depends on what it came from.";
			Gfx.text(g, big, x, ROW0 + 34, Gfx.fit(g, big, s.getBold(), new float[]{32f, 24f, 16f}, w), Gfx.TEXT_LIGHT);
			int ly = ROW0 + 60;
			for (String l : Gfx.wrap(g, why, label, w, 3))
			{
				Gfx.text(g, l, x, ly, label, Gfx.TEXT_DIM);
				ly += 18;
			}
			footer(g, m, s, x, w);
			return;
		}
		final int lw = Gfx.width(g, "DROP RATE", label) + 10;
		final String src = m.getRaidOdds() != null ? "at " + m.getRaidOdds().getAt() : m.isRateEstimated() ? "estimate" : "run".equals(m.getRatePer()) ? "per run" : m.getDropSource();
		if (src != null)
		{
			Gfx.textRight(g, Gfx.fitText(g, src, label, w - lw), x + w, ROW0, label,
				m.isRateEstimated() || m.getRaidOdds() != null ? new Color(0xFFD54A) : Gfx.TEXT_DIM);
		}
		final String rate = (m.isRateEstimated() ? "~" : "") + Parts.rate(m, m.getDropChance());
		Gfx.text(g, rate, x, ROW0 + 34, Gfx.fit(g, rate, s.getBold(), new float[]{32f, 24f, 16f}, w), Color.WHITE);
		if (!m.hasLuck())
		{
			final String why = m.getDropChance() >= 1
				? "Guaranteed once its condition is met, so luck doesn't apply."
				: "No kill count seen.";
			int ly = LUCK_Y;
			for (String l : Gfx.wrap(g, why, label, w, 3))
			{
				Gfx.text(g, l, x, ly, label, Gfx.TEXT_DIM);
				ly += 18;
			}
			footer(g, m, s, x, w);
			return;
		}
		final Color lc = Parts.luckColor(m);
		Gfx.text(g, "LUCK", x, LUCK_Y, label, Gfx.TEXT_DIM);
		final String verdict = LuckMath.verdict(m.getDropChance(), m.getKillCount());
		Gfx.textRight(g, verdict, x + w, LUCK_Y, label, lc);
		final PopupModel slid = m.toBuilder().killCount(Math.max(1, Math.round(m.getKillCount() * c))).build();
		Parts.luckBar(g, s, slid, x, LUCK_Y + 9, w, 12);
		Gfx.text(g, Gfx.width(g, Parts.luckSentence(m), label) > w ? Parts.luckShort(m) : Parts.luckSentence(m), x, LUCK_Y + 50, label, Gfx.TEXT_LIGHT);
		curve(g, m, s, x, CURVE_Y, w, CURVE_H, c);
		footer(g, m, s, x, w);
	}

	/** Expected kill count, dry streak and record, at the bottom of the drop panel. */
	private static void footer(Graphics2D g, PopupModel m, Style s, int x, int w)
	{
		final Font f = s.bold(16f);
		final List<String[]> lines = new ArrayList<>();
		if (m.hasLuck())
		{
			final int expected = (int) Math.round(1 / m.getDropChance());
			final int diff = m.getKillCount() - expected;
			lines.add(new String[]{Parts.pastRate(m),
				diff <= 0 ? "lucky" : "dry"});
		}
		if (m.isNewRecord())
		{
			lines.add(new String[]{"NEW RAREST SLOT EVER", "record"});
		}
		else if (m.getKillsSinceLastSlot() >= 0)
		{
			lines.add(new String[]{Parts.count(m, m.getKillsSinceLastSlot()) + " since last slot", "dim"});
		}
		else if (m.getRecordName() != null && !Double.isNaN(m.getRecordChance()))
		{
			lines.add(new String[]{"Rarest: " + m.getRecordName(), "dim"});
		}
		int y = PANEL_Y + PANEL_H - 12 - (lines.size() - 1) * 19;
		for (String[] l : lines)
		{
			final Color c;
			switch (l[1])
			{
				case "lucky":
					c = Parts.LUCKY;
					break;
				case "dry":
					c = Parts.DRY;
					break;
				case "record":
					c = new Color(0xFFD54A);
					break;
				default:
					c = Gfx.TEXT_DIM;
			}
			Gfx.text(g, Gfx.fitText(g, l[0], f, w), x, y, f, c);
			y += 19;
		}
	}

	/** Share of players with the drop by each kill count, drawn left to right. */
	private static void curve(Graphics2D g, PopupModel m, Style s, int x, int y, int w, int h, float c)
	{
		final double p = m.getDropChance();
		final int kc = m.getKillCount();
		final double maxK = curveMax(m);
		final Path2D area = new Path2D.Double();
		final Path2D line = new Path2D.Double();
		area.moveTo(x, y + h);
		final int steps = 50;
		final int drawn = Math.round(steps * c);
		double lx = x;
		for (int i = 0; i <= drawn; i++)
		{
			lx = x + w * (double) i / steps;
			final double ly = y + h - h * LuckMath.chanceWithin(p, (int) Math.round(maxK * i / steps));
			area.lineTo(lx, ly);
			if (i == 0)
			{
				line.moveTo(lx, ly);
			}
			else
			{
				line.lineTo(lx, ly);
			}
		}
		area.lineTo(lx, y + h);
		area.closePath();
		g.setColor(new Color(255, 255, 255, 14));
		g.fillRect(x, y, w, h);
		g.setPaint(new GradientPaint(0, y, Gfx.alpha(s.colors(m.getTier()).getPrimary(), 130), 0, y + h,
			Gfx.alpha(s.colors(m.getTier()).getPrimary(), 10)));
		g.fill(area);
		g.setStroke(new BasicStroke(1.5f));
		g.setColor(Gfx.lighter(s.colors(m.getTier()).getPrimary(), 0.35f));
		g.draw(line);
		g.setStroke(new BasicStroke(1f));
		final double kx = x + w * Math.min(1, kc / maxK);
		if (c >= 1 || kx <= lx)
		{
			final double ky = y + h - h * LuckMath.chanceWithin(p, kc);
			g.setColor(new Color(255, 255, 255, 140));
			g.draw(new Line2D.Double(kx, y, kx, y + h));
			g.setColor(Parts.luckColor(m));
			g.fill(new Ellipse2D.Double(kx - 4, ky - 4, 8, 8));
			g.setColor(Color.WHITE);
			g.draw(new Ellipse2D.Double(kx - 4, ky - 4, 8, 8));
		}
	}

	private static double curveMax(PopupModel m)
	{
		return Math.max(Math.log(0.05) / Math.log1p(-m.getDropChance()), m.getKillCount() * 1.15);
	}

	private static void page(Graphics2D g, PopupModel m, Style s, float c)
	{
		final int x = RIGHT_X + PAD;
		final int w = PANEL_W - 2 * PAD;
		final Font label = s.bold(16f);
		if (m.getTabName() != null)
		{
			Gfx.text(g, m.getTabName().toUpperCase(), x, ROW0, label, Gfx.TEXT_DIM);
		}
		final String name = m.getPageName() == null ? "Unknown page" : m.getPageName();
		final Font nf = Gfx.fit(g, name, s.getBold(), new float[]{32f, 24f, 16f}, w);
		Gfx.text(g, Gfx.fitText(g, name, nf, w), x, ROW0 + 30, nf, Gfx.OSRS_ORANGE);
		if (m.getPageTotal() > 0)
		{
			final boolean known = m.hasPageProgress();
			final double before = known ? (m.getPageObtained() - 1) / (double) m.getPageTotal() : 0;
			final double after = known ? m.getPageObtained() / (double) m.getPageTotal() : 0;
			Gfx.text(g, "OBTAINED", x, ROW0 + 56, label, Gfx.TEXT_DIM);
			final Color oc = !known ? Color.WHITE
				: m.getPageObtained() >= m.getPageTotal() ? Gfx.OSRS_GREEN : Gfx.OSRS_YELLOW;
			Gfx.textRight(g, known ? m.getPageObtained() + " / " + m.getPageTotal() : "? / " + m.getPageTotal(), x + w,
				ROW0 + 56, label, oc);
			Parts.bar(g, x, ROW0 + 63, w, 8, before + (after - before) * c,
				m.isPageComplete() ? Parts.LUCKY : s.colors(m.getTier()).getGlow());
		}
		slots(g, m, s, c);
	}

	/** Slot grid geometry, shared by painting and hover. */
	private static final class Grid
	{
		final List<Rectangle> cells = new ArrayList<>();
		int shown;
		int iconScale = 1;
		Rectangle more;
	}

	private static Grid grid(PopupModel m)
	{
		final Grid gr = new Grid();
		final List<PopupModel.PageSlot> list = m.getPageSlots();
		if (list == null || list.isEmpty())
		{
			return gr;
		}
		final int x = RIGHT_X + PAD - 6;
		final int w = PANEL_W - 2 * PAD + 12;
		final int y = SLOTS_Y;
		final int h = PANEL_Y + PANEL_H - 6 - y;
		// Biggest cells that fit every slot: 2x icons for small pages, then 1x at shrinking spacing.
		final int[][] sizes = {{76, 66, 2}, {50, 44, 1}, {40, 38, 1}, {40, 34, 1}};
		int cw = 40;
		int ch = 34;
		for (int[] sz : sizes)
		{
			if ((w / sz[0]) * (h / sz[1]) >= list.size())
			{
				cw = sz[0];
				ch = sz[1];
				gr.iconScale = sz[2];
				break;
			}
		}
		final int cols = Math.max(1, w / cw);
		final int rows = Math.max(1, h / ch);
		final boolean overflow = list.size() > cols * rows;
		gr.shown = overflow ? cols * rows - 1 : list.size();
		final int usedCols = Math.min(cols, list.size());
		final int ox = x + (w - usedCols * cw) / 2;
		for (int i = 0; i < gr.shown; i++)
		{
			gr.cells.add(new Rectangle(ox + (i % cols) * cw, y + (i / cols) * ch, cw, ch));
		}
		if (overflow)
		{
			gr.more = new Rectangle(ox + (gr.shown % cols) * cw, y + (gr.shown / cols) * ch, cw, ch);
		}
		return gr;
	}

	private static void slots(Graphics2D g, PopupModel m, Style s, float c)
	{
		final List<PopupModel.PageSlot> list = m.getPageSlots();
		if (list == null || list.isEmpty())
		{
			return;
		}
		final Grid gr = grid(m);
		final List<PopupModel.PageSlot> shown = Parts.shown(m, gr.shown);
		for (int i = 0; i < gr.shown; i++)
		{
			final PopupModel.PageSlot slot = shown.get(i);
			final Rectangle r = gr.cells.get(i);
			final boolean isNew = slot.getItemId() == m.getItemId();
			g.setColor(new Color(255, 255, 255, 12));
			g.fill(Gfx.round(r.x + 1, r.y + 1, r.width - 2, r.height - 2, 4));
			if (isNew)
			{
				g.setPaint(new RadialGradientPaint(new Point2D.Float((float) r.getCenterX(), (float) r.getCenterY()),
					r.width * 0.8f, new float[]{0f, 1f}, new Color[]{Gfx.alpha(s.colors(m.getTier()).getPrimary(), 0.75f * c),
					Gfx.alpha(s.colors(m.getTier()).getPrimary(), 0f)}));
				g.fillRect(r.x - 8, r.y - 8, r.width + 16, r.height + 16);
				g.setStroke(new BasicStroke(1.5f));
				g.setColor(Gfx.alpha(Gfx.lighter(s.colors(m.getTier()).getPrimary(), 0.4f), c));
				g.draw(Gfx.round(r.x + 1, r.y + 1, r.width - 2, r.height - 2, 4));
				g.setStroke(new BasicStroke(1f));
			}
			if (slot.getIcon() != null)
			{
				final Graphics2D ig = (Graphics2D) g.create();
				if (isNew)
				{
					Gfx.composite(ig, 0.3f + 0.7f * c);
				}
				else if (m.hasPageProgress() && !slot.isObtained())
				{
					// Missing slots fade out like in the game; when progress is unknown every slot stays bright.
					Gfx.composite(ig, 0.25f);
				}
				Parts.icon(ig, slot.getIcon(), s, (int) r.getCenterX(), (int) r.getCenterY(), gr.iconScale);
				ig.dispose();
			}
		}
		if (gr.more != null)
		{
			Gfx.textCentered(g, "+" + (list.size() - gr.shown), (int) gr.more.getCenterX(), (int) gr.more.getCenterY() + 6,
				s.bold(16f), Gfx.TEXT_DIM);
		}
	}

	/** The bottom row, kept quieter than the kill count above it: smaller numbers, softer colours. */
	private static void tiles(Graphics2D g, PopupModel m, Style s, float c)
	{
		final TierColors t = s.colors(m.getTier());
		final List<TileKind> kinds = tileKinds(m);
		final int n = kinds.size();
		final int w = tileW(n);
		for (int i = 0; i < n; i++)
		{
			final int x = tileX(i, n);
			switch (kinds.get(i))
			{
				case TRIP:
					tileText(g, s, x, w, "TRIP - " + duration(m.getSessionMinutes()), "TRIP",
						Parts.count(m, Math.round(m.getSessionKills() * c)), Gfx.TEXT_LIGHT);
					break;
				case VALUE:
					if (m.isPet())
					{
						tileText(g, s, x, w, "VALUE", null, "Priceless", t.getText());
					}
					else
					{
						tileText(g, s, x, w, "GE VALUE", "GE", Gfx.shortGp(Math.round(m.getValue() * (double) c)),
							Parts.valueColor(m.getValue()));
					}
					break;
				case LOG:
					tileText(g, s, x, w, "COLLECTION LOG - " + Gfx.percent(100.0 * m.getLogObtained() / m.getLogTotal()),
						"LOG - " + Gfx.percent(100.0 * m.getLogObtained() / m.getLogTotal()),
						Gfx.number(Math.round(m.getLogObtained() * (0.9 + 0.1 * c))) + "/" + Gfx.number(m.getLogTotal()),
						Gfx.TEXT_LIGHT);
					Parts.bar(g, x + 16, TILE_Y + TILE_H - 10, w - 32, 4,
						m.getLogObtained() / (double) m.getLogTotal() * c, t.getGlow());
					break;
				default:
					tileText(g, s, x, w, m.getTabName().toUpperCase() + " - "
						+ Gfx.percent(100.0 * m.getTabObtained() / m.getTabTotal()), m.getTabName().toUpperCase(),
						m.getTabObtained() + "/" + m.getTabTotal(), Gfx.TEXT_LIGHT);
					Parts.bar(g, x + 16, TILE_Y + TILE_H - 10, w - 32, 4,
						m.getTabObtained() / (double) m.getTabTotal() * c, new Color(0xC9A227));
			}
		}
	}

	private static String duration(int minutes)
	{
		if (minutes < 60)
		{
			return minutes + " MIN";
		}
		return minutes / 60 + "H " + minutes % 60 + "M";
	}

	/**
	 * A tile's caption over its value. Both stay at the game font's own sizes (16 and 32 px) so they are as crisp as the
	 * rest of the card: a caption too wide for the tile switches to its short form rather than a smaller, blurrier font.
	 */
	private static void tileText(Graphics2D g, Style s, int x, int w, String label, String shortLabel, String value, Color c)
	{
		final Font lf = s.bold(16f);
		final int room = w - 24;
		String l = label;
		if (shortLabel != null && Gfx.spacedWidth(g, l, lf, 0) > room)
		{
			l = shortLabel;
		}
		l = Gfx.fitText(g, l, lf, room);
		Gfx.spacedCentered(g, l, x + w / 2, TILE_Y + 23, lf, Gfx.TEXT_DIM, Gfx.spacedWidth(g, l, lf, 1) <= room ? 1 : 0);
		final Font vf = Gfx.fit(g, value, s.getPlain(), new float[]{32f, 16f}, room);
		Gfx.textCentered(g, Gfx.fitText(g, value, vf, room), x + w / 2, TILE_Y + (vf.getSize2D() > 20 ? 50 : 44), vf, c);
	}

	// ---------------------------------------------------------------- hover

	@Override
	public List<Hotspot> hotspots(PopupModel m)
	{
		final List<Hotspot> out = new ArrayList<>();
		final List<PopupModel.PageSlot> list = m.getPageSlots();
		if (list != null && !list.isEmpty())
		{
			final Grid gr = grid(m);
			final List<PopupModel.PageSlot> shown = Parts.shown(m, gr.shown);
			for (int i = 0; i < gr.shown; i++)
			{
				final PopupModel.PageSlot slot = shown.get(i);
				out.add(new Hotspot(gr.cells.get(i), fx -> HoverText.slotLines(m, slot)));
			}
			if (gr.more != null)
			{
				final List<String> rest = new ArrayList<>();
				for (int i = gr.shown; i < list.size() && rest.size() < 12; i++)
				{
					rest.add(shown.get(i).getName());
				}
				out.add(new Hotspot(gr.more, fx -> rest));
			}
		}
		if (m.hasDropChance())
		{
			out.add(new Hotspot(new Rectangle(LEFT_X + PAD, ROW0 - 14, PANEL_W - 2 * PAD, 54), fx -> HoverText.rateLines(m)));
		}
		if (m.hasLuck())
		{
			final double maxK = curveMax(m);
			out.add(new Hotspot(new Rectangle(LEFT_X + PAD, CURVE_Y, PANEL_W - 2 * PAD, CURVE_H), fx ->
			{
				final int k = Math.max(1, (int) Math.round(fx * maxK));
				return Arrays.asList("By " + m.getCountUnit() + " " + Gfx.number(k) + ":",
					Gfx.percent(100 * LuckMath.chanceWithin(m.getDropChance(), k)) + " of players have it");
			}));
			final List<String> luck = new ArrayList<>(Arrays.asList(Parts.luckSentence(m), Parts.ratesSentence(m),
				"Expected around " + m.getCountUnit() + " " + Gfx.number(Math.round(1 / m.getDropChance())),
				"Half of players have it by " + m.getCountUnit() + " " + Gfx.number(Math.round(Math.log(0.5) / Math.log1p(-m.getDropChance())))));
			if (m.getRaidOdds() != null)
			{
				luck.add(m.getRaidOdds().getAssumption());
			}
			out.add(new Hotspot(new Rectangle(LEFT_X + PAD, LUCK_Y - 14, PANEL_W - 2 * PAD, 70), fx -> luck));
		}
		final List<TileKind> kinds = tileKinds(m);
		final int n = kinds.size();
		for (int i = 0; i < n; i++)
		{
			final Rectangle r = new Rectangle(tileX(i, n), TILE_Y, tileW(n), TILE_H);
			switch (kinds.get(i))
			{
				case TRIP:
					out.add(new Hotspot(r, fx -> Arrays.asList(
						"Trip started at " + m.getCountUnit() + " " + Gfx.number(m.getKillCount() - m.getSessionKills() + 1),
						Parts.count(m, m.getSessionKills()) + " in " + duration(m.getSessionMinutes()).toLowerCase())));
					break;
				case VALUE:
					if (!m.isPet())
					{
						out.add(new Hotspot(r, fx -> Collections.singletonList("Grand Exchange: " + Gfx.number(m.getValue()) + " gp")));
					}
					break;
				case LOG:
					out.add(new Hotspot(r, fx -> HoverText.logLines(m)));
					break;
				default:
					break;
			}
		}
		out.add(new Hotspot(new Rectangle(CX - HERO_R, HERO_Y - HERO_R, HERO_R * 2, HERO_R * 2), fx -> HoverText.heroLines(m)));
		return out;
	}

	static float clamp(float v)
	{
		return Math.max(0, Math.min(1, v));
	}

	static float ease(float v)
	{
		return 1 - (float) Math.pow(1 - v, 3);
	}

	static float alpha(float r, float from, float to)
	{
		return ease(clamp((r - from) / (to - from)));
	}
}
