package com.osrsitems.sellsmart;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

class FakePrices implements PriceBook
{
	final Map<Integer, Long> prices = new HashMap<>();
	final Map<Integer, Long> checks = new HashMap<>();
	final Map<Integer, Integer> limits = new HashMap<>();
	final Map<Integer, String> names = new HashMap<>();
	final Set<Integer> untradeable = new HashSet<>();

	FakePrices item(int id, String name, long price)
	{
		prices.put(id, price);
		names.put(id, name);
		return this;
	}

	@Override
	public long price(int itemId)
	{
		return prices.getOrDefault(itemId, 0L);
	}

	@Override
	public long checkPrice(int itemId)
	{
		return checks.getOrDefault(itemId, price(itemId));
	}

	@Override
	public int buyLimit(int itemId)
	{
		return limits.getOrDefault(itemId, 0);
	}

	@Override
	public String name(int itemId)
	{
		return names.getOrDefault(itemId, "Item " + itemId);
	}

	@Override
	public boolean tradeable(int itemId)
	{
		return !untradeable.contains(itemId);
	}
}
