package com.arber.skillingtoolkit;

import java.awt.Color;
import java.util.EnumSet;
import java.util.Locale;
import net.runelite.api.ItemID;
import net.runelite.api.ObjectComposition;
import net.runelite.api.gameval.ObjectID;

enum Workstation
{
	NONE(0),
	RANGE(ItemID.RAW_LOBSTER),
	FIRE(ItemID.TINDERBOX),
	ANVIL(ItemID.HAMMER),
	FURNACE(ItemID.STEEL_BAR),
	SPINNING(ItemID.BALL_OF_WOOL),
	LOOM(ItemID.WOOL),
	POTTERY(ItemID.SOFT_CLAY),
	KILN(ItemID.BOWL);

	static final Color COLOR = new Color(112, 220, 207);
	final int icon;

	Workstation(int icon)
	{
		this.icon = icon;
	}

	static EnumSet<Workstation> enabled(SkillingToolkitConfig config)
	{
		EnumSet<Workstation> enabled = EnumSet.noneOf(Workstation.class);
		if (config.cookingRanges())
		{
			enabled.add(RANGE);
		}
		if (config.cookingFires())
		{
			enabled.add(FIRE);
		}
		if (config.smithingAnvils())
		{
			enabled.add(ANVIL);
		}
		if (config.smithingFurnaces())
		{
			enabled.add(FURNACE);
		}
		if (config.craftingWheels())
		{
			enabled.add(SPINNING);
		}
		if (config.craftingLooms())
		{
			enabled.add(LOOM);
		}
		if (config.craftingPottery())
		{
			enabled.add(POTTERY);
			enabled.add(KILN);
		}
		return enabled;
	}

	static Workstation identify(int id, ObjectComposition object)
	{
		// Some standard stations only support using an item on them, without a left-click action.
		switch (id)
		{
			case ObjectID.RANGE:
			case ObjectID.COOKSQUESTRANGE:
			case ObjectID.HOS_COOKING_RANGE:
				return RANGE;
			case ObjectID.FIRE:
				return FIRE;
			case ObjectID.ANVIL:
				return ANVIL;
			case ObjectID.FURNACE:
			case ObjectID.FURNACE2:
				return FURNACE;
			case ObjectID.SPINNINGWHEEL:
				return SPINNING;
			case ObjectID.LOOM:
				return LOOM;
			case ObjectID.POTTERYWHEEL:
				return POTTERY;
			case ObjectID.POTTERYOVEN:
				return KILN;
			default:
				break;
		}
		if (object == null || object.getName() == null || object.getActions() == null)
		{
			return NONE;
		}
		String name = object.getName().toLowerCase(Locale.ENGLISH);
		for (String action : object.getActions())
		{
			if (action == null)
			{
				continue;
			}
			switch (action.toLowerCase(Locale.ENGLISH))
			{
				case "cook":
				case "cook-at":
					if (name.contains("range") || name.contains("oven") || name.contains("stove"))
					{
						return RANGE;
					}
					if (name.contains("fire") || name.contains("brazier"))
					{
						return FIRE;
					}
					break;
				case "smith":
					return name.contains("anvil") ? ANVIL : NONE;
				case "smelt":
					return name.contains("furnace") ? FURNACE : NONE;
				case "spin":
					return name.contains("spinning wheel") ? SPINNING : NONE;
				case "weave":
					return name.contains("loom") ? LOOM : NONE;
				case "craft":
					if (name.contains("potter") && name.contains("wheel"))
					{
						return POTTERY;
					}
					break;
				case "fire":
					return name.contains("pottery oven") || name.contains("kiln") ? KILN : NONE;
				default:
					break;
			}
		}
		return NONE;
	}
}
