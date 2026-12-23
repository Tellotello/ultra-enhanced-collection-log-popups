package com.clogpopupultra;

import com.clogpopupultra.data.ClogIndex;
import com.clogpopupultra.data.DelveRates;
import com.clogpopupultra.data.DropRates;
import com.clogpopupultra.data.KillCounts;
import com.clogpopupultra.data.ProfileStore;
import com.clogpopupultra.data.RaidRates;
import com.clogpopupultra.data.SlotCounter;
import com.clogpopupultra.data.TierRules;
import com.clogpopupultra.model.PopupModel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Setter;
import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.game.ItemManager;
import net.runelite.http.api.item.ItemPrice;

/**
 * Gathers everything a popup shows from the client and the plugin's own memory. Runs on the client thread.
 */
@Singleton
public class PopupFactory
{
	/** A kill count line for a source that only loosely matches the page is not tied to a drop after this long. */
	private static final long KC_MAX_AGE = 60_000;
	/** Loot from a monster is tied to a new slot that arrives within this long (the same tick, normally). */
	private static final long LOOT_MAX_AGE = 10_000;
	// Real popups that say "Click to close" before it is assumed known.
	private static final int CLOSE_HINTS = 3;
	// From the last delve level cleared to the claim of its rewards.
	private static final long DELVE_MAX_AGE = 10 * 60_000;

	private static final String WHOLE_LOG = "log";
	private static final String RAIDS_TAB = "raids";
	private static final String[] COUNTERS = {WHOLE_LOG, "bosses", RAIDS_TAB, "clues", "minigames", "other"};

	private final Client client;
	private final ItemManager itemManager;
	private final ClogPopupUltraConfig config;
	private final KillCounts killCounts;
	private final YamaTeam yamaTeam;
	private final ProfileStore store;

	@Setter
	private ClogIndex index;
	@Setter
	private DropRates rates;

	@Inject
	PopupFactory(Client client, ItemManager itemManager, ClogPopupUltraConfig config, KillCounts killCounts, YamaTeam yamaTeam, ProfileStore store)
	{
		this.client = client;
		this.itemManager = itemManager;
		this.config = config;
		this.killCounts = killCounts;
		this.yamaTeam = yamaTeam;
		this.store = store;
	}

	/** The game's counters: the whole log's, and each tab's by lower-case name. */
	private final Map<String, SlotCounter> counters = new HashMap<>();

	/** Every tick, to tell a slot the game just counted from one it is about to count. */
	void readCounters()
	{
		final long now = System.currentTimeMillis();
		for (String name : COUNTERS)
		{
			final int[] v = gameCount(name);
			counters.computeIfAbsent(name, k -> new SlotCounter()).read(v[0], v[1], now);
		}
	}

	/** Another account, or logged out. */
	void resetCounters()
	{
		counters.clear();
	}

	public ClogIndex getIndex()
	{
		return index;
	}

	/** Log item id for a chat/notification name, or -1. */
	public int resolve(String name)
	{
		if (index == null)
		{
			return -1;
		}
		final List<Integer> ids = index.idsForName(name);
		// All 18 Chompy bird hats have the same name. A player may have earned the earlier ones before installing.
		if (ids.size() > 1 && ids.contains(ItemID.CBHAT18))
		{
			final ItemContainer inventory = client.getItemContainer(InventoryID.INV);
			if (inventory != null)
			{
				final List<Integer> hats = ids.stream()
					.filter(inventory::contains)
					.filter(id -> !store.obtained().contains(id))
					.collect(Collectors.toList());
				if (hats.size() == 1)
				{
					return hats.get(0);
				}
			}
		}
		// Several log items can share a name: the new slot is one not obtained yet.
		for (int id : ids)
		{
			if (!store.obtained().contains(id))
			{
				return id;
			}
		}
		return ids.isEmpty() ? -1 : ids.get(0);
	}

	/**
	 * Builds a popup for a real unlock and updates the plugin's memory (obtained set, records, last slot per page).
	 */
	public PopupModel forUnlock(int itemId, String chatName)
	{
		final long now = System.currentTimeMillis();
		final PopupModel m = build(itemId, chatName, now, false, -1);
		if (m.isCloseHint())
		{
			store.closeHintShown();
		}
		if (index != null && index.contains(itemId))
		{
			store.addObtained(Collections.singletonList(itemId));
		}
		if (m.getPageName() != null && m.hasKillCount())
		{
			store.setLastSlotKc(KillCounts.slotKey(m.getPageName(), killCounts.forPage(m.getPageName(), now, KC_MAX_AGE)),
				m.getKillCount());
		}
		if (m.isNewRecord() || config.showRecords() && store.rarest() == null && recordable(m.getDropChance(), m.getTabName()))
		{
			store.setRarest(new ProfileStore.Record(m.getItemName(), m.getDropChance(), now));
		}
		return m;
	}

	/**
	 * A popup for a new slot whose name matches no log item: no page, but the rest (rate, value, kill count) as far as the
	 * name goes. The icon and price come from the tradeable item of that name, if there is one.
	 */
	public PopupModel forUnmatched(String chatName)
	{
		int id = -1;
		for (ItemPrice p : itemManager.search(chatName))
		{
			if (p.getName().equalsIgnoreCase(chatName))
			{
				id = p.getId();
				break;
			}
		}
		return forUnlock(id, chatName);
	}

	/** A sample popup for the preview option: a random log item of the wanted tier, nothing remembered. */
	public PopupModel forPreview(RarityTier want)
	{
		if (index == null)
		{
			return null;
		}
		final List<Integer> ids = new ArrayList<>(index.allItems());
		Collections.shuffle(ids);
		final long now = System.currentTimeMillis();
		for (int id : ids)
		{
			final boolean pet = index.isPet(id);
			if (want != null && (want == RarityTier.PET) != pet)
			{
				continue;
			}
			final ClogIndex.Page page = index.bestPage(id, null);
			final RaidRates.Estimate rate = effective(rates.find(index.name(id), page == null ? null : page.getName(), null));
			final long[] p = price(id);
			final RarityTier tier = TierRules.forItem(id, config, pet, rate == null ? Double.NaN : rate.getChance(), p[0], p[1] == 0);
			if (want == null || tier == want)
			{
				// A plausible kill count around the drop rate, so the luck parts have something to show.
				final int kc = rate == null ? -1
					: Math.max(1, (int) Math.round(-Math.log(ThreadLocalRandom.current().nextDouble()) / rate.getChance()));
				return build(id, index.name(id), now, true, kc);
			}
		}
		return null;
	}

	/** A preview of one specific log item (dev command). */
	public PopupModel forItemPreview(int itemId)
	{
		final ClogIndex.Page page = index.bestPage(itemId, null);
		final RaidRates.Estimate rate = effective(rates.find(index.name(itemId), page == null ? null : page.getName(), null));
		final int kc = rate == null ? -1
			: Math.max(1, (int) Math.round(-Math.log(ThreadLocalRandom.current().nextDouble()) / rate.getChance()));
		return build(itemId, index.name(itemId), System.currentTimeMillis(), true, kc);
	}

	private PopupModel build(int itemId, String chatName, long now, boolean preview, int fakeKc)
	{
		final String name = index != null && index.name(itemId) != null ? index.name(itemId) : chatName;
		final KillCounts.Count last = killCounts.getLast();
		final String lastSource = last != null && now - last.getMillis() <= KillCounts.PAGE_MAX_AGE ? last.getName() : null;
		final ClogIndex.Page page = index == null ? null : index.bestPage(itemId, lastSource);
		final String pageName = page == null ? null : page.getName();
		final boolean pet = index != null && index.isPet(itemId);

		// Kill count: the chat line for this page, else for the last thing killed if it matches.
		final KillCounts.Count kc = preview ? null : killCounts.forPage(pageName, now, KC_MAX_AGE);
		final int killCount = preview ? fakeKc : kc != null ? kc.getCount() : -1;
		String kcLabel = kc != null ? kc.getLabel() : null;
		if (kcLabel == null && pageName != null && killCount >= 0)
		{
			kcLabel = countLabel(pageName, page.getTab());
		}

		// Without a count (Slayer monsters have none), the monster whose loot just came is the source.
		final KillCounts.Loot loot = preview || kc != null ? null : killCounts.lastLoot(now, LOOT_MAX_AGE);
		// Doom of Mokhaiotl uniques: the chance across the delve levels this run cleared (a preview shows a run to delve 8).
		final DelveRates.Estimate delve = DelveRates.estimate(name, preview ? 8 : killCounts.deepestDelve(now, DELVE_MAX_AGE));
		// What was killed picks the rates: Phosani's Nightmare drops The Nightmare's page at its own rates.
		final String source = kc != null ? kc.getName() : loot != null ? loot.getName() : lastSource;
		final DropRates.Rate rate = rates == null || delve != null ? null : rates.find(name, pageName, source);
		double[] range = delve != null ? delve.hasChance() ? null : new double[]{delve.getPerLevelLow(), delve.getPerLevelHigh()}
			: rate != null || rates == null ? null : rates.range(name);
		final boolean yamaDuo = yamaTeam.isDuo(kc);
		final boolean oathplateDuo = yamaDuo && isOathplate(itemId);
		RaidRates.Estimate eff = delve != null ? delve.hasChance() ? new RaidRates.Estimate(delve.getChance(), delve.getNote()) : null
			: effective(rate, oathplateDuo);
		if (delve == null && range != null && range[0] == range[1])
		{
			// Several sources, but one rate: which of them it was doesn't matter.
			eff = new RaidRates.Estimate(range[0], null);
			range = null;
		}
		final double chance = eff == null ? Double.NaN : eff.getChance();
		final long[] price = price(itemId);
		final RarityTier tier = TierRules.forItem(itemId, config, pet, chance, price[0], price[1] == 0);

		// The game's counters, with this slot in them.
		final Set<Integer> obtained = store.obtained();
		readCounters();
		final SlotCounter logCount = counters.get(WHOLE_LOG);
		final SlotCounter tabCount = page == null ? null : counters.get(page.getTab().toLowerCase(Locale.ROOT));
		if (!preview && itemId >= 0 && !obtained.contains(itemId))
		{
			logCount.added(now);
			if (tabCount != null)
			{
				tabCount.added(now);
			}
		}

		// Page slots and progress, from what the plugin has learned so far.
		final List<PopupModel.PageSlot> slots = new ArrayList<>();
		int have = 0;
		if (page != null)
		{
			for (int id : page.getItems())
			{
				final boolean isNew = id == itemId;
				final boolean got = isNew || obtained.contains(id);
				if (got)
				{
					have++;
				}
				final String slotName = index.name(id);
				final RaidRates.Estimate r = rates == null ? null
					: effective(rates.find(slotName, pageName, source), yamaDuo && isOathplate(id));
				slots.add(new PopupModel.PageSlot(id, slotName, got, itemManager.getImage(id), r == null ? Double.NaN : r.getChance()));
			}
		}
		final int pageTotal = page == null ? 0 : page.getItems().size();
		// Slots seen dropping are not all the player has: the number is only shown when nothing can be missing.
		final boolean pageKnown = page != null && (have == pageTotal || store.isSynced() || store.pagesSeen().contains(page.getStructId())
			|| tabKnown(index.tabItems(page.getTab()), obtained, preview ? -1 : itemId, tabCount, now));
		final int pageObtained = pageKnown ? have : -1;

		// Personal record: lowest drop chance yet.
		boolean newRecord = false;
		String recordName = null;
		double recordChance = Double.NaN;
		if (config.showRecords() && recordable(chance, page == null ? null : page.getTab()))
		{
			final ProfileStore.Record r = store.rarest();
			if (r != null)
			{
				recordName = r.getName();
				recordChance = r.getChance();
			}
			// Announced only when it beats an earlier record; the first one is remembered quietly (see forUnlock).
			newRecord = !preview && r != null && chance < r.getChance() && !name.equalsIgnoreCase(recordName);
		}

		// Trip and dry streak.
		final boolean raid = page != null && RAIDS_TAB.equalsIgnoreCase(page.getTab());
		int sessionKills = -1;
		int sessionMinutes = 0;
		int sinceLast = -1;
		if (config.showSession() && !preview && pageName != null && killCount >= 0)
		{
			final KillCounts.Session s = killCounts.session(kc != null ? kc.getPage() : pageName);
			// The first kill of a trip has no length yet, but a raid does: it tells how long it took.
			if (s != null && (killCount > s.getFirstCount() || raid && s.isStartKnown()))
			{
				sessionKills = killCount - s.getFirstCount() + 1;
				sessionMinutes = (int) ((now - s.getFirstMillis()) / 60_000);
			}
			final int lastSlot = store.lastSlotKc(KillCounts.slotKey(pageName, kc));
			if (lastSlot >= 0 && lastSlot <= killCount)
			{
				sinceLast = killCount - lastSlot;
			}
		}
		else if (config.showSession() && loot != null && loot.getKills() > 0)
		{
			sessionKills = loot.getKills();
			sessionMinutes = (int) ((now - loot.getFirstMillis()) / 60_000);
		}

		final Player me = client.getLocalPlayer();
		return PopupModel.builder()
			.itemId(itemId)
			.itemName(name)
			.icon(itemId < 0 ? null : itemManager.getImage(itemId))
			.tier(tier)
			.tabName(page == null ? null : page.getTab())
			.pageName(pageName)
			.pageSlots(slots)
			.pageObtained(pageObtained)
			.pageTotal(pageTotal)
			.logObtained(logCount.count(now))
			.logTotal(logCount.getTotal())
			.tabObtained(tabCount == null ? -1 : tabCount.count(now))
			.tabTotal(tabCount == null ? -1 : tabCount.getTotal())
			.killCount(killCount)
			.killCountLabel(kcLabel)
			.countUnit(raid ? "raid" : "kill")
			.sessionKills(sessionKills)
			.sessionMinutes(sessionMinutes)
			.killsSinceLastSlot(sinceLast)
			.dropChance(chance)
			.rateLow(range == null ? Double.NaN : range[0])
			.rateHigh(range == null ? Double.NaN : range[1])
			.dropSource(delve != null ? "Doom of Mokhaiotl" : rate == null ? loot == null ? null : loot.getName()
				: rate.isRaid() ? pageName : DropRates.displaySource(rate.getSource()))
			.rateEstimated(rate != null && (oathplateDuo || rate.isConditional() && !(eff != null && eff.getOdds() != null && eff.getOdds().isExact())))
			.raidOdds(eff == null ? null : eff.getOdds())
			.rateNote(delve != null ? delve.getNote() : eff == null ? null : eff.getNote() != null ? eff.getNote() : rate != null && rate.rollUnit() != null
				? "Per reward " + rate.rollUnit() + "; a game gives several, so luck is not worked out" : RaidRates.modeNote(name))
			.ratePer(delve != null && delve.hasChance() ? "run to delve " + delve.getLevel() : rate == null ? "kill" : rate.isRaid() ? "raid" : rate.rollUnit() != null ? rate.rollUnit()
				: rate.getWaves() > 0 ? "run" : rate.seaUnit() != null ? rate.seaUnit() : "kill")
			.value(price[0])
			.valueIsAlch(price[1] == 1)
			.pet(pet)
			.firstOnPage(pageObtained == 1)
			.pageComplete(pageObtained >= 0 && pageObtained == pageTotal && pageTotal > 0)
			.newRecord(newRecord)
			.recordName(recordName)
			.recordChance(recordChance)
			.playerName(config.showSignature() && me != null ? me.getName() : null)
			.world(config.showSignature() ? client.getWorld() : -1)
			.timestampMillis(now)
			.preview(preview)
			.closeHint(config.clickToClose() && (preview || store.closeHintsShown() < CLOSE_HINTS))
			.build();
	}

	private static boolean isOathplate(int id)
	{
		return id == ItemID.OATHPLATE_HELM || id == ItemID.OATHPLATE_CHEST || id == ItemID.OATHPLATE_LEGS;
	}

	private RaidRates.Estimate effective(DropRates.Rate r)
	{
		return effective(r, false);
	}

	/** A table rate as a per-kill chance; raid chest shares become a per-raid estimate. Null if none. */
	private RaidRates.Estimate effective(DropRates.Rate r, boolean oathplateDuo)
	{
		if (r == null)
		{
			return null;
		}
		if (!r.isConditional())
		{
			if (r.getWaves() > 0)
			{
				return new RaidRates.Estimate(r.getChance(), "Every wave's roll combined, for a full " + r.getWaves() + "-wave run");
			}
			if (oathplateDuo)
			{
				return new RaidRates.Estimate(r.getChance() / 2, "Duo estimate at 50% damage contribution.");
			}
			final String note = "Yama".equals(r.getSource())
				? "Standard solo rate. Contract rewards and duo contribution can differ." : null;
			return new RaidRates.Estimate(r.getChance(), note);
		}
		return RaidRates.estimate(r.getSource(), r.getChance(), client.getVarpValue(VarPlayerID.RAIDS_PLAYERSCORE),
			client.getVarbitValue(VarbitID.RAIDS_CLIENT_PARTYSCORE), client.getVarbitValue(VarbitID.TOA_CLIENT_RAID_LEVEL));
	}

	/**
	 * Whether a drop can be the rarest-slot record. Not guaranteed drops, and not clue rewards: each clue item is rare on
	 * its own, but a casket rolls from hundreds of them, so they would hold the record over any boss unique.
	 */
	static boolean recordable(double chance, String tab)
	{
		return chance > 0 && chance < 1 && !"clues".equalsIgnoreCase(tab);
	}

	/** What a count is called for a page: "Hard clues", "Chambers of Xeric completions", "Zulrah kills". */
	static String countLabel(String page, String tab)
	{
		final String t = tab == null ? "" : tab.toLowerCase(Locale.ROOT);
		if (page.endsWith(" Treasure Trails"))
		{
			return page.replace(" Treasure Trails", "") + " clues";
		}
		if (t.equals("raids"))
		{
			return page + " completions";
		}
		if (t.equals("minigames") || t.equals("clues"))
		{
			return page + " count";
		}
		return page + " kills";
	}

	/** {value, 1 if it is the high alchemy value}. */
	private long[] price(int itemId)
	{
		if (itemId < 0)
		{
			return new long[]{0, 1};
		}
		final long ge = itemManager.getItemPrice(itemId);
		if (ge > 0)
		{
			return new long[]{ge, 0};
		}
		final ItemComposition c = itemManager.getItemComposition(itemId);
		return new long[]{Math.max(0, c.getHaPrice()), 1};
	}

	/**
	 * Whether every slot the player has on a tab is known: as many as the game counts there. Only for a tab where the game
	 * counts the same items as the log lists, which a few items are an exception to.
	 */
	static boolean tabKnown(Set<Integer> items, Set<Integer> obtained, int newItem, SlotCounter count, long now)
	{
		if (count == null || items.isEmpty() || count.getTotal() != items.size())
		{
			return false;
		}
		int known = 0;
		for (int id : items)
		{
			if (id == newItem || obtained.contains(id))
			{
				known++;
			}
		}
		return known == count.count(now);
	}

	/** {slots obtained, slots there are}, from the game; zeroes until it has loaded them. */
	private int[] gameCount(String name)
	{
		switch (name)
		{
			case WHOLE_LOG:
				return new int[]{varp(VarPlayerID.COLLECTION_COUNT), varp(VarPlayerID.COLLECTION_COUNT_MAX)};
			case "bosses":
				return new int[]{varp(VarPlayerID.COLLECTION_COUNT_BOSSES), varp(VarPlayerID.COLLECTION_COUNT_BOSSES_MAX)};
			case RAIDS_TAB:
				return new int[]{varp(VarPlayerID.COLLECTION_COUNT_RAIDS), varp(VarPlayerID.COLLECTION_COUNT_RAIDS_MAX)};
			case "clues":
				return new int[]{varp(VarPlayerID.COLLECTION_COUNT_CLUES), varp(VarPlayerID.COLLECTION_COUNT_CLUES_MAX)};
			case "minigames":
				return new int[]{varp(VarPlayerID.COLLECTION_COUNT_MINIGAMES), varp(VarPlayerID.COLLECTION_COUNT_MINIGAMES_MAX)};
			default:
				return new int[]{varp(VarPlayerID.COLLECTION_COUNT_OTHER), varp(VarPlayerID.COLLECTION_COUNT_OTHER_MAX)};
		}
	}

	private int varp(int id)
	{
		return client.getVarpValue(id);
	}
}
