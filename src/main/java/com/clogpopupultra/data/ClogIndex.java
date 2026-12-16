package com.clogpopupultra.data;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.IntFunction;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.StructComposition;

/**
 * The whole collection log read from the game cache: tabs, pages and the items on each page. Nothing is bundled, so
 * new content shows up the day it ships. Built once on the client thread.
 * <p>
 * Structure (as used by WikiSync and others): enum 2102 lists the tab structs; a tab struct's param 682 is its name
 * and 683 an enum of page structs; a page struct's param 689 is its name and 690 an enum of item ids.
 */
@Slf4j
public class ClogIndex
{
	static final int TABS_ENUM = 2102;
	static final int PARAM_TAB_NAME = 682;
	static final int PARAM_TAB_PAGES = 683;
	static final int PARAM_PAGE_NAME = 689;
	static final int PARAM_PAGE_ITEMS = 690;
	static final String PETS_PAGE = "all pets";

	@Value
	public static class Page
	{
		int structId;
		String tab;
		String name;
		List<Integer> items;
	}

	private final List<Page> pages;
	private final Map<Integer, List<Page>> pagesByItem = new HashMap<>();
	private final Map<String, Set<Integer>> itemsByTab = new HashMap<>();
	private final Map<String, List<Integer>> idsByName = new HashMap<>();
	// The log keeps one form of an item ("Pharaoh's sceptre (uncharged)") while the chat names the one received ("Pharaoh's
	// sceptre"): log items by the names of their other forms, and by their own name without a trailing "(...)".
	private final Map<String, List<Integer>> idsByVariant = new HashMap<>();
	private final Map<String, List<Integer>> idsByBase = new HashMap<>();
	private final Map<Integer, String> nameById = new HashMap<>();

	public ClogIndex(List<Page> pages, IntFunction<String> itemName)
	{
		this(pages, itemName, id -> Collections.emptyList());
	}

	/**
	 * @param variants an item's other forms (charged, uncharged, ornamented...), e.g. from RuneLite's item variation map
	 */
	public ClogIndex(List<Page> pages, IntFunction<String> itemName, IntFunction<Collection<Integer>> variants)
	{
		this.pages = Collections.unmodifiableList(pages);
		for (Page p : pages)
		{
			itemsByTab.computeIfAbsent(norm(p.getTab()), k -> new HashSet<>()).addAll(p.getItems());
			for (int id : p.getItems())
			{
				pagesByItem.computeIfAbsent(id, k -> new ArrayList<>()).add(p);
				if (!nameById.containsKey(id))
				{
					final String name = itemName.apply(id);
					if (name != null)
					{
						nameById.put(id, name);
						idsByName.computeIfAbsent(norm(name), k -> new ArrayList<>()).add(id);
						final String base = base(name);
						if (!base.equals(norm(name)))
						{
							idsByBase.computeIfAbsent(base, k -> new ArrayList<>()).add(id);
						}
						for (int v : variants.apply(id))
						{
							final String vn = v == id ? null : itemName.apply(v);
							if (vn != null && !norm(vn).equals(norm(name)))
							{
								final List<Integer> ids = idsByVariant.computeIfAbsent(norm(vn), k -> new ArrayList<>());
								if (!ids.contains(id))
								{
									ids.add(id);
								}
							}
						}
					}
				}
			}
		}
	}

	/** Reads the index from the cache. Must run on the client thread. */
	public static ClogIndex load(Client client, IntFunction<String> itemName, IntFunction<Collection<Integer>> variants)
	{
		final List<Page> pages = new ArrayList<>();
		final EnumComposition tabs = client.getEnum(TABS_ENUM);
		for (int tabStructId : tabs.getIntVals())
		{
			final StructComposition tab = client.getStructComposition(tabStructId);
			final String tabName = tab.getStringValue(PARAM_TAB_NAME);
			for (int pageStructId : client.getEnum(tab.getIntValue(PARAM_TAB_PAGES)).getIntVals())
			{
				final StructComposition page = client.getStructComposition(pageStructId);
				final List<Integer> items = new ArrayList<>();
				for (int id : client.getEnum(page.getIntValue(PARAM_PAGE_ITEMS)).getIntVals())
				{
					items.add(id);
				}
				pages.add(new Page(pageStructId, tabName, page.getStringValue(PARAM_PAGE_NAME), items));
			}
		}
		final ClogIndex index = new ClogIndex(pages, itemName, variants);
		log.debug("Collection log index: {} pages, {} items", pages.size(), index.itemCount());
		return index;
	}

	public List<Page> getPages()
	{
		return pages;
	}

	public int itemCount()
	{
		return pagesByItem.size();
	}

	public boolean contains(int itemId)
	{
		return pagesByItem.containsKey(itemId);
	}

	public List<Page> pagesFor(int itemId)
	{
		return pagesByItem.getOrDefault(itemId, Collections.emptyList());
	}

	/** Every item on a tab, each once (pages of a tab can share items). */
	public Set<Integer> tabItems(String tab)
	{
		return itemsByTab.getOrDefault(norm(tab), Collections.emptySet());
	}

	/** The one page that lists all of these items; null if no page does, or several do. */
	public Page onlyPageWith(Collection<Integer> items)
	{
		Page found = null;
		for (Page p : items.isEmpty() ? Collections.<Page>emptyList() : pagesFor(items.iterator().next()))
		{
			if (p.getItems().containsAll(items))
			{
				if (found != null)
				{
					return null;
				}
				found = p;
			}
		}
		return found;
	}

	public String name(int itemId)
	{
		return nameById.get(itemId);
	}

	/**
	 * Log item ids with this name (case-insensitive), in log order; empty if it isn't a log item. When nothing matches
	 * exactly, the name of another form of a log item matches it, then a name that only differs by a trailing "(...)".
	 */
	public List<Integer> idsForName(String name)
	{
		final List<Integer> exact = idsByName.get(norm(name));
		if (exact != null)
		{
			return exact;
		}
		final List<Integer> variant = idsByVariant.get(norm(name));
		if (variant != null)
		{
			return variant;
		}
		final String base = base(name);
		final List<Integer> byBase = idsByBase.get(base);
		if (byBase != null)
		{
			return byBase;
		}
		return idsByName.getOrDefault(base, Collections.emptyList());
	}

	public boolean isPet(int itemId)
	{
		for (Page p : pagesFor(itemId))
		{
			if (PETS_PAGE.equals(norm(p.getName())))
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * The page an item most likely came from: one whose name matches the last kill count source, else the first that
	 * isn't the pets page.
	 */
	public Page bestPage(int itemId, String lastSource)
	{
		final List<Page> list = pagesFor(itemId);
		if (list.isEmpty())
		{
			return null;
		}
		if (lastSource != null)
		{
			final String s = norm(lastSource);
			for (Page p : list)
			{
				final String n = norm(p.getName());
				if (n.equals(s) || n.contains(s) || s.contains(n))
				{
					return p;
				}
			}
		}
		for (Page p : list)
		{
			if (!PETS_PAGE.equals(norm(p.getName())))
			{
				return p;
			}
		}
		return list.get(0);
	}

	/** Every log item id, in log order, each once. */
	public List<Integer> allItems()
	{
		final Map<Integer, Boolean> seen = new LinkedHashMap<>();
		for (Page p : pages)
		{
			for (int id : p.getItems())
			{
				seen.put(id, Boolean.TRUE);
			}
		}
		return new ArrayList<>(seen.keySet());
	}

	static String norm(String s)
	{
		return s == null ? "" : s.toLowerCase(Locale.ROOT).replace(' ', ' ').trim();
	}

	/** "pharaoh's sceptre" for "Pharaoh's sceptre (uncharged)". */
	static String base(String s)
	{
		return norm(s).replaceAll("\\s*\\([^()]*\\)$", "");
	}
}
