package com.arber.skillingtoolkit;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.ItemID;
import net.runelite.api.Skill;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.WidgetItem;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class SkillHelpersTest
{
	private final Map<Integer, Integer> varbits = new HashMap<>();
	private final ProductionBatch batch = new ProductionBatch();
	private final Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(), new Class<?>[]{Client.class},
		(proxy, method, args) ->
		{
			if (method.getName().equals("getVarbitValue"))
			{
				return varbits.getOrDefault(args[0], 0);
			}
			if (method.getName().equals("getItemDefinition") && (int) args[0] == ItemID.BURNT_LOBSTER)
			{
				return Proxy.newProxyInstance(ItemComposition.class.getClassLoader(), new Class<?>[]{ItemComposition.class},
					(p, m, a) -> "Burnt lobster");
			}
			throw new AssertionError(method.getName());
		});
	private final SkillingToolkitConfig enabled = (SkillingToolkitConfig) Proxy.newProxyInstance(
		SkillingToolkitConfig.class.getClassLoader(), new Class<?>[]{SkillingToolkitConfig.class}, (p, m, a) -> true);

	private void tick(Skill xp, Item... contents)
	{
		if (xp != null)
		{
			batch.gainedXp(xp);
		}
		ItemContainer bag = (ItemContainer) Proxy.newProxyInstance(ItemContainer.class.getClassLoader(),
			new Class<?>[]{ItemContainer.class}, (p, m, a) -> contents);
		batch.update(client, bag, enabled);
	}

	@Test
	public void potionUsesTheIngredientThatRunsOutFirst()
	{
		tick(null, new Item(ItemID.KWUARM_POTION_UNF, 10), new Item(ItemID.LIMPWURT_ROOT, 3));
		tick(Skill.HERBLORE, new Item(ItemID.KWUARM_POTION_UNF, 9), new Item(ItemID.LIMPWURT_ROOT, 2),
			new Item(ItemID.SUPER_STRENGTH3, 1));
		assertEquals(Skill.HERBLORE, batch.skill());
		assertEquals(2, batch.remaining());
		assertEquals(ItemID.LIMPWURT_ROOT, batch.material());
		tick(null, new Item(ItemID.KWUARM_POTION_UNF, 9), new Item(ItemID.SUPER_STRENGTH3, 1));
		assertNull("Dropping an ingredient is not a finished batch", batch.skill());
	}

	@Test
	public void threadThatLastsFiveItemsDoesNotCutTheEstimate()
	{
		tick(null, new Item(ItemID.LEATHER, 10), new Item(ItemID.THREAD, 1));
		tick(Skill.CRAFTING, new Item(ItemID.LEATHER, 9), new Item(ItemID.LEATHER_GLOVES, 1));
		assertEquals(4, batch.remaining());
		assertEquals(ItemID.THREAD, batch.material());

		batch.clear();
		tick(null, new Item(ItemID.LEATHER, 10), new Item(ItemID.THREAD, 4));
		tick(Skill.CRAFTING, new Item(ItemID.LEATHER, 9), new Item(ItemID.THREAD, 3), new Item(ItemID.LEATHER_GLOVES, 1));
		assertEquals(9, batch.remaining());
		assertEquals(ItemID.LEATHER, batch.material());
	}

	@Test
	public void aFailedIronSmeltKeepsTheBatchOnScreen()
	{
		tick(null, new Item(ItemID.IRON_ORE, 10));
		tick(Skill.SMITHING, new Item(ItemID.IRON_ORE, 9), new Item(ItemID.IRON_BAR, 1));
		assertEquals(9, batch.remaining());
		tick(null, new Item(ItemID.IRON_ORE, 8), new Item(ItemID.IRON_BAR, 1));
		assertEquals(Skill.SMITHING, batch.skill());
		assertEquals(8, batch.remaining());
		// Dropping the bars is not a smelt.
		tick(null, new Item(ItemID.IRON_ORE, 8));
		tick(null, new Item(ItemID.IRON_ORE, 5));
		assertNull(batch.skill());
	}

	@Test
	public void multiBarCraftsFinishWithLeftoverBarsAndClearAfterThreeSeconds()
	{
		tick(null, new Item(ItemID.STEEL_BAR, 13));
		tick(Skill.SMITHING, new Item(ItemID.STEEL_BAR, 8), new Item(ItemID.STEEL_PLATEBODY, 1));
		assertEquals(1, batch.remaining());
		tick(Skill.SMITHING, new Item(ItemID.STEEL_BAR, 3), new Item(ItemID.STEEL_PLATEBODY, 2));
		assertEquals(0, batch.remaining());
		assertEquals(Skill.SMITHING, batch.skill());
		for (int i = 0; i < 5; i++)
		{
			tick(null, new Item(ItemID.STEEL_BAR, 3), new Item(ItemID.STEEL_PLATEBODY, 2));
		}
		assertNull(batch.skill());
	}

	@Test
	public void idleShowsOnlyForAnUnfinishedBatchAndResumesOnNextAction()
	{
		Item product = new Item(ItemID.MAPLE_SHORTBOW_U, 1);
		tick(null, new Item(ItemID.MAPLE_LOGS, 5));
		tick(Skill.FLETCHING, new Item(ItemID.MAPLE_LOGS, 4), product);
		assertFalse(batch.idle());
		for (int i = 0; i < 12; i++)
		{
			tick(null, new Item(ItemID.MAPLE_LOGS, 4), product);
		}
		assertTrue(batch.idle());
		assertEquals(4, batch.remaining());
		tick(Skill.FLETCHING, new Item(ItemID.MAPLE_LOGS, 3), product, product);
		assertFalse(batch.idle());
		assertEquals(3, batch.remaining());
		for (int i = 0; i < 20; i++)
		{
			tick(null, new Item(ItemID.MAPLE_LOGS, 3), product, product);
		}
		assertNull(batch.skill());
	}

	@Test
	public void burnWithoutXpOnlyContinuesAnEstablishedRecipe()
	{
		tick(null, new Item(ItemID.RAW_LOBSTER, 4));
		tick(null, new Item(ItemID.RAW_LOBSTER, 3), new Item(ItemID.BURNT_LOBSTER, 1));
		assertNull(batch.skill());
		tick(Skill.COOKING, new Item(ItemID.RAW_LOBSTER, 2), new Item(ItemID.LOBSTER, 1), new Item(ItemID.BURNT_LOBSTER, 1));
		assertEquals(2, batch.remaining());
		tick(null, new Item(ItemID.RAW_LOBSTER, 1), new Item(ItemID.LOBSTER, 1), new Item(ItemID.BURNT_LOBSTER, 2));
		assertEquals(Skill.COOKING, batch.skill());
		assertEquals(1, batch.remaining());
	}

	@Test
	public void sackAndInventoryCombineWithoutCountingTransfersAsConstruction()
	{
		Item sack = new Item(ItemID.PLANK_SACK, 1);
		varbits.put(VarbitID.PLANK_SACK_OAK, 10);
		varbits.put(VarbitID.PLANK_SACK_CAMPHOR, 3);
		tick(null, sack, new Item(ItemID.OAK_PLANK, 6));
		varbits.put(VarbitID.PLANK_SACK_OAK, 16);
		assertEquals(19, PlankSack.count(client));
		tick(Skill.CONSTRUCTION, sack);
		assertNull(batch.skill());
		varbits.put(VarbitID.PLANK_SACK_OAK, 8);
		tick(Skill.CONSTRUCTION, sack);
		assertEquals(1, batch.remaining());
		assertEquals(ItemID.OAK_PLANK, batch.material());
		batch.clear();
		tick(Skill.CONSTRUCTION, sack);
		assertNull(batch.skill());
	}

	@Test
	public void mixedXpAndBankResetDoNotInventProduction()
	{
		tick(null, new Item(ItemID.MAPLE_LOGS, 5));
		batch.gainedXp(Skill.FLETCHING);
		tick(Skill.FIREMAKING, new Item(ItemID.MAPLE_LOGS, 4));
		assertNull(batch.skill());
		tick(Skill.FIREMAKING, new Item(ItemID.MAPLE_LOGS, 3));
		assertEquals(3, batch.remaining());
		batch.clear();
		tick(Skill.FIREMAKING, new Item(ItemID.MAPLE_LOGS, 2));
		assertNull(batch.skill());
		assertFalse(ProductionBatch.anyEnabled(new SkillingToolkitConfig() {}));
	}

	@Test
	public void coinPouchTiersAndNonContiguousPouchIds()
	{
		assertTrue(SkillInventoryOverlay.coinPouch(ItemID.COIN_POUCH));
		assertTrue(SkillInventoryOverlay.coinPouch(ItemID.COIN_POUCH_32895));
		assertFalse(SkillInventoryOverlay.coinPouch(ItemID.COINS_995));
		assertEquals(28, SkillInventoryOverlay.coinLimit(client));
		varbits.put(VarbitID.ARDOUGNE_DIARY_MEDIUM_COMPLETE, 1);
		assertEquals(56, SkillInventoryOverlay.coinLimit(client));
		varbits.put(VarbitID.ARDOUGNE_DIARY_HARD_COMPLETE, 1);
		assertEquals(84, SkillInventoryOverlay.coinLimit(client));
		varbits.put(VarbitID.ARDOUGNE_DIARY_ELITE_COMPLETE, 1);
		assertEquals(140, SkillInventoryOverlay.coinLimit(client));
	}

	@Test
	public void itemHelpersDistinguishDegradedPouchesAndBowTypes()
	{
		assertEquals(VarbitID.SMALL_ESSENCE_POUCH, SkillInventoryOverlay.essenceVarbit(ItemID.SMALL_POUCH));
		assertEquals(VarbitID.MEDIUM_ESSENCE_POUCH, SkillInventoryOverlay.essenceVarbit(ItemID.MEDIUM_POUCH_5511));
		assertEquals(VarbitID.LARGE_ESSENCE_POUCH, SkillInventoryOverlay.essenceVarbit(ItemID.LARGE_POUCH_5513));
		assertEquals(VarbitID.GIANT_ESSENCE_POUCH, SkillInventoryOverlay.essenceVarbit(ItemID.GIANT_POUCH));
		assertEquals(VarbitID.COLOSSAL_ESSENCE_POUCH, SkillInventoryOverlay.essenceVarbit(ItemID.COLOSSAL_POUCH_26786));
		assertTrue(SkillInventoryOverlay.degraded(ItemID.COLOSSAL_POUCH_26786));
		assertFalse(SkillInventoryOverlay.degraded(ItemID.COLOSSAL_POUCH));
		assertEquals(ItemID.BOW_STRING, SkillInventoryOverlay.matchingString(ItemID.YEW_LONGBOW_U));
		assertEquals(ItemID.CROSSBOW_STRING, SkillInventoryOverlay.matchingString(ItemID.RUNITE_CROSSBOW_U));
		assertEquals(-1, SkillInventoryOverlay.matchingString(ItemID.YEW_LONGBOW));
		assertEquals(ItemID.RANARR_WEED, SkillingToolkitPlugin.getCleanHerbIdForGrimy(ItemID.GRIMY_RANARR_WEED));
		assertEquals(-1, SkillingToolkitPlugin.getCleanHerbIdForGrimy(ItemID.RANARR_WEED));
	}

	@Test
	public void fullBadgeStaysInsideSlotAndRespectsToggle()
	{
		BufferedImage canvas = new BufferedImage(60, 60, BufferedImage.TYPE_INT_ARGB);
		Rectangle slot = new Rectangle(8, 8, 36, 32);
		Graphics2D graphics = canvas.createGraphics();
		try
		{
			WidgetItem pouch = new WidgetItem(ItemID.COIN_POUCH, 28, slot, null, null);
			new SkillInventoryOverlay(client, null, new SkillingToolkitConfig() {})
				.renderItemOverlay(graphics, ItemID.COIN_POUCH, pouch);
			assertEquals(0, canvas.getRGB(40, 35));
			new SkillInventoryOverlay(client, null, enabled).renderItemOverlay(graphics, ItemID.COIN_POUCH, pouch);
			boolean red = false;
			for (int y = 0; y < 60; y++)
			{
				for (int x = 0; x < 60; x++)
				{
					int pixel = canvas.getRGB(x, y);
					if (pixel != 0)
					{
						assertTrue(slot.contains(x, y));
						red |= ((pixel >>> 16) & 255) > 200 && ((pixel >>> 8) & 255) < 140;
					}
				}
			}
			assertTrue(red);
		}
		finally
		{
			graphics.dispose();
		}
	}
}
