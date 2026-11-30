package com.clogpopupultra;

import lombok.Getter;

/**
 * The bundled sounds (from freesound.org, credited in the README), converted to small mono WAVs.
 */
@Getter
public enum Sound
{
	NONE("None", null),
	COMPLETED("Completed chime", "common.wav"),
	COLLECTED("Collected item", "uncommon.wav"),
	MAGICAL("Magical sparkle", "rare.wav"),
	FANFARE("Brass fanfare", "very_rare.wav"),
	LEVEL_WIN("Victory jingle", "pet.wav");

	private final String label;
	private final String file;

	Sound(String label, String file)
	{
		this.label = label;
		this.file = file;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
