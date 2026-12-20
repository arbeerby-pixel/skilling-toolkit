package com.arber.skillingtoolkit;

import java.util.HashMap;
import java.util.Map;
import net.runelite.api.ItemID;
import net.runelite.api.gameval.ObjectID;

public enum MiningTarget
{
	OFF("Off", 0),
	ALL("All supported rocks", 0),
	MOTHERLODE("Motherlode veins", ItemID.PAYDIRT, ObjectID.MOTHERLODE_ORE_SINGLE,
		ObjectID.MOTHERLODE_ORE_LEFT, ObjectID.MOTHERLODE_ORE_MIDDLE, ObjectID.MOTHERLODE_ORE_RIGHT),
	CLAY("Clay", ItemID.CLAY, ObjectID.CLAYROCK1, ObjectID.CLAYROCK2),
	COPPER("Copper", ItemID.COPPER_ORE, ObjectID.COPPERROCK1, ObjectID.COPPERROCK2),
	TIN("Tin", ItemID.TIN_ORE, ObjectID.TINROCK1, ObjectID.TINROCK2),
	IRON("Iron", ItemID.IRON_ORE, ObjectID.IRONROCK1, ObjectID.IRONROCK2, ObjectID.PRIF_MINE_IRONROCK1,
		ObjectID.GIM_IRONROCK),
	SILVER("Silver", ItemID.SILVER_ORE, ObjectID.SILVERROCK1, ObjectID.SILVERROCK2, ObjectID.PRIF_MINE_SILVERROCK1),
	COAL("Coal", ItemID.COAL, ObjectID.COALROCK1, ObjectID.COALROCK2, ObjectID.PRIF_MINE_COALROCK1),
	GOLD("Gold", ItemID.GOLD_ORE, ObjectID.GOLDROCK1, ObjectID.GOLDROCK2, ObjectID.PRIF_MINE_GOLDROCK1),
	MITHRIL("Mithril", ItemID.MITHRIL_ORE, ObjectID.MITHRILROCK1, ObjectID.MITHRILROCK2, ObjectID.PRIF_MINE_MITHRILROCK1),
	ADAMANTITE("Adamantite", ItemID.ADAMANTITE_ORE, ObjectID.ADAMANTITEROCK1, ObjectID.ADAMANTITEROCK2,
		ObjectID.PRIF_MINE_ADAMANTITEROCK1),
	RUNITE("Runite", ItemID.RUNITE_ORE, ObjectID.RUNITEROCK1, ObjectID.RUNITEROCK2, ObjectID.PRIF_MINE_RUNITEROCK1),
	GEMS("Gem rocks", ItemID.UNCUT_SAPPHIRE, ObjectID.GEMROCK1, ObjectID.GEMROCK,
		ObjectID.VILLAGE_GEM_ROCK1, ObjectID.VILLAGE_GEM_ROCK2, ObjectID.VILLAGE_GEM_ROCK3),
	AMETHYST("Amethyst", ItemID.AMETHYST, ObjectID.AMETHYSTROCK1, ObjectID.AMETHYSTROCK2),
	SANDSTONE("Sandstone", ItemID.SANDSTONE_1KG, ObjectID.ENAKH_SANDSTONE_ROCKS),
	GRANITE("Granite", ItemID.GRANITE_500G, ObjectID.ENAKH_GRANITE_ROCKS),
	LIMESTONE("Limestone", ItemID.LIMESTONE, ObjectID.LIMESTONE_ROCK1, ObjectID.LIMESTONE_ROCK2, ObjectID.LIMESTONE_ROCK3);

	private static final Map<Integer, MiningTarget> ROCKS = new HashMap<>();
	static
	{
		for (MiningTarget type : values())
		{
			for (int id : type.ids)
			{
				ROCKS.put(id, type);
			}
		}
	}

	private final String label;
	final int icon;
	private final int[] ids;

	MiningTarget(String label, int icon, int... ids)
	{
		this.label = label;
		this.icon = icon;
		this.ids = ids;
	}

	int iconFor(int objectId)
	{
		MiningTarget type = ROCKS.get(objectId);
		return type != null && (this == ALL || this == type) ? type.icon : 0;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
