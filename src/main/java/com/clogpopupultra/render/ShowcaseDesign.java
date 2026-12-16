package com.clogpopupultra.render;

import com.clogpopupultra.RarityTier;
import com.clogpopupultra.model.PopupModel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/**
 * "Grand showcase", a stage: one column, the item is the show. Its name over a tier pill, the item floating over a
 * lit pedestal inside a turning rune circle, the kill count and GE value as the headline, one line on the drop, and
 * the page as a strip along the bottom. Everything else is in the hover tooltips.
 * <p>
 * At 100% every string uses the game fonts' own sizes (16, 32 and 48 px), so text is as crisp as the game's.
 */
public class ShowcaseDesign implements PopupDesign
{
	static final int W = 680;
	static final int H = 500;
	private static final int CX = W / 2;
	private static final int HERO_Y = 214;
	private static final int HERO_R = 76;
	private static final int PED_Y = 290;
	private static final int KC_Y = 360;
	/**
	 * With no kill count, the page line goes below the pedestal (its bottom at 307), and the value moves down a little
	 * to leave it room.
	 */
	private static final int SOURCE_Y = 327;
	private static final int VALUE_ONLY_Y = KC_Y + 4;
	private static final int LINE_Y = 390;
	private static final int BADGE_Y = 404;
	private static final int STRIP_H = 56;
	private static final int STRIP_Y = H - STRIP_H;
	private static final int PAD = 20;
	private static final int SLOT_W = 30;
	private static final int SLOT_H = 28;

	static final Color CREAM = CardDesign.CREAM;
	static final Color MUTED = CardDesign.MUTED;
	static final Color FAINT = CardDesign.FAINT;
	static final Color GOLD = CardDesign.GOLD;
	static final Color INK = new Color(0x110E15);
	private static final Color DOT = new Color(0x5B5466);
	private static final Color RULE = new Color(0x2A2533);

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
		return Gfx.round(0, 0, W, H, 10);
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
		return 4;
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

		g.setColor(Gfx.alpha(INK, bg));
		g.fill(body);
		// A soft tier-coloured light behind the item.
		g.setPaint(new RadialGradientPaint(new Point2D.Float(CX, H * 0.46f), W * 0.52f, new float[]{0f, 1f},
			new Color[]{Gfx.alpha(t.getPrimary(), 0.2f * bg), Gfx.alpha(t.getPrimary(), 0f)}));
		g.fill(body);

		// Pedestal: a lit ring under the item.
		g.setPaint(new RadialGradientPaint(new Point2D.Float(CX, PED_Y), 105, new float[]{0f, 1f},
			new Color[]{Gfx.alpha(t.getPrimary(), 100), Gfx.alpha(t.getPrimary(), 0)}));
		g.fill(new Ellipse2D.Double(CX - 105, PED_Y - 17, 210, 34));
		g.setStroke(new BasicStroke(2f));
		g.setColor(t.getPrimary());
		g.draw(new Ellipse2D.Double(CX - 104, PED_Y - 16, 208, 32));
		g.setStroke(new BasicStroke(1f));

		// The page strip.
		g.setColor(new Color(0, 0, 0, Math.round(90 * bg)));
		g.fillRect(1, STRIP_Y, W - 2, STRIP_H - 1);
		g.setColor(RULE);
		g.fillRect(1, STRIP_Y, W - 2, 1);

		g.setColor(Color.BLACK);
		g.draw(Gfx.round(-0.5, -0.5, W + 1, H + 1, 10.5));
		g.setColor(Gfx.alpha(t.getPrimary(), 140));
		g.draw(Gfx.round(0.5, 0.5, W - 1, H - 1, 9.5));
	}

	// ---------------------------------------------------------------- content

	@Override
	public void paintContent(Graphics2D g, PopupModel m, Style s, float reveal)
	{
		final float r = clamp(reveal);
		final float count = ease(clamp((r - 0.15f) / 0.75f));

		Gfx.spacedCentered(g, m.isPreview() ? "PREVIEW" : "NEW COLLECTION LOG SLOT", CX, 34, s.bold(16f), GOLD, 3);
		if (m.isCloseHint())
		{
			Gfx.text(g, Parts.CLOSE_HINT, 24, 34, s.small(16f), Gfx.TEXT_DIM);
		}
		title(g, m, s, clamp(r / 0.55f));
		fade(g, alpha(r, 0.25f, 0.5f), fg -> pill(fg, s, m.getTier()));
		fade(g, alpha(r, 0.3f, 0.6f), fg -> headline(fg, m, s, count));
		fade(g, alpha(r, 0.45f, 0.75f), fg -> line(fg, m, s));
		fade(g, alpha(r, 0.6f, 0.9f), fg -> Parts.chipsCentered(fg, s, chips(m), CX, BADGE_Y));
		strip(g, m, s, count);
	}

	private interface Paint
	{
		void paint(Graphics2D g);
	}

	private static void fade(Graphics2D g, float a, Paint p)
	{
		if (a <= 0)
		{
			return;
		}
		final Graphics2D fg = (Graphics2D) g.create();
		Gfx.composite(fg, a);
		p.paint(fg);
		fg.dispose();
	}

	/** The name, typed in left to right. */
	private static void title(Graphics2D g, PopupModel m, Style s, float r)
	{
		final int maxW = W - 2 * PAD - 20;
		final Font f = Gfx.fit(g, m.getItemName(), s.getBold(), new float[]{48f, 32f}, maxW);
		final String name = Gfx.fitText(g, m.getItemName(), f, maxW);
		final int x0 = CX - Gfx.width(g, name, f) / 2;
		final int base = f.getSize2D() > 40 ? 84 : 78;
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
			Gfx.crisp(cg, name.substring(i, i + 1), x0 + Gfx.width(g, name.substring(0, i), f),
				base - Math.round((1 - a) * 8), f, CREAM, true, false);
			cg.dispose();
		}
	}

	/** The tier on a filled pill. */
	private static void pill(Graphics2D g, Style s, RarityTier t)
	{
		final String label = t.getLabel().toUpperCase();
		final Font f = s.bold(16f);
		final int w = Gfx.spacedWidth(g, label, f, 3) + 28;
		final int y = 96;
		g.setColor(t.getPrimary());
		g.fill(Gfx.round(CX - w / 2.0, y, w, 22, 11));
		// Dark text on the pill, without the usual drop shadow.
		int x = CX - Gfx.spacedWidth(g, label, f, 3) / 2;
		for (int i = 0; i < label.length(); i++)
		{
			final String ch = label.substring(i, i + 1);
			Gfx.crisp(g, ch, x, y + 17, f, INK, false, false);
			x += Gfx.width(g, ch, f) + 3;
		}
	}

	/** One piece of the headline: a big number with its caption after it. */
	private static final class Figure
	{
		final String number;
		final Font font;
		final Color color;
		final String caption;

		Figure(String number, Font font, Color color, String caption)
		{
			this.number = number;
			this.font = font;
			this.color = color;
			this.caption = caption;
		}

		int width(Graphics2D g, Font cf)
		{
			return Gfx.width(g, number, font) + 10 + Gfx.spacedWidth(g, caption, cf, 2);
		}
	}

	private static final int FIGURE_GAP = 44;

	/** The kill count, then the GE value, side by side on one baseline. */
	private static List<Figure> figures(PopupModel m, Style s, float c)
	{
		final List<Figure> out = new ArrayList<>();
		if (m.hasKillCount())
		{
			out.add(new Figure(Gfx.number(Math.max(1, Math.round(m.getKillCount() * c))), s.bold(48f), CREAM,
				(m.getKillCountLabel() == null ? "kill count" : m.getKillCountLabel()).toUpperCase()));
		}
		if (showsValue(m))
		{
			out.add(new Figure(Gfx.shortGp(Math.round(m.getValue() * (double) c)), s.bold(32f),
				Parts.valueColor(m.getValue()), "GE VALUE"));
		}
		return out;
	}

	/** A GE price says something; an untradeable's alchemy value rarely does. */
	static boolean showsValue(PopupModel m)
	{
		return !m.isPet() && m.getValue() > 0 && !m.isValueIsAlch();
	}

	private static void headline(Graphics2D g, PopupModel m, Style s, float c)
	{
		final Font cf = s.bold(16f);
		final List<Figure> figs = figures(m, s, 1f);
		if (figs.isEmpty() || !m.hasKillCount())
		{
			// No count: where it came from, in its place.
			final String src = Parts.sourceLine(m).toUpperCase();
			final int y = figs.isEmpty() ? KC_Y - 10 : SOURCE_Y;
			Gfx.caption(g, src, CX, y, cf, MUTED, 2, W - 2 * PAD);
		}
		if (figs.isEmpty())
		{
			return;
		}
		// Lay out at the final numbers so nothing shifts while they count up.
		int total = FIGURE_GAP * (figs.size() - 1);
		for (Figure f : figs)
		{
			total += f.width(g, cf);
		}
		final List<Figure> live = figures(m, s, c);
		final int y = m.hasKillCount() ? KC_Y : VALUE_ONLY_Y;
		int x = CX - total / 2;
		for (int i = 0; i < figs.size(); i++)
		{
			final Figure f = live.get(i);
			Gfx.crisp(g, f.number, x, y, f.font, f.color, true, false);
			final int nw = Gfx.width(g, figs.get(i).number, figs.get(i).font);
			Gfx.spaced(g, f.caption, x + nw + 10, y, cf, MUTED, 2);
			x += figs.get(i).width(g, cf);
			if (i < figs.size() - 1)
			{
				g.setColor(DOT);
				g.fillRect(x + FIGURE_GAP / 2 - 3, y - 14, 6, 6);
				x += FIGURE_GAP;
			}
		}
	}

	/** "1/512  -  Drier than 98% of players  -  1,400 kills past rate", whatever is known. */
	private static void line(Graphics2D g, PopupModel m, Style s)
	{
		final List<String> parts = new ArrayList<>();
		final List<Color> colors = new ArrayList<>();
		final String rate = Parts.rateText(m);
		if (rate != null)
		{
			parts.add(rate);
			colors.add(CREAM);
		}
		if (m.hasLuck())
		{
			parts.add(Parts.luckSentence(m));
			colors.add(Parts.luckColor(m));
			parts.add(Parts.pastRate(m));
			colors.add(MUTED);
		}
		else if (rate == null)
		{
			parts.add("No fixed drop rate");
			colors.add(MUTED);
		}
		if (Parts.trip(m) != null)
		{
			parts.add(Parts.trip(m));
			colors.add(CREAM);
		}
		final Font f = s.bold(16f);
		final int gap = 28;
		// Drop pieces from the end until it fits.
		int n = parts.size();
		while (n > 1 && lineWidth(g, parts, n, f, gap) > W - 2 * PAD)
		{
			n--;
		}
		int x = CX - lineWidth(g, parts, n, f, gap) / 2;
		for (int i = 0; i < n; i++)
		{
			final String p = Gfx.fitText(g, parts.get(i), f, W - 2 * PAD);
			x += Gfx.text(g, p, x, LINE_Y, f, colors.get(i));
			if (i < n - 1)
			{
				g.setColor(DOT);
				g.fillRect(x + gap / 2 - 2, LINE_Y - 7, 4, 4);
				x += gap;
			}
		}
	}

	private static int lineWidth(Graphics2D g, List<String> parts, int n, Font f, int gap)
	{
		int w = gap * (n - 1);
		for (int i = 0; i < n; i++)
		{
			w += Gfx.width(g, parts.get(i), f);
		}
		return w;
	}

	/** Page complete, new page, spoon, record: the moments worth a chip. */
	static List<String[]> chips(PopupModel m)
	{
		final List<String[]> b = new ArrayList<>(Parts.badges(m));
		b.removeIf(x -> "preview".equals(x[1]));
		if (m.isNewRecord())
		{
			b.add(new String[]{"RAREST SLOT EVER", "record"});
		}
		return b;
	}

	// ---------------------------------------------------------------- page strip

	/** Strip geometry: the slots that fit, and where the text goes. */
	private static final class Strip
	{
		final List<Rectangle> cells = new ArrayList<>();
		int shown;
		Rectangle more;
		int textX;
		int rightX;
	}

	private static String progressText(PopupModel m)
	{
		final List<String> l = new ArrayList<>();
		if (m.hasTabProgress())
		{
			l.add(m.getTabName() + " " + m.getTabObtained() + "/" + m.getTabTotal());
		}
		if (m.hasLogProgress())
		{
			l.add("Log " + Gfx.number(m.getLogObtained()) + "/" + Gfx.number(m.getLogTotal()));
		}
		return String.join("   ", l);
	}

	private static String pageText(PopupModel m)
	{
		final String name = m.getPageName() == null ? "Collection log" : m.getPageName();
		if (m.getPageTotal() <= 0)
		{
			return name;
		}
		return name + "  " + (m.hasPageProgress() ? m.getPageObtained() : "?") + "/" + m.getPageTotal();
	}

	private static Strip strip(Graphics2D g, PopupModel m, Font f)
	{
		final Strip st = new Strip();
		st.rightX = W - PAD - Gfx.width(g, progressText(m), f);
		final List<PopupModel.PageSlot> list = m.getPageSlots();
		final int textW = Math.min(Gfx.width(g, pageText(m), f), 220);
		final int room = st.rightX - PAD - 24 - textW - 16;
		int x = PAD;
		if (list != null && !list.isEmpty())
		{
			final int fit = Math.max(1, room / SLOT_W);
			final boolean overflow = list.size() > fit;
			st.shown = overflow ? fit - 1 : list.size();
			final int y = STRIP_Y + (STRIP_H - SLOT_H) / 2;
			for (int i = 0; i < st.shown; i++)
			{
				st.cells.add(new Rectangle(x, y, SLOT_W - 2, SLOT_H));
				x += SLOT_W;
			}
			if (overflow)
			{
				st.more = new Rectangle(x, y, SLOT_W - 2, SLOT_H);
				x += SLOT_W;
			}
			x += 10;
		}
		st.textX = x;
		return st;
	}

	private static void strip(Graphics2D g, PopupModel m, Style s, float c)
	{
		final Font f = s.bold(16f);
		final Strip st = strip(g, m, f);
		final List<PopupModel.PageSlot> list = Parts.shown(m, st.shown);
		for (int i = 0; i < st.shown; i++)
		{
			final PopupModel.PageSlot slot = list.get(i);
			final Rectangle r = st.cells.get(i);
			final boolean isNew = slot.getItemId() == m.getItemId();
			g.setColor(new Color(0x0F0D13));
			g.fill(Gfx.round(r.x, r.y, r.width, r.height, 3));
			if (isNew)
			{
				g.setColor(Gfx.alpha(m.getTier().getPrimary(), c));
				g.draw(Gfx.round(r.x - 0.5, r.y - 0.5, r.width + 1, r.height + 1, 3.5));
			}
			Parts.slotIcon(g, m, slot, (int) r.getCenterX(), (int) r.getCenterY(), 24, 21);
		}
		if (st.more != null)
		{
			Gfx.textCentered(g, "+" + (list.size() - st.shown), (int) st.more.getCenterX(), (int) st.more.getCenterY() + 6,
				f, FAINT);
		}
		final int base = STRIP_Y + STRIP_H / 2 + 6;
		final String name = m.getPageName() == null ? "Collection log" : m.getPageName();
		final int nameRoom = st.rightX - 16 - st.textX - (m.getPageTotal() > 0 ? 50 : 0);
		final int nw = Gfx.text(g, Gfx.fitText(g, name, f, nameRoom), st.textX, base, f, GOLD);
		if (m.getPageTotal() > 0)
		{
			final boolean done = m.hasPageProgress() && m.getPageObtained() >= m.getPageTotal();
			Gfx.text(g, (m.hasPageProgress() ? m.getPageObtained() : "?") + "/" + m.getPageTotal(), st.textX + nw + 8, base, f,
				done ? Gfx.OSRS_GREEN : CREAM);
		}
		// "Bosses 107/336   Log 790/1,692": dim names, light numbers.
		int x = st.rightX;
		if (m.hasTabProgress())
		{
			x += Gfx.text(g, m.getTabName() + " ", x, base, f, FAINT);
			x += Gfx.text(g, m.getTabObtained() + "/" + m.getTabTotal(), x, base, f, CREAM);
			x += Gfx.width(g, "   ", f);
		}
		if (m.hasLogProgress())
		{
			x += Gfx.text(g, "Log ", x, base, f, FAINT);
			Gfx.text(g, Gfx.number(m.getLogObtained()) + "/" + Gfx.number(m.getLogTotal()), x, base, f, CREAM);
		}
	}

	// ---------------------------------------------------------------- hover

	@Override
	public List<Hotspot> hotspots(PopupModel m)
	{
		final List<Hotspot> out = new ArrayList<>();
		final java.awt.image.BufferedImage scratch = Gfx.newImage(1, 1);
		final Graphics2D g = scratch.createGraphics();
		try
		{
			// The same font the strip is painted with (Style's bold is the game's bold font).
			final Strip st = strip(g, m, Gfx.derived(net.runelite.client.ui.FontManager.getRunescapeBoldFont(), 16f));
			final List<PopupModel.PageSlot> list = Parts.shown(m, st.shown);
			for (int i = 0; i < st.shown; i++)
			{
				final PopupModel.PageSlot slot = list.get(i);
				out.add(new Hotspot(st.cells.get(i), fx -> HoverText.slotLines(m, slot)));
			}
			if (st.more != null)
			{
				final List<String> rest = new ArrayList<>();
				for (int i = st.shown; i < list.size() && rest.size() < 12; i++)
				{
					rest.add(list.get(i).getName());
				}
				out.add(new Hotspot(st.more, fx -> rest));
			}
			out.add(new Hotspot(new Rectangle(st.rightX - 8, STRIP_Y, W - st.rightX, STRIP_H), fx -> HoverText.logLines(m)));
		}
		finally
		{
			g.dispose();
		}
		if (m.hasDropChance())
		{
			final List<String> lines = new ArrayList<>(HoverText.rateLines(m));
			if (m.hasLuck())
			{
				lines.add(Parts.ratesSentence(m));
				if (m.getRaidOdds() != null)
				{
					lines.add(m.getRaidOdds().getAssumption());
				}
				lines.add("Half of players have it by " + m.getCountUnit() + " "
					+ Gfx.number(Math.round(Math.log(0.5) / Math.log1p(-m.getDropChance()))));
			}
			out.add(new Hotspot(new Rectangle(PAD, LINE_Y - 18, W - 2 * PAD, 26), fx -> lines));
		}
		out.add(new Hotspot(new Rectangle(PAD, KC_Y - 40, W - 2 * PAD, 50), fx -> BannerDesign.detailLines(m)));
		out.add(new Hotspot(new Rectangle(CX - HERO_R, HERO_Y - HERO_R, HERO_R * 2, HERO_R * 2), fx -> HoverText.heroLines(m)));
		return out;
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
