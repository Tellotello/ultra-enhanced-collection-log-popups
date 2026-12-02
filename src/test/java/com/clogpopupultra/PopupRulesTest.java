package com.clogpopupultra;

import com.clogpopupultra.model.PopupModel;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PopupRulesTest
{
	@Test
	public void guaranteedDropsHaveNoLuck()
	{
		assertTrue(PopupModel.builder().dropChance(1 / 512.0).killCount(94).build().hasLuck());
		assertFalse(PopupModel.builder().dropChance(1).killCount(94).build().hasLuck());
		assertFalse(PopupModel.builder().dropChance(1 / 512.0).killCount(-1).build().hasLuck());
		assertFalse(PopupModel.builder().dropChance(Double.NaN).killCount(94).build().hasLuck());
	}

	@Test
	public void records()
	{
		assertTrue(PopupFactory.recordable(1 / 512.0, "Bosses"));
		assertFalse(PopupFactory.recordable(1, "Bosses"));
		assertFalse(PopupFactory.recordable(1 / 5000.0, "Clues"));
		assertFalse(PopupFactory.recordable(Double.NaN, "Bosses"));
	}
}
