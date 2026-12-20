package com.arber.skillingtoolkit;

/** Announces a countdown once, when it runs out after having been seen running. */
final class ReadyNotice
{
	private long armedFor;

	/** True exactly once for each countdown that was first seen before it was ready. */
	boolean due(long readyAtMillis, long nowMillis)
	{
		if (readyAtMillis <= 0)
		{
			armedFor = 0;
			return false;
		}
		if (nowMillis < readyAtMillis)
		{
			armedFor = readyAtMillis;
			return false;
		}
		if (armedFor != readyAtMillis)
		{
			return false;
		}
		armedFor = 0;
		return true;
	}
}
