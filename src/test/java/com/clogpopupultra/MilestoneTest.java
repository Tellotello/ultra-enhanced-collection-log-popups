package com.clogpopupultra;

import com.clogpopupultra.data.ClogIndex;
import com.clogpopupultra.data.DropRates;
import com.clogpopupultra.data.KillCounts;
import com.clogpopupultra.data.ProfileStore;
import com.clogpopupultra.data.TierRules;
import com.clogpopupultra.model.PopupModel;
import com.google.gson.Gson;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.game.ItemManager;
import org.junit.Before;
import org.junit.Test;
import static com.clogpopupultra.RarityTier.LEGENDARY;
import static com.clogpopupultra.RarityTier.VERY_RARE;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class MilestoneTest
{
	private static final DropRates RATES = DropRates.load(new Gson());
	private final Client client = mock(Client.class);
	private ClogPopupUltraConfig.RarityBasis basis = ClogPopupUltraConfig.RarityBasis.VALUE_FIRST;
	private final ClogPopupUltraConfig config = new ClogPopupUltraConfig()
	{
		@Override
		public RarityBasis rarityBasis()
		{
			return basis;
		}
	};
	private PopupFactory factory;

	@Before
	public void setUp()
	{
		final ItemManager items = mock(ItemManager.class);
		when(items.getItemComposition(anyInt())).thenReturn(mock(ItemComposition.class));
		factory = new PopupFactory(client, items, config, new KillCounts(), new YamaTeam(client), mock(ProfileStore.class));
		factory.setRates(RATES);
	}

	@Test
	public void legendaryUnlocksAndPreviews()
	{
		check(ItemID.INFERNAL_CAPE, "Infernal cape", LEGENDARY);
		check(ItemID.DIZANAS_QUIVER_UNCHARGED, "Dizana's quiver (uncharged)", LEGENDARY);
		check(ItemID.OSMUMTENS_FANG_ORNAMENT_KIT, "Cursed phalanx", LEGENDARY);
		check(ItemID.TOA_PET_MORPH_AKKHA, "Remnant of Akkha", LEGENDARY);
		check(ItemID.TOA_PET_MORPH_BABA, "Remnant of Ba-Ba", LEGENDARY);
		check(ItemID.TOA_PET_MORPH_KEPHRI, "Remnant of Kephri", LEGENDARY);
		check(ItemID.TOA_PET_MORPH_ZEBAK, "Remnant of Zebak", LEGENDARY);
		check(ItemID.TOA_PET_MORPH_WARDENS, "Ancient remnant", LEGENDARY);
		check(ItemID.CHAMPION_CAPE, "Champion's cape", LEGENDARY);
		check(ItemID.BR_CAPE_1000, "Victor's cape (1000)", LEGENDARY);
		check(ItemID.COX_CHALLENGE_CAPE_T5, "Xeric's champion", LEGENDARY);
		check(ItemID.SINHAZA_SHROUD_TIER5, "Sinhaza shroud tier 5", LEGENDARY);
		check(ItemID.ICTHLARINS_SHROUD_5, "Icthlarin's shroud (tier 5)", LEGENDARY);
		check(ItemID.TFA_CAPE_T5, "Living record (tier 5)", LEGENDARY);
	}

	@Test
	public void bothDustsKeepTheirOdds()
	{
		assertEquals(1.0 / 400, check(ItemID.RAIDS_CHALLENGE_MORPH, "Metamorphic dust", LEGENDARY).getDropChance(), 1e-8);
		assertEquals(1.0 / 275, check(ItemID.TOB_HARDMODE_DUST, "Sanguine dust", LEGENDARY).getDropChance(), 1e-8);
	}

	@Test
	public void veryRareUnlocksAndPreviews()
	{
		assertEquals(1, check(ItemID.ELIDINIS_WARD_ORNAMENT_KIT, "Menaphite ornament kit", VERY_RARE).getDropChance(), 0);
		check(ItemID.TZHAAR_CAPE_FIRE, "Fire cape", VERY_RARE);
		check(ItemID.GAUNTLET_CRYSTALLINE_CAPE, "Gauntlet cape", VERY_RARE);
		check(ItemID.AVAS_ASSEMBLER_ORNAMENT_KIT, "Masori crafting kit", VERY_RARE);
		check(ItemID.MM2_MONKEY_AWOWOGEI, "Princely monkey", VERY_RARE);
		check(ItemID.CBHAT18, "Chompy bird hat", VERY_RARE);
		check(ItemID.SCROLL_CASE_MASTER_MAJOR, "Major master scroll case", VERY_RARE);
	}

	@Test
	public void sameNameOnlyPromotesTheFinalHat()
	{
		final String name = "Chompy bird hat";
		final List<Integer> hats = List.of(ItemID.CBHAT1, ItemID.CBHAT17, ItemID.CBHAT18);
		factory.setIndex(new ClogIndex(List.of(new ClogIndex.Page(1, "Other", "Chompy Bird Hunting", hats)), id -> name));
		final ItemContainer inventory = mock(ItemContainer.class);
		when(client.getItemContainer(InventoryID.INV)).thenReturn(inventory);
		when(inventory.contains(ItemID.CBHAT17)).thenReturn(true);
		assertEquals(ItemID.CBHAT17, factory.resolve(name));
		assertEquals(RarityTier.COMMON, factory.forUnlock(factory.resolve(name), name).getTier());
		when(inventory.contains(ItemID.CBHAT17)).thenReturn(false);
		when(inventory.contains(ItemID.CBHAT18)).thenReturn(true);
		assertEquals(ItemID.CBHAT18, factory.resolve(name));
		assertEquals(VERY_RARE, factory.forUnlock(factory.resolve(name), name).getTier());
	}

	@Test
	public void respectsPetsHigherTiersAndOtherRarityModes()
	{
		assertEquals(RarityTier.PET, TierRules.forItem(ItemID.INFERNAL_CAPE, config, true, 1, 0, false));
		assertEquals(LEGENDARY, TierRules.forItem(ItemID.TZHAAR_CAPE_FIRE, config, false, 1, 150_000_000, true));
		assertEquals(RarityTier.COMMON, TierRules.forItem(ItemID.COX_CHALLENGE_CAPE_T4, config, false, 1, 0, false));
		for (ClogPopupUltraConfig.RarityBasis b : ClogPopupUltraConfig.RarityBasis.values())
		{
			if (b != ClogPopupUltraConfig.RarityBasis.VALUE_FIRST)
			{
				basis = b;
				assertEquals(RarityTier.COMMON, TierRules.forItem(ItemID.DIZANAS_QUIVER_UNCHARGED, config, false, 1, 48_000, false));
			}
		}
	}

	private PopupModel check(int id, String name, RarityTier expected)
	{
		factory.setIndex(new ClogIndex(List.of(new ClogIndex.Page(1, "Other", "Example", List.of(id))), i -> name));
		assertEquals(name, expected, factory.forItemPreview(id).getTier());
		assertEquals(name, expected, factory.forPreview(expected).getTier());
		assertNull(name, factory.forPreview(RarityTier.COMMON));
		final PopupModel unlock = factory.forUnlock(id, name);
		assertEquals(name, expected, unlock.getTier());
		return unlock;
	}
}
