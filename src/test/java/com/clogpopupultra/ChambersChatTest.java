package com.clogpopupultra;

import com.clogpopupultra.data.ClogIndex;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.regex.Pattern;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.client.plugins.PluginManager;
import org.junit.Test;
import static net.runelite.api.ChatMessageType.CLAN_GIM_MESSAGE;
import static net.runelite.api.ChatMessageType.CLAN_MESSAGE;
import static net.runelite.api.ChatMessageType.CONSOLE;
import static net.runelite.api.ChatMessageType.FRIENDSCHAT;
import static net.runelite.api.ChatMessageType.FRIENDSCHATNOTIFICATION;
import static net.runelite.api.ChatMessageType.GAMEMESSAGE;
import static net.runelite.api.ChatMessageType.ITEM_EXAMINE;
import static net.runelite.api.ChatMessageType.PUBLICCHAT;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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
		assertEquals(new HashSet<>(Arrays.asList("bob", "iron bob")),
			ChambersChat.winners("<col=ef20ff>Twisted Kit recipients:</col> <col=ff0000>Bob, Iron\u00A0Bob</col>", ITEMS));
		assertEquals(Collections.singleton("bob"), ChambersChat.winners("<col=ef20ff>Bob -</col> <col=ff0000>New thing</col>", ITEMS));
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
		// Comes with a new slot at some log sizes.
		check(LEFT_OUT, GAMEMESSAGE, "<col=ef1020>You have achieved the iron rank for collection logging, speak to The Collector in Varrock Museum for a reward.");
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
			// More than the log knows by this name.
			check("<img=2> Bob received special loot from a raid: ???", clan, "<img=2> Bob received special loot from a raid: New thing (5 coins).");
			// Ordinary loot or a rank: the one tells there is nothing better, the other that there is something.
			check(LEFT_OUT, clan, "Bob received a drop: 3,092 x Blood rune (933,784 coins).");
			check(LEFT_OUT, clan, "Iron\u00A0Bob has achieved the iron rank for collection logging.");
			// A clanmate in another raid, and other news.
			same(clan, "Zezima received special loot from a raid: Twisted bow (1,680,988,483)");
			same(clan, "Zezima received a new collection log item: Twisted bow (507/1,587)");
			same(clan, "Zezima received a drop: Abyssal whip (1,500,000 coins).");
			same(clan, "Bob has achieved a new Chambers of Xeric (Team Size: 24+ players) personal best: 1:16:04.80");
			same(clan, "Bob has reached 99 Cooking.");
		}
	}

	@Test
	public void linesNobodyThoughtOf()
	{
		// RuneLite's notifications, if they are set to show in chat.
		check(LEFT_OUT, CONSOLE, "<colHIGHLIGHT>A screenshot was saved to C:\\shots\\Bob\\Collection Log\\Collection log (Twisted bow) 2026-12-15.png");
		check(LEFT_OUT, CONSOLE, "<colHIGHLIGHT>A screenshot was saved to /shots/Bob/Valuable Drops/Valuable drop Twisted bow (1,395,346,570 coins).png");
		check(LEFT_OUT, CONSOLE, "<colHIGHLIGHT>A screenshot was saved to /shots/Bob/Pets/Pet 2026-12-15.png");
		check("<colHIGHLIGHT>[Clan] Bob received special loot from a raid: ???", CONSOLE,
			"<colHIGHLIGHT>[Clan] Bob received special loot from a raid: Twisted bow (1,395,346,570 coins).");
		same(CONSOLE, "<colHIGHLIGHT>A screenshot was saved to /shots/Bob/Boss Kills/Chambers of Xeric(8).png");
		// Anything else that names raid loot, and loot the log doesn't know by that name.
		check("You have been sent: ???", GAMEMESSAGE, "You have been sent: Twisted bow x 1.");
		check("Something special for Bob: <col=ff0000>???", FRIENDSCHATNOTIFICATION, "Something special for Bob: <col=ff0000>Twisted bow</col>!");
		check("<col=ef20ff>Bob -</col> <col=ff0000>???</col>", FRIENDSCHATNOTIFICATION, "<col=ef20ff>Bob -</col> <col=ff0000>New thing</col>");
		same(GAMEMESSAGE, "<col=ef1020>The effects of overload have worn off, and you feel normal again.");
		same(FRIENDSCHATNOTIFICATION, "<colNORMAL>Total points: <colHIGHLIGHT>852,664<colNORMAL>, Personal points: <colHIGHLIGHT>164,130<colNORMAL>");
		// The player asked for it.
		same(ITEM_EXAMINE, "Price of Twisted bow: GE average 1,395,346,570");
	}

	@Test
	public void whatPlayersTypeIsNeverTouched()
	{
		same(FRIENDSCHAT, "Bob - Twisted bow");
		same(PUBLICCHAT, "New item added to your collection log: Twisted bow");
	}

	@Test
	public void highlightedLinesStayCovered()
	{
		final String line = "<col=ef20ff>Bob -</col> <col=ff0000>Twisted bow</col>";
		final String covered = "<col=ef20ff>Bob -</col> <col=ff0000>???</col>";
		assertEquals(covered, drawn(FRIENDSCHATNOTIFICATION, line, covered));
		// Chat Notifications highlighted the player's own name: RuneLite draws that text, with the item in it.
		assertEquals(covered, drawn(FRIENDSCHATNOTIFICATION, line,
			"<col=ff6666><u>Bob</u><col=ef20ff> -</col> <col=ff0000>Twisted bow</col>"));
		// Or a word of the item itself.
		assertEquals(covered, drawn(FRIENDSCHATNOTIFICATION, line,
			"<col=ef20ff>Bob -</col> <col=ff0000>Twisted <col=ff6666>bow<col=ff0000></col>"));
		// Other colours alone are kept.
		final String recoloured = "<col=00ff00><col=ef20ff>Bob -<col=00ff00> <col=ff0000>???<col=00ff00></col>";
		assertEquals(recoloured, drawn(FRIENDSCHATNOTIFICATION, line, recoloured));
	}

	@Test
	public void groupIronmanLinesKeepTheirFirstCharacter()
	{
		final Client client = mock(Client.class);
		final ChambersChat chat = hiding(client, FRIENDSCHATNOTIFICATION, "Bob - Twisted bow");
		final Object[] objects = {"|Bob - Twisted bow"};
		stacks(client, new int[]{1, 0, 7}, objects);
		chat.onDraw();
		assertEquals("|Bob - ???", objects[0]);
	}

	@Test
	public void hiddenLinesComeBackUnderNewIds()
	{
		final Client client = mock(Client.class);
		final ChambersChat chat = hiding(client, FRIENDSCHATNOTIFICATION, "<col=ef20ff>Bob -</col> <col=ff0000>Twisted bow</col>");
		chat.forgetIds();
		assertTrue(chat.isHiding());
		// Another line has the old id now.
		final Object[] other = {"Welcome to Old School RuneScape."};
		stacks(client, new int[]{1, 0, 7}, other);
		chat.onDraw();
		assertEquals("Welcome to Old School RuneScape.", other[0]);
		// Put back by Chat History, as Chat Notifications had left it.
		final Object[] again = {"<colHIGHLIGHT><u>Bob</u><col=ef20ff> -</col> <col=ff0000>Twisted bow</col>"};
		stacks(client, new int[]{1, 0, 9}, again);
		chat.onDraw();
		assertEquals("<col=ef20ff>Bob -</col> <col=ff0000>???</col>", again[0]);
	}

	/** What the chatbox shows of a hidden line when RuneLite's colouring made this of it. */
	private static Object drawn(ChatMessageType type, String message, String coloured)
	{
		final Client client = mock(Client.class);
		final ChambersChat chat = hiding(client, type, message);
		final Object[] objects = {"channel", "name", coloured, "time"};
		stacks(client, new int[]{0, 7}, objects);
		chat.onColoured();
		return objects[2];
	}

	private static ChambersChat hiding(Client client, ChatMessageType type, String message)
	{
		final ChambersChat chat = new ChambersChat(client, mock(PluginManager.class));
		chat.setIndex(new ClogIndex(Collections.singletonList(
			new ClogIndex.Page(1, "Raids", "Chambers of Xeric", Collections.singletonList(1))), id -> "Twisted bow"));
		chat.onMessage(7, type, message);
		return chat;
	}

	private static void stacks(Client client, int[] ints, Object[] objects)
	{
		when(client.getIntStack()).thenReturn(ints);
		when(client.getIntStackSize()).thenReturn(ints.length);
		when(client.getObjectStack()).thenReturn(objects);
		when(client.getObjectStackSize()).thenReturn(objects.length);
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
