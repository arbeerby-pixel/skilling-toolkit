package com.arber.skillingtoolkit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Item names the player has chosen to leave out of loot. Names are separated by commas; * stands for any text. */
final class LootFilter
{
	static final LootFilter NONE = new LootFilter(Collections.emptyList());
	private final List<Pattern> names;

	private LootFilter(List<Pattern> names)
	{
		this.names = names;
	}

	static LootFilter parse(String text)
	{
		List<Pattern> names = new ArrayList<>();
		for (String entry : entries(text))
		{
			StringBuilder pattern = new StringBuilder();
			for (String part : entry.toLowerCase(Locale.ROOT).split("\\*", -1))
			{
				if (pattern.length() > 0)
				{
					pattern.append(".*");
				}
				pattern.append(Pattern.quote(part));
			}
			names.add(Pattern.compile(entry.contains("*") ? pattern.toString() : Pattern.quote(entry.toLowerCase(Locale.ROOT))));
		}
		return names.isEmpty() ? NONE : new LootFilter(names);
	}

	boolean isEmpty()
	{
		return names.isEmpty();
	}

	boolean ignores(String itemName)
	{
		if (itemName == null || names.isEmpty())
		{
			return false;
		}
		String name = itemName.trim().toLowerCase(Locale.ROOT);
		for (Pattern pattern : names)
		{
			if (pattern.matcher(name).matches())
			{
				return true;
			}
		}
		return false;
	}

	/** The list with one more item name, unchanged when that item is already ignored. */
	static String add(String text, String itemName)
	{
		String name = itemName == null ? "" : itemName.replace(',', ' ').trim();
		if (name.isEmpty() || parse(text).ignores(name))
		{
			return text == null ? "" : text;
		}
		List<String> entries = entries(text);
		entries.add(name);
		return String.join(", ", entries);
	}

	private static List<String> entries(String text)
	{
		List<String> entries = new ArrayList<>();
		if (text != null)
		{
			for (String entry : text.split("[,\\n]"))
			{
				if (!entry.trim().isEmpty())
				{
					entries.add(entry.trim());
				}
			}
		}
		return entries;
	}
}
