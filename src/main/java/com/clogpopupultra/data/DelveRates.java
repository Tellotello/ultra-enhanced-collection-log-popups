package com.clogpopupultra.data;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import lombok.Value;

/**
 * Doom of Mokhaiotl uniques. Each delve level cleared rolls them, from the item's first level on, at a chance that
 * grows with depth up to delve 9 and stays there for deeper delves (OSRS Wiki, Doom of Mokhaiotl, unique rates). A
 * run can go on without end, so the rate shown is the chance across the levels this run cleared.
 */
public final class DelveRates
{
	/** Per-level chance denominators from delve 2 to 9 (9 also stands for every deeper level). */
	private static final int[] UNIQUE = {2500, 2000, 1350, 810, 765, 720, 630, 540};
	private static final int[] PET = {0, 0, 0, 0, 1000, 750, 500, 250};
	private static final int FIRST = 2;
	private static final int CAP = 9;

	private static final Map<String, Integer> MIN_LEVEL = new HashMap<>();

	static
	{
		MIN_LEVEL.put("mokhaiotl cloth", 2);
		MIN_LEVEL.put("eye of ayak", 3);
		MIN_LEVEL.put("avernic treads", 4);
		MIN_LEVEL.put("dom", 6);
	}

	@Value
	public static class Estimate
	{
		/** The chance across the run's levels, or NaN when the run's depth is not known. */
		double chance;
		/** The deepest level the run cleared, or -1. */
		int level;
		/** The lowest and highest chance per level cleared. */
		double perLevelLow;
		double perLevelHigh;
		String note;

		public boolean hasChance()
		{
			return chance > 0;
		}
	}

	private DelveRates()
	{
	}

	/**
	 * @param itemName a log item name, e.g. "Eye of Ayak"
	 * @param level    the deepest delve level the run cleared, or -1 if not known
	 * @return null if the item is not a Doom unique
	 */
	public static Estimate estimate(String itemName, int level)
	{
		final String key = itemName == null ? "" : itemName.toLowerCase(Locale.ROOT).replaceAll("\\s*\\([^()]*\\)$", "").trim();
		final Integer min = MIN_LEVEL.get(key);
		if (min == null)
		{
			return null;
		}
		final int[] table = "dom".equals(key) ? PET : UNIQUE;
		final double low = perLevel(table, min);
		final double high = perLevel(table, CAP);
		if (level < min)
		{
			return new Estimate(Double.NaN, level, low, high, "Rolled for each delve level cleared from delve " + min
				+ ", more often the deeper the level");
		}
		double miss = 1;
		for (int l = min; l <= level; l++)
		{
			miss *= 1 - perLevel(table, l);
		}
		return new Estimate(1 - miss, level, low, high, "Every delve level's roll combined, from delve " + min + " to "
			+ level);
	}

	private static double perLevel(int[] table, int level)
	{
		final int d = table[Math.min(level, CAP) - FIRST];
		return d > 0 ? 1.0 / d : 0;
	}
}
