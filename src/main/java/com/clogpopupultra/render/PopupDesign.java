package com.clogpopupultra.render;

import com.clogpopupultra.model.PopupModel;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Shape;

/**
 * A popup layout. Designs paint at their base size in base coordinates; {@link LiveCard} scales and caches them.
 * <p>
 * A design is painted in two layers: a background that never changes (painted once) and content, which may animate
 * for {@link #revealSeconds()} after opening (counters ticking up, bars filling). Once the reveal ends both layers are
 * flattened into one image, so a popup costs a single image draw per frame from then on.
 */
public interface PopupDesign
{
	/** Base size of the card for this model, in pixels at 100% scale. */
	int width(PopupModel m);

	int height(PopupModel m);

	/** Paints the static card (everything, for designs without a reveal). */
	void paint(Graphics2D g, PopupModel m, Style style);

	/** Painted once, under the content. */
	default void paintBackground(Graphics2D g, PopupModel m, Style style)
	{
	}

	/**
	 * Paints the content at a point of its reveal.
	 *
	 * @param reveal 0 at opening, 1 when settled
	 */
	default void paintContent(Graphics2D g, PopupModel m, Style style, float reveal)
	{
		paint(g, m, style);
	}

	/** How long the content animates after opening; 0 for a static card. */
	default float revealSeconds()
	{
		return 0;
	}

	/**
	 * Whether the item icon is drawn live by the overlay (floating, with a reflection) instead of being painted into
	 * the card. If so, {@link #heroScale()} gives its upscale factor.
	 */
	default boolean liveHero()
	{
		return false;
	}

	default int heroScale()
	{
		return 4;
	}

	/** Extra ambient effects (rune circle, aurora, dust) on top of the tier effects. */
	default boolean grandEffects()
	{
		return false;
	}

	/** Hover areas with tooltips, in base coordinates. */
	default java.util.List<Hotspot> hotspots(PopupModel m)
	{
		return java.util.Collections.emptyList();
	}

	/** Card outline in base coordinates. */
	Shape outline(PopupModel m);

	/** Centre of the item icon in base coordinates. */
	Point iconCenter(PopupModel m);

	/** Radius of the icon area in base coordinates. */
	int iconRadius(PopupModel m);
}
