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
 * "Grand showcase": the flagship. A wide stage with a crested frame and the item floating huge over a glowing
 * pedestal inside a turning rune circle. The name types itself in in metallic letters, with the kill count as a
 * headline under it. "The drop" panel holds the rate, luck and records; "the page" panel shows every slot of the page;
 * a row of tiles covers the trip, the value and log milestones. Numbers count up and bars fill as it opens.
 */
public class ShowcaseDesign implements PopupDesign
{
	static final int W = 1000;
	static final int H = 700;
	private static final int CX = W / 2;
	static final int HERO_Y = 384;
	private static final int HERO_R = 116;
	private static final int PED_Y = 488;

	private static final int PANEL_Y = 250;
	private static final int PANEL_H = 310;
	private static final int LEFT_X = 40;
	private static final int RIGHT_X = 690;
	private static final int PANEL_W = 270;
	private static final int TILE_Y = 578;
	private static final int TILE_H = 88;
	private static final int TILE_W = (W - 80 - 3 * 16) / 4;

	private static final int CURVE_Y = PANEL_Y + 168;
	private static final int CURVE_H = 56;
	private static final int SLOTS_Y = PANEL_Y + 120;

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
		return Gfx.chamfer(0, 0, W, H, 26);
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

		g.setPaint(new GradientPaint(0, 0, Gfx.alpha(Gfx.darker(t.getSecondary(), 0.78f), bg),
			0, H, Gfx.alpha(new Color(0x07060A), bg)));
		g.fill(body);
		g.setPaint(new RadialGradientPaint(new Point2D.Float(CX, HERO_Y), 400, new float[]{0f, 0.5f, 1f},
			new Color[]{Gfx.alpha(t.getSecondary(), 0.55f * bg), Gfx.alpha(t.getSecondary(), 0.15f * bg),
				Gfx.alpha(t.getSecondary(), 0f)}));
		g.fill(body);
		Parts.noise(g, body, W, H, 23, 20);

		g.setStroke(new BasicStroke(4f));
		g.setPaint(new GradientPaint(0, 0, Gfx.lighter(t.getPrimary(), 0.45f), 0, H, t.getSecondary()));
		g.draw(Gfx.chamfer(2, 2, W - 4, H - 4, 25));
		g.setStroke(new BasicStroke(1f));
		g.setColor(Gfx.alpha(t.getPrimary(), 90));
		g.draw(Gfx.chamfer(12.5, 12.5, W - 25, H - 25, 18));
		corners(g, t);
		crest(g, t, CX, 4, 20);

		// Pedestal.
		g.setPaint(new RadialGradientPaint(new Point2D.Float(CX, PED_Y), 170, new float[]{0f, 1f},
			new Color[]{Gfx.alpha(t.getPrimary(), 110), Gfx.alpha(t.getPrimary(), 0)}));
		g.fill(new Ellipse2D.Double(CX - 170, PED_Y - 34, 340, 68));
		g.setColor(new Color(0, 0, 0, 120));
		g.fill(new Ellipse2D.Double(CX - 120, PED_Y - 16, 240, 32));
		g.setStroke(new BasicStroke(2f));
		g.setColor(Gfx.alpha(t.getPrimary(), 200));
		g.draw(new Ellipse2D.Double(CX - 120, PED_Y - 16, 240, 32));
		g.setStroke(new BasicStroke(1f));
		g.setColor(Gfx.alpha(t.getPrimary(), 90));
		g.draw(new Ellipse2D.Double(CX - 146, PED_Y - 22, 292, 44));

		panel(g, s, t, LEFT_X, "THE DROP");
		panel(g, s, t, RIGHT_X, "THE PAGE");
		for (int i = 0; i < 4; i++)
		{
			tile(g, t, tileX(i), TILE_Y, TILE_W, TILE_H);
		}
	}

	private static int tileX(int i)
	{
		return 40 + i * (TILE_W + 16);
	}

	private static void corners(Graphics2D g, RarityTier t)
	{
		g.setColor(t.getPrimary());
		g.setStroke(new BasicStroke(2f));
		final int l = 34;
		final int i = 20;
		final int[][] cs = {{i, i, 1, 1}, {W - i, i, -1, 1}, {i, H - i, 1, -1}, {W - i, H - i, -1, -1}};
		for (int[] c : cs)
		{
			g.draw(new Line2D.Double(c[0], c[1] + c[3] * 8, c[0], c[1] + c[3] * l));
			g.draw(new Line2D.Double(c[0] + c[2] * 8, c[1], c[0] + c[2] * l, c[1]));
			g.fill(Gfx.star(c[0], c[1], 6, 0.3));
		}
		g.setStroke(new BasicStroke(1f));
	}

	/** A cut gem on the frame with thin wings either side. */
	private static void crest(Graphics2D g, RarityTier t, int cx, int cy, int r)
	{
		g.setPaint(new LinearGradientPaint(cx - 160, 0, cx + 160, 0, new float[]{0f, 0.5f, 1f},
			new Color[]{Gfx.alpha(t.getPrimary(), 0), t.getPrimary(), Gfx.alpha(t.getPrimary(), 0)},
			MultipleGradientPaint.CycleMethod.NO_CYCLE));
		g.fillRect(cx - 160, cy - 1, 320, 2);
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
		g.setColor(new Color(0, 0, 0, 115));
		g.fill(Gfx.chamfer(x, PANEL_Y, PANEL_W, PANEL_H, 10));
		g.setColor(Gfx.alpha(t.getPrimary(), 70));
		g.draw(Gfx.chamfer(x + 0.5, PANEL_Y + 0.5, PANEL_W - 1, PANEL_H - 1, 10));
		final Font f = s.bold(16f);
		g.setColor(t.getPrimary());
		g.fill(Gfx.star(x + 18, PANEL_Y + 22, 6, 0.35));
		Gfx.spaced(g, title, x + 30, PANEL_Y + 28, f, Gfx.lighter(t.getPrimary(), 0.5f), 3);
		final int tw = Gfx.spacedWidth(g, title, f, 3);
		g.setPaint(new GradientPaint(x + 40 + tw, 0, Gfx.alpha(t.getPrimary(), 150), x + PANEL_W - 14, 0,
			Gfx.alpha(t.getPrimary(), 0)));
		g.fillRect(x + 40 + tw, PANEL_Y + 22, PANEL_W - 54 - tw, 1);
	}

	private static void tile(Graphics2D g, RarityTier t, int x, int y, int w, int h)
	{
		g.setColor(new Color(0, 0, 0, 115));
		g.fill(Gfx.chamfer(x, y, w, h, 8));
		g.setColor(Gfx.alpha(t.getPrimary(), 60));
		g.draw(Gfx.chamfer(x + 0.5, y + 0.5, w - 1, h - 1, 8));
		g.setPaint(new LinearGradientPaint(x, 0, x + w, 0, new float[]{0f, 0.5f, 1f},
			new Color[]{Gfx.alpha(t.getPrimary(), 0), t.getPrimary(), Gfx.alpha(t.getPrimary(), 0)},
			MultipleGradientPaint.CycleMethod.NO_CYCLE));
		g.fillRect(x + 8, y, w - 16, 2);
	}

	// ---------------------------------------------------------------- content

	@Override
	public void paintContent(Graphics2D g, PopupModel m, Style s, float reveal)
	{
		final RarityTier t = m.getTier();
		final float r = clamp(reveal);
		final float count = ease(clamp((r - 0.15f) / 0.75f));

		Gfx.spacedCentered(g, m.isPreview() ? "PREVIEW  -  NEW COLLECTION LOG SLOT" : "NEW COLLECTION LOG SLOT",
			CX, 62, s.bold(16f), Gfx.OSRS_ORANGE, 4);
		title(g, m, s, clamp(r / 0.55f));
		ribbon(g, s, t, alpha(r, 0.25f, 0.5f));
		headline(g, m, s, alpha(r, 0.3f, 0.6f), count);

		drop(g, m, s, count);
		page(g, m, s, count);
		tiles(g, m, s, count);

		final Graphics2D b = (Graphics2D) g.create();
		Gfx.composite(b, alpha(r, 0.6f, 0.9f));
		Parts.badgesCentered(b, s, m, CX, 540);
		signature(b, m, s);
		b.dispose();
	}

	/** The name in big metallic letters, typed in left to right. */
	private static void title(Graphics2D g, PopupModel m, Style s, float r)
	{
		final RarityTier t = m.getTier();
		final Font f = Gfx.fit(g, m.getItemName(), s.getBold(), new float[]{64f, 48f, 40f, 32f}, W - 260);
		final String name = Gfx.wrap(g, m.getItemName(), f, W - 260, 1).get(0);
		final FontMetrics fm = g.getFontMetrics(f);
		final int x0 = CX - fm.stringWidth(name) / 2;
		final int base = 128;
		final LinearGradientPaint metal = metal(t, base, fm.getAscent());
		g.setFont(f);
		final int n = name.length();
		final int o = Math.max(2, Math.round(f.getSize2D() / 24f));
		for (int i = 0; i < n; i++)
		{
			final float a = clamp(r * (n + 4) / 4f - i / 4f);
			if (a <= 0)
			{
				break;
			}
			final String ch = name.substring(i, i + 1);
			final int x = x0 + fm.stringWidth(name.substring(0, i));
			outlined(g, ch, x, base - Math.round((1 - a) * 10), o, metal, a);
		}
		final float ra = clamp(r * 1.5f - 0.5f);
		if (ra > 0)
		{
			final int gap = fm.stringWidth(name) / 2 + 24;
			final int len = Math.round(90 * ra);
			for (int side = -1; side <= 1; side += 2)
			{
				final int sx = CX + side * gap;
				g.setPaint(new GradientPaint(sx, 0, t.getPrimary(), sx + side * len, 0, Gfx.alpha(t.getPrimary(), 0)));
				g.fillRect(Math.min(sx, sx + side * len), base - 20, len, 2);
				g.setColor(Gfx.lighter(t.getPrimary(), 0.4f));
				g.fill(Gfx.star(sx, base - 19, 5, 0.3));
			}
		}
	}

	private static LinearGradientPaint metal(RarityTier t, int base, int ascent)
	{
		return new LinearGradientPaint(0, base - ascent * 0.75f, 0, base, new float[]{0f, 0.45f, 0.55f, 1f},
			new Color[]{Color.WHITE, Gfx.lighter(t.getPrimary(), 0.55f), Gfx.lighter(t.getPrimary(), 0.15f),
				Gfx.lighter(t.getPrimary(), 0.7f)}, MultipleGradientPaint.CycleMethod.NO_CYCLE);
	}

	/** Text with a dark outline and drop shadow, filled with {@code paint}. */
	private static void outlined(Graphics2D g, String s, int x, int y, int o, java.awt.Paint paint, float a)
	{
		final Graphics2D cg = (Graphics2D) g.create();
		Gfx.composite(cg, a);
		cg.setColor(new Color(0, 0, 0, 230));
		cg.drawString(s, x + o, y + o);
		cg.drawString(s, x - 1, y);
		cg.drawString(s, x + 1, y);
		cg.drawString(s, x, y - 1);
		cg.drawString(s, x, y + 1);
		cg.setPaint(paint);
		cg.drawString(s, x, y);
		cg.dispose();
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
		final Font f = s.bold(16f);
		final int w = Gfx.spacedWidth(rg, label, f, 4) + 70;
		final int x = CX - w / 2;
		final int y = 146;
		final int h = 28;
		for (int side = -1; side <= 1; side += 2)
		{
			final Path2D tail = new Path2D.Double();
			final int tx = side < 0 ? x - 6 : x + w + 6;
			tail.moveTo(tx, y + 6);
			tail.lineTo(tx + side * 34, y + 6);
			tail.lineTo(tx + side * 24, y + 6 + h / 2.0);
			tail.lineTo(tx + side * 34, y + 6 + h);
			tail.lineTo(tx, y + 6 + h);
			tail.closePath();
			rg.setColor(Gfx.darker(t.getSecondary(), 0.35f));
			rg.fill(tail);
			rg.setColor(Gfx.alpha(t.getPrimary(), 160));
			rg.draw(tail);
		}
		final Shape band = Gfx.chamfer(x, y, w, h, 6);
		rg.setPaint(new GradientPaint(0, y, Gfx.lighter(t.getSecondary(), 0.15f), 0, y + h, Gfx.darker(t.getSecondary(), 0.3f)));
		rg.fill(band);
		rg.setColor(Gfx.lighter(t.getPrimary(), 0.3f));
		rg.draw(band);
		Gfx.spacedCentered(rg, label, CX, y + 20, f, Color.WHITE, 4);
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
			Gfx.spacedCentered(hg, label, CX, 200, s.small(16f), Gfx.TEXT_LIGHT, 3);
			final Font f = s.bold(48f);
			final String n = Gfx.number(Math.max(1, Math.round(m.getKillCount() * c)));
			final FontMetrics fm = hg.getFontMetrics(f);
			hg.setFont(f);
			outlined(hg, n, CX - fm.stringWidth(n) / 2, 240, 2, metal(m.getTier(), 240, fm.getAscent()), 1f);
		}
		else
		{
			Gfx.spacedCentered(hg, Parts.sourceLine(m).toUpperCase(), CX, 206, s.small(16f), Gfx.TEXT_LIGHT, 3);
		}
		hg.dispose();
	}

	private static void drop(Graphics2D g, PopupModel m, Style s, float c)
	{
		final int x = LEFT_X + 18;
		final int w = PANEL_W - 36;
		int y = PANEL_Y + 54;
		if (!m.hasDropChance())
		{
			Gfx.text(g, "DROP RATE", x, y, s.small(16f), Gfx.TEXT_DIM);
			Gfx.text(g, "No fixed rate", x, y + 30, s.bold(24f), Gfx.TEXT_LIGHT);
			int ly = y + 56;
			for (String l : Gfx.wrap(g, "Raids, rewards, shops and minigames have no single per-kill rate to measure "
				+ "luck against.", s.small(16f), w, 4))
			{
				Gfx.text(g, l, x, ly, s.small(16f), Gfx.TEXT_DIM);
				ly += 16;
			}
			footer(g, m, s, x, w);
			return;
		}
		Gfx.text(g, "DROP RATE", x, y, s.small(16f), Gfx.TEXT_DIM);
		if (m.getDropSource() != null)
		{
			Gfx.textRight(g, Gfx.wrap(g, "from " + m.getDropSource(), s.small(16f), w - 80, 1).get(0), x + w, y,
				s.small(16f), Gfx.TEXT_DIM);
		}
		Gfx.text(g, LuckMath.formatRate(m.getDropChance()), x, y + 32, s.bold(32f), Color.WHITE);
		y += 64;
		if (!m.hasKillCount())
		{
			Gfx.text(g, "No kill count seen for this drop.", x, y, s.small(16f), Gfx.TEXT_DIM);
			footer(g, m, s, x, w);
			return;
		}
		final Color lc = Parts.luckColor(m);
		Gfx.text(g, "LUCK", x, y, s.small(16f), Gfx.TEXT_DIM);
		Gfx.textRight(g, LuckMath.verdict(m.getDropChance(), m.getKillCount()), x + w, y + 4, s.bold(24f), lc);
		final PopupModel slid = m.toBuilder().killCount(Math.max(1, Math.round(m.getKillCount() * c))).build();
		Parts.luckBar(g, s, slid, x, y + 12, w);
		Gfx.text(g, Parts.luckSentence(m), x, y + 50, s.small(16f), Gfx.TEXT_LIGHT);
		curve(g, m, x, CURVE_Y, w, CURVE_H, c);

		// Expected kill count against the actual one.
		final int expected = (int) Math.round(1 / m.getDropChance());
		final int diff = m.getKillCount() - expected;
		final String exp = diff <= 0
			? Gfx.number(-diff) + " kills before the expected " + Gfx.number(expected)
			: Gfx.number(diff) + " kills past the expected " + Gfx.number(expected);
		Gfx.text(g, Gfx.wrap(g, exp, s.small(16f), w, 1).get(0), x, CURVE_Y + CURVE_H + 18, s.small(16f),
			diff <= 0 ? Parts.LUCKY : Parts.DRY);
		footer(g, m, s, x, w);
	}

	/** Dry streak and personal record lines at the bottom of the drop panel. */
	private static void footer(Graphics2D g, PopupModel m, Style s, int x, int w)
	{
		int y = PANEL_Y + PANEL_H - 40;
		if (m.getKillsSinceLastSlot() >= 0 && m.getPageName() != null)
		{
			final String line = Gfx.number(m.getKillsSinceLastSlot()) + " kills since your last " + m.getPageName() + " slot";
			Gfx.text(g, Gfx.wrap(g, line, s.small(16f), w, 1).get(0), x, y, s.small(16f), Gfx.TEXT_DIM);
		}
		y += 20;
		if (m.isNewRecord())
		{
			Gfx.text(g, "NEW RAREST SLOT EVER", x, y, s.bold(16f), new Color(0xFFD54A));
		}
		else if (m.getRecordName() != null && !Double.isNaN(m.getRecordChance()))
		{
			final String line = "Rarest yet: " + m.getRecordName() + " " + LuckMath.formatRate(m.getRecordChance());
			Gfx.text(g, Gfx.wrap(g, line, s.small(16f), w, 1).get(0), x, y, s.small(16f), Gfx.TEXT_DIM);
		}
	}

	/** Mini chart of the share of players with the drop by each kill count, drawn left to right. */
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
		double ly;
		for (int i = 0; i <= drawn; i++)
		{
			lx = x + w * (double) i / steps;
			ly = y + h - h * LuckMath.chanceWithin(p, (int) Math.round(maxK * i / steps));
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
		g.setPaint(new GradientPaint(0, y, Gfx.alpha(m.getTier().getPrimary(), 120), 0, y + h,
			Gfx.alpha(m.getTier().getPrimary(), 10)));
		g.fill(area);
		g.setStroke(new BasicStroke(1.5f));
		g.setColor(Gfx.lighter(m.getTier().getPrimary(), 0.35f));
		g.draw(line);
		g.setStroke(new BasicStroke(1f));
		final double kx = x + w * Math.min(1, kc / maxK);
		if (c >= 1 || kx <= lx)
		{
			final double ky = y + h - h * LuckMath.chanceWithin(p, kc);
			g.setColor(new Color(255, 255, 255, 120));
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
		final int x = RIGHT_X + 18;
		final int w = PANEL_W - 36;
		int y = PANEL_Y + 52;
		if (m.getTabName() != null)
		{
			Gfx.text(g, m.getTabName().toUpperCase(), x, y, s.small(16f), Gfx.TEXT_DIM);
		}
		y += 24;
		final String name = m.getPageName() == null ? "Unknown page" : m.getPageName();
		Gfx.text(g, name, x, y, Gfx.fit(g, name, s.getBold(), new float[]{24f, 16f}, w), Gfx.OSRS_ORANGE);
		y += 20;
		if (m.getPageTotal() > 0)
		{
			final boolean known = m.hasPageProgress();
			final double before = known ? (m.getPageObtained() - 1) / (double) m.getPageTotal() : 0;
			final double after = known ? m.getPageObtained() / (double) m.getPageTotal() : 0;
			Gfx.text(g, "OBTAINED", x, y, s.small(16f), Gfx.TEXT_DIM);
			final Color oc = !known ? Color.WHITE
				: m.getPageObtained() >= m.getPageTotal() ? Gfx.OSRS_GREEN : Gfx.OSRS_YELLOW;
			Gfx.textRight(g, known ? m.getPageObtained() + " / " + m.getPageTotal() : "? / " + m.getPageTotal(), x + w, y,
				s.bold(16f), oc);
			Parts.bar(g, x, y + 6, w, 8, before + (after - before) * c,
				m.isPageComplete() ? Parts.LUCKY : m.getTier().getPrimary());
		}
		slots(g, m, s, c);
	}

	/** Slot grid geometry, shared by painting and hover. */
	private static final class Grid
	{
		final List<Rectangle> cells = new ArrayList<>();
		int shown;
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
		final int x = RIGHT_X + 14;
		final int w = PANEL_W - 28;
		final int y = SLOTS_Y;
		final int h = PANEL_Y + PANEL_H - 10 - y;
		int cw = 48;
		int ch = 44;
		if (list.size() > (w / cw) * (h / ch))
		{
			cw = 40;
			ch = 36;
		}
		final int cols = w / cw;
		final int rows = Math.max(1, h / ch);
		final boolean overflow = list.size() > cols * rows;
		gr.shown = overflow ? cols * rows - 1 : list.size();
		final int ox = x + (w - cols * cw) / 2;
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
			g.setColor(new Color(255, 255, 255, 10));
			g.fill(Gfx.round(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 4));
			if (isNew)
			{
				g.setPaint(new RadialGradientPaint(new Point2D.Float((float) r.getCenterX(), (float) r.getCenterY()),
					r.width * 0.8f, new float[]{0f, 1f}, new Color[]{Gfx.alpha(m.getTier().getPrimary(), 0.75f * c),
					Gfx.alpha(m.getTier().getPrimary(), 0f)}));
				g.fillRect(r.x - 8, r.y - 8, r.width + 16, r.height + 16);
				g.setColor(Gfx.alpha(Gfx.lighter(m.getTier().getPrimary(), 0.4f), c));
				g.draw(Gfx.round(r.x + 1.5, r.y + 1.5, r.width - 3, r.height - 3, 4));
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
				Parts.icon(ig, slot.getIcon(), s, (int) r.getCenterX(), (int) r.getCenterY(), 1);
				ig.dispose();
			}
		}
		if (gr.more != null)
		{
			Gfx.textCentered(g, "+" + (list.size() - gr.shown), (int) gr.more.getCenterX(), (int) gr.more.getCenterY() + 6,
				s.bold(16f), Gfx.TEXT_DIM);
		}
	}

	private static void tiles(Graphics2D g, PopupModel m, Style s, float c)
	{
		final RarityTier t = m.getTier();
		// Trip.
		if (m.hasSession())
		{
			tileText(g, s, 0, "THIS TRIP", Gfx.number(Math.round(m.getSessionKills() * c)) + " kills", Color.WHITE,
				"in " + duration(m.getSessionMinutes()));
		}
		else
		{
			tileText(g, s, 0, "OBTAINED", Gfx.time(m.getTimestampMillis()), Color.WHITE, Gfx.date(m.getTimestampMillis()));
		}
		// Value.
		if (m.isPet())
		{
			tileText(g, s, 1, "VALUE", "Priceless", RarityTier.PET.getPrimary(), "it's a pet");
		}
		else
		{
			tileText(g, s, 1, m.isValueIsAlch() ? "ALCH VALUE" : "GE VALUE",
				m.getValue() > 0 ? Gfx.shortGp(Math.round(m.getValue() * (double) c)) : "-", Parts.valueColor(m.getValue()),
				m.getValue() > 0 ? Gfx.number(m.getValue()) + " gp" : null);
		}
		// Log slot number and the next hundred.
		if (m.hasLogProgress())
		{
			final int next = (m.getLogObtained() / 100 + 1) * 100;
			final String sub = m.getLogObtained() >= m.getLogTotal() ? "log complete!"
				: Math.min(next, m.getLogTotal()) - m.getLogObtained() + " to " + Gfx.number(Math.min(next, m.getLogTotal()));
			tileText(g, s, 2, "LOG SLOT", "#" + Gfx.number(Math.round(m.getLogObtained() * (0.9 + 0.1 * c))), Color.WHITE, null);
			tileBar(g, 2, m.getLogObtained() / (double) m.getLogTotal() * c, t.getPrimary(), sub, s);
		}
		else
		{
			tileText(g, s, 2, "LOG SLOT", "-", Color.WHITE, null);
		}
		// Tab.
		if (m.hasTabProgress())
		{
			tileText(g, s, 3, m.getTabName().toUpperCase() + " TAB", m.getTabObtained() + " / " + m.getTabTotal(),
				Color.WHITE, null);
			tileBar(g, 3, m.getTabObtained() / (double) m.getTabTotal() * c, new Color(0xC9A227),
				Gfx.percent(100.0 * m.getTabObtained() / m.getTabTotal()), s);
		}
		else
		{
			tileText(g, s, 3, "OBTAINED", Gfx.time(m.getTimestampMillis()), Color.WHITE, Gfx.date(m.getTimestampMillis()));
		}
	}

	private static String duration(int minutes)
	{
		if (minutes < 60)
		{
			return minutes + " min";
		}
		return minutes / 60 + "h " + minutes % 60 + "m";
	}

	private static void tileText(Graphics2D g, Style s, int i, String label, String value, Color c, String sub)
	{
		final int x = tileX(i);
		final int w = TILE_W;
		final Font lf = s.small(16f);
		Gfx.spacedCentered(g, label, x + w / 2, TILE_Y + 22, lf, Gfx.TEXT_DIM,
			Gfx.spacedWidth(g, label, lf, 2) <= w - 16 ? 2 : 0);
		final Font vf = Gfx.fit(g, value, s.getBold(), new float[]{32f, 24f, 16f}, w - 16);
		Gfx.textCentered(g, value, x + w / 2, TILE_Y + 54, vf, c);
		if (sub != null)
		{
			Gfx.textCentered(g, sub, x + w / 2, TILE_Y + 76, s.small(16f), Gfx.TEXT_DIM);
		}
	}

	private static void tileBar(Graphics2D g, int i, double frac, Color c, String sub, Style s)
	{
		final int x = tileX(i);
		Parts.bar(g, x + 16, TILE_Y + 62, TILE_W - 32, 5, frac, c);
		if (sub != null)
		{
			Gfx.textCentered(g, sub, x + TILE_W / 2, TILE_Y + 82, s.small(16f), Gfx.TEXT_DIM);
		}
	}

	/** "Name  -  World 420  -  30 Nov 2026  14:32" along the bottom edge. */
	private static void signature(Graphics2D g, PopupModel m, Style s)
	{
		final StringBuilder sb = new StringBuilder();
		if (m.getPlayerName() != null)
		{
			sb.append(m.getPlayerName()).append("   -   ");
		}
		if (m.getWorld() > 0)
		{
			sb.append("World ").append(m.getWorld()).append("   -   ");
		}
		sb.append(Gfx.date(m.getTimestampMillis())).append("   ").append(Gfx.time(m.getTimestampMillis()));
		final String text = sb.toString().toUpperCase();
		final Font f = s.small(16f);
		final int tw = Gfx.spacedWidth(g, text, f, 2);
		Gfx.spacedCentered(g, text, CX, H - 16, f, Gfx.TEXT_DIM, 2);
		g.setColor(Gfx.alpha(m.getTier().getPrimary(), 120));
		g.fillRect(CX - tw / 2 - 70, H - 21, 54, 1);
		g.fillRect(CX + tw / 2 + 16, H - 21, 54, 1);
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
			out.add(new Hotspot(new Rectangle(LEFT_X + 18, CURVE_Y, PANEL_W - 36, CURVE_H), fx ->
			{
				final int k = Math.max(1, (int) Math.round(fx * maxK));
				return Arrays.asList("By kill " + Gfx.number(k) + ":",
					Gfx.percent(100 * LuckMath.chanceWithin(m.getDropChance(), k)) + " of players have it");
			}));
			out.add(new Hotspot(new Rectangle(LEFT_X + 18, PANEL_Y + 112, PANEL_W - 36, 44), fx -> Arrays.asList(
				Parts.luckSentence(m), Parts.ratesSentence(m),
				"Half of players have it by kill " + Gfx.number(Math.round(Math.log(0.5) / Math.log1p(-m.getDropChance()))))));
		}
		if (m.hasSession())
		{
			out.add(new Hotspot(new Rectangle(tileX(0), TILE_Y, TILE_W, TILE_H), fx -> Arrays.asList(
				"Trip started at kill " + Gfx.number(m.getKillCount() - m.getSessionKills() + 1),
				m.getSessionKills() + " kills in " + duration(m.getSessionMinutes()))));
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

	private static List<String> slotLines(PopupModel m, PopupModel.PageSlot slot)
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

	private static List<String> heroLines(PopupModel m)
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

	private static float clamp(float v)
	{
		return Math.max(0, Math.min(1, v));
	}

	private static float ease(float v)
	{
		return 1 - (float) Math.pow(1 - v, 3);
	}

	private static float alpha(float r, float from, float to)
	{
		return ease(clamp((r - from) / (to - from)));
	}
}
