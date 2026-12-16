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
 * Keeps chat from naming a Chambers of Xeric drop before the chest is opened. Whatever names raid loot is covered, also
 * lines from RuneLite and other plugins; only what players type is left alone. Lines change only while the chatbox draws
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

	/**
	 * Lines about the player's own loot: a new slot, "You have achieved the iron rank for collection logging", a drop, a
	 * pet. Runes or ore worth a lot count too: they tell there is nothing better in the chest. RuneLite's "A screenshot was
	 * saved to ...Collection log (Twisted bow)" (or in its Pets folder) says the same.
	 */
	private static final Pattern OWN = Pattern.compile("collection log|(?:valuable|untradeable) drop|screenshot was saved to .*\\bpets?\\b"
		+ "|you (?:have a funny feeling like you|feel something weird sneaking)", Pattern.CASE_INSENSITIVE);
	private static final Pattern CLAN = Pattern.compile(
		"(?<name>.+?) (?<what>received |has a funny feeling like |has [^:]*collection log|feels something weird ).+");
	private static final String SPECIAL_LOOT = " received special loot from a raid: ";
	/** Between the name and the item in "<col=ef20ff>Name -</col> <col=ff0000>Twisted bow</col>": tags and spaces in any order. */
	private static final String DASH = "-(?:<[^>]*>|[ \\u00A0])+";
	/** That line with an item the log doesn't know by this name. */
	private static final Pattern LOOT = Pattern.compile("((?:<[^>]*>)*(?<name>[^<>]{1,12}?) ?-</col>[ \\u00A0]*<col=[0-9a-f]+>)[^<]+");
	/** The whole team's kits and dust: "Twisted Kit recipients: Name, Name". */
	private static final Pattern RECIPIENTS = Pattern.compile("[^<>:]+(?= recipients:)");
	private static final Pattern RECIPIENT_NAMES = Pattern.compile(".* recipients: *(?<names>.+)");
	/** RuneLite's own colours, filled in only for lines it formats. */
	private static final Pattern NAMED_COLOURS = Pattern.compile("<col[A-Z]+>");

	private final Client client;
	private final PluginManager pluginManager;

	/** What chat may name: everything on the raid's collection log page. Null until the log is loaded. */
	private Pattern items;
	/** Message id to what is drawn instead; empty leaves the line out. */
	private final Map<Integer, String> hidden = new HashMap<>();
	/** The same by what the line says: after a relog, Chat History puts old lines back under new ids without an event. */
	private final Map<String, String> hiddenText = new HashMap<>();
	/** Everyone seen in this raid or named by it, standardized: their clan lines count, also when they are far away now. */
	private final Set<String> team = new HashSet<>();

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
			final String drawn = NAMED_COLOURS.matcher(instead).replaceAll("");
			hidden.put(id, drawn);
			hiddenText.put(plain(message), drawn);
			if (type == ChatMessageType.FRIENDSCHATNOTIFICATION)
			{
				team.addAll(winners(message, items));
			}
		}
	}

	/** A player is in this raid. */
	void onTeammate(String name)
	{
		if (name != null)
		{
			team.add(Text.standardize(name));
		}
	}

	/** The raid is over for this player: the next one has another team. */
	void forgetTeam()
	{
		team.clear();
	}

	/** Logged out or hopped: the chatbox starts over, so ids may mean other lines. What is hidden stays hidden by its text. */
	void forgetIds()
	{
		hidden.clear();
	}

	private static String plain(String message)
	{
		final String plain = Text.removeTags(message).replace('\u00A0', ' ').trim();
		// Group ironman lines have this in front while they are drawn.
		return plain.startsWith("|") ? plain.substring(1).trim() : plain;
	}

	/** The names in the raid's own loot lines, standardized. */
	static Set<String> winners(String message, Pattern items)
	{
		final Set<String> names = new HashSet<>();
		final Pattern loot = Pattern.compile("(?<name>.+?) ?" + DASH + "(?:" + items.pattern() + ")");
		for (String line : message.split("<br>"))
		{
			final Matcher known = loot.matcher(line);
			final Matcher unknown = LOOT.matcher(line);
			final Matcher several = RECIPIENT_NAMES.matcher(plain(line));
			if (known.lookingAt())
			{
				names.add(Text.standardize(known.group("name")));
			}
			else if (unknown.lookingAt())
			{
				names.add(Text.standardize(unknown.group("name")));
			}
			else if (several.matches())
			{
				for (String name : several.group("names").split(","))
				{
					names.add(Text.standardize(name.trim()));
				}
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
		final String plain = plain(message);
		switch (type)
		{
			case PUBLICCHAT:
			case MODCHAT:
			case PRIVATECHAT:
			case PRIVATECHATOUT:
			case MODPRIVATECHAT:
			case FRIENDSCHAT:
			case CLAN_CHAT:
			case CLAN_GUEST_CHAT:
			case CLAN_GIM_CHAT:
			case AUTOTYPER:
			case MODAUTOTYPER:
				// What players type.
				return null;
			case ITEM_EXAMINE:
			case NPC_EXAMINE:
			case OBJECT_EXAMINE:
				// Something the player asked for.
				return null;
			case FRIENDSCHATNOTIFICATION:
				// "Name - Twisted bow", one line or several.
				final String known = RECIPIENTS.matcher(Pattern.compile("(" + DASH + ")(?:" + items.pattern() + ")")
					.matcher(message).replaceAll("$1" + UNKNOWN)).replaceAll(UNKNOWN);
				final String covered = known.equals(message) ? LOOT.matcher(message).replaceFirst("$1" + UNKNOWN) : known;
				return covered.equals(message) ? cutAtItem(message, items) : covered;
			case CLAN_MESSAGE:
			case CLAN_GIM_MESSAGE:
			case CLAN_GUEST_MESSAGE:
				final Matcher clan = CLAN.matcher(plain);
				if (!clan.matches() || !inParty.test(clan.group("name")))
				{
					return null;
				}
				final String cut = cutAtItem(message, items);
				if (clan.group("what").startsWith("received") && !plain.contains(" received a new collection log item: ")
					&& (cut != null || plain.contains(SPECIAL_LOOT)))
				{
					return cut != null ? cut : message.substring(0, message.indexOf(": ") + 2) + UNKNOWN;
				}
				// A new slot, a pet, or ordinary loot: that one got nothing better.
				return "";
			default:
				return OWN.matcher(plain).find() ? "" : cutAtItem(message, items);
		}
	}

	/** The line up to the item it names; what follows, like its value, gives it away too. Null if it names none. */
	private static String cutAtItem(String message, Pattern items)
	{
		final Matcher item = items.matcher(message);
		return item.find() ? message.substring(0, item.start()) + UNKNOWN : null;
	}

	private boolean inParty(String name)
	{
		final String wanted = Text.standardize(name);
		if (team.contains(wanted))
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
		return !hiddenText.isEmpty();
	}

	/** The chatbox is about to draw a line (RuneLite's "chatFilterCheck" callback). */
	void onDraw()
	{
		final int[] ints = client.getIntStack();
		final int size = client.getIntStackSize();
		final int line = client.getObjectStackSize() - 1;
		String instead = hidden.get(ints[size - 1]);
		if (instead == null)
		{
			instead = hiddenText.get(plain((String) client.getObjectStack()[line]));
			if (instead == null)
			{
				return;
			}
			hidden.put(ints[size - 1], instead);
		}
		if (instead.isEmpty())
		{
			ints[size - 3] = 0;
		}
		else
		{
			putBack(line, instead);
		}
	}

	/**
	 * RuneLite has coloured the line (its "chatMessageBuilding" callback). If a plugin highlighted something in it, like
	 * Chat Notifications does with the player's own name, that text was taken instead of ours: cover it again.
	 */
	void onColoured()
	{
		final String instead = hidden.get(client.getIntStack()[client.getIntStackSize() - 1]);
		if (instead != null && !instead.isEmpty())
		{
			putBack(client.getObjectStackSize() - 2, instead);
		}
	}

	/** Puts the covered text where the chatbox takes the line from, unless it is there already, in whatever colours. */
	private void putBack(int at, String instead)
	{
		final Object[] objects = client.getObjectStack();
		final String drawn = (String) objects[at];
		// Group ironman lines have this in front while they are drawn; RuneLite cuts off the first character of them.
		final String covered = drawn.startsWith("|") && !instead.startsWith("|") ? "|" + instead : instead;
		if (!Text.removeTags(drawn).equals(Text.removeTags(covered)))
		{
			objects[at] = covered;
		}
	}

	void reveal()
	{
		if (isHiding())
		{
			hidden.clear();
			hiddenText.clear();
			client.refreshChat();
		}
	}
}
