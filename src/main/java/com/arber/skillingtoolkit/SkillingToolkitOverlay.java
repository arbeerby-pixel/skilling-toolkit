package com.arber.skillingtoolkit;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.ItemID;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.Player;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;
import net.runelite.client.ui.overlay.outline.ModelOutlineRenderer;

class SkillingToolkitOverlay extends Overlay
{
	private static final int PROTECTION_CHECK_SIZE = 28;
	private static final int PROTECTION_CHECK_SHARED_PATCH_Z_OFFSET = 50;
	private static final int PROTECTION_CHECK_SOLO_Z_OFFSET = 42;
	private static final int PROTECTION_CHECK_SHARED_PATCH_X_OFFSET = 24;
	private static final int PROTECTION_CHECK_SHARED_PATCH_Y_OFFSET = -4;
	private static final int PATCH_TIMER_Z_OFFSET = 76;
	private static final int PATCH_TIMER_BOX_HORIZONTAL_PADDING = 5;
	private static final int PATCH_TIMER_BOX_VERTICAL_PADDING = 2;
	private static final int PATCH_TIMER_BOX_RADIUS = 5;
	private static final int COMPOST_MARKER_MERGE_DISTANCE = 5;
	private static final Color PROTECTION_CHECK_COLOR = new Color(60, 255, 90);
	private static final Color PROTECTION_CHECK_SHADOW = new Color(0, 0, 0, 190);
	private static final Color PATCH_TIMER_COLOR = new Color(255, 220, 80);
	private static final Color PATCH_TIMER_BACKGROUND = new Color(24, 20, 15, 180);
	private static final Color PATCH_TIMER_BORDER = new Color(255, 220, 80, 140);
	private static final Color IMPLING_ALERT_COLOR = new Color(255, 55, 55);
	private static final Color IMPLING_PATH_COLOR = new Color(255, 200, 65, 210);
	private static final Color IMPLING_PATH_SHADOW = new Color(0, 0, 0, 190);
	private static final Color IMPLING_LAST_SEEN_TEXT = new Color(210, 210, 210, 180);
	private static final Color IMPLING_LAST_SEEN_FILL = new Color(255, 200, 65, 35);
	private static final Color IMPLING_LAST_SEEN_OUTLINE = new Color(255, 200, 65, 130);
	private static final Color IMPLING_BOX_BACKGROUND = new Color(18, 18, 18, 205);
	private static final Color IMPLING_BOX_BORDER = new Color(190, 135, 35, 220);
	private static final Color IMPLING_BOX_TITLE = new Color(255, 170, 0);
	private static final Color IMPLING_BOX_TEXT = new Color(240, 235, 220);
	private static final int IMPLING_BOX_X = 8;
	private static final int IMPLING_BOX_Y = 44;
	private static final int IMPLING_BOX_PADDING = 7;
	private static final int IMPLING_BOX_ROW_HEIGHT = 15;
	private static final int IMPLING_BOX_SWATCH_SIZE = 8;
	private static final long IMPLING_PULSE_MILLIS = 450L;

	private final Client client;
	private final SkillingToolkitConfig config;
	private final SkillingToolkitPlugin plugin;
	private final ItemManager itemManager;
	private final ModelOutlineRenderer outlines;
	private BufferedImage compostIcon;
	private BufferedImage needsCompostIcon;
	private BufferedImage protectionCheckIcon;

	@Inject
	private SkillingToolkitOverlay(Client client, SkillingToolkitConfig config, SkillingToolkitPlugin plugin, ItemManager itemManager,
		ModelOutlineRenderer outlines)
	{
		this.client = client;
		this.config = config;
		this.plugin = plugin;
		this.itemManager = itemManager;
		this.outlines = outlines;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!plugin.getResourceMarkers().isEmpty())
		{
			renderResources(graphics);
		}

		if (!plugin.getSailingHighlights().isEmpty())
		{
			renderSailing(graphics);
		}

		// A wreck being salvaged ran out: pulse the whole game view red.
		if (plugin.isWreckAlert() && (System.currentTimeMillis() / 350L) % 2L == 0L)
		{
			graphics.setColor(new Color(255, 40, 30, 80));
			graphics.fillRect(0, 0, client.getCanvasWidth(), client.getCanvasHeight());
		}

		if (config.showPatchTimers())
		{
			for (PatchTimer timer : plugin.getPatchTimers())
			{
				renderPatchTimer(graphics, timer);
			}
		}

		if (config.showCompostIndicator() && plugin.shouldRenderOwnCompostIndicators())
		{
			Set<WorldPoint> renderedCompostMarkers = new HashSet<>();
			for (Map.Entry<WorldPoint, CompostPatch> entry : plugin.getCompostedPatches().entrySet())
			{
				WorldPoint patchPoint = entry.getKey();
				if (!hasNearbyMarker(renderedCompostMarkers, patchPoint))
				{
					renderPatch(graphics, entry.getValue());
					renderedCompostMarkers.add(patchPoint);
				}
			}

			if (config.showNeedsCompostIcon())
			{
				for (WorldPoint patchPoint : plugin.getNeedsCompostPatches())
				{
					if (!hasNearbyMarker(renderedCompostMarkers, patchPoint))
					{
						renderCompostIcon(graphics, patchPoint, getNeedsCompostIcon());
						renderedCompostMarkers.add(patchPoint);
					}
				}
			}
		}

		if (config.showCropProtectionIndicator())
		{
			for (WorldPoint patchPoint : plugin.getProtectedPatches().keySet())
			{
				renderProtectedPatch(graphics, patchPoint);
			}
		}

		if (config.showBirdhouseSeedIndicator())
		{
			for (WorldPoint birdhousePoint : plugin.getSeededBirdhouses())
			{
				renderBirdhouseSeeded(graphics, birdhousePoint);
			}
		}

		if (config.showCropWarnings())
		{
			for (Map.Entry<WorldPoint, String> entry : plugin.getCropWarnings().entrySet())
			{
				LocalPoint point = LocalPoint.fromWorld(client, entry.getKey());
				if (point != null)
				{
					String label = entry.getValue();
					Point location = Perspective.getCanvasTextLocation(client, graphics, point, label, 120);
					if (location != null)
					{
						renderTimerBox(graphics, location, label, "Dead".equals(label) ? new Color(255, 104, 85) : PATCH_TIMER_COLOR);
					}
				}
			}
		}

		if (config.showImplingScanner())
		{
			renderImplingScanner(graphics);
		}

		return null;
	}

	static boolean hasNearbyMarker(Set<WorldPoint> renderedMarkers, WorldPoint candidate)
	{
		for (WorldPoint marker : renderedMarkers)
		{
			if (marker.getPlane() == candidate.getPlane()
				&& marker.distanceTo(candidate) <= COMPOST_MARKER_MERGE_DISTANCE)
			{
				FarmingPatch first = FarmingPatch.nearestTo(marker, 3);
				FarmingPatch second = FarmingPatch.nearestTo(candidate, 3);
				if (first != null && second != null && first != second)
				{
					continue;
				}
				return true;
			}
		}

		return false;
	}

	private void renderResources(Graphics2D graphics)
	{
		boolean icons = config.resourceIcons();
		boolean outline = config.resourceOutline();
		Graphics2D layer = (Graphics2D) graphics.create();
		try
		{
			layer.setFont(FontManager.getRunescapeBoldFont());
			List<Rectangle> drawn = new ArrayList<>();
			// Reserve timer space first so a neighbouring item badge can't obscure it.
			for (ResourceHighlights.Marker marker : plugin.getResourceMarkers())
			{
				if (marker.label == null)
				{
					continue;
				}
				Point text = Perspective.getCanvasTextLocation(client, layer, marker.point, marker.label, marker.labelHeight);
				if (text != null)
				{
					Rectangle box = reserveLabel(layer.getFontMetrics(), text, marker.label, drawn);
					if (box != null)
					{
						renderTimerBox(layer, new Point(text.getX(), box.y + layer.getFontMetrics().getAscent()
							+ PATCH_TIMER_BOX_VERTICAL_PADDING - 1), marker.label, marker.color);
					}
				}
			}
			for (ResourceHighlights.Marker marker : plugin.getResourceMarkers())
			{
				if (marker.label != null && marker.icon == 0)
				{
					continue;
				}
				Polygon tile = Perspective.getCanvasTileAreaPoly(client, marker.point, marker.width, marker.height, -1, 0);
				if (tile == null)
				{
					continue;
				}
				if (outline && marker.object != null)
				{
					outlines.drawOutline(marker.object, 2, marker.color, 1);
				}
				else
				{
					drawHighlight(layer, tile, marker.color);
				}
				if (marker.icon == 0)
				{
					Point text = Perspective.getCanvasTextLocation(client, layer, marker.point, "Moved", 40);
					if (text != null)
					{
						OverlayUtil.renderTextLocation(layer, text, "Moved", marker.color);
					}
				}
				else if (icons && marker.label == null)
				{
					Rectangle bounds = tile.getBounds();
					Rectangle badge = new Rectangle((int) bounds.getCenterX() - 13, bounds.y - 24, 26, 22);
					if (drawn.stream().noneMatch(badge::intersects))
					{
						drawn.add(badge);
						drawIcon(layer, itemManager.getImage(marker.icon), marker.color, badge);
					}
				}
			}
		}
		finally
		{
			layer.dispose();
		}
	}

	private void renderSailing(Graphics2D graphics)
	{
		Graphics2D layer = (Graphics2D) graphics.create();
		try
		{
			layer.setFont(FontManager.getRunescapeBoldFont());
			for (SailingHelper.Highlight highlight : plugin.getSailingHighlights())
			{
				Shape shape = null;
				Point text = null;
				String label = highlight.label;
				if (highlight.npc != null)
				{
					shape = highlight.npc.getConvexHull();
					text = highlight.npc.getCanvasTextLocation(layer, label, highlight.npc.getLogicalHeight() + 60);
				}
				else if (highlight.object != null)
				{
					shape = highlight.object instanceof GameObject
						? ((GameObject) highlight.object).getConvexHull() : highlight.object.getCanvasTilePoly();
					text = highlight.object.getCanvasTextLocation(layer, label, 160);
				}
				else
				{
					shape = highlight.area > 0 ? Perspective.getCanvasTileAreaPoly(client, highlight.point, highlight.area) : null;
					text = label == null ? null
						: Perspective.getCanvasTextLocation(client, layer, highlight.point, label, highlight.area > 0 ? 60 : 300);
				}
				if (shape == null && highlight.area > 0)
				{
					renderAreaEdge(layer, highlight);
				}
				if (shape != null)
				{
					// A salvage area covers most of the screen, so it only gets a faint fill.
					Color color = highlight.color;
					Color fill = new Color(color.getRed(), color.getGreen(), color.getBlue(), highlight.area > 0 ? 16 : 42);
					OverlayUtil.renderPolygon(layer, shape, color, fill, new BasicStroke(1.6f));
				}
				if (label != null && text != null)
				{
					renderTimerBox(layer, text, label, highlight.color);
				}
			}
		}
		finally
		{
			layer.dispose();
		}
	}

	/** Inside a salvage area a corner is behind the camera and the outline cannot be drawn whole. */
	private void renderAreaEdge(Graphics2D graphics, SailingHelper.Highlight highlight)
	{
		int half = highlight.area / 2;
		graphics.setColor(highlight.color);
		graphics.setStroke(new BasicStroke(1.2f));
		for (int x = -half; x <= half; x++)
		{
			for (int y = -half; y <= half; y++)
			{
				if (Math.abs(x) != half && Math.abs(y) != half)
				{
					continue;
				}
				Shape tile = Perspective.getCanvasTilePoly(client,
					highlight.point.plus(x * Perspective.LOCAL_TILE_SIZE, y * Perspective.LOCAL_TILE_SIZE));
				if (tile != null)
				{
					graphics.draw(tile);
				}
			}
		}
	}

	static Rectangle reserveLabel(FontMetrics metrics, Point text, String label, List<Rectangle> drawn)
	{
		Rectangle box = timerBounds(metrics, text, label);
		for (int attempt = 0; attempt < 3; attempt++)
		{
			if (drawn.stream().noneMatch(box::intersects))
			{
				drawn.add(box);
				return box;
			}
			box.y -= box.height + 2;
		}
		return null;
	}

	static void drawHighlight(Graphics2D graphics, Polygon tile, Color color)
	{
		Color fill = new Color(color.getRed(), color.getGreen(), color.getBlue(), 42);
		OverlayUtil.renderPolygon(graphics, tile, color, fill, new BasicStroke(1.6f));
	}

	static void drawIcon(Graphics2D graphics, BufferedImage image, Color color, Rectangle badge)
	{
		graphics.setColor(new Color(14, 17, 18, 194));
		graphics.fillRoundRect(badge.x, badge.y, badge.width, badge.height, 6, 6);
		graphics.setColor(color);
		graphics.drawRoundRect(badge.x, badge.y, badge.width, badge.height, 6, 6);
		graphics.drawImage(image, badge.x + 1, badge.y + 1, badge.width - 2, badge.height - 2, null);
	}

	private void renderPatch(Graphics2D graphics, CompostPatch patch)
	{
		if (config.showCompostIcon())
		{
			renderCompostIcon(graphics, patch.getWorldPoint(), getCompostIcon());
		}
	}

	private void renderCompostIcon(Graphics2D graphics, WorldPoint worldPoint, BufferedImage icon)
	{
		if (icon == null)
		{
			return;
		}

		WorldView worldView = client.getTopLevelWorldView();
		if (worldView == null)
		{
			return;
		}

		LocalPoint localPoint = LocalPoint.fromWorld(worldView, worldPoint);
		if (localPoint == null)
		{
			return;
		}

		OverlayUtil.renderImageLocation(client, graphics, localPoint, icon, worldPoint.getPlane());
	}

	private void renderProtectedPatch(Graphics2D graphics, WorldPoint patchPoint)
	{
		if (!plugin.shouldRenderProtectedPatch(patchPoint))
		{
			return;
		}

		LocalPoint localPoint = LocalPoint.fromWorld(client, patchPoint);
		if (localPoint == null)
		{
			return;
		}

		BufferedImage icon = getProtectionCheckIcon();
		boolean hasCompostMarker = plugin.getCompostedPatches().containsKey(patchPoint)
			|| plugin.getNeedsCompostPatches().contains(patchPoint);
		boolean useSharedPatchOffset = hasCompostMarker || plugin.isAllotmentPatch(patchPoint);
		int zOffset = useSharedPatchOffset
			? PROTECTION_CHECK_SHARED_PATCH_Z_OFFSET
			: PROTECTION_CHECK_SOLO_Z_OFFSET;
		Point iconLocation = Perspective.getCanvasImageLocation(client, localPoint, icon, zOffset);
		if (iconLocation != null)
		{
			if (useSharedPatchOffset)
			{
				iconLocation = new Point(
					iconLocation.getX() + PROTECTION_CHECK_SHARED_PATCH_X_OFFSET,
					iconLocation.getY() + PROTECTION_CHECK_SHARED_PATCH_Y_OFFSET
				);
			}

			OverlayUtil.renderImageLocation(graphics, iconLocation, icon);
		}
	}

	private void renderPatchTimer(Graphics2D graphics, PatchTimer timer)
	{
		String text = timer.formatRemaining(System.currentTimeMillis());
		if (text.isEmpty())
		{
			return;
		}

		LocalPoint localPoint = LocalPoint.fromWorld(client, timer.getWorldPoint());
		if (localPoint == null)
		{
			return;
		}

		Font previousFont = graphics.getFont();
		graphics.setFont(FontManager.getRunescapeFont());
		Point textLocation = Perspective.getCanvasTextLocation(client, graphics, localPoint, text, PATCH_TIMER_Z_OFFSET);
		if (textLocation != null)
		{
			renderTimerBox(graphics, textLocation, text, PATCH_TIMER_COLOR);
		}
		graphics.setFont(previousFont);
	}

	private static Rectangle timerBounds(FontMetrics metrics, Point textLocation, String text)
	{
		int textWidth = metrics.stringWidth(text);
		int textHeight = metrics.getAscent();
		int boxWidth = textWidth + PATCH_TIMER_BOX_HORIZONTAL_PADDING * 2;
		int boxHeight = textHeight + PATCH_TIMER_BOX_VERTICAL_PADDING * 2;
		int boxX = textLocation.getX() - PATCH_TIMER_BOX_HORIZONTAL_PADDING;
		int boxY = textLocation.getY() - metrics.getAscent() - PATCH_TIMER_BOX_VERTICAL_PADDING + 1;
		return new Rectangle(boxX, boxY, boxWidth, boxHeight);
	}

	private void renderTimerBox(Graphics2D graphics, Point textLocation, String text, Color color)
	{
		Rectangle bounds = timerBounds(graphics.getFontMetrics(), textLocation, text);
		Object previousAntialiasing = graphics.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		RoundRectangle2D box = new RoundRectangle2D.Float(
			bounds.x,
			bounds.y,
			bounds.width,
			bounds.height,
			PATCH_TIMER_BOX_RADIUS,
			PATCH_TIMER_BOX_RADIUS
		);
		graphics.setColor(PATCH_TIMER_BACKGROUND);
		graphics.fill(box);
		graphics.setColor(PATCH_TIMER_BORDER);
		graphics.draw(box);
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, previousAntialiasing);

		OverlayUtil.renderTextLocation(graphics, textLocation, text, color);
	}

	private void renderBirdhouseSeeded(Graphics2D graphics, WorldPoint birdhousePoint)
	{
		LocalPoint localPoint = LocalPoint.fromWorld(client, birdhousePoint);
		if (localPoint == null)
		{
			return;
		}

		BufferedImage icon = getProtectionCheckIcon();
		Point iconLocation = Perspective.getCanvasImageLocation(client, localPoint, icon, PROTECTION_CHECK_SOLO_Z_OFFSET);
		if (iconLocation != null)
		{
			OverlayUtil.renderImageLocation(graphics, iconLocation, icon);
		}
	}

	private void renderImplingScanner(Graphics2D graphics)
	{
		List<TrackedImpling> implings = plugin.getTrackedImplings();
		if (implings.isEmpty())
		{
			return;
		}

		TrackedImpling nearest = getNearestImpling(implings);
		if (config.showImplingPath() && nearest != null)
		{
			renderImplingPath(graphics, nearest);
		}

		for (TrackedImpling impling : implings)
		{
			renderImpling(graphics, impling);
		}

		if (config.showImplingFinderBox())
		{
			renderImplingFinderBox(graphics, implings);
		}
	}

	private TrackedImpling getNearestImpling(List<TrackedImpling> implings)
	{
		for (TrackedImpling impling : implings)
		{
			if (impling.isNearest())
			{
				return impling;
			}
		}

		return null;
	}

	private void renderImpling(Graphics2D graphics, TrackedImpling impling)
	{
		if (!impling.isLive())
		{
			renderLastSeenImpling(graphics, impling);
			return;
		}

		Color color = impling.getType().getColor();
		if (impling.isNearest() && config.flashImplingTarget() && isImplingPulseVisible())
		{
			color = IMPLING_ALERT_COLOR;
		}

		String label = impling.getType().getDisplayName();
		if (impling.isNearest())
		{
			label += " " + impling.getDistance();
		}

		OverlayUtil.renderActorOverlay(graphics, impling.getNpc(), label, color);
	}

	private void renderLastSeenImpling(Graphics2D graphics, TrackedImpling impling)
	{
		LocalPoint localPoint = LocalPoint.fromWorld(client, impling.getWorldPoint());
		if (localPoint == null)
		{
			return;
		}

		java.awt.Polygon tilePoly = Perspective.getCanvasTilePoly(client, localPoint);
		if (tilePoly != null)
		{
			OverlayUtil.renderPolygon(graphics, tilePoly, IMPLING_LAST_SEEN_OUTLINE, IMPLING_LAST_SEEN_FILL, new BasicStroke(1));
		}

		String label = impling.getType().getDisplayName() + " last";
		Point textLocation = Perspective.getCanvasTextLocation(client, graphics, localPoint, label, 0);
		if (textLocation != null)
		{
			OverlayUtil.renderTextLocation(graphics, textLocation, label, IMPLING_LAST_SEEN_TEXT);
		}
	}

	static void renderImplingMinimap(Client client, SkillingToolkitConfig config, Graphics2D graphics, TrackedImpling impling)
	{
		Point minimapLocation = null;
		if (impling.isLive() && impling.getNpc() != null)
		{
			minimapLocation = impling.getNpc().getMinimapLocation();
		}
		else
		{
			LocalPoint localPoint = LocalPoint.fromWorld(client, impling.getWorldPoint());
			if (localPoint != null)
			{
				minimapLocation = Perspective.localToMinimap(client, localPoint);
			}
		}

		if (minimapLocation == null)
		{
			return;
		}

		Color color = impling.isLive() ? impling.getType().getColor() : IMPLING_LAST_SEEN_OUTLINE;
		if (impling.isNearest() && impling.isLive() && config.flashImplingTarget() && isImplingPulseVisible())
		{
			color = IMPLING_ALERT_COLOR;
		}

		OverlayUtil.renderMinimapLocation(graphics, minimapLocation, color);
	}

	private void renderImplingPath(Graphics2D graphics, TrackedImpling impling)
	{
		Player player = client.getLocalPlayer();
		if (player == null)
		{
			return;
		}

		LocalPoint playerPoint = player.getLocalLocation();
		LocalPoint implingPoint = impling.isLive() && impling.getNpc() != null
			? impling.getNpc().getLocalLocation()
			: LocalPoint.fromWorld(client, impling.getWorldPoint());
		if (playerPoint == null || implingPoint == null)
		{
			return;
		}

		Point from = Perspective.localToCanvas(client, playerPoint, client.getPlane());
		Point to = Perspective.localToCanvas(client, implingPoint, impling.getWorldPoint().getPlane());
		if (from == null || to == null)
		{
			return;
		}

		Stroke previousStroke = graphics.getStroke();
		graphics.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.setColor(IMPLING_PATH_SHADOW);
		graphics.drawLine(from.getX(), from.getY(), to.getX(), to.getY());
		graphics.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.setColor(IMPLING_PATH_COLOR);
		graphics.drawLine(from.getX(), from.getY(), to.getX(), to.getY());
		graphics.fillOval(to.getX() - 4, to.getY() - 4, 8, 8);
		graphics.setStroke(previousStroke);
	}

	private void renderImplingFinderBox(Graphics2D graphics, List<TrackedImpling> implings)
	{
		Map<ImplingType, int[]> rows = new EnumMap<>(ImplingType.class);
		for (TrackedImpling impling : implings)
		{
			int[] values = rows.computeIfAbsent(impling.getType(), ignored -> new int[] {0, 0, Integer.MAX_VALUE});
			if (impling.isLive())
			{
				values[0]++;
			}
			else
			{
				values[1]++;
			}
			values[2] = Math.min(values[2], impling.getDistance());
		}

		Font previousFont = graphics.getFont();
		graphics.setFont(FontManager.getRunescapeFont());
		FontMetrics metrics = graphics.getFontMetrics();
		int titleWidth = metrics.stringWidth("Implings nearby");
		int width = titleWidth + IMPLING_BOX_PADDING * 2;
		for (Map.Entry<ImplingType, int[]> entry : rows.entrySet())
		{
			String rowText = formatImplingBoxRow(entry.getKey(), entry.getValue());
			width = Math.max(width, metrics.stringWidth(rowText) + IMPLING_BOX_PADDING * 2 + IMPLING_BOX_SWATCH_SIZE + 5);
		}

		int height = IMPLING_BOX_PADDING * 2 + metrics.getAscent() + 4 + rows.size() * IMPLING_BOX_ROW_HEIGHT;
		graphics.setColor(IMPLING_BOX_BACKGROUND);
		graphics.fillRoundRect(IMPLING_BOX_X, IMPLING_BOX_Y, width, height, 6, 6);
		graphics.setColor(IMPLING_BOX_BORDER);
		graphics.drawRoundRect(IMPLING_BOX_X, IMPLING_BOX_Y, width, height, 6, 6);

		int textX = IMPLING_BOX_X + IMPLING_BOX_PADDING;
		int textY = IMPLING_BOX_Y + IMPLING_BOX_PADDING + metrics.getAscent();
		drawShadowedText(graphics, "Implings nearby", textX, textY, IMPLING_BOX_TITLE);
		textY += IMPLING_BOX_ROW_HEIGHT + 2;

		for (Map.Entry<ImplingType, int[]> entry : rows.entrySet())
		{
			ImplingType type = entry.getKey();
			graphics.setColor(type.getColor());
			graphics.fillRect(textX, textY - metrics.getAscent() + 3, IMPLING_BOX_SWATCH_SIZE, IMPLING_BOX_SWATCH_SIZE);
			drawShadowedText(
				graphics,
				formatImplingBoxRow(type, entry.getValue()),
				textX + IMPLING_BOX_SWATCH_SIZE + 5,
				textY,
				IMPLING_BOX_TEXT);
			textY += IMPLING_BOX_ROW_HEIGHT;
		}

		graphics.setFont(previousFont);
	}

	private String formatImplingBoxRow(ImplingType type, int[] values)
	{
		String state = values[0] > 0
			? values[0] + " live"
			: values[1] + " seen";
		if (values[0] > 0 && values[1] > 0)
		{
			state += " +" + values[1];
		}

		return type.getDisplayName() + " " + state + " - " + values[2] + "t";
	}

	private void drawShadowedText(Graphics2D graphics, String text, int x, int y, Color color)
	{
		graphics.setColor(Color.BLACK);
		graphics.drawString(text, x + 1, y + 1);
		graphics.setColor(color);
		graphics.drawString(text, x, y);
	}

	private static boolean isImplingPulseVisible()
	{
		return (System.currentTimeMillis() / IMPLING_PULSE_MILLIS) % 2L == 0L;
	}

	private BufferedImage getCompostIcon()
	{
		if (compostIcon == null)
		{
			compostIcon = itemManager.getImage(ItemID.BOTTOMLESS_COMPOST_BUCKET_22997);
		}

		return compostIcon;
	}

	private BufferedImage getNeedsCompostIcon()
	{
		if (needsCompostIcon == null)
		{
			BufferedImage icon = getCompostIcon();
			if (icon != null)
			{
				needsCompostIcon = createGrayscaleImage(icon);
			}
		}

		return needsCompostIcon;
	}

	private BufferedImage getProtectionCheckIcon()
	{
		if (protectionCheckIcon == null)
		{
			protectionCheckIcon = createProtectionCheckIcon();
		}

		return protectionCheckIcon;
	}

	private BufferedImage createGrayscaleImage(BufferedImage source)
	{
		BufferedImage image = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < source.getHeight(); y++)
		{
			for (int x = 0; x < source.getWidth(); x++)
			{
				int argb = source.getRGB(x, y);
				int alpha = (argb >>> 24) & 0xFF;
				int red = (argb >>> 16) & 0xFF;
				int green = (argb >>> 8) & 0xFF;
				int blue = argb & 0xFF;
				int gray = (red * 30 + green * 59 + blue * 11) / 100;
				image.setRGB(x, y, (alpha << 24) | (gray << 16) | (gray << 8) | gray);
			}
		}

		return image;
	}

	private BufferedImage createProtectionCheckIcon()
	{
		BufferedImage image = new BufferedImage(PROTECTION_CHECK_SIZE, PROTECTION_CHECK_SIZE, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = image.createGraphics();
		try
		{
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			graphics.setStroke(new BasicStroke(8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			graphics.setColor(PROTECTION_CHECK_SHADOW);
			graphics.drawLine(6, 15, 12, 21);
			graphics.drawLine(12, 21, 23, 7);

			graphics.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			graphics.setColor(PROTECTION_CHECK_COLOR);
			graphics.drawLine(6, 15, 12, 21);
			graphics.drawLine(12, 21, 23, 7);
		}
		finally
		{
			graphics.dispose();
		}

		return image;
	}
}
