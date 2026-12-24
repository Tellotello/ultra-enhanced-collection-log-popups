# Ultra Enhanced Collection Log Popups

A huge, detailed, animated popup for every new collection log slot.

An independent plugin: it is not affiliated with, and shares no code with, Collection Log Popup Enhanced.

- **Six designs**: *Game style* (the default: a window like the game's own collection log, with the facts and the
  page's slots), *Grand showcase* (a stage: the item floating over a pedestal inside a turning rune circle, the kill
  count and GE value as the headline), *Grand showcase (classic)* (the first showcase layout, with the drop and the
  page in panels either side of the item), *Collectible card* (a trading card with a foil border in the tier's colours),
  *Banner* (a compact card with the page's slots) and *Plaque* (a slim minimal bar). Hover any of them for the details.
- **Kill count** at the moment of the drop, front and centre.
- **The drop**: its rate, how lucky you were (luck meter, the share of players who'd have it by your kill count, a
  curve to hover over), kills early or past the rate, and kills since your last slot from that page.
- **The page**: every slot on the item's log page with the new one glowing, and your progress on it (a ? until the plugin
  has seen that page in your log, or knows every slot you have on that tab).
- **Milestones**: your progress on the whole collection log and on the tab.
- **This trip**: kills and time since you started on this boss this session, from the second kill on. Raids count from
  the start of your first one.
- **Personal records**: celebrates a new rarest slot (by drop rate; clue rewards and guaranteed drops don't count).
- **Rarity tiers** (Common, Uncommon, Rare, Very rare, Legendary, Pet) by GE value (drop rate for untradeables) by default, or
  by drop rate, value or both, with every threshold editable. Each tier has its own colours, glow, light rays, sparkles and sound.
  In the default mode, milestones such as the Infernal cape, Dizana's quiver and both raid dusts get a Legendary
  celebration. The Fire cape and Menaphite ornament kit get at least Very rare. Drop rates and luck stay the same.
- **Colours** lets you customise each tier across all six designs. Choose a tier in **Live editor** to watch a silent
  preview as you drag. Close the picker to save. The preview fades a second later.
  Reopen settings to refresh its swatch. Clicking a swatch directly previews the colour when you close the picker.
  Right-click a setting to reset it.
- **Flair**: a soft cinematic vignette for the biggest drops, confetti for completed pages and pets. Effects at
  0 stops all motion, for anyone sensitive to it: the popup just appears, still, and fades out.
- **Hover** the popup to read details about slots, the rate and the luck curve (previews also pause).
- **Click** the popup to close it early. Clicks anywhere else go to the game as usual. So do clicks on the popup in its
  first 2 seconds or so, until RuneLite and Dink have taken their screenshots of it, unless something is attacking you:
  then it closes right away. If you're hit in a fight
  while it shows (something is still attacking you), it fades right down and every click goes to the game. A dead
  boss's last hits, poison and venom don't count, and raid slots never fade (turn off **Fade when hit** to keep it
  as it is).
- **No spoilers in Chambers of Xeric**: the raid announces drops before you open the chest, so the popup waits until you
  do, and chat shows ??? instead of the item. If RuneLite's Screenshot plugin and **Screenshot collection log entries**
  are both on, you also get a second image in **Collection Log** with the revealed popup. The original stays in place.
  Turn off **Hide Chambers drops** to see everything right away.
- **Move it** like any RuneLite overlay: show a preview, hold Alt and drag it where you want it, or drag an edge to
  resize it. Alt + right-click puts it back where the **Position** setting has it: inside the game view, so off the
  inventory and tabs in fixed mode and in layouts like Fixed Resizable Hybrid's.
- **Size**: 75% by default, which suits most clients; small labels switch to the game's own small font so they stay
  sharp. 100%, 200% and 300% use the game fonts' exact sizes. Scale it up freely (no cap but your game window), or
  turn on **Fill screen**.
- **Your own sounds**: pick *Custom WAV file...* as any tier's sound and choose a WAV file. MP3s don't work; convert them
  to WAV first. The first 30 seconds are copied to the plugin's folder,
  `.runelite/plugin-data/ultra-enhanced-collection-log-popups`. **Your WAV files** lists which file each tier plays.

Use **Show a preview** in the settings to see any tier without waiting for a drop.

## How it works

- New slots are detected from the game's chat line "New item added to your collection log" or from the game's own
  popup, so it works with either game setting on.
- The structure of the collection log (tabs, pages and items) is read from the game cache, so new content works on
  release day. Kill counts come from the game's chat messages; log and tab totals from the game's own counters.
- Which slots you already own is only known to the client while the collection log is open. The plugin remembers what
  it sees each time you open the log (open it and click Search once to see everything), plus every new slot it
  detects. A page it hasn't seen shows ? instead of a count, without "obtained" shading, unless the plugin knows as many
  slots on that tab as the game counts there.
- Drop rates come from a table bundled with the plugin, generated from the
  [Old School RuneScape Wiki](https://oldschool.runescape.wiki/) drop tables (CC BY-NC-SA 3.0). When several monsters drop an
  item, the rate is that of the monster whose loot just came, or the range over all of them.
- Raid uniques show a chance per raid: the wiki's share of purples times your chance of a purple. Chambers of Xeric uses
  your team's points for the purple and your share of them for who gets it, and says what it holds for ("at 190k points").
  Tombs of Amascut uses your raid level and about 20,000 points; Theatre of Blood assumes a four-player team. Estimates are
  marked "~". Luck takes every raid so far to be like this one: the plugin doesn't know the points or levels of the raids
  before. Hover the rate to see how it was worked out. Other raid rewards
  (ornament kits, dust, jewels, Lil' Zik) show the wiki's chance per completion.
- Fortis Colosseum rewards show the chance per full run: the chest rolls after every wave, so all twelve waves'
  rolls are combined. The count is your Sol Heredit kill count.
- Doom of Mokhaiotl uniques show the chance across the delve levels your run cleared, read from the game's
  "Delve level" lines: every level rolls, at better odds the deeper it is.
- Nothing is sent over the network.

### Other plugins

The game's chat line, notification script and notification text are left untouched; only the drawing of the game's
small popup is hidden while this popup is on screen (optional). Plugins that react to new slots, such as Dink or
Discord loot loggers, and the core Screenshot plugin keep working as before.

Those plugins grab the very next frame when a slot arrives. The popup is built in the same game tick, ahead of them,
and its first frame is already complete (only the light effects animate in), so their screenshots show the whole
popup. Turning on **Type-in reveal** animates the text and numbers instead, which screenshots may catch half-way.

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
