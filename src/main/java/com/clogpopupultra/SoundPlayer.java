package com.clogpopupultra;

import java.util.concurrent.ScheduledExecutorService;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.audio.AudioPlayer;
import net.runelite.client.util.Filepath;

/** Plays a tier's sound, bundled or the player's own, off the client thread and at the configured volume. */
@Slf4j
@Singleton
public class SoundPlayer
{
	/** Every setting at its default. */
	private static final ClogPopupUltraConfig DEFAULTS = new ClogPopupUltraConfig()
	{
	};

	private final AudioPlayer audioPlayer;
	private final ScheduledExecutorService executor;
	private final ClogPopupUltraConfig config;
	private final CustomSounds customSounds;

	@Inject
	SoundPlayer(AudioPlayer audioPlayer, ScheduledExecutorService executor, ClogPopupUltraConfig config,
		CustomSounds customSounds)
	{
		this.audioPlayer = audioPlayer;
		this.executor = executor;
		this.config = config;
		this.customSounds = customSounds;
	}

	public void play(RarityTier tier)
	{
		if (config.sounds())
		{
			preview(tier);
		}
	}

	/** Plays the tier's sound even with sounds turned off, to hear it when it is picked in the settings. */
	public void preview(RarityTier tier)
	{
		final Sound s = sound(config, tier);
		if (s == null || s == Sound.NONE || config.soundVolume() <= 0)
		{
			return;
		}
		// AudioPlayer takes a gain in decibels; 0 dB is the file as mastered.
		final float gain = 20f * (float) Math.log10(Math.min(100, config.soundVolume()) / 100f);
		executor.execute(() ->
		{
			try
			{
				final Filepath own = s == Sound.CUSTOM ? customSounds.find(tier) : null;
				if (own != null)
				{
					audioPlayer.play(own, gain);
					return;
				}
				// No file picked yet, or it is on another computer: the tier's default sound rather than silence.
				final Sound bundled = s == Sound.CUSTOM ? sound(DEFAULTS, tier) : s;
				audioPlayer.play(SoundPlayer.class, "sounds/" + bundled.getFile(), gain);
			}
			catch (Exception e)
			{
				log.debug("Could not play {}", s, e);
			}
		});
	}

	/** The tier whose sound this setting picks, or null if it is another setting. */
	static RarityTier tierOf(String key)
	{
		switch (key)
		{
			case "tierSoundCommon":
				return RarityTier.COMMON;
			case "tierSoundUncommon":
				return RarityTier.UNCOMMON;
			case "tierSoundRare":
				return RarityTier.RARE;
			case "tierSoundVeryRare":
				return RarityTier.VERY_RARE;
			case "legendaryTierSound":
				return RarityTier.LEGENDARY;
			case "petTierSound":
				return RarityTier.PET;
			default:
				return null;
		}
	}

	static Sound sound(ClogPopupUltraConfig config, RarityTier tier)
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
