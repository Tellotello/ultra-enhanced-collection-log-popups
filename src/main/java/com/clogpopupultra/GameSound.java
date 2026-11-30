package com.clogpopupultra;

import lombok.Getter;
import net.runelite.api.gameval.SoundEffectID;

/** A short list of the game's own celebratory sound effects, so no audio files ship with the plugin. */
@Getter
public enum GameSound
{
	NONE("None", -1),
	CRYSTAL_CHIME("Crystal chime", SoundEffectID.ALTAR_CRYSTAL_CHIME_1),
	CRYSTAL_CHIME_HIGH("Crystal chime (high)", SoundEffectID.ALTAR_CRYSTAL_CHIME_3),
	WIND_CHIMES("Wind chimes", SoundEffectID.WINDCHIMES_1),
	CORRECT_ANSWER("Correct answer", SoundEffectID._100_QUESTION_CORRECT),
	PUZZLE_COMPLETE("Puzzle complete", SoundEffectID.ANMA_PUZZLE_COMPLETE),
	TELEPORT("Teleport", SoundEffectID.TELEPORT_ALL),
	FANFARE("Fanfare", SoundEffectID.FANFARE),
	FIREWORKS("Fireworks", SoundEffectID.FIREWORK),
	HORN("Barbarian horn", SoundEffectID.BARBASSAULT_HORN),
	CHEER("Crowd cheer", SoundEffectID.GOBLIN_CROWD_CHEER);

	private final String label;
	private final int id;

	GameSound(String label, int id)
	{
		this.label = label;
		this.id = id;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
