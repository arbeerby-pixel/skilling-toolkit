package com.arber.skillingtoolkit;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.runelite.api.ItemID;

public enum WoodcuttingTarget
{
	OFF("Off", 0),
	ALL("All supported trees", 0),
	TREE("Tree", ItemID.LOGS, "evergreen", "dead tree", "dying tree", "jungle tree"),
	OAK("Oak", ItemID.OAK_LOGS, 45),
	WILLOW("Willow", ItemID.WILLOW_LOGS, 50),
	TEAK("Teak", ItemID.TEAK_LOGS, 50),
	MAPLE("Maple", ItemID.MAPLE_LOGS, 100),
	MAHOGANY("Mahogany", ItemID.MAHOGANY_LOGS, 100),
	YEW("Yew", ItemID.YEW_LOGS, 190),
	MAGIC("Magic", ItemID.MAGIC_LOGS, 390),
	REDWOOD("Redwood", ItemID.REDWOOD_LOGS, 440),
	ARCTIC_PINE("Arctic pine", ItemID.ARCTIC_PINE_LOGS, 140),
	CAMPHOR("Camphor", ItemID.CAMPHOR_LOGS, 200),
	IRONWOOD("Ironwood", ItemID.IRONWOOD_LOGS, 400),
	ROSEWOOD("Rosewood", ItemID.ROSEWOOD_LOGS, 458),
	JATOBA("Jatoba", ItemID.JATOBA_LOGS),
	BLISTERWOOD("Blisterwood", ItemID.BLISTERWOOD_LOGS),
	JUNIPER("Juniper", ItemID.JUNIPER_LOGS),
	ACHEY("Achey", ItemID.ACHEY_TREE_LOGS);

	private static final Map<String, WoodcuttingTarget> TREES = new HashMap<>();
	static
	{
		for (WoodcuttingTarget type : values())
		{
			if (type.icon != 0)
			{
				String name = type.label.toLowerCase(Locale.ENGLISH);
				TREES.put(name, type);
				TREES.put(name + " tree", type);
				for (String alias : type.aliases)
				{
					TREES.put(alias, type);
				}
			}
		}
	}

	private final String label;
	final int icon;
	// Forestry base time in game ticks. Zero means no reliable active estimate.
	final int cuttingTicks;
	private final String[] aliases;

	WoodcuttingTarget(String label, int icon, String... aliases)
	{
		this(label, icon, 0, aliases);
	}

	WoodcuttingTarget(String label, int icon, int cuttingTicks, String... aliases)
	{
		this.label = label;
		this.icon = icon;
		this.cuttingTicks = cuttingTicks;
		this.aliases = aliases;
	}

	static WoodcuttingTarget identify(String name, String[] actions)
	{
		if (name != null && actions != null)
		{
			for (String action : actions)
			{
				if ("Chop down".equalsIgnoreCase(action) || "Chop".equalsIgnoreCase(action))
				{
					return TREES.getOrDefault(name.toLowerCase(Locale.ENGLISH), OFF);
				}
			}
		}
		return OFF;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
