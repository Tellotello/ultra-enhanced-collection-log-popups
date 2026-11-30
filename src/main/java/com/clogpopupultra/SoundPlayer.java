package com.clogpopupultra;

import java.util.concurrent.ScheduledExecutorService;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.audio.AudioPlayer;

/** Plays the tier's bundled sound off the client thread, at the configured volume. */
@Slf4j
@Singleton
public class SoundPlayer
{
	private final AudioPlayer audioPlayer;
	private final ScheduledExecutorService executor;
	private final ClogPopupUltraConfig config;

	@Inject
	SoundPlayer(AudioPlayer audioPlayer, ScheduledExecutorService executor, ClogPopupUltraConfig config)
	{
		this.audioPlayer = audioPlayer;
		this.executor = executor;
		this.config = config;
	}

	public void play(RarityTier tier)
	{
		if (!config.sounds() || config.soundVolume() <= 0)
		{
			return;
		}
		play(sound(tier));
	}

	/** Plays one sound at the configured volume, e.g. to preview it when it is picked in the settings. */
	public void play(Sound s)
	{
		if (s == null || s.getFile() == null || config.soundVolume() <= 0)
		{
			return;
		}
		// AudioPlayer takes a gain in decibels; 0 dB is the file as mastered.
		final float gain = 20f * (float) Math.log10(Math.min(100, config.soundVolume()) / 100f);
		executor.execute(() ->
		{
			try
			{
				audioPlayer.play(SoundPlayer.class, "sounds/" + s.getFile(), gain);
			}
			catch (Exception e)
			{
				log.debug("Could not play {}", s, e);
			}
		});
	}

	private Sound sound(RarityTier tier)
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
