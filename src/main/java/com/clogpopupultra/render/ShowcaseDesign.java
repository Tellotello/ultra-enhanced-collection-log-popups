package com.clogpopupultra.render;

import com.clogpopupultra.RarityTier;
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
 * "Grand showcase": a wide stage for the middle of the screen. The item floats huge over a glowing pedestal inside a
 * turning rune circle; its name types itself in, with the kill count as the headline under it. Left: the drop (rate,
 * luck meter and curve, records). Right: the page with every slot. Bottom: trip, value, log slot and tab tiles.
 * <p>
 * Type is large on purpose: the smallest text is 20px at 100% so it stays readable when the card is scaled down.
 */
public class ShowcaseDesign implements PopupDesign
{
	static final int W = 1200;
	static final int H = 740;
	private static final int CX = W / 2;
	private static final int HERO_Y = 440;
	private static final int HERO_R = 120;
	private static final int PED_Y = 548;

	private static final int PANEL_Y = 230;
	private static final int PANEL_H = 382;
	private static final int PANEL_W = 340;
	private static final int LEFT_X = 40;
	private static final int RIGHT_X = W - 40 - PANEL_W;
	private static final int PAD = 22;

	private static final int TILE_Y = 628;
	private static final int TILE_H = 92;
	private static final int TILE_GAP = 16;
	private static final int TILE_W = (W - 80 - 3 * TILE_GAP) / 4;

	private static final int CURVE_Y = PANEL_Y + 262;
	private static final int CURVE_H = 56;
	private static final int SLOTS_Y = PANEL_Y + 190;

	private static final float LABEL = 20f;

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
		return Gfx.chamfer(0, 0, W, H, 30);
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
		return 6;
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
		final RarityTier t = m.getTier();
		final Shape body = outline(m);
		final float bg = s.getBackgroundOpacity() / 100f;

		g.setPaint(new GradientPaint(0, 0, Gfx.alpha(Gfx.darker(t.getSecondary(), 0.8f), bg),
			0, H, Gfx.alpha(new Color(0x07060A), bg)));
		g.fill(body);
		g.setPaint(new RadialGradientPaint(new Point2D.Float(CX, HERO_Y), 440, new float[]{0f, 0.5f, 1f},
			new Color[]{Gfx.alpha(t.getSecondary(), 0.55f * bg), Gfx.alpha(t.getSecondary(), 0.15f * bg),
				Gfx.alpha(t.getSecondary(), 0f)}));
		g.fill(body);
		Parts.noise(g, body, W, H, 23, 18);

		g.setStroke(new BasicStroke(5f));
		g.setPaint(new GradientPaint(0, 0, Gfx.lighter(t.getPrimary(), 0.45f), 0, H, t.getSecondary()));
		g.draw(Gfx.chamfer(2.5, 2.5, W - 5, H - 5, 29));
		g.setStroke(new BasicStroke(1.5f));
		g.setColor(Gfx.alpha(t.getPrimary(), 100));
		g.draw(Gfx.chamfer(14, 14, W - 28, H - 28, 21));
		corners(g, t);
		crest(g, t, CX, 5, 22);

		// Pedestal.
		g.setPaint(new RadialGradientPaint(new Point2D.Float(CX, PED_Y), 180, new float[]{0f, 1f},
			new Color[]{Gfx.alpha(t.getPrimary(), 110), Gfx.alpha(t.getPrimary(), 0)}));
		g.fill(new Ellipse2D.Double(CX - 180, PED_Y - 36, 360, 72));
		g.setColor(new Color(0, 0, 0, 120));
		g.fill(new Ellipse2D.Double(CX - 126, PED_Y - 17, 252, 34));
		g.setStroke(new BasicStroke(2.5f));
		g.setColor(Gfx.alpha(t.getPrimary(), 210));
		g.draw(new Ellipse2D.Double(CX - 126, PED_Y - 17, 252, 34));
		g.setStroke(new BasicStroke(1f));
		g.setColor(Gfx.alpha(t.getPrimary(), 90));
		g.draw(new Ellipse2D.Double(CX - 154, PED_Y - 24, 308, 48));

		panel(g, s, t, LEFT_X, "THE DROP");
		panel(g, s, t, RIGHT_X, "THE PAGE");
		for (int i = 0; i < 4; i++)
		{
			tile(g, t, tileX(i));
		}
	}

	private static int tileX(int i)
	{
		return 40 + i * (TILE_W + TILE_GAP);
	}

	private static void corners(Graphics2D g, RarityTier t)
	{
		g.setColor(t.getPrimary());
		g.setStroke(new BasicStroke(2.5f));
		final int l = 40;
		final int i = 24;
		final int[][] cs = {{i, i, 1, 1}, {W - i, i, -1, 1}, {i, H - i, 1, -1}, {W - i, H - i, -1, -1}};
		for (int[] c : cs)
		{
			g.draw(new Line2D.Double(c[0], c[1] + c[3] * 10, c[0], c[1] + c[3] * l));
			g.draw(new Line2D.Double(c[0] + c[2] * 10, c[1], c[0] + c[2] * l, c[1]));
			g.fill(Gfx.star(c[0], c[1], 7, 0.3));
		}
		g.setStroke(new BasicStroke(1f));
	}

	/** A cut gem on the frame with thin wings either side. */
	private static void crest(Graphics2D g, RarityTier t, int cx, int cy, int r)
	{
		g.setPaint(new LinearGradientPaint(cx - 200, 0, cx + 200, 0, new float[]{0f, 0.5f, 1f},
			new Color[]{Gfx.alpha(t.getPrimary(), 0), t.getPrimary(), Gfx.alpha(t.getPrimary(), 0)},
			MultipleGradientPaint.CycleMethod.NO_CYCLE));
		g.fillRect(cx - 200, cy - 1, 400, 3);
		final Path2D gem = diamond(cx, cy, r);
		g.setColor(new Color(0x0B0A0D));
		g.fill(gem);
		g.setPaint(new GradientPaint(cx, cy - r, Gfx.lighter(t.getPrimary(), 0.6f), cx, cy + r, t.getSecondary()));
		g.fill(diamond(cx, cy, r * 0.62));
		g.setColor(Gfx.lighter(t.getPrimary(), 0.3f));
		g.setStroke(new BasicStroke(2f));
		g.draw(gem);
		g.setStroke(new BasicStroke(1f));
		g.setColor(new Color(255, 255, 255, 200));
		g.fill(new Ellipse2D.Double(cx - r * 0.25, cy - r * 0.42, r * 0.22, r * 0.22));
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

	private static void panel(Graphics2D g, Style s, RarityTier t, int x, String title)
	{
		g.setColor(new Color(0, 0, 0, 125));
		g.fill(Gfx.chamfer(x, PANEL_Y, PANEL_W, PANEL_H, 12));
		g.setColor(Gfx.alpha(t.getPrimary(), 80));
		g.draw(Gfx.chamfer(x + 0.5, PANEL_Y + 0.5, PANEL_W - 1, PANEL_H - 1, 12));
		final Font f = s.bold(24f);
		g.setColor(t.getPrimary());
		g.fill(Gfx.star(x + PAD, PANEL_Y + 30, 8, 0.35));
		Gfx.spaced(g, title, x + PAD + 16, PANEL_Y + 39, f, Gfx.lighter(t.getPrimary(), 0.55f), 3);
		final int tw = Gfx.spacedWidth(g, title, f, 3);
		g.setPaint(new GradientPaint(x + PAD + 28 + tw, 0, Gfx.alpha(t.getPrimary(), 160), x + PANEL_W - PAD, 0,
			Gfx.alpha(t.getPrimary(), 0)));
		g.fillRect(x + PAD + 28 + tw, PANEL_Y + 31, PANEL_W - 2 * PAD - 28 - tw, 2);
	}

	private static void tile(Graphics2D g, RarityTier t, int x)
	{
		g.setColor(new Color(0, 0, 0, 125));
		g.fill(Gfx.chamfer(x, TILE_Y, TILE_W, TILE_H, 10));
		g.setColor(Gfx.alpha(t.getPrimary(), 70));
		g.draw(Gfx.chamfer(x + 0.5, TILE_Y + 0.5, TILE_W - 1, TILE_H - 1, 10));
		g.setPaint(new LinearGradientPaint(x, 0, x + TILE_W, 0, new float[]{0f, 0.5f, 1f},
			new Color[]{Gfx.alpha(t.getPrimary(), 0), t.getPrimary(), Gfx.alpha(t.getPrimary(), 0)},
			MultipleGradientPaint.CycleMethod.NO_CYCLE));
		g.fillRect(x + 10, TILE_Y, TILE_W - 20, 3);
	}

	// ---------------------------------------------------------------- content

	@Override
	public void paintContent(Graphics2D g, PopupModel m, Style s, float reveal)
	{
		final RarityTier t = m.getTier();
		final float r = clamp(reveal);
		final float count = ease(clamp((r - 0.15f) / 0.75f));

		Gfx.caption(g, m.isPreview() ? "PREVIEW - NEW COLLECTION LOG SLOT" : "NEW COLLECTION LOG SLOT", CX, 66,
			s.bold(24f), Gfx.OSRS_ORANGE, 4, 600);
		corner(g, m, s);
		title(g, m, s, clamp(r / 0.55f));
		ribbon(g, s, t, alpha(r, 0.25f, 0.5f));
		headline(g, m, s, alpha(r, 0.3f, 0.6f), count);

		drop(g, m, s, count);
		page(g, m, s, count);
		tiles(g, m, s, count);

		final Graphics2D b = (Graphics2D) g.create();
		Gfx.composite(b, alpha(r, 0.6f, 0.9f));
		Parts.badgesCentered(b, s, m, CX, 584);
		b.dispose();
	}

	/** Name and world top left, date and time top right, like a trophy plate. */
	private static void corner(Graphics2D g, PopupModel m, Style s)
	{
		final Font f = s.bold(LABEL);
		final String left = (m.getPlayerName() != null ? m.getPlayerName() : "")
			+ (m.getWorld() > 0 ? (m.getPlayerName() != null ? "  -  " : "") + "W" + m.getWorld() : "");
		if (!left.isEmpty())
		{
			Gfx.text(g, Gfx.fitText(g, left, f, 300), 52, 66, f, Gfx.TEXT_DIM);
		}
		Gfx.textRight(g, Gfx.date(m.getTimestampMillis()) + "  " + Gfx.time(m.getTimestampMillis()), W - 52, 66, f,
			Gfx.TEXT_DIM);
	}

	/** The name in big metallic letters, typed in left to right. */
	private static void title(Graphics2D g, PopupModel m, Style s, float r)
	{
		final RarityTier t = m.getTier();
		final int maxW = W - 300;
		final Font f = Gfx.fit(g, m.getItemName(), s.getBold(), new float[]{72f, 64f, 56f, 48f, 40f}, maxW);
		final String name = Gfx.fitText(g, m.getItemName(), f, maxW);
		final FontMetrics fm = g.getFontMetrics(f);
		final int x0 = CX - fm.stringWidth(name) / 2;
		final int base = 146;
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
			Gfx.crisp(cg, name.substring(i, i + 1), x0 + fm.stringWidth(name.substring(0, i)),
				base - Math.round((1 - a) * 12), f, metal, true, true);
			cg.dispose();
		}
		final float ra = clamp(r * 1.5f - 0.5f);
		if (ra > 0)
		{
			final int gap = fm.stringWidth(name) / 2 + 26;
			final int len = Math.round(100 * ra);
			for (int side = -1; side <= 1; side += 2)
			{
				final int sx = CX + side * gap;
				g.setPaint(new GradientPaint(sx, 0, t.getPrimary(), sx + side * len, 0, Gfx.alpha(t.getPrimary(), 0)));
				g.fillRect(Math.min(sx, sx + side * len), base - 24, len, 3);
				g.setColor(Gfx.lighter(t.getPrimary(), 0.4f));
				g.fill(Gfx.star(sx, base - 23, 7, 0.3));
			}
		}
	}

	private static LinearGradientPaint metal(RarityTier t, int base, int ascent)
	{
		return new LinearGradientPaint(0, base - ascent * 0.8f, 0, base, new float[]{0f, 0.45f, 0.55f, 1f},
			new Color[]{Color.WHITE, Gfx.lighter(t.getPrimary(), 0.6f), Gfx.lighter(t.getPrimary(), 0.2f),
				Gfx.lighter(t.getPrimary(), 0.75f)}, MultipleGradientPaint.CycleMethod.NO_CYCLE);
	}

	/** Tier name on a ribbon with notched tails. */
	private static void ribbon(Graphics2D g, Style s, RarityTier t, float a)
	{
		if (a <= 0)
		{
			return;
		}
		final Graphics2D rg = (Graphics2D) g.create();
		Gfx.composite(rg, a);
		final String label = t.getLabel().toUpperCase();
		final Font f = s.bold(24f);
		final int w = Gfx.spacedWidth(rg, label, f, 4) + 80;
		final int x = CX - w / 2;
		final int y = 164;
		final int h = 36;
		for (int side = -1; side <= 1; side += 2)
		{
			final Path2D tail = new Path2D.Double();
			final int tx = side < 0 ? x - 8 : x + w + 8;
			tail.moveTo(tx, y + 7);
			tail.lineTo(tx + side * 42, y + 7);
			tail.lineTo(tx + side * 30, y + 7 + h / 2.0);
			tail.lineTo(tx + side * 42, y + 7 + h);
			tail.lineTo(tx, y + 7 + h);
			tail.closePath();
			rg.setColor(Gfx.darker(t.getSecondary(), 0.35f));
			rg.fill(tail);
			rg.setColor(Gfx.alpha(t.getPrimary(), 170));
			rg.draw(tail);
		}
		final Shape band = Gfx.chamfer(x, y, w, h, 8);
		rg.setPaint(new GradientPaint(0, y, Gfx.lighter(t.getSecondary(), 0.15f), 0, y + h, Gfx.darker(t.getSecondary(), 0.3f)));
		rg.fill(band);
		rg.setColor(Gfx.lighter(t.getPrimary(), 0.3f));
		rg.setStroke(new BasicStroke(1.5f));
		rg.draw(band);
		Gfx.spacedCentered(rg, label, CX, y + 27, f, Color.WHITE, 4);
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
			Gfx.caption(hg, label, CX, 238, s.bold(24f), Gfx.TEXT_LIGHT, 3, 440);
			final Font f = s.bold(64f);
			final String n = Gfx.number(Math.max(1, Math.round(m.getKillCount() * c)));
			final FontMetrics fm = hg.getFontMetrics(f);
			Gfx.crisp(hg, n, CX - fm.stringWidth(n) / 2f, 298, f, metal(m.getTier(), 298, fm.getAscent()), true, true);
		}
		else
		{
			Gfx.caption(hg, Parts.sourceLine(m).toUpperCase(), CX, 250, s.bold(24f), Gfx.TEXT_LIGHT, 3, 440);
		}
		hg.dispose();
	}

	private static void drop(Graphics2D g, PopupModel m, Style s, float c)
	{
		final int x = LEFT_X + PAD;
		final int w = PANEL_W - 2 * PAD;
		final Font label = s.bold(LABEL);
		int y = PANEL_Y + 84;
		Gfx.text(g, "DROP RATE", x, y, label, Gfx.TEXT_DIM);
		if (!m.hasDropChance())
		{
			Gfx.text(g, "No fixed rate", x, y + 44, s.bold(40f), Gfx.TEXT_LIGHT);
			int ly = y + 84;
			for (String l : Gfx.wrap(g, "Raids, rewards and minigames have no single per-kill rate.", label, w, 3))
			{
				Gfx.text(g, l, x, ly, label, Gfx.TEXT_DIM);
				ly += 26;
			}
			footer(g, m, s, x, w);
			return;
		}
		if (m.getDropSource() != null)
		{
			final int lw = g.getFontMetrics(label).stringWidth("DROP RATE") + 16;
			Gfx.textRight(g, Gfx.fitText(g, m.getDropSource(), label, w - lw), x + w, y, label, Gfx.TEXT_DIM);
		}
		Gfx.text(g, LuckMath.formatRate(m.getDropChance()), x, y + 48, Gfx.fit(g, LuckMath.formatRate(m.getDropChance()),
			s.getBold(), new float[]{48f, 40f, 32f}, w), Color.WHITE);
		y += 92;
		if (!m.hasKillCount())
		{
			Gfx.text(g, "No kill count seen.", x, y, label, Gfx.TEXT_DIM);
			footer(g, m, s, x, w);
			return;
		}
		final Color lc = Parts.luckColor(m);
		Gfx.text(g, "LUCK", x, y, label, Gfx.TEXT_DIM);
		final String verdict = LuckMath.verdict(m.getDropChance(), m.getKillCount());
		Gfx.textRight(g, verdict, x + w, y + 4, Gfx.fit(g, verdict, s.getBold(), new float[]{32f, 24f}, w - 70), lc);
		final PopupModel slid = m.toBuilder().killCount(Math.max(1, Math.round(m.getKillCount() * c))).build();
		Parts.luckBar(g, s, slid, x, y + 16, w, 16);
		Gfx.text(g, Gfx.fitText(g, Parts.luckSentence(m), label, w), x, y + 72, label, Gfx.TEXT_LIGHT);
		curve(g, m, x, CURVE_Y, w, CURVE_H, c);
		footer(g, m, s, x, w);
	}

	/** Expected kill count, dry streak and record, at the bottom of the drop panel. */
	private static void footer(Graphics2D g, PopupModel m, Style s, int x, int w)
	{
		final Font f = s.bold(LABEL);
		final List<String[]> lines = new ArrayList<>();
		if (m.hasDropChance() && m.hasKillCount())
		{
			final int expected = (int) Math.round(1 / m.getDropChance());
			final int diff = m.getKillCount() - expected;
			lines.add(new String[]{diff <= 0 ? Gfx.number(-diff) + " kills early" : Gfx.number(diff) + " kills past rate",
				diff <= 0 ? "lucky" : "dry"});
		}
		if (m.isNewRecord())
		{
			lines.add(new String[]{"NEW RAREST SLOT EVER", "record"});
		}
		else if (m.getKillsSinceLastSlot() >= 0)
		{
			lines.add(new String[]{Gfx.number(m.getKillsSinceLastSlot()) + " kills since last slot", "dim"});
		}
		else if (m.getRecordName() != null && !Double.isNaN(m.getRecordChance()))
		{
			lines.add(new String[]{"Rarest: " + m.getRecordName(), "dim"});
		}
		int y = PANEL_Y + PANEL_H - 18 - (lines.size() - 1) * 26;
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
			y += 26;
		}
	}

	/** Share of players with the drop by each kill count, drawn left to right. */
	private static void curve(Graphics2D g, PopupModel m, int x, int y, int w, int h, float c)
	{
		final double p = m.getDropChance();
		final int kc = m.getKillCount();
		final double maxK = curveMax(m);
		final Path2D area = new Path2D.Double();
		final Path2D line = new Path2D.Double();
		area.moveTo(x, y + h);
		final int steps = 60;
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
		g.setPaint(new GradientPaint(0, y, Gfx.alpha(m.getTier().getPrimary(), 130), 0, y + h,
			Gfx.alpha(m.getTier().getPrimary(), 10)));
		g.fill(area);
		g.setStroke(new BasicStroke(2f));
		g.setColor(Gfx.lighter(m.getTier().getPrimary(), 0.35f));
		g.draw(line);
		g.setStroke(new BasicStroke(1f));
		final double kx = x + w * Math.min(1, kc / maxK);
		if (c >= 1 || kx <= lx)
		{
			final double ky = y + h - h * LuckMath.chanceWithin(p, kc);
			g.setColor(new Color(255, 255, 255, 140));
			g.draw(new Line2D.Double(kx, y, kx, y + h));
			g.setColor(Parts.luckColor(m));
			g.fill(new Ellipse2D.Double(kx - 6, ky - 6, 12, 12));
			g.setColor(Color.WHITE);
			g.setStroke(new BasicStroke(2f));
			g.draw(new Ellipse2D.Double(kx - 6, ky - 6, 12, 12));
			g.setStroke(new BasicStroke(1f));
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
		final Font label = s.bold(LABEL);
		int y = PANEL_Y + 84;
		if (m.getTabName() != null)
		{
			Gfx.text(g, m.getTabName().toUpperCase(), x, y, label, Gfx.TEXT_DIM);
		}
		y += 40;
		final String name = m.getPageName() == null ? "Unknown page" : m.getPageName();
		final Font nf = Gfx.fit(g, name, s.getBold(), new float[]{32f, 24f}, w);
		Gfx.text(g, Gfx.fitText(g, name, nf, w), x, y, nf, Gfx.OSRS_ORANGE);
		y += 36;
		if (m.getPageTotal() > 0)
		{
			final boolean known = m.hasPageProgress();
			final double before = known ? (m.getPageObtained() - 1) / (double) m.getPageTotal() : 0;
			final double after = known ? m.getPageObtained() / (double) m.getPageTotal() : 0;
			Gfx.text(g, "OBTAINED", x, y, label, Gfx.TEXT_DIM);
			final Color oc = !known ? Color.WHITE
				: m.getPageObtained() >= m.getPageTotal() ? Gfx.OSRS_GREEN : Gfx.OSRS_YELLOW;
			Gfx.textRight(g, known ? m.getPageObtained() + " / " + m.getPageTotal() : "? / " + m.getPageTotal(), x + w,
				y + 2, s.bold(24f), oc);
			Parts.bar(g, x, y + 10, w, 10, before + (after - before) * c,
				m.isPageComplete() ? Parts.LUCKY : m.getTier().getPrimary());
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
		final int x = RIGHT_X + PAD - 4;
		final int w = PANEL_W - 2 * PAD + 8;
		final int y = SLOTS_Y;
		final int h = PANEL_Y + PANEL_H - 14 - y;
		// Biggest cells that fit every slot: 2x icons for small pages, then 1x at shrinking spacing.
		final int[][] sizes = {{80, 72, 2}, {60, 54, 1}, {50, 45, 1}, {44, 40, 1}};
		int cw = 44;
		int ch = 40;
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
		for (int i = 0; i < gr.shown; i++)
		{
			final PopupModel.PageSlot slot = list.get(i);
			final Rectangle r = gr.cells.get(i);
			final boolean isNew = slot.getItemId() == m.getItemId();
			g.setColor(new Color(255, 255, 255, 12));
			g.fill(Gfx.round(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 5));
			if (isNew)
			{
				g.setPaint(new RadialGradientPaint(new Point2D.Float((float) r.getCenterX(), (float) r.getCenterY()),
					r.width * 0.8f, new float[]{0f, 1f}, new Color[]{Gfx.alpha(m.getTier().getPrimary(), 0.75f * c),
					Gfx.alpha(m.getTier().getPrimary(), 0f)}));
				g.fillRect(r.x - 10, r.y - 10, r.width + 20, r.height + 20);
				g.setStroke(new BasicStroke(2f));
				g.setColor(Gfx.alpha(Gfx.lighter(m.getTier().getPrimary(), 0.4f), c));
				g.draw(Gfx.round(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 5));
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
			Gfx.textCentered(g, "+" + (list.size() - gr.shown), (int) gr.more.getCenterX(), (int) gr.more.getCenterY() + 8,
				s.bold(24f), Gfx.TEXT_DIM);
		}
	}

	private static void tiles(Graphics2D g, PopupModel m, Style s, float c)
	{
		final RarityTier t = m.getTier();
		if (m.hasSession())
		{
			tileText(g, s, 0, "THIS TRIP - " + duration(m.getSessionMinutes()),
				Gfx.number(Math.round(m.getSessionKills() * c)) + " kills", Color.WHITE);
		}
		else
		{
			tileText(g, s, 0, "OBTAINED", Gfx.time(m.getTimestampMillis()), Color.WHITE);
		}
		if (m.isPet())
		{
			tileText(g, s, 1, "VALUE", "Priceless", RarityTier.PET.getPrimary());
		}
		else
		{
			tileText(g, s, 1, m.isValueIsAlch() ? "ALCH VALUE" : "GE VALUE",
				m.getValue() > 0 ? Gfx.shortGp(Math.round(m.getValue() * (double) c)) : "-", Parts.valueColor(m.getValue()));
		}
		if (m.hasLogProgress())
		{
			final int next = Math.min(m.getLogTotal(), (m.getLogObtained() / 100 + 1) * 100);
			final String label = m.getLogObtained() >= m.getLogTotal() ? "LOG COMPLETE"
				: "LOG SLOT - " + (next - m.getLogObtained()) + " TO " + Gfx.number(next);
			tileText(g, s, 2, label, "#" + Gfx.number(Math.round(m.getLogObtained() * (0.9 + 0.1 * c))), Color.WHITE);
			Parts.bar(g, tileX(2) + 20, TILE_Y + TILE_H - 16, TILE_W - 40, 6,
				m.getLogObtained() / (double) m.getLogTotal() * c, t.getPrimary());
		}
		else
		{
			tileText(g, s, 2, "LOG SLOT", "-", Color.WHITE);
		}
		if (m.hasTabProgress())
		{
			tileText(g, s, 3, m.getTabName().toUpperCase() + " - "
					+ Gfx.percent(100.0 * m.getTabObtained() / m.getTabTotal()),
				m.getTabObtained() + " / " + m.getTabTotal(), Color.WHITE);
			Parts.bar(g, tileX(3) + 20, TILE_Y + TILE_H - 16, TILE_W - 40, 6,
				m.getTabObtained() / (double) m.getTabTotal() * c, new Color(0xC9A227));
		}
		else
		{
			tileText(g, s, 3, Gfx.date(m.getTimestampMillis()).toUpperCase(), Gfx.time(m.getTimestampMillis()), Color.WHITE);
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

	private static void tileText(Graphics2D g, Style s, int i, String label, String value, Color c)
	{
		final int x = tileX(i);
		Gfx.caption(g, label, x + TILE_W / 2, TILE_Y + 32, s.bold(LABEL), Gfx.TEXT_DIM, 2, TILE_W - 24);
		final Font vf = Gfx.fit(g, value, s.getBold(), new float[]{40f, 32f, 24f}, TILE_W - 24);
		Gfx.textCentered(g, Gfx.fitText(g, value, vf, TILE_W - 24), x + TILE_W / 2, TILE_Y + 70, vf, c);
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
			for (int i = 0; i < gr.shown; i++)
			{
				final PopupModel.PageSlot slot = list.get(i);
				out.add(new Hotspot(gr.cells.get(i), fx -> slotLines(m, slot)));
			}
			if (gr.more != null)
			{
				final List<String> rest = new ArrayList<>();
				for (int i = gr.shown; i < list.size() && rest.size() < 12; i++)
				{
					rest.add(list.get(i).getName());
				}
				out.add(new Hotspot(gr.more, fx -> rest));
			}
		}
		if (m.hasDropChance() && m.hasKillCount())
		{
			final double maxK = curveMax(m);
			out.add(new Hotspot(new Rectangle(LEFT_X + PAD, CURVE_Y, PANEL_W - 2 * PAD, CURVE_H), fx ->
			{
				final int k = Math.max(1, (int) Math.round(fx * maxK));
				return Arrays.asList("By kill " + Gfx.number(k) + ":",
					Gfx.percent(100 * LuckMath.chanceWithin(m.getDropChance(), k)) + " of players have it");
			}));
			out.add(new Hotspot(new Rectangle(LEFT_X + PAD, PANEL_Y + 160, PANEL_W - 2 * PAD, 90), fx -> Arrays.asList(
				Parts.luckSentence(m), Parts.ratesSentence(m),
				"Expected around kill " + Gfx.number(Math.round(1 / m.getDropChance())),
				"Half of players have it by kill " + Gfx.number(Math.round(Math.log(0.5) / Math.log1p(-m.getDropChance()))))));
		}
		if (m.hasSession())
		{
			out.add(new Hotspot(new Rectangle(tileX(0), TILE_Y, TILE_W, TILE_H), fx -> Arrays.asList(
				"Trip started at kill " + Gfx.number(m.getKillCount() - m.getSessionKills() + 1),
				m.getSessionKills() + " kills in " + duration(m.getSessionMinutes()).toLowerCase())));
		}
		if (m.getValue() > 0)
		{
			out.add(new Hotspot(new Rectangle(tileX(1), TILE_Y, TILE_W, TILE_H), fx -> Collections.singletonList(
				(m.isValueIsAlch() ? "High alchemy: " : "Grand Exchange: ") + Gfx.number(m.getValue()) + " gp")));
		}
		if (m.hasLogProgress())
		{
			out.add(new Hotspot(new Rectangle(tileX(2), TILE_Y, TILE_W, TILE_H), fx -> Arrays.asList(
				"Collection log: " + Gfx.number(m.getLogObtained()) + " of " + Gfx.number(m.getLogTotal()),
				Gfx.percent(100.0 * m.getLogObtained() / m.getLogTotal()) + " complete")));
		}
		out.add(new Hotspot(new Rectangle(CX - HERO_R, HERO_Y - HERO_R, HERO_R * 2, HERO_R * 2), fx -> heroLines(m)));
		return out;
	}

	static List<String> slotLines(PopupModel m, PopupModel.PageSlot slot)
	{
		final List<String> lines = new ArrayList<>();
		lines.add(slot.getName() == null ? "Unknown item" : slot.getName());
		if (!Double.isNaN(slot.getChance()) && slot.getChance() > 0)
		{
			lines.add("Drop rate " + LuckMath.formatRate(slot.getChance()));
		}
		if (slot.getItemId() == m.getItemId())
		{
			lines.add("New!");
		}
		else if (m.hasPageProgress())
		{
			lines.add(slot.isObtained() ? "Obtained" : "Missing");
		}
		else
		{
			lines.add("Open this page once to see what you have");
		}
		return lines;
	}

	static List<String> heroLines(PopupModel m)
	{
		final List<String> lines = new ArrayList<>();
		lines.add(m.getItemName());
		lines.add(m.getTier().getLabel() + (m.hasDropChance() ? ", " + LuckMath.formatRate(m.getDropChance()) : ""));
		if (m.getPageName() != null)
		{
			lines.add(Parts.sourceLine(m));
		}
		return lines;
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
