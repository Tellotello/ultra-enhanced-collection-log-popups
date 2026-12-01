package com.clogpopupultra.render;

import java.awt.Font;
import lombok.Builder;
import lombok.Value;

/** Fonts and options shared by every design. */
@Value
@Builder
public class Style
{
	/** RuneScape Bold, the game's own title font. */
	Font bold;
	/** RuneScape Plain 12. */
	Font plain;
	/** RuneScape Small. */
	Font small;
	/** Smooth (EPX) icon upscaling instead of blocky pixels. */
	boolean smoothIcons;
	/** 0-100, how opaque the card background is. */
	int backgroundOpacity;

	public Font bold(float size)
	{
		return Gfx.derived(bold, size);
	}

	public Font plain(float size)
	{
		return Gfx.derived(plain, size);
	}

	public Font small(float size)
	{
		return Gfx.derived(small, size);
	}
}
