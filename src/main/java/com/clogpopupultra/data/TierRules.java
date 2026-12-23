package com.clogpopupultra.data;

import com.clogpopupultra.ClogPopupUltraConfig;
import com.clogpopupultra.RarityTier;
import java.util.Arrays;
import net.runelite.api.gameval.ItemID;

/** Picks a slot's rarity tier from its drop chance and value, using the thresholds in config. Pure, unit tested. */
public final class TierRules
{
	private TierRules()
	{
	}

	/** The default mode also celebrates the work behind untradeable milestones. Only the celebration changes. */
	public static RarityTier forItem(int itemId, ClogPopupUltraConfig config, boolean pet, double chance, long value, boolean geValue)
	{
		final ClogPopupUltraConfig.RarityBasis basis = config.rarityBasis();
		final RarityTier tier = tier(basis, pet, chance, value, geValue,
			new int[]{config.rateUncommon(), config.rateRare(), config.rateVeryRare(), config.rateLegendary()},
			new long[]{config.valueUncommon(), config.valueRare(), config.valueVeryRare(), config.valueLegendary()});
		if (basis != ClogPopupUltraConfig.RarityBasis.VALUE_FIRST || pet)
		{
			return tier;
		}
		final RarityTier minimum = milestone(itemId);
		return tier.getLevel() < minimum.getLevel() ? minimum : tier;
	}

	private static RarityTier milestone(int itemId)
	{
		switch (itemId)
		{
			case ItemID.INFERNAL_CAPE:
			case ItemID.DIZANAS_QUIVER_UNCHARGED:
			case ItemID.OSMUMTENS_FANG_ORNAMENT_KIT: // Cursed phalanx
			case ItemID.TOA_PET_MORPH_AKKHA:
			case ItemID.TOA_PET_MORPH_BABA:
			case ItemID.TOA_PET_MORPH_KEPHRI:
			case ItemID.TOA_PET_MORPH_ZEBAK:
			case ItemID.TOA_PET_MORPH_WARDENS:
			case ItemID.CHAMPION_CAPE:
			case ItemID.BR_CAPE_1000:
			case ItemID.COX_CHALLENGE_CAPE_T5:
			case ItemID.SINHAZA_SHROUD_TIER5:
			case ItemID.ICTHLARINS_SHROUD_5:
			case ItemID.TFA_CAPE_T5:
			case ItemID.RAIDS_CHALLENGE_MORPH: // Metamorphic dust
			case ItemID.TOB_HARDMODE_DUST: // Sanguine dust
				return RarityTier.LEGENDARY;
			case ItemID.ELIDINIS_WARD_ORNAMENT_KIT: // Menaphite ornament kit
			case ItemID.TZHAAR_CAPE_FIRE:
			case ItemID.GAUNTLET_CRYSTALLINE_CAPE:
			case ItemID.AVAS_ASSEMBLER_ORNAMENT_KIT: // Masori crafting kit
			case ItemID.MM2_MONKEY_AWOWOGEI: // Princely monkey
			case ItemID.CBHAT18: // Expert dragon archer
			case ItemID.SCROLL_CASE_MASTER_MAJOR:
				return RarityTier.VERY_RARE;
			default:
				return RarityTier.COMMON;
		}
	}

	public static RarityTier tier(ClogPopupUltraConfig.RarityBasis basis, boolean pet, double chance, long value,
		int[] rateDenominators, long[] valueThresholds)
	{
		return tier(basis, pet, chance, value, value > 0, rateDenominators, valueThresholds);
	}

	/** {@code geValue}: the value is a Grand Exchange price, not a high alchemy fallback. */
	public static RarityTier tier(ClogPopupUltraConfig.RarityBasis basis, boolean pet, double chance, long value,
		boolean geValue, int[] rateDenominators, long[] valueThresholds)
	{
		if (pet)
		{
			return RarityTier.PET;
		}
		final RarityTier byRate = chance > 0 ? byRate(chance, rateDenominators) : null;
		final RarityTier byValue = byValue(value, valueThresholds);
		switch (basis)
		{
			case VALUE:
				return byValue;
			case VALUE_FIRST:
				// Untradeables (dusts, kits, minigame rewards) have no GE price: rank them by drop rate instead.
				return geValue || byRate == null ? byValue : byRate;
			case RARER_OF_BOTH:
				return byRate == null || byValue.getLevel() > byRate.getLevel() ? byValue : byRate;
			default:
				// No rate (shops, minigames, raids): fall back to value so a 1b item still shines.
				return byRate != null ? byRate : byValue;
		}
	}

	/** {uncommon, rare, veryRare, legendary} as "1 in N"; sorted so a mistyped order still works. */
	static RarityTier byRate(double chance, int[] denominators)
	{
		final int[] d = denominators.clone();
		Arrays.sort(d);
		final double oneIn = 1 / chance;
		if (oneIn >= d[3])
		{
			return RarityTier.LEGENDARY;
		}
		if (oneIn >= d[2])
		{
			return RarityTier.VERY_RARE;
		}
		if (oneIn >= d[1])
		{
			return RarityTier.RARE;
		}
		if (oneIn >= d[0])
		{
			return RarityTier.UNCOMMON;
		}
		return RarityTier.COMMON;
	}

	static RarityTier byValue(long value, long[] thresholds)
	{
		final long[] t = thresholds.clone();
		Arrays.sort(t);
		if (value >= t[3])
		{
			return RarityTier.LEGENDARY;
		}
		if (value >= t[2])
		{
			return RarityTier.VERY_RARE;
		}
		if (value >= t[1])
		{
			return RarityTier.RARE;
		}
		if (value >= t[0])
		{
			return RarityTier.UNCOMMON;
		}
		return RarityTier.COMMON;
	}
}
