package com.arber.skillingtoolkit;

import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

final class SkillingMinimapOverlay extends Overlay
{
	private final Client client;
	private final SkillingToolkitConfig config;
	private final SkillingToolkitPlugin plugin;

	@Inject
	SkillingMinimapOverlay(Client client, SkillingToolkitConfig config, SkillingToolkitPlugin plugin)
	{
		this.client = client;
		this.config = config;
		this.plugin = plugin;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		boolean dots = config.resourceMinimap();
		if (dots || config.markGrace())
		{
			for (ResourceHighlights.Marker marker : plugin.getResourceMarkers())
			{
				if (marker.icon == 0 || (!dots && marker.icon != ItemID.GRACE))
				{
					continue;
				}
				Point point = Perspective.localToMinimap(client, marker.point);
				if (point != null)
				{
					OverlayUtil.renderMinimapLocation(graphics, point, marker.color);
				}
			}
		}
		if (config.showImplingScanner())
		{
			for (TrackedImpling impling : plugin.getTrackedImplings())
			{
				SkillingToolkitOverlay.renderImplingMinimap(client, config, graphics, impling);
			}
		}
		return null;
	}
}
