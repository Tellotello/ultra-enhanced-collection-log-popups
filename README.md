# Ultra Enhanced Collection Log Popups

A detailed, animated popup for every new collection log slot.

An independent plugin: it is not affiliated with, and shares no code with, Collection Log Popup Enhanced.

- **Three designs**: *Banner* (the default: a card with the item, its kill count, drop rate and luck, and the page's
  slots), *Plaque* (a slim minimal bar) and *Game style* (like the game's own popup). Plaque and Game style show less
  text, so they stay sharp on small clients; their details are in the hover tooltip.
- **Kill count** at the moment of the drop.
- **The drop**: its rate and how lucky you were (the share of players who'd have it by your kill count).
- **The page**: every slot on the item's log page with the new one highlighted, and your progress on it.
- **This trip** and **personal records** in the hover details: kills this trip, kills since your last slot from that
  page, and your rarest slot ever.
- **Rarity tiers** (Common, Uncommon, Rare, Very rare, Legendary, Pet) by drop rate, value or both, with every
  threshold editable. Each tier has its own colours, glow, light rays and sparkles.
- **Hover** the popup to read details about slots and the rate (previews also pause). It never takes clicks:
  everything under it stays clickable.
- **Size**: 75% by default, which suits most clients; small labels switch to the game's own small font so they stay
  sharp. 100%, 200% and 300% use the game fonts' exact sizes. Scale it up freely (no cap but your game window), or
  turn on **Fill screen**.

Use **Show a preview** in the settings to see any tier without waiting for a drop.

## How it works

- New slots are detected from the game's chat line "New item added to your collection log", so keep the game's
  chat message for new collection log slots turned on.
- The structure of the collection log (tabs, pages and items) is read from the game cache, so new content works on
  release day. Kill counts come from the game's chat messages; log and tab totals from the game's own counters.
- Which slots you already own is only known to the client while the collection log is open. The plugin remembers what
  it sees each time you open the log (open it and click Search once to see everything), plus every new slot it
  detects. Without that, page slots are shown without "obtained" shading.
- Drop rates come from a table bundled with the plugin, generated from the
  [Old School RuneScape Wiki](https://oldschool.runescape.wiki/) drop tables (CC BY-NC-SA 3.0).
- Raid uniques show an estimated chance per raid (marked "~" and "estimate"): the wiki's share of purples times your
  chance of a purple. Chambers of Xeric uses your own points; Theatre of Blood assumes a four-player team; Tombs of
  Amascut uses your raid level and about 20,000 points. Hover the rate to see how it was worked out.
- Nothing is sent over the network.

### Other plugins

The game's chat line and notification are left untouched. Plugins that react to new slots, such as Dink or
Discord loot loggers, and the core Screenshot plugin keep working as before.

Those plugins grab the very next frame when a slot arrives. The popup is built in the same game tick, ahead of them,
and its first frame is already complete (only the light effects animate in), so their screenshots show the whole
popup. Turning on **Type-in reveal** animates the text and numbers instead, which screenshots may catch half-way.
