package com.clogpopupultra;

import com.clogpopupultra.data.ClogIndex;
import com.clogpopupultra.data.DropRates;
import com.clogpopupultra.data.KillCounts;
import com.clogpopupultra.data.LuckMath;
import com.clogpopupultra.data.ProfileStore;
import com.clogpopupultra.model.PopupModel;
import com.google.gson.Gson;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.IndexedObjectSet;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.WorldView;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.client.game.ItemManager;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class YamaTeamTest
{
	private static final Map<Integer, String> ITEMS = Map.of(
		ItemID.OATHPLATE_LEGS, "Oathplate legs", ItemID.OATHPLATE_HELM, "Oathplate helm", ItemID.YAMAPET, "Yami");

	private final Client client = mock(Client.class);
	private final WorldView view = mock(WorldView.class);
	private final Player me = mock(Player.class);
	private final Player partner = mock(Player.class);
	private final NPC yama = mock(NPC.class);
	private final KillCounts counts = new KillCounts();
	private final YamaTeam team = new YamaTeam(client);
	private PopupFactory factory;

	@Before
	public void setUp()
	{
		when(client.getLocalPlayer()).thenReturn(me);
		when(me.getWorldView()).thenReturn(view);
		when(view.isInstance()).thenReturn(true);
		when(yama.getWorldView()).thenReturn(view);
		when(yama.getId()).thenReturn(NpcID.YAMA);

		final ItemManager items = mock(ItemManager.class);
		when(items.getItemPrice(anyInt())).thenReturn(1L);
		factory = new PopupFactory(client, items, new ClogPopupUltraConfig() {}, counts, team, mock(ProfileStore.class));
		factory.setRates(DropRates.load(new Gson()));
		factory.setIndex(new ClogIndex(List.of(new ClogIndex.Page(1, "Bosses", "Yama", List.copyOf(ITEMS.keySet()))), ITEMS::get));
	}

	@Test
	public void duoRateSurvivesThePartnerLeavingAndResetsForTheNextSoloKill()
	{
		players(me);
		team.onSpawn(yama);
		players(me, partner);
		team.onTick();
		players(me);
		team.onDespawn(yama);
		onKill(218);

		final PopupModel duo = unlock(ItemID.OATHPLATE_LEGS);
		assertEquals("1/1,200", LuckMath.formatRate(duo.getDropChance()));
		assertTrue(duo.isRateEstimated());
		assertTrue(duo.getRateNote().contains("50%"));
		assertEquals("1/1,200", duo.getPageSlots().stream()
			.filter(slot -> slot.getItemId() == ItemID.OATHPLATE_HELM)
			.map(slot -> LuckMath.formatRate(slot.getChance())).findFirst().orElseThrow());
		assertEquals("1/2,500", LuckMath.formatRate(unlock(ItemID.YAMAPET).getDropChance()));

		team.onSpawn(yama);
		onKill(219);
		final PopupModel solo = unlock(ItemID.OATHPLATE_LEGS);
		assertEquals("1/600", LuckMath.formatRate(solo.getDropChance()));
		assertFalse(solo.isRateEstimated());
	}

	@Test
	public void staleDuoAndPlayersOutsideTheInstanceDoNotCount()
	{
		players(me, partner);
		team.onSpawn(yama);
		team.onDespawn(yama);
		when(client.getTickCount()).thenReturn(20);
		onKill(218);
		assertEquals("1/600", LuckMath.formatRate(unlock(ItemID.OATHPLATE_LEGS).getDropChance()));

		when(view.isInstance()).thenReturn(false);
		team.onSpawn(yama);
		onKill(219);
		assertEquals("1/600", LuckMath.formatRate(unlock(ItemID.OATHPLATE_LEGS).getDropChance()));
	}

	private void onKill(int kc)
	{
		team.onCount(counts.onChat("Your Yama kill count is: " + kc + ".", System.currentTimeMillis()));
	}

	private PopupModel unlock(int itemId)
	{
		return factory.forUnlock(itemId, ITEMS.get(itemId));
	}

	@SuppressWarnings("unchecked")
	private void players(Player... players)
	{
		final IndexedObjectSet<Player> set = mock(IndexedObjectSet.class);
		when(set.iterator()).thenAnswer(i -> Arrays.asList(players).iterator());
		doReturn(set).when(view).players();
	}
}
