package com.osrsitems.sellsmart;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class SellSmartPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(SellSmartPlugin.class);
		RuneLite.main(args);
	}
}
