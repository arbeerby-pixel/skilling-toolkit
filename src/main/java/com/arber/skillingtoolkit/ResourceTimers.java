package com.arber.skillingtoolkit;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.runelite.api.AnimationID;
import net.runelite.api.Client;
import net.runelite.api.Constants;
import net.runelite.api.ItemID;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.MenuOptionClicked;

/** Match game timer messages to previously seen, selected resources, not just a generic stump/rock ID. */
final class ResourceTimers
{
	private static final Color RESPAWN = new Color(119, 207, 255);
	private static final Color READY = new Color(77, 255, 128);
	private static final Color ACTIVE = new Color(255, 216, 79);
	private static final Color ENDING = new Color(255, 125, 68);
	private static final int READY_TICKS = 5;
	private final Map<WorldPoint, Node> nearby = new HashMap<>();
	private final Map<WorldPoint, Respawn> waiting = new HashMap<>();
	private int tick;
	private WorldPoint target;
	private int clickedAt;
	private int lastSwing;
	private int finish;
	private int payDirtTick = -1;

	void clear()
	{
		nearby.clear();
		waiting.clear();
		target = null;
		payDirtTick = -1;
	}

	void beginTick()
	{
		tick++;
	}

	void observe(WorldPoint anchor, ResourceHighlights.Marker marker, int objectId, WoodcuttingTarget tree)
	{
		nearby.put(anchor, new Node(marker, objectId, tree, tick));
		if (anchor.equals(target))
		{
			marker.prioritize();
		}
	}

	void onTimer(Object[] args)
	{
		// ADD_OVERLAYTIMER_LOC supplies the scene coordinate and duration in game ticks.
		if (nearby.isEmpty() || args == null || args.length < 6
			|| !(args[1] instanceof Integer) || !(args[2] instanceof Integer) || !(args[5] instanceof Integer))
		{
			return;
		}
		WorldPoint anchor = WorldPoint.fromCoord((int) args[1]);
		Node node = nearby.get(anchor);
		int duration = (int) args[5];
		if (node == null || duration <= 0 || duration > 6000 || (int) args[2] == node.id)
		{
			return;
		}
		Respawn existing = waiting.get(anchor);
		if (existing == null || existing.readyUntil != Integer.MAX_VALUE)
		{
			waiting.put(anchor, new Respawn(node, tick + 1 + duration));
		}
	}

	void click(WorldView view, MenuOptionClicked event)
	{
		if (nearby.isEmpty() || view == null || event.getMenuEntry().getWorldViewId() != view.getId())
		{
			return;
		}
		String action = event.getMenuOption();
		boolean mine = "Mine".equalsIgnoreCase(action);
		if (!mine && !"Chop down".equalsIgnoreCase(action) && !"Chop".equalsIgnoreCase(action))
		{
			return;
		}
		WorldPoint point = WorldPoint.fromScene(view, event.getParam0(), event.getParam1(), view.getPlane());
		Node node = nearby.get(point);
		if (node == null || node.id != event.getId() || (mine ? node.marker.icon != ItemID.PAYDIRT
			: node.tree == null || node.tree.cuttingTicks == 0))
		{
			target = null;
			return;
		}
		if (!point.equals(target))
		{
			target = point;
			finish = 0;
		}
		clickedAt = tick;
	}

	void payDirtReceived()
	{
		payDirtTick = tick;
	}

	void update(Client client, Player player, SkillingToolkitConfig config, List<ResourceHighlights.Marker> result)
	{
		// Keep one previous scan: some clients change the object just before the timer script fires.
		nearby.values().removeIf(node -> node.seen < tick - 1);
		updateActive(client, player);
		if (waiting.isEmpty())
		{
			return;
		}
		boolean nearest = config.nearestResourceOnly();
		List<ResourceHighlights.Marker> trees = new ArrayList<>();
		List<ResourceHighlights.Marker> rocks = new ArrayList<>();
		WorldPoint origin = player.getWorldLocation();
		Iterator<Map.Entry<WorldPoint, Respawn>> it = waiting.entrySet().iterator();
		while (it.hasNext())
		{
			Map.Entry<WorldPoint, Respawn> entry = it.next();
			WorldPoint anchor = entry.getKey();
			Respawn respawn = entry.getValue();
			int distance = anchor.distanceTo(origin);
			if (distance > ResourceHighlights.RADIUS
				|| !respawn.original.enabled(config) || tick > respawn.end + READY_TICKS)
			{
				it.remove();
				continue;
			}
			Node live = nearby.get(anchor);
			if (live != null && live.seen == tick)
			{
				if (!respawn.gone)
				{
					// An unrelated script on the same square must not create a future timer.
					if (tick > respawn.original.seen + 2)
					{
						it.remove();
					}
					continue;
				}
				if (!config.resourceReady() || live.marker.icon != respawn.original.marker.icon || tick >= respawn.readyUntil)
				{
					it.remove();
					continue;
				}
				if (respawn.readyUntil == Integer.MAX_VALUE)
				{
					respawn.readyUntil = tick + READY_TICKS;
				}
				if (live.marker.label == null)
				{
					live.marker.label = "Ready";
					live.marker.color = READY;
				}
				continue;
			}
			if (respawn.readyUntil != Integer.MAX_VALUE)
			{
				it.remove();
				continue;
			}
			respawn.gone = true;
			int left = respawn.end - tick;
			if (left > 0)
			{
				ResourceHighlights.Marker original = respawn.original.marker;
				ResourceHighlights.Marker timer = new ResourceHighlights.Marker(original.point, RESPAWN, 0,
					distance, original.width, original.height);
				timer.label = format(left);
				ResourceHighlights.include(respawn.original.tree == null ? rocks : trees, timer, nearest);
			}
		}
		result.addAll(rocks);
		result.addAll(trees);
	}

	private void updateActive(Client client, Player player)
	{
		if (target == null)
		{
			return;
		}
		Node node = nearby.get(target);
		if (node == null || node.seen != tick || (finish == 0 && tick - clickedAt > 20))
		{
			target = null;
			return;
		}
		ResourceHighlights.Marker marker = node.marker;
		int dx = player.getWorldLocation().getX() - target.getX();
		int dy = player.getWorldLocation().getY() - target.getY();
		if (dx < -1 || dy < -1 || dx > marker.width || dy > marker.height)
		{
			if (finish != 0)
			{
				target = null;
			}
			return;
		}
		if (node.tree != null)
		{
			if (chopping(player.getAnimation()))
			{
				lastSwing = tick;
				if (finish == 0)
				{
					finish = tick + node.tree.cuttingTicks;
				}
			}
			else if (finish != 0 && tick - lastSwing > 2)
			{
				target = null;
				return;
			}
		}
		else if (finish == 0 && payDirtTick == tick - 1 && payDirtTick >= clickedAt)
		{
			// Motherlode veins last 23-27s downstairs and 36-40s upstairs after the first pay-dirt.
			boolean upstairs = Perspective.getTileHeight(client, player.getLocalLocation(), 0) < -490;
			finish = tick + (upstairs ? 63 : 42);
		}
		if (finish > tick)
		{
			marker.label = "~" + format(finish - tick);
			marker.color = finish - tick <= 8 ? ENDING : ACTIVE;
		}
	}

	static String format(int ticks)
	{
		int seconds = (ticks * Constants.GAME_TICK_LENGTH + 999) / 1000;
		return seconds < 60 ? seconds + "s" : seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
	}

	private static boolean chopping(int animation)
	{
		switch (animation)
		{
			case AnimationID.WOODCUTTING_BRONZE:
			case AnimationID.WOODCUTTING_IRON:
			case AnimationID.WOODCUTTING_STEEL:
			case AnimationID.WOODCUTTING_BLACK:
			case AnimationID.WOODCUTTING_MITHRIL:
			case AnimationID.WOODCUTTING_ADAMANT:
			case AnimationID.WOODCUTTING_RUNE:
			case AnimationID.WOODCUTTING_GILDED:
			case AnimationID.WOODCUTTING_DRAGON:
			case AnimationID.WOODCUTTING_DRAGON_OR:
			case AnimationID.WOODCUTTING_INFERNAL:
			case AnimationID.WOODCUTTING_3A_AXE:
			case AnimationID.WOODCUTTING_CRYSTAL:
			case AnimationID.WOODCUTTING_TRAILBLAZER:
			case AnimationID.WOODCUTTING_2H_BRONZE:
			case AnimationID.WOODCUTTING_2H_IRON:
			case AnimationID.WOODCUTTING_2H_STEEL:
			case AnimationID.WOODCUTTING_2H_BLACK:
			case AnimationID.WOODCUTTING_2H_MITHRIL:
			case AnimationID.WOODCUTTING_2H_ADAMANT:
			case AnimationID.WOODCUTTING_2H_RUNE:
			case AnimationID.WOODCUTTING_2H_DRAGON:
			case AnimationID.WOODCUTTING_2H_CRYSTAL:
			case AnimationID.WOODCUTTING_2H_CRYSTAL_INACTIVE:
			case AnimationID.WOODCUTTING_2H_3A:
				return true;
			default:
				return false;
		}
	}

	private static final class Node
	{
		final ResourceHighlights.Marker marker;
		final int id;
		final WoodcuttingTarget tree;
		final int seen;

		Node(ResourceHighlights.Marker marker, int id, WoodcuttingTarget tree, int seen)
		{
			this.marker = marker;
			this.id = id;
			this.tree = tree;
			this.seen = seen;
		}

		boolean enabled(SkillingToolkitConfig config)
		{
			return tree == null ? config.miningTimers() && config.miningTarget().iconFor(id) != 0
				: config.woodcuttingTimers() && (config.woodcuttingTarget() == WoodcuttingTarget.ALL
				|| config.woodcuttingTarget() == tree);
		}
	}

	private static final class Respawn
	{
		final Node original;
		final int end;
		boolean gone;
		int readyUntil = Integer.MAX_VALUE;

		Respawn(Node original, int end)
		{
			this.original = original;
			this.end = end;
		}
	}
}
