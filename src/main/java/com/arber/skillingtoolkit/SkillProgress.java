package com.arber.skillingtoolkit;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.runelite.api.Experience;
import net.runelite.api.Skill;

/** Session progress for one skill. Breaks longer than a minute do not count as training time. */
final class SkillProgress
{
	static final long IDLE_GAP_MILLIS = 60_000L;
	static final long MIN_RATE_MILLIS = 30_000L;
	private static final int RECENT_DROPS = 8;
	private final int[] recentDrops = new int[RECENT_DROPS];
	private int dropCount;
	private int currentXp = -1;
	private long ratedXp;
	private long activeMillis;
	private long lastGainMillis;

	synchronized void baseline(int xp)
	{
		if (xp >= 0)
		{
			currentXp = xp;
		}
	}

	synchronized void gained(int xp, int totalXp, long nowMillis)
	{
		if (totalXp >= 0)
		{
			currentXp = totalXp;
		}
		if (xp <= 0)
		{
			return;
		}
		long gap = nowMillis - lastGainMillis;
		// The first drop after a break has no measured training time behind it.
		if (lastGainMillis > 0 && gap >= 0 && gap <= IDLE_GAP_MILLIS)
		{
			activeMillis += gap;
			ratedXp += xp;
		}
		lastGainMillis = nowMillis;
		recentDrops[dropCount++ % RECENT_DROPS] = xp;
	}

	synchronized void reset()
	{
		dropCount = 0;
		ratedXp = 0;
		activeMillis = 0;
		lastGainMillis = 0;
	}

	synchronized Snapshot snapshot()
	{
		int samples = Math.min(dropCount, RECENT_DROPS);
		long sum = 0;
		for (int index = 0; index < samples; index++)
		{
			sum += recentDrops[index];
		}
		long rate = activeMillis < MIN_RATE_MILLIS ? 0L : ratedXp * 3_600_000L / activeMillis;
		return new Snapshot(currentXp, rate, samples == 0 ? 0L : Math.max(1L, sum / samples));
	}

	static final class Snapshot
	{
		final int xp;
		final long xpPerHour;
		final long xpPerAction;

		Snapshot(int xp, long xpPerHour, long xpPerAction)
		{
			this.xp = xp;
			this.xpPerHour = xpPerHour;
			this.xpPerAction = xpPerAction;
		}

		boolean known()
		{
			return xp >= 0;
		}

		/** Past 99 the target is the next virtual level. */
		int level()
		{
			return known() ? Experience.getLevelForXp(xp) : 0;
		}

		boolean maxed()
		{
			return level() >= Experience.MAX_VIRT_LEVEL;
		}

		long xpLeft()
		{
			return !known() || maxed() ? 0L : Math.max(0L, Experience.getXpForLevel(level() + 1) - xp);
		}

		int percent()
		{
			if (!known() || maxed())
			{
				return known() ? 100 : 0;
			}
			long start = Experience.getXpForLevel(level());
			long end = Experience.getXpForLevel(level() + 1);
			return end <= start ? 100 : (int) Math.max(0L, Math.min(100L, (xp - start) * 100L / (end - start)));
		}

		/** Actions left at the average of the latest XP drops, or -1 before the first drop. */
		long actionsLeft()
		{
			return actionsFor(xpLeft(), xpPerAction);
		}

		/** Milliseconds of training left at the current rate, or -1 without a rate. */
		long millisLeft()
		{
			return xpPerHour <= 0 || maxed() ? -1L : xpLeft() * 3_600_000L / xpPerHour;
		}
	}

	static long actionsFor(long xpLeft, long xpPerAction)
	{
		return xpPerAction <= 0 ? -1L : (xpLeft + xpPerAction - 1) / xpPerAction;
	}

	/** Skills with a running estimate, the one closest to its next level first. */
	static List<Skill> soonest(Map<Skill, Snapshot> progress, int limit)
	{
		List<Skill> skills = new ArrayList<>();
		for (Map.Entry<Skill, Snapshot> entry : progress.entrySet())
		{
			if (entry.getValue() != null && entry.getValue().millisLeft() >= 0)
			{
				skills.add(entry.getKey());
			}
		}
		skills.sort(Comparator.comparingLong(skill -> progress.get(skill).millisLeft()));
		return skills.size() > limit ? new ArrayList<>(skills.subList(0, limit)) : skills;
	}

	static String formatDuration(long millis)
	{
		if (millis < 0)
		{
			return "-";
		}
		long minutes = (millis + 59_999L) / 60_000L;
		if (minutes < 60)
		{
			return Math.max(1L, minutes) + "m";
		}
		long hours = minutes / 60;
		return hours >= 100 ? hours + "h" : hours + "h " + minutes % 60 + "m";
	}
}
