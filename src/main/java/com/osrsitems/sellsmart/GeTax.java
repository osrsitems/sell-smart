package com.osrsitems.sellsmart;

import com.google.common.collect.ImmutableSet;
import java.util.Set;
import net.runelite.api.gameval.ItemID;

public final class GeTax
{
	public static final long CAP = 5_000_000L;
	public static final int PERCENT = 2;

	public static final Set<Integer> EXEMPT = ImmutableSet.of(
		ItemID.OSRS_BOND,
		ItemID._4DOSE1ENERGY, ItemID._3DOSE1ENERGY, ItemID._2DOSE1ENERGY, ItemID._1DOSE1ENERGY,

		ItemID.BRONZE_ARROW, ItemID.BRONZE_DART, ItemID.IRON_ARROW, ItemID.IRON_DART, ItemID.MINDRUNE,
		ItemID.STEEL_ARROW, ItemID.STEEL_DART,

		ItemID.BASS, ItemID.BREAD, ItemID.CAKE, ItemID.COOKED_CHICKEN, ItemID.COOKED_MEAT, ItemID.HERRING,
		ItemID.LOBSTER, ItemID.MACKEREL, ItemID.MEAT_PIE, ItemID.PIKE, ItemID.SALMON, ItemID.SHRIMP, ItemID.TUNA,

		ItemID.POH_TABLET_ARDOUGNETELEPORT, ItemID.POH_TABLET_CAMELOTTELEPORT, ItemID.POH_TABLET_FORTISTELEPORT,
		ItemID.POH_TABLET_FALADORTELEPORT, ItemID.NECKLACE_OF_MINIGAMES_8, ItemID.POH_TABLET_KOURENDTELEPORT,
		ItemID.POH_TABLET_LUMBRIDGETELEPORT, ItemID.RING_OF_DUELING_8, ItemID.POH_TABLET_TELEPORTTOHOUSE,
		ItemID.POH_TABLET_VARROCKTELEPORT,

		ItemID.CHISEL, ItemID.GARDENING_TROWEL, ItemID.GLASSBLOWINGPIPE, ItemID.HAMMER, ItemID.NEEDLE,
		ItemID.PESTLE_AND_MORTAR, ItemID.RAKE, ItemID.POH_SAW, ItemID.SECATEURS, ItemID.DIBBER, ItemID.SHEARS,
		ItemID.SPADE, ItemID.WATERING_CAN_0
	);

	private GeTax()
	{
	}

	public static boolean isExempt(int itemId)
	{
		return EXEMPT.contains(itemId);
	}

	public static long tax(int itemId, long price)
	{
		if (price <= 0 || isExempt(itemId))
		{
			return 0;
		}
		return Math.min(price * PERCENT / 100, CAP);
	}

	public static long afterTax(int itemId, long price)
	{
		return price - tax(itemId, price);
	}
}
