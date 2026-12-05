package com.clogpopupultra.render;

import com.clogpopupultra.RarityTier;
import com.clogpopupultra.model.PopupModel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.MultipleGradientPaint;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/**
 * "Collectible card": a trading card with a foil border in the tier's colours. The item floats in the art window,
 * then the tier and where it's from, the facts as a short list, a line about the kill count and trip, and the page's
 * slots along the bottom with the set count.
 */
public class CardDesign implements PopupDesign
{
	private static final int W = 340;
	private static final int H = 492;
	private static final int FOIL = 7;
	private static final int IN = FOIL + 12;
	private static final int IW = W - 2 * IN;
	private static final int ART_Y = 58;
	private static final int ART_H = 204;
	private static final int TIER_Y = ART_Y + ART_H + 10;
	private static final int ROWS_Y = TIER_Y + 50;
	private static final int ROW_H = 22;
	private static final int SLOT_W = 24;
	private static final int SLOT_H = 24;

	static final Color CREAM = new Color(0xFFF8EC);
	static final Color MUTED = new Color(0xC9C1D2);
	static final Color FAINT = new Color(0xA49CAE);
	static final Color GOLD = new Color(0xFFB547);
	private static final Color PANEL = new Color(0x15121B);
	private static final Color ART = new Color(0x0D0B10);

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
		return Gfx.round(0, 0, W, H, 14);
	}

	@Override
	public Point iconCenter(PopupModel m)
	{
		return new Point(W / 2, ART_Y + 90);
	}

	@Override
	public int iconRadius(PopupModel m)
	{
		return 64;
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
	public void paint(Graphics2D g, PopupModel m, Style s)
	{
		final RarityTier t = m.getTier();
		final Color accent = t.getPrimary();
		final Color shine = Gfx.lighter(accent, 0.65f);
		final float bg = s.getBackgroundOpacity() / 100f;
		final Font f = s.bold(16f);

		// Foil border, then the dark face.
		g.setPaint(new LinearGradientPaint(0, 0, W, H, new float[]{0f, 0.3f, 0.55f, 0.8f, 1f},
			new Color[]{accent, shine, accent, shine, accent}, MultipleGradientPaint.CycleMethod.NO_CYCLE));
		g.fill(outline(m));
		g.setColor(Color.BLACK);
		g.draw(Gfx.round(-0.5, -0.5, W + 1, H + 1, 14.5));
		final Shape face = Gfx.round(FOIL, FOIL, W - 2 * FOIL, H - 2 * FOIL, 9);
		g.setColor(Gfx.alpha(PANEL, Math.max(0.85f, bg)));
		g.fill(face);
		g.setColor(new Color(0, 0, 0, 160));
		g.draw(face);

		// The name, as big as fits.
		final Font nf = Gfx.fit(g, m.getItemName(), s.getBold(), new float[]{32f, 24f, 16f}, IW);
		Gfx.text(g, Gfx.fitText(g, m.getItemName(), nf, IW), IN, nf.getSize2D() > 20 ? 46 : 42, nf, CREAM);

		// The art window.
		final Shape art = Gfx.round(IN, ART_Y, IW, ART_H, 6);
		final Point c = iconCenter(m);
		g.setPaint(new RadialGradientPaint(new Point2D.Float(c.x, c.y), IW * 0.7f, new float[]{0f, 1f},
			new Color[]{Gfx.alpha(accent, 0.22f), ART}));
		g.fill(art);
		g.setColor(Gfx.alpha(accent, 0.6f));
		g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{4f, 4f}, 0f));
		g.draw(new Ellipse2D.Double(c.x - 78, c.y - 78, 156, 156));
		g.setStroke(new BasicStroke(1f));
		g.setColor(Gfx.alpha(accent, 0.5f));
		g.draw(Gfx.round(IN + 0.5, ART_Y + 0.5, IW - 1, ART_H - 1, 6));
		Gfx.spaced(g, m.isPreview() ? "PREVIEW" : "NEW SLOT", IN + 10, ART_Y + 22, f, GOLD, 1);
		final String no = number(m);
		if (no != null)
		{
			Gfx.textRight(g, no, IN + IW - 10, ART_Y + 22, f, accent);
		}

		// Tier and source.
		final Shape band = Gfx.round(IN, TIER_Y, IW, 28, 4);
		g.setColor(Gfx.alpha(accent, 0.16f));
		g.fill(band);
		g.setColor(Gfx.alpha(accent, 0.5f));
		g.draw(Gfx.round(IN + 0.5, TIER_Y + 0.5, IW - 1, 27, 4));
		g.setColor(accent);
		g.fill(new Ellipse2D.Double(IN + 10, TIER_Y + 10, 8, 8));
		final int tw = Gfx.spaced(g, t.getLabel().toUpperCase(), IN + 26, TIER_Y + 20, f, accent, 1);
		final String src = Parts.sourceLine(m);
		final int room = IW - 26 - tw - 20;
		Gfx.textRight(g, Gfx.fitText(g, src, f, room), IN + IW - 10, TIER_Y + 20, f, MUTED);

		// The facts.
		int y = ROWS_Y;
		for (String[] row : rows(m))
		{
			Gfx.text(g, row[0], IN + 4, y, f, FAINT);
			final int lw = Gfx.width(g, row[0], f) + 12;
			final Color vc = "luck".equals(row[2]) ? Parts.luckColor(m)
				: "gp".equals(row[2]) ? Parts.valueColor(m.getValue())
				: "pet".equals(row[2]) ? RarityTier.PET.getPrimary() : CREAM;
			Gfx.textRight(g, Gfx.fitText(g, row[1], f, IW - 8 - lw), IN + IW - 4, y, f, vc);
			y += ROW_H;
		}

		// A line or two of story, over a rule.
		final int ruleY = ROWS_Y + 4 * ROW_H - 10;
		g.setColor(new Color(0x2A2533));
		g.fillRect(IN, ruleY, IW, 1);
		int ly = ruleY + 22;
		for (String l : Gfx.wrap(g, story(m), f, IW - 8, 2))
		{
			Gfx.text(g, l, IN + 4, ly, f, MUTED);
			ly += 18;
		}

		// The set: the page's slots and its count.
		final List<PopupModel.PageSlot> list = m.getPageSlots();
		final String set = setText(m);
		if (set != null)
		{
			final boolean done = m.hasPageProgress() && m.getPageObtained() >= m.getPageTotal();
			Gfx.textRight(g, set, IN + IW, slotY() + SLOT_H / 2 + 6, f, done ? Gfx.OSRS_GREEN : FAINT);
		}
		final List<Rectangle> cells = cells(g, m, f);
		final boolean more = list != null && cells.size() < list.size();
		final List<PopupModel.PageSlot> slots = Parts.shown(m, more ? cells.size() - 1 : cells.size());
		for (int i = 0; i < cells.size(); i++)
		{
			final Rectangle r = cells.get(i);
			g.setColor(ART);
			g.fill(Gfx.round(r.x, r.y, r.width, r.height, 3));
			if (more && i == cells.size() - 1)
			{
				Gfx.textCentered(g, "+" + (list.size() - i), (int) r.getCenterX(), (int) r.getCenterY() + 6, f,
					FAINT);
				break;
			}
			final PopupModel.PageSlot slot = slots.get(i);
			if (slot.getItemId() == m.getItemId())
			{
				g.setColor(accent);
				g.draw(Gfx.round(r.x - 0.5, r.y - 0.5, r.width + 1, r.height + 1, 3.5));
			}
			Parts.slotIcon(g, m, slot, (int) r.getCenterX(), (int) r.getCenterY(), 21, 19);
		}
	}

	private static String setText(PopupModel m)
	{
		return m.getPageTotal() > 0 ? "Set " + (m.hasPageProgress() ? m.getPageObtained() : "?") + "/" + m.getPageTotal() : null;
	}

	private static int slotY()
	{
		return H - IN - SLOT_H;
	}

	/** Slot cells that fit beside the set count; the last one stands in for the rest when the page is too big. */
	private static List<Rectangle> cells(Graphics2D g, PopupModel m, Font f)
	{
		final List<Rectangle> out = new ArrayList<>();
		final List<PopupModel.PageSlot> list = m.getPageSlots();
		if (list == null || list.isEmpty())
		{
			return out;
		}
		final String set = setText(m);
		final int setW = set == null ? 0 : Gfx.width(g, set, f) + 8;
		final int fit = Math.max(1, (IW - setW) / (SLOT_W + 1));
		final int n = Math.min(list.size(), fit);
		for (int i = 0; i < n; i++)
		{
			out.add(new Rectangle(IN + i * (SLOT_W + 1), slotY(), SLOT_W, SLOT_H));
		}
		return out;
	}

	/** "No. 7 / 9": where the item sits on its page. */
	private static String number(PopupModel m)
	{
		final List<PopupModel.PageSlot> list = m.getPageSlots();
		if (list == null)
		{
			return null;
		}
		for (int i = 0; i < list.size(); i++)
		{
			if (list.get(i).getItemId() == m.getItemId())
			{
				return "No. " + (i + 1) + " / " + list.size();
			}
		}
		return null;
	}

	/** {label, value, kind} rows, whatever is known. */
	private static List<String[]> rows(PopupModel m)
	{
		final List<String[]> out = new ArrayList<>();
		final String rate = Parts.rateText(m);
		out.add(new String[]{"Drop rate", rate == null ? "No fixed rate" : rate, ""});
		if (m.hasKillCount())
		{
			out.add(new String[]{m.getKillCountLabel() == null ? "Kill count" : m.getKillCountLabel(),
				Gfx.number(m.getKillCount()), ""});
		}
		if (m.hasLuck())
		{
			out.add(new String[]{"Luck", Parts.luckShort(m), "luck"});
		}
		if (m.isPet())
		{
			out.add(new String[]{"Value", "Priceless", "pet"});
		}
		else if (m.getValue() > 0)
		{
			out.add(new String[]{m.isValueIsAlch() ? "High alch" : "GE value", Gfx.shortGp(m.getValue()), "gp"});
		}
		return out;
	}

	/** "1,400 kills past the rate. Trip: 38 kills in 47 min.", or the record, or the date. */
	private static String story(PopupModel m)
	{
		final List<String> l = new ArrayList<>();
		if (m.isCloseHint())
		{
			l.add(Parts.CLOSE_HINT + ".");
		}
		if (m.isNewRecord())
		{
			l.add("Your rarest slot ever.");
		}
		final String past = Parts.pastRate(m);
		if (past != null)
		{
			l.add(past.replace("past rate", "past the rate") + ".");
		}
		if (m.hasSession())
		{
			l.add("Trip: " + m.getSessionKills() + (m.getSessionKills() == 1 ? " kill" : " kills") + " in "
				+ m.getSessionMinutes() + " min.");
		}
		if (l.isEmpty())
		{
			l.add("Got it " + Gfx.date(m.getTimestampMillis()) + ".");
		}
		return String.join(" ", l);
	}

	@Override
	public List<Hotspot> hotspots(PopupModel m)
	{
		final List<Hotspot> out = new ArrayList<>();
		final List<PopupModel.PageSlot> list = m.getPageSlots();
		final Graphics2D g = Gfx.newImage(1, 1).createGraphics();
		try
		{
			final List<Rectangle> cells = cells(g, m, Gfx.derived(net.runelite.client.ui.FontManager.getRunescapeBoldFont(), 16f));
			final List<PopupModel.PageSlot> slots = Parts.shown(m, cells.size() < list.size() ? cells.size() - 1 : cells.size());
			for (int i = 0; i < cells.size(); i++)
			{
				if (cells.size() < list.size() && i == cells.size() - 1)
				{
					final List<String> rest = new ArrayList<>();
					for (int k = i; k < list.size() && rest.size() < 12; k++)
					{
						rest.add(slots.get(k).getName());
					}
					out.add(new Hotspot(cells.get(i), fx -> rest));
					break;
				}
				final PopupModel.PageSlot slot = slots.get(i);
				out.add(new Hotspot(cells.get(i), fx -> HoverText.slotLines(m, slot)));
			}
		}
		finally
		{
			g.dispose();
		}
		out.addAll(MinimalDesigns.wholeCard(this, m));
		return out;
	}
}
