package com.osrsitems.sellsmart;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.IntFunction;

final class Advisor
{
	static final long VIAL_FEE = 5;

	static final double MAX_SOURCE_GAP = 0.25;

	static final double MAX_MEDIAN_GAP = 0.40;

	static final int LARGE_STACK_LIMITS = 2;

	private final PriceBook prices;
	private final long minGain;

	Advisor(PriceBook prices, long minGain)
	{
		this.prices = prices;
		this.minGain = Math.max(1, minGain);
	}

	static long totalGain(List<Advice> advice)
	{
		long total = 0;
		for (Advice a : advice)
		{
			if (a.isGain())
			{
				total += a.gain();
			}
		}
		return total;
	}

	List<Advice> advise(Map<Integer, Long> held, List<PotionFamily> potions, List<SetRecipe> sets,
		IntFunction<List<TakeApart.Part>> partsOf, IntFunction<TakeApart.Kind> kindOf)
	{
		List<Advice> out = new ArrayList<>();
		if (potions != null)
		{
			for (PotionFamily f : potions)
			{
				Advice a = decant(f, held);
				if (a != null)
				{
					out.add(a);
				}
			}
		}
		if (sets != null)
		{
			out.addAll(sets(sets, held));
		}
		if (partsOf != null)
		{
			for (Map.Entry<Integer, Long> e : held.entrySet())
			{
				Advice a = takeApart(e.getKey(), e.getValue(), partsOf.apply(e.getKey()), kindOf.apply(e.getKey()));
				if (a != null)
				{
					out.add(a);
				}
			}
		}
		out.removeIf(a -> a.gain() < minGain);

		out.sort(Comparator.comparing((Advice a) -> !a.isGain()).thenComparing(Comparator.comparingLong(Advice::gain)
			.reversed()).thenComparing(a -> a.title));
		return out;
	}

	long net(int itemId)
	{
		return GeTax.afterTax(itemId, prices.price(itemId));
	}

	Set<Integer> trustedDoses(PotionFamily f)
	{
		Map<Integer, Double> perDose = new HashMap<>();
		for (Map.Entry<Integer, Integer> e : f.doses.entrySet())
		{
			int id = e.getValue();
			long p = prices.price(id);
			long c = prices.checkPrice(id);
			if (p <= 0 || c <= 0)
			{
				continue;
			}
			if (Math.abs(p - c) > MAX_SOURCE_GAP * Math.max(p, c))
			{
				continue;
			}
			perDose.put(e.getKey(), (double) net(id) / e.getKey());
		}
		Set<Integer> trusted = new HashSet<>();
		if (perDose.size() < 2)
		{
			return trusted;
		}
		double[] values = perDose.values().stream().mapToDouble(Double::doubleValue).sorted().toArray();
		double median = values.length % 2 == 1 ? values[values.length / 2]
			: (values[values.length / 2 - 1] + values[values.length / 2]) / 2;
		for (Map.Entry<Integer, Double> e : perDose.entrySet())
		{
			if (Math.abs(e.getValue() - median) <= MAX_MEDIAN_GAP * median)
			{
				trusted.add(e.getKey());
			}
		}
		return trusted;
	}

	Advice decant(PotionFamily f, Map<Integer, Long> held)
	{
		long doses = 0;
		long potions = 0;
		long before = 0;
		Set<Integer> heldIds = new HashSet<>();
		Map<Integer, Long> heldByDose = new HashMap<>();
		Set<Integer> trusted = trustedDoses(f);
		for (Map.Entry<Integer, Integer> e : f.doses.entrySet())
		{
			long n = held.getOrDefault(e.getValue(), 0L);
			if (n <= 0)
			{
				continue;
			}
			if (!trusted.contains(e.getKey()))
			{
				return null;
			}
			heldIds.add(e.getValue());
			heldByDose.put(e.getKey(), n);
			doses += n * e.getKey();
			potions += n;
			before += n * net(e.getValue());
		}
		if (potions == 0)
		{
			return null;
		}

		int bestDose = -1;
		long bestValue = Long.MIN_VALUE;
		long bestCount = 0;
		long bestRest = 0;
		long bestVials = 0;
		for (int dose : f.doses.keySet())
		{
			if (!trusted.contains(dose))
			{
				continue;
			}
			long count = doses / dose;
			long rest = doses % dose;
			if (rest > 0 && !trusted.contains((int) rest))
			{
				continue;
			}
			long value = count * net(f.itemFor(dose)) + (rest > 0 ? net(f.itemFor((int) rest)) : 0);
			long vials = Math.max(0, count + (rest > 0 ? 1 : 0) - potions);
			value -= vials * VIAL_FEE;
			if (value > bestValue)
			{
				bestValue = value;
				bestDose = dose;
				bestCount = count;
				bestRest = rest;
				bestVials = vials;
			}
		}
		if (bestDose < 0 || bestValue <= before)
		{
			return null;
		}
		if (heldByDose.size() == 1 && heldByDose.containsKey(bestDose))
		{
			return null;
		}

		int target = f.itemFor(bestDose);
		List<String> details = new ArrayList<>();
		details.add(perDoseLine(f, heldByDose.keySet(), bestDose));
		List<String> low = new ArrayList<>();
		for (int dose : f.doses.keySet())
		{
			if (!trusted.contains(dose))
			{
				low.add("(" + dose + ")");
			}
		}
		if (!low.isEmpty())
		{
			details.add("Low volume, not used: " + String.join(" ", low));
		}
		details.add(fmt(potions) + " potions become " + fmt(bestCount + (bestRest > 0 ? 1 : 0)));
		if (bestRest > 0)
		{
			details.add("1 left over as (" + bestRest + ")");
		}
		if (bestVials > 0)
		{
			details.add("Needs " + fmt(bestVials) + " more vials (" + VIAL_FEE + " gp each at Bob Barter)");
		}
		addSaleNotes(details, target);
		return new Advice(Advice.Type.DECANT, target, f.name,
			"Decant " + fmt(potions) + " into (" + bestDose + ")", before, bestValue, potions, details, heldIds)
			.capped(bestCount, limitUnits(target, 1), "potions");
	}

	String perDoseLine(PotionFamily f, Set<Integer> heldDoses, int target)
	{
		List<String> held = new ArrayList<>();
		for (int dose : new java.util.TreeSet<>(heldDoses))
		{
			if (dose != target)
			{
				held.add("(" + dose + ") " + fmt(net(f.itemFor(dose)) / dose));
			}
		}
		return "Per dose: " + String.join(", ", held) + " -> (" + target + ") "
			+ fmt(net(f.itemFor(target)) / target);
	}

	long limitUnits(int itemId, long perUnit)
	{
		int limit = prices.buyLimit(itemId);
		return limit <= 0 ? 0 : Math.max(1, (long) LARGE_STACK_LIMITS * limit / perUnit);
	}

	long partsNet(SetRecipe set)
	{
		long sum = 0;
		for (SetRecipe.Component c : set.components)
		{
			if (prices.price(c.id) <= 0)
			{
				return -1;
			}
			sum += c.quantity * net(c.id);
		}
		return sum;
	}

	List<Advice> sets(List<SetRecipe> sets, Map<Integer, Long> held)
	{
		List<Advice> out = new ArrayList<>();
		Map<Integer, Long> loose = new HashMap<>(held);
		List<SetRecipe> packable = new ArrayList<>();
		for (SetRecipe set : sets)
		{
			if (prices.price(set.id) <= 0)
			{
				continue;
			}
			long setNet = net(set.id);
			long partsNet = partsNet(set);
			if (partsNet < 0)
			{
				continue;
			}
			long whole = held.getOrDefault(set.id, 0L);
			if (whole > 0 && partsNet > setNet)
			{
				List<String> details = new ArrayList<>();
				details.add("Set " + fmt(setNet) + ", parts " + fmt(partsNet) + " after tax");
				details.add("Unpack at a Grand Exchange clerk (Sets)");
				long cap = 0;
				for (SetRecipe.Component c : set.components)
				{
					addSaleNotes(details, c.id);
					long l = limitUnits(c.id, c.quantity);
					if (l > 0)
					{
						cap = cap == 0 ? l : Math.min(cap, l);
					}
				}
				Set<Integer> ids = new HashSet<>(Arrays.asList(set.id));
				out.add(new Advice(Advice.Type.UNPACK_SET, set.id, set.name,
					"Unpack " + fmt(whole) + (whole == 1 ? " set" : " sets"),
					whole * setNet, whole * partsNet, whole, details, ids).capped(whole, cap, "sets"));
			}
			if (setNet > partsNet)
			{
				packable.add(set);
			}
		}

		packable.sort(Comparator.comparingLong((SetRecipe s) -> net(s.id) - partsNet(s)).reversed());
		for (SetRecipe set : packable)
		{
			long k = Long.MAX_VALUE;
			for (SetRecipe.Component c : set.components)
			{
				k = Math.min(k, loose.getOrDefault(c.id, 0L) / c.quantity);
			}
			if (k <= 0 || k == Long.MAX_VALUE)
			{
				continue;
			}
			Set<Integer> ids = new HashSet<>();
			for (SetRecipe.Component c : set.components)
			{
				loose.merge(c.id, -k * c.quantity, Long::sum);
				ids.add(c.id);
			}
			long setNet = net(set.id);
			long partsNet = partsNet(set);
			List<String> details = new ArrayList<>();
			details.add("Set " + fmt(setNet) + ", parts " + fmt(partsNet) + " after tax");
			details.add("Pack at a Grand Exchange clerk (Sets), parts unnoted");
			addSaleNotes(details, set.id);
			long pieces = 0;
			for (SetRecipe.Component c : set.components)
			{
				pieces += k * c.quantity;
			}
			out.add(new Advice(Advice.Type.PACK_SET, set.id, set.name,
				"Pack " + fmt(pieces) + " pieces into " + fmt(k) + (k == 1 ? " set" : " sets"),
				k * partsNet, k * setNet, pieces, details, ids).capped(k, limitUnits(set.id, 1), "sets"));
		}
		return out;
	}

	Advice takeApart(int itemId, long count, List<TakeApart.Part> parts, TakeApart.Kind kind)
	{
		if (count <= 0 || kind == null || parts == null || parts.isEmpty() || prices.tradeable(itemId))
		{
			return null;
		}
		long each = 0;
		List<String> names = new ArrayList<>();
		int shown = -1;
		long best = -1;
		for (TakeApart.Part p : parts)
		{
			if (!prices.tradeable(p.itemId) || prices.price(p.itemId) <= 0)
			{
				continue;
			}
			long v = p.quantity * net(p.itemId);
			each += v;
			names.add((p.quantity > 1 ? fmt(p.quantity) + " x " : "") + prices.name(p.itemId));
			if (v > best)
			{
				best = v;
				shown = p.itemId;
			}
		}
		if (shown < 0)
		{
			return null;
		}
		List<String> details = new ArrayList<>();
		details.add("Sell " + String.join(" + ", names));
		String action;
		switch (kind)
		{
			case UNCHARGE:
				action = "Uncharge and sell";
				details.add("Charges left inside are not counted");
				break;
			case DISMANTLE:
				action = "Dismantle and sell";
				break;
			default:
				action = "Remove the kit and sell";
				break;
		}
		for (TakeApart.Part p : parts)
		{
			addSaleNotes(details, p.itemId);
		}
		if (count > 1)
		{
			action += " " + fmt(count);
		}
		Set<Integer> ids = new HashSet<>();
		ids.add(itemId);
		return new Advice(Advice.Type.TAKE_APART, itemId, shown, prices.name(itemId), action, 0, count * each, count,
			details, ids, 0, 0);
	}

	private void addSaleNotes(List<String> details, int itemId)
	{
		if (GeTax.isExempt(itemId))
		{
			details.add(prices.name(itemId) + " is tax-free");
		}
	}

	static String fmt(long n)
	{
		return NumberFormat.getIntegerInstance(Locale.US).format(n);
	}
}
