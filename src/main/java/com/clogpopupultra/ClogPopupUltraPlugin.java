package com.clogpopupultra;

import com.clogpopupultra.ClogPopupUltraConfig.ColorChoice;
import com.clogpopupultra.data.ClogIndex;
import com.clogpopupultra.data.DropRates;
import com.clogpopupultra.data.KillCounts;
import com.clogpopupultra.data.ProfileStore;
import com.clogpopupultra.model.PopupModel;
import com.clogpopupultra.render.TierColors;
import com.google.gson.Gson;
import com.google.inject.Provides;
import java.awt.Color;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.inject.Inject;
import javax.inject.Named;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.HitsplatID;
import net.runelite.api.NPCComposition;
import net.runelite.api.ScriptID;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.CommandExecuted;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.events.PlayerSpawned;
import net.runelite.api.events.ScriptCallbackEvent;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarClientID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.NpcLootReceived;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.input.MouseManager;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemVariationMapping;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;
import net.runelite.client.ui.components.colorpicker.RuneliteColorPicker;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.Text;

@Slf4j
@PluginDescriptor(
	name = "Ultra Enhanced Collection Log Popups",
	description = "A huge, detailed, animated popup for new collection log slots: kill count, drop rate, luck, page progress and more",
	tags = {"collection log", "clog", "popup", "notification", "drop", "pet", "luck", "rare"},
	internalName = "ultra-enhanced-collection-log-popups"
)
public class ClogPopupUltraPlugin extends Plugin
{
	private static final Pattern CHAT_UNLOCK = Pattern.compile("New item added to your collection log: (.+)");
	private static final Pattern NOTIFICATION_ITEM = Pattern.compile("New item:\\s*(.+)", Pattern.CASE_INSENSITIVE);
	private static final String NOTIFICATION_TITLE = "Collection log";
	/** Script the collection log runs once per obtained item while drawing a page or the search list. */
	private static final int SCRIPT_LOG_ITEM = 4100;
	/** A search view lists every obtained item at once; this many in one tick means the whole log was seen. */
	private static final int FULL_SYNC_MIN = 100;
	private static final int DEDUPE_TICKS = 10;
	/** The game shows the popups of one kill one by one, long after their chat lines: up to this long (3 minutes). */
	private static final int DEDUPE_POPUP_TICKS = 300;
	private static final String DEV_COMMAND = "clogpopup";
	private static final String DEV_CHAMBERS = "chambers";
	/** Which set of defaults this profile has been moved to; see migrateDefaults. */
	private static final String DEFAULTS_KEY = "defaultsVersion";

	/** The game's notification widgets that paint something; hidden while ours shows. */
	private static final int[] GAME_POPUP_PARTS = {
		InterfaceID.NotificationDisplay.BACKGROUND,
		InterfaceID.NotificationDisplay.FRAME,
		InterfaceID.NotificationDisplay.TITLE,
		InterfaceID.NotificationDisplay.TITLE_TEXT,
		InterfaceID.NotificationDisplay.MAIN,
		InterfaceID.NotificationDisplay.MAIN_TEXT,
	};

	@Inject
	private Client client;
	@Inject
	private ClientThread clientThread;
	@Inject
	private ClogPopupUltraConfig config;
	@Inject
	private ConfigManager configManager;
	@Inject
	private OverlayManager overlayManager;
	@Inject
	private ColorPickerManager colorPickers;
	private volatile RuneliteColorPicker editor;
	private volatile int editorGeneration;
	@Inject
	private MouseManager mouseManager;
	@Inject
	private PopupOverlay overlay;
	@Inject
	private PopupFactory factory;
	@Inject
	private SoundPlayer soundPlayer;
	@Inject
	private CustomSounds customSounds;
	@Inject
	private ChambersChest chambersChest;
	@Inject
	private ChambersChat chambersChat;
	@Inject
	private KillCounts killCounts;
	@Inject
	private YamaTeam yamaTeam;
	@Inject
	private ProfileStore store;
	@Inject
	private ItemManager itemManager;
	@Inject
	private Gson gson;
	@Inject
	private java.util.concurrent.ScheduledExecutorService executor;
	@Inject
	@Named("developerMode")
	private boolean developerMode;

	/** Unlocks seen this tick, built into popups on the next tick so counters and sprites have settled. */
	private final List<String> pending = new ArrayList<>();
	private final Map<String, Integer> recent = new HashMap<>();
	/** The game's number for the last sea monster's loot: each of its items comes with it. */
	private Integer lastBody;
	private final Set<Integer> logItemsThisTick = new HashSet<>();
	private boolean gamePopupHidden;
	private boolean flushQueued;
	/** The settings profile in use, to tell a setting changed by hand from one that changed with the profile. */
	private long profileId;

	@Provides
	ClogPopupUltraConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(ClogPopupUltraConfig.class);
	}

	@Override
	protected void startUp()
	{
		migrateDefaults();
		profileId = configManager.getProfile().getId();
		overlayManager.add(overlay);
		mouseManager.registerMouseListener(overlay.getMouse());
		factory.setRates(DropRates.load(gson));
		clientThread.invokeLater(yamaTeam::start);
		clientThread.invokeLater(this::loadIndex);
		// Compile the drawing code off the game thread now, so the first real popup doesn't stutter.
		executor.execute(() ->
		{
			try
			{
				PopupOverlay.warmUp();
			}
			catch (RuntimeException e)
			{
				log.debug("Popup warm-up failed", e);
			}
		});
		executor.execute(() ->
		{
			try
			{
				customSounds.setFolder(getPluginDirectory());
				customSounds.updateList();
			}
			catch (IOException e)
			{
				log.warn("No folder for custom sounds", e);
			}
		});
	}

	/**
	 * Version 1.0 shipped rarity and pet sound defaults that ranked almost no boss drop above Rare. RuneLite saves a
	 * default into the profile, so a new default alone would not reach them: move settings still on an old default, once.
	 */
	private void migrateDefaults()
	{
		final String g = ClogPopupUltraConfig.GROUP;
		if (configManager.getConfiguration(g, DEFAULTS_KEY) != null)
		{
			return;
		}
		final String[][] moves = {
			{"rarityBasis", "DROP_RATE", "VALUE_FIRST"},
			{"rateUncommon", "50", "100"},
			{"rateRare", "500", "250"},
			{"rateVeryRare", "2000", "600"},
			{"rateLegendary", "8000", "1500"},
			{"petTierSound", "TRIUMPHANT_STRINGS", "GRAND_PIANO"},
		};
		for (String[] m : moves)
		{
			if (m[1].equals(configManager.getConfiguration(g, m[0])))
			{
				configManager.setConfiguration(g, m[0], m[2]);
			}
		}
		configManager.setConfiguration(g, DEFAULTS_KEY, 2);
	}

	@Override
	protected void shutDown()
	{
		cancelEditor();
		overlayManager.remove(overlay);
		mouseManager.unregisterMouseListener(overlay.getMouse());
		overlay.clear();
		pending.clear();
		recent.clear();
		logItemsThisTick.clear();
		killCounts.reset();
		clientThread.invoke(() ->
		{
			yamaTeam.reset();
			chambersChest.reset();
			setGamePopupHidden(false);
		});
	}

	/** Reads the log structure from the cache once; returns false until the cache is ready. */
	private boolean loadIndex()
	{
		if (factory.getIndex() != null)
		{
			return true;
		}
		if (client.getGameState().getState() < GameState.LOGIN_SCREEN.getState())
		{
			return false;
		}
		factory.setIndex(ClogIndex.load(client, id -> itemManager.getItemComposition(id).getName(),
			id -> ItemVariationMapping.getVariations(ItemVariationMapping.map(id))));
		chambersChat.setIndex(factory.getIndex());
		return true;
	}

	// ------------------------------------------------------------------ detection

	// Runs before other plugins' chat handlers, so the popup is queued ahead of anything that screenshots the next frame.
	@Subscribe(priority = 10)
	public void onChatMessage(ChatMessage e)
	{
		if (chambersChest.isClosed() && e.getMessageNode() != null)
		{
			chambersChat.onMessage(e.getMessageNode().getId(), e.getType(), e.getMessage());
		}
		if (e.getType() == ChatMessageType.FRIENDSCHATNOTIFICATION)
		{
			// Chambers tells how long the raid took here.
			killCounts.onChat(e.getMessage(), System.currentTimeMillis());
			return;
		}
		if (e.getType() != ChatMessageType.GAMEMESSAGE && e.getType() != ChatMessageType.SPAM)
		{
			return;
		}
		final String msg = Text.removeTags(e.getMessage());
		final Matcher m = CHAT_UNLOCK.matcher(msg);
		if (m.matches())
		{
			unlocked(m.group(1), DEDUPE_TICKS);
			return;
		}
		yamaTeam.onCount(killCounts.onChat(e.getMessage(), System.currentTimeMillis()));
	}

	@Subscribe
	public void onNpcSpawned(NpcSpawned e)
	{
		yamaTeam.onSpawn(e.getNpc());
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned e)
	{
		yamaTeam.onDespawn(e.getNpc());
	}

	/**
	 * Damage to the player in a fight: the popup fades right down and lets every click through, for safety (unless "Fade
	 * when hit" is off; the overlay checks that, so turning it off also brings back a popup already faded). Only while
	 * something is still attacking: a dead boss's last hits, falling rocks, poison and venom don't count.
	 */
	@Subscribe
	public void onHitsplatApplied(HitsplatApplied e)
	{
		if (e.getActor() == client.getLocalPlayer() && e.getHitsplat().getAmount() > 0
			&& e.getHitsplat().getHitsplatType() != HitsplatID.HEAL)
		{
			// Who is attacking is only looked up while a popup shows; the overlay looks again when one opens.
			overlay.onDamage(overlay.isShowing() && Combat.underAttack(client));
		}
	}

	/** Everyone near in the Chambers is on the team. */
	@Subscribe
	public void onPlayerSpawned(PlayerSpawned e)
	{
		if (chambersChest.isClosed())
		{
			chambersChat.onTeammate(e.getPlayer().getName());
		}
	}

	/** Loot from a kill: names the source and counts kills of monsters without a kill count line (Slayer). */
	@Subscribe
	public void onNpcLootReceived(NpcLootReceived e)
	{
		final String name = e.getNpc().getName();
		killCounts.onLoot(name == null ? null : Text.removeTags(name), System.currentTimeMillis());
	}

	/**
	 * The game's own popup, opening (this runs every client cycle until it has opened). Other plugins take their
	 * screenshots once it has opened, so hover details wait for that. It also detects new slots when the chat line is
	 * turned off in the game settings.
	 */
	@Subscribe(priority = 10)
	public void onScriptPostFired(ScriptPostFired e)
	{
		if (e.getScriptId() != ScriptID.NOTIFICATION_START)
		{
			return;
		}
		overlay.onGamePopupOpening();
		final String title = client.getVarcStrValue(VarClientID.NOTIFICATION_TITLE);
		final String main = client.getVarcStrValue(VarClientID.NOTIFICATION_MAIN);
		if (title == null || !NOTIFICATION_TITLE.equalsIgnoreCase(Text.removeTags(title).trim()) || main == null)
		{
			return;
		}
		final Matcher m = NOTIFICATION_ITEM.matcher(Text.removeTags(main.replace("<br>", " ")).trim());
		if (m.find())
		{
			unlocked(m.group(1).trim(), DEDUPE_POPUP_TICKS);
		}
	}

	/** @param dedupe the same name within this many ticks is the same slot, announced again */
	private void unlocked(String rawName, int dedupe)
	{
		final String name = rawName.trim().replaceAll("\\.$", "");
		final String key = name.toLowerCase(Locale.ROOT);
		final Integer seen = recent.get(key);
		if (seen != null && client.getTickCount() - seen < dedupe)
		{
			return;
		}
		recent.put(key, client.getTickCount());
		pending.add(name);
		chambersChest.onSlot();
		log.debug("New collection log slot: {} (tick {})", name, client.getTickCount());
		if (!flushQueued)
		{
			// End of this tick: the kill count line of the same kill has arrived by then, and the popup is up before
			// the game's notification finishes opening (when other plugins take their screenshots).
			flushQueued = true;
			clientThread.invokeAtTickEnd(this::flushPending);
		}
	}

	/**
	 * A sea monster's loot goes from its body straight to the player, so there is none on the ground and no
	 * NpcLootReceived: only the game's own loot tracker, which runs this script once per item, names it.
	 */
	private void onTrackedLoot(Object[] args)
	{
		if (args == null || args.length < 3 || !(args[1] instanceof Integer) || !(args[2] instanceof Integer) || args[2].equals(lastBody))
		{
			return;
		}
		final NPCComposition npc = client.getNpcDefinition((Integer) args[1]);
		if (npc == null || npc.getName() == null || npc.getActions() == null || !Arrays.asList(npc.getActions()).contains("Harvest"))
		{
			return;
		}
		lastBody = (Integer) args[2];
		killCounts.onLoot(Text.removeTags(npc.getName()), System.currentTimeMillis());
	}

	/** Learns obtained items whenever the log draws them; never opens anything itself. */
	@Subscribe
	public void onScriptPreFired(ScriptPreFired e)
	{
		if (e.getScriptId() == ScriptID.LOOTTRACKER_ADD_LOOT && e.getScriptEvent() != null)
		{
			onTrackedLoot(e.getScriptEvent().getArguments());
			return;
		}
		if (e.getScriptId() != SCRIPT_LOG_ITEM || e.getScriptEvent() == null)
		{
			return;
		}
		if (client.getVarbitValue(VarbitID.COLLECTION_POH_HOST_BOOK_OPEN) == 1)
		{
			// Someone else's log in their house.
			return;
		}
		final Object[] args = e.getScriptEvent().getArguments();
		if (args != null && args.length > 2 && args[1] instanceof Integer)
		{
			final int qty = args[2] instanceof Integer ? (Integer) args[2] : 1;
			if (developerMode && logItemsThisTick.size() < 3)
			{
				log.debug("[clog] script {} item={} qty={}", SCRIPT_LOG_ITEM, args[1], args[2]);
			}
			if (qty > 0)
			{
				logItemsThisTick.add((Integer) args[1]);
			}
		}
	}

	@Subscribe
	public void onGameTick(GameTick e)
	{
		yamaTeam.onTick();
		if (!logItemsThisTick.isEmpty())
		{
			store.addObtained(logItemsThisTick);
			final ClogIndex.Page page = loadIndex() ? factory.getIndex().onlyPageWith(logItemsThisTick) : null;
			if (page != null)
			{
				store.addPageSeen(page.getStructId());
			}
			if (logItemsThisTick.size() >= FULL_SYNC_MIN && !store.isSynced())
			{
				store.setSynced();
				log.debug("Collection log fully seen: {} items", logItemsThisTick.size());
			}
			logItemsThisTick.clear();
		}
		factory.readCounters();

		final Iterator<Map.Entry<String, Integer>> it = recent.entrySet().iterator();
		while (it.hasNext())
		{
			if (client.getTickCount() - it.next().getValue() > DEDUPE_POPUP_TICKS)
			{
				it.remove();
			}
		}

		chambersChest.onTick().forEach(overlay::enqueueHeld);
		flushPending();
	}

	private void flushPending()
	{
		flushQueued = false;
		if (pending.isEmpty() || !loadIndex())
		{
			return;
		}
		for (String name : pending)
		{
			final int id = factory.resolve(name);
			if (id < 0)
			{
				// The game said it is a new slot: show it anyway, without the page.
				log.debug("'{}' matches no collection log item; shown without its page", name);
				show(factory.forUnmatched(name));
				continue;
			}
			show(factory.forUnlock(id, name));
		}
		pending.clear();
	}

	private void show(PopupModel m)
	{
		if (chambersChest.isWaiting())
		{
			log.debug("{} waits for the Chambers chest", m.getItemName());
			chambersChest.hold(m);
			return;
		}
		overlay.enqueue(m);
	}

	// Runs after RuneLite and other plugins have changed the line, so a hidden drop stays hidden.
	@Subscribe(priority = -10)
	public void onScriptCallbackEvent(ScriptCallbackEvent e)
	{
		if (!chambersChat.isHiding())
		{
			return;
		}
		if ("chatFilterCheck".equals(e.getEventName()))
		{
			chambersChat.onDraw();
		}
		else if ("chatMessageBuilding".equals(e.getEventName()))
		{
			chambersChat.onColoured();
		}
	}

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded e)
	{
		chambersChest.onInterfaceOpened(e.getGroupId()).forEach(overlay::enqueueHeld);
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged e)
	{
		if (e.getGameState() == GameState.LOGIN_SCREEN || e.getGameState() == GameState.HOPPING)
		{
			yamaTeam.reset();
			if (e.getGameState() == GameState.LOGIN_SCREEN)
			{
				killCounts.reset();
				factory.resetCounters();
			}
			overlay.clear();
			chambersChat.forgetIds();
		}
		if (e.getGameState() == GameState.LOGGED_IN)
		{
			loadIndex();
		}
	}

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged e)
	{
		store.invalidate();
		yamaTeam.reset();
		killCounts.reset();
		factory.resetCounters();
		recent.clear();
	}

	// ------------------------------------------------------------------ the game's own popup

	@Subscribe
	public void onBeforeRender(BeforeRender e)
	{
		// Runs every frame: the cheap checks first, so nothing else is read while no popup is on screen or waiting.
		final boolean ours = (overlay.isShowing() && config.hideGamePopup() || chambersChest.isWaiting())
			&& NOTIFICATION_TITLE.equalsIgnoreCase(Text.removeTags(String.valueOf(client.getVarcStrValue(VarClientID.NOTIFICATION_TITLE))).trim());
		if (ours)
		{
			// Re-applied every frame: the notification rebuilds itself while it animates.
			setGamePopupHidden(true);
		}
		else if (gamePopupHidden)
		{
			setGamePopupHidden(false);
		}
	}

	private void setGamePopupHidden(boolean hidden)
	{
		for (int part : GAME_POPUP_PARTS)
		{
			final Widget w = client.getWidget(part);
			if (w == null)
			{
				continue;
			}
			w.setHidden(hidden);
			final Widget[] kids = w.getDynamicChildren();
			if (kids != null)
			{
				for (Widget k : kids)
				{
					if (k != null)
					{
						k.setHidden(hidden);
					}
				}
			}
		}
		gamePopupHidden = hidden;
	}

	// ------------------------------------------------------------------ preview and settings

	@Subscribe
	public void onConfigChanged(ConfigChanged e)
	{
		if (!ClogPopupUltraConfig.GROUP.equals(e.getGroup()))
		{
			return;
		}
		if (configManager.getProfile().getId() != profileId)
		{
			// Every setting that differs in the new profile comes through here: nothing to hear, ask or move.
			overlay.markDirty();
			return;
		}
		if ("editColor".equals(e.getKey()))
		{
			final ColorChoice choice = config.editColor();
			if (choice != ColorChoice.NONE)
			{
				configManager.setConfiguration(ClogPopupUltraConfig.GROUP, "editColor", ColorChoice.NONE);
				final int generation = editorGeneration;
				SwingUtilities.invokeLater(() ->
				{
					if (generation == editorGeneration)
					{
						openEditor(choice);
					}
				});
			}
			return;
		}
		for (ColorChoice choice : ColorChoice.values())
		{
			if (choice.key.equals(e.getKey()))
			{
				overlay.markDirty();
				if (editor == null && e.getNewValue() != null)
				{
					previewColor(choice.tier, null);
				}
				return;
			}
		}
		// Picking a sound or changing the volume plays it, so it can be heard before a drop.
		final RarityTier soundTier = SoundPlayer.tierOf(e.getKey());
		if (soundTier != null)
		{
			customSounds.updateList();
			if (Sound.CUSTOM.name().equals(e.getNewValue()))
			{
				customSounds.choose(soundTier, () -> soundPlayer.preview(soundTier));
			}
			else if (e.getNewValue() != null)
			{
				soundPlayer.preview(soundTier);
			}
			return;
		}
		if (ClogPopupUltraConfig.CUSTOM_SOUND_LIST.equals(e.getKey()))
		{
			// Typed over in the settings: put the real list back. Writing the same list again raises no event.
			customSounds.updateList();
			return;
		}
		if ("soundVolume".equals(e.getKey()))
		{
			soundPlayer.preview(RarityTier.RARE);
			return;
		}
		if ("preview".equals(e.getKey()))
		{
			final ClogPopupUltraConfig.PreviewChoice choice = config.preview();
			if (choice != ClogPopupUltraConfig.PreviewChoice.NONE)
			{
				clientThread.invokeLater(() -> preview(choice == ClogPopupUltraConfig.PreviewChoice.RANDOM ? null
					: RarityTier.valueOf(choice.name())));
				configManager.setConfiguration(ClogPopupUltraConfig.GROUP, "preview", ClogPopupUltraConfig.PreviewChoice.NONE);
			}
			return;
		}
		if ("placement".equals(e.getKey()))
		{
			overlay.resetPosition();
		}
		overlay.markDirty();
	}

	@Subscribe
	public void onProfileChanged(ProfileChanged e)
	{
		cancelEditor();
		profileId = configManager.getProfile().getId();
		customSounds.updateList();
	}

	// The normal settings swatches publish a change only when closed. A picker we open ourselves also gives
	// us the intermediate colours. Keep those local to a preview, and save just once when the picker closes.
	private void openEditor(ColorChoice choice)
	{
		final Color start = TierColors.from(choice.tier, config).getPrimary();
		final AtomicReference<Color> live = new AtomicReference<>(start);
		final RuneliteColorPicker picker = colorPickers.create(client, start, choice.toString(), true);
		// Leave the centre of the game clear for the sample.
		final java.awt.Canvas canvas = client.getCanvas();
		if (canvas.isShowing())
		{
			picker.setLocationRelativeTo(canvas);
			final int right = canvas.getLocationOnScreen().x + canvas.getWidth();
			picker.setLocation(Math.max(picker.getX(), right - picker.getWidth()), picker.getY());
		}
		editor = picker;
		picker.setOnColorChange(live::set);
		picker.setOnClose(color ->
		{
			// Losing focus can re-apply the hex field after windowClosing. Don't let it reopen the sample.
			picker.setOnColorChange(null);
			live.set(null);
			if (editor == picker)
			{
				configManager.setConfiguration(ClogPopupUltraConfig.GROUP, choice.key, color.getRGB());
				editor = null;
				overlay.markDirty();
			}
		});
		previewColor(choice.tier, live);
		picker.setVisible(true);
	}

	private void cancelEditor()
	{
		editorGeneration++;
		final RuneliteColorPicker picker = editor;
		if (picker != null)
		{
			editor = null;
			SwingUtilities.invokeLater(() -> picker.dispatchEvent(
				new java.awt.event.WindowEvent(picker, java.awt.event.WindowEvent.WINDOW_CLOSING)));
		}
	}

	private void previewColor(RarityTier tier, AtomicReference<Color> live)
	{
		final int generation = editorGeneration;
		clientThread.invokeLater(() ->
		{
			if (generation == editorGeneration && client.getGameState() == GameState.LOGGED_IN && !chambersChest.isWaiting()
				&& !Combat.underAttack(client) && loadIndex())
			{
				final PopupModel sample = factory.forPreview(tier);
				if (sample != null)
				{
					overlay.previewColor(sample, live);
				}
			}
		});
	}

	private boolean preview(RarityTier tier)
	{
		if (!loadIndex())
		{
			return false;
		}
		final PopupModel m = factory.forPreview(tier);
		if (m != null)
		{
			overlay.clear();
			overlay.enqueue(m);
		}
		return true;
	}

	/**
	 * Developer mode only: "::clogpopup [tier|item name]" shows a popup, "::clogpopup chambers [item name]" acts as if it
	 * dropped in Chambers (open a bank for the chest), "::clogpopup probe" logs cache facts used to verify the index.
	 */
	@Subscribe
	public void onCommandExecuted(CommandExecuted e)
	{
		if (!developerMode || !DEV_COMMAND.equalsIgnoreCase(e.getCommand()))
		{
			return;
		}
		final String arg = String.join(" ", e.getArguments()).trim();
		if (!loadIndex())
		{
			return;
		}
		if (arg.equalsIgnoreCase("probe"))
		{
			DevProbe.probe(client, factory.getIndex());
			return;
		}
		if (arg.toLowerCase(Locale.ROOT).startsWith(DEV_CHAMBERS))
		{
			final String item = arg.substring(DEV_CHAMBERS.length()).trim();
			final int drop = factory.resolve(item.isEmpty() ? "Twisted bow" : item);
			if (drop >= 0)
			{
				overlay.clear();
				chambersChest.simulate();
				if (chambersChest.isClosed())
				{
					// A console line, so no other plugin takes it for a real drop. With the player's own name, which
					// Chat Notifications may highlight.
					final String line = "<col=ef20ff>" + client.getLocalPlayer().getName() + " -</col> <col=ff0000>" + factory.getIndex().name(drop) + "</col>";
					chambersChat.onMessage(client.addChatMessage(ChatMessageType.CONSOLE, "", line, null).getId(),
						ChatMessageType.FRIENDSCHATNOTIFICATION, line);
				}
				chambersChest.onSlot();
				show(factory.forItemPreview(drop));
			}
			return;
		}
		for (RarityTier t : RarityTier.values())
		{
			if (t.name().replace("_", "").equalsIgnoreCase(arg.replace(" ", "").replace("_", "")))
			{
				preview(t);
				return;
			}
		}
		if (arg.isEmpty())
		{
			preview(null);
			return;
		}
		final int id = factory.resolve(arg);
		if (id < 0)
		{
			log.debug("[clog] '{}' is not a collection log item", arg);
			return;
		}
		overlay.clear();
		overlay.enqueue(factory.forItemPreview(id));
	}
}
