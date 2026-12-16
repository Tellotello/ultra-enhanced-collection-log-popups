package com.clogpopupultra;

import com.clogpopupultra.data.SlotCounter;
import com.clogpopupultra.model.PopupModel;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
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
	public void aTripOfOneKillSaysNothing()
	{
		assertFalse(PopupModel.builder().build().hasTrip());
		assertFalse(PopupModel.builder().sessionKills(1).build().hasTrip());
		assertTrue(PopupModel.builder().sessionKills(2).build().hasTrip());
		assertTrue(PopupModel.builder().sessionKills(1).sessionMinutes(76).countUnit("raid").build().hasTrip());
	}

	@Test
	public void aTabIsKnownWhenItMatchesTheGame()
	{
		final Set<Integer> items = new HashSet<>(Arrays.asList(1, 2, 3, 4));
		final Set<Integer> seen = new HashSet<>(Arrays.asList(1, 99));
		final SlotCounter count = new SlotCounter();
		assertFalse("not loaded", PopupFactory.tabKnown(items, seen, 2, count, 0));
		count.read(2, 4, 0);
		assertTrue(PopupFactory.tabKnown(items, seen, 2, count, 0));
		assertFalse("one was missed", PopupFactory.tabKnown(items, seen, -1, count, 0));
		// The game counts other items here than the log lists: the numbers can't be compared.
		count.read(2, 5, 0);
		assertFalse(PopupFactory.tabKnown(items, seen, 2, count, 0));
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

	@Test
	public void clicksWaitForTheScreenshot()
	{
		final long queued = 1_000_000;
		// The game's popup has opened after 2 s; the picture is taken on the next frame.
		assertFalse(closes(queued, 0.6, 0, true));
		assertFalse(closes(queued, 1.5, queued + 1_480, true));
		assertFalse(closes(queued, 2.1, queued + 2_000, true));
		assertTrue(closes(queued, 2.25, queued + 2_000, true));
		// An older popup of the game's (a combat task) doesn't count; never longer than 3 s, whatever the game does.
		assertFalse(closes(queued, 2.9, queued - 4_000, true));
		assertTrue(closes(queued, 3.0, queued - 4_000, true));
		assertTrue(closes(queued, 3.0, queued + 2_990, true));
		// Second of two slots: the game showed its popups while ours was still in the queue.
		assertTrue(PopupOverlay.clickCloses(0.5, queued + 8_500, queued, queued + 5_000, true));
		// Chat line only, a preview, or held for the Chambers chest: no wait.
		assertTrue(closes(queued, 0.5, queued - 4_000, false));
		assertTrue(closes(queued, 0.5, queued + 490, false));
	}

	private static boolean closes(long queued, double seconds, long gamePopup, boolean gamePopupOn)
	{
		return PopupOverlay.clickCloses(seconds, queued + Math.round(seconds * 1000), queued, gamePopup, gamePopupOn);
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
