package com.clogpopupultra.render;

import com.clogpopupultra.data.LuckMath;
import com.clogpopupultra.model.PopupModel;
import java.util.ArrayList;
import java.util.List;

/** Hover tooltip lines shared by the designs. */
public final class HoverText
{
	private HoverText()
	{
	}

	public static List<String> rateLines(PopupModel m)
	{
		final List<String> l = new ArrayList<>();
		l.add((m.isRateEstimated() ? "About " : "") + LuckMath.formatRate(m.getDropChance())
			+ (m.isRateEstimated() ? " per raid (estimate)" : " per kill"));
		if (m.getRateNote() != null)
		{
			l.add(m.getRateNote());
		}
		if (m.getDropSource() != null)
		{
			l.add("Source: " + m.getDropSource());
		}
		return l;
	}

	public static List<String> slotLines(PopupModel m, PopupModel.PageSlot slot)
	{
		final List<String> lines = new ArrayList<>();
		lines.add(slot.getName() == null ? "Unknown item" : slot.getName());
		if (!Double.isNaN(slot.getChance()) && slot.getChance() > 0)
		{
			lines.add("Drop rate " + LuckMath.formatRate(slot.getChance()));
		}
		if (slot.getItemId() == m.getItemId())
		{
			lines.add("New!");
		}
		else if (m.hasPageProgress())
		{
			lines.add(slot.isObtained() ? "Obtained" : "Missing");
		}
		else
		{
			lines.add("Open this page once to see what you have");
		}
		return lines;
	}

	public static List<String> heroLines(PopupModel m)
	{
		final List<String> lines = new ArrayList<>();
		lines.add(m.getItemName());
		lines.add(m.getTier().getLabel() + (m.hasDropChance() ? ", " + (m.isRateEstimated() ? "~" : "")
			+ LuckMath.formatRate(m.getDropChance()) : ""));
		if (m.getPageName() != null)
		{
			lines.add(Parts.sourceLine(m));
		}
		return lines;
	}
}
