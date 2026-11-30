package com.clogpopupultra;

import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;

/** Plays one of the game's own sound effects for a tier. Called on the client thread. */
@Singleton
public class SoundPlayer
{
	private final Client client;
	private final ClogPopupUltraConfig config;

	@Inject
	SoundPlayer(Client client, ClogPopupUltraConfig config)
	{
		this.client = client;
		this.config = config;
	}

	public void play(RarityTier tier)
	{
		if (!config.sounds() || config.soundVolume() <= 0)
		{
			return;
		}
		final GameSound s = sound(tier);
		if (s == null || s.getId() < 0)
		{
			return;
		}
		// The client's sound effect volume scale is 0-127.
		client.playSoundEffect(s.getId(), Math.round(config.soundVolume() * 127 / 100f));
	}

	private GameSound sound(RarityTier tier)
	{
		switch (tier)
		{
			case UNCOMMON:
				return config.soundUncommon();
			case RARE:
				return config.soundRare();
			case VERY_RARE:
				return config.soundVeryRare();
			case LEGENDARY:
				return config.soundLegendary();
			case PET:
				return config.soundPet();
			default:
				return config.soundCommon();
		}
	}
}
