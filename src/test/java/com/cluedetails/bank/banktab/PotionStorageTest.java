package com.cluedetails.bank.banktab;

import net.runelite.api.Client;
import net.runelite.api.gameval.ItemID;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

public class PotionStorageTest
{
	private static final int POTION_ITEM_ID = 139;

	@Test
	void vialWidgetFollowsAllPotions() throws Exception
	{
		assertEquals(2 * PotionStorage.COMPONENTS_PER_POTION + 4, storageWithVials(7).getChildIdx(ItemID.VIAL_EMPTY));
	}

	@Test
	void vialsNotStored_hasNoWidget() throws Exception
	{
		assertEquals(-1, storageWithVials(0).getChildIdx(ItemID.VIAL_EMPTY));
	}

	@Test
	void potionWidgetIsOffsetByComponentsPerPotion() throws Exception
	{
		assertEquals(PotionStorage.COMPONENTS_PER_POTION, storageWithVials(0).getChildIdx(POTION_ITEM_ID));
	}

	// Two potion slots, of which only the second is stored, followed by the vials entry.
	private static PotionStorage storageWithVials(int vialCount) throws Exception
	{
		Potion potion = new Potion();
		potion.itemId = POTION_ITEM_ID;
		potion.doses = 9;
		potion.withdrawDoses = 3;

		Potion vials = new Potion();
		vials.itemId = ItemID.VIAL_EMPTY;
		vials.doses = vialCount;

		PotionStorage storage = new PotionStorage(mock(Client.class), null);
		Field field = PotionStorage.class.getDeclaredField("potions");
		field.setAccessible(true);
		field.set(storage, new Potion[]{null, potion, vials});
		return storage;
	}
}
