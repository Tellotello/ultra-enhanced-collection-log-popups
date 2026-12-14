package com.clogpopupultra;

import com.clogpopupultra.ClogPopupUltraConfig.Anchor;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class PlacementTest
{
	@Test
	public void centredInTheGameViewNotTheWindow()
	{
		// Resizable: the game view is the whole window.
		assertEquals(new Point(700, 50), PopupOverlay.placed(Anchor.TOP, new Rectangle(0, 0, 1900, 1000), 500, 400, 90));
		// Fixed Resizable Hybrid: a 249 px side panel on the right takes its width off the game view.
		assertEquals(new Point(575, 50), PopupOverlay.placed(Anchor.TOP, new Rectangle(0, 0, 1651, 1000), 500, 400, 90));
		assertEquals(new Point(575, 300), PopupOverlay.placed(Anchor.CENTER, new Rectangle(0, 0, 1651, 1000), 500, 400, 90));
		assertEquals(new Point(575, 520), PopupOverlay.placed(Anchor.BOTTOM, new Rectangle(0, 0, 1651, 1000), 500, 400, 90));
		// Fixed mode: the game view starts 4 px in.
		assertEquals(new Point(60, 71), PopupOverlay.placed(Anchor.CENTER, new Rectangle(4, 4, 512, 334), 400, 200, 0));
	}

	@Test
	public void movedPopupsStayInTheWindow()
	{
		assertEquals(new Point(300, 200), PopupOverlay.onScreen(300, 200, 500, 400, 1900, 1000));
		assertEquals(new Point(1400, 600), PopupOverlay.onScreen(1800, 990, 500, 400, 1900, 1000));
		assertEquals(new Point(0, 0), PopupOverlay.onScreen(-20, -5, 500, 400, 1900, 1000));
		// Larger than the window: from the top left.
		assertEquals(new Point(0, 0), PopupOverlay.onScreen(40, 40, 900, 700, 765, 503));
	}

	@Test
	public void draggingAnEdgeSetsTheScale()
	{
		final Dimension from = new Dimension(600, 400);
		assertEquals(75, PopupOverlay.draggedPercent(from, 0.75f, from, 3f));
		// A side edge, the bottom edge, and a corner, where the side that changed most decides.
		assertEquals(100, PopupOverlay.draggedPercent(from, 0.75f, new Dimension(800, 400), 3f));
		assertEquals(60, PopupOverlay.draggedPercent(from, 0.75f, new Dimension(600, 320), 3f));
		assertEquals(150, PopupOverlay.draggedPercent(from, 0.75f, new Dimension(1200, 500), 3f));
		// Never below the setting's minimum or past the game window.
		assertEquals(50, PopupOverlay.draggedPercent(from, 0.75f, new Dimension(32, 400), 3f));
		assertEquals(120, PopupOverlay.draggedPercent(from, 0.75f, new Dimension(1800, 400), 1.2f));
	}
}
