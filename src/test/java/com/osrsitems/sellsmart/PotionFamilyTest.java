package com.osrsitems.sellsmart;

import static org.junit.Assert.assertEquals;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class PotionFamilyTest
{
	@Test
	public void readsFamiliesFromTheGameEnums()
	{
		Map<Integer, Map<Integer, Integer>> enums = new HashMap<>();
		Map<Integer, Integer> list = new HashMap<>();
		list.put(0, 5000);
		list.put(1, 5001);
		list.put(2, 5002);
		enums.put(PotionFamily.POTION_LIST_ENUM, list);
		Map<Integer, Integer> prayer = new HashMap<>();
		prayer.put(1, 143);
		prayer.put(2, 141);
		prayer.put(3, 139);
		prayer.put(4, 2434);
		enums.put(5000, prayer);
		Map<Integer, Integer> single = new HashMap<>();
		single.put(1, 999);
		enums.put(5001, single);
		List<PotionFamily> families = PotionFamily.load(enums::get, id -> id == 2434 ? "Prayer potion(4)" : "x");
		assertEquals(1, families.size());
		assertEquals("Prayer potion", families.get(0).name);
		assertEquals(4, families.get(0).doses.size());
		assertEquals(139, families.get(0).itemFor(3));
		assertEquals(-1, families.get(0).itemFor(5));
	}

	@Test(expected = IllegalStateException.class)
	public void failsClosedWithoutTheList()
	{
		PotionFamily.load(id -> null, id -> "x");
	}

	@Test
	public void baseName()
	{
		assertEquals("Super restore", PotionFamily.baseName("Super restore(3)"));
		assertEquals("Guthix rest", PotionFamily.baseName("Guthix rest(4)"));
	}
}
