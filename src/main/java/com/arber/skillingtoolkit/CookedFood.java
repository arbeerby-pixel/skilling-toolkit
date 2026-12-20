package com.arber.skillingtoolkit;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntFunction;
import net.runelite.api.Item;

/**
 * Counts food as cooked when a Cooking XP drop comes with an ingredient leaving the inventory and a product
 * arriving. XP from lamps, quests or fermenting wine changes no items and is not a cooked meal.
 */
final class CookedFood
{
	private Map<Integer, Integer> previous = new HashMap<>();
	private Map<Integer, Integer> current = new HashMap<>();
	private boolean known;

	/** Call once per tick with the inventory. Returns the food cooked since the last call. */
	int tick(boolean cookingXp, boolean storageOpen, Item[] items, IntFunction<String> names)
	{
		current.clear();
		if (items == null)
		{
			forget();
			return 0;
		}
		for (Item item : items)
		{
			if (item != null && item.getId() > 0 && item.getQuantity() > 0)
			{
				current.merge(item.getId(), item.getQuantity(), Integer::sum);
			}
		}
		int cooked = known && cookingXp && !storageOpen ? Math.min(gained(names), lost()) : 0;
		Map<Integer, Integer> scratch = previous;
		previous = current;
		current = scratch;
		known = true;
		return cooked;
	}

	void forget()
	{
		previous.clear();
		known = false;
	}

	private int gained(IntFunction<String> names)
	{
		int gained = 0;
		for (Map.Entry<Integer, Integer> entry : current.entrySet())
		{
			int more = entry.getValue() - previous.getOrDefault(entry.getKey(), 0);
			if (more > 0)
			{
				String name = names.apply(entry.getKey());
				// Burnt food can arrive on the same tick as the XP of the item before it.
				if (name == null || !name.startsWith("Burnt "))
				{
					gained += more;
				}
			}
		}
		return gained;
	}

	private int lost()
	{
		int lost = 0;
		for (Map.Entry<Integer, Integer> entry : previous.entrySet())
		{
			lost += Math.max(0, entry.getValue() - current.getOrDefault(entry.getKey(), 0));
		}
		return lost;
	}
}
