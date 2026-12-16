package com.clogpopupultra.data;

import com.clogpopupultra.ClogPopupUltraConfig;
import java.util.HashSet;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Value;
import net.runelite.client.config.ConfigManager;

/**
 * Small per-account memory, kept in RuneLite's profile config (so it follows the account, and never leaves the
 * machine): which log items the plugin has seen you obtain, your rarest slot, and the kill count of your last slot per
 * page.
 */
@Singleton
public class ProfileStore
{
	private static final String OBTAINED = "obtained";
	private static final String PAGES_SEEN = "pagesSeen";
	private static final String RAREST = "rarest";
	private static final String LAST_SLOT_KC = "lastSlotKc.";
	private static final String CLOSE_HINTS = "closeHintsShown";

	@Value
	public static class Record
	{
		String name;
		double chance;
		long millis;
	}

	private final ConfigManager configManager;
	private Set<Integer> obtained;
	private Set<Integer> pagesSeen;

	@Inject
	public ProfileStore(ConfigManager configManager)
	{
		this.configManager = configManager;
	}

	/** Drop the cache when the account changes. */
	public void invalidate()
	{
		obtained = null;
		pagesSeen = null;
	}

	public Set<Integer> obtained()
	{
		if (obtained == null)
		{
			obtained = load(OBTAINED);
		}
		return obtained;
	}

	private Set<Integer> load(String key)
	{
		final Set<Integer> out = new HashSet<>();
		final String s = configManager.getRSProfileConfiguration(ClogPopupUltraConfig.GROUP, key);
		if (s != null && !s.isEmpty())
		{
			for (String part : s.split(","))
			{
				try
				{
					out.add(Integer.parseInt(part.trim()));
				}
				catch (NumberFormatException ignored)
				{
					// skip a damaged entry
				}
			}
		}
		return out;
	}

	private void save(String key, Set<Integer> ids)
	{
		final StringBuilder sb = new StringBuilder();
		for (int id : ids)
		{
			if (sb.length() > 0)
			{
				sb.append(',');
			}
			sb.append(id);
		}
		configManager.setRSProfileConfiguration(ClogPopupUltraConfig.GROUP, key, sb.toString());
	}

	/** Records items as obtained; saves only when something new was learned. */
	public boolean addObtained(Iterable<Integer> ids)
	{
		boolean changed = false;
		for (int id : ids)
		{
			changed |= obtained().add(id);
		}
		if (changed)
		{
			save(OBTAINED, obtained);
		}
		return changed;
	}

	/** Pages (by struct id) the player has opened in their log, so everything they have on them is known. */
	public Set<Integer> pagesSeen()
	{
		if (pagesSeen == null)
		{
			pagesSeen = load(PAGES_SEEN);
		}
		return pagesSeen;
	}

	public void addPageSeen(int structId)
	{
		if (pagesSeen().add(structId))
		{
			save(PAGES_SEEN, pagesSeen);
		}
	}

	/** Whether the whole log has been seen once (the log's search view lists every obtained item). */
	public boolean isSynced()
	{
		return "true".equals(configManager.getRSProfileConfiguration(ClogPopupUltraConfig.GROUP, "synced"));
	}

	public void setSynced()
	{
		configManager.setRSProfileConfiguration(ClogPopupUltraConfig.GROUP, "synced", "true");
	}

	public Record rarest()
	{
		final String s = configManager.getRSProfileConfiguration(ClogPopupUltraConfig.GROUP, RAREST);
		if (s == null)
		{
			return null;
		}
		final String[] p = s.split("\\|");
		if (p.length != 3)
		{
			return null;
		}
		try
		{
			final double chance = Double.parseDouble(p[1]);
			// Version 1.0 could save a guaranteed drop as the record; ignore it so the next real drop replaces it.
			return chance > 0 && chance < 1 ? new Record(p[0], chance, Long.parseLong(p[2])) : null;
		}
		catch (NumberFormatException e)
		{
			return null;
		}
	}

	public void setRarest(Record r)
	{
		configManager.setRSProfileConfiguration(ClogPopupUltraConfig.GROUP, RAREST,
			r.getName().replace("|", "") + "|" + r.getChance() + "|" + r.getMillis());
	}

	/** How many popups have shown the "Click to close" hint, on any account. */
	public int closeHintsShown()
	{
		final Integer n = configManager.getConfiguration(ClogPopupUltraConfig.GROUP, CLOSE_HINTS, Integer.class);
		return n == null ? 0 : n;
	}

	public void closeHintShown()
	{
		configManager.setConfiguration(ClogPopupUltraConfig.GROUP, CLOSE_HINTS, closeHintsShown() + 1);
	}

	public int lastSlotKc(String page)
	{
		final String s = configManager.getRSProfileConfiguration(ClogPopupUltraConfig.GROUP, LAST_SLOT_KC + key(page));
		try
		{
			return s == null ? -1 : Integer.parseInt(s);
		}
		catch (NumberFormatException e)
		{
			return -1;
		}
	}

	public void setLastSlotKc(String page, int kc)
	{
		configManager.setRSProfileConfiguration(ClogPopupUltraConfig.GROUP, LAST_SLOT_KC + key(page), Integer.toString(kc));
	}

	private static String key(String page)
	{
		return page.toLowerCase().replaceAll("[^a-z0-9]+", "_");
	}
}
