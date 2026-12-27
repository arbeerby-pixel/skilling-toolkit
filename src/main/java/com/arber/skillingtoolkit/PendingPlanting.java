package com.arber.skillingtoolkit;

import java.util.Map;
import net.runelite.api.ItemID;

/** Reconcile the inventory and the seed box once the patch has changed. */
final class PendingPlanting
{
	// First growing stage of each crop in the patch varbit (RuneLite PatchImplementation).
	private static final Map<Integer, Integer> HERBS = Map.ofEntries(
		Map.entry(4, ItemID.GUAM_SEED), Map.entry(11, ItemID.MARRENTILL_SEED),
		Map.entry(18, ItemID.TARROMIN_SEED), Map.entry(25, ItemID.HARRALANDER_SEED),
		Map.entry(32, ItemID.RANARR_SEED), Map.entry(39, ItemID.TOADFLAX_SEED),
		Map.entry(46, ItemID.IRIT_SEED), Map.entry(53, ItemID.AVANTOE_SEED),
		Map.entry(60, ItemID.HUASCA_SEED), Map.entry(68, ItemID.KWUARM_SEED),
		Map.entry(75, ItemID.SNAPDRAGON_SEED), Map.entry(82, ItemID.CADANTINE_SEED),
		Map.entry(89, ItemID.LANTADYME_SEED), Map.entry(96, ItemID.DWARF_WEED_SEED),
		Map.entry(103, ItemID.TORSTOL_SEED));
	private static final Map<Integer, Integer> HOPS = Map.of(
		4, ItemID.HAMMERSTONE_SEED, 14, ItemID.ASGARNIAN_SEED, 26, ItemID.YANILLIAN_SEED,
		40, ItemID.KRANDORIAN_SEED, 56, ItemID.WILDBLOOD_SEED, 74, ItemID.BARLEY_SEED,
		84, ItemID.JUTE_SEED, 96, ItemID.FLAX_SEED, 104, ItemID.HEMP_SEED, 114, ItemID.COTTON_SEED);
	private static final Map<Integer, Integer> ALLOTMENTS = Map.of(
		6, ItemID.POTATO_SEED, 13, ItemID.ONION_SEED, 20, ItemID.CABBAGE_SEED,
		27, ItemID.TOMATO_SEED, 34, ItemID.SWEETCORN_SEED, 43, ItemID.STRAWBERRY_SEED,
		52, ItemID.WATERMELON_SEED, 63, ItemID.SNAPE_GRASS_SEED);

	final FarmingActivityType type;
	final int varbit;
	final int before;
	final int tick;
	private final Map<Integer, Long> boxBefore;
	private long inventorySeeds;
	private int xpTick = -1;

	PendingPlanting(FarmingActivityType type, int varbit, int before, int tick, Map<Integer, Long> boxBefore)
	{
		this.type = type;
		this.varbit = varbit;
		this.before = before;
		this.tick = tick;
		this.boxBefore = boxBefore;
	}

	void recordInventorySeeds(long amount)
	{
		inventorySeeds += amount;
	}

	void recordXp(int now)
	{
		if (xpTick < 0)
		{
			xpTick = now;
		}
	}

	boolean ready(int now)
	{
		// The game tick after the XP drop has every inventory update of that tick, so the seed is counted at once.
		return xpTick >= 0 && now - xpTick >= 1;
	}

	/** A second click on a patch that already holds the crop must not replace the click that planted it. */
	boolean stillWaitingFor(FarmingActivityType type, int varbit, int before)
	{
		return this.type == type && this.varbit == varbit && this.varbit >= 0
			&& this.before >= 0 && this.before <= 3 && before > 3;
	}

	private Map<Integer, Integer> crops()
	{
		return type == FarmingActivityType.HERBS ? HERBS : type == FarmingActivityType.HOPS ? HOPS : ALLOTMENTS;
	}

	int plantedSeed(int after, Map<Integer, Long> boxAfter)
	{
		if (xpTick < 0)
		{
			return 0;
		}
		if (before >= 0 && before <= 3 && after != before)
		{
			int id = crops().getOrDefault(after, 0);
			if (id != 0)
			{
				return id;
			}
		}
		// Not all patch definitions expose a varbit. Accept only an exact, unambiguous box delta.
		if (boxBefore == null || boxAfter == null)
		{
			return 0;
		}
		int match = 0;
		for (int id : crops().values())
		{
			long used = boxBefore.getOrDefault(id, 0L) - boxAfter.getOrDefault(id, 0L);
			if (used > 0 && used == remainingSeeds(id))
			{
				if (match != 0)
				{
					return 0;
				}
				match = id;
			}
		}
		return match;
	}

	long remainingSeeds(int seed)
	{
		int amount = 1;
		if (type == FarmingActivityType.ALLOTMENTS)
		{
			amount = 3;
		}
		else if (type == FarmingActivityType.HOPS)
		{
			amount = seed == ItemID.JUTE_SEED || seed == ItemID.FLAX_SEED
				|| seed == ItemID.HEMP_SEED || seed == ItemID.COTTON_SEED ? 3 : 4;
		}
		return Math.max(0, amount - inventorySeeds);
	}
}
