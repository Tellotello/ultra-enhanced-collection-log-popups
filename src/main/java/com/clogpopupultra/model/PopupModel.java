package com.clogpopupultra.model;

import com.clogpopupultra.RarityTier;
import com.clogpopupultra.data.RaidRates;
import java.awt.image.BufferedImage;
import java.util.List;
import lombok.Builder;
import lombok.Value;

/**
 * Everything one popup shows, gathered once when the unlock is detected. Renderers only read it. Any field may be
 * missing (null or -1) when the client could not tell, and every design must cope with that.
 */
@Value
@Builder(toBuilder = true)
public class PopupModel
{
	int itemId;
	String itemName;
	/** The client's 36x32 inventory sprite, or null while it is still loading. */
	BufferedImage icon;
	RarityTier tier;

	/** Collection log tab, e.g. "Bosses". Null if the item is not in the cache's log index. */
	String tabName;
	/** Collection log page, e.g. "Zulrah". */
	String pageName;

	/** Items on the page, in log order, with whether each is known to be obtained. Empty when unknown. */
	List<PageSlot> pageSlots;
	/** Obtained slots on the page after this unlock, or -1 if not known. */
	int pageObtained;
	int pageTotal;

	/** Whole log, from the game's own counters; -1 when unknown. */
	int logObtained;
	int logTotal;
	/** The tab's counters (Bosses 312/512); -1 when unknown. */
	int tabObtained;
	int tabTotal;

	/** Kill count (or completions, opens...) at the time of the drop, -1 if unknown. */
	int killCount;
	/** What the count counts, e.g. "Zulrah kills" or "Hard clues". */
	String killCountLabel;
	/** What one count is: "kill", or "raid" on a raid's page. */
	@Builder.Default
	String countUnit = "kill";
	/** Kills of this source since the plugin started watching this session, -1 if unknown. */
	@Builder.Default
	int sessionKills = -1;
	/** Minutes since the first of those kills, or since the first raid began. */
	int sessionMinutes;
	/** Kills since the last new slot from this page, -1 if unknown. */
	@Builder.Default
	int killsSinceLastSlot = -1;

	/** Chance per kill (0..1) from the bundled table, or NaN if there is no single rate. */
	double dropChance;
	/** Without a single rate: the lowest and highest chance over the monsters that drop it (Slayer drops), else NaN. */
	@Builder.Default
	double rateLow = Double.NaN;
	@Builder.Default
	double rateHigh = Double.NaN;
	/** Where the rate is from, e.g. "Zulrah". */
	String dropSource;
	/** The rate is a best-effort estimate (raids), not a fixed table rate. */
	boolean rateEstimated;
	/** How the rate was worked out, for the tooltip, e.g. "2/60 of purples at 31,200 points". */
	String rateNote;
	/** The points or raid level the rate holds for, where that differs from raid to raid (Chambers, Tombs); else null. */
	RaidRates.Odds raidOdds;
	/** What one roll of the rate is: "kill", "raid" or "run" (a Colosseum run, every wave combined). */
	@Builder.Default
	String ratePer = "kill";

	/** Grand Exchange price, else high alchemy value; 0 if neither. */
	long value;
	boolean valueIsAlch;

	boolean pet;
	/** First item ever obtained on this page. */
	boolean firstOnPage;
	/** This unlock completes the page. */
	boolean pageComplete;

	/** This is the rarest slot (lowest drop chance) the plugin has seen this account get. */
	boolean newRecord;
	/** The previous rarest slot, for comparison ("was: Magic fang 1/512"). */
	String recordName;
	@Builder.Default
	double recordChance = Double.NaN;

	String playerName;
	int world;
	long timestampMillis;
	/** True for the preview option and the dev command, so the popup can say so. */
	boolean preview;
	/** Show a small "Click to close" (the first few popups ever, and previews). */
	boolean closeHint;

	@Value
	public static class PageSlot
	{
		int itemId;
		String name;
		boolean obtained;
		BufferedImage icon;
		/** Per-kill chance from the table, NaN if none. */
		double chance;
	}

	public boolean hasKillCount()
	{
		return killCount >= 0;
	}

	/** Several sources drop it at different rates, and which one it was is not known. */
	public boolean hasRateRange()
	{
		return !hasDropChance() && rateLow > 0 && rateHigh > 0;
	}

	public boolean hasDropChance()
	{
		return !Double.isNaN(dropChance) && dropChance > 0;
	}

	/**
	 * A real chance below 100% and a kill count, so luck means something. A guaranteed drop has none. Nor does a
	 * reward rolled several times per counted game (Tempoross permits), since the count is not the number of rolls.
	 */
	public boolean hasLuck()
	{
		return hasDropChance() && dropChance < 1 && hasKillCount()
			&& ("kill".equals(ratePer) || "raid".equals(ratePer) || "run".equals(ratePer));
	}

	public boolean hasPageProgress()
	{
		return pageObtained >= 0 && pageTotal > 0;
	}

	public boolean hasLogProgress()
	{
		return logObtained >= 0 && logTotal > 0;
	}

	public boolean hasTabProgress()
	{
		return tabObtained >= 0 && tabTotal > 0;
	}

	public boolean hasSession()
	{
		return sessionKills > 0;
	}

	/** A trip worth a line of its own: not "1 kill in 0 min". */
	public boolean hasTrip()
	{
		return sessionKills > 1 || sessionKills == 1 && "raid".equals(countUnit);
	}
}
