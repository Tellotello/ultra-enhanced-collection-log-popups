package com.clogpopupultra;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

public class CustomSoundsTest
{
	@Test
	public void copiesAreNamedAfterTheTierAndTheFile()
	{
		assertEquals("very-rare-clog-test-tada.wav", CustomSounds.fileName(RarityTier.VERY_RARE, "clog-test-tada.wav"));
		assertEquals("pet-my.sound v2.wav", CustomSounds.fileName(RarityTier.PET, "my.sound v2.aiff"));
		assertEquals("rare-\u97f3.wav", CustomSounds.fileName(RarityTier.RARE, "\u97f3.WAV"));
		// A name that came with a profile from another system can't leave the folder or be refused.
		assertEquals("rare-.._.._a_b_1.wav", CustomSounds.fileName(RarityTier.RARE, "../../a:b~1.wav"));
		assertEquals("rare-no extension.wav", CustomSounds.fileName(RarityTier.RARE, "no extension"));
		assertTrue(CustomSounds.fileName(RarityTier.RARE, "x".repeat(250) + ".wav").length() < 100);
	}

	@Test
	public void theSettingsSayWhichFilePlays()
	{
		assertEquals("Very rare: tada.wav", CustomSounds.line(RarityTier.VERY_RARE, "tada.wav", true));
		assertEquals("Pet: tada.wav (file missing, plays the default)", CustomSounds.line(RarityTier.PET, "tada.wav", false));
		assertEquals("Pet: no file picked, plays the default", CustomSounds.line(RarityTier.PET, null, false));
	}

	@Test
	public void everyTierHasABundledDefault()
	{
		final ClogPopupUltraConfig defaults = new ClogPopupUltraConfig()
		{
		};
		for (RarityTier t : RarityTier.values())
		{
			// Played when the tier is set to a custom file that isn't there.
			final Sound s = SoundPlayer.sound(defaults, t);
			assertNotSame(Sound.CUSTOM, s);
			assertNotNull(s.getFile());
			assertNotNull(SoundPlayer.class.getResource("sounds/" + s.getFile()));
		}
		assertEquals(RarityTier.PET, SoundPlayer.tierOf("petTierSound"));
		assertEquals(RarityTier.COMMON, SoundPlayer.tierOf("tierSoundCommon"));
		assertTrue(SoundPlayer.tierOf("sounds") == null && SoundPlayer.tierOf("soundVolume") == null);
	}
}
