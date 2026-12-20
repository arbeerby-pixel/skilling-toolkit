package com.arber.skillingtoolkit;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.function.Function;
import net.runelite.api.Skill;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.ui.overlay.infobox.InfoBox;
import net.runelite.client.util.QuantityFormatter;

final class ProductionInfoBox extends InfoBox
{
	private final ProductionBatch batch;
	private final int material;
	private final String materialName;
	private final Function<Skill, SkillProgress.Snapshot> progress;

	ProductionInfoBox(Plugin plugin, BufferedImage image, ProductionBatch batch, String materialName,
		Function<Skill, SkillProgress.Snapshot> progress)
	{
		super(image, plugin);
		this.batch = batch;
		this.materialName = materialName;
		this.progress = progress;
		material = batch.material();
	}

	@Override
	public String getTooltip()
	{
		return batch.skill() == null ? null : batch.skill().getName() + ": " + batch.remaining()
			+ " estimated actions left<br>Limiting material: " + materialName
			+ progressLines(batch.remaining(), progress.apply(batch.skill()));
	}

	/** What the supplies left are worth in XP, and whether they reach the next level. */
	static String progressLines(int remaining, SkillProgress.Snapshot progress)
	{
		if (remaining <= 0 || progress == null || !progress.known() || progress.xpPerAction <= 0)
		{
			return "";
		}
		String worth = "<br>About " + QuantityFormatter.formatNumber(remaining * progress.xpPerAction) + " xp left in these supplies";
		long needed = progress.actionsLeft();
		if (needed < 0 || progress.level() >= 99)
		{
			return worth;
		}
		int next = progress.level() + 1;
		return worth + (needed <= remaining
			? "<br>Level " + next + " after " + needed + " more"
			: "<br>Level " + next + " needs " + (needed - remaining) + " more than you carry");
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
