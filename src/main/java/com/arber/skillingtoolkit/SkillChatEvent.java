package com.arber.skillingtoolkit;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Game messages that tell the toolkit about a skilling result it cannot see in the inventory. */
enum SkillChatEvent
{
	NONE,
	AGILITY_LAP,
	COOKING_BURN,
	PICKPOCKET_PASSED,
	PICKPOCKET_FAILED,
	BIRD_NEST,
	SAILS_TRIMMED;

	private static final Pattern TAGS = Pattern.compile("<[^>]*>");
	private static final Pattern LAP = Pattern.compile("^your (.+?) lap count is: ([\\d,]+)\\.?$");

	static String clean(String message)
	{
		return message == null ? "" : TAGS.matcher(message).replaceAll("").replace('\u00a0', ' ').trim();
	}

	static SkillChatEvent identify(String message)
	{
		String text = clean(message).toLowerCase(Locale.ENGLISH);
		if (text.isEmpty())
		{
			return NONE;
		}
		if (LAP.matcher(text).matches())
		{
			return AGILITY_LAP;
		}
		if (text.startsWith("you accidentally burn "))
		{
			return COOKING_BURN;
		}
		if (text.startsWith("you fail to pick ") && text.endsWith("pocket."))
		{
			return PICKPOCKET_FAILED;
		}
		if (text.startsWith("you pick ") && text.endsWith("pocket."))
		{
			return PICKPOCKET_PASSED;
		}
		if (text.contains("bird's nest falls out of the tree"))
		{
			return BIRD_NEST;
		}
		if (text.startsWith("you trim the sails, catching the wind")
			|| text.startsWith("you release the wind mote for a burst of speed"))
		{
			return SAILS_TRIMMED;
		}
		return NONE;
	}

	/** Course name with its original capitals, or an empty string for other messages. */
	static String lapCourse(String message)
	{
		String text = clean(message);
		Matcher lap = LAP.matcher(text.toLowerCase(Locale.ENGLISH));
		return lap.matches() ? text.substring(lap.start(1), lap.end(1)) : "";
	}

	/** The course total the game reports, or -1 for other messages. */
	static long lapTotal(String message)
	{
		Matcher lap = LAP.matcher(clean(message).toLowerCase(Locale.ENGLISH));
		if (!lap.matches())
		{
			return -1L;
		}
		try
		{
			return Long.parseLong(lap.group(2).replace(",", ""));
		}
		catch (NumberFormatException ex)
		{
			return -1L;
		}
	}
}
