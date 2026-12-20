package com.arber.skillingtoolkit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class SkillActivityStats
{
	private static final int MAX_TRACKED_ITEMS = 30;

	private final Map<String, ProcessedItemStats> items = new HashMap<>();
	private final int maxItems;

	SkillActivityStats()
	{
		this(MAX_TRACKED_ITEMS);
	}

	SkillActivityStats(int maxItems)
	{
		this.maxItems = maxItems;
	}

	SkillActivityStats copy()
	{
		SkillActivityStats copy = new SkillActivityStats(maxItems);
		for (Map.Entry<String, ProcessedItemStats> entry : items.entrySet())
		{
			copy.items.put(entry.getKey(), entry.getValue().copy());
		}
		return copy;
	}

	void add(int itemId, long processed, long xp, long inputCost, long outputValue, long nowMillis, String activityName)
	{
		if (itemId <= 0 || (processed <= 0 && xp <= 0 && inputCost <= 0 && outputValue <= 0))
		{
			return;
		}

		String normalizedActivityName = ProcessedItemStats.normalizeActivityName(activityName);
		items.computeIfAbsent(activityKey(itemId, normalizedActivityName), ignored -> new ProcessedItemStats(itemId, normalizedActivityName))
			.add(processed, xp, inputCost, outputValue, nowMillis);
		trimOldItems();
	}

	List<ProcessedItemStats> getItemsByRecent()
	{
		List<ProcessedItemStats> sorted = new ArrayList<>();
		for (ProcessedItemStats stats : items.values())
		{
			sorted.add(stats.copy());
		}

		sorted.sort((left, right) ->
		{
			int comparison = Long.compare(right.getLastSeenMillis(), left.getLastSeenMillis());
			if (comparison != 0)
			{
				return comparison;
			}

			comparison = Long.compare(right.getXp(), left.getXp());
			if (comparison != 0)
			{
				return comparison;
			}

			return Long.compare(right.getProcessed(), left.getProcessed());
		});
		return sorted;
	}

	String serialize()
	{
		StringBuilder serialized = new StringBuilder();
		for (ProcessedItemStats stats : getItemsByRecent())
		{
			if (serialized.length() > 0)
			{
				serialized.append('|');
			}

			serialized.append(stats.serialize());
		}
		return serialized.toString();
	}

	void deserialize(String value)
	{
		items.clear();
		if (value == null || value.isBlank())
		{
			return;
		}

		for (String itemValue : value.split("\\|", -1))
		{
			ProcessedItemStats stats = ProcessedItemStats.deserialize(itemValue);
			if (stats != null)
			{
				items.put(activityKey(stats.getItemId(), stats.getActivityName()), stats);
			}
		}
		trimOldItems();
	}

	private void trimOldItems()
	{
		if (items.size() <= maxItems)
		{
			return;
		}

		List<ProcessedItemStats> sorted = getItemsByRecent();
		for (int index = maxItems; index < sorted.size(); index++)
		{
			items.remove(activityKey(sorted.get(index).getItemId(), sorted.get(index).getActivityName()));
		}
	}

	private static String activityKey(int itemId, String activityName)
	{
		return itemId + ":" + activityName;
	}
}
