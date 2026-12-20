package com.arber.skillingtoolkit;

final class ProcessedItemStats
{
	private final int itemId;
	private final String activityName;
	private long processed;
	private long xp;
	private long inputCost;
	private long outputValue;
	private long firstSeenMillis;
	private long lastSeenMillis;
	private long activeMillis;

	ProcessedItemStats(int itemId)
	{
		this(itemId, "");
	}

	ProcessedItemStats(int itemId, String activityName)
	{
		this.itemId = itemId;
		this.activityName = activityName;
	}

	ProcessedItemStats copy()
	{
		ProcessedItemStats copy = new ProcessedItemStats(itemId, activityName);
		copy.processed = processed;
		copy.xp = xp;
		copy.inputCost = inputCost;
		copy.outputValue = outputValue;
		copy.firstSeenMillis = firstSeenMillis;
		copy.lastSeenMillis = lastSeenMillis;
		copy.activeMillis = activeMillis;
		return copy;
	}

	void add(long processed, long xp, long inputCost, long outputValue, long nowMillis)
	{
		this.processed += Math.max(0L, processed);
		this.xp += Math.max(0L, xp);
		this.inputCost += Math.max(0L, inputCost);
		this.outputValue += Math.max(0L, outputValue);
		if (firstSeenMillis <= 0L)
		{
			firstSeenMillis = nowMillis;
		}
		if (lastSeenMillis > 0 && nowMillis > lastSeenMillis && nowMillis - lastSeenMillis <= 60_000L)
		{
			activeMillis += nowMillis - lastSeenMillis;
		}
		lastSeenMillis = Math.max(lastSeenMillis, nowMillis);
	}

	void addValues(long cost, long output)
	{
		inputCost += Math.max(0L, cost);
		outputValue += Math.max(0L, output);
	}

	String serialize()
	{
		// Training time is saved for every row, so the rate survives a restart.
		return itemId + "," + processed + "," + xp + "," + inputCost + "," + outputValue + "," + firstSeenMillis + ","
			+ lastSeenMillis + "," + activityName + "," + activeMillis;
	}

	static ProcessedItemStats deserialize(String value)
	{
		return deserialize(value, false);
	}

	static ProcessedItemStats deserialize(String value, boolean sourceTotal)
	{
		if (value == null || value.isBlank())
		{
			return null;
		}

		String[] parts = value.split(",", -1);
		if (parts.length < 5)
		{
			return null;
		}

		int itemId = parseInt(parts[0]);
		if (sourceTotal ? !"0".equals(parts[0]) || parts.length < 9 : itemId <= 0)
		{
			return null;
		}

		ProcessedItemStats stats = new ProcessedItemStats(itemId, parts.length > 7 ? normalizeActivityName(parts[7]) : "");
		stats.processed = parseLong(parts[1]);
		stats.xp = parseLong(parts[2]);
		stats.inputCost = parseLong(parts[3]);
		stats.outputValue = parseLong(parts[4]);
		stats.firstSeenMillis = parts.length > 5 ? parseLong(parts[5]) : 0L;
		stats.lastSeenMillis = parts.length > 6 ? parseLong(parts[6]) : stats.firstSeenMillis;
		// Older rows only know when the item was first and last seen.
		stats.activeMillis = parts.length > 8 ? parseLong(parts[8])
			: Math.max(0L, stats.lastSeenMillis - stats.firstSeenMillis);
		return stats;
	}

	int getItemId()
	{
		return itemId;
	}

	String getActivityName()
	{
		return activityName;
	}

	static String normalizeActivityName(String value)
	{
		if (value == null || value.isEmpty())
		{
			return "";
		}

		String normalized = value.replace(',', ' ')
			.replace(';', ' ')
			.replace('|', ' ')
			.replace('#', ' ')
			.replace(':', ' ')
			.replace('=', ' ')
			.replaceAll("\\s+", " ")
			.trim();
		return normalized.length() > 80 ? normalized.substring(0, 80).trim() : normalized;
	}

	long getProcessed()
	{
		return processed;
	}

	long getXp()
	{
		return xp;
	}

	long getInputCost()
	{
		return inputCost;
	}

	long getOutputValue()
	{
		return outputValue;
	}

	long getProfit()
	{
		return outputValue - inputCost;
	}

	/** Time spent on this row, without breaks over one minute. */
	long getDurationMillis()
	{
		return activeMillis;
	}

	long getLastSeenMillis()
	{
		return lastSeenMillis;
	}

	private static int parseInt(String value)
	{
		try
		{
			return Math.max(0, Integer.parseInt(value.trim()));
		}
		catch (NumberFormatException ex)
		{
			return 0;
		}
	}

	private static long parseLong(String value)
	{
		try
		{
			return Math.max(0L, Long.parseLong(value.trim()));
		}
		catch (NumberFormatException ex)
		{
			return 0L;
		}
	}
}
