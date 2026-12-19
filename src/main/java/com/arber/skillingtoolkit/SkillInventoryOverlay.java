package com.arber.skillingtoolkit;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.InventoryID;
import net.runelite.api.ItemContainer;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.WidgetItem;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.WidgetItemOverlay;

final class SkillInventoryOverlay extends WidgetItemOverlay
{
	private static final Color HERB = new Color(124, 224, 103);
	private static final Color WARNING = new Color(255, 202, 76);
	private static final Color DANGER = new Color(255, 103, 93);
	private static final Color ESSENCE = new Color(113, 226, 255);
	private static final Color BACKGROUND = new Color(12, 12, 12, 212);
	private final Client client;
	private final ItemManager items;
	private final SkillingToolkitConfig config;

	@Inject
	SkillInventoryOverlay(Client client, ItemManager items, SkillingToolkitConfig config)
	{
		this.client = client;
		this.items = items;
		this.config = config;
		showOnInventory();
	}

	@Override
	public void renderItemOverlay(Graphics2D graphics, int itemId, WidgetItem item)
	{
		if (coinPouch(itemId) && config.coinPouchRoom())
		{
			int left = coinLimit(client) - item.getQuantity();
			drawBadge(graphics, item.getCanvasBounds(), left <= 0 ? "Full" : "+" + left,
				left <= 0 ? DANGER : left <= 5 ? WARNING : HERB);
			return;
		}
		int varbit = essenceVarbit(itemId);
		if (varbit >= 0 && config.essencePouches())
		{
			int amount = client.getVarbitValue(varbit);
			boolean repair = degraded(itemId);
			drawBadge(graphics, item.getCanvasBounds(), (repair ? "!" : "") + amount,
				repair ? DANGER : amount == 0 ? WARNING : ESSENCE);
			return;
		}
		if (SkillingToolkitPlugin.getCleanHerbIdForGrimy(itemId) > 0 && config.grimyHerbs())
		{
			Rectangle bounds = item.getCanvasBounds();
			graphics.drawImage(items.getItemOutline(itemId, item.getQuantity(), HERB), bounds.x, bounds.y, null);
			return;
		}
		if (itemId == ItemID.PLANK_SACK && config.plankSackCount())
		{
			int count = PlankSack.count(client);
			drawBadge(graphics, item.getCanvasBounds(), Integer.toString(count), count == 0 ? WARNING : ESSENCE);
			return;
		}
		int string = matchingString(itemId);
		if (string > 0 && config.fletchingStrings())
		{
			ItemContainer bag = client.getItemContainer(InventoryID.INVENTORY);
			if (bag != null && !bag.contains(string))
			{
				Rectangle bounds = item.getCanvasBounds();
				graphics.drawImage(items.getItemOutline(itemId, item.getQuantity(), Color.ORANGE), bounds.x, bounds.y, null);
			}
		}
	}

	static int matchingString(int id)
	{
		switch (id)
		{
			case ItemID.UNSTRUNG_LONGBOW:
			case ItemID.UNSTRUNG_SHORTBOW:
			case ItemID.UNSTRUNG_OAK_SHORTBOW:
			case ItemID.UNSTRUNG_OAK_LONGBOW:
			case ItemID.UNSTRUNG_WILLOW_SHORTBOW:
			case ItemID.UNSTRUNG_WILLOW_LONGBOW:
			case ItemID.UNSTRUNG_MAPLE_SHORTBOW:
			case ItemID.UNSTRUNG_MAPLE_LONGBOW:
			case ItemID.UNSTRUNG_YEW_SHORTBOW:
			case ItemID.UNSTRUNG_YEW_LONGBOW:
			case ItemID.UNSTRUNG_MAGIC_SHORTBOW:
			case ItemID.UNSTRUNG_MAGIC_LONGBOW:
				return ItemID.BOW_STRING;
			case ItemID.XBOWS_CROSSBOW_UNSTRUNG_BRONZE:
			case ItemID.XBOWS_CROSSBOW_UNSTRUNG_BLURITE:
			case ItemID.XBOWS_CROSSBOW_UNSTRUNG_IRON:
			case ItemID.XBOWS_CROSSBOW_UNSTRUNG_STEEL:
			case ItemID.XBOWS_CROSSBOW_UNSTRUNG_MITHRIL:
			case ItemID.XBOWS_CROSSBOW_UNSTRUNG_ADAMANTITE:
			case ItemID.XBOWS_CROSSBOW_UNSTRUNG_RUNITE:
			case ItemID.XBOWS_CROSSBOW_UNSTRUNG_DRAGON:
				return ItemID.XBOWS_CROSSBOW_STRING;
			default:
				return -1;
		}
	}

	static boolean coinPouch(int id)
	{
		return (id >= ItemID.PICKPOCKET_COIN_POUCH_CITIZEN && id <= ItemID.PICKPOCKET_COIN_POUCH_ELF)
			|| id == ItemID.PICKPOCKET_COIN_POUCH_VYRE || id == ItemID.PICKPOCKET_COIN_POUCH_VARLAMORE_WEALTHY
			|| id == ItemID.PICKPOCKET_COIN_POUCH_PIRATE;
	}

	static int coinLimit(Client client)
	{
		if (client.getVarbitValue(VarbitID.ARDOUGNE_DIARY_ELITE_COMPLETE) > 0)
		{
			return 140;
		}
		if (client.getVarbitValue(VarbitID.ARDOUGNE_DIARY_HARD_COMPLETE) > 0)
		{
			return 84;
		}
		return client.getVarbitValue(VarbitID.ARDOUGNE_DIARY_MEDIUM_COMPLETE) > 0 ? 56 : 28;
	}

	static int essenceVarbit(int id)
	{
		switch (id)
		{
			case ItemID.RCU_POUCH_SMALL:
				return VarbitID.SMALL_ESSENCE_POUCH;
			case ItemID.RCU_POUCH_MEDIUM:
			case ItemID.RCU_POUCH_MEDIUM_DEGRADE:
				return VarbitID.MEDIUM_ESSENCE_POUCH;
			case ItemID.RCU_POUCH_LARGE:
			case ItemID.RCU_POUCH_LARGE_DEGRADE:
				return VarbitID.LARGE_ESSENCE_POUCH;
			case ItemID.RCU_POUCH_GIANT:
			case ItemID.RCU_POUCH_GIANT_DEGRADE:
				return VarbitID.GIANT_ESSENCE_POUCH;
			case ItemID.RCU_POUCH_COLOSSAL:
			case ItemID.RCU_POUCH_COLOSSAL_DEGRADE:
				return VarbitID.COLOSSAL_ESSENCE_POUCH;
			default:
				return -1;
		}
	}

	static boolean degraded(int id)
	{
		return id == ItemID.RCU_POUCH_MEDIUM_DEGRADE || id == ItemID.RCU_POUCH_LARGE_DEGRADE
			|| id == ItemID.RCU_POUCH_GIANT_DEGRADE || id == ItemID.RCU_POUCH_COLOSSAL_DEGRADE;
	}

	private static void drawBadge(Graphics2D graphics, Rectangle bounds, String text, Color color)
	{
		Graphics2D layer = (Graphics2D) graphics.create();
		try
		{
			layer.setFont(FontManager.getRunescapeSmallFont());
			FontMetrics metrics = layer.getFontMetrics();
			int width = metrics.stringWidth(text) + 4;
			int x = bounds.x + bounds.width - width;
			int y = bounds.y + bounds.height - 1;
			layer.setColor(BACKGROUND);
			layer.fillRoundRect(x, y - metrics.getAscent(), width, metrics.getAscent() + 1, 4, 4);
			layer.setColor(color);
			layer.drawString(text, x + 2, y - 1);
		}
		finally
		{
			layer.dispose();
		}
	}
}
