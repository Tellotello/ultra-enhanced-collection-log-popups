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
import java.util.List;

/**
 * "Relic card": a tall collectible card. Medallion with the item on top, name and source, a grid of six stats, the
 * luck meter and the date. The frame, ornaments and title take the tier colour.
 */
public class RelicCardDesign implements PopupDesign
{
	private static final int W = 380;
	private static final int H = 596;
	private static final int CX = W / 2;
	private static final int MED_Y = 178;
	private static final int MED_R = 96;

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
		return Gfx.chamfer(0, 0, W, H, 18);
	}

	@Override
	public Point iconCenter(PopupModel m)
	{
		return new Point(CX, MED_Y);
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

		g.setPaint(new GradientPaint(0, 0, Gfx.alpha(Gfx.darker(t.getSecondary(), 0.62f), bg),
			0, H, Gfx.alpha(new Color(0x0C0A08), bg)));
		g.fill(body);
		Parts.noise(g, body, W, H, 7, 26);

		// Double frame.
		g.setStroke(new BasicStroke(4f));
		g.setPaint(new GradientPaint(0, 0, Gfx.lighter(t.getPrimary(), 0.3f), 0, H, t.getSecondary()));
		g.draw(Gfx.chamfer(2, 2, W - 4, H - 4, 17));
		g.setStroke(new BasicStroke(1f));
		g.setColor(Gfx.alpha(t.getPrimary(), 110));
		g.draw(Gfx.chamfer(10.5, 10.5, W - 21, H - 21, 12));
		for (int[] c : new int[][]{{18, 18}, {W - 18, 18}, {18, H - 18}, {W - 18, H - 18}})
		{
			g.setColor(t.getPrimary());
			g.fill(Gfx.star(c[0], c[1], 7, 0.35));
		}

		// Header.
		Gfx.textCentered(g, "COLLECTION LOG", CX, 40, s.bold(16f), Gfx.OSRS_ORANGE);
		final String tierText = "-  " + t.getLabel().toUpperCase() + "  -";
		Gfx.gradientTextCentered(g, tierText, CX, 64, s.bold(16f), Gfx.lighter(t.getPrimary(), 0.5f), t.getPrimary());

		Parts.medallion(g, m, s, CX, MED_Y, MED_R, 4);

		// Name, up to two lines.
		int y = MED_Y + MED_R + 40;
		final Font nameFont = Gfx.fit(g, m.getItemName(), s.getBold(), new float[]{32f, 24f}, W - 44);
		final List<String> lines = Gfx.wrap(g, m.getItemName(), nameFont, W - 44, 2);
		for (String line : lines)
		{
			Gfx.gradientTextCentered(g, line, CX, y, nameFont, Color.WHITE, Gfx.lighter(t.getPrimary(), 0.45f));
			y += nameFont.getSize() >= 32 ? 30 : 24;
		}
		Gfx.textCentered(g, Parts.sourceLine(m), CX, y + 2, s.plain(16f), Gfx.TEXT_DIM);
		y += 14;
		Parts.badgesCentered(g, s, m, CX, y);

		// Stat grid, pinned to the bottom so the card height never changes.
		final int gx = 20;
		final int gw = (W - 40 - 12) / 3;
		final int gh = 52;
		final int gy = 398;
		final String rate = m.hasDropChance() ? LuckMath.formatRate(m.getDropChance()) : "-";
		final String kc = m.hasKillCount() ? Gfx.number(m.getKillCount()) : "-";
		final String page = m.hasPageProgress() ? m.getPageObtained() + "/" + m.getPageTotal() : "-";
		final String log = m.hasLogProgress() ? Gfx.number(m.getLogObtained()) + "/" + Gfx.number(m.getLogTotal()) : "-";
		Parts.statTile(g, s, t, gx, gy, gw, gh, "DROP RATE", rate, Color.WHITE);
		Parts.statTile(g, s, t, gx + gw + 6, gy, gw, gh, kcLabel(m), kc, Color.WHITE);
		Parts.statTile(g, s, t, gx + (gw + 6) * 2, gy, gw, gh, "VALUE", Parts.valueText(m), Parts.valueColor(m.getValue()));
		Parts.statTile(g, s, t, gx, gy + gh + 6, gw, gh, "PAGE", page,
			m.isPageComplete() ? Parts.LUCKY : Color.WHITE);
		Parts.statTile(g, s, t, gx + gw + 6, gy + gh + 6, gw, gh, "LOG", log, Color.WHITE);
		Parts.statTile(g, s, t, gx + (gw + 6) * 2, gy + gh + 6, gw, gh, Gfx.time(m.getTimestampMillis()),
			Gfx.date(m.getTimestampMillis()), Gfx.TEXT_LIGHT);

		// Luck meter, or total log progress when there is no rate.
		final int ly = gy + gh * 2 + 22;
		if (m.hasDropChance() && m.hasKillCount())
		{
			final Color lc = Parts.luckColor(m);
			Gfx.text(g, "LUCK", 22, ly, s.bold(16f), Gfx.TEXT_DIM);
			Gfx.textRight(g, LuckMath.verdict(m.getDropChance(), m.getKillCount()), W - 22, ly, s.bold(16f), lc);
			Parts.luckBar(g, s, m, 22, ly + 6, W - 44);
			Gfx.textCentered(g, Parts.luckSentence(m) + "  (" + Parts.ratesSentence(m) + ")", CX, ly + 42,
				s.small(16f), Gfx.TEXT_LIGHT);
		}
		else if (m.hasLogProgress())
		{
			Gfx.text(g, "TOTAL LOG", 22, ly, s.bold(16f), Gfx.TEXT_DIM);
			final double frac = m.getLogObtained() / (double) m.getLogTotal();
			Gfx.textRight(g, Gfx.percent(100 * frac), W - 22, ly, s.bold(16f), Gfx.TEXT_LIGHT);
			Parts.bar(g, 22, ly + 8, W - 44, 12, frac, t.getPrimary());
		}
	}

	static String kcLabel(PopupModel m)
	{
		return "KILL COUNT";
	}
}
