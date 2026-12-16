package com.osrsitems.sellsmart;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;

public class GeTaxTest
{
	private static final int WHIP = ItemID.ABYSSAL_WHIP;

	@Test
	public void twoPercentRoundedDown()
	{
		assertEquals(20, GeTax.tax(WHIP, 1_000));
		assertEquals(20, GeTax.tax(WHIP, 1_049));
		assertEquals(21, GeTax.tax(WHIP, 1_050));
		assertEquals(1_960, GeTax.afterTax(WHIP, 2_000));
	}

	@Test
	public void noTaxBelowFifty()
	{
		assertEquals(0, GeTax.tax(WHIP, 49));
		assertEquals(1, GeTax.tax(WHIP, 50));
		assertEquals(49, GeTax.afterTax(WHIP, 50));
	}

	@Test
	public void cappedAtFiveMillion()
	{
		assertEquals(4_999_999, GeTax.tax(WHIP, 249_999_999));
		assertEquals(5_000_000, GeTax.tax(WHIP, 250_000_000));
		assertEquals(5_000_000, GeTax.tax(WHIP, 2_000_000_000));
		assertEquals(1_995_000_000L, GeTax.afterTax(WHIP, 2_000_000_000));
	}

	@Test
	public void exemptItemsPayNothing()
	{
		assertTrue(GeTax.isExempt(ItemID.OSRS_BOND));
		assertEquals(0, GeTax.tax(ItemID.OSRS_BOND, 10_000_000));
		assertEquals(0, GeTax.tax(ItemID._4DOSE1ENERGY, 500));
		assertEquals(0, GeTax.tax(ItemID.GLASSBLOWINGPIPE, 500));
		assertEquals(0, GeTax.tax(ItemID.RING_OF_DUELING_8, 1_000));

		assertEquals(20, GeTax.tax(ItemID.RING_OF_DUELING_7, 1_000));
		assertEquals(48, GeTax.EXEMPT.size());
	}
}
