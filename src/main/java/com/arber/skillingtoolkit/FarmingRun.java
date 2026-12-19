package com.arber.skillingtoolkit;

final class FarmingRun
{
	private static final long IDLE_MILLIS = 15 * 60_000L;
	private long lastActivity;
	private boolean manual;

	synchronized boolean record(long now)
	{
		boolean first = !active(now);
		lastActivity = now;
		return first;
	}

	synchronized boolean active(long now)
	{
		return lastActivity > 0 && (manual || now - lastActivity <= IDLE_MILLIS);
	}

	synchronized boolean isManual()
	{
		return manual;
	}

	synchronized void keepOpen(long now)
	{
		if (!active(now))
		{
			lastActivity = 0;
		}
		manual = true;
	}

	synchronized void end()
	{
		manual = false;
		lastActivity = 0;
	}
}
