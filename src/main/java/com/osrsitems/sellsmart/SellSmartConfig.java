package com.osrsitems.sellsmart;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Units;

@ConfigGroup(SellSmartConfig.GROUP)
public interface SellSmartConfig extends Config
{
	String GROUP = "sellsmart";

	@ConfigItem(
		keyName = "showPotions",
		name = "Potions",
		description = "Show potions that sell for more in another dose size",
		position = 1
	)
	default boolean showPotions()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showSets",
		name = "Item sets",
		description = "Show item sets that sell for more packed or unpacked",
		position = 2
	)
	default boolean showSets()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showTakeApart",
		name = "Ornament kits and upgrades",
		description = "Show untradeable items whose kit or parts can be sold",
		position = 3
	)
	default boolean showTakeApart()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showCharged",
		name = "Charged gear",
		description = "Also show charged gear that can be sold once uncharged",
		position = 4
	)
	default boolean showCharged()
	{
		return false;
	}

	@Units(" gp")
	@ConfigItem(
		keyName = "minimumGain",
		name = "Minimum gain",
		description = "Hide ideas that gain less than this",
		position = 5
	)
	default int minimumGain()
	{
		return 1000;
	}

	@ConfigItem(
		keyName = "showTooltips",
		name = "Item tooltips",
		description = "Show the idea when you hover over an item in your bank or inventory",
		position = 6
	)
	default boolean showTooltips()
	{
		return true;
	}

	@ConfigItem(
		keyName = "webhookUrl",
		name = "Discord webhook URL",
		description = "Optional. Your own Discord webhook: when you open your bank, new ideas are posted there"
			+ " (item name, action and gp only). Leave empty to turn off.",
		secret = true,
		position = 7
	)
	default String webhookUrl()
	{
		return "";
	}
}
