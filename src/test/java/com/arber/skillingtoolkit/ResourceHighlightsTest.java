package com.arber.skillingtoolkit;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.AnimationID;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.IndexedObjectSet;
import net.runelite.api.ItemID;
import net.runelite.api.ItemLayer;
import net.runelite.api.MenuEntry;
import net.runelite.api.NPC;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Player;
import net.runelite.api.Scene;
import net.runelite.api.Skill;
import net.runelite.api.Tile;
import net.runelite.api.TileItem;
import net.runelite.api.WallObject;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.ObjectID;
import net.runelite.client.game.FishingSpot;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ResourceHighlightsTest
{
	private final WorldPoint player = new WorldPoint(3200, 3200, 0);
	private final WorldPoint water = player.dx(1);

	@Test
	public void filtersUseLiveResourceTypes()
	{
		for (FishingSpot spot : FishingSpot.values())
		{
			assertTrue(FishingTarget.ALL.matches(FishingSpot.findSpot(spot.getIds()[0])));
			assertFalse(FishingTarget.OFF.matches(spot));
		}
		assertFalse(FishingTarget.ALL.matches(null));
		assertFalse(FishingTarget.SHARK.matches(FishingSpot.LOBSTER));
		assertTrue(FishingTarget.SHARK.matches(FishingSpot.SHARK));
		assertEquals(ItemID.IRON_ORE, MiningTarget.IRON.iconFor(ObjectID.IRONROCK2));
		assertEquals(0, MiningTarget.GOLD.iconFor(ObjectID.IRONROCK1));
		assertEquals(0, MiningTarget.ALL.iconFor(ObjectID.AMETHYSTROCK_EMPTY));
		assertEquals(WoodcuttingTarget.MAPLE, WoodcuttingTarget.identify("Maple tree", new String[]{null, "Chop down"}));
		assertEquals(WoodcuttingTarget.OFF, WoodcuttingTarget.identify("Maple tree", new String[]{"Inspect"}));
		assertEquals(WoodcuttingTarget.OFF, WoodcuttingTarget.identify("Tree stump", new String[]{"Chop"}));
	}

	@Test
	public void markOfGraceShowsRemainingTimeAndClearsAfterPickup()
	{
		ResourceScene scene = new ResourceScene();
		scene.settings.put("miningTarget", MiningTarget.OFF);
		scene.settings.put("markGrace", true);
		List<TileItem> ground = new ArrayList<>();
		scene.tiles[0][2][3] = stub(Tile.class, Map.of("getGroundItems", ground,
			"getItemLayer", stub(ItemLayer.class, Map.of()), "getLocalLocation", new LocalPoint(320, 448)));
		ground.add(stub(TileItem.class, Map.of("getId", ItemID.MARK_OF_GRACE, "getOwnership", TileItem.OWNERSHIP_OTHER)));
		assertNull(scene.next());
		ground.add(stub(TileItem.class, Map.of("getId", ItemID.MARK_OF_GRACE, "getOwnership", TileItem.OWNERSHIP_SELF,
			"getDespawnTime", 110)));
		assertEquals("Mark 1:00", scene.next().label);
		ground.clear();
		assertNull(scene.next());
		ground.add(stub(TileItem.class, Map.of("getId", ItemID.MARK_OF_GRACE, "getOwnership", TileItem.OWNERSHIP_SELF,
			"getDespawnTime", -1)));
		assertEquals("Mark of Grace", scene.next().label);
		scene.settings.put("markGrace", false);
		assertNull(scene.next());
	}

	@Test
	public void stationsKeepTheNearestOfEachTypeAndRespectSettings()
	{
		ResourceScene scene = new ResourceScene();
		scene.settings.put("miningTarget", MiningTarget.OFF);
		scene.settings.put("smithingAnvils", true);
		scene.station(0, ObjectID.ANVIL);
		scene.station(3, ObjectID.ANVIL);
		scene.station(4, ObjectID.FURNACE);
		assertEquals(3, scene.next().point.getSceneY());
		scene.tiles[0][2][3] = null;
		assertEquals(0, scene.next().point.getSceneY());
		scene.settings.put("smithingAnvils", false);
		scene.settings.put("smithingFurnaces", true);
		assertEquals(ItemID.STEEL_BAR, scene.next().icon);
		assertEquals(Workstation.RANGE, Workstation.identify(-1, stub(ObjectComposition.class,
			Map.of("getName", "Cooking range", "getActions", new String[]{"Cook"}))));
		assertEquals(Workstation.NONE, Workstation.identify(-1, stub(ObjectComposition.class,
			Map.of("getName", "Broken furnace", "getActions", new String[]{"Repair"}))));
	}

	@Test
	public void wintertodtClearsBrazierMarkerOnceLit()
	{
		ResourceScene scene = new ResourceScene();
		scene.settings.put("miningTarget", MiningTarget.OFF);
		scene.station(3, ObjectID.WINT_BRAZIER_BROKEN);
		assertNull(scene.next());
		scene.settings.put("wintertodtBraziers", true);
		assertEquals("Broken", scene.next().label);
		scene.station(3, ObjectID.WINT_BRAZIER);
		assertEquals("Unlit", scene.next().label);
		scene.station(3, ObjectID.WINT_BRAZIER_LIT);
		assertNull(scene.next());
	}

	@Test
	public void inventoryWarningRequiresGatheringAndNewlyFilledBag()
	{
		SkillingToolkitConfig config = stub(SkillingToolkitConfig.class, Map.of(
			"fishingTarget", FishingTarget.LOBSTER, "miningTarget", MiningTarget.OFF));
		ResourceHighlights tracker = new ResourceHighlights();
		tracker.gainedXp(Skill.FISHING, config);
		assertFalse(tracker.inventoryFull(28));
		tracker.clear();
		assertFalse(tracker.inventoryFull(27));
		tracker.gainedXp(Skill.MINING, config);
		assertFalse(tracker.inventoryFull(28));
		assertFalse(tracker.inventoryFull(27));
		tracker.gainedXp(Skill.FISHING, config);
		for (int tick = 0; tick < 5; tick++)
		{
			assertTrue(tracker.inventoryFull(28));
		}
		assertFalse(tracker.inventoryFull(28));
		tracker.inventoryFull(27);
		tracker.gainedXp(Skill.FISHING, config);
		assertTrue(tracker.inventoryFull(28));
		assertFalse(tracker.inventoryFull(27));
	}

	@Test
	public void respawnOnlyAfterDepletionAndReadyOnlyAfterReturn()
	{
		ResourceScene scene = new ResourceScene();
		assertEquals(ItemID.IRON_ORE, scene.next().icon);
		scene.timers.onTimer(null);
		scene.timers.onTimer(new Object[]{0, "bad", 1, 0, 0, 2});
		scene.timers.onTimer(scene.timer(10, ObjectID.ROCKS1, 100));
		scene.tiles[0][2][3] = null;
		assertNull(scene.next());
		scene.iron();
		scene.next();
		scene.timers.onTimer(scene.timer(3, ObjectID.ROCKS1, 10));
		scene.timers.onTimer(scene.timer(3, ObjectID.ROCKS1, 100));
		scene.tiles[0][2][3] = null;
		assertEquals("6s", scene.next().label);
		assertEquals("6s", scene.next().label);
		assertEquals("5s", scene.next().label);
		for (int i = 0; i < 7; i++)
		{
			scene.next();
		}
		assertNull(scene.next());
		scene.iron();
		assertEquals("Ready", scene.next().label);
		// Fast rocks can deplete again while the previous ready highlight is visible.
		scene.timers.onTimer(scene.timer(3, ObjectID.ROCKS1, 6));
		scene.tiles[0][2][3] = null;
		assertEquals("4s", scene.next().label);
		scene.iron();
		for (int i = 0; i < 5; i++)
		{
			assertEquals("Ready", scene.next().label);
		}
		assertNull(scene.next().label);
	}

	@Test
	public void changingFilterOrLeavingSceneDiscardsOldClocks()
	{
		ResourceScene scene = new ResourceScene();
		scene.next();
		scene.timers.onTimer(scene.timer(3, ObjectID.ROCKS1, 100));
		scene.tiles[0][2][3] = null;
		assertEquals("1:00", scene.next().label);
		scene.settings.put("miningTarget", MiningTarget.COPPER);
		assertNull(scene.next());
		scene.settings.put("miningTarget", MiningTarget.IRON);
		assertNull(scene.next());
		scene.iron();
		scene.next();
		scene.timers.onTimer(scene.timer(3, ObjectID.ROCKS1, 100));
		scene.tracker.clear();
		scene.tiles[0][2][3] = null;
		assertNull(scene.next());
	}

	@Test
	public void motherlodeWaitsForPayDirtAndUsesThePlayersFloor()
	{
		for (boolean upstairs : new boolean[]{true, false})
		{
			ResourceScene scene = new ResourceScene();
			if (upstairs)
			{
				for (int[] row : scene.heights[0])
				{
					java.util.Arrays.fill(row, -550);
				}
			}
			scene.settings.put("miningTarget", MiningTarget.MOTHERLODE);
			scene.tiles[0][2][3] = stub(Tile.class, Map.of("getWallObject", stub(WallObject.class,
				Map.of("getId", ObjectID.MOTHERLODE_ORE_LEFT, "getLocalLocation", new LocalPoint(320, 448)))));
			scene.next();
			scene.click("Mine", ObjectID.MOTHERLODE_ORE_LEFT);
			scene.tracker.gainedXp(Skill.MINING, scene.config);
			assertNull(scene.next().label);
			scene.timers.payDirtReceived();
			assertEquals(upstairs ? "~38s" : "~26s", scene.next().label);
			scene.next();
			scene.timers.payDirtReceived();
			assertEquals(upstairs ? "~37s" : "~24s", scene.next().label);
			scene.timers.onTimer(scene.timer(3, ObjectID.MOTHERLODE_DEPLETED_LEFT, 100));
			scene.tiles[0][2][3] = null;
			assertEquals("1:00", scene.next().label);
		}
	}

	@Test
	public void nearestOnlyKeepsTheSelectedVeinAndOneRespawn()
	{
		ResourceScene scene = new ResourceScene();
		scene.settings.put("nearestResourceOnly", true);
		scene.settings.put("miningTarget", MiningTarget.MOTHERLODE);
		for (int y : new int[]{1, 3})
		{
			scene.tiles[0][2][y] = stub(Tile.class, Map.of("getWallObject", stub(WallObject.class,
				Map.of("getId", ObjectID.MOTHERLODE_ORE_LEFT, "getLocalLocation", new LocalPoint(320, y * 128 + 64)))));
		}
		assertEquals(1, scene.next().point.getSceneY());
		scene.click("Mine", ObjectID.MOTHERLODE_ORE_LEFT);
		scene.timers.payDirtReceived();
		assertEquals(3, scene.next().point.getSceneY());
		for (int y : new int[]{1, 3})
		{
			scene.timers.onTimer(scene.timer(y, ObjectID.MOTHERLODE_DEPLETED_LEFT, 100));
			scene.tiles[0][2][y] = null;
		}
		assertEquals("1:00", scene.next().label);
		scene.settings.put("nearestResourceOnly", false);
		scene.tracker.update(scene.client, scene.config, false);
		assertEquals(2, scene.tracker.markers().size());
	}

	@Test
	public void nearbyClocksDoNotCoverEachOther()
	{
		Graphics2D graphics = new BufferedImage(200, 200, BufferedImage.TYPE_INT_ARGB).createGraphics();
		try
		{
			List<Rectangle> labels = new ArrayList<>();
			net.runelite.api.Point point = new net.runelite.api.Point(100, 120);
			Rectangle first = SkillingToolkitOverlay.reserveLabel(graphics.getFontMetrics(), point, "~1:14", labels);
			Rectangle next = SkillingToolkitOverlay.reserveLabel(graphics.getFontMetrics(), point, "8s", labels);
			assertFalse(first.intersects(next));
			assertTrue(next.y < first.y);
		}
		finally
		{
			graphics.dispose();
		}
	}

	@Test
	public void oakClockWaitsForChoppingAndUsesTheMultiTileAnchor()
	{
		ResourceScene scene = new ResourceScene();
		scene.settings.put("woodcuttingTarget", WoodcuttingTarget.OAK);
		scene.tiles[0][2][3] = scene.tiles[0][3][3] = stub(Tile.class, Map.of("getGameObjects", new GameObject[]{
			stub(GameObject.class, Map.of("getId", ObjectID.OAKTREE, "getPlane", 0, "getLocalLocation", new LocalPoint(384, 512),
				"getSceneMinLocation", new net.runelite.api.Point(2, 3), "sizeX", 2, "sizeY", 2))}));
		scene.next();
		scene.click("Chop down", ObjectID.OAKTREE);
		assertNull(scene.next().label);
		scene.local.put("getAnimation", AnimationID.WOODCUTTING_RUNE);
		assertEquals("~27s", scene.next().label);
		scene.click("Chop down", ObjectID.OAKTREE);
		scene.next();
		assertEquals("~26s", scene.next().label);
		scene.local.put("getAnimation", -1);
		scene.next();
		scene.next();
		assertNull(scene.next().label);
		scene.timers.onTimer(scene.timer(3, ObjectID.OAKTREE_STUMP, 14));
		scene.tiles[0][2][3] = scene.tiles[0][3][3] = null;
		ResourceHighlights.Marker timer = scene.next();
		assertEquals("9s", timer.label);
		assertEquals(new LocalPoint(384, 512), timer.point);
		assertEquals(2, timer.width);
		scene.settings.put("woodcuttingTimers", false);
		assertNull(scene.next());
	}

	private final class ResourceScene
	{
		final ResourceHighlights tracker = new ResourceHighlights();
		final ResourceTimers timers = tracker.timers;
		final Tile[][][] tiles = new Tile[1][8][8];
		final int[][][] heights = new int[4][9][9];
		final WorldView view = stub(WorldView.class, Map.of("getPlane", 0, "getScene", stub(Scene.class, Map.of("getTiles", tiles)),
			"getTileHeights", heights, "getTileSettings", new byte[4][8][8],
			"getBaseX", 3198, "getBaseY", 3198, "getSizeX", 8, "getSizeY", 8, "getId", WorldView.TOPLEVEL));
		final Map<String, Object> local = new HashMap<>(Map.of("getWorldLocation", player, "getLocalLocation", new LocalPoint(320, 320),
			"getWorldView", view, "getAnimation", -1));
		final Client client = stub(Client.class, Map.of("getTopLevelWorldView", view, "getWorldView", view, "getTickCount", 10,
			"getLocalPlayer", stub(Player.class, local), "getObjectDefinition",
			stub(ObjectComposition.class, Map.of("getName", "Oak", "getActions", new String[]{"Chop down"}))));
		final Map<String, Object> settings = new HashMap<>(Map.of("fishingTarget", FishingTarget.OFF,
			"woodcuttingTarget", WoodcuttingTarget.OAK, "miningTarget", MiningTarget.IRON,
			"nearestResourceOnly", false, "resourceReady", true, "miningTimers", true, "woodcuttingTimers", true, "gatheringFull", false));
		final SkillingToolkitConfig config = stub(SkillingToolkitConfig.class, settings);

		ResourceScene()
		{
			iron();
		}

		void iron()
		{
			settings.put("woodcuttingTarget", WoodcuttingTarget.OFF);
			station(3, ObjectID.IRONROCK1);
		}

		void station(int y, int id)
		{
			tiles[0][2][y] = stub(Tile.class, Map.of("getGameObjects", new GameObject[]{
				stub(GameObject.class, Map.of("getId", id, "getPlane", 0, "sizeX", 1, "sizeY", 1,
					"getLocalLocation", new LocalPoint(320, y * 128 + 64)))}));
		}

		ResourceHighlights.Marker next()
		{
			tracker.update(client, config, false);
			assertTrue(tracker.markers().size() <= 1);
			return tracker.markers().isEmpty() ? null : tracker.markers().get(0);
		}

		void click(String option, int id)
		{
			timers.click(view, new MenuOptionClicked(stub(MenuEntry.class, Map.of("getOption", option,
				"getIdentifier", id, "getWorldViewId", WorldView.TOPLEVEL, "getParam0", 2, "getParam1", 3))));
		}

		Object[] timer(int sceneY, int id, int ticks)
		{
			return new Object[]{0, (3200 << 14) | (3198 + sceneY), id, 0, 0, ticks};
		}
	}

	@Test
	public void onlyActiveSpotWarnsAndWarningExpires()
	{
		ResourceHighlights.FishingWatch watch = new ResourceHighlights.FishingWatch();
		FishingTarget target = FishingTarget.ALL;
		assertNull(watch.update(player, null, Set.of(water), false, target));
		assertNull(watch.update(player, null, Set.of(), false, target));
		assertNull(watch.update(player, water, Set.of(water, player.dy(1)), true, target));
		assertNull(watch.update(player, water, Set.of(water), true, target));
		for (int tick = 0; tick < 5; tick++)
		{
			assertEquals(water, watch.update(player, null, Set.of(), false, target));
		}
		assertNull(watch.update(player, null, Set.of(), false, target));
		watch.update(player, water, Set.of(water), true, target);
		assertNull(watch.update(player.dx(8), null, Set.of(), false, target));
		watch.update(player, water, Set.of(water), true, target);
		assertNull(watch.update(player, null, Set.of(), false, FishingTarget.SHARK));
	}

	@Test
	public void loadedSceneUpdatesWithoutDuplicateOrStaleMarkers()
	{
		List<NPC> spots = new ArrayList<>();
		LocalPoint origin = new LocalPoint(320, 320);
		NPC spot = stub(NPC.class, Map.of("getId", FishingSpot.SHARK.getIds()[0],
			"getWorldLocation", water, "getLocalLocation", origin.dx(128)));
		spots.add(spot);
		spots.add(spot);
		spots.add(stub(NPC.class, Map.of("getId", FishingSpot.SHARK.getIds()[0],
			"getWorldLocation", player.dx(4), "getLocalLocation", origin.dx(512))));
		spots.add(stub(NPC.class, Map.of("getId", FishingSpot.LOBSTER.getIds()[0])));
		Tile[][][] tiles = new Tile[1][8][8];
		GameObject tree = stub(GameObject.class, Map.of("getId", 1, "getPlane", 0,
			"getLocalLocation", origin.dy(128), "sizeX", 2, "sizeY", 2));
		WallObject vein = stub(WallObject.class, Map.of("getId", ObjectID.MOTHERLODE_ORE_LEFT,
			"getLocalLocation", origin.dx(-128)));
		tiles[0][1][2] = stub(Tile.class, Map.of("getWallObject", vein));
		tiles[0][2][3] = tiles[0][3][3] = stub(Tile.class, Map.of("getGameObjects", new GameObject[]{tree}));
		ObjectComposition oak = stub(ObjectComposition.class, Map.of("getName", "Oak", "getActions", new String[]{"Chop down"}));
		WorldView view = stub(WorldView.class, Map.of("getPlane", 0, "getScene", stub(Scene.class, Map.of("getTiles", tiles)),
			"getBaseX", 3198, "getBaseY", 3198, "getSizeX", 8, "getSizeY", 8, "getId", WorldView.TOPLEVEL,
			"npcs", stub(IndexedObjectSet.class, Map.of("iterator", spots))));
		Map<String, Object> local = new HashMap<>(Map.of("getWorldLocation", player, "getLocalLocation", origin,
			"getWorldView", view, "getAnimation", -1));
		Client client = stub(Client.class, Map.of("getTopLevelWorldView", view,
			"getLocalPlayer", stub(Player.class, local), "getObjectDefinition", oak));
		Map<String, Object> settings = new HashMap<>(Map.of("fishingTarget", FishingTarget.SHARK,
			"woodcuttingTarget", WoodcuttingTarget.OAK, "miningTarget", MiningTarget.MOTHERLODE,
			"nearestResourceOnly", false, "fishingMoved", true));
		settings.put("miningTimers", false);
		settings.put("woodcuttingTimers", false);
		settings.put("gatheringFull", false);
		SkillingToolkitConfig config = stub(SkillingToolkitConfig.class, settings);
		ResourceHighlights tracker = new ResourceHighlights();
		tracker.update(client, config, false);
		assertEquals(4, tracker.markers().size());
		settings.put("nearestResourceOnly", true);
		tracker.update(client, config, false);
		assertEquals(3, tracker.markers().size());
		assertEquals(origin.dx(128), tracker.markers().get(0).point);
		assertEquals(ItemID.PAYDIRT, tracker.markers().get(1).icon);
		assertEquals(ItemID.OAK_LOGS, tracker.markers().get(2).icon);
		assertEquals(2, tracker.markers().get(2).width);
		tracker.rememberSpot(spot, FishingTarget.SHARK);
		local.put("getAnimation", 621);
		tracker.update(client, config, false);
		assertEquals(new Color(255, 231, 82), tracker.markers().get(0).color);
		tiles[0][1][2] = stub(Tile.class, Map.of("getWallObject",
			stub(WallObject.class, Map.of("getId", ObjectID.MOTHERLODE_DEPLETED_LEFT))));
		tiles[0][2][3] = tiles[0][3][3] = null;
		spots.clear();
		tracker.update(client, config, false);
		assertEquals(1, tracker.markers().size());
		assertEquals(0, tracker.markers().get(0).icon);
		assertEquals(origin.dx(128), tracker.markers().get(0).point);
		tracker.clear();
		assertTrue(tracker.markers().isEmpty());
	}

	private static <T> T stub(Class<T> type, Map<String, ?> values)
	{
		return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) ->
		{
			Object value = values.get(method.getName());
			if (type == SkillingToolkitConfig.class && method.getReturnType() == boolean.class && value == null)
			{
				return false;
			}
			return "iterator".equals(method.getName()) ? ((List<?>) value).iterator() : value;
		}));
	}

	@Test
	public void markerPaintsTransparentTileAndVisibleIcon()
	{
		BufferedImage canvas = new BufferedImage(80, 80, BufferedImage.TYPE_INT_ARGB);
		BufferedImage icon = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
		icon.setRGB(0, 0, Color.ORANGE.getRGB());
		Graphics2D graphics = canvas.createGraphics();
		try
		{
			Polygon tile = new Polygon(new int[]{10, 40, 70, 40}, new int[]{50, 30, 50, 70}, 4);
			SkillingToolkitOverlay.drawHighlight(graphics, tile, Color.CYAN);
			SkillingToolkitOverlay.drawIcon(graphics, icon, Color.CYAN, new Rectangle(27, 6, 26, 22));
			assertEquals(0, canvas.getRGB(1, 1));
			assertEquals(42, canvas.getRGB(40, 50) >>> 24);
			assertEquals(Color.ORANGE.getRGB(), canvas.getRGB(40, 15));
		}
		finally
		{
			graphics.dispose();
		}
	}

	@Test
	public void onlyActionableCropsWarn()
	{
		assertEquals("Dead", SkillingToolkitPlugin.cropWarning("Dead herbs", new String[]{"Clear", "Inspect"}));
		assertEquals("Diseased", SkillingToolkitPlugin.cropWarning("Diseased oak", new String[]{"Prune"}));
		assertEquals("Diseased", SkillingToolkitPlugin.cropWarning("Diseased hops", new String[]{"Cure"}));
		assertNull(SkillingToolkitPlugin.cropWarning("Herbs", new String[]{"Pick", "Inspect"}));
		assertNull(SkillingToolkitPlugin.cropWarning("Dead tree", new String[]{"Chop down"}));
	}
}
