package com.clogpopupultra;

import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.Player;
import net.runelite.api.WorldView;
import net.runelite.client.util.Text;

/** Whether the player is in a fight right now, for "Fade when hit". */
final class Combat
{
	private Combat()
	{
	}

	/**
	 * Whether something alive is attacking the local player: a monster that can be attacked, or another player. A hit
	 * with nothing behind it (a dead boss's last attack still in the air, falling rocks, poison, venom) is not a fight.
	 * Called when the player is hit, a popup opens, or once per tick while clicks on one wait, never every frame.
	 */
	static boolean underAttack(Client client)
	{
		final Player me = client.getLocalPlayer();
		final WorldView view = client.getTopLevelWorldView();
		if (me == null || view == null)
		{
			return false;
		}
		for (NPC npc : view.npcs())
		{
			if (npc != null && npc.getInteracting() == me && alive(npc) && attackable(npc))
			{
				return true;
			}
		}
		for (Player p : view.players())
		{
			if (p != null && p != me && p.getInteracting() == me && alive(p))
			{
				return true;
			}
		}
		return false;
	}

	private static boolean alive(Actor a)
	{
		return !a.isDead() && a.getHealthRatio() != 0;
	}

	/** Monsters have an Attack option; pets, thralls and random event NPCs that follow the player don't. */
	private static boolean attackable(NPC npc)
	{
		final NPCComposition transformed = npc.getTransformedComposition();
		final NPCComposition c = transformed != null ? transformed : npc.getComposition();
		final String[] actions = c == null ? null : c.getActions();
		if (actions == null)
		{
			return false;
		}
		for (String a : actions)
		{
			if (a != null && "Attack".equalsIgnoreCase(Text.removeTags(a).trim()))
			{
				return true;
			}
		}
		return false;
	}
}
