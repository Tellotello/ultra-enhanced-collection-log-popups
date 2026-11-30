package com.clogpopupultra.render;

import com.clogpopupultra.RarityTier;
import com.clogpopupultra.data.LuckMath;
import com.clogpopupultra.model.PopupModel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

/**
 * "Luck report": a dark glass stat sheet built around a chart of how many players would have the item by each kill
 * count, with your drop marked on the curve. Without a drop rate the chart becomes page and log progress rings.
 */
public class LuckReportDesign implements PopupDesign
{
	private static final int W = 680;
	private static final int H = 350;
	private static final int ICON_X = 112;
	private static final int ICON_Y = 112;
	private static final int ICON_R = 76;
	private static final int CH_X = 270;
	private static final int CH_Y = 64;
	private static final int CH_W = 384;
	private static final int CH_H = 168;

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
		return Gfx.round(0, 0, W, H, 16);
	}

	@Override
	public Point iconCenter(PopupModel m)
	{
		return new Point(ICON_X, ICON_Y);
	}

	@Override
	public int iconRadius(PopupModel m)
	{
		return ICON_R;
	}

	@Override
	public void paint(Graphics2D g, PopupModel m, Style s)
	{
		final RarityTier t = m.getTier();
		final Shape body = outline(m);
		final float bg = s.getBackgroundOpacity() / 100f;
		g.setColor(Gfx.alpha(new Color(0x0D1015), 0.93f * bg));
		g.fill(body);
		g.setPaint(new RadialGradientPaint(new Point2D.Float(ICON_X, ICON_Y), 300,
			new float[]{0f, 1f}, new Color[]{Gfx.alpha(t.getSecondary(), 0.6f * bg), Gfx.alpha(t.getSecondary(), 0f)}));
		g.fill(body);
		g.setStroke(new BasicStroke(1.5f));
		g.setColor(Gfx.alpha(t.getPrimary(), 150));
		g.draw(Gfx.round(0.75, 0.75, W - 1.5, H - 1.5, 16));
		// Accent along the top edge.
		g.setPaint(new GradientPaint(0, 0, Gfx.alpha(t.getPrimary(), 0), W / 2f, 0, t.getPrimary(), true));
		g.fillRect(40, 0, W - 80, 3);

		// Icon in a soft square.
		g.setColor(new Color(255, 255, 255, 14));
		g.fill(Gfx.round(ICON_X - ICON_R, ICON_Y - ICON_R, ICON_R * 2, ICON_R * 2, 18));
		g.setColor(Gfx.alpha(t.getPrimary(), 120));
		g.draw(Gfx.round(ICON_X - ICON_R + 0.5, ICON_Y - ICON_R + 0.5, ICON_R * 2 - 1, ICON_R * 2 - 1, 18));
		g.setPaint(new RadialGradientPaint(new Point2D.Float(ICON_X, ICON_Y), ICON_R,
			new float[]{0f, 1f}, new Color[]{Gfx.alpha(t.getPrimary(), 110), Gfx.alpha(t.getPrimary(), 0)}));
		g.fill(Gfx.round(ICON_X - ICON_R, ICON_Y - ICON_R, ICON_R * 2, ICON_R * 2, 18));
		Parts.icon(g, m.getIcon(), s, ICON_X, ICON_Y, 4);

		int y = ICON_Y + ICON_R + 30;
		final Font nf = Gfx.fit(g, m.getItemName(), s.getBold(), new float[]{24f, 16f}, 220);
		for (String line : Gfx.wrap(g, m.getItemName(), nf, 220, 2))
		{
			Gfx.textCentered(g, line, ICON_X, y, nf, Color.WHITE);
			y += 22;
		}
		Gfx.textCentered(g, Parts.sourceLine(m), ICON_X, y, s.small(16f), Gfx.TEXT_DIM);
		y += 8;
		final int cw = g.getFontMetrics(s.small(16f)).stringWidth(t.getLabel().toUpperCase()) + 14;
		Parts.chip(g, s, ICON_X - cw / 2, y, t.getLabel().toUpperCase(), t.getPrimary());

		// Header over the chart.
		Gfx.text(g, "NEW COLLECTION LOG SLOT", CH_X, 30, s.bold(16f), Gfx.OSRS_ORANGE);
		int bx = W - 20;
		final java.util.List<String[]> badges = Parts.badges(m);
		for (int i = badges.size() - 1; i >= 0; i--)
		{
			final String[] b = badges.get(i);
			bx -= g.getFontMetrics(s.small(16f)).stringWidth(b[0]) + 14;
			Parts.chip(g, s, bx, 16, b[0], Parts.badgeColor(b[1], t));
			bx -= 6;
		}

		if (m.hasDropChance() && m.hasKillCount())
		{
			chart(g, s, m);
		}
		else
		{
			rings(g, s, m);
		}

		// Tiles.
		final int ty = H - 70;
		final int tw = (W - CH_X - 16 - 4 * 6) / 4;
		final String[][] tiles = {
			{"DROP RATE", m.hasDropChance() ? LuckMath.formatRate(m.getDropChance()) : "-"},
			{m.getKillCountLabel() == null ? "KILL COUNT" : m.getKillCountLabel().toUpperCase(),
				m.hasKillCount() ? Gfx.number(m.getKillCount()) : "-"},
			{"VALUE", Parts.valueText(m)},
			{"PAGE", m.hasPageProgress() ? m.getPageObtained() + "/" + m.getPageTotal() : "-"},
		};
		for (int i = 0; i < tiles.length; i++)
		{
			final Color c = i == 2 ? Parts.valueColor(m.getValue()) : Color.WHITE;
			Parts.statTile(g, s, t, CH_X - 6 + i * (tw + 6), ty, tw, 52, tiles[i][0], tiles[i][1], c);
		}
		Gfx.textRight(g, Gfx.date(m.getTimestampMillis()) + "  " + Gfx.time(m.getTimestampMillis()), W - 18, H - 6,
			s.small(16f), Gfx.TEXT_DIM);
	}

	private static void chart(Graphics2D g, Style s, PopupModel m)
	{
		final RarityTier t = m.getTier();
		final double p = m.getDropChance();
		final int kc = m.getKillCount();
		// Show up to the 95th percentile kill count, or a bit past the player's.
		final double k95 = Math.log(0.05) / Math.log1p(-p);
		final double maxK = Math.max(k95, kc * 1.15);

		Gfx.text(g, "Players with this drop by each kill count", CH_X, 52, s.small(16f), Gfx.TEXT_DIM);

		// Grid.
		g.setStroke(new BasicStroke(1f));
		for (int i = 0; i <= 4; i++)
		{
			final int gy = CH_Y + CH_H - CH_H * i / 4;
			g.setColor(new Color(255, 255, 255, i == 0 ? 60 : 22));
			g.drawLine(CH_X, gy, CH_X + CH_W, gy);
			Gfx.textRight(g, (25 * i) + "%", CH_X - 4, gy + 5, s.small(16f), Gfx.TEXT_DIM);
		}

		// Curve: everything up to the player's kill count in the tier colour, the rest dim.
		final Path2D before = new Path2D.Double();
		final Path2D after = new Path2D.Double();
		final Path2D line = new Path2D.Double();
		final int steps = 120;
		final double kx = CH_X + CH_W * Math.min(1, kc / maxK);
		before.moveTo(CH_X, CH_Y + CH_H);
		after.moveTo(kx, CH_Y + CH_H);
		for (int i = 0; i <= steps; i++)
		{
			final double k = maxK * i / steps;
			final double x = CH_X + CH_W * (double) i / steps;
			final double y = CH_Y + CH_H - CH_H * LuckMath.chanceWithin(p, (int) Math.round(k));
			if (i == 0)
			{
				line.moveTo(x, y);
			}
			else
			{
				line.lineTo(x, y);
			}
			if (x <= kx)
			{
				before.lineTo(x, y);
			}
			if (x >= kx)
			{
				after.lineTo(x, y);
			}
		}
		final double ky = CH_Y + CH_H - CH_H * LuckMath.chanceWithin(p, kc);
		before.lineTo(kx, ky);
		before.lineTo(kx, CH_Y + CH_H);
		before.closePath();
		after.lineTo(CH_X + CH_W, CH_Y + CH_H);
		after.closePath();
		g.setPaint(new GradientPaint(0, CH_Y, Gfx.alpha(t.getPrimary(), 150), 0, CH_Y + CH_H, Gfx.alpha(t.getPrimary(), 20)));
		g.fill(before);
		g.setColor(new Color(255, 255, 255, 18));
		g.fill(after);
		g.setStroke(new BasicStroke(2f));
		g.setColor(Gfx.lighter(t.getPrimary(), 0.35f));
		g.draw(line);

		// Median marker.
		final double k50 = Math.log(0.5) / Math.log1p(-p);
		final double mx = CH_X + CH_W * (k50 / maxK);
		g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, new float[]{3f, 3f}, 0f));
		g.setColor(new Color(255, 255, 255, 90));
		g.draw(new java.awt.geom.Line2D.Double(mx, CH_Y, mx, CH_Y + CH_H));
		g.setStroke(new BasicStroke(1f));
		Gfx.textCentered(g, "half by " + Gfx.number(Math.round(k50)), (int) mx, CH_Y + CH_H + 16, s.small(16f), Gfx.TEXT_DIM);

		// You.
		g.setColor(Color.WHITE);
		g.draw(new java.awt.geom.Line2D.Double(kx, ky, kx, CH_Y + CH_H));
		final Color lc = Parts.luckColor(m);
		g.setColor(lc);
		g.fill(new Ellipse2D.Double(kx - 6, ky - 6, 12, 12));
		g.setColor(Color.WHITE);
		g.setStroke(new BasicStroke(2f));
		g.draw(new Ellipse2D.Double(kx - 6, ky - 6, 12, 12));
		g.setStroke(new BasicStroke(1f));
		final String you = "You: " + Gfx.number(kc) + " kc";
		final String verdict = LuckMath.verdict(p, kc) + " - " + Parts.luckSentence(m);
		final Font f = s.bold(16f);
		final int tw = Math.max(g.getFontMetrics(f).stringWidth(you), g.getFontMetrics(s.small(16f)).stringWidth(verdict)) + 16;
		int lx = (int) kx + 12;
		if (lx + tw > CH_X + CH_W)
		{
			lx = (int) kx - 12 - tw;
		}
		final int ly = (int) Math.max(CH_Y + 2, Math.min(ky - 44, CH_Y + CH_H - 50));
		g.setColor(new Color(0, 0, 0, 190));
		g.fill(Gfx.round(lx, ly, tw, 40, 6));
		g.setColor(Gfx.alpha(lc, 180));
		g.draw(Gfx.round(lx + 0.5, ly + 0.5, tw - 1, 39, 6));
		Gfx.text(g, you, lx + 8, ly + 17, f, Color.WHITE);
		Gfx.text(g, verdict, lx + 8, ly + 34, s.small(16f), lc);
	}

	/** Page and log progress as two rings, for items with no drop rate (clues, minigames, shops). */
	private static void rings(Graphics2D g, Style s, PopupModel m)
	{
		final RarityTier t = m.getTier();
		ring(g, s, CH_X + 90, CH_Y + 88, 66, m.hasPageProgress() ? m.getPageObtained() / (double) m.getPageTotal() : -1,
			m.hasPageProgress() ? m.getPageObtained() + "/" + m.getPageTotal() : "?", "THIS PAGE", t.getPrimary());
		ring(g, s, CH_X + CH_W - 90, CH_Y + 88, 66, m.hasLogProgress() ? m.getLogObtained() / (double) m.getLogTotal() : -1,
			m.hasLogProgress() ? Gfx.number(m.getLogObtained()) : "?", "WHOLE LOG", new Color(0xC9A227));
	}

	private static void ring(Graphics2D g, Style s, int cx, int cy, int r, double frac, String big, String label, Color c)
	{
		g.setStroke(new BasicStroke(12f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setColor(new Color(255, 255, 255, 25));
		g.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
		if (frac > 0)
		{
			g.setColor(c);
			g.draw(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, 90, -360 * frac, Arc2D.OPEN));
		}
		g.setStroke(new BasicStroke(1f));
		Gfx.textCentered(g, big, cx, cy + 8, Gfx.fit(g, big, s.getBold(), new float[]{24f, 16f}, r * 2 - 30), Color.WHITE);
		Gfx.textCentered(g, label, cx, cy + 26, s.small(16f), Gfx.TEXT_DIM);
		if (frac >= 0)
		{
			Gfx.textCentered(g, Gfx.percent(100 * frac), cx, cy - 16, s.small(16f), c);
		}
	}
}
