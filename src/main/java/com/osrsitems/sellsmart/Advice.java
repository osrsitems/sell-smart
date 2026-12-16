package com.osrsitems.sellsmart;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

final class Advice
{
	enum Type
	{
		DECANT("Decant"),
		PACK_SET("Pack set"),
		UNPACK_SET("Unpack set"),
		TAKE_APART("Take apart");

		final String label;

		Type(String label)
		{
			this.label = label;
		}
	}

	final Type type;

	final int itemId;

	final int linkId;
	final String title;

	final String action;

	final long before;

	final long after;

	final long items;

	final List<String> details;

	final Set<Integer> heldIds;

	final long units;
	final long countedUnits;

	Advice(Type type, int itemId, String title, String action, long before, long after, long items,
		List<String> details, Set<Integer> heldIds)
	{
		this(type, itemId, itemId, title, action, before, after, items, details, heldIds, 0, 0);
	}

	Advice(Type type, int itemId, int linkId, String title, String action, long before, long after, long items,
		List<String> details, Set<Integer> heldIds, long units, long countedUnits)
	{
		this.type = type;
		this.itemId = itemId;
		this.linkId = linkId;
		this.title = title;
		this.action = action;
		this.before = before;
		this.after = after;
		this.items = items;
		this.details = Collections.unmodifiableList(details);
		this.heldIds = Collections.unmodifiableSet(heldIds);
		this.units = units;
		this.countedUnits = countedUnits;
	}

	Advice capped(long units, long limitUnits, String unitName)
	{
		if (limitUnits <= 0 || units <= limitUnits)
		{
			return this;
		}
		Advice counted = new Advice(type, itemId, linkId, title, action, before, after, items, details, heldIds,
			units, limitUnits);
		List<String> d = new ArrayList<>(details);
		d.add("Counts " + Advisor.fmt(limitUnits) + " of " + Advisor.fmt(units) + " " + unitName
			+ " (2x the 4-hour buy limit); the rest, +" + Advisor.fmt(fullGain() - counted.gain())
			+ " gp, sells later");
		return new Advice(type, itemId, linkId, title, action, before, after, items, d, heldIds, units, limitUnits);
	}

	long fullGain()
	{
		return after - before;
	}

	long gain()
	{
		long full = fullGain();
		if (units <= 0 || countedUnits >= units)
		{
			return full;
		}
		return (long) ((double) full * countedUnits / units);
	}

	boolean isGain()
	{
		return type != Type.TAKE_APART;
	}

	String headline()
	{
		if (isGain())
		{
			return "+" + Advisor.fmt(gain()) + " gp";
		}
		return "Sells for " + Advisor.fmt(after) + " gp";
	}
}
