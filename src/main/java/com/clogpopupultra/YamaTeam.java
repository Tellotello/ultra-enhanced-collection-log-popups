package com.clogpopupultra;

import com.clogpopupultra.data.KillCounts;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.WorldView;
import net.runelite.api.gameval.NpcID;

/** Associates an observed partner with the Yama kill that produced the loot. */
@Singleton
final class YamaTeam
{
	// The kill count can arrive after the boss has despawned.
	private static final int LOOT_TICKS = 10;

	private final Client client;
	private NPC boss;
	private boolean partnerSeen;
	private int despawnTick;
	private KillCounts.Count duoKill;

	@Inject
	YamaTeam(Client client)
	{
		this.client = client;
	}

	/** Also pick up a fight already in progress when the plugin is enabled. */
	void start()
	{
		final Player me = client.getLocalPlayer();
		final WorldView view = me == null ? null : me.getWorldView();
		if (view != null && view.isInstance())
		{
			for (NPC npc : view.npcs())
			{
				onSpawn(npc);
			}
		}
	}

	void onSpawn(NPC npc)
	{
		if (npc.getId() == NpcID.YAMA && npc.getWorldView().isInstance())
		{
			boss = npc;
			partnerSeen = false;
			onTick();
		}
	}

	void onDespawn(NPC npc)
	{
		if (boss == npc)
		{
			boss = null;
			despawnTick = client.getTickCount();
		}
	}

	void onTick()
	{
		if (boss == null || partnerSeen)
		{
			return;
		}
		final WorldView view = boss.getWorldView();
		final Player me = client.getLocalPlayer();
		if (me == null || me.getWorldView() != view)
		{
			return;
		}
		for (Player player : view.players())
		{
			if (player != null && player != me)
			{
				partnerSeen = true;
				return;
			}
		}
	}

	void onCount(KillCounts.Count count)
	{
		if (count != null && "yama".equals(count.getPage()))
		{
			onTick();
			final boolean recentFight = boss != null || client.getTickCount() - despawnTick <= LOOT_TICKS;
			duoKill = recentFight && partnerSeen ? count : null;
		}
	}

	boolean isDuo(KillCounts.Count count)
	{
		return count != null && count == duoKill;
	}

	void reset()
	{
		boss = null;
		partnerSeen = false;
		duoKill = null;
	}
}
