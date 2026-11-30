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
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * "Broadcast banner": a wide strip for the top of the screen, out of the way of the game. Medallion with the item on
 * the left; name, kill count and the page's slots in the middle; drop rate, luck and value on the right.
 */
public class BannerDesign implements PopupDesign
{
	private static final int W = 760;
	private static final int H = 164;
	private static final int MED_X = 86;
	private static final int MED_Y = H / 2;
	private static final int MED_R = 62;
	private static final int TEXT_X = 170;
	private static final int STATS_X = 584;
	private static final int ROW_Y = 118;
	private static final int ROW_H = 36;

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
		p.moveTo(24, 0);
		p.lineTo(W - 24, 0);
		p.lineTo(W, H / 2.0);
		p.lineTo(W - 24, H);
		p.lineTo(24, H);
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

		g.setPaint(new GradientPaint(0, 0, Gfx.alpha(new Color(0x2E2822), bg), 0, H, Gfx.alpha(new Color(0x110E0B), bg)));
		g.fill(body);
		g.setPaint(new GradientPaint(0, 0, Gfx.alpha(t.getSecondary(), 0.6f * bg), W * 0.5f, 0, Gfx.alpha(t.getSecondary(), 0f)));
		g.fill(body);
		Parts.noise(g, body, W, H, 11, 20);
		g.setStroke(new BasicStroke(3f));
		g.setPaint(new GradientPaint(0, 0, Gfx.lighter(t.getPrimary(), 0.4f), W, 0, t.getSecondary()));
		g.draw(body);
		g.setStroke(new BasicStroke(1f));
		g.setColor(Gfx.alpha(t.getPrimary(), 100));
		final Path2D inner = new Path2D.Double();
		inner.moveTo(29, 7);
		inner.lineTo(W - 29, 7);
		inner.lineTo(W - 8, H / 2.0);
		inner.lineTo(W - 29, H - 7);
		inner.lineTo(29, H - 7);
		inner.lineTo(8, H / 2.0);
		inner.closePath();
		g.draw(inner);

		Parts.medallion(g, m, s, MED_X, MED_Y, MED_R, 3);

		// Caption, tier and badges on one line.
		final Font cap = s.bold(16f);
		int x = TEXT_X + Gfx.spacedWidth(g, "NEW COLLECTION LOG SLOT", cap, 1) + 10;
		Gfx.spaced(g, "NEW COLLECTION LOG SLOT", TEXT_X, 34, cap, Gfx.OSRS_ORANGE, 1);
		x += Parts.chip(g, s, x, 18, t.getLabel().toUpperCase(), t.getPrimary()) + 8;
		for (String[] b : Parts.badges(m))
		{
			final int w = Gfx.spacedWidth(g, b[0], s.bold(16f), 1) + 18;
			if (x + w > STATS_X - 20)
			{
				break;
			}
			x += Parts.chip(g, s, x, 18, b[0], Parts.badgeColor(b[1], t)) + 8;
		}

		// Name.
		final int maxW = STATS_X - TEXT_X - 24;
		final Font nf = Gfx.fit(g, m.getItemName(), s.getBold(), new float[]{48f, 40f, 32f, 24f}, maxW);
		Gfx.gradientText(g, Gfx.fitText(g, m.getItemName(), nf, maxW), TEXT_X, 78, nf, Color.WHITE,
			Gfx.lighter(t.getPrimary(), 0.45f));

		// Kill count, big; else the source.
		if (m.hasKillCount())
		{
			final String label = (m.getKillCountLabel() == null ? "Kill count" : m.getKillCountLabel()) + ":";
			final Font lf = s.bold(16f);
			final String lab = Gfx.fitText(g, label, lf, maxW - 110);
			final int lw = Gfx.text(g, lab, TEXT_X, 106, lf, Gfx.TEXT_LIGHT);
			Gfx.text(g, Gfx.number(m.getKillCount()), TEXT_X + lw + 8, 108, s.bold(32f), Color.WHITE);
		}
		else
		{
			Gfx.text(g, Gfx.fitText(g, Parts.sourceLine(m), s.bold(16f), maxW), TEXT_X, 106, s.bold(16f), Gfx.TEXT_LIGHT);
		}

		row(g, m, s);

		// Stats column.
		g.setColor(Gfx.alpha(t.getPrimary(), 90));
		g.fillRect(STATS_X - 14, 20, 1, H - 40);
		final int sw = W - 44 - STATS_X;
		stat(g, s, 12, sw, m.isRateEstimated() ? "DROP RATE (EST.)" : "DROP RATE", m.hasDropChance() ? (m.isRateEstimated() ? "~" : "") + LuckMath.formatRate(m.getDropChance()) : "No fixed rate",
			m.hasDropChance() ? Color.WHITE : Gfx.TEXT_LIGHT);
		if (m.hasDropChance() && m.hasKillCount())
		{
			final double had = LuckMath.chanceWithin(m.getDropChance(), m.getKillCount());
			stat(g, s, 58, sw, "LUCK - " + LuckMath.verdict(m.getDropChance(), m.getKillCount()).toUpperCase(),
				had <= 0.5 ? "Top " + Gfx.percent(100 * had) : "Drier than " + Gfx.percent(100 * had), Parts.luckColor(m));
		}
		else if (m.hasLogProgress())
		{
			stat(g, s, 58, sw, "LOG SLOT", "#" + Gfx.number(m.getLogObtained()), Color.WHITE);
		}
		stat(g, s, 104, sw, "VALUE", m.isPet() ? "Priceless" : Parts.valueText(m),
			m.isPet() ? RarityTier.PET.getPrimary() : Parts.valueColor(m.getValue()));
	}

	private static void stat(Graphics2D g, Style s, int y, int w, String label, String value, Color c)
	{
		Gfx.text(g, Gfx.fitText(g, label, s.bold(16f), w), STATS_X, y + 14, s.bold(16f), Gfx.TEXT_DIM);
		final Font f = Gfx.fit(g, value, s.getBold(), new float[]{32f, 24f, 16f}, w);
		Gfx.text(g, Gfx.fitText(g, value, f, w), STATS_X, y + 42, f, c);
	}

	/** Where the page's slot icons go, or null for a plain bar when they don't fit. */
	private static List<Rectangle> cells(PopupModel m)
	{
		final List<PopupModel.PageSlot> slots = m.getPageSlots();
		if (slots == null || slots.isEmpty())
		{
			return null;
		}
		final int w = STATS_X - TEXT_X - 70;
		final int cw = 38;
		if (slots.size() * cw > w)
		{
			return null;
		}
		final List<Rectangle> out = new ArrayList<>();
		for (int i = 0; i < slots.size(); i++)
		{
			out.add(new Rectangle(TEXT_X + i * cw, ROW_Y, cw, ROW_H));
		}
		return out;
	}

	/** The page as a row of slot icons (or a segmented bar for big pages) and its count. */
	private static void row(Graphics2D g, PopupModel m, Style s)
	{
		if (m.getPageTotal() <= 0)
		{
			return;
		}
		final RarityTier t = m.getTier();
		final String count = (m.hasPageProgress() ? m.getPageObtained() : "?") + " / " + m.getPageTotal();
		final Color cc = !m.hasPageProgress() ? Color.WHITE
			: m.getPageObtained() >= m.getPageTotal() ? Gfx.OSRS_GREEN : Gfx.OSRS_YELLOW;
		Gfx.textRight(g, count, STATS_X - 24, ROW_Y + 24, s.bold(16f), cc);

		final List<Rectangle> cells = cells(m);
		if (cells != null)
		{
			for (int i = 0; i < cells.size(); i++)
			{
				final PopupModel.PageSlot slot = m.getPageSlots().get(i);
				final Rectangle r = cells.get(i);
				final boolean isNew = slot.getItemId() == m.getItemId();
				g.setColor(new Color(0, 0, 0, 90));
				g.fill(Gfx.round(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 5));
				if (isNew)
				{
					g.setPaint(new RadialGradientPaint(new Point2D.Float((float) r.getCenterX(), (float) r.getCenterY()),
						r.width * 0.8f, new float[]{0f, 1f}, new Color[]{Gfx.alpha(t.getPrimary(), 190), Gfx.alpha(t.getPrimary(), 0)}));
					g.fillRect(r.x - 8, r.y - 8, r.width + 16, r.height + 16);
					g.setColor(Gfx.lighter(t.getPrimary(), 0.4f));
					g.setStroke(new BasicStroke(2f));
					g.draw(Gfx.round(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 5));
					g.setStroke(new BasicStroke(1f));
				}
				if (slot.getIcon() != null)
				{
					final Graphics2D ig = (Graphics2D) g.create();
					if (!isNew && m.hasPageProgress() && !slot.isObtained())
					{
						Gfx.composite(ig, 0.25f);
					}
					Parts.icon(ig, slot.getIcon(), s, (int) r.getCenterX(), (int) r.getCenterY(), 1);
					ig.dispose();
				}
			}
			return;
		}
		// Too many slots for icons: one segment each.
		final int w = STATS_X - TEXT_X - 70;
		final int n = m.getPageTotal();
		final double gap = n > 40 ? 1 : 2;
		final double sw = (w - gap * (n - 1)) / n;
		for (int i = 0; i < n; i++)
		{
			final boolean known = m.getPageSlots() != null && i < m.getPageSlots().size();
			final PopupModel.PageSlot slot = known ? m.getPageSlots().get(i) : null;
			final boolean isNew = slot != null && slot.getItemId() == m.getItemId();
			final boolean has = slot != null && m.hasPageProgress() && slot.isObtained();
			g.setColor(isNew ? Gfx.lighter(t.getPrimary(), 0.2f) : has ? new Color(0xC9A227) : new Color(0x3A332B));
			g.fill(new java.awt.geom.Rectangle2D.Double(TEXT_X + i * (sw + gap), ROW_Y + 10, sw, 14));
		}
	}

	@Override
	public List<Hotspot> hotspots(PopupModel m)
	{
		final List<Hotspot> out = new ArrayList<>();
		final List<Rectangle> cells = cells(m);
		if (cells != null)
		{
			for (int i = 0; i < cells.size(); i++)
			{
				final PopupModel.PageSlot slot = m.getPageSlots().get(i);
				out.add(new Hotspot(cells.get(i), fx -> ShowcaseDesign.slotLines(m, slot)));
			}
		}
		if (m.hasDropChance() && m.hasKillCount())
		{
			out.add(new Hotspot(new Rectangle(STATS_X, 12, W - 44 - STATS_X, 140), fx -> Arrays.asList(
				Parts.luckSentence(m), Parts.ratesSentence(m),
				"Expected around kill " + Gfx.number(Math.round(1 / m.getDropChance())))));
		}
		out.add(new Hotspot(new Rectangle(MED_X - MED_R, MED_Y - MED_R, MED_R * 2, MED_R * 2), fx ->
		{
			final List<String> l = new ArrayList<>(ShowcaseDesign.heroLines(m));
			if (m.hasLogProgress())
			{
				l.add("Log slot #" + Gfx.number(m.getLogObtained()) + " of " + Gfx.number(m.getLogTotal()));
			}
			l.add(Gfx.date(m.getTimestampMillis()) + " " + Gfx.time(m.getTimestampMillis()));
			return l;
		}));
		return out.isEmpty() ? Collections.emptyList() : out;
	}
}
