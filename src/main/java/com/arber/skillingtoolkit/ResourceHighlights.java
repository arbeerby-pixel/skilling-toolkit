package com.arber.skillingtoolkit;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.AnimationID;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.InventoryID;
import net.runelite.api.ItemContainer;
import net.runelite.api.NPC;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.Skill;
import net.runelite.api.Tile;
import net.runelite.api.TileItem;
import net.runelite.api.TileObject;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.SpotanimID;
import net.runelite.client.game.FishingSpot;

/** Rebuild only the enabled layers on game ticks, never during a render pass. */
final class ResourceHighlights
{
	static final int RADIUS = 12;
	private static final Color WATER = new Color(65, 216, 255);
	private static final Color ROCK = new Color(255, 180, 62);
	private static final Color TREE = new Color(114, 226, 130);
	private static final Color FISHING = new Color(255, 231, 82);
	private static final Color DANGER = new Color(255, 89, 73);
	private final Map<Integer, WoodcuttingTarget> treeTypes = new HashMap<>();
	private final Map<Integer, Workstation> stationTypes = new HashMap<>();
	private final FishingWatch watch = new FishingWatch();
	final ResourceTimers timers = new ResourceTimers();
	private int lastSlots = -1;
	private int fullTicks;
	private int gatherTicks;
	private List<Marker> markers = Collections.emptyList();
	private WorldPoint approachedSpot;
	private int approachTicks;

	void rememberSpot(NPC npc, FishingTarget filter)
	{
		approachedSpot = filter.matches(FishingSpot.findSpot(npc.getId())) ? npc.getWorldLocation() : null;
		approachTicks = 12;
	}

	List<Marker> markers()
	{
		return markers;
	}

	void clear()
	{
		markers = Collections.emptyList();
		approachedSpot = null;
		watch.clear();
		treeTypes.clear();
		stationTypes.clear();
		timers.clear();
		lastSlots = -1;
		fullTicks = 0;
		gatherTicks = 0;
	}

	void gainedXp(Skill skill, SkillingToolkitConfig config)
	{
		if ((skill == Skill.MINING && config.miningTarget() != MiningTarget.OFF)
			|| (skill == Skill.WOODCUTTING && config.woodcuttingTarget() != WoodcuttingTarget.OFF)
			|| (skill == Skill.FISHING && config.fishingTarget() != FishingTarget.OFF))
		{
			gatherTicks = 3;
		}
	}

	void update(Client client, SkillingToolkitConfig config, boolean storageOpen)
	{
		FishingTarget fish = config.fishingTarget();
		MiningTarget ores = config.miningTarget();
		WoodcuttingTarget trees = config.woodcuttingTarget();
		EnumSet<Workstation> stations = Workstation.enabled(config);
		boolean grace = config.markGrace();
		boolean scan = ores != MiningTarget.OFF || trees != WoodcuttingTarget.OFF || !stations.isEmpty() || grace
			|| config.wintertodtBraziers();
		Player player = client.getLocalPlayer();
		WorldView view = client.getTopLevelWorldView();
		if (player == null || view == null || player.getWorldView() != view
			|| (fish == FishingTarget.OFF && !scan))
		{
			clear();
			return;
		}

		boolean nearest = config.nearestResourceOnly();
		List<Marker> result = new ArrayList<>();
		if (fish != FishingTarget.OFF)
		{
			addSpots(result, view, player, fish, nearest, config.fishingMoved());
		}
		else
		{
			approachedSpot = null;
			watch.clear();
		}
		boolean rockTimers = ores != MiningTarget.OFF && config.miningTimers();
		boolean treeTimers = trees != WoodcuttingTarget.OFF && config.woodcuttingTimers();
		timers.beginTick();
		if (scan)
		{
			addObjects(result, client, view, player, config, stations, grace);
		}
		if (rockTimers || treeTimers)
		{
			timers.update(client, player, config, result);
		}
		else
		{
			timers.clear();
		}
		ItemContainer bag = !storageOpen && config.gatheringFull() ? client.getItemContainer(InventoryID.INVENTORY) : null;
		if (inventoryFull(bag == null ? -1 : bag.count()))
		{
			Marker full = new Marker(player.getLocalLocation(), DANGER, 0, 0);
			full.label = "Inventory full";
			full.labelHeight = 230;
			result.add(full);
		}
		markers = result;
	}

	boolean inventoryFull(int slots)
	{
		if (slots != 28)
		{
			fullTicks = 0;
		}
		else if (lastSlots >= 0 && lastSlots < 28 && gatherTicks > 0)
		{
			fullTicks = 5;
		}
		lastSlots = slots;
		gatherTicks = Math.max(0, gatherTicks - 1);
		if (fullTicks == 0)
		{
			return false;
		}
		fullTicks--;
		return true;
	}

	private void addSpots(List<Marker> result, WorldView view, Player player, FishingTarget filter,
		boolean nearest, boolean warn)
	{
		WorldPoint origin = player.getWorldLocation();
		Set<WorldPoint> seen = new HashSet<>();
		List<Marker> spots = new ArrayList<>();
		boolean fishing = isFishingAnimation(player.getAnimation());
		WorldPoint selected = null;
		if (player.getInteracting() instanceof NPC)
		{
			NPC target = (NPC) player.getInteracting();
			if (filter.matches(FishingSpot.findSpot(target.getId())) && origin.distanceTo(target.getWorldLocation()) <= 1
				&& player.getAnimation() != -1)
			{
				selected = target.getWorldLocation();
			}
		}
		// The client can clear the interaction before the cast animation starts.
		if (selected == null && fishing && approachedSpot != null && origin.distanceTo(approachedSpot) <= 1)
		{
			selected = approachedSpot;
		}
		if (approachedSpot != null && (--approachTicks <= 0 || selected != null))
		{
			approachedSpot = null;
		}
		if (selected == null && fishing && watch.active != null && origin.distanceTo(watch.active) <= 1)
		{
			selected = watch.active;
		}
		for (NPC npc : view.npcs())
		{
			FishingSpot spot = FishingSpot.findSpot(npc.getId());
			if (!filter.matches(spot))
			{
				continue;
			}
			WorldPoint point = npc.getWorldLocation();
			if (point.getPlane() != origin.getPlane() || !seen.add(point))
			{
				continue;
			}
			boolean flyingFish = spot == FishingSpot.MINNOW && npc.hasSpotAnim(SpotanimID.MINNOW_FISHING_FLYINGFISH);
			boolean current = point.equals(selected);
			Color color = flyingFish ? DANGER : current ? FISHING : WATER;
			int priority = current ? -1 : origin.distanceTo(point) + (flyingFish ? 1000 : 0);
			include(spots, new Marker(npc.getLocalLocation(), color, spot.getFishSpriteId(), priority), nearest);
		}
		result.addAll(spots);
		WorldPoint moved = watch.update(origin, selected, seen, fishing || selected != null, filter);
		if (warn && moved != null)
		{
			LocalPoint point = LocalPoint.fromWorld(view, moved);
			if (point != null)
			{
				result.add(new Marker(point, DANGER, 0, 0));
			}
		}
	}

	private static boolean isFishingAnimation(int animation)
	{
		switch (animation)
		{
			case AnimationID.FISHING_NET:
			case AnimationID.FISHING_BIG_NET:
			case AnimationID.FISHING_POLE_CAST:
			case AnimationID.FISHING_CAGE:
			case AnimationID.FISHING_HARPOON:
			case AnimationID.FISHING_BARBTAIL_HARPOON:
			case AnimationID.FISHING_DRAGON_HARPOON:
			case AnimationID.FISHING_DRAGON_HARPOON_OR:
			case AnimationID.FISHING_INFERNAL_HARPOON:
			case AnimationID.FISHING_CRYSTAL_HARPOON:
			case AnimationID.FISHING_TRAILBLAZER_HARPOON:
			case AnimationID.FISHING_OILY_ROD:
			case AnimationID.FISHING_KARAMBWAN:
			case AnimationID.FISHING_BAREHAND:
			case AnimationID.FISHING_PEARL_ROD:
			case AnimationID.FISHING_PEARL_FLY_ROD:
			case AnimationID.FISHING_PEARL_BARBARIAN_ROD:
			case AnimationID.FISHING_PEARL_ROD_2:
			case AnimationID.FISHING_PEARL_FLY_ROD_2:
			case AnimationID.FISHING_PEARL_BARBARIAN_ROD_2:
			case AnimationID.FISHING_PEARL_OILY_ROD:
			case AnimationID.FISHING_BARBARIAN_ROD:
				return true;
			default:
				return false;
		}
	}

	private void addObjects(List<Marker> result, Client client, WorldView view, Player player,
		SkillingToolkitConfig config, Set<Workstation> stations, boolean grace)
	{
		MiningTarget ores = config.miningTarget();
		WoodcuttingTarget trees = config.woodcuttingTarget();
		boolean nearest = config.nearestResourceOnly();
		boolean rockTimers = ores != MiningTarget.OFF && config.miningTimers();
		boolean treeTimers = trees != WoodcuttingTarget.OFF && config.woodcuttingTimers();
		boolean braziers = config.wintertodtBraziers();
		boolean onlyGrace = !braziers && stations.isEmpty() && ores == MiningTarget.OFF && trees == WoodcuttingTarget.OFF;
		Map<Workstation, Marker> closest = new EnumMap<>(Workstation.class);
		Tile[][][] scene = view.getScene().getTiles();
		int plane = view.getPlane();
		if (plane < 0 || plane >= scene.length)
		{
			return;
		}
		LocalPoint origin = player.getLocalLocation();
		int cx = origin.getSceneX();
		int cy = origin.getSceneY();
		List<Marker> rocks = new ArrayList<>();
		List<Marker> wood = new ArrayList<>();
		Set<TileObject> checked = Collections.newSetFromMap(new IdentityHashMap<>());
		for (int x = Math.max(0, cx - RADIUS); x <= cx + RADIUS && x < scene[plane].length; x++)
		{
			Tile[] row = scene[plane][x];
			if (row == null)
			{
				continue;
			}
			for (int y = Math.max(0, cy - RADIUS); y <= cy + RADIUS && y < row.length; y++)
			{
				Tile tile = row[y];
				if (tile == null)
				{
					continue;
				}
				if (grace && tile.getItemLayer() != null)
				{
					addGrace(result, tile, client.getTickCount());
				}
				if (onlyGrace)
				{
					continue;
				}
				if (ores != MiningTarget.OFF && tile.getWallObject() != null)
				{
					addRock(rocks, tile.getWallObject(), ores, origin, nearest, rockTimers, view);
				}
				GameObject[] objects = tile.getGameObjects();
				if (objects == null)
				{
					continue;
				}
				for (GameObject object : objects)
				{
					// Large trees occupy several scene tiles.
					if (object == null || object.getPlane() != plane || !checked.add(object))
					{
						continue;
					}
					if (ores != MiningTarget.OFF)
					{
						addRock(rocks, object, ores, origin, nearest, rockTimers, view);
					}
					if (braziers && (object.getId() == ObjectID.WINT_BRAZIER || object.getId() == ObjectID.WINT_BRAZIER_BROKEN))
					{
						boolean broken = object.getId() == ObjectID.WINT_BRAZIER_BROKEN;
						Marker marker = new Marker(object.getLocalLocation(), broken ? DANGER : ROCK,
							broken ? ItemID.HAMMER : ItemID.TINDERBOX, 0, object.sizeX(), object.sizeY());
						marker.object = object;
						marker.label = broken ? "Broken" : "Unlit";
						marker.labelHeight = 110;
						result.add(marker);
					}
					if (!stations.isEmpty())
					{
						Workstation station = stationType(client, object.getId());
						if (stations.contains(station))
						{
							LocalPoint point = object.getLocalLocation();
							int distance = origin.distanceTo(point);
							if (!closest.containsKey(station) || closest.get(station).priority > distance)
							{
								Marker marker = new Marker(point, Workstation.COLOR, station.icon,
									distance, object.sizeX(), object.sizeY());
								marker.object = object;
								closest.put(station, marker);
							}
						}
					}
					if (trees != WoodcuttingTarget.OFF)
					{
						WoodcuttingTarget type = treeType(client, object.getId());
						if (type != WoodcuttingTarget.OFF && (trees == WoodcuttingTarget.ALL || trees == type))
						{
							LocalPoint point = object.getLocalLocation();
							Marker marker = new Marker(point, TREE, type.icon, origin.distanceTo(point), object.sizeX(), object.sizeY());
							marker.object = object;
							// Only static trees are cached. Player-grown patches transform and have no Forestry timer.
							if (treeTimers && treeTypes.containsKey(object.getId()))
							{
								Point min = object.getSceneMinLocation();
								WorldPoint anchor = WorldPoint.fromScene(view, min.getX(), min.getY(), plane);
								timers.observe(anchor, marker, object.getId(), type);
							}
							include(wood, marker, nearest);
						}
					}
				}
			}
		}
		result.addAll(rocks);
		result.addAll(wood);
		result.addAll(closest.values());
	}

	private void addGrace(List<Marker> result, Tile tile, int tick)
	{
		List<TileItem> items = tile.getGroundItems();
		if (items == null)
		{
			return;
		}
		for (TileItem item : items)
		{
			if (item.getId() == ItemID.GRACE && item.getOwnership() != TileItem.OWNERSHIP_OTHER)
			{
				int left = item.getDespawnTime() - tick;
				boolean timed = left > 0 && left <= 6000;
				Marker mark = new Marker(tile.getLocalLocation(), timed && left <= 50 ? DANGER : FISHING, ItemID.GRACE, 0);
				mark.label = timed ? "Mark " + ResourceTimers.format(left) : "Mark of Grace";
				result.add(mark);
				return;
			}
		}
	}

	private Workstation stationType(Client client, int id)
	{
		Workstation cached = stationTypes.get(id);
		if (cached != null)
		{
			return cached;
		}
		ObjectComposition object = client.getObjectDefinition(id);
		if (object == null)
		{
			return Workstation.NONE;
		}
		if (object.getImpostorIds() != null)
		{
			ObjectComposition active = object.getImpostor();
			return active == null ? Workstation.NONE : Workstation.identify(active.getId(), active);
		}
		Workstation type = Workstation.identify(id, object);
		stationTypes.put(id, type);
		return type;
	}

	private WoodcuttingTarget treeType(Client client, int id)
	{
		WoodcuttingTarget cached = treeTypes.get(id);
		if (cached != null)
		{
			return cached;
		}
		ObjectComposition definition = client.getObjectDefinition(id);
		if (definition == null)
		{
			return WoodcuttingTarget.OFF;
		}
		if (definition.getImpostorIds() != null)
		{
			// A dynamically transformed object can change without a new object ID.
			definition = definition.getImpostor();
			return definition == null ? WoodcuttingTarget.OFF
				: WoodcuttingTarget.identify(definition.getName(), definition.getActions());
		}
		WoodcuttingTarget type = WoodcuttingTarget.identify(definition.getName(), definition.getActions());
		treeTypes.put(id, type);
		return type;
	}

	private void addRock(List<Marker> rocks, TileObject rock, MiningTarget ores, LocalPoint origin, boolean nearest,
		boolean timed, WorldView view)
	{
		int icon = ores.iconFor(rock.getId());
		if (icon > 0)
		{
			LocalPoint point = rock.getLocalLocation();
			Marker marker = new Marker(point, ROCK, icon, origin.distanceTo(point));
			marker.object = rock;
			if (timed)
			{
				timers.observe(WorldPoint.fromScene(view, point.getSceneX(), point.getSceneY(), view.getPlane()),
					marker, rock.getId(), null);
			}
			include(rocks, marker, nearest);
		}
	}

	static void include(List<Marker> layer, Marker marker, boolean nearest)
	{
		if (!nearest || layer.isEmpty())
		{
			layer.add(marker);
		}
		else if (marker.priority < layer.get(0).priority)
		{
			layer.set(0, marker);
		}
	}

	static final class Marker
	{
		final LocalPoint point;
		Color color;
		String label;
		int labelHeight = 55;
		final int icon;
		final int width;
		final int height;
		/** The rock, tree or workstation itself, for the outline style. Fishing spots and ground items have none. */
		TileObject object;
		private int priority;

		void prioritize()
		{
			priority = -1;
		}

		Marker(LocalPoint point, Color color, int icon, int priority)
		{
			this(point, color, icon, priority, 1, 1);
		}

		Marker(LocalPoint point, Color color, int icon, int priority, int width, int height)
		{
			this.point = point;
			this.color = color;
			this.icon = icon;
			this.priority = priority;
			this.width = Math.max(1, width);
			this.height = Math.max(1, height);
		}
	}

	static final class FishingWatch
	{
		private FishingTarget filter;
		private WorldPoint active;
		private WorldPoint warning;
		private int remaining;
		private int idle;

		void clear()
		{
			active = null;
			warning = null;
			idle = 0;
			remaining = 0;
		}

		WorldPoint update(WorldPoint player, WorldPoint selected, Set<WorldPoint> spots, boolean animating, FishingTarget target)
		{
			if (target != filter || (active != null && player.distanceTo(active) > 1)
				|| (warning != null && player.distanceTo(warning) > 1))
			{
				clear();
				filter = target;
			}
			if (selected != null && animating && player.distanceTo(selected) <= 1 && spots.contains(selected))
			{
				clear();
				active = selected;
			}
			else if (active != null && !spots.contains(active))
			{
				warning = active;
				active = null;
				remaining = 5;
			}
			else if (active != null)
			{
				idle = animating ? 0 : idle + 1;
				if (idle > 2)
				{
					clear();
				}
			}
			if (warning != null && (remaining-- <= 0 || spots.contains(warning)))
			{
				warning = null;
			}
			return warning;
		}
	}
}
