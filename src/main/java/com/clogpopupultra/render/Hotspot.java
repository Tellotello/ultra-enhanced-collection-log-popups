package com.clogpopupultra.render;

import java.awt.Rectangle;
import java.util.List;
import java.util.function.DoubleFunction;
import lombok.Value;

/** A hover area on a card, in base coordinates, and the tooltip lines for a point in it. */
@Value
public class Hotspot
{
	Rectangle bounds;
	/** Given the mouse's horizontal position across the area (0..1), the lines to show. */
	DoubleFunction<List<String>> text;
}
