package com.clogpopupultra;

import com.clogpopupultra.data.ClogIndex;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.gameval.VarPlayerID;

/**
 * Developer mode only ("::clogpopup probe"): logs the collection log index size and the game's slot counters, to
 * check when the game fills them in. Lines start with "[clog]".
 */
@Slf4j
final class DevProbe
{
	private DevProbe()
	{
	}

	static void probe(Client client, ClogIndex index)
	{
		log.debug("[clog] index: {} pages, {} items", index.getPages().size(), index.itemCount());
		log.debug("[clog] counters: log {}/{} bosses {}/{} raids {}/{} clues {}/{} minigames {}/{} other {}/{}",
			client.getVarpValue(VarPlayerID.COLLECTION_COUNT), client.getVarpValue(VarPlayerID.COLLECTION_COUNT_MAX),
			client.getVarpValue(VarPlayerID.COLLECTION_COUNT_BOSSES), client.getVarpValue(VarPlayerID.COLLECTION_COUNT_BOSSES_MAX),
			client.getVarpValue(VarPlayerID.COLLECTION_COUNT_RAIDS), client.getVarpValue(VarPlayerID.COLLECTION_COUNT_RAIDS_MAX),
			client.getVarpValue(VarPlayerID.COLLECTION_COUNT_CLUES), client.getVarpValue(VarPlayerID.COLLECTION_COUNT_CLUES_MAX),
			client.getVarpValue(VarPlayerID.COLLECTION_COUNT_MINIGAMES), client.getVarpValue(VarPlayerID.COLLECTION_COUNT_MINIGAMES_MAX),
			client.getVarpValue(VarPlayerID.COLLECTION_COUNT_OTHER), client.getVarpValue(VarPlayerID.COLLECTION_COUNT_OTHER_MAX));
	}
}
