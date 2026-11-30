package com.clogpopupultra;

import java.awt.Color;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * How special an unlock is. Every design styles these differently: frame colour, glow, rays and particles grow with
 * the tier. The constant names are persisted in config, so never rename them without a migration.
 */
@Getter
@RequiredArgsConstructor
public enum RarityTier
{
	COMMON("Common", new Color(0xC8C2B4), new Color(0x8C8474), 0),
	UNCOMMON("Uncommon", new Color(0x4CD964), new Color(0x1F8A35), 1),
	RARE("Rare", new Color(0x3FA9FF), new Color(0x1B5FA8), 2),
	VERY_RARE("Very rare", new Color(0xC06BFF), new Color(0x6A2BA8), 3),
	LEGENDARY("Legendary", new Color(0xFFB627), new Color(0xB86E00), 4),
	PET("Pet", new Color(0xFF5FA2), new Color(0xA8245E), 5);

	private final String label;
	/** Bright accent: titles, glow, particles. */
	private final Color primary;
	/** Darker shade of the same hue: frames, gradients. */
	private final Color secondary;
	/** 0 for common upward; effects scale with it. */
	private final int level;

	@Override
	public String toString()
	{
		return label;
	}
}
