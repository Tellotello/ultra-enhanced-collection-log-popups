package com.clogpopupultra;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(ClogPopupUltraConfig.GROUP)
public interface ClogPopupUltraConfig extends Config
{
	String GROUP = "collection-log-popup-ultra";

	@ConfigSection(name = "Look", description = "Design, size and placement", position = 0)
	String lookSection = "look";

	@ConfigSection(name = "Details", description = "What the popup shows", position = 1)
	String detailSection = "details";

	@ConfigSection(name = "Flair", description = "Effects, cinematic mode, confetti", position = 2)
	String flairSection = "flair";

	@ConfigSection(name = "Rarity tiers", description = "What makes a slot common, rare or legendary", position = 3)
	String raritySection = "rarity";

	@ConfigSection(name = "Sounds", description = "Game sound effects per tier", position = 4, closedByDefault = true)
	String soundSection = "sounds";

	// ------------------------------------------------------------------ look

	@ConfigItem(keyName = "preview", name = "Show a preview",
		description = "Pick a tier to show a sample popup right now. Resets itself afterwards.",
		position = 0, section = lookSection)
	default PreviewChoice preview()
	{
		return PreviewChoice.NONE;
	}

	@ConfigItem(keyName = "design", name = "Design", description = "The popup's layout", position = 1, section = lookSection)
	default Design design()
	{
		return Design.SHOWCASE;
	}

	@ConfigItem(keyName = "sizeMode", name = "Size mode",
		description = "Scale: a fixed percentage of the design's size. Fit screen: a share of your game window.",
		position = 2, section = lookSection)
	default SizeMode sizeMode()
	{
		return SizeMode.FIT_SCREEN;
	}

	@Range(min = 20, max = 1000)
	@Units(Units.PERCENT)
	@ConfigItem(keyName = "scale", name = "Scale", description = "Size when Size mode is Scale. No upper cap besides your screen.",
		position = 3, section = lookSection)
	default int scale()
	{
		return 100;
	}

	@Range(min = 20, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(keyName = "screenShare", name = "Screen share",
		description = "When Size mode is Fit screen: how much of the game window the popup may fill. 100 fills it.",
		position = 4, section = lookSection)
	default int screenShare()
	{
		return 72;
	}

	@ConfigItem(keyName = "anchor", name = "Position", description = "Where on screen the popup sits", position = 5,
		section = lookSection)
	default Anchor anchor()
	{
		return Anchor.CENTER;
	}

	@Range(min = 2, max = 60)
	@Units(Units.SECONDS)
	@ConfigItem(keyName = "duration", name = "Duration", description = "How long each popup stays on screen",
		position = 6, section = lookSection)
	default int duration()
	{
		return 8;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(keyName = "backgroundOpacity", name = "Background opacity", description = "Opacity of the card backgrounds",
		position = 7, section = lookSection)
	default int backgroundOpacity()
	{
		return 100;
	}

	@ConfigItem(keyName = "smoothIcons", name = "Smooth item icons",
		description = "Round off the pixel staircases when upscaling item sprites. Off keeps them blocky.",
		position = 8, section = lookSection)
	default boolean smoothIcons()
	{
		return true;
	}

	@ConfigItem(keyName = "hideGamePopup", name = "Hide the game's popup",
		description = "Hide the game's own small collection log notification while this one shows. "
			+ "The game setting can stay on, so screenshots still work.",
		position = 9, section = lookSection)
	default boolean hideGamePopup()
	{
		return true;
	}

	// ------------------------------------------------------------------ details

	@ConfigItem(keyName = "showSignature", name = "Name and world line",
		description = "A signature line with your character name, world, date and time", position = 0,
		section = detailSection)
	default boolean showSignature()
	{
		return true;
	}

	@ConfigItem(keyName = "showSession", name = "Trip stats", description = "Kills and time this trip, kills since your last slot",
		position = 1, section = detailSection)
	default boolean showSession()
	{
		return true;
	}

	@ConfigItem(keyName = "showRecords", name = "Personal records",
		description = "Remember your rarest slots and celebrate a new rarest ever", position = 2, section = detailSection)
	default boolean showRecords()
	{
		return true;
	}

	@ConfigItem(keyName = "hoverDetails", name = "Hover details",
		description = "Hovering the popup pauses it and shows details for slots and the luck chart. Never takes clicks.",
		position = 3, section = detailSection)
	default boolean hoverDetails()
	{
		return true;
	}

	// ------------------------------------------------------------------ flair

	@Range(max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(keyName = "effects", name = "Effects", description = "Glow, rays, sparkles and the rune circle. 0 turns them off.",
		position = 0, section = flairSection)
	default int effects()
	{
		return 100;
	}

	@ConfigItem(keyName = "cinematicFrom", name = "Cinematic from",
		description = "From this tier up, the screen dims and letterbox bars slide in", position = 1, section = flairSection)
	default TierThreshold cinematicFrom()
	{
		return TierThreshold.VERY_RARE;
	}

	@ConfigItem(keyName = "confetti", name = "Confetti", description = "Confetti when a page is completed or a pet arrives",
		position = 2, section = flairSection)
	default boolean confetti()
	{
		return true;
	}

	// ------------------------------------------------------------------ rarity

	@ConfigItem(keyName = "rarityBasis", name = "Based on",
		description = "Drop rate: how rare the drop is per kill. Value: its price. Rarer of both: whichever ranks higher. "
			+ "Pets are always the Pet tier.",
		position = 0, section = raritySection)
	default RarityBasis rarityBasis()
	{
		return RarityBasis.DROP_RATE;
	}

	@ConfigItem(keyName = "rateUncommon", name = "Uncommon from 1/", description = "Drop rate at which a slot is Uncommon",
		position = 1, section = raritySection)
	default int rateUncommon()
	{
		return 50;
	}

	@ConfigItem(keyName = "rateRare", name = "Rare from 1/", description = "Drop rate at which a slot is Rare", position = 2,
		section = raritySection)
	default int rateRare()
	{
		return 500;
	}

	@ConfigItem(keyName = "rateVeryRare", name = "Very rare from 1/", description = "Drop rate at which a slot is Very rare",
		position = 3, section = raritySection)
	default int rateVeryRare()
	{
		return 2000;
	}

	@ConfigItem(keyName = "rateLegendary", name = "Legendary from 1/", description = "Drop rate at which a slot is Legendary",
		position = 4, section = raritySection)
	default int rateLegendary()
	{
		return 8000;
	}

	@ConfigItem(keyName = "valueUncommon", name = "Uncommon from gp", description = "Value at which a slot is Uncommon",
		position = 5, section = raritySection)
	default int valueUncommon()
	{
		return 100_000;
	}

	@ConfigItem(keyName = "valueRare", name = "Rare from gp", description = "Value at which a slot is Rare", position = 6,
		section = raritySection)
	default int valueRare()
	{
		return 1_000_000;
	}

	@ConfigItem(keyName = "valueVeryRare", name = "Very rare from gp", description = "Value at which a slot is Very rare",
		position = 7, section = raritySection)
	default int valueVeryRare()
	{
		return 10_000_000;
	}

	@ConfigItem(keyName = "valueLegendary", name = "Legendary from gp", description = "Value at which a slot is Legendary",
		position = 8, section = raritySection)
	default int valueLegendary()
	{
		return 100_000_000;
	}

	// ------------------------------------------------------------------ sounds

	@ConfigItem(keyName = "sounds", name = "Play sounds", description = "Play a game sound effect with each popup", position = 0,
		section = soundSection)
	default boolean sounds()
	{
		return true;
	}

	@Range(max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(keyName = "soundVolume", name = "Volume", description = "Sound volume", position = 1, section = soundSection)
	default int soundVolume()
	{
		return 70;
	}

	@ConfigItem(keyName = "soundCommon", name = "Common", description = "Sound for Common", position = 2, section = soundSection)
	default GameSound soundCommon()
	{
		return GameSound.CRYSTAL_CHIME;
	}

	@ConfigItem(keyName = "soundUncommon", name = "Uncommon", description = "Sound for Uncommon", position = 3, section = soundSection)
	default GameSound soundUncommon()
	{
		return GameSound.CRYSTAL_CHIME_HIGH;
	}

	@ConfigItem(keyName = "soundRare", name = "Rare", description = "Sound for Rare", position = 4, section = soundSection)
	default GameSound soundRare()
	{
		return GameSound.PUZZLE_COMPLETE;
	}

	@ConfigItem(keyName = "soundVeryRare", name = "Very rare", description = "Sound for Very rare", position = 5,
		section = soundSection)
	default GameSound soundVeryRare()
	{
		return GameSound.FANFARE;
	}

	@ConfigItem(keyName = "soundLegendary", name = "Legendary", description = "Sound for Legendary", position = 6,
		section = soundSection)
	default GameSound soundLegendary()
	{
		return GameSound.FIREWORKS;
	}

	@ConfigItem(keyName = "soundPet", name = "Pet", description = "Sound for pets", position = 7, section = soundSection)
	default GameSound soundPet()
	{
		return GameSound.CHEER;
	}

	// ------------------------------------------------------------------ enums

	enum Design
	{
		SHOWCASE("Grand showcase"),
		RELIC_CARD("Relic card"),
		BANNER("Broadcast banner"),
		LOG_PAGE("Log page"),
		LUCK_REPORT("Luck report");

		private final String label;

		Design(String label)
		{
			this.label = label;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum SizeMode
	{
		SCALE("Scale"),
		FIT_SCREEN("Fit screen");

		private final String label;

		SizeMode(String label)
		{
			this.label = label;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum Anchor
	{
		TOP("Top"),
		CENTER("Centre"),
		BOTTOM("Bottom");

		private final String label;

		Anchor(String label)
		{
			this.label = label;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum RarityBasis
	{
		DROP_RATE("Drop rate"),
		VALUE("Value"),
		RARER_OF_BOTH("Rarer of both");

		private final String label;

		RarityBasis(String label)
		{
			this.label = label;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum TierThreshold
	{
		OFF("Off", Integer.MAX_VALUE),
		RARE("Rare", 2),
		VERY_RARE("Very rare", 3),
		LEGENDARY("Legendary", 4),
		PET("Pets only", 5);

		private final String label;
		final int level;

		TierThreshold(String label, int level)
		{
			this.label = label;
			this.level = level;
		}

		public boolean includes(RarityTier t)
		{
			return t.getLevel() >= level;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum PreviewChoice
	{
		NONE("-"),
		RANDOM("Random"),
		COMMON("Common"),
		UNCOMMON("Uncommon"),
		RARE("Rare"),
		VERY_RARE("Very rare"),
		LEGENDARY("Legendary"),
		PET("Pet");

		private final String label;

		PreviewChoice(String label)
		{
			this.label = label;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}
}
