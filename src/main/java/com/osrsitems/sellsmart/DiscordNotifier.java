package com.osrsitems.sellsmart;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class DiscordNotifier
{
	static final int MAX_LINES = 10;
	private static final String[] ALLOWED_PREFIXES = {
		"https://discord.com/api/webhooks/",
		"https://discordapp.com/api/webhooks/"
	};

	private final Set<String> sent = new HashSet<>();

	static boolean isValidUrl(String url)
	{
		if (url == null)
		{
			return false;
		}
		String u = url.trim();
		for (String prefix : ALLOWED_PREFIXES)
		{
			if (u.startsWith(prefix) && u.length() > prefix.length() && !u.contains(" "))
			{
				return true;
			}
		}
		return false;
	}

	static String line(Advice a)
	{
		String action = a.action.isEmpty() ? a.action
			: Character.toLowerCase(a.action.charAt(0)) + a.action.substring(1);
		return a.title + ": " + action + " for +" + shortGp(a.gain()) + " gp";
	}

	static String shortGp(long gp)
	{
		if (gp >= 1_000_000_000L)
		{
			return String.format(java.util.Locale.US, "%.1fB", gp / 1e9);
		}
		if (gp >= 1_000_000L)
		{
			return String.format(java.util.Locale.US, "%.1fM", gp / 1e6);
		}
		if (gp >= 10_000L)
		{
			return String.format(java.util.Locale.US, "%dK", gp / 1_000);
		}
		return Advisor.fmt(gp);
	}

	List<String> newLines(List<Advice> advice, long minGain)
	{
		List<String> lines = new ArrayList<>();
		for (Advice a : advice)
		{
			if (!a.isGain() || a.gain() < minGain)
			{
				continue;
			}
			String key = a.type + "|" + a.title;
			if (sent.add(key) && lines.size() < MAX_LINES)
			{
				lines.add(line(a));
			}
		}
		return lines;
	}

	void reset()
	{
		sent.clear();
	}
}
