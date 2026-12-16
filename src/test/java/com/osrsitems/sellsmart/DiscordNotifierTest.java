package com.osrsitems.sellsmart;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import org.junit.Test;

public class DiscordNotifierTest
{
	private static Advice idea(Advice.Type type, String title, String action, long gain)
	{
		return new Advice(type, 1, title, action, 0, gain, 1, Collections.emptyList(),
			new HashSet<>(Arrays.asList(1)));
	}

	@Test
	public void acceptsOnlyDiscordWebhookUrls()
	{
		assertTrue(DiscordNotifier.isValidUrl("https://discord.com/api/webhooks/123/abc"));
		assertTrue(DiscordNotifier.isValidUrl(" https://discordapp.com/api/webhooks/123/abc "));
		assertFalse(DiscordNotifier.isValidUrl(""));
		assertFalse(DiscordNotifier.isValidUrl(null));
		assertFalse(DiscordNotifier.isValidUrl("https://discord.com/api/webhooks/"));
		assertFalse(DiscordNotifier.isValidUrl("http://discord.com/api/webhooks/123/abc"));
		assertFalse(DiscordNotifier.isValidUrl("https://discord.com.evil.example/api/webhooks/1/a"));
		assertFalse(DiscordNotifier.isValidUrl("https://example.com/?u=https://discord.com/api/webhooks/1/a"));
		assertFalse(DiscordNotifier.isValidUrl("https://discord.com/api/webhooks/1/a b"));
	}

	@Test
	public void messageHasItemActionAndGainOnly()
	{
		assertEquals("Torva armour set: pack 3 pieces into 1 set for +3.0M gp",
			DiscordNotifier.line(idea(Advice.Type.PACK_SET, "Torva armour set", "Pack 3 pieces into 1 set",
				3_030_097)));
		assertEquals("Super restore: decant 173 into (1) for +182K gp",
			DiscordNotifier.line(idea(Advice.Type.DECANT, "Super restore", "Decant 173 into (1)", 182_086)));
		assertEquals("2,790", DiscordNotifier.shortGp(2_790));
		assertEquals("1.2B", DiscordNotifier.shortGp(1_200_000_000L));
	}

	@Test
	public void eachIdeaIsSentOncePerLogin()
	{
		DiscordNotifier n = new DiscordNotifier();
		List<Advice> first = Arrays.asList(
			idea(Advice.Type.PACK_SET, "Torva armour set", "Pack 3 pieces into 1 set", 3_000_000),
			idea(Advice.Type.DECANT, "Saradomin brew", "Decant 60 into (4)", 500),
			idea(Advice.Type.TAKE_APART, "Ferocious gloves", "Dismantle and sell", 8_000_000));

		assertEquals(1, n.newLines(first, 1_000).size());

		List<Advice> again = Arrays.asList(
			idea(Advice.Type.PACK_SET, "Torva armour set", "Pack 6 pieces into 2 sets", 6_000_000),
			idea(Advice.Type.DECANT, "Prayer potion", "Decant 10 into (1)", 4_800));
		List<String> lines = n.newLines(again, 1_000);
		assertEquals(Collections.singletonList("Prayer potion: decant 10 into (1) for +4,800 gp"), lines);
		n.reset();
		assertEquals(2, n.newLines(again, 1_000).size());
	}
}
