package com.clogpopupultra;

import com.clogpopupultra.data.ClogIndex;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.util.Text;

/**
 * Keeps chat from naming a Chambers of Xeric drop before the chest is opened. Lines change only while the chatbox draws
 * them: the messages themselves stay as they are for other plugins, and showing them again is just a redraw.
 * Client thread only.
 */
@Singleton
class ChambersChat
{
	private static final String PAGE = "Chambers of Xeric";
	private static final String UNKNOWN = "???";
	/** Does the same; when it is on, chat is left to it, with whatever its settings show. */
	private static final String CENSOR_PLUGIN = "CoX Censor";

	private static final Pattern OWN_SLOT = Pattern.compile("New item added to your collection log: .+");
	private static final Pattern OWN_DROP = Pattern.compile("(?:Valuable|Untradeable) drop: .+");
	private static final Pattern OWN_PET = Pattern.compile("You (?:have a funny feeling like you|feel something weird sneaking).+");
	private static final Pattern CLAN = Pattern.compile("(?<name>.+?) (?<what>received |has a funny feeling like |feels something weird ).+");
	/** Between the name and the item in "<col=ef20ff>Name -</col> <col=ff0000>Twisted bow</col>": tags and spaces in any order. */
	private static final String DASH = "-(?:<[^>]*>|[ \\u00A0])+";
	/** The whole team's kits and dust: "Twisted Kit recipients: Name, Name". */
	private static final Pattern RECIPIENTS = Pattern.compile("(?:Twisted Kit|Dust)(?= recipients:)");

	private final Client client;
	private final PluginManager pluginManager;

	/** What chat may name: everything on the raid's collection log page. Null until the log is loaded. */
	private Pattern items;
	/** Message id to what is drawn instead; empty leaves the line out. */
	private final Map<Integer, String> hidden = new HashMap<>();
	/** Who the raid itself named as getting something: their clan lines follow, also when they stand too far away to be seen. */
	private final Set<String> winners = new HashSet<>();

	@Inject
	ChambersChat(Client client, PluginManager pluginManager)
	{
		this.client = client;
		this.pluginManager = pluginManager;
	}

	void setIndex(ClogIndex index)
	{
		final List<String> names = new ArrayList<>();
		for (ClogIndex.Page p : index.getPages())
		{
			if (PAGE.equals(p.getName()))
			{
				p.getItems().forEach(id -> names.add(index.name(id)));
			}
		}
		items = names.isEmpty() ? null : itemPattern(names);
	}

	static Pattern itemPattern(List<String> names)
	{
		// Longest first, so no name is cut short by one it starts with.
		return Pattern.compile(names.stream().sorted(Comparator.comparing(String::length).reversed()).map(Pattern::quote)
			.collect(Collectors.joining("|")));
	}

	/** A new chat line while the chest is closed. */
	void onMessage(int id, ChatMessageType type, String message)
	{
		final String instead = items == null ? null : cover(type, message, items, this::inParty);
		if (instead != null && !censorIsOn())
		{
			hidden.put(id, instead);
			if (type == ChatMessageType.FRIENDSCHATNOTIFICATION)
			{
				winners.addAll(winners(message, items));
			}
		}
	}

	/** The names in the raid's own loot lines, standardized. */
	static Set<String> winners(String message, Pattern items)
	{
		final Set<String> names = new HashSet<>();
		final Pattern loot = Pattern.compile("(?<name>.+?) ?" + DASH + "(?:" + items.pattern() + ")");
		for (String line : message.split("<br>"))
		{
			final Matcher m = loot.matcher(line);
			if (m.lookingAt())
			{
				names.add(Text.standardize(m.group("name")));
			}
		}
		return names;
	}

	/**
	 * @param inParty whether the player of that name is in this raid: clan chat also has other raids' drops
	 * @return what to draw instead, empty for nothing at all, or null to leave the line alone
	 */
	static String cover(ChatMessageType type, String message, Pattern items, Predicate<String> inParty)
	{
		final String plain = Text.removeTags(message).replace('\u00A0', ' ').trim();
		switch (type)
		{
			case GAMEMESSAGE:
			case SPAM:
				return OWN_SLOT.matcher(plain).matches() || OWN_PET.matcher(plain).matches()
					// Runes or ore worth a lot count too: they tell there is nothing better in the chest.
					|| OWN_DROP.matcher(plain).matches() ? "" : null;
			case FRIENDSCHATNOTIFICATION:
				// "Name - Twisted bow", one line or several.
				final String covered = RECIPIENTS.matcher(Pattern.compile("(" + DASH + ")(?:" + items.pattern() + ")")
					.matcher(message).replaceAll("$1" + UNKNOWN)).replaceAll(UNKNOWN);
				return covered.equals(message) ? null : covered;
			case CLAN_MESSAGE:
			case CLAN_GIM_MESSAGE:
			case CLAN_GUEST_MESSAGE:
				final Matcher clan = CLAN.matcher(plain);
				if (!clan.matches() || !inParty.test(clan.group("name")))
				{
					return null;
				}
				if (!clan.group("what").startsWith("received") || plain.contains(" received a new collection log item: "))
				{
					return "";
				}
				// "Name received special loot from a raid: Twisted bow (1,680,988,483)": the value gives it away too.
				final Matcher item = items.matcher(message);
				return item.find() ? message.substring(0, item.start()) + UNKNOWN : null;
			default:
				return null;
		}
	}

	private boolean inParty(String name)
	{
		final String wanted = Text.standardize(name);
		if (winners.contains(wanted))
		{
			return true;
		}
		for (Player p : client.getTopLevelWorldView().players())
		{
			if (p != null && p.getName() != null && Text.standardize(p.getName()).equals(wanted))
			{
				return true;
			}
		}
		return false;
	}

	boolean censorIsOn()
	{
		for (Plugin p : pluginManager.getPlugins())
		{
			if (CENSOR_PLUGIN.equals(p.getName()))
			{
				return pluginManager.isPluginActive(p);
			}
		}
		return false;
	}

	boolean isHiding()
	{
		return !hidden.isEmpty();
	}

	/** The chatbox is about to draw a line (RuneLite's "chatFilterCheck" callback). */
	void onDraw()
	{
		final int[] ints = client.getIntStack();
		final int size = client.getIntStackSize();
		final String instead = hidden.get(ints[size - 1]);
		if (instead == null)
		{
			return;
		}
		if (instead.isEmpty())
		{
			ints[size - 3] = 0;
		}
		else
		{
			client.getObjectStack()[client.getObjectStackSize() - 1] = instead;
		}
	}

	void reveal()
	{
		if (!hidden.isEmpty())
		{
			hidden.clear();
			winners.clear();
			client.refreshChat();
		}
	}
}
