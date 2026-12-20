package com.arber.skillingtoolkit;

import java.util.List;
import java.util.EnumMap;
import java.util.Map;
import net.runelite.api.Skill;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class SkillingToolkitStatsTest
{
	@Test
	public void savedGpResetSurvivesLegacyChatTrackerMigration()
	{
		SkillingToolkitStats all = new SkillingToolkitStats("all");
		all.importLegacyTrackers("", 55000, 44000, 100, Map.of(Skill.MINING, 2000L));
		assertEquals(55000, all.getProfitValue());
		all.resetGp();
		String saved = all.serialize();
		SkillingToolkitStats loaded = SkillingToolkitStats.deserialize(saved, "all");
		loaded.importLegacyTrackers(saved, 55000, 44000, 100, Map.of(Skill.MINING, 2000L));
		assertEquals(0, loaded.getProfitValue());
		assertEquals(0, loaded.getCostValue());
		assertEquals(2000, loaded.getXp());
		assertEquals(100, loaded.getActions());
		loaded.addProfit(300);
		assertEquals(300, loaded.getProfitValue());
	}

	@Test
	public void newDayWithAnOngoingRunHasAValidAverage()
	{
		SkillingToolkitStats week = new SkillingToolkitStats("2026-W1");
		week.addFarmingActivity(FarmingActivityType.HERBS, 1, 2000, 7, 4000, true);
		week.addBirdhouseLoot(3, 6000, true);
		SkillingToolkitStats day = new SkillingToolkitStats("2026-01-02");
		for (SkillingToolkitStats period : List.of(day, week))
		{
			period.addFarmingActivity(FarmingActivityType.HERBS, 1, 2000, 8, 5000, false);
			period.addBirdhouseLoot(4, 8000, false);
			assertEquals(1, period.getFarmingActivityStats(FarmingActivityType.HERBS).getRuns());
			assertEquals(1, period.getBirdhouseRuns());
		}
		assertEquals(8, day.getFarmingActivityStats(FarmingActivityType.HERBS).getHarvested());
		assertEquals(15, week.getFarmingActivityStats(FarmingActivityType.HERBS).getHarvested());
		assertEquals(7, week.getBirdhouseNests());
	}

	@Test
	public void loginBaselineAndDuplicateEventsDoNotSwallowNewXp()
	{
		Map<Skill, Integer> last = new EnumMap<>(Skill.class);
		long saved = 120_000L;
		for (int xp : new int[]{500_000, 500_080, 500_080, 500_130})
		{
			saved += SkillingToolkitPlugin.xpDelta(last, Skill.FISHING, xp);
		}
		assertEquals(120_130, saved);
		last.clear();
		assertEquals(0, SkillingToolkitPlugin.xpDelta(last, Skill.FISHING, 1_000_000));
		assertEquals(0, SkillingToolkitPlugin.xpDelta(last, Skill.MINING, 0));
		assertEquals(35, SkillingToolkitPlugin.xpDelta(last, Skill.MINING, 35));
		assertEquals(0, SkillingToolkitPlugin.xpDelta(last, Skill.MINING, 10));
	}

	@Test
	public void totalsFollowTheSourceAndNotTheLatestItem()
	{
		String stall = SkillingToolkitPlugin.thievingSource("Steal-from", "<col=ffff00>Cannonball stall</col>");
		assertEquals("Cannonball stall", stall);
		assertEquals("Guard", SkillingToolkitPlugin.thievingSource("Pickpocket", "Guard <col=ff0000>(level-21)</col>"));
		assertEquals("", SkillingToolkitPlugin.thievingSource("Examine", "Ore stall"));
		SkillingToolkitStats stats = new SkillingToolkitStats("all");
		stats.recordTheft(stall, 100, 1_000);
		stats.recordTheftLoot(stall, Map.of(31906, 3L), Map.of(31906, 24L), 5, 1_000);
		stats.recordTheft("Ore stall", 200, 6_000);
		stats.recordTheftLoot("Ore stall", Map.of(447, 1L), Map.of(447, 300L), 0, 6_000);
		stats.recordTheft(stall, 100, 11_000);
		stats.recordTheftLoot(stall, Map.of(31908, 1L, 447, 1L), Map.of(31908, 15L, 447, 300L), 2, 11_000);
		SkillingToolkitStats saved = SkillingToolkitStats.deserialize(stats.copy().serialize(), "all");
		ProcessedItemStats source = saved.getCurrentTheftStats();
		assertEquals(stall, source.getActivityName());
		assertEquals(2, source.getProcessed());
		assertEquals(200, source.getXp());
		assertEquals(339, source.getOutputValue());
		assertEquals(7, source.getInputCost());
		assertEquals(332, source.getProfit());
		assertEquals(10_000, source.getDurationMillis());
		assertEquals(400, saved.getCombinedTheftStats().getXp());
		assertEquals(632, saved.getCombinedTheftStats().getProfit());
		assertEquals(10_000, saved.getCombinedTheftStats().getDurationMillis());
		assertEquals(4, saved.getActivityStats(Skill.THIEVING).size());
	}

	@Test
	public void newDropsDoNotEvictTotalsAndLongPausesAreExcluded()
	{
		SkillingToolkitStats stats = new SkillingToolkitStats("all");
		for (int i = 1; i <= 20; i++)
		{
			stats.recordTheft("Guard", 100, i * 1_000);
			stats.recordTheftLoot("Guard", Map.of(i, 1L), Map.of(i, 10L), 0, i * 1_000);
		}
		stats.recordTheft("Guard", 100, 300_000);
		assertEquals(20, stats.getActivityStats(Skill.THIEVING).size());
		assertEquals(2100, stats.getCurrentTheftStats().getXp());
		assertEquals(200, stats.getCurrentTheftStats().getProfit());
		assertEquals(19_000, stats.getCurrentTheftStats().getDurationMillis());
	}

	@Test
	public void twoStallsKeepEveryItemTotal()
	{
		SkillingToolkitStats stats = new SkillingToolkitStats("all");
		for (int round = 1; round <= 3; round++)
		{
			for (int item = 1; item <= 16; item++)
			{
				String stall = item <= 6 ? "Cannonball stall" : "Ore stall";
				long now = round * 100_000L + item * 1_000L;
				stats.recordTheft(stall, 100, now);
				stats.recordTheftLoot(stall, Map.of(item, 1L), Map.of(item, 10L), 0, now);
			}
		}
		List<ProcessedItemStats> items = SkillingToolkitStats.deserialize(stats.serialize(), "all").getActivityStats(Skill.THIEVING);
		assertEquals(16, items.size());
		for (ProcessedItemStats item : items)
		{
			assertEquals(3, item.getProcessed());
		}
		for (int item = 17; item <= 50; item++)
		{
			stats.recordTheft("Ore stall", 100, 400_000L + item * 1_000L);
			stats.recordTheftLoot("Ore stall", Map.of(item, 1L), Map.of(item, 10L), 0, 400_000L + item * 1_000L);
		}
		assertEquals(50, stats.getActivityStats(Skill.THIEVING).size());
		for (int item = 51; item <= 80; item++)
		{
			stats.recordTheftLoot("Ore stall", Map.of(item, 1L), Map.of(item, 10L), 0, 500_000L + item * 1_000L);
		}
		assertEquals(60, stats.getActivityStats(Skill.THIEVING).size());
		for (int item = 1; item <= 40; item++)
		{
			stats.addActivity(Skill.MINING, item, 1, 10, 0, 5, item * 1_000L);
		}
		assertEquals(30, stats.getActivityStats(Skill.MINING).size());
	}

	@Test
	public void countersAndSailingXpSurviveASaveAndOlderSavesStillLoad()
	{
		SkillingToolkitStats stats = new SkillingToolkitStats("all");
		String before = stats.serialize();
		assertFalse(before.contains("counters"));
		stats.addXp(Skill.SAILING, 450);
		stats.addCounter(StatCounter.AGILITY_LAPS, 3);
		stats.addCounter(StatCounter.COOKING_BURNT, 2);
		stats.addCounter(StatCounter.COOKING_BURNT, 0);
		SkillingToolkitStats loaded = SkillingToolkitStats.deserialize(
			stats.serialize().replace("AGILITY_LAPS:3", "AGILITY_LAPS:3,FUTURE_COUNTER:9"), "all");
		assertEquals(450, loaded.getXp(Skill.SAILING));
		assertEquals(Skill.SAILING, loaded.getTopSkill());
		assertEquals(3, loaded.getCounter(StatCounter.AGILITY_LAPS));
		assertEquals(2, loaded.copy().getCounter(StatCounter.COOKING_BURNT));
		assertEquals(0, loaded.getCounter(StatCounter.SAILS_TRIMMED));
		assertEquals(0, SkillingToolkitStats.deserialize(before, "all").getCounter(StatCounter.AGILITY_LAPS));
	}

	@Test
	public void legacyItemHistoryIsStillReadableAndNotAssignedToNewSources()
	{
		SkillingToolkitStats stats = SkillingToolkitStats.deserialize("period=all;activities=THIEVING:31906,70,15600,0,560,1,12", "all");
		assertEquals(15600, stats.getActivityStats(Skill.THIEVING).get(0).getXp());
		stats.recordTheft("Cannonball stall", 221, 13000);
		assertEquals(221, stats.getCurrentTheftStats().getXp());
	}

	@Test
	public void roundTripsTrackedValues()
	{
		SkillingToolkitStats stats = new SkillingToolkitStats("2026-06-20");
		stats.addXp(Skill.FARMING, 2500L);
		stats.addXp(Skill.HUNTER, 500L);
		stats.addProfit(12000L);
		stats.addCost(3000L);
		stats.addAction();
		stats.addBirdhouseLoot(3L, 5500L, true);
		stats.addBirdhouseXp(4200L);
		stats.addFarmingActivity(FarmingActivityType.HERBS, 2L, 1200L, 18L, 24000L, true);
		stats.addFarmingActivity(FarmingActivityType.HOPS, 8L, 64L, 37L, 29415L, true);
		stats.addActivity(Skill.HERBLORE, 2440, 14L, 1750L, 33000L, 29000L, 1_800_000L);

		SkillingToolkitStats restored = SkillingToolkitStats.deserialize(stats.serialize(), "2026-06-20");

		assertEquals(3000L, restored.getXp());
		assertEquals(Skill.FARMING, restored.getTopSkill());
		assertEquals(2L, restored.getActiveSkillCount());
		assertEquals(9000L, restored.getNetValue());
		assertEquals(1L, restored.getActions());
		assertEquals(1L, restored.getBirdhouseRuns());
		assertEquals(4200L, restored.getBirdhouseXp());
		assertEquals(3L, restored.getBirdhouseNests());
		assertEquals(5500L, restored.getBirdhouseNestValue());
		FarmingActivityStats herbStats = restored.getFarmingActivityStats(FarmingActivityType.HERBS);
		assertEquals(1L, herbStats.getRuns());
		assertEquals(2L, herbStats.getSeedsUsed());
		assertEquals(1200L, herbStats.getSeedCost());
		assertEquals(18L, herbStats.getHarvested());
		assertEquals(24000L, herbStats.getHarvestValue());
		assertEquals(22800L, herbStats.getProfit());
		FarmingActivityStats hopsStats = restored.getFarmingActivityStats(FarmingActivityType.HOPS);
		assertEquals(1L, hopsStats.getRuns());
		assertEquals(8L, hopsStats.getSeedsUsed());
		assertEquals(64L, hopsStats.getSeedCost());
		assertEquals(37L, hopsStats.getHarvested());
		assertEquals(29415L, hopsStats.getHarvestValue());
		List<ProcessedItemStats> herbloreActivity = restored.getActivityStats(Skill.HERBLORE);
		assertEquals(1, herbloreActivity.size());
		assertEquals(2440, herbloreActivity.get(0).getItemId());
		assertEquals(14L, herbloreActivity.get(0).getProcessed());
		assertEquals(1750L, herbloreActivity.get(0).getXp());
		assertEquals(33000L, herbloreActivity.get(0).getInputCost());
		assertEquals(29000L, herbloreActivity.get(0).getOutputValue());
	}

	@Test
	public void resetsExpiredPeriodButKeepsAllTimeValues()
	{
		String saved = "period=2026-06-19;profit=100;cost=25;actions=2;herbs=1,2,300,12,9000;xp=FARMING:50";

		assertEquals(0L, SkillingToolkitStats.deserialize(saved, "2026-06-20").getProfitValue());
		assertEquals(0L, SkillingToolkitStats.deserialize(saved, "2026-06-20").getFarmingActivityStats(FarmingActivityType.HERBS).getHarvested());
		assertEquals(100L, SkillingToolkitStats.deserialize(saved, "all").getProfitValue());
		assertEquals(12L, SkillingToolkitStats.deserialize(saved, "all").getFarmingActivityStats(FarmingActivityType.HERBS).getHarvested());
	}

	@Test
	public void resetGpKeepsNonGpStats()
	{
		SkillingToolkitStats stats = new SkillingToolkitStats("2026-06-30");
		stats.addProfit(12000L);
		stats.addCost(4500L);
		stats.addXp(Skill.FARMING, 2500L);
		stats.addAction();
		stats.addFarmingActivity(FarmingActivityType.HERBS, 1L, 27000L, 8L, 36000L, true);
		stats.addActivity(Skill.HERBLORE, 2440, 14L, 1750L, 33000L, 29000L, 1_800_000L);

		stats.resetGp();

		assertEquals(0L, stats.getProfitValue());
		assertEquals(0L, stats.getCostValue());
		assertEquals(2500L, stats.getXp());
		assertEquals(1L, stats.getActions());
		assertEquals(8L, stats.getFarmingActivityStats(FarmingActivityType.HERBS).getHarvested());
		assertEquals(1, stats.getActivityStats(Skill.HERBLORE).size());
	}
}
