package com.arber.skillingtoolkit;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntFunction;
import net.runelite.api.Item;
import net.runelite.api.ItemID;
import net.runelite.api.Skill;
import net.runelite.api.gameval.ObjectID;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SkillExtrasTest
{
	@Test
	public void aCountdownIsAnnouncedOnceWhenItRunsOut()
	{
		ReadyNotice notice = new ReadyNotice();
		// Already ready when first seen: nothing new to tell.
		assertFalse(notice.due(1_000, 5_000));
		assertFalse(notice.due(0, 5_000));
		assertFalse(notice.due(10_000, 5_000));
		assertFalse(notice.due(10_000, 9_999));
		assertTrue(notice.due(10_000, 10_000));
		assertFalse(notice.due(10_000, 10_600));

		// Planting again moves the countdown; only the new one is announced.
		assertFalse(notice.due(20_000, 11_000));
		assertFalse(notice.due(30_000, 12_000));
		assertFalse(notice.due(20_000, 25_000));
		assertFalse(notice.due(30_000, 29_000));
		assertTrue(notice.due(30_000, 31_000));

		// A reset countdown is forgotten.
		assertFalse(notice.due(40_000, 32_000));
		assertFalse(notice.due(0, 33_000));
		assertFalse(notice.due(40_000, 41_000));
	}

	@Test
	public void sackRoomCountsThePayDirtYouCarry()
	{
		assertEquals(108, MotherlodeSack.capacity(false));
		assertEquals(189, MotherlodeSack.capacity(true));
		assertEquals(27, MotherlodeSack.roomLeft(54, 27, 108));
		assertEquals(0, MotherlodeSack.roomLeft(81, 27, 108));
		assertEquals(0, MotherlodeSack.roomLeft(100, 27, 108));
		assertEquals(108, MotherlodeSack.roomLeft(-1, -1, 108));
		assertFalse(MotherlodeSack.full(54, 27, 108));
		assertTrue(MotherlodeSack.full(81, 27, 108));
		assertFalse(MotherlodeSack.full(81, 27, 189));
		// A full sack with an empty inventory is something you can see at the sack itself.
		assertFalse(MotherlodeSack.full(108, 0, 108));
		assertEquals("81/108", MotherlodeSack.format(81, 108));
	}

	@Test
	public void lapTimesComeFromTwoLapMessagesOnTheSameCourse()
	{
		AgilityLaps laps = new AgilityLaps();
		laps.lap("Canifis Rooftop", 10, 1_000_000);
		assertEquals(0, laps.lastLapMillis());
		laps.lap("Canifis Rooftop", 11, 1_044_400);
		assertEquals(44_400, laps.lastLapMillis());
		assertEquals(44_400, laps.bestLapMillis());
		laps.lap("Canifis Rooftop", 12, 1_090_000);
		assertEquals(45_600, laps.lastLapMillis());
		assertEquals(44_400, laps.bestLapMillis());

		// A bank trip between two laps is not a lap time.
		laps.lap("Canifis Rooftop", 13, 1_090_000 + AgilityLaps.MAX_LAP_MILLIS + 1);
		assertEquals(45_600, laps.lastLapMillis());
		laps.lap("Canifis Rooftop", 14, 1_090_000 + AgilityLaps.MAX_LAP_MILLIS + 43_001);
		assertEquals(43_000, laps.bestLapMillis());

		laps.lap("Seers' Village Rooftop", 1, 3_000_000);
		assertEquals(0, laps.lastLapMillis());
		assertEquals(0, laps.bestLapMillis());

		assertEquals("-", AgilityLaps.formatLapTime(0));
		assertEquals("0:44", AgilityLaps.formatLapTime(44_400));
		assertEquals("1:05", AgilityLaps.formatLapTime(64_600));
	}

	@Test
	public void onlyWrecksYouSalvageWarnWhenTheyRunOut()
	{
		SailingHelper.SalvageWatch watch = new SailingHelper.SalvageWatch();
		Map<Long, Boolean> reach = new HashMap<>();
		reach.put(1L, true);
		reach.put(2L, true);

		// Sailing past wrecks without salvaging watches nothing.
		assertFalse(watch.tick(reach, false));
		reach.put(1L, false);
		assertFalse(watch.tick(reach, false));
		assertFalse(watch.watching());

		// Salvaging starts the watch for the wrecks in reach.
		reach.put(1L, true);
		assertFalse(watch.tick(reach, true));
		assertTrue(watch.watching());
		reach.put(2L, false);
		assertTrue(watch.tick(reach, false));
		assertTrue(watch.flashing());
		assertFalse(watch.tick(reach, false));

		// A wreck outside the salvaged pair never warns.
		reach.put(3L, true);
		assertFalse(watch.tick(reach, false));
		reach.put(3L, false);
		assertFalse(watch.tick(reach, false));

		// The flash ends by itself, and a refilled wreck warns again.
		for (int tick = 0; tick < SailingHelper.SalvageWatch.FLASH_TICKS; tick++)
		{
			watch.tick(reach, false);
		}
		assertFalse(watch.flashing());
		reach.put(2L, true);
		assertFalse(watch.tick(reach, false));
		reach.put(2L, false);
		assertTrue(watch.tick(reach, false));

		// Sailing away stops the flash and the watch.
		for (int tick = 0; tick <= SailingHelper.SalvageWatch.GRACE_TICKS; tick++)
		{
			watch.tick(new HashMap<>(), false);
		}
		assertFalse(watch.flashing());
		assertFalse(watch.watching());
	}

	@Test
	public void aNoticeIsNotRepeatedWhileItsObjectOnlyBlinksOutOfView()
	{
		SailingHelper.Announced announced = new SailingHelper.Announced();
		assertTrue(announced.firstSight(7));
		assertFalse(announced.firstSight(7));

		// A scene reload hides everything for a few ticks.
		for (int tick = 0; tick < SailingHelper.Announced.GRACE_TICKS; tick++)
		{
			announced.tick(Collections.emptySet());
		}
		assertFalse(announced.firstSight(7));

		// In view again, the wait starts over.
		announced.tick(Set.of(7));
		for (int tick = 0; tick <= SailingHelper.Announced.GRACE_TICKS; tick++)
		{
			announced.tick(Collections.emptySet());
		}
		assertTrue(announced.firstSight(7));

		announced.clear();
		assertTrue(announced.firstSight(7));
	}

	@Test
	public void sailPatternsAndPrifddinasRocksAreRecognised()
	{
		assertTrue(SailingHelper.sail(ObjectID.SAILING_BOAT_SAIL_KANDARIN_2X5_COTTON));
		assertTrue(SailingHelper.sail(ObjectID.SAILING_BOAT_SAIL_KANDARIN_3X8_GHOST));
		assertTrue(SailingHelper.sail(ObjectID.SAILING_BOAT_SAIL_KANDARIN_1X3_FREMENNIK));
		assertTrue(SailingHelper.sail(ObjectID.SAILING_BOAT_SAIL_KANDARIN_3X8_PIRATE));
		assertFalse(SailingHelper.sail(ObjectID.SAILING_BOAT_SAIL_INTERFACE_SLOOP_OAK));

		assertEquals(ItemID.RUNITE_ORE, MiningTarget.ALL.iconFor(ObjectID.PRIF_MINE_RUNITEROCK1));
		assertEquals(ItemID.IRON_ORE, MiningTarget.IRON.iconFor(ObjectID.PRIF_MINE_IRONROCK1));
		assertEquals(0, MiningTarget.COAL.iconFor(ObjectID.PRIF_MINE_IRONROCK1));
		assertEquals(0, MiningTarget.ALL.iconFor(ObjectID.PRIF_MINE_ROCKS1_EMPTY));
	}

	@Test
	public void itemRatesUseTrainingTimeAndSurviveARestart()
	{
		ProcessedItemStats item = new ProcessedItemStats(ItemID.RANARR_WEED);
		item.add(1, 100, 0, 0, 1_000_000);
		item.add(1, 100, 0, 0, 1_030_000);
		// Coming back to the same item hours later does not stretch its time.
		item.add(1, 100, 0, 0, 9_000_000);
		item.add(1, 100, 0, 0, 9_030_000);
		assertEquals(60_000, item.getDurationMillis());

		ProcessedItemStats restored = ProcessedItemStats.deserialize(item.serialize());
		assertEquals(60_000, restored.getDurationMillis());
		assertEquals(4, restored.getProcessed());
		assertEquals(item.serialize(), restored.serialize());

		// Rows saved by older versions only know the first and last time.
		ProcessedItemStats legacy = ProcessedItemStats.deserialize("207,4,400,0,0,1000000,1030000,");
		assertEquals(30_000, legacy.getDurationMillis());
	}

	@Test
	public void lootIsKeptWhenItsSourceArrivesBeforeTheTheftRow()
	{
		SkillingToolkitStats stats = new SkillingToolkitStats("all");
		stats.recordTheftLoot("Ore stall: north", Map.of(440, 2L), Map.of(440, 300L), 0, 5_000);
		assertEquals(1, stats.getActivityStats(Skill.THIEVING).size());
		assertEquals(2, stats.getActivityStats(Skill.THIEVING).get(0).getProcessed());

		// The theft itself lands in the same row, however the name was written.
		stats.recordTheft("Ore stall  north", 100, 6_000);
		assertEquals(100, stats.getCurrentTheftStats().getXp());
		assertEquals(300, stats.getCurrentTheftStats().getProfit());
	}

	@Test
	public void nextLevelsListsTheSkillsClosestToALevel()
	{
		Map<Skill, SkillProgress.Snapshot> progress = new EnumMap<>(Skill.class);
		progress.put(Skill.MINING, new SkillProgress.Snapshot(1_000, 50_000, 50));
		progress.put(Skill.FISHING, new SkillProgress.Snapshot(1_150, 50_000, 50));
		progress.put(Skill.COOKING, new SkillProgress.Snapshot(1_000, 0, 0));
		progress.put(Skill.AGILITY, new SkillProgress.Snapshot(-1, 0, 0));
		progress.put(Skill.SMITHING, new SkillProgress.Snapshot(5_000, 10_000, 50));
		assertEquals(List.of(Skill.FISHING, Skill.SMITHING, Skill.MINING), SkillProgress.soonest(progress, 3));
		assertEquals(List.of(Skill.FISHING), SkillProgress.soonest(progress, 1));
		assertTrue(SkillProgress.soonest(new EnumMap<>(Skill.class), 3).isEmpty());
	}

	@Test
	public void onlyAReadyBirdhouseTimerIsReplacedByANewFill()
	{
		assertTrue(SkillingToolkitPlugin.birdhouseTimerIsStale(null, 1_000));
		assertTrue(SkillingToolkitPlugin.birdhouseTimerIsStale(900L, 1_000));
		assertFalse(SkillingToolkitPlugin.birdhouseTimerIsStale(5_000L, 1_000));
	}

	@Test
	public void foodIsCookedWhenXpComesWithAnIngredientTurningIntoAProduct()
	{
		CookedFood food = new CookedFood();
		IntFunction<String> names = id -> id == ItemID.BURNT_LOBSTER ? "Burnt lobster" : "Lobster";
		Item raw = new Item(ItemID.RAW_LOBSTER, 1);
		Item cooked = new Item(ItemID.LOBSTER, 1);
		Item burnt = new Item(ItemID.BURNT_LOBSTER, 1);

		// The first look only learns what you carry.
		assertEquals(0, food.tick(true, false, new Item[] {raw, raw, raw, raw}, names));
		assertEquals(1, food.tick(true, false, new Item[] {cooked, raw, raw, raw}, names));
		// A burn changes the inventory without XP.
		assertEquals(0, food.tick(false, false, new Item[] {cooked, burnt, raw, raw}, names));
		// A lamp, a quest reward or fermenting wine gives XP without touching the inventory.
		assertEquals(0, food.tick(true, false, new Item[] {cooked, burnt, raw, raw}, names));
		// Wine that ferments while you bank: jugs arrive, nothing was cooked.
		assertEquals(0, food.tick(true, true, new Item[] {cooked, cooked, cooked, burnt, raw, raw}, names));
		assertEquals(0, food.tick(true, false, new Item[] {cooked, cooked, cooked, cooked, burnt, raw, raw}, names));
		// Two ingredients make one pizza.
		assertEquals(1, food.tick(true, false, new Item[] {cooked, cooked, cooked, cooked, burnt, new Item(ItemID.ANCHOVY_PIZZA, 1)}, names));

		// After a logout the next inventory is a new start.
		food.forget();
		assertEquals(0, food.tick(true, false, new Item[] {cooked}, names));
		assertEquals(0, food.tick(true, false, null, names));
	}

	@Test
	public void clueGeodesAndBottlesAreCountedApart()
	{
		Item geode = new Item(net.runelite.api.gameval.ItemID.MINING_CLUE_GEODE_EASY, 1);
		Item bottle = new Item(net.runelite.api.gameval.ItemID.FISHING_CLUE_BOTTLE_HARD, 1);
		Item ore = new Item(ItemID.IRON_ORE, 1);
		assertArrayEquals(new int[] {0, 0}, SkillingToolkitPlugin.clueCounts(new Item[] {ore, null}));
		assertArrayEquals(new int[] {1, 0}, SkillingToolkitPlugin.clueCounts(new Item[] {ore, geode}));
		// A bottle in a slot before the geode you already carried is still a bottle.
		assertArrayEquals(new int[] {1, 2}, SkillingToolkitPlugin.clueCounts(new Item[] {bottle, geode, bottle}));

		assertEquals(1, SkillingToolkitPlugin.clueGain(0, 1));
		assertEquals(0, SkillingToolkitPlugin.clueGain(1, 1));
		assertEquals(0, SkillingToolkitPlugin.clueGain(2, 1));
		// Unknown before, such as right after login.
		assertEquals(0, SkillingToolkitPlugin.clueGain(-1, 1));
	}

	@Test
	public void ignoredLootMatchesWholeNamesAndWildcards()
	{
		assertTrue(LootFilter.parse("").isEmpty());
		assertTrue(LootFilter.parse(null).isEmpty());
		assertTrue(LootFilter.parse(" , ,\n").isEmpty());
		assertFalse(LootFilter.NONE.ignores("Coins"));

		LootFilter filter = LootFilter.parse("Iron cannonball, * seed\nuncut (sapphire)");
		assertTrue(filter.ignores("Iron cannonball"));
		assertTrue(filter.ignores(" iron CANNONBALL "));
		// A name is the whole name unless it holds a star.
		assertFalse(filter.ignores("Iron cannonball mould"));
		assertFalse(filter.ignores("Bronze cannonball"));
		assertTrue(filter.ignores("Ranarr seed"));
		assertFalse(filter.ignores("Seed box"));
		// Brackets and dots in a name are plain text.
		assertTrue(filter.ignores("Uncut (sapphire)"));
		assertFalse(filter.ignores(null));

		assertEquals("Silk", LootFilter.add("", "Silk"));
		assertEquals("Silk", LootFilter.add(null, "Silk"));
		assertEquals("Silk, Tea", LootFilter.add("Silk", "Tea"));
		assertEquals("Silk,\nTea", LootFilter.add("Silk,\nTea", "silk"));
		assertEquals("* seed", LootFilter.add("* seed", "Ranarr seed"));
		assertEquals("Silk", LootFilter.add("Silk", " "));
		assertTrue(LootFilter.parse(LootFilter.add("Silk", "Tea")).ignores("Tea"));
	}

	@Test
	public void movingSeedsIntoTheBoxIsNotPlanting()
	{
		assertTrue(SkillingToolkitPlugin.isSeedBoxTransfer(ItemID.SEED_BOX, "Fill", "Seed box", false));
		assertTrue(SkillingToolkitPlugin.isSeedBoxTransfer(ItemID.OPEN_SEED_BOX, "Empty", "Open seed box", false));
		assertFalse(SkillingToolkitPlugin.isSeedBoxTransfer(ItemID.OPEN_SEED_BOX, "Check", "Open seed box", false));
		assertTrue(SkillingToolkitPlugin.isSeedBoxTransfer(ItemID.RANARR_SEED, "Use",
			"<col=ff9040>Ranarr seed</col><col=ffffff> -> <col=ff9040>Seed box", true));
		// The click lands on the box, so the box is the clicked item.
		assertTrue(SkillingToolkitPlugin.isSeedBoxTransfer(ItemID.SEED_BOX, "Use",
			"<col=ff9040>Ranarr seed</col><col=ffffff> -> <col=ff9040>Seed box", true));
		assertTrue(SkillingToolkitPlugin.isSeedBoxTransfer(ItemID.OPEN_SEED_BOX, "Use",
			"<col=ff9040>Snapdragon seed</col><col=ffffff> -> <col=ff9040>Open seed box", true));
		// The same words on a patch are a planting click.
		assertFalse(SkillingToolkitPlugin.isSeedBoxTransfer(ItemID.RANARR_SEED, "Use", "Ranarr seed -> Herb patch", true));
		assertFalse(SkillingToolkitPlugin.isSeedBoxTransfer(ItemID.RANARR_SEED, "Use", "Seed box -> Herb patch", false));
	}
}
