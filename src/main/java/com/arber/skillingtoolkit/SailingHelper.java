package com.arber.skillingtoolkit;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.DynamicObject;
import net.runelite.api.GameObject;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.Renderable;
import net.runelite.api.Skill;
import net.runelite.api.Tile;
import net.runelite.api.TileObject;
import net.runelite.api.WorldEntity;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.VarbitID;

/** Sailing aids, rebuilt on game ticks and only while the player is aboard a boat. */
final class SailingHelper
{
	/** A salvaging hook reaches a wreck from anywhere inside this many tiles around it. */
	static final int SALVAGE_AREA = 15;
	static final Color READY = new Color(114, 226, 130);
	static final Color DEPLETED = new Color(165, 165, 165);
	static final Color LOCKED = new Color(255, 103, 93);
	static final Color FACILITY = new Color(113, 226, 255);
	static final Color ENCOUNTER = new Color(255, 202, 76);
	private static final int EXTRACTOR_NOTICE = -1;
	private static final int HEALTH_NOTICE = -2;
	private static final int WRECK_SCAN_TICKS = 5;
	/** A wreck counts as yours while the boat is inside its salvage area, with one tile to spare. */
	private static final int REACH = (SALVAGE_AREA / 2 + 1) * 128;
	private final Announced announced = new Announced();
	private final SalvageWatch salvage = new SalvageWatch();
	private int sailingXp = -1;
	private List<Highlight> wrecks;
	private int wreckScanIn;
	private List<Highlight> highlights = Collections.emptyList();
	private boolean aboard;
	private int health = -1;
	private int maxHealth = -1;

	List<Highlight> highlights()
	{
		return highlights;
	}

	boolean aboard()
	{
		return aboard;
	}

	/** Boat hitpoints as "current/max", or a dash ashore. */
	String health()
	{
		return aboard && maxHealth > 0 ? health + "/" + maxHealth : "-";
	}

	/** True while the screen should flash because a wreck you were salvaging ran out. */
	boolean wreckAlert()
	{
		return aboard && salvage.flashing();
	}

	void clear()
	{
		ashore();
		announced.clear();
	}

	/** Drops what is drawn; a scene reload keeps what was already announced. */
	void sceneChanged()
	{
		highlights = Collections.emptyList();
		wrecks = null;
	}

	private void ashore()
	{
		highlights = Collections.emptyList();
		wrecks = null;
		salvage.clear();
		sailingXp = -1;
		aboard = false;
		health = -1;
		maxHealth = -1;
	}

	/** Remembers a notice for a while after its cause drops out of view, so a scene reload does not repeat it. */
	static final class Announced
	{
		static final int GRACE_TICKS = 50;
		private final Map<Integer, Integer> ticksMissing = new HashMap<>();

		/** True the first time a key is seen, and again only after it stayed away for the grace period. */
		boolean firstSight(int key)
		{
			return ticksMissing.put(key, 0) == null;
		}

		/** Call once per tick with every key that is in view right now. */
		void tick(Set<Integer> present)
		{
			ticksMissing.entrySet().removeIf(entry ->
			{
				if (present.contains(entry.getKey()))
				{
					entry.setValue(0);
					return false;
				}
				entry.setValue(entry.getValue() + 1);
				return entry.getValue() > GRACE_TICKS;
			});
		}

		void clear()
		{
			ticksMissing.clear();
		}
	}

	/** Returns the notifications to send for this tick. */
	List<String> update(Client client, SkillingToolkitConfig config)
	{
		Player player = client.getLocalPlayer();
		WorldView sea = client.getTopLevelWorldView();
		WorldView boat = player == null ? null : player.getWorldView();
		Set<Integer> present = new HashSet<>();
		if (sea == null || boat == null || boat.isTopLevel())
		{
			ashore();
			announced.tick(present);
			return Collections.emptyList();
		}

		aboard = true;
		health = client.getVarbitValue(VarbitID.SAILING_SIDEPANEL_BOAT_HP);
		maxHealth = client.getVarbitValue(VarbitID.SAILING_SIDEPANEL_BOAT_HP_MAX);
		List<Highlight> result = new ArrayList<>();
		List<String> notices = new ArrayList<>();
		if (config.sailingBoatHealth() && lowHealth(health, maxHealth))
		{
			result.add(new Highlight(null, null, player.getLocalLocation(), 0, LOCKED, "Boat " + health + "/" + maxHealth));
			present.add(HEALTH_NOTICE);
			if (announced.firstSight(HEALTH_NOTICE))
			{
				notices.add("Your boat's health is low.");
			}
		}
		int xp = client.getSkillExperience(Skill.SAILING);
		boolean gainedXp = sailingXp >= 0 && xp > sailingXp;
		sailingXp = xp;
		if (!config.sailingWrecks() && !config.sailingWreckAlert())
		{
			wrecks = null;
		}
		else
		{
			// Wrecks do not move, so the whole sea is only searched on every tick while one is being salvaged.
			if (wrecks == null || --wreckScanIn <= 0 || salvage.watching())
			{
				List<Highlight> found = new ArrayList<>();
				addWrecks(found, sea, client.getBoostedSkillLevel(Skill.SAILING));
				wrecks = found;
				wreckScanIn = WRECK_SCAN_TICKS;
			}
			if (config.sailingWrecks())
			{
				result.addAll(wrecks);
			}
		}
		if (!config.sailingWreckAlert())
		{
			salvage.clear();
		}
		else if (salvage.tick(wrecksInReach(sea, boat, player), gainedXp))
		{
			notices.add("A shipwreck you are salvaging has run out.");
		}
		if (config.sailingTrim() || config.sailingExtractor())
		{
			addFacilities(result, notices, present, boat, config);
		}
		if (config.sailingEncounters())
		{
			addEncounters(result, notices, present, sea);
		}
		announced.tick(present);
		highlights = result;
		return notices;
	}

	/** Usable wrecks whose salvage area the boat is in, keyed by world tile, with whether each still has salvage. */
	private Map<Long, Boolean> wrecksInReach(WorldView sea, WorldView boat, Player player)
	{
		Map<Long, Boolean> reach = new HashMap<>();
		WorldEntity entity = sea.worldEntities().byIndex(boat.getId());
		LocalPoint at = entity == null ? null : entity.transformToMainWorld(player.getLocalLocation());
		if (at == null || wrecks == null)
		{
			return reach;
		}
		for (Highlight wreck : wrecks)
		{
			if (wreck.color != LOCKED && Math.abs(wreck.point.getX() - at.getX()) <= REACH
				&& Math.abs(wreck.point.getY() - at.getY()) <= REACH)
			{
				long x = sea.getBaseX() + wreck.point.getSceneX();
				long y = sea.getBaseY() + wreck.point.getSceneY();
				reach.put(x << 32 | y, wreck.color == READY);
			}
		}
		return reach;
	}

	/**
	 * Follows only the wrecks the boat was in reach of when salvaging gave Sailing XP, and reports when one of them
	 * runs out. Other wrecks nearby are never watched, and a wreck is dropped once the boat leaves its area.
	 */
	static final class SalvageWatch
	{
		static final int FLASH_TICKS = 10;
		static final int GRACE_TICKS = 5;
		private final Map<Long, Boolean> ready = new HashMap<>();
		private final Map<Long, Integer> missing = new HashMap<>();
		private int flash;

		boolean watching()
		{
			return !ready.isEmpty();
		}

		boolean flashing()
		{
			return flash > 0;
		}

		void clear()
		{
			ready.clear();
			missing.clear();
			flash = 0;
		}

		/** Call once per tick. Returns true on the tick a watched wreck runs out. */
		boolean tick(Map<Long, Boolean> inReach, boolean salvaged)
		{
			boolean ranOut = false;
			if (flash > 0)
			{
				flash--;
			}
			for (Iterator<Map.Entry<Long, Boolean>> it = ready.entrySet().iterator(); it.hasNext(); )
			{
				Map.Entry<Long, Boolean> wreck = it.next();
				Boolean now = inReach.get(wreck.getKey());
				if (now == null)
				{
					// A scene reload hides a wreck for a tick or two; sailing away drops it.
					if (missing.merge(wreck.getKey(), 1, Integer::sum) > GRACE_TICKS)
					{
						missing.remove(wreck.getKey());
						it.remove();
					}
					continue;
				}
				missing.remove(wreck.getKey());
				ranOut |= wreck.getValue() && !now;
				wreck.setValue(now);
			}
			if (salvaged)
			{
				inReach.forEach(ready::putIfAbsent);
			}
			if (ready.isEmpty())
			{
				flash = 0;
			}
			else if (ranOut)
			{
				flash = FLASH_TICKS;
			}
			return ranOut;
		}
	}

	private static void addWrecks(List<Highlight> result, WorldView sea, int level)
	{
		Tile[][][] scene = sea.getScene().getTiles();
		int plane = sea.getPlane();
		if (plane < 0 || plane >= scene.length)
		{
			return;
		}
		Set<TileObject> checked = Collections.newSetFromMap(new IdentityHashMap<>());
		for (Tile[] row : scene[plane])
		{
			if (row == null)
			{
				continue;
			}
			for (Tile tile : row)
			{
				GameObject[] objects = tile == null ? null : tile.getGameObjects();
				if (objects == null)
				{
					continue;
				}
				for (GameObject object : objects)
				{
					int required = object == null ? 0 : wreckLevel(object.getId());
					if (required == 0 || !checked.add(object))
					{
						continue;
					}
					boolean locked = level < required;
					Color color = locked ? LOCKED : depletedWreck(object.getId()) ? DEPLETED : READY;
					result.add(new Highlight(null, null, object.getLocalLocation(), SALVAGE_AREA, color,
						locked ? "Lvl " + required : null));
				}
			}
		}
	}

	private void addFacilities(List<Highlight> result, List<String> notices, Set<Integer> present, WorldView boat,
		SkillingToolkitConfig config)
	{
		boolean extractorReady = false;
		Set<TileObject> checked = Collections.newSetFromMap(new IdentityHashMap<>());
		for (Tile[][] plane : boat.getScene().getTiles())
		{
			if (plane == null)
			{
				continue;
			}
			for (Tile[] row : plane)
			{
				if (row == null)
				{
					continue;
				}
				for (Tile tile : row)
				{
					GameObject[] objects = tile == null ? null : tile.getGameObjects();
					if (objects == null)
					{
						continue;
					}
					for (GameObject object : objects)
					{
						if (object == null || !checked.add(object))
						{
							continue;
						}
						// The trim option only exists on the sail while a gust is blowing.
						if (config.sailingTrim() && sail(object.getId()) && object.isOpShown(0))
						{
							result.add(new Highlight(object, null, null, 0, READY, "Trim"));
						}
						else if (config.sailingExtractor() && object.getId() == ObjectID.SAILING_CRYSTAL_EXTRACTOR_ACTIVATED
							&& animation(object) == AnimationID.SAILING_BOATS_CRYSTAL_EXTRACTOR_KANDARIN_EXTRACTED_01)
						{
							extractorReady = true;
							result.add(new Highlight(object, null, null, 0, FACILITY, "Harvest"));
						}
					}
				}
			}
		}
		if (extractorReady)
		{
			present.add(EXTRACTOR_NOTICE);
			if (announced.firstSight(EXTRACTOR_NOTICE))
			{
				notices.add("Your crystal extractor has a crystal mote ready.");
			}
		}
	}

	private void addEncounters(List<Highlight> result, List<String> notices, Set<Integer> present, WorldView sea)
	{
		for (NPC npc : sea.npcs())
		{
			String name = npc == null ? null : encounter(npc.getId());
			if (name == null)
			{
				continue;
			}
			present.add(npc.getIndex());
			result.add(new Highlight(null, npc, null, 0, ENCOUNTER, name));
			if (announced.firstSight(npc.getIndex()))
			{
				notices.add(name + " spotted near your boat.");
			}
		}
	}

	private static int animation(GameObject object)
	{
		Renderable renderable = object.getRenderable();
		if (!(renderable instanceof DynamicObject) || ((DynamicObject) renderable).getAnimation() == null)
		{
			return -1;
		}
		return ((DynamicObject) renderable).getAnimation().getId();
	}

	static boolean lowHealth(int health, int maxHealth)
	{
		return maxHealth > 0 && health > 0 && health * 4 <= maxHealth;
	}

	/** Sail cloth in every size, colour and pattern; the mast is a separate object. */
	static boolean sail(int objectId)
	{
		return objectId >= ObjectID.SAILING_BOAT_SAIL_KANDARIN_1X3_LINEN
			&& objectId <= ObjectID.SAILING_BOAT_SAIL_KANDARIN_3X8_RED
			|| objectId >= ObjectID.SAILING_BOAT_SAIL_KANDARIN_1X3_FREMENNIK
			&& objectId <= ObjectID.SAILING_BOAT_SAIL_KANDARIN_3X8_GHOST
			|| objectId == ObjectID.SAILING_BOAT_SAIL_KANDARIN_3X8_PIRATE;
	}

	/** Sailing level needed to salvage this wreck, or 0 for other objects. */
	static int wreckLevel(int objectId)
	{
		switch (objectId)
		{
			case ObjectID.SAILING_SMALL_SHIPWRECK:
			case ObjectID.SAILING_SMALL_SHIPWRECK_STUMP:
				return 15;
			case ObjectID.SAILING_FISHERMAN_SHIPWRECK:
			case ObjectID.SAILING_FISHERMAN_SHIPWRECK_STUMP:
				return 26;
			case ObjectID.SAILING_BARRACUDA_SHIPWRECK:
			case ObjectID.SAILING_BARRACUDA_SHIPWRECK_STUMP:
				return 35;
			case ObjectID.SAILING_LARGE_SHIPWRECK:
			case ObjectID.SAILING_LARGE_SHIPWRECK_STUMP:
				return 53;
			case ObjectID.SAILING_PIRATE_SHIPWRECK:
			case ObjectID.SAILING_PIRATE_SHIPWRECK_STUMP:
				return 64;
			case ObjectID.SAILING_MERCENARY_SHIPWRECK:
			case ObjectID.SAILING_MERCENARY_SHIPWRECK_STUMP:
				return 73;
			case ObjectID.SAILING_FREMENNIK_SHIPWRECK:
			case ObjectID.SAILING_FREMENNIK_SHIPWRECK_STUMP:
				return 80;
			case ObjectID.SAILING_MERCHANT_SHIPWRECK:
			case ObjectID.SAILING_MERCHANT_SHIPWRECK_STUMP:
				return 87;
			default:
				return 0;
		}
	}

	static boolean depletedWreck(int objectId)
	{
		switch (objectId)
		{
			case ObjectID.SAILING_SMALL_SHIPWRECK_STUMP:
			case ObjectID.SAILING_FISHERMAN_SHIPWRECK_STUMP:
			case ObjectID.SAILING_BARRACUDA_SHIPWRECK_STUMP:
			case ObjectID.SAILING_LARGE_SHIPWRECK_STUMP:
			case ObjectID.SAILING_PIRATE_SHIPWRECK_STUMP:
			case ObjectID.SAILING_MERCENARY_SHIPWRECK_STUMP:
			case ObjectID.SAILING_FREMENNIK_SHIPWRECK_STUMP:
			case ObjectID.SAILING_MERCHANT_SHIPWRECK_STUMP:
				return true;
			default:
				return false;
		}
	}

	/** Name of a random sea encounter worth sailing to, or null. Rescued castaways aboard are not announced again. */
	static String encounter(int npcId)
	{
		switch (npcId)
		{
			case NpcID.SAILING_CHANCE_ENCOUNTERS_RESCUE_MAN1_ADRIFT:
			case NpcID.SAILING_CHANCE_ENCOUNTERS_RESCUE_MAN2_ADRIFT:
			case NpcID.SAILING_CHANCE_ENCOUNTERS_RESCUE_WOMAN1_ADRIFT:
			case NpcID.SAILING_CHANCE_ENCOUNTERS_RESCUE_WOMAN2_ADRIFT:
			case NpcID.SAILING_CHANCE_ENCOUNTERS_RESCUE_WOMAN3_ADRIFT:
			case NpcID.SAILING_CHANCE_ENCOUNTERS_RESCUE_WILSON_ADRIFT:
			case NpcID.SAILING_CHANCE_ENCOUNTERS_RESCUE_DOG1_ADRIFT:
				return "Castaway";
			case NpcID.SAILING_CHANCE_ENCOUNTER_LOST_GOODS_WOOD:
			case NpcID.SAILING_CHANCE_ENCOUNTER_LOST_GOODS_OAK:
			case NpcID.SAILING_CHANCE_ENCOUNTER_LOST_GOODS_TEAK:
			case NpcID.SAILING_CHANCE_ENCOUNTER_LOST_GOODS_MAHOGANY:
			case NpcID.SAILING_CHANCE_ENCOUNTER_LOST_GOODS_CAMPHOR:
			case NpcID.SAILING_CHANCE_ENCOUNTER_LOST_GOODS_IRONWOOD:
				return "Lost shipment";
			case NpcID.SAILING_CHANCE_ENCOUNTER_LOST_GOODS_CASKET_BEGINNER:
			case NpcID.SAILING_CHANCE_ENCOUNTER_LOST_GOODS_CASKET_EASY:
			case NpcID.SAILING_CHANCE_ENCOUNTER_LOST_GOODS_CASKET_MEDIUM:
			case NpcID.SAILING_CHANCE_ENCOUNTER_LOST_GOODS_CASKET_HARD:
			case NpcID.SAILING_CHANCE_ENCOUNTER_LOST_GOODS_CASKET_ELITE:
			case NpcID.SAILING_CHANCE_ENCOUNTER_LOST_GOODS_CASKET_MASTER:
				return "Clue casket";
			case NpcID.SAILING_CHANCE_ENCOUNTER_CLUE_TURTLE:
				return "Clue turtle";
			case NpcID.SAILING_CHANCE_ENCOUNTERS_CLAM_OPEN:
			case NpcID.SAILING_CHANCE_ENCOUNTERS_CLAM_PEARL:
				return "Giant clam";
			case NpcID.SAILING_CHANCE_ENCOUNTERS_GLOW:
				return "Mysterious glow";
			case NpcID.SAILING_CHANCE_ENCOUNTERS_OCEAN_MAN:
				return "Ocean man";
			default:
				return null;
		}
	}

	/** One thing to draw: a boat facility, a sea encounter, or a point with an optional tile area around it. */
	static final class Highlight
	{
		final TileObject object;
		final NPC npc;
		final LocalPoint point;
		final int area;
		final Color color;
		final String label;

		Highlight(TileObject object, NPC npc, LocalPoint point, int area, Color color, String label)
		{
			this.object = object;
			this.npc = npc;
			this.point = point;
			this.area = area;
			this.color = color;
			this.label = label;
		}
	}
}
