package com.arber.skillingtoolkit;

/** Measures the XP and time of one full lap from the game's own lap messages. */
final class AgilityLaps
{
	/** A longer gap between two lap messages is a break, not a lap time. */
	static final long MAX_LAP_MILLIS = 10 * 60_000L;
	private boolean measuring;
	private long xpSinceLap;
	private long lapXp;
	private long lapStartedMillis;
	private long lastLapMillis;
	private long bestLapMillis;
	private long courseTotal = -1;
	private String course = "";

	synchronized void gainedXp(long xp)
	{
		if (xp > 0)
		{
			xpSinceLap += xp;
		}
	}

	synchronized void lap(String courseName, long total)
	{
		lap(courseName, total, System.currentTimeMillis());
	}

	synchronized void lap(String courseName, long total, long nowMillis)
	{
		boolean sameCourse = courseName.equals(course);
		if (!sameCourse)
		{
			lapXp = 0;
			lastLapMillis = 0;
			bestLapMillis = 0;
		}
		// The lap in progress when tracking started is only partly measured.
		else if (measuring)
		{
			if (xpSinceLap > 0)
			{
				lapXp = xpSinceLap;
			}
			long taken = nowMillis - lapStartedMillis;
			if (taken > 0 && taken <= MAX_LAP_MILLIS)
			{
				lastLapMillis = taken;
				bestLapMillis = bestLapMillis == 0 ? taken : Math.min(bestLapMillis, taken);
			}
		}
		measuring = true;
		xpSinceLap = 0;
		lapStartedMillis = nowMillis;
		course = courseName;
		courseTotal = total;
	}

	synchronized void reset()
	{
		measuring = false;
		xpSinceLap = 0;
		lapXp = 0;
		lapStartedMillis = 0;
		lastLapMillis = 0;
		bestLapMillis = 0;
		courseTotal = -1;
		course = "";
	}

	synchronized String course()
	{
		return course;
	}

	synchronized long courseTotal()
	{
		return courseTotal;
	}

	synchronized long lapXp()
	{
		return lapXp;
	}

	/** Time of the latest full lap in milliseconds, or 0 before one was timed. */
	synchronized long lastLapMillis()
	{
		return lastLapMillis;
	}

	synchronized long bestLapMillis()
	{
		return bestLapMillis;
	}

	static String formatLapTime(long millis)
	{
		if (millis <= 0)
		{
			return "-";
		}
		long seconds = Math.round(millis / 1000D);
		return seconds / 60 + ":" + String.format("%02d", seconds % 60);
	}
}
