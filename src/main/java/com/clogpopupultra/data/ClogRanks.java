package com.clogpopupultra.data;

import lombok.Value;
import net.runelite.api.Client;

/**
 * The collection log ranks (Bronze to Gilded) and the slots each needs. The thresholds come from the game cache: one
 * struct per rank with the count in param 2232 (as Dink reads them). Gilded is 90% of the log, rounded down to 25.
 */
public final class ClogRanks
{
	static final String[] NAMES = {"Bronze", "Iron", "Steel", "Black", "Mithril", "Adamant", "Rune", "Dragon", "Gilded"};
	private static final int[] STRUCTS = {1714, 1715, 1716, 1717, 1718, 1719, 1740, 1741};
	private static final int THRESHOLD_PARAM = 2232;

	@Value
	public static class Progress
	{
		/** Rank reached, or null below Bronze. */
		String rank;
		/** Next rank, or null at Gilded. */
		String next;
		/** Slots the next rank needs. */
		int nextAt;
	}

	private ClogRanks()
	{
	}

	/** Thresholds for every rank, from the cache. Client thread only. */
	public static int[] thresholds(Client client, int logTotal)
	{
		final int[] t = new int[NAMES.length];
		for (int i = 0; i < STRUCTS.length; i++)
		{
			t[i] = client.getStructComposition(STRUCTS[i]).getIntValue(THRESHOLD_PARAM);
		}
		t[NAMES.length - 1] = 25 * (int) (0.9 * logTotal / 25);
		return t;
	}

	/** Where {@code obtained} slots sit among the ranks. Pure. */
	public static Progress progress(int obtained, int[] thresholds)
	{
		String rank = null;
		for (int i = 0; i < thresholds.length; i++)
		{
			if (thresholds[i] <= 0)
			{
				continue;
			}
			if (obtained >= thresholds[i])
			{
				rank = NAMES[i];
			}
			else
			{
				return new Progress(rank, NAMES[i], thresholds[i]);
			}
		}
		return new Progress(rank, null, -1);
	}
}
