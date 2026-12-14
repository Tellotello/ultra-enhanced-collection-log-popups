package com.clogpopupultra;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/**
 * Turns any uncompressed WAV into one RuneLite's AudioPlayer can play: it opens 8 and 16-bit sounds, but not the 24 and
 * 32-bit ones sound sites offer.
 */
final class WavConverter
{
	private static final int MAX_RATE = 48_000;
	private static final int PCM = 1;
	private static final int FLOAT = 3;
	/** The real format is further on in the header. */
	private static final int EXTENSIBLE = 0xFFFE;

	private int format;
	private int channels;
	private int rate;
	/** Bytes of one sample of one channel, and of all channels together. */
	private int sampleBytes;
	private int frameBytes;

	private WavConverter()
	{
	}

	/**
	 * @return the sound as a 16-bit mono or stereo WAV of at most 48 kHz, cut after so many seconds
	 * @throws IOException if it can't be read, or is not an uncompressed WAV with sound in it
	 */
	static byte[] convert(InputStream in, int maxSeconds) throws IOException
	{
		return new WavConverter().read(new BufferedInputStream(in), maxSeconds);
	}

	private byte[] read(InputStream in, int maxSeconds) throws IOException
	{
		final ByteBuffer riff = bytes(in, 12);
		if (!"RIFF".equals(text(riff, 0)) || !"WAVE".equals(text(riff, 8)))
		{
			throw new IOException("not a WAV file");
		}
		while (true)
		{
			final ByteBuffer chunk = bytes(in, 8);
			final long size = chunk.getInt(4) & 0xFFFF_FFFFL;
			switch (text(chunk, 0))
			{
				case "fmt ":
					readFormat(bytes(in, (int) Math.min(size, 40)));
					skip(in, size - Math.min(size, 40) + (size & 1));
					break;
				case "data":
					return readSound(in, size, maxSeconds);
				default:
					// Titles, cue points and the like. Chunks start on even bytes.
					skip(in, size + (size & 1));
			}
		}
	}

	private void readFormat(ByteBuffer b) throws IOException
	{
		if (b.capacity() < 16)
		{
			throw new IOException("WAV header too short");
		}
		format = b.getShort(0) & 0xFFFF;
		if (format == EXTENSIBLE && b.capacity() >= 26)
		{
			format = b.getShort(24) & 0xFFFF;
		}
		channels = b.getShort(2) & 0xFFFF;
		rate = b.getInt(4);
		frameBytes = b.getShort(12) & 0xFFFF;
		sampleBytes = channels == 0 ? 0 : frameBytes / channels;
		final boolean known = format == PCM && sampleBytes >= 1 && sampleBytes <= 4
			|| format == FLOAT && (sampleBytes == 4 || sampleBytes == 8);
		if (!known || rate < 1_000 || rate > 1_000_000 || frameBytes != sampleBytes * channels)
		{
			throw new IOException("unsupported WAV: format " + format + ", " + channels + " channels, " + rate + " Hz, "
				+ sampleBytes + " bytes per sample");
		}
	}

	private byte[] readSound(InputStream in, long size, int maxSeconds) throws IOException
	{
		if (frameBytes == 0)
		{
			throw new IOException("WAV without a header");
		}
		// Above 48 kHz, every few frames become their average: 96 kHz is halved, 192 kHz quartered.
		final int step = (rate + MAX_RATE - 1) / MAX_RATE;
		final int outRate = rate / step;
		final int outChannels = Math.min(2, channels);
		final long frames = Math.min(size / frameBytes, (long) maxSeconds * rate);

		final ByteArrayOutputStream out = new ByteArrayOutputStream();
		final ByteBuffer frame = ByteBuffer.allocate(frameBytes).order(ByteOrder.LITTLE_ENDIAN);
		final double[] sum = new double[outChannels];
		int summed = 0;
		for (long i = 0; i < frames && in.readNBytes(frame.array(), 0, frameBytes) == frameBytes; i++)
		{
			for (int c = 0; c < outChannels; c++)
			{
				sum[c] += sample(frame, c * sampleBytes);
			}
			if (++summed == step)
			{
				for (int c = 0; c < outChannels; c++)
				{
					final long v = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, Math.round(sum[c] / step * 32768)));
					out.write((int) v);
					out.write((int) v >> 8);
					sum[c] = 0;
				}
				summed = 0;
			}
		}
		if (out.size() == 0)
		{
			throw new IOException("no sound in the WAV");
		}
		return wav(out.toByteArray(), outChannels, outRate);
	}

	/** One sample, from -1 to 1. */
	private double sample(ByteBuffer frame, int at)
	{
		if (format == FLOAT)
		{
			return sampleBytes == 4 ? frame.getFloat(at) : frame.getDouble(at);
		}
		switch (sampleBytes)
		{
			case 1:
				// Only 8-bit sound is unsigned.
				return ((frame.get(at) & 0xFF) - 128) / 128.0;
			case 2:
				return frame.getShort(at) / 32768.0;
			case 3:
				return ((frame.get(at + 2) << 16) | (frame.getShort(at) & 0xFFFF)) / 8388608.0;
			default:
				return frame.getInt(at) / 2147483648.0;
		}
	}

	private static byte[] wav(byte[] data, int channels, int rate)
	{
		return ByteBuffer.allocate(44 + data.length).order(ByteOrder.LITTLE_ENDIAN)
			.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + data.length)
			.put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16)
			.putShort((short) PCM).putShort((short) channels).putInt(rate).putInt(rate * channels * 2)
			.putShort((short) (channels * 2)).putShort((short) 16)
			.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(data.length)
			.put(data).array();
	}

	private static ByteBuffer bytes(InputStream in, int count) throws IOException
	{
		final byte[] b = in.readNBytes(count);
		if (b.length < count)
		{
			throw new EOFException("the WAV ends too early");
		}
		return ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);
	}

	private static void skip(InputStream in, long count) throws IOException
	{
		long left = count;
		while (left > 0)
		{
			final long skipped = in.skip(left);
			if (skipped <= 0)
			{
				// skip may stop short for no reason; reading tells whether this is the end.
				bytes(in, 1);
				left--;
			}
			left -= Math.max(0, skipped);
		}
	}

	private static String text(ByteBuffer b, int at)
	{
		return new String(b.array(), at, 4, StandardCharsets.US_ASCII);
	}
}
