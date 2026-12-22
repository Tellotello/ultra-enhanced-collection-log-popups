package com.clogpopupultra.data;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import lombok.AllArgsConstructor;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;

/**
 * Per-kill drop chances for collection log items, bundled as {@code drop-rates.json} (generated from the OSRS Wiki's
 * drop tables). Lookups pick the source that matches the item's log page or the last kill count seen.
 */
@Slf4j
public class DropRates
{
	/**
	 * Raid chests list their uniques (purples) as a share of the unique roll; the chance of a purple depends on points,
	 * raid level and team size, so {@link RaidRates} turns the share into a per-raid estimate. Their other rewards
	 * (ornament kits, dust, jewels, pets other than Olmlet) are plain chances per completion.
	 */
	private static final Pattern RAID = Pattern.compile(
		"^(ancient chest|monumental chest|chest \\(tombs of amascut\\)|chest \\(theatre of blood\\)|tombs of amascut|theatre of blood|chambers of xeric).*");

	@Value
	@AllArgsConstructor
	public static class Rate
	{
		String source;
		double chance;
		/** For a reward that rolls once per wave: the last wave whose roll is combined into {@link #chance}, else 0. */
		int waves;

		public Rate(String source, double chance)
		{
			this(source, chance, 0);
		}

		/** A raid chest rate: the share of uniques (purples), not a per-raid chance. */
		public boolean isConditional()
		{
			// The wiki lists purples per mode ("#Normal Mode"); the few without modes are marked so at load.
			return isRaid() && source.indexOf('#') >= 0;
		}

		/**
		 * What one roll is for a reward that rolls several times per counted game: a Tempoross reward permit, a
		 * Wintertodt reward cart roll, a Guardians of the Rift search. Null when one count is one roll.
		 */
		public String rollUnit()
		{
			switch (norm(source.replaceAll("#.*", "")))
			{
				case "reward pool":
					return "permit";
				case "reward cart":
					return "roll";
				case "rewards guardian":
					return "search";
				default:
					return null;
			}
		}

		/** What one roll is at sea and in the Prison of Raeun, where nothing is killed for it; null for the rest. */
		public String seaUnit()
		{
			final String s = norm(source.replaceAll("#.*", ""));
			if (s.endsWith(" salvage"))
			{
				return "salvage";
			}
			if (s.endsWith(" shoal"))
			{
				return "catch";
			}
			switch (s)
			{
				case "port tasks":
					return "port task";
				case "the tempor tantrum":
				case "the jubbly jive":
				case "the gwenith glide":
					return "trial";
				case "chest (prison of r\u00e6un)":
				case "chest (ghostly sail fabric)":
					return "chest";
				default:
					return null;
			}
		}

		/** From a raid's reward chest. */
		public boolean isRaid()
		{
			return RAID.matcher(norm(source)).matches();
		}
	}

	/** A wiki variant per wave, e.g. "Rewards Chest (Fortis Colosseum)#Wave 7". */
	/** Raid purples the wiki lists without a mode: Tombs of Amascut's, and Olmlet (rolled with a Chambers purple). */
	private static final java.util.Set<String> UNMODED_SHARES = new java.util.HashSet<>(java.util.Arrays.asList(
		"osmumten's fang", "lightbearer", "elidinis' ward", "masori mask", "masori body", "masori chaps",
		"tumeken's shadow (uncharged)", "olmlet"));

	private static final Pattern WAVE = Pattern.compile("(?i)^(.+)#wave (\\d+)$");

	private final Map<String, List<Rate>> byName;

	public DropRates(Map<String, List<Rate>> byName)
	{
		this.byName = byName;
	}

	public static DropRates load(Gson gson)
	{
		try (InputStream in = DropRates.class.getResourceAsStream("/com/clogpopupultra/drop-rates.json"))
		{
			if (in == null)
			{
				return new DropRates(Collections.emptyMap());
			}
			final JsonObject root = gson.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), JsonObject.class);
			final JsonObject items = root.getAsJsonObject("items");
			final Map<String, List<Rate>> map = new HashMap<>();
			for (Map.Entry<String, JsonElement> e : items.entrySet())
			{
				final List<Rate> rates = new ArrayList<>();
				for (JsonElement pair : e.getValue().getAsJsonArray())
				{
					final JsonArray a = pair.getAsJsonArray();
					final String source = a.get(0).getAsString();
					// The wiki groups different Yama contracts under one label. The kill count cannot tell which reward
					// was selected, so use the normal Yama rates instead of treating the contract rewards as per-kill.
					if ("Yama#Contract".equalsIgnoreCase(source))
					{
						continue;
					}
					final boolean share = UNMODED_SHARES.contains(e.getKey()) && source.indexOf('#') < 0;
					rates.add(new Rate(share ? source + "#Unique" : source, a.get(1).getAsDouble()));
				}
				map.put(e.getKey(), rates);
			}
			return new DropRates(map);
		}
		catch (Exception e)
		{
			log.warn("Could not load drop rates", e);
			return new DropRates(Collections.emptyMap());
		}
	}

	public int size()
	{
		return byName.size();
	}

	/**
	 * The best rate for an item.
	 *
	 * @param itemName the item's name
	 * @param page     its collection log page, e.g. "Callisto and Artio"; may be null
	 * @param killedNpc the source of the last kill count message, e.g. "Callisto"; may be null
	 * @return the rate (a raid chest share if that is all there is), or null if none, or several that can't be told apart
	 */
	public Rate find(String itemName, String page, String killedNpc)
	{
		final List<Rate> all = byName.get(norm(itemName));
		if (all == null || all.isEmpty())
		{
			return null;
		}
		final List<Rate> rates = new ArrayList<>();
		for (Rate r : all)
		{
			if (!r.isConditional())
			{
				rates.add(r);
			}
		}
		if (rates.isEmpty())
		{
			// Only raid chest shares: the Challenge Mode ones for that count, else normal mode (without a mode, or "#Normal").
			final boolean challenge = norm(killedNpc).contains("challenge mode");
			Rate pick = null;
			for (Rate r : all)
			{
				if (challenge && norm(r.getSource()).endsWith("#challenge mode"))
				{
					return r;
				}
				if (pick == null || !r.getSource().contains("#") || r.getSource().toLowerCase(Locale.ROOT).contains("#normal"))
				{
					pick = r;
				}
			}
			return pick;
		}
		// Clue pages ("Hard Treasure Trails (Rare)") and clue counts ("Hard clues") pick that tier's casket.
		final String tier = clueTier(page) != null ? clueTier(page) : clueTier(killedNpc);
		if (tier != null)
		{
			for (Rate r : rates)
			{
				if (norm(r.getSource()).startsWith("reward casket (" + tier + ")"))
				{
					return byVariant(r, rates, killedNpc);
				}
			}
		}
		// The last thing killed is the strongest hint: "Callisto" picks Callisto out of Callisto and Artio.
		final Rate byKill = best(rates, killedNpc);
		if (byKill != null)
		{
			return byWaves(byVariant(byKill, rates, killedNpc), rates);
		}
		final Rate byPage = best(rates, page);
		if (byPage != null)
		{
			return byWaves(byVariant(byPage, rates, killedNpc), rates);
		}
		return rates.size() == 1 ? byWaves(rates.get(0), rates) : null;
	}

	/** Names the wiki gives the usual version of a source it splits into variants. */
	private static final java.util.Set<String> USUAL_VARIANTS = new java.util.HashSet<>(
		java.util.Arrays.asList("regular", "normal", "standard"));

	/**
	 * A source the wiki splits into variants ("Reward Chest (The Gauntlet)#Corrupted" and "#Regular"): the variant the
	 * kill count names ("Corrupted Gauntlet"), else the usual one ("Gauntlet", or a medium casket that is not
	 * Entrana's). Variants with no usual one (per wave, per room) are left as picked.
	 */
	static Rate byVariant(Rate picked, List<Rate> rates, String killedNpc)
	{
		final int hash = picked.getSource().indexOf('#');
		if (hash < 0)
		{
			return picked;
		}
		final String base = norm(picked.getSource().substring(0, hash));
		final String kill = norm(killedNpc);
		Rate usual = null;
		for (Rate r : rates)
		{
			final String s = norm(r.getSource());
			final int h = s.indexOf('#');
			if (h < 0 || !s.substring(0, h).equals(base))
			{
				continue;
			}
			final String variant = s.substring(h + 1);
			if (!kill.isEmpty() && kill.contains(variant))
			{
				return r;
			}
			if (USUAL_VARIANTS.contains(variant))
			{
				usual = r;
			}
		}
		return usual != null ? usual : picked;
	}

	/**
	 * The lowest and highest per-kill chance over the item's sources, for an item that several monsters drop at different
	 * rates (Slayer drops) when the one killed is not known; null if it has fewer than two plain rates.
	 */
	public double[] range(String itemName)
	{
		final List<Rate> all = byName.get(norm(itemName));
		if (all == null)
		{
			return null;
		}
		double lo = Double.MAX_VALUE;
		double hi = 0;
		int n = 0;
		for (Rate r : all)
		{
			if (!r.isConditional() && !WAVE.matcher(r.getSource()).matches() && r.getChance() > 0)
			{
				lo = Math.min(lo, r.getChance());
				hi = Math.max(hi, r.getChance());
				n++;
			}
		}
		return n < 2 ? null : new double[]{lo, hi};
	}

	/**
	 * A reward that rolls after every wave (the Fortis Colosseum chest) lists one rate per wave. The rolls add up over a
	 * run, so the chance is that of at least one hit across all of them: a full run, since the wave a run ended on is
	 * not known.
	 */
	static Rate byWaves(Rate picked, List<Rate> rates)
	{
		final java.util.regex.Matcher pm = WAVE.matcher(picked.getSource());
		if (!pm.matches())
		{
			return picked;
		}
		final String base = pm.group(1);
		double miss = 1;
		int last = 0;
		for (Rate r : rates)
		{
			final java.util.regex.Matcher m = WAVE.matcher(r.getSource());
			if (m.matches() && m.group(1).equalsIgnoreCase(base))
			{
				miss *= 1 - Math.min(1, r.getChance());
				last = Math.max(last, Integer.parseInt(m.group(2)));
			}
		}
		return new Rate(base, 1 - miss, last);
	}

	/**
	 * The likeliest rate whose source matches {@code name} (equal, or either containing the other). An exact name wins,
	 * so "Turoth" is not read as "Spiked Turoth", and "Nightmare" is "The Nightmare", not "Phosani's Nightmare".
	 */
	private static Rate best(List<Rate> rates, String name)
	{
		if (name == null || name.isEmpty())
		{
			return null;
		}
		final String n = withoutThe(norm(name));
		Rate best = null;
		boolean exact = false;
		for (Rate r : rates)
		{
			final String s = withoutThe(norm(r.getSource().replaceAll("#.*", "")));
			if (s.equals(n) || !exact && (s.contains(n) || n.contains(s)))
			{
				if (best == null || s.equals(n) && !exact || r.getChance() > best.getChance())
				{
					best = r;
				}
				exact |= s.equals(n);
			}
		}
		return best;
	}

	private static final Pattern CLUE_TIER = Pattern.compile("\\b(beginner|easy|medium|hard|elite|master)\\b.*(treasure trail|clue)");

	/** "hard" for "Hard Treasure Trails (Rare)" or "Hard clues"; null otherwise. */
	static String clueTier(String s)
	{
		if (s == null)
		{
			return null;
		}
		final java.util.regex.Matcher m = CLUE_TIER.matcher(norm(s));
		return m.find() ? m.group(1) : null;
	}

	/** A readable source: "Reward casket (hard)" becomes "Hard casket"; wiki variants after "#" are dropped. */
	public static String displaySource(String source)
	{
		if (source == null)
		{
			return null;
		}
		final String s = source.replaceAll("#.*", "").trim();
		final java.util.regex.Matcher m = Pattern.compile("(?i)reward casket \\((\\w+)\\)").matcher(s);
		if (m.matches())
		{
			return m.group(1).substring(0, 1).toUpperCase(Locale.ROOT) + m.group(1).substring(1) + " casket";
		}
		// "Rewards Chest (Fortis Colosseum)" is just "Fortis Colosseum".
		final java.util.regex.Matcher chest = Pattern.compile("(?i)rewards? chest \\((.+)\\)").matcher(s);
		if (chest.matches())
		{
			return chest.group(1);
		}
		return s;
	}

	/** Kill count lines drop the "The" of a monster's name: "Nightmare" for "The Nightmare". */
	private static String withoutThe(String lower)
	{
		return lower.startsWith("the ") ? lower.substring(4) : lower;
	}

	static String norm(String s)
	{
		return s == null ? "" : s.toLowerCase(Locale.ROOT).replace(' ', ' ').trim();
	}
}
