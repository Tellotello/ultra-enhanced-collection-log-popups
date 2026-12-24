package com.clogpopupultra;

import com.clogpopupultra.model.PopupModel;
import com.clogpopupultra.render.Scene;
import com.clogpopupultra.render.Style;
import com.clogpopupultra.render.TierColors;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.runelite.api.Client;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.ImageCapture;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

public class TierColorsTest
{
	private static final Color CUSTOM = new Color(0x34EECB);
	private final ClogPopupUltraConfig config = new ClogPopupUltraConfig() {};

	@Test
	public void originalPaletteSurvivesReset()
	{
		for (RarityTier tier : RarityTier.values())
		{
			final TierColors colors = TierColors.from(tier, config);
			assertEquals(tier.getPrimary(), colors.getPrimary());
			assertEquals(tier.getSecondary(), colors.getSecondary());
			assertEquals(tier.getPrimary(), colors.getText());
			assertFalse(colors.isCustom());
			assertEquals(colors, TierColors.of(tier, null));
		}
	}

	@Test
	public void pickerChangesOnlyTheSelectedTier()
	{
		final ClogPopupUltraConfig prefs = mock(ClogPopupUltraConfig.class);
		when(prefs.colorCommon()).thenReturn(Color.BLACK);
		when(prefs.colorUncommon()).thenReturn(Color.BLUE);
		when(prefs.colorRare()).thenReturn(Color.GREEN);
		when(prefs.colorVeryRare()).thenReturn(Color.WHITE);
		when(prefs.colorLegendary()).thenReturn(CUSTOM);
		when(prefs.colorPet()).thenReturn(Color.ORANGE);
		final Color[] picked = {Color.BLACK, Color.BLUE, Color.GREEN, Color.WHITE, CUSTOM, Color.ORANGE};
		for (RarityTier tier : RarityTier.values())
		{
			final TierColors colors = TierColors.from(tier, prefs);
			assertEquals(picked[tier.getLevel()], colors.getPrimary());
			assertEquals(tier, colors.getTier());
			assertTrue(colors.isCustom());
		}
		final TierColors black = TierColors.from(RarityTier.COMMON, prefs);
		assertTrue(black.getText().getRed() >= 160);
		assertTrue(black.getGlow().getBlue() > 0);
	}

	@Test
	public void everyDesignRendersItsNewAccent()
	{
		for (ClogPopupUltraConfig.Design design : ClogPopupUltraConfig.Design.values())
		{
			final BufferedImage original = render(design, null);
			final BufferedImage custom = render(design, CUSTOM);
			assertEquals(original.getWidth(), custom.getWidth());
			assertEquals(original.getHeight(), custom.getHeight());
			assertTrue(design.toString(), changedPixels(original, custom) > 100);
		}
	}

	@Test
	public void gameStyleShowsCustomColoursBeyondTheItemSlot()
	{
		final ClogPopupUltraConfig.Design design = ClogPopupUltraConfig.Design.NATIVE;
		final BufferedImage original = render(design, null, 0f);
		final BufferedImage custom = render(design, CUSTOM, 0f);
		assertTrue(changedPixels(original.getSubimage(10, 10, 480, 20), custom.getSubimage(10, 10, 480, 20)) > 100);
		assertTrue(changedPixels(original.getSubimage(155, 65, 320, 35), custom.getSubimage(155, 65, 320, 35)) > 100);
		assertEquals(0, changedPixels(original.getSubimage(155, 110, 320, 90), custom.getSubimage(155, 110, 320, 90)));
		assertEquals(0, changedPixels(original, render(design, RarityTier.LEGENDARY.getPrimary(), 0f)));
	}

	static BufferedImage render(ClogPopupUltraConfig.Design design, Color color)
	{
		return render(design, color, 1f);
	}

	private static BufferedImage render(ClogPopupUltraConfig.Design design, Color color, float effects)
	{
		final PopupModel model = model(RarityTier.LEGENDARY);
		final Style style = Style.builder().plain(FontManager.getRunescapeFont()).bold(FontManager.getRunescapeBoldFont())
			.small(FontManager.getRunescapeSmallFont()).backgroundOpacity(100)
			.palette(TierColors.of(model.getTier(), color)).build();
		final Scene scene = new Scene(PopupOverlay.design(design), model, style, 1f, effects, true);
		final BufferedImage canvas = new BufferedImage(scene.getWidth(), scene.getHeight(), BufferedImage.TYPE_INT_RGB);
		final Graphics2D g = canvas.createGraphics();
		scene.draw(g, 0, 0, 1.25, 0);
		g.dispose();
		return canvas;
	}

	private static PopupModel model(RarityTier tier)
	{
		final BufferedImage icon = new BufferedImage(36, 32, BufferedImage.TYPE_INT_ARGB);
		return PopupModel.builder().itemId(1).itemName("Twisted bow").icon(icon).tier(tier).preview(true)
			.pageName("Chambers of Xeric").tabName("Raids").pageObtained(1).pageTotal(2)
			.pageSlots(List.of(new PopupModel.PageSlot(1, "Twisted bow", true, icon, 0.001),
				new PopupModel.PageSlot(2, "Elder maul", false, icon, 0.001)))
			.killCount(120).killCountLabel("Completions").dropChance(0.001).value(1000000000).build();
	}

	@Test
	public void editingIsSilentAndYieldsToRealDrops()
	{
		final Client client = mock(Client.class);
		when(client.getCanvasWidth()).thenReturn(900);
		when(client.getCanvasHeight()).thenReturn(650);
		final SoundPlayer sounds = mock(SoundPlayer.class);
		final PopupOverlay overlay = new PopupOverlay(client, config, sounds, mock(OverlayManager.class),
			mock(ConfigManager.class), mock(PluginManager.class), mock(ImageCapture.class), false);
		final PopupModel sample = model(RarityTier.LEGENDARY);
		final AtomicReference<Color> color = new AtomicReference<>(CUSTOM);
		overlay.previewColor(sample, color);
		for (int i = 1; i <= 10; i++)
		{
			frame(overlay, i);
		}
		// Compare at the same animation time so movement alone cannot pass the test.
		final BufferedImage first = frame(overlay, 11);
		color.set(Color.RED);
		final BufferedImage second = frame(overlay, 11);
		assertTrue(changedPixels(first, second) > 100);
		verifyNoInteractions(sounds);

		overlay.enqueueHeld(model(RarityTier.RARE).toBuilder().preview(false).build());
		overlay.previewColor(sample, color);
		frame(overlay, 12);
		verify(sounds).play(RarityTier.RARE);
		overlay.previewColor(sample, color);
		frame(overlay, 13);
		verify(sounds).play(RarityTier.RARE);
	}

	@Test
	public void closingEditorReleasesTheSampleEvenIfHovered()
	{
		final Client client = mock(Client.class);
		when(client.getCanvasWidth()).thenReturn(900);
		when(client.getCanvasHeight()).thenReturn(650);
		when(client.getMouseCanvasPosition()).thenReturn(new net.runelite.api.Point(450, 160));
		final ClogPopupUltraConfig prefs = new ClogPopupUltraConfig()
		{
			@Override
			public int duration()
			{
				return 2;
			}

			@Override
			public boolean hoverDetails()
			{
				return false;
			}
		};
		final PopupOverlay overlay = new PopupOverlay(client, prefs, mock(SoundPlayer.class),
			mock(OverlayManager.class), mock(ConfigManager.class), mock(PluginManager.class), mock(ImageCapture.class), false);
		final AtomicReference<Color> picker = new AtomicReference<>(CUSTOM);
		overlay.previewColor(model(RarityTier.LEGENDARY), picker);
		for (int i = 1; i <= 34; i++)
		{
			frame(overlay, i);
		}
		assertTrue(overlay.isShowing());
		picker.set(null);
		for (int i = 35; i <= 42; i++)
		{
			frame(overlay, i);
		}
		assertTrue(overlay.isShowing());
		for (int i = 43; i <= 54; i++)
		{
			frame(overlay, i);
		}
		assertFalse(overlay.isActive());

		// A normal preview under the same mouse still waits for inspection.
		overlay.enqueue(model(RarityTier.LEGENDARY));
		for (int i = 55; i <= 89; i++)
		{
			frame(overlay, i);
		}
		assertTrue(overlay.isShowing());
	}

	@Test
	public void combatReleasesAnOpenPickerSampleEvenForRaidItems()
	{
		final Client client = mock(Client.class);
		when(client.getCanvasWidth()).thenReturn(900);
		when(client.getCanvasHeight()).thenReturn(650);
		final ClogPopupUltraConfig shortPreview = new ClogPopupUltraConfig()
		{
			@Override
			public int duration()
			{
				return 2;
			}
		};
		final PopupOverlay overlay = new PopupOverlay(client, shortPreview, mock(SoundPlayer.class),
			mock(OverlayManager.class), mock(ConfigManager.class), mock(PluginManager.class), mock(ImageCapture.class), false);
		overlay.previewColor(model(RarityTier.LEGENDARY), new AtomicReference<>(CUSTOM));
		for (int i = 1; i <= 30; i++)
		{
			frame(overlay, i);
		}
		assertTrue(overlay.isShowing());
		overlay.onDamage(true);
		for (int i = 31; i <= 60; i++)
		{
			frame(overlay, i);
		}
		assertFalse(overlay.isActive());
	}

	private static BufferedImage frame(PopupOverlay overlay, int tick)
	{
		final BufferedImage frame = new BufferedImage(900, 650, BufferedImage.TYPE_INT_RGB);
		final Graphics2D g = frame.createGraphics();
		g.translate(overlay.getBounds().x, overlay.getBounds().y);
		overlay.renderPopup(g, tick * 100_000_000L);
		g.dispose();
		return frame;
	}

	private static int changedPixels(BufferedImage a, BufferedImage b)
	{
		int count = 0;
		for (int y = 0; y < a.getHeight(); y++)
		{
			for (int x = 0; x < a.getWidth(); x++)
			{
				if (a.getRGB(x, y) != b.getRGB(x, y))
				{
					count++;
				}
			}
		}
		return count;
	}
}
