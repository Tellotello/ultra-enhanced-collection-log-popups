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
	 * Raid chests list their uniques as a share of the unique (purple) roll; the chance of a purple depends on points,
	 * raid level and team size, so {@link RaidRates} turns the share into a per-raid estimate.
	 */
	private static final Pattern CONDITIONAL = Pattern.compile(
		"^(ancient chest|monumental chest|chest \\(tombs of amascut\\)|chest \\(theatre of blood\\)|tombs of amascut|theatre of blood|chambers of xeric).*");

	@Value
	public static class Rate
	{
		String source;
		double chance;

		/** A raid chest rate: the share of uniques (purples), not a per-raid chance. */
		public boolean isConditional()
		{
			return CONDITIONAL.matcher(norm(source)).matches();
		}
	}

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
					rates.add(new Rate(a.get(0).getAsString(), a.get(1).getAsDouble()));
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
			// Only raid chest shares: prefer normal mode (the variant without a mode, or "#Normal").
			Rate pick = null;
			for (Rate r : all)
			{
				if (pick == null || !r.getSource().contains("#") || r.getSource().toLowerCase(Locale.ROOT).contains("#normal"))
				{
					pick = r;
				}
			}
			return pick;
		}
		// The last thing killed is the strongest hint: "Callisto" picks Callisto out of Callisto and Artio.
		final Rate byKill = best(rates, killedNpc);
		if (byKill != null)
		{
			return byKill;
		}
		final Rate byPage = best(rates, page);
		if (byPage != null)
		{
			return byPage;
		}
		return rates.size() == 1 ? rates.get(0) : null;
	}

	/** The likeliest rate whose source matches {@code name} (equal, or either containing the other). */
	private static Rate best(List<Rate> rates, String name)
	{
		if (name == null || name.isEmpty())
		{
			return null;
		}
		final String n = norm(name);
		Rate best = null;
		for (Rate r : rates)
		{
			final String s = norm(r.getSource().replaceAll("#.*", ""));
			if (s.equals(n) || s.contains(n) || n.contains(s))
			{
				if (best == null || r.getChance() > best.getChance())
				{
					best = r;
				}
			}
		}
		return best;
	}

	static String norm(String s)
	{
		return s == null ? "" : s.toLowerCase(Locale.ROOT).replace(' ', ' ').trim();
	}
}
