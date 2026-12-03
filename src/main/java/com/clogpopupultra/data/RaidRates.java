package com.clogpopupultra.data;

import java.util.Locale;
import lombok.Value;

/**
 * Best-effort per-raid chances for raid uniques. The wiki gives each unique's share of the purple (unique) roll; the
 * chance of a purple itself depends on the raid, so it is estimated here. Pure, unit tested.
 */
public final class RaidRates
{
	/** CoX: each 8,676 personal points is a 1% purple chance. */
	static final double COX_POINTS_PER_PURPLE = 867_600;
	/** CoX points assumed when the client has none (a typical raid). */
	public static final int COX_TYPICAL_POINTS = 30_000;
	/** ToB normal mode: about one purple per 9.1 raids for the whole team at full points. */
	static final double TOB_TEAM_PURPLE = 1 / 9.1;
	static final int TOB_TEAM = 4;
	/** ToA: points assumed for the estimate, and the default raid level. */
	static final int TOA_POINTS = 20_000;
	public static final int TOA_TYPICAL_LEVEL = 300;
	/** ToA caps the purple chance at 55%. */
	static final double TOA_CAP = 0.55;

	@Value
	public static class Estimate
	{
		double chance;
		String note;
	}

	private RaidRates()
	{
	}

	/**
	 * @param source     the wiki drop source, e.g. "Ancient chest#Normal Mode"
	 * @param share      the item's share of purples, e.g. 2/60
	 * @param coxPoints  the player's CoX personal points, 0 if unknown
	 * @param toaLevel   the ToA raid level, 0 if unknown
	 * @return the estimate, or null if the source is not a known raid chest
	 */
	public static Estimate estimate(String source, double share, int coxPoints, int toaLevel)
	{
		final String s = source.toLowerCase(Locale.ROOT);
		final String shareText = LuckMath.formatRate(share) + " of purples";
		if (s.startsWith("ancient chest") || s.startsWith("chambers of xeric"))
		{
			final int points = coxPoints > 0 ? coxPoints : COX_TYPICAL_POINTS;
			final double purple = Math.min(1, points / COX_POINTS_PER_PURPLE);
			return new Estimate(share * purple, shareText + ", at " + String.format("%,d", points)
				+ (coxPoints > 0 ? " points" : " points (typical)"));
		}
		if (s.startsWith("monumental chest") || s.startsWith("chest (theatre of blood)") || s.startsWith("theatre of blood"))
		{
			return new Estimate(share * TOB_TEAM_PURPLE / TOB_TEAM, shareText + ", team purple ~1/9.1 split over "
				+ TOB_TEAM + " players");
		}
		if (s.startsWith("chest (tombs of amascut)") || s.startsWith("tombs of amascut"))
		{
			final int level = toaLevel > 0 ? toaLevel : TOA_TYPICAL_LEVEL;
			return new Estimate(share * toaPurple(level, TOA_POINTS), shareText + ", at raid level " + level
				+ (toaLevel > 0 ? "" : " (typical)") + " and ~20k points");
		}
		return null;
	}

	/** Raid rewards that only roll in the harder mode, as a tooltip note; null for the rest. */
	public static String modeNote(String item)
	{
		switch (item == null ? "" : item.toLowerCase(Locale.ROOT))
		{
			case "sanguine dust":
			case "sanguine ornament kit":
			case "holy ornament kit":
				return "Per Hard Mode completion";
			case "twisted ancestral colour kit":
			case "metamorphic dust":
				return "Per Challenge Mode completion";
			default:
				return null;
		}
	}

	/** ToA purple chance: points / (10,500 - 20 x level up to 400 - 6.67 x level above 400) percent, capped. */
	static double toaPurple(int level, int points)
	{
		final double perPercent = 10_500 - 20.0 * Math.min(level, 400) - (20.0 / 3) * Math.max(0, level - 400);
		return Math.min(TOA_CAP, points / Math.max(1, perPercent) / 100);
	}
}
