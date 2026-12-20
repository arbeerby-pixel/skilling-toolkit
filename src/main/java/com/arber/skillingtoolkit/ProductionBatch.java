package com.arber.skillingtoolkit;

import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.ItemID;
import net.runelite.api.Skill;

/** Match XP and net material use at the game-tick boundary, independently of GP accounting. */
final class ProductionBatch
{
	private static final int VISIBLE_TICKS = 20;
	private static final int IDLE_AFTER_TICKS = 12;
	private static final int FINISHED_TICKS = 5;
	private static final int THREAD_USES = 5;
	private Map<Integer, Integer> previous = new HashMap<>();
	private Map<Integer, Integer> current = new HashMap<>();
	private final Map<Integer, Integer> recipe = new HashMap<>();
	private Skill xpSkill;
	private Skill skill;
	private int ticksLeft;
	private int material;
	private int remaining;
	private boolean mixedXp;

	static boolean enabled(SkillingToolkitConfig config, Skill skill)
	{
		switch (skill)
		{
			case COOKING:
				return config.cookingBatch();
			case HERBLORE:
				return config.herbloreBatch();
			case CRAFTING:
				return config.craftingBatch();
			case SMITHING:
				return config.smithingBatch();
			case FLETCHING:
				return config.fletchingBatch();
			case FIREMAKING:
				return config.firemakingBatch();
			case CONSTRUCTION:
				return config.constructionBatch();
			default:
				return false;
		}
	}

	static boolean anyEnabled(SkillingToolkitConfig config)
	{
		return config.cookingBatch() || config.herbloreBatch() || config.craftingBatch() || config.smithingBatch()
			|| config.fletchingBatch() || config.firemakingBatch() || config.constructionBatch();
	}

	void gainedXp(Skill gained)
	{
		mixedXp |= xpSkill != null && xpSkill != gained;
		xpSkill = gained;
	}

	void clear()
	{
		previous.clear();
		current.clear();
		xpSkill = null;
		mixedXp = false;
		hide();
	}

	private void hide()
	{
		skill = null;
		ticksLeft = 0;
		recipe.clear();
	}

	void update(Client client, ItemContainer inventory, SkillingToolkitConfig config)
	{
		if (inventory == null)
		{
			clear();
			return;
		}
		current.clear();
		for (Item item : inventory.getItems())
		{
			if (item != null && item.getId() > 0 && item.getQuantity() > 0 && item.getId() != ItemID.COINS_995)
			{
				current.merge(item.getId(), item.getQuantity(), Integer::sum);
			}
		}
		if (current.containsKey(ItemID.PLANK_SACK) && config.constructionBatch())
		{
			PlankSack.includeContents(client, current);
		}
		Skill action = xpSkill;
		xpSkill = null;
		if (mixedXp || (action != null && !enabled(config, action)))
		{
			hide();
		}
		else if (action != null && !previous.isEmpty())
		{
			observe(action);
		}
		else if (skill != null && !enabled(config, skill))
		{
			hide();
		}
		else if (skill == Skill.COOKING && isBurntFood(client))
		{
			// A burn consumes food but grants no Cooking XP. Only continue an observed recipe.
			observe(Skill.COOKING);
		}
		else if (skill == Skill.SMITHING && failedSmelt())
		{
			// Iron ore is lost half the time without a ring of forging; the batch goes on.
			remaining = current.getOrDefault(material, 0) / recipe.get(material);
			ticksLeft = remaining == 0 ? FINISHED_TICKS : VISIBLE_TICKS;
		}
		else if (skill != null && (--ticksLeft <= 0 || ingredientsChanged()))
		{
			hide();
		}
		mixedXp = false;
		Map<Integer, Integer> scratch = previous;
		previous = current;
		current = scratch;
	}

	private boolean isBurntFood(Client client)
	{
		if (recipe.size() != 1 || previous.getOrDefault(material, 0) - current.getOrDefault(material, 0) != 1)
		{
			return false;
		}
		for (Map.Entry<Integer, Integer> entry : current.entrySet())
		{
			if (entry.getValue() > previous.getOrDefault(entry.getKey(), 0))
			{
				ItemComposition product = client.getItemDefinition(entry.getKey());
				if (product != null && product.getName() != null && product.getName().startsWith("Burnt "))
				{
					return true;
				}
			}
		}
		return false;
	}

	private boolean failedSmelt()
	{
		if (recipe.size() != 1 || previous.getOrDefault(material, 0) - current.getOrDefault(material, 0) != recipe.get(material))
		{
			return false;
		}
		for (Map.Entry<Integer, Integer> entry : current.entrySet())
		{
			if (entry.getValue() > previous.getOrDefault(entry.getKey(), 0))
			{
				return false;
			}
		}
		return true;
	}

	private boolean ingredientsChanged()
	{
		for (int id : recipe.keySet())
		{
			if (!current.getOrDefault(id, 0).equals(previous.getOrDefault(id, 0)))
			{
				return true;
			}
		}
		return false;
	}

	private void observe(Skill action)
	{
		// Making a product normally adds an item; building and burning only consume materials.
		boolean output = action == Skill.CONSTRUCTION || action == Skill.FIREMAKING;
		for (Map.Entry<Integer, Integer> entry : current.entrySet())
		{
			if (entry.getValue() > previous.getOrDefault(entry.getKey(), 0))
			{
				output = true;
				break;
			}
		}
		hide();
		if (!output)
		{
			return;
		}
		remaining = Integer.MAX_VALUE;
		for (Map.Entry<Integer, Integer> entry : previous.entrySet())
		{
			int id = entry.getKey();
			int available = current.getOrDefault(id, 0);
			int used = entry.getValue() - available;
			if (used <= 0)
			{
				continue;
			}
			recipe.put(id, used);
			// One thread lasts five items and is only seen leaving on every fifth, so this is its upper bound.
			int actions = id == ItemID.THREAD ? available * THREAD_USES + THREAD_USES - 1 : available / used;
			if (actions < remaining || (actions == remaining && id < material))
			{
				remaining = actions;
				material = id;
			}
		}
		if (recipe.isEmpty() || recipe.size() > 4)
		{
			hide();
			return;
		}
		skill = action;
		ticksLeft = remaining == 0 ? FINISHED_TICKS : VISIBLE_TICKS;
	}

	boolean idle()
	{
		return skill != null && remaining > 0 && ticksLeft <= VISIBLE_TICKS - IDLE_AFTER_TICKS;
	}

	Skill skill()
	{
		return skill;
	}

	int material()
	{
		return material;
	}

	int remaining()
	{
		return remaining;
	}
}
