package com.arber.skillingtoolkit;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

@ConfigGroup(SkillingToolkitConfig.GROUP)
public interface SkillingToolkitConfig extends Config
{
	String GROUP = "skillingToolkit";

	@ConfigSection(
		name = "General",
		description = "Configure shared Skilling Toolkit behavior.",
		position = 0
	)
	String generalSection = "generalSection";

	@ConfigSection(
		name = "Farming",
		description = "Configure farming helpers.",
		position = 1
	)
	String farmingSection = "farmingSection";

	@ConfigSection(
		name = "Hunter",
		description = "Configure Hunter helpers.",
		position = 2
	)
	String hunterSection = "hunterSection";

	@ConfigSection(
		name = "Interface",
		description = "Configure interface helpers.",
		position = 3
	)
	String interfaceSection = "interfaceSection";

	@ConfigSection(
		name = "Trackers",
		description = "Configure chat tab trackers.",
		position = 4
	)
	String trackerSection = "trackerSection";

	@ConfigSection(
		name = "Updates",
		description = "Configure Skilling Toolkit update notes.",
		position = 5
	)
	String updateSection = "updateSection";

	@ConfigSection(
		name = "Resource highlights",
		description = "Mark fishing spots, rocks and trees in the game world.",
		position = 6
	)
	String resourceSection = "resourceSection";

	@ConfigItem(
		keyName = "fishingTarget",
		name = "Fishing spots",
		description = "Highlight loaded spots for the selected catch. A spot may offer multiple catches.",
		section = resourceSection,
		position = 0
	)
	default FishingTarget fishingTarget()
	{
		return FishingTarget.OFF;
	}

	@ConfigItem(
		keyName = "miningTarget",
		name = "Mining rocks",
		description = "Highlight the selected rocks and Motherlode ore veins near your character.",
		section = resourceSection,
		position = 1
	)
	default MiningTarget miningTarget()
	{
		return MiningTarget.OFF;
	}

	@ConfigItem(
		keyName = "woodcuttingTarget",
		name = "Woodcutting trees",
		description = "Highlight nearby trees that can be chopped.",
		section = resourceSection,
		position = 2
	)
	default WoodcuttingTarget woodcuttingTarget()
	{
		return WoodcuttingTarget.OFF;
	}

	@ConfigItem(
		keyName = "nearestResourceOnly",
		name = "Nearest only",
		description = "Show one matching target per skill, prioritizing the current fishing spot.",
		section = resourceSection,
		position = 3
	)
	default boolean nearestResourceOnly()
	{
		return false;
	}

	@ConfigItem(
		keyName = "resourceIcons",
		name = "Item icons",
		description = "Draw a small item icon over each highlighted resource.",
		section = resourceSection,
		position = 4
	)
	default boolean resourceIcons()
	{
		return true;
	}

	@ConfigItem(
		keyName = "resourceMinimap",
		name = "Minimap dots",
		description = "Mark the same resources on the minimap.",
		section = resourceSection,
		position = 5
	)
	default boolean resourceMinimap()
	{
		return false;
	}

	@ConfigItem(
		keyName = "fishingMoved",
		name = "Spot moved warning",
		description = "Briefly mark the old tile when the spot you were fishing at disappears.",
		section = resourceSection,
		position = 6
	)
	default boolean fishingMoved()
	{
		return true;
	}

	@ConfigItem(
		keyName = "miningTimers",
		name = "Rock timers",
		description = "Count down selected rock respawns and estimate time left on your Motherlode vein (~).",
		section = resourceSection,
		position = 7
	)
	default boolean miningTimers()
	{
		return true;
	}

	@ConfigItem(
		keyName = "woodcuttingTimers",
		name = "Tree timers",
		description = "Count down selected tree respawns and estimate cutting time (~) on supported trees.",
		section = resourceSection,
		position = 8
	)
	default boolean woodcuttingTimers()
	{
		return true;
	}

	@ConfigItem(
		keyName = "resourceReady",
		name = "Respawn highlight",
		description = "Briefly mark timed rocks and trees in green when they actually return.",
		section = resourceSection,
		position = 9
	)
	default boolean resourceReady()
	{
		return true;
	}

	@ConfigItem(
		keyName = "gatheringFull",
		name = "Full inventory warning",
		description = "Briefly warn when your inventory fills during highlighted fishing, mining or woodcutting.",
		section = resourceSection,
		position = 10
	)
	default boolean gatheringFull()
	{
		return false;
	}

	@ConfigItem(
		keyName = "gatheringDrops",
		name = "Clue and nest alerts",
		description = "Alert when a clue geode, clue bottle or bird nest drops while mining, fishing or woodcutting.",
		section = resourceSection,
		position = 11
	)
	default boolean gatheringDrops()
	{
		return false;
	}

	@ConfigItem(
		keyName = "motherlodeSack",
		name = "Motherlode sack warning",
		description = "Warn in the Motherlode Mine when the pay-dirt you carry fills the rest of the sack.",
		section = resourceSection,
		position = 12
	)
	default boolean motherlodeSack()
	{
		return false;
	}

	@ConfigItem(
		keyName = "resourceOutline",
		name = "Outline objects",
		description = "Outline the rock, tree or workstation itself instead of the ground under it. Fishing spots keep the tile.",
		section = resourceSection,
		position = 13
	)
	default boolean resourceOutline()
	{
		return false;
	}

	@ConfigSection(
		name = "Skill helpers",
		description = "Optional inventory, work station and batch overlays.",
		position = 7
	)
	String skillAidSection = "skillAidSection";

	@ConfigItem(
		keyName = "markGrace",
		name = "Marks of Grace",
		description = "Highlight nearby Marks of Grace on the ground and minimap, with time left when known.",
		section = skillAidSection,
		position = 0
	)
	default boolean markGrace()
	{
		return false;
	}

	@ConfigItem(
		keyName = "coinPouchRoom",
		name = "Coin pouch space",
		description = "Show room left in each coin pouch stack, using your Ardougne diary tier.",
		section = skillAidSection,
		position = 1
	)
	default boolean coinPouchRoom()
	{
		return false;
	}

	@ConfigItem(
		keyName = "essencePouches",
		name = "Essence pouches",
		description = "Show stored essence on each pouch. Red with an exclamation mark means the pouch needs repair.",
		section = skillAidSection,
		position = 2
	)
	default boolean essencePouches()
	{
		return false;
	}

	@ConfigItem(
		keyName = "grimyHerbs",
		name = "Grimy herbs",
		description = "Outline unnoted grimy herbs in your inventory.",
		section = skillAidSection,
		position = 3
	)
	default boolean grimyHerbs()
	{
		return false;
	}

	@ConfigItem(
		keyName = "cookingRanges",
		name = "Cooking ranges",
		description = "Highlight the closest nearby cooking range.",
		section = skillAidSection,
		position = 4
	)
	default boolean cookingRanges()
	{
		return false;
	}

	@ConfigItem(
		keyName = "cookingFires",
		name = "Cooking fires",
		description = "Highlight the closest nearby cooking fire.",
		section = skillAidSection,
		position = 5
	)
	default boolean cookingFires()
	{
		return false;
	}

	@ConfigItem(
		keyName = "smithingAnvils",
		name = "Anvils",
		description = "Highlight the closest nearby anvil.",
		section = skillAidSection,
		position = 6
	)
	default boolean smithingAnvils()
	{
		return false;
	}

	@ConfigItem(
		keyName = "smithingFurnaces",
		name = "Furnaces",
		description = "Highlight the closest nearby furnace. Shared with Crafting.",
		section = skillAidSection,
		position = 7
	)
	default boolean smithingFurnaces()
	{
		return false;
	}

	@ConfigItem(
		keyName = "craftingWheels",
		name = "Spinning wheels",
		description = "Highlight the closest nearby spinning wheel.",
		section = skillAidSection,
		position = 8
	)
	default boolean craftingWheels()
	{
		return false;
	}

	@ConfigItem(
		keyName = "craftingLooms",
		name = "Looms",
		description = "Highlight the closest nearby loom.",
		section = skillAidSection,
		position = 9
	)
	default boolean craftingLooms()
	{
		return false;
	}

	@ConfigItem(
		keyName = "craftingPottery",
		name = "Pottery tools",
		description = "Highlight the nearest pottery wheel and kiln.",
		section = skillAidSection,
		position = 10
	)
	default boolean craftingPottery()
	{
		return false;
	}

	@ConfigItem(
		keyName = "cookingBatch",
		name = "Cooking batches",
		description = "Estimate actions left from the ingredients used during Cooking. Show a short alert when the batch runs out.",
		section = skillAidSection,
		position = 11
	)
	default boolean cookingBatch()
	{
		return false;
	}

	@ConfigItem(
		keyName = "herbloreBatch",
		name = "Herblore batches",
		description = "Estimate actions left from the ingredients used during Herblore. Show a short alert when the batch runs out.",
		section = skillAidSection,
		position = 12
	)
	default boolean herbloreBatch()
	{
		return false;
	}

	@ConfigItem(
		keyName = "fletchingBatch",
		name = "Fletching batches",
		description = "Estimate actions left from the ingredients used during Fletching. Show a short alert when the batch runs out.",
		section = skillAidSection,
		position = 13
	)
	default boolean fletchingBatch()
	{
		return false;
	}

	@ConfigItem(
		keyName = "smithingBatch",
		name = "Smithing batches",
		description = "Estimate actions left from the ingredients used during Smithing. Show a short alert when the batch runs out.",
		section = skillAidSection,
		position = 14
	)
	default boolean smithingBatch()
	{
		return false;
	}

	@ConfigItem(
		keyName = "craftingBatch",
		name = "Crafting batches",
		description = "Estimate actions left from the ingredients used during Crafting. Show a short alert when the batch runs out.",
		section = skillAidSection,
		position = 15
	)
	default boolean craftingBatch()
	{
		return false;
	}

	@ConfigItem(
		keyName = "constructionBatch",
		name = "Construction batches",
		description = "Estimate actions left from the ingredients used during Construction. Show a short alert when the batch runs out.",
		section = skillAidSection,
		position = 16
	)
	default boolean constructionBatch()
	{
		return false;
	}

	@ConfigItem(
		keyName = "firemakingBatch",
		name = "Firemaking batches",
		description = "Estimate actions left from the ingredients used during Firemaking. Show a short alert when the batch runs out.",
		section = skillAidSection,
		position = 17
	)
	default boolean firemakingBatch()
	{
		return false;
	}

	@ConfigItem(
		keyName = "plankSackCount",
		name = "Plank sack count",
		description = "Show the total number of planks stored in your plank sack.",
		section = skillAidSection,
		position = 18
	)
	default boolean plankSackCount()
	{
		return false;
	}

	@ConfigItem(
		keyName = "wintertodtBraziers",
		name = "Wintertodt braziers",
		description = "Mark unlit and broken braziers nearby. The marker clears once the brazier is lit.",
		section = skillAidSection,
		position = 19
	)
	default boolean wintertodtBraziers()
	{
		return false;
	}

	@ConfigItem(
		keyName = "fletchingStrings",
		name = "Missing strings",
		description = "Outline unstrung bows in orange when you have no matching bow or crossbow strings.",
		section = skillAidSection,
		position = 20
	)
	default boolean fletchingStrings()
	{
		return false;
	}

	@ConfigItem(
		keyName = "sailingWrecks",
		name = "Shipwrecks",
		description = "While sailing, outline the salvage area of shipwrecks: green when ready, grey when depleted and red when your Sailing level is too low.",
		section = skillAidSection,
		position = 21
	)
	default boolean sailingWrecks()
	{
		return false;
	}

	@ConfigItem(
		keyName = "sailingTrim",
		name = "Trim sails",
		description = "Highlight your sails while a gust of wind can be trimmed for a speed boost.",
		section = skillAidSection,
		position = 22
	)
	default boolean sailingTrim()
	{
		return false;
	}

	@ConfigItem(
		keyName = "sailingExtractor",
		name = "Crystal extractor",
		description = "Highlight your crystal extractor and notify you when a crystal mote is ready to harvest.",
		section = skillAidSection,
		position = 23
	)
	default boolean sailingExtractor()
	{
		return false;
	}

	@ConfigItem(
		keyName = "sailingEncounters",
		name = "Sea encounters",
		description = "Mark and announce castaways, lost shipments, clue caskets, clue turtles, giant clams, mysterious glows and ocean men near your boat.",
		section = skillAidSection,
		position = 24
	)
	default boolean sailingEncounters()
	{
		return false;
	}

	@ConfigItem(
		keyName = "sailingBoatHealth",
		name = "Low boat health",
		description = "Warn when your boat drops to a quarter of its hitpoints.",
		section = skillAidSection,
		position = 25
	)
	default boolean sailingBoatHealth()
	{
		return false;
	}

	@ConfigItem(
		keyName = "sailingWreckAlert",
		name = "Wreck ran out",
		description = "Flash the screen red and notify you when a shipwreck you are salvaging runs out. Only wrecks your boat was in reach of while you salvaged are watched.",
		section = skillAidSection,
		position = 26
	)
	default boolean sailingWreckAlert()
	{
		return false;
	}

	@ConfigItem(
		keyName = "markerResetTarget",
		name = "Reset markers",
		description = "Choose which saved overlay markers should be reset.",
		section = generalSection,
		position = 0
	)
	default MarkerResetTarget markerResetTarget()
	{
		return MarkerResetTarget.ALL;
	}

	@ConfigItem(
		keyName = "resetSelectedMarkers",
		name = "Reset selected markers",
		description = "Clear the saved markers selected above.",
		section = generalSection,
		position = 1
	)
	default boolean resetSelectedMarkers()
	{
		return false;
	}

	@ConfigItem(
		keyName = "showCompostIndicator",
		name = "Compost indicator",
		description = "Show an overlay on farming patches after you apply compost, supercompost, or ultracompost.",
		section = farmingSection,
		position = 0
	)
	default boolean showCompostIndicator()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showNeedsCompostIcon",
		name = "Needs compost icon",
		description = "Show a grey bottomless compost bucket on patches that still need compost.",
		section = farmingSection,
		position = 1
	)
	default boolean showNeedsCompostIcon()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showCompostIcon",
		name = "Compost icon",
		description = "Show the colored bottomless compost bucket icon on composted farming patches.",
		section = farmingSection,
		position = 2
	)
	default boolean showCompostIcon()
	{
		return true;
	}

	@ConfigItem(
		keyName = "permanentCompostMarkers",
		name = "Permanent compost markers",
		description = "Keep compost markers after a patch becomes ready or reloads; markers are only changed by needs-compost checks or manual reset.",
		section = farmingSection,
		position = 3
	)
	default boolean permanentCompostMarkers()
	{
		return false;
	}

	@ConfigItem(
		keyName = "clearCompostOnHarvest",
		name = "Clear on harvest",
		description = "Clear the compost marker when harvesting or clearing the same patch. Ignored when permanent compost markers are enabled.",
		section = farmingSection,
		position = 4
	)
	default boolean clearCompostOnHarvest()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showCropProtectionIndicator",
		name = "Crop protection indicator",
		description = "Show a green check on farming patches after you pay a gardener to protect crops.",
		section = farmingSection,
		position = 5
	)
	default boolean showCropProtectionIndicator()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showPatchTimers",
		name = "Anima patch timer",
		description = "Show Attas, Iasor, and Kronos decay timers as hours and minutes on the Anima patch.",
		section = farmingSection,
		position = 6
	)
	default boolean showPatchTimers()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showHerbRunCountdown",
		name = "Herb run countdown",
		description = "Show an estimated countdown in the panel and infobox from the latest planted herb seed.",
		section = farmingSection,
		position = 7
	)
	default boolean showHerbRunCountdown()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showCropWarnings",
		name = "Crop warnings",
		description = "Mark diseased and dead crops on loaded farming patches.",
		section = farmingSection,
		position = 8
	)
	default boolean showCropWarnings()
	{
		return false;
	}

	@ConfigItem(
		keyName = "notifyHerbRun",
		name = "Herb run notification",
		description = "Send a RuneLite notification when the herb run countdown reaches Ready.",
		section = farmingSection,
		position = 9
	)
	default boolean notifyHerbRun()
	{
		return false;
	}

	@ConfigItem(
		keyName = "showBirdhouseSeedIndicator",
		name = "Birdhouse seed indicator",
		description = "Show a green check on bird houses after seeds have been added.",
		section = hunterSection,
		position = 0
	)
	default boolean showBirdhouseSeedIndicator()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showBirdhouseRunCountdown",
		name = "Birdhouse countdown",
		description = "Show a countdown in the panel and infobox from the latest seeded birdhouse, independent of check marks.",
		section = hunterSection,
		position = 1
	)
	default boolean showBirdhouseRunCountdown()
	{
		return true;
	}

	@ConfigItem(
		keyName = "notifyBirdhouseRun",
		name = "Birdhouse notification",
		description = "Send a RuneLite notification when the birdhouse countdown reaches Ready.",
		section = hunterSection,
		position = 7
	)
	default boolean notifyBirdhouseRun()
	{
		return false;
	}

	@ConfigItem(
		keyName = "showImplingScanner",
		name = "Impling scanner",
		description = "Highlight selected implings that are loaded in the scene.",
		section = hunterSection,
		position = 2
	)
	default boolean showImplingScanner()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showImplingPath",
		name = "Nearest impling path",
		description = "Draw a visual line to the closest selected impling.",
		section = hunterSection,
		position = 3
	)
	default boolean showImplingPath()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showImplingFinderBox",
		name = "Impling finder box",
		description = "Show a compact box with the selected implings currently loaded nearby.",
		section = hunterSection,
		position = 4
	)
	default boolean showImplingFinderBox()
	{
		return true;
	}

	@ConfigItem(
		keyName = "flashImplingTarget",
		name = "Impling alert pulse",
		description = "Pulse the nearest selected impling in red so it is easier to spot.",
		section = hunterSection,
		position = 5
	)
	default boolean flashImplingTarget()
	{
		return true;
	}

	@ConfigItem(
		keyName = "rememberImplings",
		name = "Impling memory",
		description = "Keep a short last-seen marker after a selected impling leaves the loaded NPC list.",
		section = hunterSection,
		position = 6
	)
	default boolean rememberImplings()
	{
		return true;
	}

	@ConfigItem(
		keyName = "implingBaby",
		name = "Baby impling",
		description = "Include Baby implings in the Hunter impling scanner.",
		section = hunterSection,
		position = 10
	)
	default boolean implingBaby()
	{
		return ImplingType.BABY.isDefaultEnabled();
	}

	@ConfigItem(
		keyName = "implingYoung",
		name = "Young impling",
		description = "Include Young implings in the Hunter impling scanner.",
		section = hunterSection,
		position = 11
	)
	default boolean implingYoung()
	{
		return ImplingType.YOUNG.isDefaultEnabled();
	}

	@ConfigItem(
		keyName = "implingGourmet",
		name = "Gourmet impling",
		description = "Include Gourmet implings in the Hunter impling scanner.",
		section = hunterSection,
		position = 12
	)
	default boolean implingGourmet()
	{
		return ImplingType.GOURMET.isDefaultEnabled();
	}

	@ConfigItem(
		keyName = "implingEarth",
		name = "Earth impling",
		description = "Include Earth implings in the Hunter impling scanner.",
		section = hunterSection,
		position = 13
	)
	default boolean implingEarth()
	{
		return ImplingType.EARTH.isDefaultEnabled();
	}

	@ConfigItem(
		keyName = "implingEssence",
		name = "Essence impling",
		description = "Include Essence implings in the Hunter impling scanner.",
		section = hunterSection,
		position = 14
	)
	default boolean implingEssence()
	{
		return ImplingType.ESSENCE.isDefaultEnabled();
	}

	@ConfigItem(
		keyName = "implingEclectic",
		name = "Eclectic impling",
		description = "Include Eclectic implings in the Hunter impling scanner.",
		section = hunterSection,
		position = 15
	)
	default boolean implingEclectic()
	{
		return ImplingType.ECLECTIC.isDefaultEnabled();
	}

	@ConfigItem(
		keyName = "implingNature",
		name = "Nature impling",
		description = "Include Nature implings in the Hunter impling scanner.",
		section = hunterSection,
		position = 16
	)
	default boolean implingNature()
	{
		return ImplingType.NATURE.isDefaultEnabled();
	}

	@ConfigItem(
		keyName = "implingMagpie",
		name = "Magpie impling",
		description = "Include Magpie implings in the Hunter impling scanner.",
		section = hunterSection,
		position = 17
	)
	default boolean implingMagpie()
	{
		return ImplingType.MAGPIE.isDefaultEnabled();
	}

	@ConfigItem(
		keyName = "implingNinja",
		name = "Ninja impling",
		description = "Include Ninja implings in the Hunter impling scanner.",
		section = hunterSection,
		position = 18
	)
	default boolean implingNinja()
	{
		return ImplingType.NINJA.isDefaultEnabled();
	}

	@ConfigItem(
		keyName = "implingDragon",
		name = "Dragon impling",
		description = "Include Dragon implings in the Hunter impling scanner.",
		section = hunterSection,
		position = 19
	)
	default boolean implingDragon()
	{
		return ImplingType.DRAGON.isDefaultEnabled();
	}

	@ConfigItem(
		keyName = "implingLucky",
		name = "Lucky impling",
		description = "Include Lucky implings in the Hunter impling scanner.",
		section = hunterSection,
		position = 20
	)
	default boolean implingLucky()
	{
		return ImplingType.LUCKY.isDefaultEnabled();
	}

	@ConfigItem(
		keyName = "implingCrystal",
		name = "Crystal impling",
		description = "Include Crystal implings in the Hunter impling scanner.",
		section = hunterSection,
		position = 21
	)
	default boolean implingCrystal()
	{
		return ImplingType.CRYSTAL.isDefaultEnabled();
	}

	@ConfigItem(
		keyName = "tradeButtonClock",
		name = "Trade button clock",
		description = "Replace the Trade chat button text with the local time in 24-hour format.",
		section = interfaceSection,
		position = 0
	)
	default boolean tradeButtonClock()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showInventorySpaces",
		name = "Inventory spaces",
		description = "Show an infobox with the number of free inventory spaces. Hover it to see inventory value.",
		section = interfaceSection,
		position = 1
	)
	default boolean showInventorySpaces()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showHerbSackViewer",
		name = "Herb sack viewer",
		description = "Show the last checked herb sack contents and estimated value when hovering the herb sack.",
		section = interfaceSection,
		position = 2
	)
	default boolean showHerbSackViewer()
	{
		return true;
	}

	@ConfigItem(
		keyName = "priceSource",
		name = "Value price source",
		description = "Choose the prices used for inventory value and value trackers.",
		section = interfaceSection,
		position = 3
	)
	default ToolkitPriceSource priceSource()
	{
		return ToolkitPriceSource.GE_GUIDE;
	}

	@ConfigItem(
		keyName = "hideTearsOfGuthixDarkness",
		name = "Tears brightness fix",
		description = "Remove the vanilla darkness mask while inside Tears of Guthix.",
		section = interfaceSection,
		position = 4
	)
	default boolean hideTearsOfGuthixDarkness()
	{
		return true;
	}

	@ConfigItem(
		keyName = "trackerMode",
		name = "Tracker mode",
		description = "Session resets all trackers when RuneLite starts. Forever continues all trackers from the saved values.",
		section = trackerSection,
		position = 0
	)
	default TrackerPersistenceMode trackerMode()
	{
		return TrackerPersistenceMode.FOREVER;
	}

	@ConfigItem(
		keyName = "xpTracker",
		name = "XP tracker",
		description = "Show skilling XP gained in the dynamic chat tab trackers.",
		section = trackerSection,
		position = 1
	)
	default boolean xpTracker()
	{
		return true;
	}

	@ConfigItem(
		keyName = "topSkillTracker",
		name = "Top skill tracker",
		description = "Show the skilling skill with the most tracked XP in the dynamic chat tab trackers.",
		section = trackerSection,
		position = 2
	)
	default boolean topSkillTracker()
	{
		return true;
	}

	@ConfigItem(
		keyName = "profitTracker",
		name = "Profit tracker",
		description = "Show estimated value gained from skilling inventory changes.",
		section = trackerSection,
		position = 3
	)
	default boolean profitTracker()
	{
		return true;
	}

	@ConfigItem(
		keyName = "costTracker",
		name = "Cost tracker",
		description = "Show estimated value spent from skilling inventory changes.",
		section = trackerSection,
		position = 4
	)
	default boolean costTracker()
	{
		return true;
	}

	@ConfigItem(
		keyName = "actionsTracker",
		name = "Actions tracker",
		description = "Show the number of skilling XP events tracked this session.",
		section = trackerSection,
		position = 5
	)
	default boolean actionsTracker()
	{
		return true;
	}

	@ConfigItem(
		keyName = "resetTrackerTarget",
		name = "Reset tracker",
		description = "Choose which tracker should be reset.",
		section = trackerSection,
		position = 6
	)
	default TrackerResetTarget resetTrackerTarget()
	{
		return TrackerResetTarget.XP;
	}

	@ConfigItem(
		keyName = "resetSelectedTracker",
		name = "Reset selected tracker",
		description = "Reset the tracker selected above.",
		section = trackerSection,
		position = 7
	)
	default boolean resetSelectedTracker()
	{
		return false;
	}

	@ConfigItem(
		keyName = "ignoredLoot",
		name = "Ignored loot",
		description = "Item names left out of loot value, profit and item lists, separated by commas. Use * for any text, for example \"* seed\". You can also right-click an item in the Thieving or Mining loot list.",
		section = trackerSection,
		position = 8
	)
	default String ignoredLoot()
	{
		return "";
	}

	@ConfigItem(
		keyName = "dontShowUpdateScroll",
		name = "Don't show updates",
		description = "Do not show automatic Skilling Toolkit update notes for future versions.",
		section = updateSection,
		position = 0
	)
	default boolean dontShowUpdateScroll()
	{
		return false;
	}

	@ConfigItem(
		keyName = "previewUpdateScroll",
		name = "Preview update scroll",
		description = "Show the update scroll again for testing.",
		section = updateSection,
		position = 1
	)
	default boolean previewUpdateScroll()
	{
		return false;
	}

	@ConfigItem(
		keyName = "savedXpTrackerValuesV1",
		name = "",
		description = "",
		hidden = true
	)
	default String savedXpTrackerValues()
	{
		return "";
	}

	@ConfigItem(
		keyName = "savedProfitTrackerValue",
		name = "",
		description = "",
		hidden = true
	)
	default String savedProfitTrackerValue()
	{
		return "0";
	}

	@ConfigItem(
		keyName = "savedCostTrackerValue",
		name = "",
		description = "",
		hidden = true
	)
	default String savedCostTrackerValue()
	{
		return "0";
	}

	@ConfigItem(
		keyName = "savedActionsTrackerValue",
		name = "",
		description = "",
		hidden = true
	)
	default String savedActionsTrackerValue()
	{
		return "0";
	}

	@ConfigItem(
		keyName = "savedStatsDayV1",
		name = "",
		description = "",
		hidden = true
	)
	default String savedStatsDay()
	{
		return "";
	}

	@ConfigItem(
		keyName = "savedStatsWeekV1",
		name = "",
		description = "",
		hidden = true
	)
	default String savedStatsWeek()
	{
		return "";
	}

	@ConfigItem(
		keyName = "savedStatsMonthV1",
		name = "",
		description = "",
		hidden = true
	)
	default String savedStatsMonth()
	{
		return "";
	}

	@ConfigItem(
		keyName = "savedStatsYearV1",
		name = "",
		description = "",
		hidden = true
	)
	default String savedStatsYear()
	{
		return "";
	}

	@ConfigItem(
		keyName = "savedStatsAllTimeV1",
		name = "",
		description = "",
		hidden = true
	)
	default String savedStatsAllTime()
	{
		return "";
	}

	@ConfigItem(
		keyName = "savedCompostPatchesV1",
		name = "",
		description = "",
		hidden = true
	)
	default String savedCompostPatches()
	{
		return "";
	}

	@ConfigItem(
		keyName = "savedNeedsCompostPatchesV1",
		name = "",
		description = "",
		hidden = true
	)
	default String savedNeedsCompostPatches()
	{
		return "";
	}

	@ConfigItem(
		keyName = "savedProtectedPatchesV1",
		name = "",
		description = "",
		hidden = true
	)
	default String savedProtectedPatches()
	{
		return "";
	}

	@ConfigItem(
		keyName = "savedPatchTimersV1",
		name = "",
		description = "",
		hidden = true
	)
	default String savedPatchTimers()
	{
		return "";
	}

	@ConfigItem(
		keyName = "savedSeededBirdhousesV1",
		name = "",
		description = "",
		hidden = true
	)
	default String savedSeededBirdhouses()
	{
		return "";
	}

	@ConfigItem(
		keyName = "savedBirdhouseRunReadyAtMillisV1",
		name = "",
		description = "",
		hidden = true
	)
	default String savedBirdhouseRunReadyAtMillis()
	{
		return "0";
	}

	@ConfigItem(
		keyName = "savedHerbRunReadyAtMillisV1",
		name = "",
		description = "",
		hidden = true
	)
	default String savedHerbRunReadyAtMillis()
	{
		return "0";
	}

	@ConfigItem(
		keyName = "savedChatTabTrackerOrderV1",
		name = "",
		description = "",
		hidden = true
	)
	default String savedChatTabTrackerOrder()
	{
		return "";
	}
}
