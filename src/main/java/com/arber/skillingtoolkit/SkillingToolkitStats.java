package com.arber.skillingtoolkit;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.Skill;

class SkillingToolkitStats
{
	private String periodId;
	private long profitValue;
	private long costValue;
	private long actions;
	private long birdhouseRuns;
	private long birdhouseNests;
	private long birdhouseNestValue;
	private long birdhouseXp;
	private final EnumMap<Skill, Long> xpBySkill = new EnumMap<>(Skill.class);
	private final EnumMap<Skill, SkillActivityStats> activityStatsBySkill = new EnumMap<>(Skill.class);
	// Source totals outlive the rolling list of recent loot. The first entry tracks all sources.
	private final Map<String, ProcessedItemStats> thieving = new LinkedHashMap<>();
	private String currentSource;
	private static final String ALL_SOURCES = "All sources";
	private static final int THIEVING_TRACKED_ITEMS = 60;
	private final EnumMap<FarmingActivityType, FarmingActivityStats> farmingStatsByType = new EnumMap<>(FarmingActivityType.class);
	private final EnumMap<StatCounter, Long> counters = new EnumMap<>(StatCounter.class);

	SkillingToolkitStats(String periodId)
	{
		this.periodId = periodId;
		for (Skill skill : SkillingToolkitPlugin.SKILLING_TRACKER_SKILLS)
		{
			xpBySkill.put(skill, 0L);
			// Two stalls already give more item types than the default list holds.
			activityStatsBySkill.put(skill, skill == Skill.THIEVING
				? new SkillActivityStats(THIEVING_TRACKED_ITEMS) : new SkillActivityStats());
		}
		for (FarmingActivityType type : FarmingActivityType.values())
		{
			farmingStatsByType.put(type, new FarmingActivityStats());
		}
	}

	static SkillingToolkitStats deserialize(String serialized, String currentPeriodId)
	{
		SkillingToolkitStats stats = new SkillingToolkitStats(currentPeriodId);
		if (serialized == null || serialized.isBlank())
		{
			return stats;
		}

		for (String savedValue : serialized.split(";"))
		{
			String[] parts = savedValue.split("=", 2);
			if (parts.length != 2)
			{
				continue;
			}

			switch (parts[0])
			{
				case "period":
					stats.periodId = parts[1];
					break;
				case "profit":
					stats.profitValue = parseLong(parts[1]);
					break;
				case "cost":
					stats.costValue = parseLong(parts[1]);
					break;
				case "actions":
					stats.actions = parseLong(parts[1]);
					break;
				case "birdhouseRuns":
					stats.birdhouseRuns = parseLong(parts[1]);
					break;
				case "birdhouseNests":
					stats.birdhouseNests = parseLong(parts[1]);
					break;
				case "birdhouseNestValue":
					stats.birdhouseNestValue = parseLong(parts[1]);
					break;
				case "birdhouseXp":
					stats.birdhouseXp = parseLong(parts[1]);
					break;
				case "xp":
					stats.parseXp(parts[1]);
					break;
				case "counters":
					stats.parseCounters(parts[1]);
					break;
				case "activities":
					stats.parseActivityStats(parts[1]);
					break;
				case "thieving":
					for (String row : parts[1].split("\\|"))
					{
						ProcessedItemStats total = ProcessedItemStats.deserialize(row, true);
						if (total != null && !total.getActivityName().isBlank())
						{
							stats.thieving.put(total.getActivityName(), total);
							stats.currentSource = total.getActivityName();
						}
					}
					break;
				default:
					stats.parseFarmingStats(parts[0], parts[1]);
					break;
			}
		}

		if (!"all".equals(currentPeriodId) && !currentPeriodId.equals(stats.periodId))
		{
			return new SkillingToolkitStats(currentPeriodId);
		}

		if ("all".equals(currentPeriodId))
		{
			stats.periodId = currentPeriodId;
		}

		return stats;
	}

	synchronized SkillingToolkitStats copy()
	{
		SkillingToolkitStats copy = new SkillingToolkitStats(periodId);
		copy.profitValue = profitValue;
		copy.costValue = costValue;
		copy.actions = actions;
		copy.birdhouseRuns = birdhouseRuns;
		copy.birdhouseNests = birdhouseNests;
		copy.birdhouseNestValue = birdhouseNestValue;
		copy.birdhouseXp = birdhouseXp;
		copy.xpBySkill.putAll(xpBySkill);
		copy.counters.putAll(counters);
		thieving.forEach((name, total) -> copy.thieving.put(name, total.copy()));
		copy.currentSource = currentSource;
		for (Map.Entry<Skill, SkillActivityStats> entry : activityStatsBySkill.entrySet())
		{
			copy.activityStatsBySkill.put(entry.getKey(), entry.getValue().copy());
		}
		for (Map.Entry<FarmingActivityType, FarmingActivityStats> entry : farmingStatsByType.entrySet())
		{
			copy.farmingStatsByType.put(entry.getKey(), entry.getValue().copy());
		}
		return copy;
	}

	synchronized String serialize()
	{
		StringBuilder xp = new StringBuilder();
		for (Map.Entry<Skill, Long> entry : xpBySkill.entrySet())
		{
			if (xp.length() > 0)
			{
				xp.append(',');
			}

			xp.append(entry.getKey().name()).append(':').append(entry.getValue());
		}

		return "period=" + periodId
			+ ";profit=" + profitValue
			+ ";cost=" + costValue
			+ ";actions=" + actions
			+ ";birdhouseRuns=" + birdhouseRuns
			+ ";birdhouseNests=" + birdhouseNests
			+ ";birdhouseNestValue=" + birdhouseNestValue
			+ ";birdhouseXp=" + birdhouseXp
			+ serializeFarmingStats()
			+ ";xp=" + xp
			+ serializeActivityStats()
			+ serializeThieving()
			+ serializeCounters();
	}

	private String serializeCounters()
	{
		if (counters.isEmpty())
		{
			return "";
		}
		java.util.StringJoiner rows = new java.util.StringJoiner(",", ";counters=", "");
		counters.forEach((counter, value) -> rows.add(counter.name() + ":" + value));
		return rows.toString();
	}

	private void parseCounters(String value)
	{
		for (String row : value.split(","))
		{
			String[] parts = row.split(":", 2);
			if (parts.length != 2)
			{
				continue;
			}
			try
			{
				long total = parseLong(parts[1]);
				if (total > 0)
				{
					counters.put(StatCounter.valueOf(parts[0]), total);
				}
			}
			catch (IllegalArgumentException ignored)
			{
				// A counter from a newer version.
			}
		}
	}

	synchronized void addCounter(StatCounter counter, long amount)
	{
		if (amount > 0)
		{
			counters.merge(counter, amount, Long::sum);
		}
	}

	synchronized long getCounter(StatCounter counter)
	{
		return counters.getOrDefault(counter, 0L);
	}

	private String serializeThieving()
	{
		if (thieving.isEmpty())
		{
			return "";
		}
		java.util.StringJoiner rows = new java.util.StringJoiner("|", ";thieving=", "");
		thieving.values().forEach(total -> rows.add(total.serialize()));
		return rows.toString();
	}

	String getPeriodId()
	{
		return periodId;
	}

	synchronized void addXp(Skill skill, long xp)
	{
		if (xpBySkill.containsKey(skill))
		{
			xpBySkill.merge(skill, Math.max(0L, xp), Long::sum);
		}
	}

	synchronized boolean importLegacyTrackers(String saved, long profit, long cost, long actionCount, Map<Skill, Long> xp)
	{
		// A persisted zero is intentional. Only migrate chat trackers on the first upgrade.
		if (!"all".equals(periodId) || (saved != null && !saved.isBlank()))
		{
			return false;
		}
		addProfit(profit);
		addCost(cost);
		actions = Math.max(0, actionCount);
		xp.forEach(this::addXp);
		return true;
	}

	synchronized void addProfit(long value)
	{
		profitValue += Math.max(0L, value);
	}

	synchronized void addCost(long value)
	{
		costValue += Math.max(0L, value);
	}

	synchronized void resetGp()
	{
		profitValue = 0L;
		costValue = 0L;
	}

	synchronized void addAction()
	{
		actions++;
	}

	synchronized void addBirdhouseLoot(long nests, long nestValue, boolean countRun)
	{
		if (countRun || (birdhouseRuns == 0 && nests > 0))
		{
			birdhouseRuns++;
		}

		birdhouseNests += Math.max(0L, nests);
		birdhouseNestValue += Math.max(0L, nestValue);
	}

	synchronized void addBirdhouseXp(long xp)
	{
		birdhouseXp += Math.max(0L, xp);
	}

	synchronized void addFarmingActivity(FarmingActivityType type, long seedsUsed, long seedCost, long harvested, long harvestValue, boolean countRun)
	{
		FarmingActivityStats stats = farmingStatsByType.get(type);
		// A run spanning midnight must also count in the new period, not twice in the week.
		stats.add(seedsUsed, seedCost, harvested, harvestValue,
			countRun || (stats.getRuns() == 0 && (seedsUsed > 0 || harvested > 0)));
	}

	synchronized void addActivity(Skill skill, int itemId, long processed, long xp, long inputCost, long outputValue, long nowMillis)
	{
		addActivity(skill, itemId, processed, xp, inputCost, outputValue, nowMillis, "");
	}

	private synchronized void addActivity(Skill skill, int itemId, long processed, long xp, long inputCost, long outputValue, long nowMillis, String activityName)
	{
		SkillActivityStats stats = activityStatsBySkill.get(skill);
		if (stats != null)
		{
			stats.add(itemId, processed, xp, inputCost, outputValue, nowMillis, activityName);
		}
	}

	long getXp()
	{
		long total = 0L;
		for (long xp : xpBySkill.values())
		{
			total += xp;
		}
		return total;
	}

	long getXp(Skill skill)
	{
		return xpBySkill.getOrDefault(skill, 0L);
	}

	Skill getTopSkill()
	{
		Skill topSkill = null;
		long topXp = 0L;
		for (Map.Entry<Skill, Long> entry : xpBySkill.entrySet())
		{
			if (entry.getValue() > topXp)
			{
				topXp = entry.getValue();
				topSkill = entry.getKey();
			}
		}

		return topSkill;
	}

	long getTopSkillXp()
	{
		Skill topSkill = getTopSkill();
		return topSkill == null ? 0L : getXp(topSkill);
	}

	long getProfitValue()
	{
		return profitValue;
	}

	long getCostValue()
	{
		return costValue;
	}

	long getNetValue()
	{
		return profitValue - costValue;
	}

	long getActions()
	{
		return actions;
	}

	long getBirdhouseRuns()
	{
		return birdhouseRuns;
	}

	long getBirdhouseNests()
	{
		return birdhouseNests;
	}

	long getBirdhouseNestValue()
	{
		return birdhouseNestValue;
	}

	long getBirdhouseXp()
	{
		return birdhouseXp;
	}

	long getActiveSkillCount()
	{
		long count = 0L;
		for (long xp : xpBySkill.values())
		{
			if (xp > 0)
			{
				count++;
			}
		}

		return count;
	}

	FarmingActivityStats getFarmingActivityStats(FarmingActivityType type)
	{
		return farmingStatsByType.get(type).copy();
	}

	List<ProcessedItemStats> getActivityStats(Skill skill)
	{
		SkillActivityStats stats = activityStatsBySkill.get(skill);
		return stats == null ? Collections.emptyList() : stats.getItemsByRecent();
	}

	synchronized void recordTheft(String source, long xp, long now)
	{
		thieving.computeIfAbsent(ALL_SOURCES, key -> new ProcessedItemStats(0, key)).add(1, xp, 0, 0, now);
		currentSource = sourceName(source);
		// Insertion order also preserves the most recent source across restarts.
		ProcessedItemStats total = thieving.remove(currentSource);
		if (total == null)
		{
			total = new ProcessedItemStats(0, currentSource);
		}
		total.add(1, xp, 0, 0, now);
		thieving.put(currentSource, total);
	}

	synchronized void recordTheftLoot(String source, Map<Integer, Long> quantities, Map<Integer, Long> values, long cost, long now)
	{
		// Loot is stored under the same cleaned name as its theft.
		source = sourceName(source);
		ProcessedItemStats total = thieving.get(source);
		if (total == null)
		{
			// The theft itself was counted in the period that just ended.
			total = new ProcessedItemStats(0, source);
			thieving.put(source, total);
			currentSource = source;
		}
		long output = 0;
		for (Map.Entry<Integer, Long> loot : quantities.entrySet())
		{
			long value = values.getOrDefault(loot.getKey(), 0L);
			output += value;
			addActivity(Skill.THIEVING, loot.getKey(), loot.getValue(), 0, 0, value, now, source);
		}
		total.addValues(cost, output);
		thieving.computeIfAbsent(ALL_SOURCES, key -> new ProcessedItemStats(0, key)).addValues(cost, output);
	}

	private static String sourceName(String source)
	{
		String name = ProcessedItemStats.normalizeActivityName(source);
		return name.isBlank() || ALL_SOURCES.equals(name) ? "Thieving" : name;
	}

	ProcessedItemStats getCurrentTheftStats()
	{
		return thieving.get(currentSource);
	}

	ProcessedItemStats getCombinedTheftStats()
	{
		return thieving.get(ALL_SOURCES);
	}

	private void parseXp(String value)
	{
		if (value == null || value.isBlank())
		{
			return;
		}

		for (String skillValue : value.split(","))
		{
			String[] parts = skillValue.split(":", 2);
			if (parts.length != 2)
			{
				continue;
			}

			try
			{
				Skill skill = Skill.valueOf(parts[0]);
				if (xpBySkill.containsKey(skill))
				{
					xpBySkill.put(skill, parseLong(parts[1]));
				}
			}
			catch (IllegalArgumentException ignored)
			{
				// Ignore stale or manually edited values.
			}
		}
	}

	private String serializeFarmingStats()
	{
		StringBuilder serialized = new StringBuilder();
		for (FarmingActivityType type : FarmingActivityType.values())
		{
			serialized.append(';')
				.append(type.getKey())
				.append('=')
				.append(farmingStatsByType.get(type).serialize());
		}
		return serialized.toString();
	}

	private String serializeActivityStats()
	{
		StringBuilder serialized = new StringBuilder();
		for (Map.Entry<Skill, SkillActivityStats> entry : activityStatsBySkill.entrySet())
		{
			String skillStats = entry.getValue().serialize();
			if (skillStats.isBlank())
			{
				continue;
			}

			if (serialized.length() > 0)
			{
				serialized.append('#');
			}

			serialized.append(entry.getKey().name())
				.append(':')
				.append(skillStats);
		}

		return ";activities=" + serialized;
	}

	private void parseActivityStats(String value)
	{
		if (value == null || value.isBlank())
		{
			return;
		}

		for (String skillValue : value.split("#", -1))
		{
			String[] parts = skillValue.split(":", 2);
			if (parts.length != 2)
			{
				continue;
			}

			try
			{
				Skill skill = Skill.valueOf(parts[0]);
				SkillActivityStats stats = activityStatsBySkill.get(skill);
				if (stats != null)
				{
					stats.deserialize(parts[1]);
				}
			}
			catch (IllegalArgumentException ignored)
			{
				// Ignore stale or manually edited values.
			}
		}
	}

	private void parseFarmingStats(String key, String value)
	{
		for (FarmingActivityType type : FarmingActivityType.values())
		{
			if (type.getKey().equals(key))
			{
				farmingStatsByType.get(type).deserialize(value);
				return;
			}
		}
	}

	private static long parseLong(String value)
	{
		try
		{
			return Math.max(0L, Long.parseLong(value.trim()));
		}
		catch (NumberFormatException ex)
		{
			return 0L;
		}
	}
}
