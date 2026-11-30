package com.clogpopupultra.render;

import com.clogpopupultra.RarityTier;
import com.clogpopupultra.data.LuckMath;
import com.clogpopupultra.model.PopupModel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * "Log page": looks like the game's own collection log window. The new item is spotlit on the left; the right side is
 * the page itself, every slot drawn the way the game draws it (faded when missing) with the new one glowing.
 */
public class LogPageDesign implements PopupDesign
{
	private static final int W = 640;
	private static final int H = 420;
	private static final int LEFT_W = 236;
	private static final int MED_X = 20 + LEFT_W / 2 - 4;
	private static final int MED_Y = 138;
	private static final int MED_R = 78;

	// The game's interface palette (collection log, bank).
	private static final Color FILL = new Color(0x3E3529);
	private static final Color FILL_DARK = new Color(0x2B251D);
	private static final Color EDGE_DARK = new Color(0x15120E);
	private static final Color EDGE_LIGHT = new Color(0x6E6150);
	private static final Color SLOT = new Color(0x302A22);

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
		return new Rectangle2D.Double(0, 0, W, H);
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
		final float bg = s.getBackgroundOpacity() / 100f;

		// Window: the game's bevelled stone edge.
		g.setColor(Gfx.alpha(FILL, bg));
		g.fillRect(0, 0, W, H);
		Parts.noise(g, new Rectangle2D.Double(0, 0, W, H), W, H, 3, 18);
		bevel(g, 0, 0, W, H, 3);
		bevel(g, 6, 6, W - 12, H - 12, 1);

		// Title bar.
		g.setColor(Gfx.alpha(FILL_DARK, bg));
		g.fillRect(8, 8, W - 16, 30);
		g.setColor(EDGE_DARK);
		g.fillRect(8, 38, W - 16, 1);
		g.setColor(EDGE_LIGHT);
		g.fillRect(8, 39, W - 16, 1);
		Gfx.textCentered(g, "Collection Log", W / 2, 29, s.bold(16f), Gfx.OSRS_ORANGE);
		Gfx.textRight(g, t.getLabel(), W - 18, 29, s.bold(16f), t.getPrimary());
		Gfx.text(g, Gfx.date(m.getTimestampMillis()), 18, 29, s.small(16f), Gfx.TEXT_DIM);

		// Left: spotlight.
		inset(g, 14, 48, LEFT_W, H - 62, bg);
		g.setPaint(new RadialGradientPaint(new Point2D.Float(MED_X, MED_Y), MED_R + 30,
			new float[]{0f, 1f}, new Color[]{Gfx.alpha(t.getPrimary(), 70), Gfx.alpha(t.getPrimary(), 0)}));
		g.fillRect(16, 50, LEFT_W - 4, 180);
		Parts.medallion(g, m, s, MED_X, MED_Y, MED_R, 3);

		int y = MED_Y + MED_R + 32;
		final Font nf = Gfx.fit(g, m.getItemName(), s.getBold(), new float[]{24f, 16f}, LEFT_W - 20);
		for (String line : Gfx.wrap(g, m.getItemName(), nf, LEFT_W - 20, 2))
		{
			Gfx.textCentered(g, line, MED_X, y, nf, Color.WHITE);
			y += 22;
		}
		y += 4;
		row(g, s, 26, y, LEFT_W - 12, "Drop rate", m.hasDropChance() ? LuckMath.formatRate(m.getDropChance()) : "-",
			Color.WHITE);
		y += 20;
		if (m.hasDropChance() && m.hasKillCount())
		{
			row(g, s, 26, y, LEFT_W - 12, "Luck", LuckMath.verdict(m.getDropChance(), m.getKillCount()) + " ("
				+ Gfx.percent(100 * LuckMath.chanceWithin(m.getDropChance(), m.getKillCount())) + ")", Parts.luckColor(m));
			y += 20;
		}
		row(g, s, 26, y, LEFT_W - 12, "Value", Parts.valueText(m), Parts.valueColor(m.getValue()));
		y += 20;
		row(g, s, 26, y, LEFT_W - 12, "Obtained at", Gfx.time(m.getTimestampMillis()), Color.WHITE);
		y += 14;
		int bx = 26;
		for (String[] b : Parts.badges(m))
		{
			final int w = g.getFontMetrics(s.small(16f)).stringWidth(b[0]) + 14;
			if (bx + w > LEFT_W + 6)
			{
				break;
			}
			bx += Parts.chip(g, s, bx, y, b[0], Parts.badgeColor(b[1], t)) + 6;
		}

		// Right: the page, as the game shows it.
		final int px = 14 + LEFT_W + 8;
		final int pw = W - px - 14;
		inset(g, px, 48, pw, H - 62, bg);
		final String page = m.getPageName() == null ? "Collection log" : m.getPageName();
		Gfx.text(g, page, px + 10, 74, Gfx.fit(g, page, s.getBold(), new float[]{24f, 16f}, pw - 20), Gfx.OSRS_ORANGE);
		if (m.getPageTotal() > 0)
		{
			final String obtained = m.hasPageProgress() ? m.getPageObtained() + "/" + m.getPageTotal() : "?/" + m.getPageTotal();
			final Color oc = !m.hasPageProgress() ? Color.WHITE
				: m.getPageObtained() >= m.getPageTotal() ? Gfx.OSRS_GREEN
				: m.getPageObtained() == 0 ? Gfx.OSRS_RED : Gfx.OSRS_YELLOW;
			final int w = Gfx.text(g, "Obtained: ", px + 10, 96, s.plain(16f), Gfx.OSRS_ORANGE);
			Gfx.text(g, obtained, px + 10 + w, 96, s.plain(16f), oc);
		}
		if (m.hasKillCount())
		{
			final String label = (m.getKillCountLabel() == null ? "Kill count" : m.getKillCountLabel()) + ": ";
			final int w = Gfx.text(g, label, px + 10, 114, s.plain(16f), Gfx.OSRS_ORANGE);
			Gfx.text(g, Gfx.number(m.getKillCount()), px + 10 + w, 114, s.plain(16f), Color.WHITE);
		}
		g.setColor(EDGE_DARK);
		g.fillRect(px + 6, 122, pw - 12, 1);
		g.setColor(EDGE_LIGHT);
		g.fillRect(px + 6, 123, pw - 12, 1);

		slots(g, s, m, px + 8, 130, pw - 16, H - 62 - 92 - 40);

		// Total log bar along the bottom of the page box.
		if (m.hasLogProgress())
		{
			final int by = H - 44;
			final double frac = m.getLogObtained() / (double) m.getLogTotal();
			Gfx.text(g, "Collections logged", px + 10, by, s.small(16f), Gfx.OSRS_ORANGE);
			Gfx.textRight(g, Gfx.number(m.getLogObtained()) + "/" + Gfx.number(m.getLogTotal()), px + pw - 10, by,
				s.small(16f), Color.WHITE);
			Parts.bar(g, px + 10, by + 6, pw - 20, 10, frac, new Color(0xC9A227));
		}
	}

	/** Item grid. Two times the game's size when the page is small, one times otherwise; extras become "+N". */
	private static void slots(Graphics2D g, Style s, PopupModel m, int x, int y, int w, int h)
	{
		final List<PopupModel.PageSlot> list = m.getPageSlots();
		if (list == null || list.isEmpty())
		{
			Gfx.textCentered(g, "Open this page in your collection log", x + w / 2, y + h / 2 - 8, s.small(16f), Gfx.TEXT_DIM);
			Gfx.textCentered(g, "to see every slot here.", x + w / 2, y + h / 2 + 8, s.small(16f), Gfx.TEXT_DIM);
			return;
		}
		int scale = 2;
		int cw = 36 * scale + 6;
		int ch = 32 * scale + 6;
		int cols = Math.max(1, w / cw);
		int rows = Math.max(1, h / ch);
		if (list.size() > cols * rows)
		{
			scale = 1;
			cw = 42;
			ch = 38;
			cols = Math.max(1, w / cw);
			rows = Math.max(1, h / ch);
		}
		final int capacity = cols * rows;
		final boolean overflow = list.size() > capacity;
		final int shown = overflow ? capacity - 1 : list.size();
		final int ox = x + (w - cols * cw) / 2;
		final RarityTier t = m.getTier();
		for (int i = 0; i < shown; i++)
		{
			final PopupModel.PageSlot slot = list.get(i);
			final int cx = ox + (i % cols) * cw;
			final int cy = y + (i / cols) * ch;
			final boolean isNew = slot.getItemId() == m.getItemId();
			g.setColor(SLOT);
			g.fillRect(cx + 1, cy + 1, cw - 2, ch - 2);
			if (isNew)
			{
				g.setPaint(new RadialGradientPaint(new Point2D.Float(cx + cw / 2f, cy + ch / 2f), cw * 0.75f,
					new float[]{0f, 1f}, new Color[]{Gfx.alpha(t.getPrimary(), 170), Gfx.alpha(t.getPrimary(), 0)}));
				g.fillRect(cx - 6, cy - 6, cw + 12, ch + 12);
				g.setStroke(new BasicStroke(2f));
				g.setColor(Gfx.lighter(t.getPrimary(), 0.3f));
				g.drawRect(cx, cy, cw - 1, ch - 1);
				g.setStroke(new BasicStroke(1f));
			}
			final BufferedImage icon = slot.getIcon();
			if (icon != null)
			{
				final Graphics2D gg = (Graphics2D) g.create();
				if (!slot.isObtained() && !isNew)
				{
					Gfx.composite(gg, 0.28f);
				}
				Parts.icon(gg, icon, s, cx + cw / 2, cy + ch / 2, scale);
				gg.dispose();
			}
		}
		if (overflow)
		{
			final int i = shown;
			final int cx = ox + (i % cols) * cw;
			final int cy = y + (i / cols) * ch;
			Gfx.textCentered(g, "+" + (list.size() - shown), cx + cw / 2, cy + ch / 2 + 6, s.bold(16f), Gfx.TEXT_DIM);
		}
	}

	private static void row(Graphics2D g, Style s, int x, int y, int w, String label, String value, Color c)
	{
		Gfx.text(g, label, x, y, s.plain(16f), Gfx.OSRS_ORANGE);
		Gfx.textRight(g, value, x + w - 14, y, s.plain(16f), c);
	}

	private static void inset(Graphics2D g, int x, int y, int w, int h, float bg)
	{
		g.setColor(Gfx.alpha(FILL_DARK, bg));
		g.fillRect(x, y, w, h);
		g.setColor(EDGE_DARK);
		g.drawRect(x, y, w - 1, h - 1);
		g.setColor(new Color(0x51473A));
		g.drawLine(x + 1, y + h - 2, x + w - 2, y + h - 2);
		g.drawLine(x + w - 2, y + 1, x + w - 2, y + h - 2);
	}

	private static void bevel(Graphics2D g, int x, int y, int w, int h, int thick)
	{
		for (int i = 0; i < thick; i++)
		{
			g.setColor(i % 2 == 0 ? EDGE_DARK : EDGE_LIGHT);
			g.drawRect(x + i, y + i, w - 1 - i * 2, h - 1 - i * 2);
		}
	}
}
