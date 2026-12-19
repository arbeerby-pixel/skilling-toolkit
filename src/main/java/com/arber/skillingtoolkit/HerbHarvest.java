package com.arber.skillingtoolkit;

import net.runelite.api.ItemID;

/** Harvestable patch states and base XP per herb, used only while picking with an open sack. */
enum HerbHarvest
{
	GUAM(10, ItemID.GRIMY_GUAM_LEAF, 12.5),
	MARRENTILL(17, ItemID.GRIMY_MARRENTILL, 15),
	TARROMIN(24, ItemID.GRIMY_TARROMIN, 18),
	HARRALANDER(31, ItemID.GRIMY_HARRALANDER, 24),
	RANARR(38, ItemID.GRIMY_RANARR_WEED, 30.5),
	TOADFLAX(45, ItemID.GRIMY_TOADFLAX, 38.5),
	IRIT(52, ItemID.GRIMY_IRIT_LEAF, 48.5),
	AVANTOE(59, ItemID.GRIMY_AVANTOE, 61.5),
	HUASCA(66, ItemID.GRIMY_HUASCA, 110),
	KWUARM(74, ItemID.GRIMY_KWUARM, 78),
	SNAPDRAGON(81, ItemID.GRIMY_SNAPDRAGON, 98.5),
	CADANTINE(88, ItemID.GRIMY_CADANTINE, 120),
	LANTADYME(95, ItemID.GRIMY_LANTADYME, 151.5),
	DWARF_WEED(102, ItemID.GRIMY_DWARF_WEED, 192),
	TORSTOL(109, ItemID.GRIMY_TORSTOL, 224.5);

	private final int full;
	final int itemId;
	private final double xp;

	HerbHarvest(int full, int itemId, double xp)
	{
		this.full = full;
		this.itemId = itemId;
		this.xp = xp;
	}

	static HerbHarvest fromPatch(int state)
	{
		for (HerbHarvest crop : values())
		{
			if (state >= crop.full - 2 && state <= crop.full)
			{
				return crop;
			}
		}
		return null;
	}

	long missingFromInventory(long gainedXp, long harvested)
	{
		// Allow fractional XP rounding, the farming outfit and a double pick.
		for (int quantity = 1; quantity <= 2; quantity++)
		{
			double expected = xp * quantity;
			if (gainedXp >= Math.floor(expected) && gainedXp <= Math.ceil(expected * 1.025))
			{
				return Math.max(0, quantity - harvested);
			}
		}
		return 0;
	}
}
