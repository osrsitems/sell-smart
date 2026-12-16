package com.osrsitems.sellsmart;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;

public class AdvisorTest
{
	private static final int P1 = ItemID._1DOSEPRAYERRESTORE;
	private static final int P2 = ItemID._2DOSEPRAYERRESTORE;
	private static final int P3 = ItemID._3DOSEPRAYERRESTORE;
	private static final int P4 = ItemID._4DOSEPRAYERRESTORE;

	private static PotionFamily prayer()
	{
		Map<Integer, Integer> doses = new HashMap<>();
		doses.put(1, P1);
		doses.put(2, P2);
		doses.put(3, P3);
		doses.put(4, P4);
		return new PotionFamily("Prayer potion", doses);
	}

	private static FakePrices prayerPrices()
	{
		return new FakePrices()
			.item(P1, "Prayer potion(1)", 2_100)
			.item(P2, "Prayer potion(2)", 3_900)
			.item(P3, "Prayer potion(3)", 5_800)
			.item(P4, "Prayer potion(4)", 8_000);
	}

	private static Map<Integer, Long> held(long... idAndCount)
	{
		Map<Integer, Long> m = new HashMap<>();
		for (int i = 0; i < idAndCount.length; i += 2)
		{
			m.put((int) idAndCount[i], idAndCount[i + 1]);
		}
		return m;
	}

	@Test
	public void decantsIntoTheBestPayingDosePayingForVials()
	{
		Advice a = new Advisor(prayerPrices(), 1).decant(prayer(), held(P3, 10));
		assertNotNull(a);
		assertEquals("Decant 10 into (1)", a.action);
		assertEquals(10 * 5_684, a.before);

		assertEquals(30 * 2_058 - 20 * 5, a.after);
		assertEquals(4_800, a.gain());
		assertEquals(P1, a.itemId);
		assertEquals(10, a.items);
		assertEquals("Per dose: (3) 1,894 -> (1) 2,058", a.details.get(0));
		assertTrue(a.details.contains("10 potions become 30"));
	}

	@Test
	public void leftoverDosesStayAsOnePotion()
	{
		FakePrices prices = prayerPrices();
		prices.prices.put(P1, 1_900L);
		Advice a = new Advisor(prices, 1).decant(prayer(), held(P3, 3, P1, 2));
		assertNotNull(a);
		assertEquals("Decant 5 into (4)", a.action);

		assertEquals(2 * 7_840 + 5_684, a.after);
		assertTrue(a.details.contains("1 left over as (3)"));
	}

	@Test
	public void thinlyTradedDoseIsNotSuggested()
	{
		FakePrices prices = prayerPrices();
		prices.checks.put(P1, 1_000L);
		Advice a = new Advisor(prices, 1).decant(prayer(), held(P3, 10));
		assertNotNull(a);
		assertEquals("Decant 10 into (4)", a.action);
		assertTrue(a.details.contains("Low volume, not used: (1)"));
		assertEquals("Per dose: (3) 1,894 -> (4) 1,960", a.details.get(0));
	}

	@Test
	public void doseFarFromTheFamilyIsNotTrusted()
	{
		FakePrices prices = prayerPrices();
		prices.prices.put(P2, 9_000L);
		prices.checks.put(P2, 9_000L);
		Advisor advisor = new Advisor(prices, 1);
		assertTrue(!advisor.trustedDoses(prayer()).contains(2));
		Advice a = advisor.decant(prayer(), held(P3, 10));
		assertEquals("Decant 10 into (1)", a.action);
	}

	@Test
	public void noAdviceWhenAHeldDoseCannotBeValued()
	{
		FakePrices prices = prayerPrices();
		prices.checks.put(P3, 2_000L);
		assertNull(new Advisor(prices, 1).decant(prayer(), held(P3, 10)));
	}

	@Test
	public void noAdviceWhenAlreadyInTheBestDose()
	{
		assertNull(new Advisor(prayerPrices(), 1).decant(prayer(), held(P1, 30)));
	}

	@Test
	public void taxFreePotionsAreMarked()
	{
		Map<Integer, Integer> doses = new HashMap<>();
		doses.put(1, ItemID._1DOSE1ENERGY);
		doses.put(4, ItemID._4DOSE1ENERGY);
		PotionFamily energy = new PotionFamily("Energy potion", doses);
		FakePrices prices = new FakePrices()
			.item(ItemID._1DOSE1ENERGY, "Energy potion(1)", 60)
			.item(ItemID._4DOSE1ENERGY, "Energy potion(4)", 200);
		Advice a = new Advisor(prices, 1).decant(energy, held(ItemID._4DOSE1ENERGY, 10));
		assertNotNull(a);

		assertEquals(2_000, a.before);
		assertEquals(2_400 - 150, a.after);
		assertTrue(a.details.contains("Energy potion(1) is tax-free"));
	}

	private static SetRecipe set(int id, String name, int... parts)
	{
		List<SetRecipe.Component> c = new java.util.ArrayList<>();
		for (int p : parts)
		{
			c.add(new SetRecipe.Component(p, p + 1, "Part " + p, 1, false));
		}
		return new SetRecipe(id, id + 1, name, 1, true, c);
	}

	@Test
	public void unpacksWhenPartsPayMore()
	{
		FakePrices prices = new FakePrices()
			.item(1000, "Cheap set", 10_000_000)
			.item(1, "A", 3_500_000).item(2, "B", 3_500_000).item(3, "C", 3_500_000);
		List<Advice> out = new Advisor(prices, 1).sets(Collections.singletonList(set(1000, "Cheap set", 1, 2, 3)),
			held(1000, 2));
		assertEquals(1, out.size());
		Advice a = out.get(0);
		assertEquals(Advice.Type.UNPACK_SET, a.type);
		assertEquals("Unpack 2 sets", a.action);
		assertEquals(2 * 9_800_000L, a.before);
		assertEquals(2 * 3 * 3_430_000L, a.after);
	}

	@Test
	public void packsWhenTheTaxCapMakesTheSetPayMore()
	{
		FakePrices prices = new FakePrices()
			.item(2000, "Big set", 900_000_000)
			.item(4, "D", 300_000_000).item(5, "E", 300_000_000).item(6, "F", 300_000_000);
		List<Advice> out = new Advisor(prices, 1).sets(Collections.singletonList(set(2000, "Big set", 4, 5, 6)),
			held(4, 3, 5, 2, 6, 2));
		assertEquals(1, out.size());
		Advice a = out.get(0);
		assertEquals(Advice.Type.PACK_SET, a.type);
		assertEquals("Pack 6 pieces into 2 sets", a.action);
		assertEquals(2 * 895_000_000L, a.after);
		assertEquals(2 * 3 * 295_000_000L, a.before);
		assertEquals(20_000_000L, a.gain());
	}

	@Test
	public void sharedPartsGoToTheBetterSet()
	{
		FakePrices prices = new FakePrices()
			.item(3000, "Good set", 3_000_000).item(3100, "Okay set", 2_100_000)
			.item(7, "A", 1_000_000).item(8, "B", 1_000_000).item(9, "C", 1_000_000);
		List<SetRecipe> sets = Arrays.asList(set(3100, "Okay set", 7, 9), set(3000, "Good set", 7, 8));
		List<Advice> out = new Advisor(prices, 1).sets(sets, held(7, 1, 8, 1, 9, 1));
		assertEquals(1, out.size());
		assertEquals("Good set", out.get(0).title);
	}

	@Test
	public void noSetAdviceWithoutPrices()
	{
		FakePrices prices = new FakePrices().item(1000, "Set", 10_000).item(1, "A", 1_000);
		assertTrue(new Advisor(prices, 1).sets(Collections.singletonList(set(1000, "Set", 1, 2)), held(1000, 1))
			.isEmpty());
	}

	@Test
	public void ornamentedGodswordIsWorthItsParts()
	{
		FakePrices prices = new FakePrices()
			.item(ItemID.AGSG, "Armadyl godsword (or)", 0)
			.item(ItemID.AGS, "Armadyl godsword", 30_000_000)
			.item(ItemID.AGS_ORNAMENT_KIT, "Armadyl godsword ornament kit", 2_000_000);
		prices.untradeable.add(ItemID.AGSG);
		List<Advice> out = new Advisor(prices, 1).advise(held(ItemID.AGSG, 1), null, null, TakeApart::parts,
			TakeApart::kindOf);
		assertEquals(1, out.size());
		Advice a = out.get(0);
		assertEquals("Remove the kit and sell", a.action);
		assertEquals(0, a.before);
		assertEquals(29_400_000L + 1_960_000L, a.after);
		assertTrue(!a.isGain());
		assertEquals("Sells for 31,360,000 gp", a.headline());
		assertEquals(ItemID.AGSG, a.itemId);
		assertEquals(ItemID.AGS, a.linkId);
	}

	@Test
	public void cannotSellAsIsRowsComeLastAndStayOutOfTheTotal()
	{
		FakePrices prices = prayerPrices()
			.item(ItemID.FEROCIOUS_GLOVES, "Ferocious gloves", 0)
			.item(ItemID.HYDRA_LEATHER, "Hydra leather", 8_000_000);
		prices.untradeable.add(ItemID.FEROCIOUS_GLOVES);
		List<Advice> out = new Advisor(prices, 1).advise(held(ItemID.FEROCIOUS_GLOVES, 1, P3, 10),
			Collections.singletonList(prayer()), null, TakeApart::parts, TakeApart::kindOf);
		assertEquals(2, out.size());
		assertEquals("Prayer potion", out.get(0).title);
		assertEquals("+4,800 gp", out.get(0).headline());
		assertEquals("Ferocious gloves", out.get(1).title);
		assertEquals("Sells for 7,840,000 gp", out.get(1).headline());
		assertEquals(4_800, Advisor.totalGain(out));
	}

	@Test
	public void tradeableItemsAreNotTakenApart()
	{
		FakePrices prices = new FakePrices().item(ItemID.AGS, "Armadyl godsword", 30_000_000);
		assertTrue(new Advisor(prices, 1).advise(held(ItemID.AGS, 1), null, null, TakeApart::parts,
			TakeApart::kindOf).isEmpty());
	}

	@Test
	public void takeApartKinds()
	{
		assertEquals(TakeApart.Kind.REMOVE_KIT, TakeApart.kindOf(ItemID.AGSG));
		assertEquals(TakeApart.Kind.REMOVE_KIT, TakeApart.kindOf(ItemID.DRAGON_PARRYINGDAGGER_T));
		assertEquals(TakeApart.Kind.DISMANTLE, TakeApart.kindOf(ItemID.FEROCIOUS_GLOVES));
		assertEquals(TakeApart.Kind.UNCHARGE, TakeApart.kindOf(ItemID.TOXIC_BLOWPIPE_LOADED));

		assertNull(TakeApart.kindOf(ItemID.BARROWS_AHRIM_HEAD_25));
		assertNull(TakeApart.kind(Arrays.asList("ITEM_AHRIMS_HOOD_0")));

		assertNull(TakeApart.kind(Arrays.asList("ITEM_CRYSTAL_BOW")));
		assertNull(TakeApart.kind(Arrays.asList("ITEM_KRAKEN_TENTACLE")));
	}

	@Test
	public void gainCountsOnlyTwiceTheBuyLimit()
	{
		FakePrices prices = prayerPrices();
		prices.limits.put(P1, 2_000);
		Advice a = new Advisor(prices, 1).decant(prayer(), held(P3, 2_000));

		assertEquals(960_000, a.fullGain());
		assertEquals(640_000, a.gain());
		assertEquals("+640,000 gp", a.headline());
		assertTrue(a.details.contains(
			"Counts 4,000 of 6,000 potions (2x the 4-hour buy limit); the rest, +320,000 gp, sells later"));
		assertEquals(640_000, Advisor.totalGain(Collections.singletonList(a)));

		Advice small = new Advisor(prices, 1).decant(prayer(), held(P3, 10));
		assertEquals(small.fullGain(), small.gain());
		assertTrue(small.details.stream().noneMatch(d -> d.startsWith("Counts")));
	}

	@Test
	public void cappedGainDecidesTheOrder()
	{
		FakePrices prices = prayerPrices()
			.item(1000, "Cheap set", 10_000_000)
			.item(1, "A", 3_500_000).item(2, "B", 3_500_000).item(3, "C", 3_500_000);
		prices.limits.put(P1, 100);
		List<Advice> out = new Advisor(prices, 1).advise(held(P3, 10_000, 1000, 1),
			Collections.singletonList(prayer()), Collections.singletonList(set(1000, "Cheap set", 1, 2, 3)), null,
			null);
		assertEquals("Cheap set", out.get(0).title);
		assertTrue(out.get(1).fullGain() > out.get(0).gain());
	}

	@Test
	public void packedSetsAreCappedByTheSetLimit()
	{
		FakePrices prices = new FakePrices()
			.item(2000, "Big set", 900_000_000)
			.item(4, "D", 300_000_000).item(5, "E", 300_000_000).item(6, "F", 300_000_000);
		prices.limits.put(2000, 1);
		List<Advice> out = new Advisor(prices, 1).sets(Collections.singletonList(set(2000, "Big set", 4, 5, 6)),
			held(4, 3, 5, 3, 6, 3));
		Advice a = out.get(0);
		assertEquals(30_000_000L, a.fullGain());
		assertEquals(20_000_000L, a.gain());
	}

	@Test
	public void sortedByGainAndSmallGainsHidden()
	{
		FakePrices prices = prayerPrices()
			.item(1000, "Cheap set", 10_000_000)
			.item(1, "A", 3_500_000).item(2, "B", 3_500_000).item(3, "C", 3_500_000);
		List<SetRecipe> sets = Collections.singletonList(set(1000, "Cheap set", 1, 2, 3));
		Map<Integer, Long> h = held(P3, 10, 1000, 1);
		List<Advice> all = new Advisor(prices, 1).advise(h, Collections.singletonList(prayer()), sets, null, null);
		assertEquals(2, all.size());
		assertEquals("Cheap set", all.get(0).title);
		assertEquals("Prayer potion", all.get(1).title);
		List<Advice> big = new Advisor(prices, 10_000).advise(h, Collections.singletonList(prayer()), sets, null,
			null);
		assertEquals(1, big.size());
	}
}
