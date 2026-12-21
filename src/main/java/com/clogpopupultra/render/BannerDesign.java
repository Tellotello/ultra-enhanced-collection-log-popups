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
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * "Banner": a compact card for the top of the screen, about the size of the game's own notification. Medallion with
 * the item on the left; name, kill count, drop rate and luck, and a row of the page's slots on the right. Small at
 * 100%, so its text stays at the game fonts' own sizes on any client; the details are in the hover tooltips.
 */
public class BannerDesign implements PopupDesign
{
	private static final int W = 580;
	private static final int H = 146;
	private static final int MED_X = 76;
	private static final int MED_Y = H / 2;
	private static final int MED_R = 52;
	private static final int TEXT_X = 144;
	private static final int TEXT_R = W - 34;
	private static final int ROW_Y = 104;
	private static final int CELL_W = 38;
	private static final int CELL_H = 34;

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
		p.moveTo(20, 0);
		p.lineTo(W - 20, 0);
		p.lineTo(W, H / 2.0);
		p.lineTo(W - 20, H);
		p.lineTo(20, H);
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
		g.setPaint(new GradientPaint(0, 0, Gfx.alpha(t.getSecondary(), 0.6f * bg), W * 0.55f, 0, Gfx.alpha(t.getSecondary(), 0f)));
		g.fill(body);
		Parts.noise(g, body, W, H, 11, 20);
		g.setStroke(new BasicStroke(3f));
		g.setPaint(new GradientPaint(0, 0, Gfx.lighter(t.getPrimary(), 0.4f), W, 0, t.getSecondary()));
		g.draw(body);
		g.setStroke(new BasicStroke(1f));
		g.setColor(Gfx.alpha(t.getPrimary(), 100));
		final Path2D inner = new Path2D.Double();
		inner.moveTo(24, 6);
		inner.lineTo(W - 24, 6);
		inner.lineTo(W - 7, H / 2.0);
		inner.lineTo(W - 24, H - 6);
		inner.lineTo(24, H - 6);
		inner.lineTo(7, H / 2.0);
		inner.closePath();
		g.draw(inner);

		Parts.medallion(g, m, s, MED_X, MED_Y, MED_R, 2);

		final Font f16 = s.bold(16f);
		final int maxW = TEXT_R - TEXT_X;

		// Line 1: caption and tier.
		final String cap = m.isPreview() ? "PREVIEW" : "NEW COLLECTION LOG SLOT";
		Gfx.spaced(g, cap, TEXT_X, 32, f16, Gfx.OSRS_ORANGE, 1);
		int x = TEXT_X + Gfx.spacedWidth(g, cap, f16, 1) + 10;
		x += Parts.chip(g, s, x, 16, t.getLabel().toUpperCase(), t.getPrimary()) + 6;
		for (String[] b : Parts.badges(m))
		{
			if ("preview".equals(b[1]))
			{
				continue;
			}
			final int w = Gfx.spacedWidth(g, b[0], f16, 1) + 18;
			if (x + w > TEXT_R)
			{
				break;
			}
			x += Parts.chip(g, s, x, 16, b[0], Parts.badgeColor(b[1])) + 6;
		}
		if (m.isCloseHint() && x + Gfx.width(g, Parts.CLOSE_HINT, s.small(16f)) + 8 <= TEXT_R)
		{
			Gfx.textRight(g, Parts.CLOSE_HINT, TEXT_R, 32, s.small(16f), Gfx.TEXT_DIM);
		}

		// Line 2: the name.
		final Font nf = Gfx.fit(g, m.getItemName(), s.getBold(), new float[]{32f, 24f, 16f}, maxW);
		Gfx.gradientText(g, Gfx.fitText(g, m.getItemName(), nf, maxW), TEXT_X, 66, nf, Color.WHITE,
			Gfx.lighter(t.getPrimary(), 0.45f));

		// Line 3: kill count on the left, rate and luck on the right.
		final String right = rateText(m);
		final int rw = right.isEmpty() ? 0 : Gfx.width(g, right, f16) + 12;
		if (!right.isEmpty())
		{
			if (m.hasLuck())
			{
				final String verdict = LuckMath.verdict(m.getDropChance(), m.getKillCount());
				final int vw = Gfx.text(g, verdict, TEXT_R - Gfx.width(g, verdict, f16), 92, f16,
					Parts.luckColor(m));
				Gfx.textRight(g, Parts.shortRate(m) + "  ", TEXT_R - vw, 92, f16, Color.WHITE);
			}
			else
			{
				Gfx.textRight(g, right, TEXT_R, 92, f16, Color.WHITE);
			}
		}
		if (m.hasKillCount())
		{
			final String label = (m.getKillCountLabel() == null ? "Kill count" : m.getKillCountLabel()) + ": ";
			final String n = Gfx.number(m.getKillCount());
			final int nw = Gfx.width(g, n, f16);
			final String lab = Gfx.fitText(g, label, f16, maxW - rw - nw);
			final int lw = Gfx.text(g, lab, TEXT_X, 92, f16, Gfx.TEXT_LIGHT);
			Gfx.text(g, n, TEXT_X + lw, 92, f16, Color.WHITE);
		}
		else
		{
			Gfx.text(g, Gfx.fitText(g, Parts.sourceLine(m), f16, maxW - rw), TEXT_X, 92, f16, Gfx.TEXT_LIGHT);
		}

		row(g, m, s);
	}

	private static String rateText(PopupModel m)
	{
		if (!m.hasDropChance())
		{
			return m.hasRateRange() ? Parts.rateText(m) : m.isPet() ? "" : m.getValue() > 0 ? Parts.valueText(m) : "";
		}
		if (m.hasLuck())
		{
			return Parts.shortRate(m) + "  " + LuckMath.verdict(m.getDropChance(), m.getKillCount());
		}
		return Parts.shortRate(m);
	}

	/** Where the page's slot icons go, or null for a plain bar when they don't fit. */
	private static List<Rectangle> cells(PopupModel m)
	{
		final List<PopupModel.PageSlot> slots = m.getPageSlots();
		if (slots == null || slots.isEmpty())
		{
			return null;
		}
		final int w = TEXT_R - TEXT_X - 56;
		if (slots.size() * CELL_W > w)
		{
			return null;
		}
		final List<Rectangle> out = new ArrayList<>();
		for (int i = 0; i < slots.size(); i++)
		{
			out.add(new Rectangle(TEXT_X + i * CELL_W, ROW_Y, CELL_W, CELL_H));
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
		final String count = (m.hasPageProgress() ? m.getPageObtained() : "?") + "/" + m.getPageTotal();
		final Color cc = !m.hasPageProgress() ? Color.WHITE
			: m.getPageObtained() >= m.getPageTotal() ? Gfx.OSRS_GREEN : Gfx.OSRS_YELLOW;
		Gfx.textRight(g, count, TEXT_R, ROW_Y + 23, s.bold(16f), cc);

		final List<Rectangle> cells = cells(m);
		if (cells != null)
		{
			for (int i = 0; i < cells.size(); i++)
			{
				final PopupModel.PageSlot slot = m.getPageSlots().get(i);
				final Rectangle r = cells.get(i);
				final boolean isNew = slot.getItemId() == m.getItemId();
				g.setColor(new Color(0, 0, 0, 90));
				g.fill(Gfx.round(r.x + 1, r.y + 1, r.width - 2, r.height - 2, 4));
				if (isNew)
				{
					g.setPaint(new RadialGradientPaint(new Point2D.Float((float) r.getCenterX(), (float) r.getCenterY()),
						r.width * 0.8f, new float[]{0f, 1f}, new Color[]{Gfx.alpha(t.getPrimary(), 190), Gfx.alpha(t.getPrimary(), 0)}));
					g.fillRect(r.x - 6, r.y - 6, r.width + 12, r.height + 12);
					g.setColor(Gfx.lighter(t.getPrimary(), 0.4f));
					g.setStroke(new BasicStroke(1.5f));
					g.draw(Gfx.round(r.x + 1, r.y + 1, r.width - 2, r.height - 2, 4));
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
		final int w = TEXT_R - TEXT_X - 56;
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
			g.fill(new Rectangle2D.Double(TEXT_X + i * (sw + gap), ROW_Y + 10, sw, 12));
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
				out.add(new Hotspot(cells.get(i), fx -> HoverText.slotLines(m, slot)));
			}
		}
		// Line 3 holds the rate and luck: the full story on hover.
		out.add(new Hotspot(new Rectangle(TEXT_X, 76, TEXT_R - TEXT_X, 22), fx -> detailLines(m)));
		out.add(new Hotspot(new Rectangle(MED_X - MED_R, MED_Y - MED_R, MED_R * 2, MED_R * 2), fx -> detailLines(m)));
		return out;
	}

	/** Everything the compact card leaves out. */
	static List<String> detailLines(PopupModel m)
	{
		final List<String> l = new ArrayList<>(HoverText.heroLines(m));
		if (m.hasDropChance())
		{
			l.addAll(HoverText.rateLines(m));
			if (m.hasLuck())
			{
				l.add(Parts.luckSentence(m));
				l.add(Parts.ratesSentence(m));
				if (m.getRaidOdds() != null)
				{
					l.add(m.getRaidOdds().getAssumption());
				}
			}
		}
		else if (m.hasRateRange())
		{
			l.add("Drop rate: " + Parts.rateText(m) + ", depending on what it came from");
		}
		l.add(m.isPet() ? "Value: priceless" : m.getValue() > 0
			? (m.isValueIsAlch() ? "High alchemy: " : "Grand Exchange: ") + Gfx.number(m.getValue()) + " gp" : "No value");
		if (m.hasTrip())
		{
			l.add("This trip: " + Parts.count(m, m.getSessionKills()) + " in " + m.getSessionMinutes() + " min");
		}
		if (m.getKillsSinceLastSlot() >= 0)
		{
			l.add(Parts.count(m, m.getKillsSinceLastSlot()) + " since your last slot here");
		}
		if (m.hasLogProgress())
		{
			l.add("Collection log: " + Gfx.number(m.getLogObtained()) + " of " + Gfx.number(m.getLogTotal()));
		}
		if (m.isNewRecord())
		{
			l.add("Your rarest slot ever!");
		}
		l.add(Gfx.date(m.getTimestampMillis()) + " " + Gfx.time(m.getTimestampMillis()));
		return l;
	}
}
