package com.clogpopupultra;

import com.clogpopupultra.model.PopupModel;
import java.util.Arrays;
import java.util.List;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.IndexedObjectSet;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.Player;
import net.runelite.api.WorldView;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class CombatTest
{
	private final Client client = mock(Client.class);
	private final Player me = mock(Player.class);

	@Test
	public void onlySomethingAliveAttackingCounts()
	{
		// A monster still attacking (GWD bodyguards, Cerberus' souls, a second monster in multi).
		assertTrue(underAttack(npcs(npc(me, false, 50, "Attack")), players()));
		// The boss that was just killed: its last attack or falling rocks can still land, but nothing is attacking.
		assertFalse(underAttack(npcs(npc(me, true, 0, "Attack")), players()));
		assertFalse(underAttack(npcs(npc(me, false, 0, "Attack")), players()));
		// No health bar showing yet (-1) is not dead.
		assertTrue(underAttack(npcs(npc(me, false, -1, "Attack")), players()));
		// A monster fighting someone else.
		assertFalse(underAttack(npcs(npc(mock(Player.class), false, 50, "Attack")), players()));
		// A pet or thrall following the player: no Attack option.
		assertFalse(underAttack(npcs(npc(me, false, -1, "Talk-to", null, "Pick-up")), players()));
		// Nothing around: poison or venom on its own.
		assertFalse(underAttack(npcs(), players()));
		// A player attacking (Wilderness).
		final Player pker = mock(Player.class);
		when(pker.getInteracting()).thenReturn(me);
		when(pker.getHealthRatio()).thenReturn(-1);
		assertTrue(underAttack(npcs(), players(pker)));
	}

	@Test
	public void raidSlotsNeverFade()
	{
		assertFalse(PopupOverlay.fadesWhenHit(PopupModel.builder().tabName("Raids").build()));
		assertTrue(PopupOverlay.fadesWhenHit(PopupModel.builder().tabName("Bosses").build()));
		assertTrue(PopupOverlay.fadesWhenHit(PopupModel.builder().tabName("Minigames").build()));
		assertTrue(PopupOverlay.fadesWhenHit(PopupModel.builder().build()));
	}

	private boolean underAttack(List<NPC> npcs, List<Player> players)
	{
		final WorldView view = mock(WorldView.class);
		final IndexedObjectSet<?> npcSet = set(npcs);
		final IndexedObjectSet<?> playerSet = set(players);
		doReturn(npcSet).when(view).npcs();
		doReturn(playerSet).when(view).players();
		when(client.getLocalPlayer()).thenReturn(me);
		when(client.getTopLevelWorldView()).thenReturn(view);
		return Combat.underAttack(client);
	}

	@SuppressWarnings("unchecked")
	private static <T> IndexedObjectSet<T> set(List<T> items)
	{
		final IndexedObjectSet<T> s = mock(IndexedObjectSet.class);
		when(s.iterator()).thenAnswer(i -> items.iterator());
		return s;
	}

	private static NPC npc(Actor target, boolean dead, int healthRatio, String... actions)
	{
		final NPC n = mock(NPC.class);
		final NPCComposition c = mock(NPCComposition.class);
		when(c.getActions()).thenReturn(actions);
		when(n.getComposition()).thenReturn(c);
		doReturn(target).when(n).getInteracting();
		when(n.isDead()).thenReturn(dead);
		when(n.getHealthRatio()).thenReturn(healthRatio);
		return n;
	}

	private static List<NPC> npcs(NPC... n)
	{
		return Arrays.asList(n);
	}

	private static List<Player> players(Player... p)
	{
		return Arrays.asList(p);
	}
}
