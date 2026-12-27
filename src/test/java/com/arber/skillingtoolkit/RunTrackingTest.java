package com.arber.skillingtoolkit;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.runelite.api.GameState;
import net.runelite.api.ItemID;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class RunTrackingTest
{
	@Test
	public void guardedLootMustMatchSameTickTheft()
	{
		assertTrue(SkillingToolkitPlugin.matchesTheft(true, 0, true));
		assertFalse(SkillingToolkitPlugin.matchesTheft(false, 0, true));
		assertFalse(SkillingToolkitPlugin.matchesTheft(true, 1, true));
		assertTrue(SkillingToolkitPlugin.matchesTheft(true, 1, false));
		assertFalse(SkillingToolkitPlugin.matchesTheft(true, 2, false));
	}

	@Test
	public void sceneLoadKeepsStartedActionButLoginDoesNot()
	{
		assertTrue(SkillingToolkitPlugin.isSceneReload(GameState.LOGGED_IN, GameState.LOADING));
		assertFalse(SkillingToolkitPlugin.isSceneReload(GameState.LOGGING_IN, GameState.LOADING));
		assertFalse(SkillingToolkitPlugin.isSceneReload(GameState.HOPPING, GameState.LOADING));
		assertFalse(SkillingToolkitPlugin.isSceneReload(null, GameState.LOADING));
		assertFalse(SkillingToolkitPlugin.isSceneReload(GameState.LOGGED_IN, GameState.LOGGING_IN));
	}

	@Test
	public void onlyEmptyingTheHerbSackCancelsTheHarvest()
	{
		assertTrue(SkillingToolkitPlugin.herbSackOptionKeepsHarvest("fill"));
		assertTrue(SkillingToolkitPlugin.herbSackOptionKeepsHarvest("open"));
		assertTrue(SkillingToolkitPlugin.herbSackOptionKeepsHarvest("close"));
		assertFalse(SkillingToolkitPlugin.herbSackOptionKeepsHarvest("empty"));
	}

	@Test
	public void unrelatedMessagesDoNotClearCompost()
	{
		assertFalse(SkillingToolkitPlugin.isPatchClearMessage("this patch is not ready to harvest."));
		assertFalse(SkillingToolkitPlugin.isPatchClearMessage("the way is now clear."));
		assertTrue(SkillingToolkitPlugin.isPatchClearMessage("you have successfully cleared this patch for new crops."));
		assertTrue(SkillingToolkitPlugin.isPatchClearMessage("the herb patch is now empty."));
	}

	@Test
	public void onlyMissingSackHerbsAreAdded()
	{
		HerbHarvest torstol = HerbHarvest.fromPatch(108);
		assertEquals(ItemID.GRIMY_TORSTOL, torstol.itemId);
		assertEquals(1, torstol.missingFromInventory(224, 0));
		assertEquals(0, torstol.missingFromInventory(225, 1));
		assertEquals(1, torstol.missingFromInventory(449, 1));
		assertEquals(0, torstol.missingFromInventory(449, 2));
		assertEquals(0, torstol.missingFromInventory(199, 0));
		assertEquals(null, HerbHarvest.fromPatch(103));
	}

	@Test
	public void firstHarvestPassesGuardButUnrelatedItemsDoNot()
	{
		Map<Integer, Long> gained = new HashMap<>(Map.of(ItemID.GRIMY_TORSTOL, 5L, ItemID.COINS_995, 100000L));
		Map<Integer, Long> spent = new HashMap<>(Map.of(ItemID.RANARR_SEED, 1L));
		SkillingToolkitPlugin.filterExpectedItems(gained, spent, Set.of(ItemID.GRIMY_TORSTOL), Set.of());
		assertEquals(Map.of(ItemID.GRIMY_TORSTOL, 5L), gained);
		assertTrue(spent.isEmpty());
	}

	@Test
	public void clearedHopsPatchAndLaterPlantingAreOneRunWithNoInventedHarvest()
	{
		FarmingRun run = new FarmingRun();
		FarmingActivityStats hops = new FarmingActivityStats();
		assertEquals(FarmingActivityType.HOPS, FarmingPatch.MCGRUBOR_HOPS.activityType());
		hops.add(0, 0, 0, 0, run.record(1000));
		assertEquals(1, hops.getRuns());
		assertEquals(0, hops.getHarvested());
		hops.add(4, 800, 0, 0, run.record(4000));
		assertEquals(1, hops.getRuns());
		assertEquals(4, hops.getSeedsUsed());
	}

	@Test
	public void automaticAndManualBreaksAreIndependent()
	{
		FarmingRun herbs = new FarmingRun();
		FarmingRun hops = new FarmingRun();
		assertTrue(herbs.record(1));
		assertTrue(hops.record(1));
		herbs.keepOpen(200);
		assertFalse(herbs.record(1_800_000));
		assertTrue(hops.record(1_800_000));
		herbs.end();
		assertTrue(herbs.record(1_800_100));
		assertFalse(herbs.record(1_800_200));
		herbs.end();
		herbs.keepOpen(2_000_000);
		assertFalse(herbs.active(2_000_000));
		assertTrue(herbs.record(2_100_000));
	}

	@Test
	public void seedBoxNeedsConfirmationAndDeductsOnlyMissingSeeds()
	{
		PendingPlanting herb = new PendingPlanting(FarmingActivityType.HERBS, 1, 3, 10, Map.of());
		assertEquals(0, herb.plantedSeed(103, Map.of()));
		assertFalse(herb.ready(11));
		herb.recordXp(11);
		assertFalse(herb.ready(11));
		// Counted on the game tick of the XP drop, before compost can go on the patch.
		assertTrue(herb.ready(12));
		assertEquals(0, herb.plantedSeed(3, Map.of()));
		assertEquals(ItemID.TORSTOL_SEED, herb.plantedSeed(103, Map.of()));
		assertEquals(1, herb.remainingSeeds(ItemID.TORSTOL_SEED));
		herb.recordInventorySeeds(1);
		assertTrue(herb.ready(13));
		assertEquals(0, herb.remainingSeeds(ItemID.TORSTOL_SEED));
		PendingPlanting hops = new PendingPlanting(FarmingActivityType.HOPS, 1, 3, 10, Map.of());
		hops.recordXp(12);
		assertEquals(ItemID.YANILLIAN_SEED, hops.plantedSeed(26, Map.of()));
		assertEquals(4, hops.remainingSeeds(ItemID.YANILLIAN_SEED));
		assertEquals(3, hops.remainingSeeds(ItemID.JUTE_SEED));
		hops.recordInventorySeeds(2);
		assertEquals(2, hops.remainingSeeds(ItemID.YANILLIAN_SEED));

		// A second click after the seed is in the ground keeps the click that planted it.
		assertTrue(herb.stillWaitingFor(FarmingActivityType.HERBS, 1, 103));
		assertFalse(herb.stillWaitingFor(FarmingActivityType.HERBS, 1, 3));
		assertFalse(herb.stillWaitingFor(FarmingActivityType.HERBS, 2, 103));
		assertFalse(herb.stillWaitingFor(FarmingActivityType.HOPS, 1, 103));
		PendingPlanting planted = new PendingPlanting(FarmingActivityType.HERBS, 1, 103, 10, Map.of());
		assertFalse(planted.stillWaitingFor(FarmingActivityType.HERBS, 1, 104));
	}

	@Test
	public void boxOnlyFallbackRequiresExactChange()
	{
		PendingPlanting crop = new PendingPlanting(FarmingActivityType.ALLOTMENTS, -1, -1, 10,
			Map.of(ItemID.SNAPE_GRASS_SEED, 30L));
		crop.recordXp(12);
		assertEquals(0, crop.plantedSeed(-1, Map.of()));
		assertEquals(0, crop.plantedSeed(-1, Map.of(ItemID.SNAPE_GRASS_SEED, 30L)));
		assertEquals(ItemID.SNAPE_GRASS_SEED, crop.plantedSeed(-1, Map.of(ItemID.SNAPE_GRASS_SEED, 27L)));
		PendingPlanting lastSeed = new PendingPlanting(FarmingActivityType.HERBS, -1, -1, 10,
			Map.of(ItemID.RANARR_SEED, 1L));
		lastSeed.recordXp(12);
		assertEquals(0, lastSeed.plantedSeed(-1, null));
		assertEquals(ItemID.RANARR_SEED, lastSeed.plantedSeed(-1, Map.of()));
	}

	@Test
	public void countsAllNestVariantsWithoutRecountingOpenedNests()
	{
		assertEquals(15, SkillingToolkitPlugin.countNewNests(
			Map.of(ItemID.BIRD_NEST_5075, 8L, ItemID.BIRD_NEST_5074, 3L, ItemID.BIRD_NEST_22798, 4L), Map.of()));
		assertEquals(0, SkillingToolkitPlugin.countNewNests(
			Map.of(ItemID.BIRD_NEST_5075, 1L, ItemID.RANARR_SEED, 1L), Map.of(ItemID.BIRD_NEST_5073, 1L)));
		assertEquals(2, SkillingToolkitPlugin.countNewNests(
			Map.of(ItemID.BIRD_NEST_5075, 2L, ItemID.CLUE_NEST_EASY, 1L), Map.of(ItemID.BIRD_NEST_5074, 1L)));
	}
}
