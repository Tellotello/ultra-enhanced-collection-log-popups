package com.clogpopupultra;

import com.clogpopupultra.data.ClogIndex;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.StructComposition;

/**
 * Developer mode only ("::clogpopup probe"): logs what the cache says about a few log pages, so the index and any page
 * parameters can be checked against the live game. Lines start with "[clog]".
 */
@Slf4j
final class DevProbe
{
	private static final String[] PAGES = {"Zulrah", "Callisto and Artio", "Chambers of Xeric", "Hard Treasure Trails", "All Pets"};

	private DevProbe()
	{
	}

	static void probe(Client client, ClogIndex index)
	{
		log.debug("[clog] index: {} pages, {} items", index.getPages().size(), index.itemCount());
		for (ClogIndex.Page p : index.getPages())
		{
			for (String want : PAGES)
			{
				if (!want.equalsIgnoreCase(p.getName()))
				{
					continue;
				}
				final StringBuilder items = new StringBuilder();
				for (int id : p.getItems())
				{
					items.append(id).append(':').append(index.name(id)).append(", ");
				}
				log.debug("[clog] page '{}' tab '{}' struct {} items [{}]", p.getName(), p.getTab(), p.getStructId(), items);
				final StructComposition s = client.getStructComposition(p.getStructId());
				// Any other params on the page struct (kill count varps, completion varbits...).
				for (int param = 600; param < 3000; param++)
				{
					final int iv = s.getIntValue(param);
					final String sv = s.getStringValue(param);
					if (iv != -1 && iv != 0)
					{
						log.debug("[clog]   param {} int {}", param, iv);
					}
					if (sv != null && !sv.isEmpty() && !"null".equals(sv))
					{
						log.debug("[clog]   param {} str '{}'", param, sv);
					}
				}
			}
		}
	}
}
