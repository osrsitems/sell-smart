package com.osrsitems.sellsmart;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.IntFunction;

final class PotionFamily
{
	static final int POTION_LIST_ENUM = 4826;

	final String name;

	final Map<Integer, Integer> doses;

	PotionFamily(String name, Map<Integer, Integer> doses)
	{
		this.name = name;
		this.doses = Collections.unmodifiableMap(new TreeMap<>(doses));
	}

	int itemFor(int dose)
	{
		Integer id = doses.get(dose);
		return id == null ? -1 : id;
	}

	static List<PotionFamily> load(IntFunction<Map<Integer, Integer>> enums, IntFunction<String> names)
	{
		Map<Integer, Integer> list = enums.apply(POTION_LIST_ENUM);
		if (list == null || list.isEmpty())
		{
			throw new IllegalStateException("Potion list is unavailable");
		}
		List<PotionFamily> families = new ArrayList<>();
		for (int child : new TreeMap<>(list).values())
		{
			Map<Integer, Integer> doses = enums.apply(child);
			if (doses == null)
			{
				continue;
			}
			Map<Integer, Integer> valid = new TreeMap<>();
			for (Map.Entry<Integer, Integer> e : doses.entrySet())
			{
				if (e.getKey() >= 1 && e.getKey() <= 10 && e.getValue() > 0)
				{
					valid.put(e.getKey(), e.getValue());
				}
			}
			if (valid.size() < 2)
			{
				continue;
			}
			int top = ((TreeMap<Integer, Integer>) valid).lastEntry().getValue();
			families.add(new PotionFamily(baseName(names.apply(top)), valid));
		}
		return families;
	}

	static String baseName(String itemName)
	{
		if (itemName == null)
		{
			return "Potion";
		}
		return itemName.replaceFirst("\\s*\\(\\d+\\)$", "");
	}
}
