package com.arber.skillingtoolkit;

import net.runelite.api.Experience;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.ObjectID;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class SkillProgressTest
{
	@Test
	public void rateIgnoresBreaksAndNeedsHalfAMinuteOfTraining()
	{
		SkillProgress progress = new SkillProgress();
		int xp = Experience.getXpForLevel(50);
		progress.baseline(xp);
		assertFalse(progress.snapshot().xpPerHour > 0);
		assertEquals(-1, progress.snapshot().actionsLeft());

		long now = 1_000_000L;
		progress.gained(100, xp += 100, now);
		for (int drop = 0; drop < 20; drop++)
		{
			progress.gained(100, xp += 100, now += 3_000);
		}
		// 2,000 xp in one minute of training.
		assertEquals(120_000, progress.snapshot().xpPerHour);

		// A ten minute break adds neither time nor XP to the rate.
		progress.gained(100, xp += 100, now += 600_000);
		assertEquals(120_000, progress.snapshot().xpPerHour);
		progress.gained(100, xp += 100, now += 3_000);
		assertEquals(120_000, progress.snapshot().xpPerHour);

		progress.reset();
		assertEquals(0, progress.snapshot().xpPerHour);
		assertEquals(xp, progress.snapshot().xp);
	}

	@Test
	public void levelTargetsAndActionsUseTheLatestDrops()
	{
		SkillProgress progress = new SkillProgress();
		int start = Experience.getXpForLevel(70);
		int next = Experience.getXpForLevel(71);
		progress.baseline(start);
		SkillProgress.Snapshot fresh = progress.snapshot();
		assertEquals(70, fresh.level());
		assertEquals(0, fresh.percent());
		assertEquals(next - start, fresh.xpLeft());
		assertEquals(-1, fresh.millisLeft());
		assertEquals("70 (0%)", SkillingToolkitPanel.formatLevel(fresh));

		// Eight newer drops push the old 10 xp action out of the average.
		progress.gained(10, start + 10, 1_000);
		for (int drop = 1; drop <= 8; drop++)
		{
			progress.gained(250, start + 10 + drop * 250, 1_000 + drop * 5_000L);
		}
		SkillProgress.Snapshot trained = progress.snapshot();
		long left = next - (start + 2_010);
		assertEquals(left, trained.xpLeft());
		assertEquals((left + 249) / 250, trained.actionsLeft());
		assertEquals(180_000, trained.xpPerHour);
		assertEquals(left * 3_600_000L / 180_000, trained.millisLeft());

		SkillProgress.Snapshot virtual = new SkillProgress.Snapshot(Experience.getXpForLevel(104), 0, 0);
		assertEquals("99 (virtual 104)", SkillingToolkitPanel.formatLevel(virtual));
		assertTrue(virtual.xpLeft() > 0);
		SkillProgress.Snapshot maxed = new SkillProgress.Snapshot(Experience.MAX_SKILL_XP, 50_000, 100);
		assertTrue(maxed.maxed());
		assertEquals(0, maxed.xpLeft());
		assertEquals(-1, maxed.millisLeft());
		assertFalse(new SkillProgress.Snapshot(-1, 0, 0).known());
	}

	@Test
	public void batchTooltipSaysWhetherTheSuppliesReachTheNextLevel()
	{
		int start = Experience.getXpForLevel(60);
		int gap = Experience.getXpForLevel(61) - start;
		SkillProgress.Snapshot progress = new SkillProgress.Snapshot(start, 0, 1_000);
		long needed = (gap + 999) / 1_000;
		assertEquals("", ProductionInfoBox.progressLines(0, progress));
		assertEquals("", ProductionInfoBox.progressLines(10, new SkillProgress.Snapshot(start, 0, 0)));
		assertEquals(29, needed);
		assertEquals("<br>About 40,000 xp left in these supplies<br>Level 61 after 29 more",
			ProductionInfoBox.progressLines(40, progress));
		assertEquals("<br>About 5,000 xp left in these supplies<br>Level 61 needs " + (needed - 5) + " more than you carry",
			ProductionInfoBox.progressLines(5, progress));
		assertEquals("<br>About 5,000 xp left in these supplies",
			ProductionInfoBox.progressLines(5, new SkillProgress.Snapshot(Experience.getXpForLevel(99), 0, 1_000)));
	}

	@Test
	public void durationsAndSharesStayShort()
	{
		assertEquals("-", SkillProgress.formatDuration(-1));
		assertEquals("1m", SkillProgress.formatDuration(0));
		assertEquals("59m", SkillProgress.formatDuration(59 * 60_000L));
		assertEquals("1h 0m", SkillProgress.formatDuration(60 * 60_000L));
		assertEquals("12h 5m", SkillProgress.formatDuration((12 * 60 + 5) * 60_000L - 1));
		assertEquals("250h", SkillProgress.formatDuration(250 * 3_600_000L));
		assertEquals(-1, SkillProgress.actionsFor(100, 0));
		assertEquals(3, SkillProgress.actionsFor(101, 50));
		assertEquals("-", SkillingToolkitPanel.formatShare(0, 0));
		assertEquals("88% (7/8)", SkillingToolkitPanel.formatShare(7, 8));
	}

	@Test
	public void chatMessagesAreMatchedWithTheirColourTags()
	{
		String lap = "Your Seers' Village Rooftop lap count is: <col=ff0000>1,204</col>.";
		assertEquals(SkillChatEvent.AGILITY_LAP, SkillChatEvent.identify(lap));
		assertEquals("Seers' Village Rooftop", SkillChatEvent.lapCourse(lap));
		assertEquals(1204, SkillChatEvent.lapTotal(lap));
		assertEquals("", SkillChatEvent.lapCourse("You climb the wall."));
		assertEquals(-1, SkillChatEvent.lapTotal("You climb the wall."));
		assertEquals(SkillChatEvent.COOKING_BURN, SkillChatEvent.identify("You accidentally burn the shark."));
		assertEquals(SkillChatEvent.PICKPOCKET_PASSED, SkillChatEvent.identify("You pick the knight's pocket."));
		assertEquals(SkillChatEvent.PICKPOCKET_FAILED, SkillChatEvent.identify("You fail to pick the knight's pocket."));
		assertEquals(SkillChatEvent.BIRD_NEST,
			SkillChatEvent.identify("<col=ef1020>A bird's nest falls out of the tree.</col>"));
		assertEquals(SkillChatEvent.SAILS_TRIMMED,
			SkillChatEvent.identify("You trim the sails, catching the wind for a burst of speed!"));
		assertEquals(SkillChatEvent.SAILS_TRIMMED,
			SkillChatEvent.identify("You release the wind mote for a burst of speed!"));
		assertEquals(SkillChatEvent.NONE, SkillChatEvent.identify("You pick a herb from the patch."));
		assertEquals(SkillChatEvent.NONE, SkillChatEvent.identify("You successfully cook a shark."));
		assertEquals(SkillChatEvent.NONE, SkillChatEvent.identify(null));
	}

	@Test
	public void onlyAFullLapOnTheSameCourseIsMeasured()
	{
		AgilityLaps laps = new AgilityLaps();
		laps.gainedXp(300);
		laps.lap("Canifis Rooftop", 10);
		assertEquals(0, laps.lapXp());
		assertEquals(10, laps.courseTotal());

		laps.gainedXp(175);
		laps.gainedXp(65);
		laps.lap("Canifis Rooftop", 11);
		assertEquals(240, laps.lapXp());
		assertEquals("Canifis Rooftop", laps.course());

		// The walk to another course must not count as a lap there.
		laps.gainedXp(40);
		laps.lap("Seers' Village Rooftop", 3);
		assertEquals(0, laps.lapXp());
		laps.gainedXp(570);
		laps.lap("Seers' Village Rooftop", 4);
		assertEquals(570, laps.lapXp());

		laps.reset();
		assertEquals("", laps.course());
		assertEquals(-1, laps.courseTotal());
	}

	@Test
	public void sailingObjectsAndEncountersAreRecognised()
	{
		assertEquals(15, SailingHelper.wreckLevel(ObjectID.SAILING_SMALL_SHIPWRECK));
		assertEquals(87, SailingHelper.wreckLevel(ObjectID.SAILING_MERCHANT_SHIPWRECK_STUMP));
		assertEquals(0, SailingHelper.wreckLevel(ObjectID.SAILING_CRYSTAL_EXTRACTOR_ACTIVATED));
		assertFalse(SailingHelper.depletedWreck(ObjectID.SAILING_PIRATE_SHIPWRECK));
		assertTrue(SailingHelper.depletedWreck(ObjectID.SAILING_PIRATE_SHIPWRECK_STUMP));
		for (int id = ObjectID.SAILING_SMALL_SHIPWRECK; id <= ObjectID.SAILING_MERCHANT_SHIPWRECK_STUMP; id++)
		{
			assertTrue(SailingHelper.wreckLevel(id) > 0);
			assertEquals(SailingHelper.wreckLevel(id & ~1), SailingHelper.wreckLevel(id));
		}

		assertTrue(SailingHelper.sail(ObjectID.SAILING_BOAT_SAIL_KANDARIN_2X5_COTTON));
		assertTrue(SailingHelper.sail(ObjectID.SAILING_BOAT_SAIL_KANDARIN_3X8_RED));
		// The mast is a different object without the trim option.
		assertFalse(SailingHelper.sail(ObjectID.SAILING_BOAT_SAIL_KANDARIN_1X3_OAK));

		assertEquals("Castaway", SailingHelper.encounter(NpcID.SAILING_CHANCE_ENCOUNTERS_RESCUE_WILSON_ADRIFT));
		assertNull(SailingHelper.encounter(NpcID.SAILING_CHANCE_ENCOUNTERS_RESCUE_WILSON_PASSENGER));
		assertEquals("Clue casket", SailingHelper.encounter(NpcID.SAILING_CHANCE_ENCOUNTER_LOST_GOODS_CASKET_ELITE));
		assertEquals("Lost shipment", SailingHelper.encounter(NpcID.SAILING_CHANCE_ENCOUNTER_LOST_GOODS_TEAK));
		assertEquals("Giant clam", SailingHelper.encounter(NpcID.SAILING_CHANCE_ENCOUNTERS_CLAM_PEARL));
		assertNull(SailingHelper.encounter(NpcID.SAILING_CHANCE_ENCOUNTERS_CLAM_CLOSED));

		assertTrue(SailingHelper.lowHealth(50, 200));
		assertFalse(SailingHelper.lowHealth(51, 200));
		assertFalse(SailingHelper.lowHealth(0, 200));
		assertFalse(SailingHelper.lowHealth(10, 0));

		assertEquals("Clue geode", SkillingToolkitPlugin.clueDropName(net.runelite.api.gameval.ItemID.MINING_CLUE_GEODE_HARD));
		assertEquals("Clue bottle", SkillingToolkitPlugin.clueDropName(net.runelite.api.gameval.ItemID.FISHING_CLUE_BOTTLE_BEGINNER));
		assertNull(SkillingToolkitPlugin.clueDropName(net.runelite.api.gameval.ItemID.WC_CLUE_NEST_EASY));
	}
}
