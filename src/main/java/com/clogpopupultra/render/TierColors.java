package com.clogpopupultra.render;

import com.clogpopupultra.ClogPopupUltraConfig;
import com.clogpopupultra.RarityTier;
import java.awt.Color;
import lombok.Value;

/** One popup's colours. The tier still determines the sound, animation and label. */
@Value
public class TierColors
{
	RarityTier tier;
	Color primary;
	Color secondary;
	Color text;
	Color glow;

	public static TierColors from(RarityTier tier, ClogPopupUltraConfig config)
	{
		switch (tier)
		{
			case COMMON: return of(tier, config.colorCommon());
			case UNCOMMON: return of(tier, config.colorUncommon());
			case RARE: return of(tier, config.colorRare());
			case VERY_RARE: return of(tier, config.colorVeryRare());
			case LEGENDARY: return of(tier, config.colorLegendary());
			case PET: return of(tier, config.colorPet());
			default: throw new IllegalArgumentException(tier.name());
		}
	}

	public static TierColors of(RarityTier tier, Color chosen)
	{
		final Color primary = chosen == null ? tier.getPrimary() : new Color(chosen.getRGB());
		if (primary.equals(tier.getPrimary()))
		{
			// Preserve the hand-picked shades, including after a settings reset.
			return new TierColors(tier, primary, tier.getSecondary(), primary, primary);
		}
		// Use the exact colour for fills. Keep text legible and light effects visible even for black.
		return new TierColors(tier, primary, Gfx.darker(primary, 0.47f), lift(primary, 165), lift(primary, 78));
	}

	public boolean isCustom()
	{
		return !primary.equals(tier.getPrimary());
	}

	public String getLabel()
	{
		return tier.getLabel();
	}

	/** Ink on a filled tier badge. */
	Color ink(Color dark)
	{
		return isCustom() && brightness(primary) < 135 ? Color.WHITE : dark;
	}

	private static float brightness(Color c)
	{
		return 0.2126f * c.getRed() + 0.7152f * c.getGreen() + 0.0722f * c.getBlue();
	}

	private static Color lift(Color c, float minimum)
	{
		final float b = brightness(c);
		return b >= minimum ? c : Gfx.lighter(c, (minimum - b) / (255 - b));
	}
}
