package com.clogpopupultra.data;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.Value;

/**
 * Kill counts from the game's chat lines ("Your Zulrah kill count is: 1,234."), and per-session tallies built from
 * them. Pure Java: the plugin feeds it chat text and the time, so it is unit tested without a client.
 */
@javax.inject.Singleton
public class KillCounts
{
	private static final Pattern KC = Pattern.compile(
		"Your (?:completed |subdued )?(?<name>.+?) (?:kill|harvest|completion|success|lap|chest|opened)? ?count is: ?(?<n>[0-9,]+)",
		Pattern.CASE_INSENSITIVE);
	private static final Pattern CLUE = Pattern.compile(
		"You have completed (?<n>[0-9,]+) (?<tier>beginner|easy|medium|hard|elite|master) Treasure Trails?",
		Pattern.CASE_INSENSITIVE);
	private static final Pattern SALVAGE = Pattern.compile("You sort through the\\s+(?<tier>\\S+)\\s+salvage", Pattern.CASE_INSENSITIVE);
	private static final Pattern BARROWS = Pattern.compile("Your Barrows chest count is: ?(?<n>[0-9,]+)", Pattern.CASE_INSENSITIVE);
	private static final String RAID_LABEL = " completions";
	private static final Pattern TAGS = Pattern.compile("<[^>]*>");
	// "Delve level: 5 duration: 1:23", or "Delve level: 8+ (12) duration: ..." past delve 8.
	private static final Pattern DELVE = Pattern.compile("Delve level: (?:(?<n>\\d+)|8\\+ \\((?<deep>\\d+)\\)) duration");
	/**
	 * How long a count for the item's own page stays tied to its drops. Chest rewards (Colosseum, raids, Barrows) are
	 * claimed a while after the kill that counted.
	 */
	public static final long PAGE_MAX_AGE = 15 * 60_000;

	// "Congratulations - your raid is complete!Team size: 24+ players Duration: 1:16:04.80", "Theatre of Blood total
	// completion time: 20:19.20", "Tombs of Amascut: Expert Mode total completion time: 31:05".
	private static final Pattern RAID_TIME = Pattern.compile(
		"(?:your raid is complete!.*?Duration|completion time): ?(?:(?<h>\\d+):)?(?<m>\\d+):(?<s>\\d+)", Pattern.CASE_INSENSITIVE);
	/** A raid's time and its count arrive together, in either order. */
	private static final long RAID_TIME_GAP = 30_000;

	/** Chat names that differ from the log page name. */
	private static final Map<String, String> ALIASES = new HashMap<>();

	static
	{
		ALIASES.put("dagannoth rex", "dagannoth kings");
		ALIASES.put("dagannoth prime", "dagannoth kings");
		ALIASES.put("dagannoth supreme", "dagannoth kings");
		ALIASES.put("callisto", "callisto and artio");
		ALIASES.put("artio", "callisto and artio");
		ALIASES.put("venenatis", "venenatis and spindel");
		ALIASES.put("spindel", "venenatis and spindel");
		ALIASES.put("vet'ion", "vet'ion and calvar'ion");
		ALIASES.put("calvar'ion", "vet'ion and calvar'ion");
		ALIASES.put("barrows", "barrows chests");
		ALIASES.put("tztok-jad", "the fight caves");
		ALIASES.put("tzkal-zuk", "the inferno");
		ALIASES.put("lunar chest", "moons of peril");
		ALIASES.put("theatre of blood", "theatre of blood");
		ALIASES.put("tombs of amascut", "tombs of amascut");
		ALIASES.put("royal titans", "royal titans");
		// The Colosseum's count is Sol Heredit's; the loot comes from its chest, after the kill.
		ALIASES.put("sol heredit", "fortis colosseum");
	}

	@Value
	public static class Count
	{
		/** As the chat line says it, e.g. "Zulrah" or "Hard clues". */
		String name;
		/** The log page name it maps to, lower case. */
		String page;
		int count;
		long millis;
		String label;
	}

	@Value
	public static class Session
	{
		int firstCount;
		/** When the first of them ended, or began if {@link #startKnown}. */
		long firstMillis;
		/** The first one is a raid that told how long it took. */
		boolean startKnown;
	}

	private Count last;
	private final Map<String, Count> latestByPage = new HashMap<>();
	private final Map<String, Session> sessions = new HashMap<>();
	/** Monsters the player got loot from this session (Slayer monsters have no kill count line), by lower-case name. */
	private final Map<String, Loot> lootKills = new HashMap<>();
	private Loot lastLoot;
	private int delveLevel = -1;
	private long delveMillis;
	private long raidTime;
	private long raidTimeMillis;

	/** Kills of one monster this session, counted from its loot; or salvage just sorted, which is no kill (0). */
	@Value
	public static class Loot
	{
		String name;
		int kills;
		long firstMillis;
		long lastMillis;
	}

	/** One kill's loot from a monster. */
	public void onLoot(String npcName, long now)
	{
		if (npcName == null || npcName.isEmpty())
		{
			return;
		}
		final Loot prev = lootKills.get(npcName.toLowerCase(Locale.ROOT));
		lastLoot = new Loot(npcName, prev == null ? 1 : prev.getKills() + 1, prev == null ? now : prev.getFirstMillis(), now);
		lootKills.put(npcName.toLowerCase(Locale.ROOT), lastLoot);
	}

	/** The monster whose loot came last, if within {@code maxAgeMillis}; else null. */
	public Loot lastLoot(long now, long maxAgeMillis)
	{
		return lastLoot != null && now - lastLoot.getLastMillis() <= maxAgeMillis ? lastLoot : null;
	}

	/** Feeds one chat line; returns the count it carried, or null. */
	public Count onChat(String message, long now)
	{
		if (message.contains("raid is complete") || message.contains("completion time"))
		{
			onRaidTime(TAGS.matcher(message).replaceAll(""), now);
			return null;
		}
		if (message.contains("Delve level"))
		{
			final Matcher d = DELVE.matcher(TAGS.matcher(message).replaceAll(""));
			if (d.find())
			{
				delveLevel = Integer.parseInt(d.group("n") != null ? d.group("n") : d.group("deep"));
				delveMillis = now;
			}
			return null;
		}
		if (message.contains("sort through the"))
		{
			final Matcher s = SALVAGE.matcher(TAGS.matcher(message).replaceAll(""));
			if (s.find())
			{
				final String tier = s.group("tier").toLowerCase(Locale.ROOT);
				lastLoot = new Loot(tier.substring(0, 1).toUpperCase(Locale.ROOT) + tier.substring(1) + " salvage", 0, now, now);
			}
			return null;
		}
		// Every game message comes through here; skip the regexes for the vast majority that can't be a count.
		if (message.indexOf("count") < 0 && message.indexOf("Treasure Trail") < 0)
		{
			return null;
		}
		final String m = TAGS.matcher(message).replaceAll("");
		Matcher x = BARROWS.matcher(m);
		Count c = null;
		if (x.find())
		{
			c = new Count("Barrows", "barrows chests", num(x.group("n")), now, "Barrows chests");
		}
		else if ((x = CLUE.matcher(m)).find())
		{
			final String tier = x.group("tier").toLowerCase(Locale.ROOT);
			final String cap = tier.substring(0, 1).toUpperCase(Locale.ROOT) + tier.substring(1);
			c = new Count(cap + " clues", tier + " treasure trails", num(x.group("n")), now, cap + " clues");
		}
		else if ((x = KC.matcher(m)).find())
		{
			String name = x.group("name").trim();
			if (name.toLowerCase(Locale.ROOT).startsWith("the "))
			{
				name = name.substring(4);
			}
			final String lower = name.toLowerCase(Locale.ROOT);
			final String page = ALIASES.getOrDefault(lower, lower);
			final boolean raid = m.toLowerCase(Locale.ROOT).contains("completed");
			c = new Count(name, page, num(x.group("n")), now, name + (raid ? RAID_LABEL : " kills"));
		}
		if (c == null)
		{
			return null;
		}
		last = c;
		latestByPage.put(c.getPage(), c);
		final boolean timed = isRaid(c) && raidTime > 0 && now - raidTimeMillis <= RAID_TIME_GAP;
		sessions.putIfAbsent(c.getPage(), new Session(c.getCount(), timed ? now - raidTime : now, timed));
		return c;
	}

	/** A raid's own time line: the trip began when the first raid did, not when it ended. */
	private void onRaidTime(String message, long now)
	{
		final Matcher t = RAID_TIME.matcher(message);
		if (!t.find())
		{
			return;
		}
		final long hours = t.group("h") == null ? 0 : Long.parseLong(t.group("h"));
		final long took = 1000 * (Long.parseLong(t.group("s")) + 60 * (Long.parseLong(t.group("m")) + 60 * hours));
		// Theatre of Blood and Tombs of Amascut give the time in the fights as well as the total.
		raidTime = now - raidTimeMillis <= RAID_TIME_GAP ? Math.max(raidTime, took) : took;
		raidTimeMillis = now;
		final Session s = last == null || !isRaid(last) || now - last.getMillis() > RAID_TIME_GAP ? null : sessions.get(last.getPage());
		if (s != null && s.getFirstCount() == last.getCount())
		{
			sessions.put(last.getPage(), new Session(s.getFirstCount(), last.getMillis() - raidTime, true));
		}
	}

	/** The game says "Your completed X count" for raids only. */
	private static boolean isRaid(Count c)
	{
		return c.getLabel().endsWith(RAID_LABEL);
	}

	/**
	 * The deepest Doom of Mokhaiotl delve level the current run cleared, or -1 if none was seen in the last
	 * {@code maxAgeMillis}. Each level's line replaces the last; a new run starts again from delve 1.
	 */
	public int deepestDelve(long now, long maxAgeMillis)
	{
		return delveLevel > 0 && now - delveMillis <= maxAgeMillis ? delveLevel : -1;
	}

	/** Forget everything (logout or account switch). */
	public void reset()
	{
		raidTime = 0;
		raidTimeMillis = 0;
		last = null;
		latestByPage.clear();
		sessions.clear();
		lootKills.clear();
		lastLoot = null;
		delveLevel = -1;
	}

	public Count getLast()
	{
		return last;
	}

	/**
	 * The latest count for a log page: one for that page within {@link #PAGE_MAX_AGE}, else the last count seen, within
	 * {@code maxAgeMillis}, if its name matches the page loosely.
	 */
	public Count forPage(String pageName, long now, long maxAgeMillis)
	{
		if (pageName == null)
		{
			return null;
		}
		final String p = pageName.toLowerCase(Locale.ROOT);
		final Count c = latestByPage.get(p);
		if (c != null && now - c.getMillis() <= PAGE_MAX_AGE)
		{
			return c;
		}
		// "The Nightmare" also takes "Phosani's Nightmare", and "The Gauntlet" "Corrupted Gauntlet".
		final String base = withoutThe(p);
		if (last != null && (p.contains(last.getPage()) || last.getPage().contains(p) || last.getPage().contains(base))
			&& now - last.getMillis() <= maxAgeMillis)
		{
			return last;
		}
		return null;
	}

	/**
	 * Where to remember the kill count of a page's last new slot. A harder version that shares the page but counts on
	 * its own (Phosani's Nightmare on The Nightmare, Challenge Mode on Chambers of Xeric) keeps its own, so one count
	 * is never taken from the other.
	 */
	public static String slotKey(String pageName, Count kc)
	{
		if (pageName == null || kc == null)
		{
			return pageName;
		}
		final String p = pageName.toLowerCase(Locale.ROOT);
		final String base = withoutThe(p);
		final String c = kc.getPage();
		return !c.equals(p) && !c.equals(base) && c.contains(base) ? pageName + " (" + kc.getName() + ")" : pageName;
	}

	private static String withoutThe(String lower)
	{
		return lower.startsWith("the ") ? lower.substring(4) : lower;
	}

	/** Kills this session for the page's source, counting the first one seen; null if none seen. */
	public Session session(String page)
	{
		return page == null ? null : sessions.get(page.toLowerCase(Locale.ROOT));
	}

	private static int num(String s)
	{
		try
		{
			return Integer.parseInt(s.replace(",", ""));
		}
		catch (NumberFormatException e)
		{
			return -1;
		}
	}
}
