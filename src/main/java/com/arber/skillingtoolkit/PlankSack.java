package com.arber.skillingtoolkit;

import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.ItemID;
import net.runelite.api.gameval.VarbitID;

enum PlankSack
{
	PLAIN(ItemID.PLANK, VarbitID.PLANK_SACK_PLAIN),
	OAK(ItemID.OAK_PLANK, VarbitID.PLANK_SACK_OAK),
	TEAK(ItemID.TEAK_PLANK, VarbitID.PLANK_SACK_TEAK),
	MAHOGANY(ItemID.MAHOGANY_PLANK, VarbitID.PLANK_SACK_MAHOGANY),
	CAMPHOR(ItemID.CAMPHOR_PLANK, VarbitID.PLANK_SACK_CAMPHOR),
	IRONWOOD(ItemID.IRONWOOD_PLANK, VarbitID.PLANK_SACK_IRONWOOD),
	ROSEWOOD(ItemID.ROSEWOOD_PLANK, VarbitID.PLANK_SACK_ROSEWOOD);

	private final int itemId;
	private final int varbit;

	PlankSack(int itemId, int varbit)
	{
		this.itemId = itemId;
		this.varbit = varbit;
	}

	static int count(Client client)
	{
		int total = 0;
		for (PlankSack type : values())
		{
			total += client.getVarbitValue(type.varbit);
		}
		return total;
	}

	static void includeContents(Client client, Map<Integer, Integer> inventory)
	{
		for (PlankSack type : values())
		{
			int amount = client.getVarbitValue(type.varbit);
			if (amount > 0)
			{
				inventory.merge(type.itemId, amount, Integer::sum);
			}
		}
	}
}
