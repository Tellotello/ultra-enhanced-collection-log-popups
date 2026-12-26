# Ultra Enhanced Collection Log Popups

Celebrate each new collection log slot with a popup showing the item, your kill count and your progress on the page.

**Try it without a drop.** Open the plugin settings in RuneLite, expand **Look** and choose a tier under
**Show a preview**. Hover over the preview to pause it and inspect the slots, drop rate and luck chart.

## Choose a design

| Design | What you'll see |
| --- | --- |
| **Game style** (default) | A window like the in-game collection log, with the new item and its page of slots. |
| **Grand showcase** | The item floats above a pedestal inside a rotating rune circle, with your kill count and GE value below. |
| **Grand showcase (classic)** | The item sits between two panels showing drop details and page progress. |
| **Collectible card** | A trading card with a foil border in the item's rarity colour. |
| **Banner** | A compact popup with a row of slots from the page. |
| **Plaque** | A slim bar that leaves most of the game visible. |

## Controls

- **Move or resize** a preview with **Alt + drag**. Drag an edge to resize or the middle to move.
- **Alt + right-click** restores your **Position** setting. The popup centres on the game view in fixed mode and Fixed Resizable Hybrid.
- **Scale** starts at 75%. Try 100%, 200% or 300% for sharp game fonts, or use **Fill screen**.
- **Left-click** to close. For about two seconds, clicks pass through to the game so RuneLite and Dink can take screenshots.
  If something is attacking you, you can close the popup right away.
- **Fade when hit** dims the popup when you take damage in a fight and lets clicks through.
  Raid slots, poison, venom and a dead boss's final hit are exempt.

## Customise the celebration

- Find **Colours** at the bottom of settings. Choose a tier in **Live editor** for a silent preview as you drag.
  Close the picker to save. The preview fades a second later. Reopen settings to refresh the swatch.
  You can also click a swatch to pick a colour directly or right-click the setting to reset it.
- Under **Sounds**, choose a sound for each tier. Select **Custom WAV file...** to use your own.
  Convert MP3s to WAV first. The plugin copies up to 30 seconds to `.runelite/plugin-data/ultra-enhanced-collection-log-popups`.
  **Your WAV files** lists the file each tier uses.
- **Flair** controls glow, light rays, sparkles, cinematic dimming and confetti for pets and completed pages.
  Set **Effects** to 0 for a still popup that simply fades out.

### Rarity tiers

The six tiers are **Common**, **Uncommon**, **Rare**, **Very rare**, **Legendary** and **Pet**.
By default, the plugin uses GE value for tradeable items and drop rate for untradeables. Under **Rarity tiers**,
you can change the thresholds or use drop rate, value or the rarer of the two.

In the default mode, the Infernal cape, Dizana's quiver and both raid dusts get a Legendary celebration.
The Fire cape and Menaphite ornament kit get at least Very rare. These upgrades leave the drop rate and luck calculation unchanged.

## Read your popup

- **Luck** estimates the percentage of players who would have the item by your kill count at the displayed drop rate.
- **Progress** highlights your new slot and tracks the page, tab and full log. Seeing `?` on a page?
  Open your collection log and click **Search** once so the plugin can learn which slots you already have.
- **Trip stats** show your time and kills from the second kill onwards. Raid trips start with your first raid.
  You can also see how many kills you went between new slots on the same page.
- **Personal records** celebrate your rarest drop so far. Clue rewards and guaranteed drops are excluded.

## Chambers of Xeric

- **Hide Chambers drops** shows `???` in chat and delays the popup until you open the chest or leave the raid.
  Turn it off to see the drop when Olm dies.
- Enable **Screenshot collection log entries** in RuneLite's **Screenshot** plugin to save a second image
  in **Collection Log** when you open the chest. You keep the original screenshot too.

## How it works

- New slots are detected from the game's chat line "New item added to your collection log" or from the game's own
  popup, so it works with either game setting on.
- The structure of the collection log (tabs, pages and items) is read from the game cache, so new content works on
  release day. Kill counts come from the game's chat messages; log and tab totals from the game's own counters.
- The plugin remembers the pages you open and every new slot you unlock. For pages it hasn't seen, it shows
  `?` and skips the slot shading until it can account for every item you've obtained on that tab.
- Drop rates come from a table bundled with the plugin, generated from the
  [Old School RuneScape Wiki](https://oldschool.runescape.wiki/) drop tables (CC BY-NC-SA 3.0). When several monsters drop an
  item, the popup shows the rate for the monster you killed, or a range if the source is unclear.
- For raid uniques, the plugin multiplies your chance of getting a purple by the item's share of the purple table.
  In **Chambers of Xeric**, team points determine the purple roll and your share of the points determines your chance
  of receiving it. **Tombs of Amascut** uses your raid level and about 20,000 points. **Theatre of Blood** assumes a
  four-player team. A `~` marks an estimate. Hover over the rate for the calculation.
- **Raid luck** assumes the same odds on every run. The plugin doesn't track past points or raid levels.
  Other rewards such as ornament kits, dust, jewels and Lil' Zik use the wiki's rate per completion.
- Fortis Colosseum rewards show the chance per full run: the chest rolls after every wave, so all twelve waves'
  rolls are combined. The count is your Sol Heredit kill count.
- Doom of Mokhaiotl uniques show the chance across the delve levels your run cleared, read from the game's
  "Delve level" lines: every level rolls, at better odds the deeper it is.
- Nothing is sent over the network.

### Screenshots and other plugins

- **Hide the game's popup** leaves chat messages and notifications available to Dink and other loot loggers.
- By default the popup shows the full item name and numbers immediately. With **Type-in reveal** on,
  screenshots may catch the text halfway through the animation.

This is an independent plugin. It has no affiliation with Collection Log Popup Enhanced and shares no code with it.

## Credits

The harp, bell, sparkle and fanfare sounds are synthesized for this plugin; the generator is in
`src/test/java/com/clogpopupultra/sound/SoundSynth.java`. The alternative jingles are from Kenney's
[Music Jingles](https://kenney.nl/assets/music-jingles) (CC0).

The orchestral and choir sounds are from [freesound.org](https://freesound.org), all CC0, cut and converted to mono
22 kHz:

| Sound | Source |
|---|---|
| Orchestral crescendo | [Orchestral crescendo](https://freesound.org/people/nolhananas/sounds/683770/) by nolhananas |
| Epic brass | [Level Up Epic Brass](https://freesound.org/people/Qvantor/sounds/878597/) by Qvantor |
| Epic horn | [Epic Horn](https://freesound.org/people/kendog88/sounds/215748/) by kendog88 |
| Cinematic swell | [Movie Swell 2](https://freesound.org/people/jordivburgel/sounds/218524/) by jordivburgel |
| Triumphant strings | [Congrats! 2](https://freesound.org/people/nomiqbomi/sounds/578572/) by nomiqbomi |
| Grand piano | [Powerful Beautiful piano](https://freesound.org/people/Altum_Woods/sounds/640216/) by Altum_Woods |
| Violin solo | [Orchestral Score - Violin Solo 1](https://freesound.org/people/WelvynZPorterSamples/sounds/621852/) by WelvynZPorterSamples |
| Divine choir | [Holy Light Spell](https://freesound.org/people/Qvantor/sounds/880764/) by Qvantor |
| Angelic fanfare | [Angelic Fanfare 1](https://freesound.org/people/qubodup/sounds/812467/) by qubodup |
