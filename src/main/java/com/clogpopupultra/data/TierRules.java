package com.clogpopupultra.data;

import com.clogpopupultra.ClogPopupUltraConfig;
import com.clogpopupultra.RarityTier;
import java.util.Arrays;

/** Picks a slot's rarity tier from its drop chance and value, using the thresholds in config. Pure, unit tested. */
public final class TierRules
{
	private TierRules()
	{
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
