package com.clogpopupultra;

import lombok.Getter;

/**
 * Bundled sounds: six synthesized for this plugin (see SoundSynth in the tests), three choir pieces from freesound.org
 * (CC0, credited in the README) and six of Kenney's "Music Jingles" (CC0). All are small mono WAVs.
 */
@Getter
public enum Sound
{
	NONE("None", null),
	HARP_CHIME("Harp chime", "common.wav"),
	HARP_AND_BELL("Harp and bell", "uncommon.wav"),
	HARP_ARPEGGIO("Harp arpeggio", "rare.wav"),
	GLISSANDO("Glissando shimmer", "very_rare.wav"),
	FANFARE("Royal fanfare", "legendary.wav"),
	MUSIC_BOX("Music box", "pet.wav"),
	DIVINE_CHOIR("Divine choir", "divine_choir.wav"),
	ANGELIC_FANFARE("Angelic fanfare", "angelic_fanfare.wav"),
	ANGELIC_FLOURISH("Angelic flourish", "angelic_flourish.wav"),
	PIZZICATO_FLOURISH("Pizzicato flourish", "pizzicato_flourish.wav"),
	PIZZICATO_RISE("Pizzicato rise", "pizzicato_rise.wav"),
	STEEL_FLOURISH("Steel drum flourish", "steel_flourish.wav"),
	STEEL_SHINE("Steel drum shine", "steel_shine.wav"),
	RETRO_VICTORY("8-bit victory", "retro_victory.wav"),
	ORCHESTRA_HIT("Orchestra hit", "orchestra_hit.wav");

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
