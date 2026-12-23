package com.clogpopupultra;

import com.clogpopupultra.model.PopupModel;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Menu;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.plugins.screenshot.ScreenshotConfig;
import net.runelite.client.plugins.screenshot.ScreenshotPlugin;
import net.runelite.client.ui.DrawManager;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.ImageCapture;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Simulate the chest, the overlay and RuneLite's actual frame capture. Stop at the disk write. */
public class ChambersScreenshotTest
{
	private final Client client = mock(Client.class);
	private final ConfigManager configs = mock(ConfigManager.class);
	private final PluginManager plugins = mock(PluginManager.class);
	private final ScreenshotPlugin screenshot = new ScreenshotPlugin();
	private final ScreenshotConfig settings = mock(ScreenshotConfig.class);
	private final DrawManager draws = new DrawManager();
	private final BufferedImage canvas = new BufferedImage(800, 600, BufferedImage.TYPE_INT_RGB);
	private final List<String> files = new ArrayList<>();
	private final ClogPopupUltraConfig config = new ClogPopupUltraConfig()
	{
		@Override
		public boolean animateReveal()
		{
			return animated;
		}

		@Override
		public Design design()
		{
			return animated ? Design.SHOWCASE : Design.NATIVE;
		}

		@Override
		public int duration()
		{
			return 2;
		}
	};
	private final ChambersChest chest = new ChambersChest(client, config, configs, mock(ChambersChat.class));
	private boolean animated;
	private int framesAdded;
	private PopupOverlay overlay;
	private PopupModel bow;
	private long now;

	@Before
	public void setUp()
	{
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.getVarbitValue(VarbitID.RAIDS_CLIENT_INDUNGEON)).thenReturn(1);
		when(client.getCanvasWidth()).thenReturn(canvas.getWidth());
		when(client.getCanvasHeight()).thenReturn(canvas.getHeight());
		when(plugins.getPlugins()).thenReturn(Collections.singletonList(screenshot));
		when(plugins.isPluginActive(screenshot)).thenReturn(true);
		when(configs.getConfig(ScreenshotConfig.class)).thenReturn(settings);
		when(settings.screenshotCollectionLogEntries()).thenReturn(true);
		when(settings.notifyWhenTaken()).thenReturn(true);

		final ScheduledExecutorService executor = mock(ScheduledExecutorService.class);
		doAnswer(call ->
		{
			call.<Runnable>getArgument(0).run();
			return null;
		}).when(executor).submit(any(Runnable.class));
		final ImageCapture capture = new ImageCapture(client, null, null, draws, executor, null)
		{
			@Override
			public BufferedImage addClientFrame(Image image)
			{
				++framesAdded;
				return (BufferedImage) image;
			}

			@Override
			public void saveScreenshot(BufferedImage image, String name, String folder, boolean notify, boolean clipboard)
			{
				assertEquals("Collection Log", folder);
				assertEquals(settings.includeFrame() ? files.size() + 1 : 0, framesAdded);
				assertEquals(settings.notifyWhenTaken(), notify);
				assertEquals(settings.copyToClipboard(), clipboard);
				assertTrue("the item sprite is in the captured game frame", containsIcon(image));
				files.add(name);
			}
		};
		overlay = new PopupOverlay(client, config, mock(SoundPlayer.class), mock(OverlayManager.class),
			configs, plugins, capture, false);

		final BufferedImage icon = new BufferedImage(36, 32, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = icon.createGraphics();
		g.setColor(Color.CYAN);
		g.fillRect(0, 0, 36, 32);
		g.dispose();
		bow = PopupModel.builder().itemId(1).itemName("Twisted bow").icon(icon).tier(RarityTier.LEGENDARY)
			.tabName("Raids").pageName("Chambers of Xeric").pageObtained(1).pageTotal(23).build();
	}

	@Test
	public void aRealUnlockGetsOneVisibleShotOnlyAfterOpening()
	{
		chest.onSlot();
		chest.hold(bow);
		frames(30);
		assertTrue(files.isEmpty());
		chest.onInterfaceOpened(InterfaceID.RAIDS_REWARDS).forEach(overlay::enqueueHeld);
		frames(5);
		assertTrue(files.isEmpty());
		frames(1);
		assertEquals(Collections.singletonList("Collection log (Twisted bow) - Chambers"), files);
		overlay.markDirty();
		chest.onInterfaceOpened(InterfaceID.RAIDS_REWARDS).forEach(overlay::enqueueHeld);
		frames(30);
		assertEquals(1, files.size());
	}

	@Test
	public void bothSwitchesMustBeOnAtCaptureTime()
	{
		for (boolean active : new boolean[]{true, false})
		{
			for (boolean entries : new boolean[]{true, false})
			{
				files.clear();
				overlay.enqueueHeld(bow);
				frames(2);
				when(plugins.isPluginActive(screenshot)).thenReturn(active);
				when(settings.screenshotCollectionLogEntries()).thenReturn(entries);
				frames(30);
				assertEquals(active && entries ? 1 : 0, files.size());
			}
		}
	}

	@Test
	public void waitsForTypedTextAndCapturesEachQueuedSlot()
	{
		animated = true;
		when(settings.includeFrame()).thenReturn(true);
		when(settings.notifyWhenTaken()).thenReturn(false);
		when(settings.copyToClipboard()).thenReturn(true);
		overlay.enqueueHeld(bow);
		overlay.enqueueHeld(bow.toBuilder().itemName("Olmlet").build());
		frames(18);
		assertTrue(files.isEmpty());
		frames(2);
		assertEquals(1, files.size());
		frames(40);
		assertEquals(2, files.size());
		assertEquals("Collection log (Olmlet) - Chambers", files.get(1));
	}

	@Test
	public void waitsOutAMenu()
	{
		when(client.isMenuOpen()).thenReturn(true);
		when(client.getMenu()).thenReturn(mock(Menu.class));
		overlay.enqueueHeld(bow);
		frames(10);
		assertTrue(files.isEmpty());
		when(client.isMenuOpen()).thenReturn(false);
		frames(1);
		assertEquals(1, files.size());
	}

	@Test
	public void skipsImmediatePopupsPreviewsBanksAndClearedReveals()
	{
		overlay.enqueue(bow);
		overlay.enqueueHeld(bow.toBuilder().preview(true).build());
		frames(60);
		when(client.getWidget(InterfaceID.Bankmain.ITEMS)).thenReturn(mock(Widget.class));
		overlay.enqueueHeld(bow);
		frames(30);
		when(client.getWidget(InterfaceID.Bankmain.ITEMS)).thenReturn(null);
		overlay.enqueueHeld(bow);
		frames(2);
		overlay.clear();
		frames(10);
		assertTrue(files.isEmpty());
	}

	private void frames(int count)
	{
		for (int i = 0; i < count; ++i)
		{
			final Graphics2D g = canvas.createGraphics();
			g.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
			g.translate(overlay.getBounds().x, overlay.getBounds().y);
			now += 100_000_000L;
			overlay.renderPopup(g, now);
			g.dispose();
			draws.processDrawComplete(() -> canvas);
		}
	}

	private static boolean containsIcon(BufferedImage image)
	{
		for (int y = 0; y < image.getHeight(); ++y)
		{
			for (int x = 0; x < image.getWidth(); ++x)
			{
				if (image.getRGB(x, y) == Color.CYAN.getRGB())
				{
					return true;
				}
			}
		}
		return false;
	}
}
