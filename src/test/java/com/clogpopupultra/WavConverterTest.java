package com.clogpopupultra;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import org.junit.Test;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class WavConverterTest
{
	private static final AudioFormat CD = pcm(44_100, 16, 2);

	@Test
	public void everyWavBecomesA16BitOne() throws Exception
	{
		check(CD, 44_100, 2);
		check(new AudioFormat(22_050, 8, 1, false, false), 22_050, 1);
		// What sound sites offer: 24 and 32-bit, and above 48 kHz.
		check(pcm(44_100, 24, 2), 44_100, 2);
		check(pcm(48_000, 24, 1), 48_000, 1);
		check(pcm(48_000, 32, 2), 48_000, 2);
		check(pcm(96_000, 24, 2), 48_000, 2);
		check(pcm(88_200, 16, 1), 44_100, 1);
		check(pcm(192_000, 24, 2), 48_000, 2);
		check(new AudioFormat(AudioFormat.Encoding.PCM_FLOAT, 48_000, 32, 2, 8, 48_000, false), 48_000, 2);
	}

	private static void check(AudioFormat format, int rate, int channels) throws Exception
	{
		final byte[] file = file(format, 2);
		final AudioInputStream wav = read(convert(file));
		assertEquals(pcm(rate, 16, channels).toString(), wav.getFormat().toString());
		assertEquals(2, wav.getFrameLength() / (double) rate, 0.01);
		final short[] samples = samples(wav);
		// The smallest difference the source can hold, in 16-bit steps.
		final int step = format.getSampleSizeInBits() == 8 ? 256 : 1;
		if (format.getSampleRate() == rate)
		{
			// The same sound Java's own reader makes of it, give or take rounding.
			final short[] java = samples(AudioSystem.getAudioInputStream(wav.getFormat(), read(file)));
			assertEquals(java.length, samples.length);
			for (int i = 0; i < java.length; i++)
			{
				assertEquals(format + " at " + i, java[i], samples[i], step);
			}
		}
		// Still the same loud tone, not silence or noise.
		double sum = 0;
		double jump = 0;
		for (int i = 0; i < samples.length; i++)
		{
			sum += samples[i] / 32768.0 * samples[i] / 32768.0;
			jump = Math.max(jump, i < channels ? 0 : Math.abs(samples[i] - samples[i - channels]) / 32768.0);
		}
		assertEquals(0.5 / Math.sqrt(2), Math.sqrt(sum / samples.length), 0.02);
		assertTrue(format + ", a smooth wave: " + jump, jump < Math.PI * 440 / rate * 1.01 + step / 32768.0);
	}

	@Test
	public void a16BitWavIsUntouched() throws Exception
	{
		final byte[] file = file(CD, 1);
		assertArrayEquals(samples(read(file)), samples(read(convert(file))));
	}

	@Test
	public void extraPartsAreSkipped() throws Exception
	{
		final byte[] plain = file(CD, 1);
		// A title with an odd length (so one filler byte) before the sound, and cue points after it.
		final ByteArrayOutputStream titled = new ByteArrayOutputStream();
		titled.write(plain, 0, 36);
		titled.write(new byte[]{'L', 'I', 'S', 'T', 5, 0, 0, 0, 'd', 'a', 't', 'a', '!', 0});
		titled.write(plain, 36, plain.length - 36);
		titled.write(new byte[]{'c', 'u', 'e', ' ', 4, 0, 0, 0, 1, 2, 3, 4});
		assertArrayEquals(convert(plain), convert(titled.toByteArray()));
	}

	@Test
	public void extensibleAndSurroundHeaders() throws Exception
	{
		// Six channels, 24-bit: the front left and right are kept.
		final ByteBuffer b = ByteBuffer.allocate(12 + 48 + 8 + 2 * 18).order(ByteOrder.LITTLE_ENDIAN);
		b.put("RIFF".getBytes()).putInt(b.capacity() - 8).put("WAVEfmt ".getBytes()).putInt(40).putShort((short) 0xFFFE).putShort((short) 6)
			.putInt(48_000).putInt(48_000 * 18).putShort((short) 18).putShort((short) 24).putShort((short) 22).putShort((short) 24).putInt(0x3F)
			.putShort((short) 1).put(new byte[14]).put("data".getBytes()).putInt(36);
		for (int frame = 0; frame < 2; frame++)
		{
			for (int c = 0; c < 6; c++)
			{
				b.put((byte) 0).putShort((short) ((frame == 0 ? 1 : -1) * (c + 1) * 1000));
			}
		}
		assertArrayEquals(new short[]{1000, 2000, -1000, -2000}, samples(read(convert(b.array()))));
	}

	@Test
	public void longFilesAreCut() throws Exception
	{
		assertEquals(30, read(convert(file(CD, 45))).getFrameLength() / 44_100.0, 0.001);
	}

	@Test
	public void aCutOffFileKeepsWhatIsThere() throws Exception
	{
		final byte[] file = file(CD, 2);
		assertEquals(1, read(convert(Arrays.copyOf(file, file.length / 2))).getFrameLength() / 44_100.0, 0.01);
	}

	@Test
	public void otherFilesAreRefused() throws Exception
	{
		refused("ID3 not a sound Java can read".getBytes());
		refused(new byte[0]);
		refused("RIFF".getBytes());
		refused(Arrays.copyOf(file(CD, 1), 40));
		// No sound in it.
		refused(file(CD, 0));
		// Compressed sound inside a WAV (2 is ADPCM), no channels, and no header at all.
		refused(with(file(CD, 1), 20, 2));
		refused(with(file(CD, 1), 22, 0));
		refused(with(file(CD, 1), 12, 'x'));
	}

	private static byte[] with(byte[] file, int at, int value)
	{
		file[at] = (byte) value;
		return file;
	}

	private static void refused(byte[] file)
	{
		try
		{
			convert(file);
		}
		catch (IOException e)
		{
			return;
		}
		fail("should be refused");
	}

	private static byte[] convert(byte[] file) throws IOException
	{
		return WavConverter.convert(new ByteArrayInputStream(file), CustomSounds.MAX_SECONDS);
	}

	private static AudioFormat pcm(int rate, int bits, int channels)
	{
		return new AudioFormat(rate, bits, channels, true, false);
	}

	private static short[] samples(AudioInputStream wav) throws IOException
	{
		final ByteBuffer b = ByteBuffer.wrap(wav.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN);
		final short[] out = new short[b.capacity() / 2];
		b.asShortBuffer().get(out);
		return out;
	}

	private static AudioInputStream read(byte[] wav) throws IOException, UnsupportedAudioFileException
	{
		return AudioSystem.getAudioInputStream(new ByteArrayInputStream(wav));
	}

	/** A sound file with a 440 Hz tone at half volume. */
	private static byte[] file(AudioFormat format, int seconds) throws IOException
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
		AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(converted), format, frames), AudioFileFormat.Type.WAVE, out);
		return out.toByteArray();
	}
}
