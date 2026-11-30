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
import java.awt.Shape;
import java.awt.geom.Path2D;

/**
 * "Broadcast banner": a wide cinematic strip for the top of the screen. Medallion on the left, a huge name in the
 * middle, three key stats on the right and the page's slots as a segmented bar along the bottom.
 */
public class BannerDesign implements PopupDesign
{
	private static final int W = 800;
	private static final int H = 206;
	private static final int MED_X = 112;
	private static final int MED_Y = 103;
	private static final int MED_R = 82;
	private static final int TEXT_X = 218;
	private static final int STATS_X = 600;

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
		final Path2D p = new Path2D.Double();
		p.moveTo(30, 0);
		p.lineTo(W - 30, 0);
		p.lineTo(W, H / 2.0);
		p.lineTo(W - 30, H);
		p.lineTo(30, H);
		p.lineTo(0, H / 2.0);
		p.closePath();
		return p;
	}

	@Override
	public Point iconCenter(PopupModel m)
	{
		return new Point(MED_X, MED_Y);
	}

	@Override
	public int iconRadius(PopupModel m)
	{
		return MED_R;
	}

	@Override
	public void paint(Graphics2D g, PopupModel m, Style s)
	{
		final RarityTier t = m.getTier();
		final Shape body = outline(m);
		final float bg = s.getBackgroundOpacity() / 100f;

		g.setPaint(new GradientPaint(0, 0, Gfx.alpha(new Color(0x2E2822), bg), 0, H, Gfx.alpha(new Color(0x120F0C), bg)));
		g.fill(body);
		// Tier tint sweeping in from the left behind the medallion.
		g.setPaint(new GradientPaint(0, 0, Gfx.alpha(t.getSecondary(), 0.55f * bg), W * 0.55f, 0, Gfx.alpha(t.getSecondary(), 0f)));
		g.fill(body);
		Parts.noise(g, body, W, H, 11, 22);

		// Gilded edges.
		g.setStroke(new BasicStroke(3f));
		g.setPaint(new GradientPaint(0, 0, Gfx.lighter(t.getPrimary(), 0.35f), W, 0, t.getSecondary()));
		g.draw(body);
		g.setStroke(new BasicStroke(1f));
		g.setColor(Gfx.alpha(t.getPrimary(), 100));
		final Path2D inner = new Path2D.Double();
		inner.moveTo(36, 8);
		inner.lineTo(W - 36, 8);
		inner.lineTo(W - 9, H / 2.0);
		inner.lineTo(W - 36, H - 8);
		inner.lineTo(36, H - 8);
		inner.lineTo(9, H / 2.0);
		inner.closePath();
		g.draw(inner);

		Parts.medallion(g, m, s, MED_X, MED_Y, MED_R, 4);

		// Caption + tier.
		final int capW = Gfx.text(g, "NEW COLLECTION LOG SLOT", TEXT_X, 42, s.bold(16f), Gfx.OSRS_ORANGE);
		Parts.chip(g, s, TEXT_X + capW + 10, 28, t.getLabel().toUpperCase(), t.getPrimary());

		// Name, as big as fits.
		final int nameMax = STATS_X - TEXT_X - 20;
		final Font nameFont = Gfx.fit(g, m.getItemName(), s.getBold(), new float[]{48f, 40f, 32f, 24f}, nameMax);
		final String name = Gfx.wrap(g, m.getItemName(), nameFont, nameMax, 1).get(0);
		Gfx.gradientText(g, name, TEXT_X, 94, nameFont, Color.WHITE, Gfx.lighter(t.getPrimary(), 0.4f));

		String sub = Parts.sourceLine(m);
		if (m.hasKillCount())
		{
			sub += "   |   " + Gfx.number(m.getKillCount()) + " " + kcWord(m);
		}
		Gfx.text(g, sub, TEXT_X, 124, s.plain(16f), Gfx.TEXT_LIGHT);
		int bx = TEXT_X;
		for (String[] b : Parts.badges(m))
		{
			bx += Parts.chip(g, s, bx, 134, b[0], Parts.badgeColor(b[1], t)) + 6;
		}

		// Stats column.
		g.setColor(Gfx.alpha(t.getPrimary(), 80));
		g.fillRect(STATS_X - 14, 26, 1, 128);
		stat(g, s, 30, "DROP RATE", m.hasDropChance() ? LuckMath.formatRate(m.getDropChance()) : "-", Color.WHITE);
		if (m.hasDropChance() && m.hasKillCount())
		{
			final double had = LuckMath.chanceWithin(m.getDropChance(), m.getKillCount());
			final String luck = had <= 0.5 ? "Top " + Gfx.percent(100 * had) : "Drier than " + Gfx.percent(100 * had);
			stat(g, s, 72, "LUCK", luck, Parts.luckColor(m));
		}
		else
		{
			stat(g, s, 72, "OBTAINED", Gfx.date(m.getTimestampMillis()), Gfx.TEXT_LIGHT);
		}
		stat(g, s, 114, "VALUE", Parts.valueText(m), Parts.valueColor(m.getValue()));

		// Page slots as a segmented bar.
		final int sy = 166;
		final int sx = TEXT_X;
		final int sw = W - 60 - sx;
		if (m.getPageTotal() > 0)
		{
			segments(g, m, sx, sy, sw, 12);
			String right = m.hasPageProgress() ? "Page " + m.getPageObtained() + "/" + m.getPageTotal() : m.getPageTotal() + " slots";
			if (m.hasLogProgress())
			{
				right += "   Log " + Gfx.number(m.getLogObtained()) + "/" + Gfx.number(m.getLogTotal());
			}
			Gfx.textRight(g, right, sx + sw, sy + 30, s.small(16f), Gfx.TEXT_DIM);
			Gfx.text(g, Gfx.date(m.getTimestampMillis()) + "  " + Gfx.time(m.getTimestampMillis()), sx, sy + 30,
				s.small(16f), Gfx.TEXT_DIM);
		}
	}

	private static String kcWord(PopupModel m)
	{
		return m.getKillCountLabel() == null ? "KC" : m.getKillCountLabel();
	}

	private static void stat(Graphics2D g, Style s, int y, String label, String value, Color c)
	{
		Gfx.text(g, label, STATS_X, y + 12, s.small(16f), Gfx.TEXT_DIM);
		final Font f = Gfx.fit(g, value, s.getBold(), new float[]{24f, 16f}, W - 40 - STATS_X);
		Gfx.text(g, value, STATS_X, y + 34, f, c);
	}

	/** One segment per slot on the page: gold if obtained, the tier colour for this drop, dark if missing. */
	private static void segments(Graphics2D g, PopupModel m, int x, int y, int w, int h)
	{
		final int n = m.getPageTotal();
		final double gap = n > 40 ? 1 : 2;
		final double sw = (w - gap * (n - 1)) / n;
		for (int i = 0; i < n; i++)
		{
			final boolean known = m.getPageSlots() != null && i < m.getPageSlots().size();
			final PopupModel.PageSlot slot = known ? m.getPageSlots().get(i) : null;
			// Without the slot list, fill by count: obtained ones first, this drop last.
			final boolean isNew = slot != null ? slot.getItemId() == m.getItemId() : i == m.getPageObtained() - 1;
			final boolean has = slot != null ? slot.isObtained() : i < m.getPageObtained();
			final Color c;
			if (isNew)
			{
				c = Gfx.lighter(m.getTier().getPrimary(), 0.2f);
			}
			else if (has)
			{
				c = new Color(0xC9A227);
			}
			else
			{
				c = new Color(0x2A2520);
			}
			final double sx = x + i * (sw + gap);
			g.setColor(c);
			g.fill(new java.awt.geom.Rectangle2D.Double(sx, y, sw, h));
			if (isNew)
			{
				g.setColor(Color.WHITE);
				g.draw(new java.awt.geom.Rectangle2D.Double(sx - 1, y - 2, sw + 1, h + 3));
			}
		}
	}
}
