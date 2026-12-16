package com.osrsitems.sellsmart;

import com.google.common.collect.ImmutableSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import net.runelite.client.game.ItemMapping;

final class TakeApart
{
	enum Kind
	{
		REMOVE_KIT,

		DISMANTLE,

		UNCHARGE
	}

	static final Set<String> KIT_MAPPINGS = ImmutableSet.of("ITEM_DRAGON_DEFENDER", "ITEM_DRAGON_PICKAXE_OR");

	static final Set<String> DISMANTLE_MAPPINGS = ImmutableSet.of(
		"ITEM_HYDRA_LEATHER", "ITEM_HYDRA_TAIL", "ITEM_DRAGONBONE_NECKLACE", "ITEM_BASILISK_JAW",
		"ITEM_HELM_OF_NEITIZNOT", "ITEM_TWISTED_HORNS", "ITEM_ELDRITCH_ORB", "ITEM_HARMONISED_ORB",
		"ITEM_VOLATILE_ORB", "ITEM_NIGHTMARE_STAFF", "ITEM_AVERNIC_TREADS", "ITEM_PRIMORDIAL_BOOTS",
		"ITEM_PEGASIAN_BOOTS", "ITEM_ETERNAL_BOOTS"
	);

	static final Set<String> UNCHARGE_MAPPINGS = ImmutableSet.of(
		"ITEM_TRIDENT_OF_THE_SEAS", "ITEM_TRIDENT_OF_THE_SWAMP", "ITEM_TOXIC_BLOWPIPE",
		"ITEM_TOXIC_STAFF_OFF_THE_DEAD", "ITEM_SERPENTINE_HELM", "ITEM_DRAGONFIRE_SHIELD", "ITEM_DRAGONFIRE_WARD",
		"ITEM_ANCIENT_WYVERN_SHIELD", "ITEM_SANGUINESTI_STAFF", "ITEM_SCYTHE_OF_VITUR", "ITEM_TOME_OF_FIRE",
		"ITEM_TOME_OF_WATER", "ITEM_TOME_OF_EARTH", "ITEM_CRAWS_BOW", "ITEM_VIGGORAS_CHAINMACE",
		"ITEM_THAMMARONS_SCEPTRE", "ITEM_WEBWEAVER_BOW", "ITEM_URSINE_CHAINMACE", "ITEM_ACCURSED_SCEPTRE",
		"ITEM_ACCURSED_SCEPTRE_A", "ITEM_BRYOPHYTAS_STAFF", "ITEM_TUMEKENS_SHADOW", "ITEM_VENATOR_BOW",
		"ITEM_TONALZTICS_OF_RALOS", "ITEM_EYE_OF_AYAK", "ITEM_OBLIGATOR", "ITEM_ZORYAS_TOME"
	);

	private static final String[] BARROWS = {"AHRIMS", "KARILS", "DHAROKS", "GUTHANS", "TORAGS", "VERACS"};

	static final class Part
	{
		final int itemId;
		final long quantity;

		Part(int itemId, long quantity)
		{
			this.itemId = itemId;
			this.quantity = quantity;
		}
	}

	private TakeApart()
	{
	}

	static Kind kind(Collection<String> mappingNames)
	{
		if (mappingNames == null || mappingNames.isEmpty())
		{
			return null;
		}
		Kind kind = null;
		for (String name : mappingNames)
		{
			if (name.endsWith("_0") || isBarrows(name))
			{
				return null;
			}
			if (UNCHARGE_MAPPINGS.contains(name))
			{
				kind = Kind.UNCHARGE;
			}
			else if (kind == null && DISMANTLE_MAPPINGS.contains(name))
			{
				kind = Kind.DISMANTLE;
			}
			else if (kind == null && (name.contains("KIT") || KIT_MAPPINGS.contains(name)))
			{
				kind = Kind.REMOVE_KIT;
			}
		}
		return kind;
	}

	private static boolean isBarrows(String name)
	{
		for (String b : BARROWS)
		{
			if (name.startsWith("ITEM_" + b) || name.startsWith("ITEM_ECHO_" + b))
			{
				return true;
			}
		}
		return false;
	}

	static List<Part> parts(int itemId)
	{
		Collection<ItemMapping> mappings = ItemMapping.map(itemId);
		if (mappings == null || mappings.isEmpty())
		{
			return Collections.emptyList();
		}
		List<String> names = new ArrayList<>();
		for (ItemMapping m : mappings)
		{
			names.add(m.name());
		}
		if (kind(names) == null)
		{
			return Collections.emptyList();
		}
		List<Part> parts = new ArrayList<>();
		for (ItemMapping m : mappings)
		{
			parts.add(new Part(m.getTradeableItem(), m.getQuantity()));
		}
		return parts;
	}

	static Kind kindOf(int itemId)
	{
		Collection<ItemMapping> mappings = ItemMapping.map(itemId);
		if (mappings == null)
		{
			return null;
		}
		List<String> names = new ArrayList<>();
		for (ItemMapping m : mappings)
		{
			names.add(m.name());
		}
		return kind(names);
	}
}
