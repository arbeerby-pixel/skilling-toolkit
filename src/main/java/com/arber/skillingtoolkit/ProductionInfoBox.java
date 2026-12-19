package com.arber.skillingtoolkit;

import java.awt.Color;
import java.awt.image.BufferedImage;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.ui.overlay.infobox.InfoBox;

final class ProductionInfoBox extends InfoBox
{
	private final ProductionBatch batch;
	private final int material;
	private final String materialName;

	ProductionInfoBox(Plugin plugin, BufferedImage image, ProductionBatch batch, String materialName)
	{
		super(image, plugin);
		this.batch = batch;
		this.materialName = materialName;
		material = batch.material();
	}

	@Override
	public String getTooltip()
	{
		return batch.skill() == null ? null : batch.skill().getName() + ": " + batch.remaining()
			+ " estimated actions left<br>Limiting material: " + materialName;
	}

	boolean matches(int id)
	{
		return material == id;
	}

	@Override
	public String getText()
	{
		if (batch.idle())
		{
			return "Idle";
		}
		int left = batch.remaining();
		return left == 0 ? "Done" : left > 999 ? "999+" : "~" + left;
	}

	@Override
	public Color getTextColor()
	{
		if (batch.idle())
		{
			return new Color(255, 103, 93);
		}
		int left = batch.remaining();
		return left == 0 ? Color.GREEN : left <= 3 ? Color.ORANGE : Color.WHITE;
	}

	@Override
	public String getName()
	{
		return "SKILLING_PRODUCTION_BATCH";
	}
}
