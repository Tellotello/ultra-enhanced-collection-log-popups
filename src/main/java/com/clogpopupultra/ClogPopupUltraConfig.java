package com.clogpopupultra;

import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(ClogPopupUltraConfig.GROUP)
public interface ClogPopupUltraConfig extends Config
{
	String GROUP = "ultra-enhanced-collection-log-popups";
	int MIN_SCALE = 50;
	int MAX_SCALE = 1000;
	String CUSTOM_SOUND = ". Pick 'Custom WAV file...' to use your own. It has to be a WAV: MP3s don't work, convert them first. The first "
		+ CustomSounds.MAX_SECONDS + " seconds play. To change it later, pick another sound and then 'Custom WAV file...' again.";
	String CUSTOM_SOUND_LIST = "customSoundList";
	String NO_CUSTOM_SOUNDS = "None";

	@ConfigSection(name = "Look", description = "Design, size and placement", position = 0)
	String lookSection = "look";

	@ConfigSection(name = "Details", description = "What the popup shows", position = 1)
	String detailSection = "details";

	@ConfigSection(name = "Flair", description = "Effects, cinematic mode, confetti", position = 2)
	String flairSection = "flair";

	@ConfigSection(name = "Rarity tiers", description = "What makes a slot common, rare or legendary", position = 3)
	String raritySection = "rarity";

	@ConfigSection(name = "Sounds", description = "A sound per tier, bundled or your own WAV file", position = 4, closedByDefault = true)
	String soundSection = "sounds";

	@ConfigSection(name = "Colours", description = "Choose a colour for each rarity tier across all designs",
		position = 5, closedByDefault = true)
	String colorSection = "colours";
	String COLOR_HELP = "Accent for this tier in every design. Close the picker to preview the change. "
		+ "Right-click the setting to reset it. Dark colours are lightened for text.";

	// ------------------------------------------------------------------ look

	@ConfigItem(keyName = "preview", name = "Show a preview",
		description = "Pick a tier to show a sample popup right now. Resets itself afterwards.",
		position = 0, section = lookSection)
	default PreviewChoice preview()
	{
		return PreviewChoice.NONE;
	}

	@ConfigItem(keyName = "design", name = "Design",
		description = "Game style: a window like the game's own collection log. Grand showcase: a big stage, the item floating in a rune circle. Grand showcase (classic): the first showcase layout, with the drop and the page in panels either side. Collectible card: a trading card with a foil border. Banner: a compact card with the page's slots. Plaque: a slim minimal bar", position = 1, section = lookSection)
	default Design design()
	{
		return Design.NATIVE;
	}

	@Range(min = MIN_SCALE, max = MAX_SCALE)
	@Units(Units.PERCENT)
	@ConfigItem(keyName = "popupScale", name = "Scale",
		description = "Popup size. 75% suits most clients; 100%, 200% and 300% use the game's own font sizes exactly (sharpest). Capped only by your game window. "
			+ "Holding Alt and dragging an edge of the popup changes this too; reopen these settings to see the new number.",
		position = 3, section = lookSection)
	default int scale()
	{
		return 75;
	}

	@ConfigItem(keyName = "fillScreen", name = "Fill screen",
		description = "Make the popup as big as your game window allows. Overrides Scale.",
		position = 4, section = lookSection)
	default boolean fillScreen()
	{
		return false;
	}

	@ConfigItem(keyName = "placement", name = "Position",
		description = "Where on screen the popup sits. To put it anywhere else, show a preview, hold Alt and drag it. "
			+ "Alt + right-click on it, or changing this setting, puts it back.",
		position = 5, section = lookSection)
	default Anchor anchor()
	{
		return Anchor.TOP;
	}

	@Range(min = 2, max = 60)
	@Units(Units.SECONDS)
	@ConfigItem(keyName = "duration", name = "Duration", description = "How long each popup stays on screen",
		position = 6, section = lookSection)
	default int duration()
	{
		return 8;
	}

	@ConfigItem(keyName = "animateReveal", name = "Type-in reveal",
		description = "Type the name in and count the numbers up as the popup opens. Off (default) draws the popup complete "
			+ "from its first frame, so screenshots taken by other plugins (Dink, Screenshot) always show all of it.",
		position = 7, section = lookSection)
	default boolean animateReveal()
	{
		return false;
	}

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
		description = "Hovering the popup shows details for slots, the rate and the luck chart. They wait until screenshots of "
			+ "the new slot have been taken (2 seconds, or until the game's own popup has opened if it's on), so those stay "
			+ "clean. Previews also pause while hovered.",
		position = 3, section = detailSection)
	default boolean hoverDetails()
	{
		return true;
	}

	@ConfigItem(keyName = "clickToClose", name = "Click to close",
		description = "Left-click the popup to close it early. That click stays with the popup, so it never walks or attacks "
			+ "something hidden behind it. For about the first 2 seconds it goes to the game instead and the popup stays, so "
			+ "screenshots have it; if something is attacking you, it closes right away. Clicks anywhere else go to the game "
			+ "as usual.",
		position = 4, section = detailSection)
	default boolean clickToClose()
	{
		return true;
	}

	@ConfigItem(keyName = "fadeOnDamage", name = "Fade when hit",
		description = "Getting hit in a fight while a popup shows, or just before it opens, fades it right down and lets every "
			+ "click through to the game, so it never gets in the way. Only while a monster or player is still attacking you: "
			+ "a dead boss's last hits, falling rocks, poison and venom don't count, and raid slots never fade. Off: the popup "
			+ "stays as it is.",
		position = 5, section = detailSection)
	default boolean fadeOnDamage()
	{
		return true;
	}

	@ConfigItem(keyName = "hideChambersDrops", name = "Hide Chambers drops",
		description = "Chambers of Xeric announces drops as Olm dies, before you open the chest. On: they stay a surprise until "
			+ "you open it (or leave the raid). The popup waits, the game's own popup stays hidden, and chat shows ??? instead "
			+ "of the item, for your whole team. With collection log screenshots enabled, RuneLite saves an extra shot "
			+ "when the popup appears. Off: everything shows right away.",
		position = 6, section = detailSection)
	default boolean hideChambersDrops()
	{
		return true;
	}

	// ------------------------------------------------------------------ flair

	@Range(max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(keyName = "effects", name = "Effects",
		description = "Glow, rays, sparkles and the rune circle. 0 also stops all motion: no pop-in, floating item, type-in, "
			+ "confetti or dimming.",
		position = 0, section = flairSection)
	default int effects()
	{
		return 100;
	}

	@ConfigItem(keyName = "cinematicTier", name = "Cinematic from",
		description = "From this tier up, the game dims slightly and the screen edges fade darker while the popup shows", position = 1, section = flairSection)
	default TierThreshold cinematicFrom()
	{
		return TierThreshold.LEGENDARY;
	}

	@ConfigItem(keyName = "confetti", name = "Confetti", description = "Confetti when a page is completed or a pet arrives",
		position = 2, section = flairSection)
	default boolean confetti()
	{
		return true;
	}

	// ------------------------------------------------------------------ rarity

	@ConfigItem(keyName = "rarityBasis", name = "Based on",
		description = "GE value, else drop rate: its Grand Exchange price, or its drop rate when it has none (untradeables). "
			+ "In this default mode, select untradeable milestones such as the Infernal cape and raid dusts get a higher tier. "
			+ "Drop rate: how rare the drop is per kill. Value: its price, high alchemy when untradeable. "
			+ "Rarer of both: whichever ranks higher. Pets are always the Pet tier.",
		position = 0, section = raritySection)
	default RarityBasis rarityBasis()
	{
		return RarityBasis.VALUE_FIRST;
	}

	@ConfigItem(keyName = "rateUncommon", name = "Uncommon from 1/", description = "Drop rate at which a slot is Uncommon",
		position = 1, section = raritySection)
	default int rateUncommon()
	{
		return 100;
	}

	@ConfigItem(keyName = "rateRare", name = "Rare from 1/", description = "Drop rate at which a slot is Rare", position = 2,
		section = raritySection)
	default int rateRare()
	{
		return 250;
	}

	@ConfigItem(keyName = "rateVeryRare", name = "Very rare from 1/", description = "Drop rate at which a slot is Very rare",
		position = 3, section = raritySection)
	default int rateVeryRare()
	{
		return 600;
	}

	@ConfigItem(keyName = "rateLegendary", name = "Legendary from 1/", description = "Drop rate at which a slot is Legendary",
		position = 4, section = raritySection)
	default int rateLegendary()
	{
		return 1500;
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

	// ------------------------------------------------------------------ colours

	@ConfigItem(keyName = "editColor", name = "Live editor", position = -1, section = colorSection,
		description = "Pick a tier to see a silent popup while you drag. Close the picker to save. "
			+ "Reopen settings to refresh the colour swatch.")
	default ColorChoice editColor()
	{
		return ColorChoice.NONE;
	}

	@ConfigItem(keyName = "colorCommon", name = "Common", description = COLOR_HELP, position = 0, section = colorSection)
	default Color colorCommon()
	{
		return RarityTier.COMMON.getPrimary();
	}

	@ConfigItem(keyName = "colorUncommon", name = "Uncommon", description = COLOR_HELP, position = 1, section = colorSection)
	default Color colorUncommon()
	{
		return RarityTier.UNCOMMON.getPrimary();
	}

	@ConfigItem(keyName = "colorRare", name = "Rare", description = COLOR_HELP, position = 2, section = colorSection)
	default Color colorRare()
	{
		return RarityTier.RARE.getPrimary();
	}

	@ConfigItem(keyName = "colorVeryRare", name = "Very rare", description = COLOR_HELP, position = 3, section = colorSection)
	default Color colorVeryRare()
	{
		return RarityTier.VERY_RARE.getPrimary();
	}

	@ConfigItem(keyName = "colorLegendary", name = "Legendary", description = COLOR_HELP, position = 4, section = colorSection)
	default Color colorLegendary()
	{
		return RarityTier.LEGENDARY.getPrimary();
	}

	@ConfigItem(keyName = "colorPet", name = "Pet", description = COLOR_HELP, position = 5, section = colorSection)
	default Color colorPet()
	{
		return RarityTier.PET.getPrimary();
	}

	// ------------------------------------------------------------------ sounds

	@ConfigItem(keyName = "sounds", name = "Play sounds", description = "Play a sound with each popup", position = 0,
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

	@ConfigItem(keyName = "tierSoundCommon", name = "Common", description = "Sound for Common" + CUSTOM_SOUND, position = 2, section = soundSection)
	default Sound soundCommon()
	{
		return Sound.HARP_CHIME;
	}

	@ConfigItem(keyName = "tierSoundUncommon", name = "Uncommon", description = "Sound for Uncommon" + CUSTOM_SOUND, position = 3, section = soundSection)
	default Sound soundUncommon()
	{
		return Sound.HARP_AND_BELL;
	}

	@ConfigItem(keyName = "tierSoundRare", name = "Rare", description = "Sound for Rare" + CUSTOM_SOUND, position = 4, section = soundSection)
	default Sound soundRare()
	{
		return Sound.HARP_ARPEGGIO;
	}

	@ConfigItem(keyName = "tierSoundVeryRare", name = "Very rare", description = "Sound for Very rare" + CUSTOM_SOUND, position = 5,
		section = soundSection)
	default Sound soundVeryRare()
	{
		return Sound.GLISSANDO;
	}

	@ConfigItem(keyName = "legendaryTierSound", name = "Legendary", description = "Sound for Legendary" + CUSTOM_SOUND, position = 6,
		section = soundSection)
	default Sound soundLegendary()
	{
		return Sound.ORCHESTRAL_CRESCENDO;
	}

	@ConfigItem(keyName = "petTierSound", name = "Pet", description = "Sound for pets" + CUSTOM_SOUND, position = 7, section = soundSection)
	default Sound soundPet()
	{
		return Sound.GRAND_PIANO;
	}

	@ConfigItem(keyName = CUSTOM_SOUND_LIST, name = "Your WAV files", description = "Which file each tier set to 'Custom WAV "
		+ "file...' plays. Just a list: typing here changes nothing, and the plugin puts the real list back. After picking a "
		+ "file, reopen these settings to see it here.", position = 8, section = soundSection)
	default String customSoundList()
	{
		return NO_CUSTOM_SOUNDS;
	}

	// ------------------------------------------------------------------ enums

	enum Design
	{
		NATIVE("Game style"),
		SHOWCASE("Grand showcase"),
		CLASSIC_SHOWCASE("Grand showcase (classic)"),
		CARD("Collectible card"),
		BANNER("Banner"),
		PLAQUE("Plaque");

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
		VALUE_FIRST("GE value, else drop rate"),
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

	enum ColorChoice
	{
		NONE(null, ""),
		COMMON(RarityTier.COMMON, "colorCommon"),
		UNCOMMON(RarityTier.UNCOMMON, "colorUncommon"),
		RARE(RarityTier.RARE, "colorRare"),
		VERY_RARE(RarityTier.VERY_RARE, "colorVeryRare"),
		LEGENDARY(RarityTier.LEGENDARY, "colorLegendary"),
		PET(RarityTier.PET, "colorPet");

		final RarityTier tier;
		final String key;

		ColorChoice(RarityTier tier, String key)
		{
			this.tier = tier;
			this.key = key;
		}

		@Override
		public String toString()
		{
			return tier == null ? "-" : tier.getLabel();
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
