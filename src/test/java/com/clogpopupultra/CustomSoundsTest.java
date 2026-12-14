package com.clogpopupultra;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

public class CustomSoundsTest
{
	private static final AudioFormat CD = new AudioFormat(44_100, 16, 2, true, false);

	@Test
	public void everySoundBecomesA16BitWav() throws Exception
	{
		check(CD, AudioFileFormat.Type.WAVE, 44_100, 2);
		check(new AudioFormat(22_050, 8, 1, false, false), AudioFileFormat.Type.WAVE, 22_050, 1);
		// What sound sites offer: 24-bit, and 96 kHz.
		check(new AudioFormat(48_000, 24, 2, true, false), AudioFileFormat.Type.WAVE, 48_000, 2);
		check(new AudioFormat(96_000, 24, 2, true, false), AudioFileFormat.Type.WAVE, 48_000, 2);
		check(new AudioFormat(AudioFormat.Encoding.PCM_FLOAT, 48_000, 32, 2, 8, 48_000, false), AudioFileFormat.Type.WAVE, 48_000, 2);
		check(new AudioFormat(44_100, 16, 2, true, true), AudioFileFormat.Type.AIFF, 44_100, 2);
		check(new AudioFormat(44_100, 16, 2, true, true), AudioFileFormat.Type.AU, 44_100, 2);
	}

	private static void check(AudioFormat format, AudioFileFormat.Type type, float rate, int channels) throws Exception
	{
		final AudioInputStream wav = read(CustomSounds.toWav(new ByteArrayInputStream(file(format, type, 2))));
		assertEquals(AudioFormat.Encoding.PCM_SIGNED, wav.getFormat().getEncoding());
		assertEquals(16, wav.getFormat().getSampleSizeInBits());
		assertEquals(rate, wav.getFormat().getSampleRate(), 0);
		assertEquals(channels, wav.getFormat().getChannels());
		assertEquals(2, wav.getFrameLength() / rate, 0.01);
		// Still the same loud tone, not silence or noise.
		double sum = 0;
		final byte[] data = wav.readAllBytes();
		for (int i = 0; i + 1 < data.length; i += 2)
		{
			final double v = (short) ((data[i + 1] << 8) | (data[i] & 0xFF)) / 32768.0;
			sum += v * v;
		}
		assertEquals(0.5 / Math.sqrt(2), Math.sqrt(sum / (data.length / 2)), 0.02);
	}

	@Test
	public void longFilesAreCut() throws Exception
	{
		final AudioInputStream wav = read(CustomSounds.toWav(new ByteArrayInputStream(file(CD, AudioFileFormat.Type.WAVE, 45))));
		assertEquals(CustomSounds.MAX_SECONDS, wav.getFrameLength() / 44_100.0, 0.001);
	}

	@Test(expected = UnsupportedAudioFileException.class)
	public void otherFilesAreRefused() throws Exception
	{
		CustomSounds.toWav(new ByteArrayInputStream("ID3 not a sound Java can read".getBytes()));
	}

	@Test(expected = UnsupportedAudioFileException.class)
	public void emptySoundsAreRefused() throws Exception
	{
		CustomSounds.toWav(new ByteArrayInputStream(file(CD, AudioFileFormat.Type.WAVE, 0)));
	}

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

	private static AudioInputStream read(byte[] wav) throws IOException, UnsupportedAudioFileException
	{
		return AudioSystem.getAudioInputStream(new ByteArrayInputStream(wav));
	}

	/** A sound file with a 440 Hz tone at half volume. */
	private static byte[] file(AudioFormat format, AudioFileFormat.Type type, int seconds) throws IOException
	{
		final AudioFormat base = new AudioFormat(format.getSampleRate(), 16, format.getChannels(), true, false);
		final int frames = Math.round(format.getSampleRate() * seconds);
		final byte[] data = new byte[frames * base.getFrameSize()];
		for (int i = 0; i < frames; i++)
		{
			final short v = (short) Math.round(Math.sin(2 * Math.PI * 440 * i / format.getSampleRate()) * 16384);
			for (int c = 0; c < base.getChannels(); c++)
			{
				data[i * base.getFrameSize() + c * 2] = (byte) v;
				data[i * base.getFrameSize() + c * 2 + 1] = (byte) (v >> 8);
			}
		}
		final AudioInputStream tone = new AudioInputStream(new ByteArrayInputStream(data), base, frames);
		final byte[] converted = AudioSystem.getAudioInputStream(format, tone).readAllBytes();
		final ByteArrayOutputStream out = new ByteArrayOutputStream();
		AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(converted), format, frames), type, out);
		return out.toByteArray();
	}
}
