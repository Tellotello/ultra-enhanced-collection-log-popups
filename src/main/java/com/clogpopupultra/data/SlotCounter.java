package com.clogpopupultra.data;

import lombok.Getter;

/**
 * One of the game's collection log counters (the whole log's, or a tab's), right at the moment a slot is added. The game
 * announces a new slot before, while or after it raises its own counter, so reading the counter then is often one short.
 * Pure Java, unit tested.
 */
public class SlotCounter
{
	/** A slot the counter already had is announced within this: the game shows the popups of one kill one by one. */
	static final long ANNOUNCED_WITHIN = 2 * 60_000;

	private int value = -1;
	@Getter
	private int total = -1;
	/** Slots announced that the counter doesn't have yet. */
	private int early;
	/** Slots the counter has that were not announced yet. */
	private int unannounced;
	private long raised;

	/** The game's own numbers, as often as possible; a total of 0 means they are not loaded yet. */
	public void read(int count, int max, long now)
	{
		if (max <= 0)
		{
			return;
		}
		total = max;
		if (value >= 0 && count > value)
		{
			final int known = Math.min(count - value, early);
			early -= known;
			if (count - value > known)
			{
				unannounced += count - value - known;
				raised = now;
			}
		}
		else if (count < value)
		{
			early = 0;
			unannounced = 0;
		}
		value = count;
	}

	/** A new slot was announced. */
	public void added(long now)
	{
		if (value < 0)
		{
			return;
		}
		expire(now);
		if (unannounced > 0)
		{
			unannounced--;
		}
		else
		{
			early++;
		}
	}

	/** Slots obtained, up to the last one announced; -1 while the game's counters are not loaded. */
	public int count(long now)
	{
		expire(now);
		return value < 0 ? -1 : value + early - unannounced;
	}

	private void expire(long now)
	{
		if (now - raised > ANNOUNCED_WITHIN)
		{
			unannounced = 0;
		}
	}
}
