package com.clogpopupultra;

import java.awt.Component;
import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ScheduledExecutorService;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.util.Filepath;

/**
 * The player's own sounds, one per tier. The file they pick is copied into the plugin's folder as a plain 16-bit WAV, so
 * it always plays and the original may be moved or deleted. The settings profile keeps the name of the picked file, and
 * the copy is named after it, so profiles can each have their own.
 * <p>
 * Java has no MP3 decoder. RuneLite publishes one (net.runelite:jaco-mp3-player), but a plugin with a dependency can't use
 * the hub's standard build. Java reads AIFF and AU files too; the settings only mention WAV to keep it simple.
 */
@Slf4j
@Singleton
class CustomSounds
{
	/** Longer files are cut: a sound is held in memory while it plays. */
	static final int MAX_SECONDS = 30;
	private static final float MAX_RATE = 48_000;
	/** Saved per tier, without a row in the settings: the name of the picked file. */
	private static final String NAME_KEY = "customSoundName_";
	private static final int MAX_NAME = 80;

	private final Client client;
	private final ScheduledExecutorService executor;
	private final ConfigManager configManager;
	private final ClogPopupUltraConfig config;
	/** The plugin's folder; null until the plugin has found it. */
	@Setter
	private volatile Filepath folder;
	/** The last file picked, so the next file window opens in the same place. Swing thread only. */
	private Filepath lastPicked;

	@Inject
	CustomSounds(Client client, ScheduledExecutorService executor, ConfigManager configManager, ClogPopupUltraConfig config)
	{
		this.client = client;
		this.executor = executor;
		this.configManager = configManager;
		this.config = config;
	}

	/** The tier's own sound, or null if there is none. Reads the disk: not on the client thread. */
	Filepath find(RarityTier tier)
	{
		final Filepath dir = folder;
		final String name = name(tier);
		if (dir == null || name == null)
		{
			return null;
		}
		final Filepath file = dir.joinSegment(fileName(tier, name));
		return file.isFile() ? file : null;
	}

	private String name(RarityTier tier)
	{
		return configManager.getConfiguration(ClogPopupUltraConfig.GROUP, NAME_KEY + tier.name());
	}

	/** Writes which file each tier uses into the settings, where the dropdowns can only say "custom". */
	void updateList()
	{
		executor.execute(() ->
		{
			final List<String> lines = new ArrayList<>();
			for (RarityTier tier : RarityTier.values())
			{
				if (SoundPlayer.sound(config, tier) == Sound.CUSTOM)
				{
					lines.add(line(tier, name(tier), find(tier) != null));
				}
			}
			configManager.setConfiguration(ClogPopupUltraConfig.GROUP, ClogPopupUltraConfig.CUSTOM_SOUND_LIST,
				lines.isEmpty() ? ClogPopupUltraConfig.NO_CUSTOM_SOUNDS : String.join("\n", lines));
		});
	}

	static String line(RarityTier tier, String name, boolean found)
	{
		if (name == null)
		{
			return tier + ": no file picked, plays the default";
		}
		return tier + ": " + name + (found ? "" : " (file missing, plays the default)");
	}

	/** Asks for a sound file and makes it the tier's own sound. Cancelling keeps the one it had. */
	void choose(RarityTier tier, Runnable whenReady)
	{
		// Later, so the settings panel finishes handling the click that got us here.
		SwingUtilities.invokeLater(() -> open(tier, whenReady));
	}

	private void open(RarityTier tier, Runnable whenReady)
	{
		final Filepath.Chooser chooser = new Filepath.Chooser()
			.setIsOpen()
			.setAcceptsFiles()
			.setDialogTitle(tier + " sound: pick a WAV file (not MP3)")
			.addExtensionFilter("WAV sounds", "wav", "aif", "aiff", "au");
		if (lastPicked != null)
		{
			chooser.setCurrentDirectory(lastPicked);
		}
		final List<Filepath> picked = chooser.showDialog((Component) client);
		if (picked == null || picked.isEmpty())
		{
			return;
		}
		lastPicked = picked.get(0);
		executor.execute(() -> save(picked.get(0), tier, whenReady));
	}

	private void save(Filepath source, RarityTier tier, Runnable whenReady)
	{
		final Filepath dir = folder;
		if (dir == null)
		{
			return;
		}
		final byte[] wav;
		try (InputStream in = source.openInputStream())
		{
			wav = toWav(in);
		}
		catch (IOException | UnsupportedAudioFileException | IllegalArgumentException e)
		{
			log.debug("Could not read the sound {}", source, e);
			// Then ask again: the setting already says custom, so picking it once more wouldn't.
			warn("Only WAV files work here. MP3, OGG and other files have to be converted to WAV first.",
				() -> open(tier, whenReady));
			return;
		}
		try
		{
			dir.createDirectories();
			dir.joinSegment(fileName(tier, source.getFileName())).write(wav);
		}
		catch (IOException e)
		{
			log.warn("Could not save the sound for {}", tier, e);
			warn("The sound couldn't be saved in the plugin's folder.", () ->
			{
			});
			return;
		}
		configManager.setConfiguration(ClogPopupUltraConfig.GROUP, NAME_KEY + tier.name(), source.getFileName());
		updateList();
		whenReady.run();
	}

	private void warn(String message, Runnable then)
	{
		SwingUtilities.invokeLater(() ->
		{
			JOptionPane.showMessageDialog((Component) client, message, "Ultra Enhanced Collection Log Popups",
				JOptionPane.WARNING_MESSAGE);
			then.run();
		});
	}

	/** The copy's name in the plugin's folder, such as "very-rare-tada.wav". Per tier, as two files may share a name. */
	static String fileName(RarityTier tier, String picked)
	{
		final int dot = picked.lastIndexOf('.');
		final String base = (dot > 0 ? picked.substring(0, dot) : picked).replaceAll("[\\\\/:*?\"<>|~\\p{Cntrl}]", "_");
		return tier.name().toLowerCase(Locale.ROOT).replace('_', '-') + "-"
			+ base.substring(0, Math.min(MAX_NAME, base.length())) + ".wav";
	}

	/** Any sound Java can read, as a 16-bit mono or stereo WAV of at most {@link #MAX_SECONDS}. */
	static byte[] toWav(InputStream in) throws IOException, UnsupportedAudioFileException
	{
		try (AudioInputStream source = AudioSystem.getAudioInputStream(new BufferedInputStream(in)))
		{
			final AudioFormat from = source.getFormat();
			final int channels = Math.min(2, from.getChannels());
			final AudioFormat to = new AudioFormat(Math.min(MAX_RATE, from.getSampleRate()), 16, channels, true, false);
			try (AudioInputStream pcm = AudioSystem.getAudioInputStream(to, source))
			{
				final byte[] data = pcm.readNBytes(Math.round(to.getFrameRate() * MAX_SECONDS) * to.getFrameSize());
				if (data.length == 0)
				{
					throw new UnsupportedAudioFileException("no sound in the file");
				}
				final ByteArrayOutputStream out = new ByteArrayOutputStream(data.length + 64);
				AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(data), to, data.length / to.getFrameSize()),
					AudioFileFormat.Type.WAVE, out);
				return out.toByteArray();
			}
		}
	}
}
