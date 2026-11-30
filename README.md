# Collection Log Popup Ultra

A huge, detailed, animated popup for every new collection log slot.

- **Two designs**: *Grand showcase* (a stage in the middle of the screen: the item floating over a pedestal inside a
  turning rune circle) and *Banner* (a wide strip at the top of the screen).
- **Kill count** at the moment of the drop, front and centre.
- **The drop**: its rate, how lucky you were (luck meter, the share of players who'd have it by your kill count, a
  curve to hover over), kills early or past the rate, and kills since your last slot from that page.
- **The page**: every slot on the item's log page with the new one glowing, and your progress on it.
- **Milestones**: your log slot number, how many to the next hundred, and your progress on the tab.
- **This trip**: kills and time since you started on this boss this session.
- **Personal records**: celebrates your rarest slot ever.
- **Rarity tiers** (Common, Uncommon, Rare, Very rare, Legendary, Pet) by drop rate, value or both, with every
  threshold editable. Each tier has its own colours, glow, light rays, sparkles and sound.
- **Flair**: cinematic letterbox and screen dim for big drops, confetti for completed pages and pets.
- **Hover** the popup to pause it and read details about slots and the luck curve. It never takes clicks: everything
  under it stays clickable.
- **Size**: any scale up to your whole game window, or "fit screen" to take a share of it.

Use **Show a preview** in the settings to see any tier without waiting for a drop.

## How it works

- New slots are detected from the game's chat line "New item added to your collection log" or from the game's own
  popup, so it works with either game setting on.
- The structure of the collection log (tabs, pages and items) is read from the game cache, so new content works on
  release day. Kill counts come from the game's chat messages; log and tab totals from the game's own counters.
- Which slots you already own is only known to the client while the collection log is open. The plugin remembers what
  it sees each time you open the log (open it and click Search once to see everything), plus every new slot it
  detects. Without that, page slots are shown without "obtained" shading.
- Drop rates come from a table bundled with the plugin, generated from the
  [Old School RuneScape Wiki](https://oldschool.runescape.wiki/) drop tables (CC BY-NC-SA 3.0). Raid uniques have no
  fixed per-raid rate, so they show none.
- Nothing is sent over the network.

### Other plugins

The game's chat line, notification script and notification text are left untouched; only the drawing of the game's
small popup is hidden while this popup is on screen (optional). Plugins that react to new slots, such as Dink or
Discord loot loggers, and the core Screenshot plugin keep working as before.

## Credits

Sounds from [freesound.org](https://freesound.org), converted to mono 22 kHz:

| Sound | Author | Licence |
|---|---|---|
| [Completed.wav](https://freesound.org/people/Kenneth_Cooney/sounds/609336/) | Kenneth_Cooney | CC0 |
| [Collected Item](https://freesound.org/people/PearceWilsonKing/sounds/238855/) | PearceWilsonKing | CC0 |
| [Magical thing.wav](https://freesound.org/people/jobro/sounds/198808/) | jobro | [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/) |
| [Short Brass Fanfare 2.wav](https://freesound.org/people/_MC5_/sounds/524848/) | _MC5_ | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |
| [piglevelwin2.mp3](https://freesound.org/people/Tuudurt/sounds/275104/) | Tuudurt | CC0 |

The sound choices follow [Collection Log Popup Enhanced](https://github.com/TimHeessels/collection-log-popup-enhanced)
by SnakeSteak, which inspired this plugin.
