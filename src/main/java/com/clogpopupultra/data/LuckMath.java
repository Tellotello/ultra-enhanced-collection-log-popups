package com.clogpopupultra.data;

/**
 * Drop luck from a per-kill chance and the kill count the item arrived at. Pure functions, unit tested.
 */
public final class LuckMath
{
	private LuckMath()
	{
	}

	/**
	 * Chance of having had at least one drop within {@code kills} kills: {@code 1 - (1 - p)^kills}.
	 * This is the share of players who would have it by now, so a low value means a lucky (early) drop.
	 */
	public static double chanceWithin(double p, int kills)
	{
		if (!(p > 0) || kills <= 0)
		{
			return 0;
		}
		if (p >= 1)
		{
			return 1;
		}
		// log1p keeps precision for tiny chances (1/50,000 and below).
		return -Math.expm1(kills * Math.log1p(-p));
	}

	/**
	 * Kill count expressed in drop rates: 1.0 means the drop came exactly "on rate", 0.25 at a quarter of it, 3.0 at
	 * three times it.
	 */
	public static double ratesUsed(double p, int kills)
	{
		if (!(p > 0) || kills <= 0)
		{
			return 0;
		}
		return kills * p;
	}

	/**
	 * Share of players who would have it by exactly the drop rate, 1 - 1/e: the line between lucky and dry. Players read
	 * a drop as lucky before the rate and dry after it, so the plugin does too, rather than splitting at the median.
	 */
	public static final double ON_RATE = 1 - Math.exp(-1);

	/** Whether the drop came before the drop rate (fewer kills than 1/p). */
	public static boolean lucky(double p, int kills)
	{
		return ratesUsed(p, kills) < 1;
	}

	/** "1/5,000" for 0.0002, "1/12.5" for 0.08, "Always" for 1. */
	public static String formatRate(double p)
	{
		if (!(p > 0))
		{
			return "?";
		}
		if (p >= 1)
		{
			return "Always";
		}
		final double inv = 1 / p;
		if (inv >= 100)
		{
			return "1/" + String.format("%,d", Math.round(inv));
		}
		if (Math.abs(inv - Math.rint(inv)) < 0.05)
		{
			return "1/" + Math.round(inv);
		}
		return "1/" + String.format("%.1f", inv);
	}

	/** {@link #formatRate} for a raid, whole from 1/10 up: "1/77", not the "1/76.9" that the points happen to give. */
	public static String formatRaidRate(double p)
	{
		return p > 0 && p < 0.1 ? "1/" + String.format("%,d", Math.round(1 / p)) : formatRate(p);
	}

	/** Short verdict for a drop: "Spooned!", "Lucky" (before the rate), "On rate" (at it), "Dry" (after it), "Very dry". */
	public static String verdict(double p, int kills)
	{
		final double used = ratesUsed(p, kills);
		if (used <= 0)
		{
			return "";
		}
		if (used < 0.25)
		{
			return "Spooned!";
		}
		if (kills == Math.round(1 / p))
		{
			return "On rate";
		}
		if (used < 1)
		{
			return "Lucky";
		}
		if (used <= 3)
		{
			return "Dry";
		}
		return "Very dry";
	}
}
