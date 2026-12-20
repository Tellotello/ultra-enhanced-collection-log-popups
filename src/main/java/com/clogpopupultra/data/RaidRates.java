package com.clogpopupultra.data;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import lombok.AllArgsConstructor;
import lombok.Value;

/**
 * Best-effort per-raid chances for raid uniques. The wiki gives each unique's share of the purple (unique) roll; the
 * chance of a purple itself depends on the raid, so it is estimated here. Pure, unit tested.
 */
public final class RaidRates
{
	/** CoX: each 8,676 of the team's points is a 1% purple chance... */
	static final double COX_POINTS_PER_PURPLE = 867_600;
	/** ...up to this many points; the rest roll for another purple, up to six. */
	static final int COX_POINTS_PER_ROLL = 570_000;
	static final int COX_ROLLS = 6;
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
	@AllArgsConstructor
	public static class Estimate
	{
		double chance;
		String note;
		/** This raid's own odds, when they differ from raid to raid (Chambers, Tombs); else null. */
		Odds odds;

		public Estimate(double chance, String note)
		{
			this(chance, note, null);
		}
	}

	/** What a rate holds for, where that differs from raid to raid. */
	@Value
	public static class Odds
	{
		/** "190k points" or "level 450". */
		String at;
		/** "190k" or "lvl 450". */
		String shortAt;
		/** This raid's real rate, not an estimate: Chambers, with the points read from the game. */
		boolean exact;
		/** How the rate came about, a line each, for the tooltip. */
		List<String> details;
		/** What luck over all the raids so far takes for granted, for the tooltip. */
		String assumption;
	}

	private RaidRates()
	{
	}

	/**
	 * @param source     the wiki drop source, e.g. "Ancient chest#Normal Mode"
	 * @param share      the item's share of purples, e.g. 2/60
	 * @param coxPoints  the player's own CoX points, 0 if unknown
	 * @param coxTeam    the whole team's CoX points, 0 if unknown
	 * @param toaLevel   the ToA raid level, 0 if unknown
	 * @return the estimate, or null if the source is not a known raid chest
	 */
	public static Estimate estimate(String source, double share, int coxPoints, int coxTeam, int toaLevel)
	{
		final String s = source.toLowerCase(Locale.ROOT);
		final String shareText = LuckMath.formatRaidRate(share) + " of purples";
		if (s.startsWith("ancient chest") || s.startsWith("chambers of xeric"))
		{
			final int points = coxPoints > 0 ? coxPoints : COX_TYPICAL_POINTS;
			final int team = Math.max(points, coxTeam);
			final String pointsText = String.format("%,d", points) + " points";
			final List<String> how = new ArrayList<>();
			if (team > points)
			{
				how.add("Team purple: " + percent(coxChance(team, team, 1)) + " at " + String.format("%,d", team) + " points");
				how.add("Your share: " + percent(points / (double) team) + " (" + pointsText + ")");
			}
			else
			{
				// Without the team's points this is only the player's own part of it.
				how.add((coxPoints > 0 && coxTeam <= 0 ? "Your purple: " : "Purple: ") + percent(coxChance(points, points, 1)) + " at " + pointsText + (coxPoints > 0 ? "" : " (a typical raid)"));
			}
			how.add("This item: " + shareText);
			return new Estimate(coxChance(points, team, share), shareText + ", at " + pointsText + (coxPoints > 0 ? "" : " (typical)"),
				new Odds(shortNumber(points) + " points", shortNumber(points), coxPoints > 0, how, "Luck assumes " + pointsText + " every raid"));
		}
		if (s.startsWith("monumental chest") || s.startsWith("chest (theatre of blood)") || s.startsWith("theatre of blood"))
		{
			return new Estimate(share * TOB_TEAM_PURPLE / TOB_TEAM, shareText + ", team purple ~1/9.1 split over "
				+ TOB_TEAM + " players");
		}
		if (s.startsWith("chest (tombs of amascut)") || s.startsWith("tombs of amascut"))
		{
			final int level = toaLevel > 0 ? toaLevel : TOA_TYPICAL_LEVEL;
			final double purple = toaPurple(level, TOA_POINTS);
			return new Estimate(share * purple, shareText + ", at raid level " + level
				+ (toaLevel > 0 ? "" : " (typical)") + " and ~20k points",
				new Odds("level " + level, "lvl " + level, false, Arrays.asList("Purple: about " + percent(purple) + " at level " + level
					+ (toaLevel > 0 ? "" : " (a typical raid)") + " and 20k points", "This item: " + shareText), "Luck assumes level " + level + " every raid"));
		}
		return null;
	}

	/**
	 * Chance of getting an item from a Chambers raid: the team's points roll for purples, and each purple goes to a player
	 * by their share of the points.
	 *
	 * @param share the item's share of purples; 1 for any purple
	 */
	static double coxChance(int points, int team, double share)
	{
		double none = 1;
		for (int roll = 0; roll < COX_ROLLS; roll++)
		{
			final int rolled = Math.max(0, Math.min(COX_POINTS_PER_ROLL, team - roll * COX_POINTS_PER_ROLL));
			none *= 1 - rolled / COX_POINTS_PER_PURPLE * points / team * share;
		}
		return 1 - none;
	}

	private static String percent(double chance)
	{
		return String.format("%.1f%%", 100 * chance);
	}

	/** "950", "190k" or "1.2m". */
	static String shortNumber(int n)
	{
		return n < 1000 ? Integer.toString(n) : n < 999_500 ? Math.round(n / 1000.0) + "k" : String.format("%.1fm", n / 1e6);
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
