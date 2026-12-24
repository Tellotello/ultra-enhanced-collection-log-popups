package com.clogpopupultra.render;

import com.clogpopupultra.model.PopupModel;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * "Game style": a window in the game's own interface style, like the collection log itself. A title bar, the item in
 * a slot with its tier under it, the facts as orange labels and white values, and the page's slots in the log's own
 * slot boxes. Custom tier colours accent the frame and headings, keeping the game's stat labels and values.
 */
public class NativeDesign implements PopupDesign
{
	private static final int W = 500;
	private static final int PAD = 6;
	private static final int TITLE_H = 28;
	private static final int MID_Y = PAD + TITLE_H + PAD;
	private static final int MID_H = 166;
	private static final int LEFT_W = 132;
	private static final int PAGE_Y = MID_Y + MID_H + PAD;
	private static final int CELL_W = 46;
	private static final int CELL_H = 42;
	private static final int MAX_ROWS = 2;

	private static final Color FILL = new Color(0x3E3529);
	private static final Color BOX = new Color(0x2E271E);
	private static final Color SLOT = new Color(0x241E17);
	private static final Color EDGE = new Color(0x1C1812);
	private static final Color EDGE_DEEP = new Color(0x14110C);
	private static final Color BEVEL = new Color(0x5C5142);
	private static final Color BOX_BEVEL = new Color(0x4A4034);

	@Override
	public int width(PopupModel m)
	{
		return W;
	}

	@Override
	public int height(PopupModel m)
	{
		return PAGE_Y + pageH(m) + PAD;
	}

	@Override
	public Shape outline(PopupModel m)
	{
		return new Rectangle2D.Double(0, 0, W, height(m));
	}

	@Override
	public Point iconCenter(PopupModel m)
	{
		return new Point(PAD + LEFT_W / 2, MID_Y + 66);
	}

	@Override
	public int iconRadius(PopupModel m)
	{
		return 44;
	}

	private static int cols()
	{
		return (W - 2 * PAD - 16) / CELL_W;
	}

	private static int rows(PopupModel m)
	{
		final List<PopupModel.PageSlot> list = m.getPageSlots();
		if (list == null || list.isEmpty())
		{
			return 0;
		}
		return Math.min(MAX_ROWS, (list.size() + cols() - 1) / cols());
	}

	private static int pageH(PopupModel m)
	{
		final int rows = rows(m);
		return rows == 0 ? 30 : 32 + rows * (CELL_H + 4) + 4;
	}

	/** Slot cells, the last one standing in for the rest when the page is too big. */
	private static List<Rectangle> cells(PopupModel m)
	{
		final List<Rectangle> out = new ArrayList<>();
		final List<PopupModel.PageSlot> list = m.getPageSlots();
		final int rows = rows(m);
		if (rows == 0)
		{
			return out;
		}
		final int cols = cols();
		final int n = Math.min(list.size(), cols * rows);
		final int x0 = PAD + 8;
		final int y0 = PAGE_Y + 32;
		for (int i = 0; i < n; i++)
		{
			out.add(new Rectangle(x0 + (i % cols) * (CELL_W + 1), y0 + (i / cols) * (CELL_H + 4), CELL_W - 2, CELL_H));
		}
		return out;
	}

	private static boolean overflow(PopupModel m)
	{
		final List<PopupModel.PageSlot> list = m.getPageSlots();
		return list != null && list.size() > cols() * rows(m);
	}

	/** One of the game's inset panels: dark fill, black edge, a lighter bevel along the top and left. */
	private static void box(Graphics2D g, int x, int y, int w, int h, Color fill, float bg)
	{
		g.setColor(Gfx.alpha(fill, bg));
		g.fillRect(x, y, w, h);
		g.setColor(EDGE);
		g.drawRect(x, y, w - 1, h - 1);
		g.setColor(BOX_BEVEL);
		g.fillRect(x + 1, y + 1, w - 2, 1);
		g.fillRect(x + 1, y + 1, 1, h - 2);
	}

	@Override
	public void paint(Graphics2D g, PopupModel m, Style s)
	{
		final TierColors t = s.colors(m.getTier());
		final float bg = s.getBackgroundOpacity() / 100f;
		final int h = height(m);
		final Font title = s.bold(16f);
		final Font text = s.plain(16f);

		// Keep the original stone palette until the player picks a custom colour for this tier.
		final boolean custom = t.isCustom();
		final Color frame = custom ? Gfx.mix(FILL, t.getSecondary(), 0.60f) : FILL;
		final Color trim = custom ? Gfx.mix(BEVEL, t.getGlow(), 0.75f) : BEVEL;
		final Color header = custom ? Gfx.mix(BOX, t.getSecondary(), 0.38f) : BOX;
		final Color selected = custom ? Gfx.mix(SLOT, t.getSecondary(), 0.30f) : SLOT;

		// The window: stone fill, black edge, bevel.
		g.setColor(Gfx.alpha(frame, bg));
		g.fillRect(0, 0, W, h);
		g.setColor(EDGE);
		g.drawRect(0, 0, W - 1, h - 1);
		g.drawRect(1, 1, W - 3, h - 3);
		g.setColor(trim);
		g.fillRect(2, 2, W - 4, 1);
		g.fillRect(2, 2, 1, h - 4);
		g.setColor(new Color(0x2A241C));
		g.fillRect(2, h - 3, W - 4, 1);
		g.fillRect(W - 3, 2, 1, h - 4);

		// Title bar.
		box(g, PAD, PAD, W - 2 * PAD, TITLE_H, header, bg);
		Gfx.textCentered(g, m.isPreview() ? "Collection Log - Preview" : "Collection Log", W / 2, PAD + 20, title,
			custom ? t.getText() : Gfx.OSRS_ORANGE);
		if (m.hasLogProgress())
		{
			Gfx.textRight(g, "#" + Gfx.number(m.getLogObtained()), W - PAD - 10, PAD + 20, text, Gfx.OSRS_YELLOW);
		}
		if (m.isCloseHint())
		{
			Gfx.text(g, Parts.CLOSE_HINT, PAD + 10, PAD + 20, s.small(16f), Gfx.TEXT_DIM);
		}

		// The item in a slot, its tier under it.
		box(g, PAD, MID_Y, LEFT_W, MID_H, BOX, bg);
		final Point c = iconCenter(m);
		final int sw = 92;
		final int sh = 84;
		g.setColor(selected);
		g.fillRect(c.x - sw / 2, c.y - sh / 2, sw, sh);
		g.setColor(EDGE_DEEP);
		g.drawRect(c.x - sw / 2, c.y - sh / 2, sw - 1, sh - 1);
		g.setColor(custom ? t.getGlow() : Gfx.alpha(t.getPrimary(), 180));
		g.drawRect(c.x - sw / 2 + 1, c.y - sh / 2 + 1, sw - 3, sh - 3);
		Parts.icon(g, m.getIcon(), s, c.x, c.y, 2);
		Gfx.textCentered(g, t.getLabel(), c.x, MID_Y + MID_H - 18, text, t.getText());

		// The facts.
		final int rx = PAD + LEFT_W + PAD;
		final int rw = W - PAD - rx;
		box(g, rx, MID_Y, rw, MID_H, BOX, bg);
		final int tx = rx + 12;
		final int tw = rw - 24;
		Gfx.text(g, "New item:", tx, MID_Y + 22, text, Gfx.OSRS_ORANGE);
		final Font nf = Gfx.fit(g, m.getItemName(), s.getBold(), new float[]{32f, 16f}, tw);
		Gfx.text(g, Gfx.fitText(g, m.getItemName(), nf, tw), tx, MID_Y + (nf.getSize2D() > 20 ? 54 : 46), nf,
			custom ? t.getText() : Color.WHITE);
		g.setColor(EDGE);
		g.fillRect(tx, MID_Y + 64, tw, 1);
		g.setColor(custom ? frame : BOX_BEVEL);
		g.fillRect(tx, MID_Y + 65, tw, 1);
		int y = MID_Y + 86;
		for (String[] row : facts(m))
		{
			Gfx.text(g, row[0], tx, y, text, Gfx.OSRS_ORANGE);
			final Color vc = "luck".equals(row[2]) ? Parts.luckColor(m) : "gp".equals(row[2]) ? Gfx.OSRS_YELLOW : Color.WHITE;
			final int lw = Gfx.width(g, row[0], text) + 10;
			Gfx.textRight(g, Gfx.fitText(g, row[1], text, tw - lw), tx + tw, y, text, vc);
			y += 22;
		}

		// The page.
		final int ph = pageH(m);
		box(g, PAD, PAGE_Y, W - 2 * PAD, ph, BOX, bg);
		Gfx.text(g, Gfx.fitText(g, m.getPageName() == null ? "Collection log" : m.getPageName(), text, W / 2), PAD + 10,
			PAGE_Y + 21, text, Gfx.OSRS_ORANGE);
		if (m.getPageTotal() > 0)
		{
			final String count = (m.hasPageProgress() ? m.getPageObtained() : "?") + "/" + m.getPageTotal();
			final boolean done = m.hasPageProgress() && m.getPageObtained() >= m.getPageTotal();
			Gfx.textRight(g, count, W - PAD - 10, PAGE_Y + 21, text, done ? Gfx.OSRS_GREEN : Gfx.OSRS_YELLOW);
			Gfx.textRight(g, "Obtained: ", W - PAD - 10 - Gfx.width(g, count, text), PAGE_Y + 21, text,
				Color.WHITE);
		}
		final List<Rectangle> cells = cells(m);
		final boolean more = overflow(m);
		final List<PopupModel.PageSlot> slots = Parts.shown(m, more ? cells.size() - 1 : cells.size());
		for (int i = 0; i < cells.size(); i++)
		{
			final Rectangle r = cells.get(i);
			final PopupModel.PageSlot slot = more && i == cells.size() - 1 ? null : slots.get(i);
			final boolean isNew = slot != null && slot.getItemId() == m.getItemId();
			g.setColor(Gfx.alpha(isNew ? selected : SLOT, bg));
			g.fillRect(r.x, r.y, r.width, r.height);
			g.setColor(EDGE_DEEP);
			g.drawRect(r.x, r.y, r.width - 1, r.height - 1);
			if (slot == null)
			{
				Gfx.textCentered(g, "+" + (m.getPageSlots().size() - i), (int) r.getCenterX(), (int) r.getCenterY() + 6, text,
					Gfx.TEXT_DIM);
				break;
			}
			if (isNew)
			{
				g.setColor(t.getGlow());
				g.drawRect(r.x + 1, r.y + 1, r.width - 3, r.height - 3);
			}
			Parts.slotIcon(g, m, slot, (int) r.getCenterX(), (int) r.getCenterY(), 36, 32);
		}
	}

	/** {label, value, kind} rows, whatever is known. */
	static List<String[]> facts(PopupModel m)
	{
		final List<String[]> out = new ArrayList<>();
		if (m.hasKillCount())
		{
			out.add(new String[]{(m.getKillCountLabel() == null ? "Kill count" : m.getKillCountLabel()) + ":",
				Gfx.number(m.getKillCount()), ""});
		}
		else if (Parts.trip(m) != null)
		{
			out.add(new String[]{(m.getDropSource() == null ? "Kills" : m.getDropSource() + " kills") + ":",
				Gfx.number(m.getSessionKills()) + " this trip", ""});
		}
		final String rate = Parts.rateText(m);
		out.add(new String[]{"Drop rate:", rate == null ? "No fixed rate" : rate, ""});
		if (m.hasLuck())
		{
			out.add(new String[]{"Luck:", Parts.luckShort(m), "luck"});
		}
		if (m.isPet())
		{
			out.add(new String[]{"Value:", "Priceless", ""});
		}
		else if (m.getValue() > 0)
		{
			out.add(new String[]{m.isValueIsAlch() ? "High alch:" : "GE value:", Gfx.number(m.getValue()), "gp"});
		}
		return out;
	}

	@Override
	public List<Hotspot> hotspots(PopupModel m)
	{
		final List<Hotspot> out = new ArrayList<>();
		final List<Rectangle> cells = cells(m);
		final boolean more = overflow(m);
		final List<PopupModel.PageSlot> slots = Parts.shown(m, more ? cells.size() - 1 : cells.size());
		for (int i = 0; i < cells.size(); i++)
		{
			if (more && i == cells.size() - 1)
			{
				final List<String> rest = new ArrayList<>();
				for (int k = i; k < slots.size() && rest.size() < 12; k++)
				{
					rest.add(slots.get(k).getName());
				}
				out.add(new Hotspot(cells.get(i), fx -> rest));
				break;
			}
			final PopupModel.PageSlot slot = slots.get(i);
			out.add(new Hotspot(cells.get(i), fx -> HoverText.slotLines(m, slot)));
		}
		out.addAll(MinimalDesigns.wholeCard(this, m));
		return out;
	}
}
