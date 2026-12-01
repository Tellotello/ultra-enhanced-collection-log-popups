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
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * The minimal designs: little text, only the game fonts' own sizes, small at 100%, so they stay sharp on any client.
 * Plaque is a slim bar; Native looks like the game's own notification. The details live in the hover tooltip.
 */
public final class MinimalDesigns
{
	private MinimalDesigns()
	{
	}

	/** "KC 1,234  -  1/512  -  Lucky", whatever is known. */
	static String summary(PopupModel m, boolean withVerdict)
	{
		final List<String> parts = new ArrayList<>();
		if (m.hasKillCount())
		{
			parts.add("KC " + Gfx.number(m.getKillCount()));
		}
		if (m.hasDropChance())
		{
			parts.add((m.isRateEstimated() ? "~" : "") + LuckMath.formatRate(m.getDropChance()));
			if (withVerdict && m.hasKillCount())
			{
				parts.add(LuckMath.verdict(m.getDropChance(), m.getKillCount()));
			}
		}
		if (parts.isEmpty())
		{
			parts.add(Parts.sourceLine(m));
		}
		return String.join("  -  ", parts);
	}

	static List<Hotspot> wholeCard(PopupDesign d, PopupModel m)
	{
		final List<Hotspot> out = new ArrayList<>();
		out.add(new Hotspot(new java.awt.Rectangle(0, 0, d.width(m), d.height(m)), fx -> BannerDesign.detailLines(m)));
		return out;
	}

	/** A slim bar: tier stripe, icon, name and one line. */
	public static class Plaque implements PopupDesign
	{
		private static final int W = 440;
		private static final int H = 96;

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
			return new Point(54, H / 2);
		}

		@Override
		public int iconRadius(PopupModel m)
		{
			return 36;
		}

		@Override
		public List<Hotspot> hotspots(PopupModel m)
		{
			return wholeCard(this, m);
		}

		@Override
		public void paint(Graphics2D g, PopupModel m, Style s)
		{
			final RarityTier t = m.getTier();
			final float bg = s.getBackgroundOpacity() / 100f;
			g.setPaint(new GradientPaint(0, 0, Gfx.alpha(new Color(0x1E1B17), 0.95f * bg), W, 0, Gfx.alpha(new Color(0x12100D), 0.95f * bg)));
			g.fill(outline(m));
			g.setPaint(new RadialGradientPaint(new Point2D.Float(54, H / 2f), 60, new float[]{0f, 1f},
				new Color[]{Gfx.alpha(t.getPrimary(), 90), Gfx.alpha(t.getPrimary(), 0)}));
			g.fill(outline(m));
			g.setColor(t.getPrimary());
			g.fill(Gfx.round(0, 0, 6, H, 3));
			g.setColor(Gfx.alpha(t.getPrimary(), 110));
			g.setStroke(new BasicStroke(1f));
			g.draw(Gfx.round(0.5, 0.5, W - 1, H - 1, 10));
			Parts.icon(g, m.getIcon(), s, 54, H / 2, 2);

			final int x = 104;
			final int maxW = W - x - 16;
			final Font f16 = s.bold(16f);
			final int tw = Gfx.spaced(g, t.getLabel().toUpperCase(), x, 26, f16, t.getPrimary(), 1);
			Gfx.text(g, m.isPreview() ? "Preview" : "New collection log slot", x + tw + 12, 26, f16, Gfx.TEXT_DIM);
			final Font nf = Gfx.fit(g, m.getItemName(), s.getBold(), new float[]{32f, 24f, 16f}, maxW);
			Gfx.text(g, Gfx.fitText(g, m.getItemName(), nf, maxW), x, 60, nf, Color.WHITE);
			Gfx.text(g, Gfx.fitText(g, summary(m, true), f16, maxW), x, 84, f16, Gfx.TEXT_LIGHT);
		}
	}

	/** In the game's own style: its notification's bevelled frame and colours, with the item and one line added. */
	public static class Native implements PopupDesign
	{
		private static final int W = 400;
		private static final int H = 104;
		private static final Color FILL = new Color(0x3E3529);
		private static final Color EDGE_DARK = new Color(0x15120E);
		private static final Color EDGE_LIGHT = new Color(0x6E6150);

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
			return new Point(52, 68);
		}

		@Override
		public int iconRadius(PopupModel m)
		{
			return 36;
		}

		@Override
		public List<Hotspot> hotspots(PopupModel m)
		{
			return wholeCard(this, m);
		}

		@Override
		public void paint(Graphics2D g, PopupModel m, Style s)
		{
			final RarityTier t = m.getTier();
			final float bg = s.getBackgroundOpacity() / 100f;
			g.setColor(Gfx.alpha(FILL, bg));
			g.fillRect(0, 0, W, H);
			for (int i = 0; i < 3; i++)
			{
				g.setColor(i % 2 == 0 ? EDGE_DARK : EDGE_LIGHT);
				g.drawRect(i, i, W - 1 - i * 2, H - 1 - i * 2);
			}
			// Tier colour as a thin line under the title.
			g.setColor(Gfx.alpha(t.getPrimary(), 200));
			g.fillRect(8, 34, W - 16, 2);
			Gfx.textCentered(g, "Collection log", W / 2, 26, s.bold(16f), Gfx.OSRS_ORANGE);
			Gfx.textRight(g, t.getLabel(), W - 12, 26, s.bold(16f), t.getPrimary());

			g.setColor(new Color(0x2B251D));
			g.fillRect(14, 42, 76, 52);
			g.setColor(EDGE_DARK);
			g.drawRect(14, 42, 75, 51);
			Parts.icon(g, m.getIcon(), s, 52, 68, 2);

			final int x = 102;
			final int maxW = W - x - 12;
			final Font nf = Gfx.fit(g, m.getItemName(), s.getBold(), new float[]{32f, 24f, 16f}, maxW);
			Gfx.text(g, Gfx.fitText(g, m.getItemName(), nf, maxW), x, 70, nf, Color.WHITE);
			Gfx.text(g, Gfx.fitText(g, summary(m, true), s.bold(16f), maxW), x, 92, s.bold(16f), Gfx.OSRS_YELLOW);
		}
	}
}
