package com.clogpopupultra;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.regex.Pattern;
import net.runelite.api.ChatMessageType;
import org.junit.Test;
import static net.runelite.api.ChatMessageType.CLAN_GIM_MESSAGE;
import static net.runelite.api.ChatMessageType.CLAN_MESSAGE;
import static net.runelite.api.ChatMessageType.FRIENDSCHAT;
import static net.runelite.api.ChatMessageType.FRIENDSCHATNOTIFICATION;
import static net.runelite.api.ChatMessageType.GAMEMESSAGE;
import static net.runelite.api.ChatMessageType.PUBLICCHAT;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class ChambersChatTest
{
	private static final String LEFT_OUT = "";
	private static final Pattern ITEMS = ChambersChat.itemPattern(Arrays.asList("Twisted bow", "Ancestral robe top",
		"Ancestral robe bottom", "Dinh's bulwark", "Olmlet", "Onyx"));

	@Test
	public void raidBroadcastsKeepTheNameOnly()
	{
		// As the game sends them: the space after the dash is outside the colour.
		check("<col=ef20ff>Bob -</col> <col=ff0000>???</col>", FRIENDSCHATNOTIFICATION,
			"<col=ef20ff>Bob -</col> <col=ff0000>Twisted bow</col>");
		check("<col=ef20ff>Iron\u00A0Bob -</col> <col=ff0000>???</col>", FRIENDSCHATNOTIFICATION,
			"<col=ef20ff>Iron\u00A0Bob -</col> <col=ff0000>Dinh's bulwark</col>");
		// Should it ever move.
		check("<col=ef20ff>Karambtwo - ???</col>", FRIENDSCHATNOTIFICATION, "<col=ef20ff>Karambtwo - Twisted bow</col>");
		check("<col=ef20ff>Bob - </col><col=ff0000>???</col>", FRIENDSCHATNOTIFICATION,
			"<col=ef20ff>Bob - </col><col=ff0000>Twisted bow</col>");
		check("Bob - ???", FRIENDSCHATNOTIFICATION, "Bob - Ancestral robe bottom");
		check("Special loot:<br>Bob - <col=ff0000>???</col><br>Onyx - ???", FRIENDSCHATNOTIFICATION,
			"Special loot:<br>Bob - <col=ff0000>Twisted bow</col><br>Onyx - Ancestral robe top");
		check("??? recipients: Bob, Karambtwo", FRIENDSCHATNOTIFICATION, "Twisted Kit recipients: Bob, Karambtwo");
		check("<col=ef20ff>??? recipients:</col> Bob", FRIENDSCHATNOTIFICATION, "<col=ef20ff>Dust recipients:</col> Bob");
		// Nothing to hide.
		same(FRIENDSCHATNOTIFICATION, "<col=ef20ff>Congratulations - your raid is complete!</col><br>Team size: "
			+ "<col=ff0000>24+ players</col> Duration:</col> <col=ff0000>1:16:04.80</col> (new personal best)</col>");
		same(FRIENDSCHATNOTIFICATION, "<col=ef20ff>Special loot:</col>");
	}

	@Test
	public void winnersAreKnownByName()
	{
		assertEquals(Collections.singleton("iron bob"),
			ChambersChat.winners("<col=ef20ff>Iron\u00A0Bob -</col> <col=ff0000>Twisted bow</col>", ITEMS));
		assertEquals(new HashSet<>(Arrays.asList("bob", "a-onyx")),
			ChambersChat.winners("Special loot:<br>Bob - <col=ff0000>Twisted bow</col><br>a-Onyx - Onyx", ITEMS));
		assertEquals(Collections.emptySet(), ChambersChat.winners("<col=ef20ff>Congratulations - your raid is complete!</col>", ITEMS));
	}

	@Test
	public void ownLinesAreLeftOut()
	{
		check(LEFT_OUT, GAMEMESSAGE, "New item added to your collection log: <col=ef1020>Twisted bow</col>");
		check(LEFT_OUT, GAMEMESSAGE, "<col=ef1020>Valuable drop: Twisted bow (1,500,000,000 coins)</col>");
		check(LEFT_OUT, GAMEMESSAGE, "You have a funny feeling like you're being followed.");
		check(LEFT_OUT, GAMEMESSAGE, "You feel something weird sneaking into your backpack.");
		// Ordinary loot: it tells there is nothing better.
		check(LEFT_OUT, GAMEMESSAGE, "<col=ef1020>Valuable drop: 3,092 x Blood rune (933,784 coins)</col>");
		check(LEFT_OUT, GAMEMESSAGE, "<col=ef1020>Untradeable drop: Dark relic</col>");
		same(GAMEMESSAGE, "Your completed Chambers of Xeric count is: <col=ff0000>123</col>.");
	}

	@Test
	public void clanBroadcastsOfThisRaidOnly()
	{
		for (ChatMessageType clan : new ChatMessageType[]{CLAN_MESSAGE, CLAN_GIM_MESSAGE})
		{
			check("Bob received special loot from a raid: ???", clan, "Bob received special loot from a raid: Twisted bow (1,680,988,483)");
			// As the game sends it.
			check("<img=2> Iron\u00A0Bob received special loot from a raid: ???", clan,
				"<img=2> Iron\u00A0Bob received special loot from a raid: Twisted bow<int_0=2333568> (<int_0:spacer> coins).");
			check("<img=2>Iron\u00A0Bob received a drop: ???", clan, "<img=2>Iron\u00A0Bob received a drop: Twisted bow (1,680,988,483 coins).");
			check(LEFT_OUT, clan, "Bob received a new collection log item: Twisted bow (507/1,587)");
			check(LEFT_OUT, clan, "Bob has a funny feeling like they're being followed: Olmlet at 123 completions.");
			// A clanmate in another raid, and other news.
			same(clan, "Zezima received special loot from a raid: Twisted bow (1,680,988,483)");
			same(clan, "Zezima received a new collection log item: Twisted bow (507/1,587)");
			same(clan, "Bob received a drop: Abyssal whip (1,500,000 coins).");
			same(clan, "Bob has reached 99 Cooking.");
		}
	}

	@Test
	public void whatPlayersTypeIsNeverTouched()
	{
		same(FRIENDSCHAT, "Bob - Twisted bow");
		same(PUBLICCHAT, "New item added to your collection log: Twisted bow");
	}

	private static String cover(ChatMessageType type, String message)
	{
		return ChambersChat.cover(type, message, ITEMS, name -> name.equals("Bob") || name.equals("Iron Bob"));
	}

	private static void check(String expected, ChatMessageType type, String message)
	{
		assertEquals(expected, cover(type, message));
	}

	private static void same(ChatMessageType type, String message)
	{
		assertNull(cover(type, message));
	}
}
