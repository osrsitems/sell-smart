package com.osrsitems.sellsmart;

interface PriceBook
{
	long price(int itemId);

	long checkPrice(int itemId);

	int buyLimit(int itemId);

	String name(int itemId);

	boolean tradeable(int itemId);
}
