package com.clogpopupultra.sound;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.Random;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

/**
 * Renders the plugin's own tier sounds (harp plucks, FM bells, sparkles, a brass fanfare, through a small reverb).
 * Run with {@code CPU_SYNTH=1 ./gradlew test --tests '*SoundSynth'}; writes src/main/resources/com/clogpopupultra/sounds.
 * "decode" converts Ogg Vorbis jingles (needs a Vorbis decoder on the classpath; only used offline).
 */
public class SoundSynth
{
	@org.junit.Test
	public void render() throws Exception
	{
		org.junit.Assume.assumeTrue("1".equals(System.getenv("CPU_SYNTH")));
		synth(new File("src/main/resources/com/clogpopupultra/sounds"));
	}

	static final int SR = 22050;

	public static void main(String[] args) throws Exception
	{
		if (args[0].equals("decode"))
		{
			decode(new File(args[1]), new File(args[2]));
		}
		else
		{
			synth(new File(args[1]));
		}
	}

	// ------------------------------------------------------------------ decode

	static void decode(File in, File out) throws Exception
	{
		out.mkdirs();
		for (File f : in.listFiles())
		{
			if (f.isDirectory())
			{
				decode(f, out);
				continue;
			}
			if (!f.getName().endsWith(".ogg"))
			{
				continue;
			}
			final AudioInputStream src = AudioSystem.getAudioInputStream(f);
			final AudioFormat bf = src.getFormat();
			final AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, bf.getSampleRate(), 16, bf.getChannels(),
				bf.getChannels() * 2, bf.getSampleRate(), false);
			final AudioInputStream dec = AudioSystem.getAudioInputStream(pcm, src);
			final ByteArrayOutputStream bos = new ByteArrayOutputStream();
			final byte[] buf = new byte[8192];
			int n;
			while ((n = dec.read(buf)) != -1)
			{
				bos.write(buf, 0, n);
			}
			final byte[] raw = bos.toByteArray();
			final int ch = bf.getChannels();
			final int frames = raw.length / (2 * ch);
			final double[] mono = new double[frames];
			for (int i = 0; i < frames; i++)
			{
				double s = 0;
				for (int c = 0; c < ch; c++)
				{
					final int o = (i * ch + c) * 2;
					s += (short) ((raw[o] & 0xFF) | (raw[o + 1] << 8)) / 32768.0;
				}
				mono[i] = s / ch;
			}
			final double[] res = resample(mono, bf.getSampleRate());
			final String name = f.getName().replace(".ogg", ".wav");
			final double peak = write(res, new File(out, name), true);
			System.out.printf("%-22s %5.2fs peak %.2f%n", name, trimmedLength(res) / (double) SR, peak);
		}
	}

	static double[] resample(double[] in, float rate)
	{
		final double step = rate / SR;
		final int n = (int) (in.length / step);
		final double[] out = new double[n];
		for (int i = 0; i < n; i++)
		{
			final double p = i * step;
			final int a = (int) p;
			final int b = Math.min(in.length - 1, a + 1);
			out[i] = in[a] + (in[b] - in[a]) * (p - a);
		}
		return out;
	}

	static int trimmedLength(double[] s)
	{
		int n = s.length;
		while (n > 0 && Math.abs(s[n - 1]) < 0.002)
		{
			n--;
		}
		return n;
	}

	/** Writes 16-bit mono; trims trailing silence; optionally normalises to -1 dBFS. Returns the peak. */
	static double write(double[] s, File f, boolean normalise) throws Exception
	{
		final int n = trimmedLength(s);
		double peak = 0;
		for (int i = 0; i < n; i++)
		{
			peak = Math.max(peak, Math.abs(s[i]));
		}
		final double gain = normalise && peak > 0 ? 0.7 / peak : 1;
		final byte[] b = new byte[n * 2];
		for (int i = 0; i < n; i++)
		{
			// 5 ms fade at the very end so trimming never clicks.
			final double fade = Math.min(1, (n - i) / (SR * 0.005));
			final int v = (int) Math.round(Math.max(-1, Math.min(1, s[i] * gain * fade)) * 32767);
			b[i * 2] = (byte) v;
			b[i * 2 + 1] = (byte) (v >> 8);
		}
		AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(b), new AudioFormat(SR, 16, 1, true, false), n),
			AudioFileFormat.Type.WAVE, f);
		return peak;
	}

	// ------------------------------------------------------------------ synth

	static double hz(String note)
	{
		final String names = "C C#D D#E F F#G G#A A#B ";
		final int oct = note.charAt(note.length() - 1) - '0';
		final String nm = note.substring(0, note.length() - 1);
		final int idx = names.indexOf(nm.length() == 1 ? nm + " " : nm) / 2;
		final int midi = 12 * (oct + 1) + idx;
		return 440 * Math.pow(2, (midi - 69) / 12.0);
	}

	/** Karplus-Strong plucked string: harp / pizzicato. */
	static void pluck(double[] buf, double t, double f, double amp, double decay)
	{
		final int start = (int) (t * SR);
		final int period = Math.max(2, (int) Math.round(SR / f));
		final double[] ring = new double[period];
		final Random r = new Random((long) (f * 1000));
		for (int i = 0; i < period; i++)
		{
			ring[i] = r.nextDouble() * 2 - 1;
		}
		// Soften the attack: one smoothing pass over the noise burst.
		for (int i = 1; i < period; i++)
		{
			ring[i] = 0.5 * (ring[i] + ring[i - 1]);
		}
		int idx = 0;
		for (int i = start; i < buf.length; i++)
		{
			final double v = ring[idx];
			final int next = (idx + 1) % period;
			ring[idx] = decay * 0.5 * (ring[idx] + ring[next]);
			idx = next;
			buf[i] += v * amp;
		}
	}

	/** FM bell / celesta: inharmonic, bright attack, long tail. */
	static void bell(double[] buf, double t, double f, double amp, double len, double ratio, double index)
	{
		final int start = (int) (t * SR);
		final int n = (int) (len * SR);
		for (int i = 0; i < n && start + i < buf.length; i++)
		{
			final double x = i / (double) SR;
			final double env = Math.exp(-x * 4.0 / len) * Math.min(1, x * 400);
			final double mod = index * Math.exp(-x * 6.0 / len) * Math.sin(2 * Math.PI * f * ratio * x);
			buf[start + i] += amp * env * Math.sin(2 * Math.PI * f * x + mod);
		}
	}

	/** Brass-like tone: a stack of harmonics through a swelling brightness, for the fanfare. */
	static void brass(double[] buf, double t, double f, double amp, double len)
	{
		final int start = (int) (t * SR);
		final int n = (int) (len * SR);
		for (int i = 0; i < n && start + i < buf.length; i++)
		{
			final double x = i / (double) SR;
			final double att = Math.min(1, x / 0.04);
			final double rel = Math.min(1, (len - x) / 0.12);
			final double env = att * Math.max(0, rel) * (0.85 + 0.15 * Math.sin(2 * Math.PI * 5.5 * x));
			final double bright = 0.35 + 0.65 * Math.min(1, x / 0.08);
			double s = 0;
			for (int h = 1; h <= 10; h++)
			{
				s += Math.pow(bright, h - 1) / h * Math.sin(2 * Math.PI * f * h * x);
			}
			buf[start + i] += amp * env * s * 0.5;
		}
	}

	/** Soft timpani-like thump. */
	static void thump(double[] buf, double t, double f, double amp)
	{
		final int start = (int) (t * SR);
		final int n = (int) (0.6 * SR);
		for (int i = 0; i < n && start + i < buf.length; i++)
		{
			final double x = i / (double) SR;
			final double pitch = f * (1 + 0.5 * Math.exp(-x * 30));
			buf[start + i] += amp * Math.exp(-x * 7) * Math.sin(2 * Math.PI * pitch * x);
		}
	}

	/** Twinkles: short high sine blips scattered over a window. */
	static void sparkle(double[] buf, double t, double len, int count, double amp, long seed)
	{
		final Random r = new Random(seed);
		for (int k = 0; k < count; k++)
		{
			final double st = t + r.nextDouble() * len;
			final double f = 2400 + r.nextDouble() * 3600;
			bell(buf, st, f, amp * (0.4 + 0.6 * r.nextDouble()), 0.25, 1.0, 0.3);
		}
	}

	/** Small Schroeder reverb: four combs into two allpasses. */
	static double[] reverb(double[] in, double mix, double room)
	{
		final int[] combs = {1116, 1188, 1277, 1356};
		final int[] alls = {225, 556};
		final double[] wet = new double[in.length];
		for (int d : combs)
		{
			final int len = (int) (d * SR / 44100.0);
			final double[] line = new double[len];
			int p = 0;
			double lp = 0;
			for (int i = 0; i < in.length; i++)
			{
				final double y = line[p];
				lp = y * 0.7 + lp * 0.3;
				line[p] = in[i] + lp * room;
				p = (p + 1) % len;
				wet[i] += y * 0.25;
			}
		}
		double[] cur = wet;
		for (int d : alls)
		{
			final int len = (int) (d * SR / 44100.0);
			final double[] line = new double[len];
			final double[] out = new double[cur.length];
			int p = 0;
			for (int i = 0; i < cur.length; i++)
			{
				final double y = line[p];
				line[p] = cur[i] + y * 0.5;
				out[i] = y - cur[i] * 0.5;
				p = (p + 1) % len;
			}
			cur = out;
		}
		final double[] out = new double[in.length];
		for (int i = 0; i < in.length; i++)
		{
			out[i] = in[i] * (1 - mix) + cur[i] * mix;
		}
		return out;
	}

	static void synth(File out) throws Exception
	{
		out.mkdirs();
		// Common: two soft harp notes.
		double[] b = new double[(int) (1.6 * SR)];
		pluck(b, 0.00, hz("E5"), 0.5, 0.996);
		pluck(b, 0.11, hz("B5"), 0.5, 0.996);
		write(reverb(b, 0.25, 0.80), new File(out, "common.wav"), true);

		// Uncommon: rising harp triad with a bell on top.
		b = new double[(int) (2.0 * SR)];
		pluck(b, 0.00, hz("C5"), 0.45, 0.996);
		pluck(b, 0.09, hz("E5"), 0.45, 0.996);
		pluck(b, 0.18, hz("G5"), 0.45, 0.996);
		bell(b, 0.27, hz("C6"), 0.30, 1.4, 3.5, 1.2);
		write(reverb(b, 0.28, 0.82), new File(out, "uncommon.wav"), true);

		// Rare: quick five-note harp arpeggio, bell, a few twinkles.
		b = new double[(int) (2.6 * SR)];
		final String[] arp = {"C5", "E5", "G5", "C6", "E6"};
		for (int i = 0; i < arp.length; i++)
		{
			pluck(b, i * 0.07, hz(arp[i]), 0.42, 0.997);
		}
		bell(b, 0.35, hz("G6"), 0.32, 1.8, 3.5, 1.4);
		sparkle(b, 0.35, 0.9, 10, 0.08, 7);
		write(reverb(b, 0.30, 0.84), new File(out, "rare.wav"), true);

		// Very rare: harp glissando over two octaves, bell chord, shimmer.
		b = new double[(int) (3.3 * SR)];
		final String[] gl = {"D5", "F#5", "A5", "D6", "F#6", "A6", "D7"};
		for (int i = 0; i < gl.length; i++)
		{
			pluck(b, i * 0.05, hz(gl[i]), 0.38, 0.9975);
		}
		for (String n : new String[]{"D6", "F#6", "A6"})
		{
			bell(b, 0.40, hz(n), 0.22, 2.4, 3.5, 1.4);
		}
		sparkle(b, 0.35, 1.6, 22, 0.08, 11);
		write(reverb(b, 0.34, 0.86), new File(out, "very_rare.wav"), true);

		// Legendary: brass fanfare "ta-ta-ta-taaa", timpani, bells and shimmer.
		b = new double[(int) (4.2 * SR)];
		final double[][] fan = {{0.00, hz("G4"), 0.16}, {0.18, hz("G4"), 0.16}, {0.36, hz("G4"), 0.16},
			{0.54, hz("C5"), 1.30}};
		for (double[] f : fan)
		{
			brass(b, f[0], f[1], 0.30, f[2]);
			brass(b, f[0], f[1] * 1.5, 0.18, f[2]);
		}
		brass(b, 0.54, hz("E5"), 0.20, 1.30);
		brass(b, 0.54, hz("G5"), 0.16, 1.30);
		thump(b, 0.54, 70, 0.55);
		thump(b, 0.00, 90, 0.25);
		for (String n : new String[]{"C6", "E6", "G6", "C7"})
		{
			bell(b, 0.62, hz(n), 0.12, 2.6, 3.5, 1.2);
		}
		sparkle(b, 0.6, 2.2, 30, 0.07, 13);
		write(reverb(b, 0.32, 0.87), new File(out, "legendary.wav"), true);

		// Pet: playful music-box melody with sparkle.
		b = new double[(int) (3.0 * SR)];
		final String[] mel = {"G5", "C6", "E6", "G6", "E6", "C7"};
		final double[] at = {0.00, 0.12, 0.24, 0.36, 0.52, 0.66};
		for (int i = 0; i < mel.length; i++)
		{
			bell(b, at[i], hz(mel[i]), 0.35, i == mel.length - 1 ? 2.0 : 0.9, 4.0, 0.8);
			pluck(b, at[i], hz(mel[i]) / 2, 0.18, 0.995);
		}
		sparkle(b, 0.6, 1.5, 24, 0.08, 17);
		write(reverb(b, 0.30, 0.85), new File(out, "pet.wav"), true);
		System.out.println("synth done");
	}
}
