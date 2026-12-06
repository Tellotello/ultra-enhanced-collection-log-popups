package com.clogpopupultra;

import com.clogpopupultra.model.PopupModel;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PopupRulesTest
{
	@Test
	public void guaranteedDropsHaveNoLuck()
	{
		assertTrue(PopupModel.builder().dropChance(1 / 512.0).killCount(94).build().hasLuck());
		assertFalse(PopupModel.builder().dropChance(1).killCount(94).build().hasLuck());
		assertFalse(PopupModel.builder().dropChance(1 / 512.0).killCount(-1).build().hasLuck());
		assertFalse(PopupModel.builder().dropChance(Double.NaN).killCount(94).build().hasLuck());
	}

	@Test
	public void hoverDetailsStayOutOfScreenshots()
	{
		final long start = 1_000_000;
		// Chat line and game popup both on: ours opens with the chat line, the game's popup opens over the next ~2.8 s
		// and the Screenshot plugin takes its picture then (a Cerberus slot: kill screenshot at :45, slot one at :48).
		final long opened = start + 2_800;
		assertFalse(ready(start, 2.5, start + 2_480, true));
		assertFalse(ready(start, 3.0, opened, true));
		assertFalse(ready(start, 3.7, opened, true));
		assertTrue(ready(start, 3.9, opened, true));
		// Chat line only: the screenshot is taken as ours opens, so 2 seconds is enough.
		assertFalse(ready(start, 1.9, 0, false));
		assertTrue(ready(start, 2.0, 0, false));
		// The game's popup is on but hasn't started opening yet: wait for it, up to a limit.
		assertFalse(ready(start, 2.2, 0, true));
		assertFalse(ready(start, 5.9, start - 500, true));
		assertTrue(ready(start, 6.0, start - 500, true));
	}

	private static boolean ready(long start, double seconds, long gamePopup, boolean gamePopupOn)
	{
		return PopupOverlay.detailsReady(seconds, start + Math.round(seconds * 1000), start, gamePopup, gamePopupOn);
	}

	@Test
	public void records()
	{
		assertTrue(PopupFactory.recordable(1 / 512.0, "Bosses"));
		assertFalse(PopupFactory.recordable(1, "Bosses"));
		assertFalse(PopupFactory.recordable(1 / 5000.0, "Clues"));
		assertFalse(PopupFactory.recordable(Double.NaN, "Bosses"));
	}
}
