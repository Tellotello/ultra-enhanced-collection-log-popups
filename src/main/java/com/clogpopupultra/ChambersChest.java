package com.clogpopupultra;

import com.clogpopupultra.model.PopupModel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.config.ConfigManager;

/**
 * Keeps Chambers of Xeric drops a surprise. The raid adds them to the collection log as Olm dies, before the chest is
 * opened, so their popups wait here until it is, and {@link ChambersChat} hides them in chat. The other raids are left
 * alone: they announce a drop per player, as each opens their chest. Client thread only.
 */
@Singleton
class ChambersChest
{
	/** CoX Censor's "Remove collection log pop up?", on by default. */
	private static final String CENSOR_GROUP = "censorConfig";
	private static final String CENSOR_POPUP = "colLog";

	private final Client client;
	private final ClogPopupUltraConfig config;
	private final ConfigManager configManager;
	private final ChambersChat chat;

	private final List<PopupModel> held = new ArrayList<>();
	/** A slot was added and the chest is still closed: its popup waits, and the game's own stays hidden. */
	@Getter
	private boolean waiting;
	/** Whose drops are waiting, so they never show on another account. */
	private long account;
	/** This raid's chest was opened: nothing left to spoil. */
	private boolean opened;
	/** Developer mode: act as if in the raid, until the next chest or bank. */
	private boolean simulated;

	@Inject
	ChambersChest(Client client, ClogPopupUltraConfig config, ConfigManager configManager, ChambersChat chat)
	{
		this.client = client;
		this.config = config;
		this.configManager = configManager;
		this.chat = chat;
	}

	/** Whether there is a chest whose drop is still a secret. */
	boolean isClosed()
	{
		return !opened && inRaid() && popupsWait();
	}

	/** Our setting decides, unless CoX Censor is on: then its settings do, for the popup as well as for chat. */
	private boolean popupsWait()
	{
		return chat.censorIsOn()
			? !Boolean.FALSE.equals(configManager.getConfiguration(CENSOR_GROUP, CENSOR_POPUP, Boolean.class))
			: config.hideChambersDrops();
	}

	/** A new slot was added to the collection log: from now on its popup may have to wait. */
	void onSlot()
	{
		if (!waiting && isClosed())
		{
			waiting = true;
			account = client.getAccountHash();
		}
	}

	void hold(PopupModel m)
	{
		held.add(m);
	}

	/**
	 * The chest shows the drop, and so can the raid's private storage and the bank.
	 *
	 * @return the popups that waited for it
	 */
	List<PopupModel> onInterfaceOpened(int group)
	{
		if (group == InterfaceID.RAIDS_REWARDS)
		{
			opened = true;
			return release();
		}
		return group == InterfaceID.RAIDS_STORAGE_PRIVATE || group == InterfaceID.BANKMAIN ? release() : Collections.emptyList();
	}

	/**
	 * Every tick: leaving the raid without opening the chest ends the wait too, so no popup is lost.
	 *
	 * @return the popups that waited
	 */
	List<PopupModel> onTick()
	{
		final boolean inRaid = inRaid();
		if (!inRaid)
		{
			opened = false;
			chat.forgetTeam();
		}
		final boolean hiding = waiting || chat.isHiding();
		return hiding && !(inRaid && popupsWait()) ? release() : Collections.emptyList();
	}

	private List<PopupModel> release()
	{
		final List<PopupModel> out = client.getAccountHash() == account ? new ArrayList<>(held) : Collections.emptyList();
		clear();
		return out;
	}

	private void clear()
	{
		held.clear();
		waiting = false;
		simulated = false;
		chat.reveal();
	}

	void reset()
	{
		clear();
		opened = false;
	}

	void simulate()
	{
		reset();
		simulated = true;
	}

	private boolean inRaid()
	{
		return simulated || client.getVarbitValue(VarbitID.RAIDS_CLIENT_INDUNGEON) == 1;
	}
}
