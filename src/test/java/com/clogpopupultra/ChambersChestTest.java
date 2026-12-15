package com.clogpopupultra;

import com.clogpopupultra.model.PopupModel;
import java.util.Collections;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.config.ConfigManager;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ChambersChestTest
{
	private final Client client = mock(Client.class);
	private final ConfigManager configManager = mock(ConfigManager.class);
	private final ChambersChat chat = mock(ChambersChat.class);
	private final PopupModel bow = PopupModel.builder().itemName("Twisted bow").build();
	private boolean wait = true;
	private final ChambersChest chest = new ChambersChest(client, new ClogPopupUltraConfig()
	{
		@Override
		public boolean hideChambersDrops()
		{
			return wait;
		}
	}, configManager, chat);

	@Before
	public void setUp()
	{
		when(client.getAccountHash()).thenReturn(1L);
		raid(true);
	}

	@Test
	public void theDropWaitsForTheChest()
	{
		drop();
		// Olm is dead, the chest still closed: nothing for as long as it takes, whatever else opens.
		for (int i = 0; i < 100; i++)
		{
			nothing(chest.onTick());
		}
		nothing(chest.onInterfaceOpened(InterfaceID.INVENTORY));
		assertTrue(chest.isWaiting());

		shown(chest.onInterfaceOpened(InterfaceID.RAIDS_REWARDS));
		assertFalse(chest.isWaiting());
		nothing(chest.onTick());
		nothing(chest.onInterfaceOpened(InterfaceID.RAIDS_REWARDS));
		// Anything logged once the chest is open shows right away.
		chest.onSlot();
		assertFalse(chest.isWaiting());
	}

	@Test
	public void theNextRaidWaitsAgain()
	{
		chest.onInterfaceOpened(InterfaceID.RAIDS_REWARDS);
		raid(false);
		chest.onTick();
		raid(true);
		chest.onTick();
		// Private storage is also used during the raid, before there is a drop.
		nothing(chest.onInterfaceOpened(InterfaceID.RAIDS_STORAGE_PRIVATE));
		drop();
		shown(chest.onInterfaceOpened(InterfaceID.RAIDS_STORAGE_PRIVATE));
	}

	@Test
	public void leavingTheRaidShowsIt()
	{
		drop();
		raid(false);
		shown(chest.onTick());
		nothing(chest.onTick());
	}

	/** Someone else's drop: no popup of ours waits, but chat hides theirs. */
	@Test
	public void chatIsShownAgainWithTheChestOrOutside()
	{
		when(chat.isHiding()).thenReturn(true);
		chest.onTick();
		chest.onInterfaceOpened(InterfaceID.INVENTORY);
		verify(chat, never()).reveal();
		chest.onInterfaceOpened(InterfaceID.RAIDS_REWARDS);
		verify(chat, times(1)).reveal();
		assertFalse(chest.isClosed());

		raid(false);
		chest.onTick();
		verify(chat, times(2)).reveal();
		raid(true);
		assertTrue(chest.isClosed());
		wait = false;
		assertFalse(chest.isClosed());
	}

	@Test
	public void neverShownOnAnotherAccount()
	{
		drop();
		raid(false);
		when(client.getAccountHash()).thenReturn(2L);
		nothing(chest.onTick());
		assertFalse(chest.isWaiting());
	}

	@Test
	public void onlyInChambersAndOnlyIfAskedTo()
	{
		raid(false);
		chest.onSlot();
		assertFalse(chest.isWaiting());

		raid(true);
		wait = false;
		chest.onSlot();
		assertFalse(chest.isWaiting());

		// Turned off while it waits.
		wait = true;
		drop();
		wait = false;
		shown(chest.onTick());
	}

	@Test
	public void coxCensorsSettingsComeFirst()
	{
		for (boolean ours : new boolean[]{true, false})
		{
			wait = ours;
			when(chat.censorIsOn()).thenReturn(true);
			// Never changed, so its default: the popup is removed.
			when(configManager.getConfiguration("censorConfig", "colLog", Boolean.class)).thenReturn(null);
			assertTrue(chest.isClosed());
			when(configManager.getConfiguration("censorConfig", "colLog", Boolean.class)).thenReturn(true);
			assertTrue(chest.isClosed());
			when(configManager.getConfiguration("censorConfig", "colLog", Boolean.class)).thenReturn(false);
			assertFalse(chest.isClosed());
			// Installed but off: ours decides.
			when(chat.censorIsOn()).thenReturn(false);
			assertEquals(ours, chest.isClosed());
		}
	}

	@Test
	public void onByDefault()
	{
		assertTrue(new ClogPopupUltraConfig()
		{
		}.hideChambersDrops());
	}

	private void raid(boolean in)
	{
		when(client.getVarbitValue(VarbitID.RAIDS_CLIENT_INDUNGEON)).thenReturn(in ? 1 : 0);
	}

	private void drop()
	{
		chest.onSlot();
		assertTrue(chest.isWaiting());
		chest.hold(bow);
	}

	private void shown(List<PopupModel> popups)
	{
		assertEquals(Collections.singletonList(bow), popups);
	}

	private static void nothing(List<PopupModel> popups)
	{
		assertTrue(popups.isEmpty());
	}
}
