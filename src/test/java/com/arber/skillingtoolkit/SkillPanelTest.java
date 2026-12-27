package com.arber.skillingtoolkit;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.LookAndFeel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import net.runelite.api.ItemID;
import net.runelite.api.Skill;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.laf.RuneLiteLAF;
import net.runelite.client.util.QuantityFormatter;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class SkillPanelTest
{
	private final SkillingToolkitStats stats = new SkillingToolkitStats("all");
	private FishingTarget fish = FishingTarget.OFF;
	private WoodcuttingTarget trees = WoodcuttingTarget.OFF;
	private boolean treeTimers = true;
	private boolean anvils;
	private boolean icons = true;
	private final SkillingToolkitConfig config = new SkillingToolkitConfig()
	{
		@Override
		public FishingTarget fishingTarget()
		{
			return fish;
		}

		@Override
		public boolean smithingAnvils()
		{
			return anvils;
		}

		@Override
		public boolean resourceIcons()
		{
			return icons;
		}

		@Override
		public WoodcuttingTarget woodcuttingTarget()
		{
			return trees;
		}

		@Override
		public boolean woodcuttingTimers()
		{
			return treeTimers;
		}
	};
	private final SkillingToolkitPlugin plugin = new SkillingToolkitPlugin()
	{
		@Override
		SkillingToolkitConfig resourceSettings()
		{
			return config;
		}

		@Override
		void setResourceOption(String key, Object value)
		{
			if ("fishingTarget".equals(key))
			{
				fish = (FishingTarget) value;
			}
			else if ("resourceIcons".equals(key))
			{
				icons = (boolean) value;
			}
			else if ("woodcuttingTimers".equals(key))
			{
				treeTimers = (boolean) value;
			}
			else if ("smithingAnvils".equals(key))
			{
				anvils = (boolean) value;
			}
			panel.refresh();
		}

		@Override
		SkillingToolkitStats getStatsSnapshot(SkillingToolkitStatsPeriod period)
		{
			return stats.copy();
		}

		@Override
		boolean shouldShowHerbRunCountdown()
		{
			return false;
		}

		@Override
		void ignoreLoot(String itemName)
		{
			ignored = itemName;
		}

		@Override
		Map<Skill, SkillProgress.Snapshot> getSkillProgressSnapshots()
		{
			return levels;
		}

		@Override
		String getStatsItemName(int itemId)
		{
			if (itemId == ItemID.YEW_LOGS)
			{
				return "Yew logs";
			}
			return itemId == 31906 ? "Bronze cannonball" : "Iron cannonball";
		}
	};
	private final Map<Skill, SkillProgress.Snapshot> levels = new EnumMap<>(Skill.class);
	private String ignored;
	private SkillingToolkitPanel panel;

	private void select(Skill skill)
	{
		panel = new SkillingToolkitPanel(plugin);
		JComboBox<?> selector = find(panel, JComboBox.class, null);
		assertNotNull(selector);
		for (int index = 0; index < selector.getItemCount(); index++)
		{
			if (selector.getItemAt(index).toString().equals(skill.getName()))
			{
				selector.setSelectedIndex(index);
				return;
			}
		}
		throw new AssertionError(skill);
	}

	@Test
	public void helperPanelsAreSkillSpecificAndKeepTheirSettings() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			select(Skill.SMITHING);
			find(panel, JCheckBox.class, "Anvils").doClick(0);
			assertTrue(anvils);
			assertNull(find(panel, JCheckBox.class, "Cooking ranges"));
			select(Skill.CRAFTING);
			assertNull(find(panel, JCheckBox.class, "Anvils"));
			assertNotNull(find(panel, JCheckBox.class, "Furnaces"));
			assertNotNull(find(panel, JCheckBox.class, "Spinning wheels"));
			select(Skill.FIREMAKING);
			assertNotNull(find(panel, JCheckBox.class, "Wintertodt braziers"));
			select(Skill.AGILITY);
			assertNotNull(find(panel, JCheckBox.class, "Marks of Grace"));
			assertNull(find(panel, JCheckBox.class, "Batch counter"));
			select(Skill.SMITHING);
		});
		SwingUtilities.invokeAndWait(() ->
		{
			panel.setSize(PluginPanel.PANEL_WIDTH - PluginPanel.SCROLLBAR_WIDTH, panel.getPreferredSize().height);
			layout(panel);
			assertTrue(find(panel, JCheckBox.class, "Anvils").isSelected());
			assertFalse(find(panel, JCheckBox.class, "Batch counter").isSelected());
			renderPanel("smithing");
		});
	}

	@Test
	public void resourceFiltersAreIndependentAndOnlyShowControlsWhenEnabled() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> select(Skill.FISHING));
		SwingUtilities.invokeAndWait(() ->
		{
			assertNull(find(panel, JCheckBox.class, "Item icons"));
			find(panel, JComboBox.class, "Fishing spots").setSelectedItem(FishingTarget.SHARK);
		});
		SwingUtilities.invokeAndWait(() ->
		{
			assertEquals(FishingTarget.SHARK, fish);
			assertNotNull(find(panel, JCheckBox.class, "Spot moved warning"));
			assertNull(find(panel, JCheckBox.class, "Item icons"));
			find(panel, JButton.class, "Display options").doClick(0);
			find(panel, JCheckBox.class, "Item icons").doClick(0);
			assertFalse(icons);
			select(Skill.MINING);
			assertEquals(MiningTarget.OFF, find(panel, JComboBox.class, "Rock highlights").getSelectedItem());
			select(Skill.WOODCUTTING);
			assertEquals(WoodcuttingTarget.OFF, find(panel, JComboBox.class, "Tree highlights").getSelectedItem());
			select(Skill.FISHING);
			assertEquals(FishingTarget.SHARK, find(panel, JComboBox.class, "Fishing spots").getSelectedItem());
			find(panel, JButton.class, "Display options").doClick(0);
			assertFalse(find(panel, JCheckBox.class, "Item icons").isSelected());
		});
	}

	@Test
	public void fishingOptionsFitScrolledSidebar() throws Exception
	{
		fish = FishingTarget.LOBSTER;
		SwingUtilities.invokeAndWait(() -> select(Skill.FISHING));
		SwingUtilities.invokeAndWait(() ->
		{
			panel.setSize(PluginPanel.PANEL_WIDTH - PluginPanel.SCROLLBAR_WIDTH, panel.getPreferredSize().height);
			layout(panel);
			JComboBox<?> spots = find(panel, JComboBox.class, "Fishing spots");
			assertTrue("Available: " + spots.getWidth() + ", required: " + spots.getPreferredSize().width,
				spots.getPreferredSize().width <= spots.getWidth());
			JCheckBox warning = find(panel, JCheckBox.class, "Spot moved warning");
			assertNotNull(warning.getIcon());
			JButton month = find(panel, JButton.class, "Month");
			assertTrue("Month width: " + month.getWidth(), month.getWidth() >= month.getPreferredSize().width);
			assertEquals(month.getY(), find(panel, JButton.class, "All").getY());
			assertTrue(warning.getPreferredSize().width <= warning.getWidth());
			assertTrue(warning.getHeight() >= warning.getPreferredSize().height);
			renderPanel("fishing");
		});
	}

	@Test
	public void darkControlsFitTheRuneLiteSidebar() throws Exception
	{
		trees = WoodcuttingTarget.YEW;
		stats.addXp(Skill.WOODCUTTING, 17500);
		stats.addActivity(Skill.WOODCUTTING, ItemID.YEW_LOGS, 50, 8750, 0, 12800, 1000);
		stats.addActivity(Skill.WOODCUTTING, ItemID.YEW_LOGS, 50, 8750, 0, 12800, 61000);
		LookAndFeel previous = UIManager.getLookAndFeel();
		try
		{
			SwingUtilities.invokeAndWait(() ->
			{
				setTheme(new RuneLiteLAF());
				select(Skill.WOODCUTTING);
			});
			SwingUtilities.invokeAndWait(() ->
			{
				find(panel, JButton.class, "Display options").doClick(0);
				panel.setSize(PluginPanel.PANEL_WIDTH - PluginPanel.SCROLLBAR_WIDTH, panel.getPreferredSize().height);
				layout(panel);
				JCheckBox full = find(panel, JCheckBox.class, "Full inventory warning");
				assertTrue(full.getPreferredSize().width <= full.getWidth());
				assertNotNull(find(panel, JLabel.class, "Yew logs"));
				renderPanel("woodcutting");
				find(panel, JCheckBox.class, "Tree timers").doClick(0);
				assertFalse(treeTimers);
			});
		}
		finally
		{
			SwingUtilities.invokeAndWait(() -> setTheme(previous));
		}
	}

	private void renderPanel(String skill)
	{
		BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = image.createGraphics();
		try
		{
			panel.printAll(graphics);
			ImageIO.write(image, "png", new File("build/" + skill + "-panel-test.png"));
			JComboBox<?> selector = find(panel, JComboBox.class, null);
			java.awt.Point location = SwingUtilities.convertPoint(selector, selector.getWidth() / 2, 5, panel);
			assertTrue("Dropdown must be dark", new java.awt.Color(image.getRGB(location.x, location.y)).getRed() < 90);
		}
		catch (IOException e)
		{
			throw new AssertionError(e);
		}
		finally
		{
			graphics.dispose();
		}
	}

	private static void setTheme(LookAndFeel theme)
	{
		try
		{
			UIManager.setLookAndFeel(theme);
		}
		catch (UnsupportedLookAndFeelException e)
		{
			throw new AssertionError(e);
		}
	}

	private static void layout(Container parent)
	{
		parent.doLayout();
		for (Component child : parent.getComponents())
		{
			if (child instanceof Container && child.isVisible())
			{
				layout((Container) child);
			}
		}
	}

	@Test
	public void farmingControlsCanHoldAndEndOneRun() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> select(Skill.FARMING));
		SwingUtilities.invokeAndWait(() ->
		{
			assertNotNull(find(panel, JLabel.class, "Herbs per run"));
			find(panel, JButton.class, "Start run").doClick(0);
			assertTrue(plugin.farmingRun(FarmingActivityType.HERBS).record(System.currentTimeMillis()));
		});
		SwingUtilities.invokeAndWait(() -> find(panel, JButton.class, "End run").doClick(0));
		SwingUtilities.invokeAndWait(() -> assertTrue(plugin.farmingRun(FarmingActivityType.HERBS).record(System.currentTimeMillis())));
	}

	@Test
	public void thievingShowsOneTotalAndBothItemNames() throws Exception
	{
		String stall = "Cannonball stall";
		stats.recordTheft(stall, 100, 1_000);
		stats.recordTheftLoot(stall, Map.of(31906, 1L), Map.of(31906, 8L), 0, 1_000);
		stats.recordTheft(stall, 120, 12_000);
		stats.recordTheftLoot(stall, Map.of(31908, 1L), Map.of(31908, 16L), 0, 12_000);
		SwingUtilities.invokeAndWait(() -> select(Skill.THIEVING));
		SwingUtilities.invokeAndWait(() ->
		{
			assertNotNull(find(panel, JLabel.class, stall));
			assertNotNull(find(panel, JLabel.class, "Bronze cannonball"));
			assertNotNull(find(panel, JLabel.class, "Iron cannonball"));
			assertNotNull(find(panel, JLabel.class, "220 xp"));
			assertNotNull(find(panel, JLabel.class, "24 gp"));
			String expected = QuantityFormatter.quantityToStackSize(72_000L).toLowerCase(Locale.ENGLISH) + " xp/h";
			assertNotNull(expected, find(panel, JLabel.class, expected));

			// Right-clicking a stolen item offers to leave it out of loot.
			JLabel item = find(panel, JLabel.class, "Iron cannonball");
			assertTrue(item.getInheritsPopupMenu());
			JPopupMenu menu = ((JComponent) item.getParent()).getComponentPopupMenu();
			JMenuItem ignore = (JMenuItem) menu.getComponent(0);
			assertEquals("Ignore Iron cannonball", ignore.getText());
			ignore.doClick(0);
			assertEquals("Iron cannonball", ignored);
			// The totals of the source are not something to ignore.
			assertNull(((JComponent) find(panel, JLabel.class, stall).getParent()).getComponentPopupMenu());
		});
	}

	@Test
	public void thievingAddsUpEverySource() throws Exception
	{
		stats.recordTheft("Cannonball stall", 100, 1_000);
		stats.recordTheftLoot("Cannonball stall", Map.of(31906, 1L), Map.of(31906, 8L), 0, 1_000);
		stats.recordTheft("Ore stall", 200, 6_000);
		stats.recordTheftLoot("Ore stall", Map.of(ItemID.IRON_ORE, 1L), Map.of(ItemID.IRON_ORE, 300L), 0, 6_000);
		SwingUtilities.invokeAndWait(() -> select(Skill.THIEVING));
		SwingUtilities.invokeAndWait(() ->
		{
			assertNotNull(find(panel, JLabel.class, "Ore stall"));
			assertNotNull(find(panel, JLabel.class, "200 xp"));
			assertNotNull(find(panel, JLabel.class, "300 xp"));
			assertNotNull(find(panel, JLabel.class, "308 gp"));
		});
	}

	@Test
	public void sailingHasItsOwnPanelWithHelpersAndBoatStatus() throws Exception
	{
		stats.addXp(Skill.SAILING, 1_250);
		stats.addCounter(StatCounter.SAILS_TRIMMED, 7);
		SwingUtilities.invokeAndWait(() -> select(Skill.SAILING));
		SwingUtilities.invokeAndWait(() ->
		{
			for (String helper : new String[] {"Shipwrecks", "Trim sails", "Crystal extractor", "Sea encounters", "Low boat health"})
			{
				assertFalse(helper, find(panel, JCheckBox.class, helper).isSelected());
			}
			assertNull(find(panel, JCheckBox.class, "Batch counter"));
			assertNotNull(find(panel, JLabel.class, "Boat health"));
			assertNotNull(find(panel, JLabel.class, "1,250 xp"));
			assertNotNull(find(panel, JLabel.class, "Sails trimmed"));
			assertNotNull(find(panel, JLabel.class, "7"));
			assertNotNull(find(panel, JLabel.class, "Time to level"));
		});
	}

	@Test
	public void skillResultsShowRatesFromTheirCounters() throws Exception
	{
		stats.addCounter(StatCounter.COOKING_COOKED, 45);
		stats.addCounter(StatCounter.COOKING_BURNT, 5);
		stats.addCounter(StatCounter.PICKPOCKET_PASSED, 7);
		stats.addCounter(StatCounter.PICKPOCKET_FAILED, 1);
		stats.addCounter(StatCounter.AGILITY_LAPS, 12);
		stats.addCounter(StatCounter.BIRD_NESTS, 4);
		plugin.agilityLaps().lap("Canifis Rooftop", 310);
		plugin.agilityLaps().gainedXp(240);
		plugin.agilityLaps().lap("Canifis Rooftop", 311);
		SwingUtilities.invokeAndWait(() -> select(Skill.COOKING));
		SwingUtilities.invokeAndWait(() ->
		{
			assertNotNull(find(panel, JLabel.class, "Burn rate"));
			assertNotNull(find(panel, JLabel.class, "10% (5/50)"));
			select(Skill.THIEVING);
		});
		SwingUtilities.invokeAndWait(() ->
		{
			assertNotNull(find(panel, JLabel.class, "88% (7/8)"));
			select(Skill.AGILITY);
		});
		SwingUtilities.invokeAndWait(() ->
		{
			assertNotNull(find(panel, JLabel.class, "Canifis Rooftop"));
			assertNotNull(find(panel, JLabel.class, "311"));
			assertNotNull(find(panel, JLabel.class, "240 xp"));
			assertNotNull(find(panel, JLabel.class, "12"));
			select(Skill.WOODCUTTING);
		});
		SwingUtilities.invokeAndWait(() ->
		{
			assertNotNull(find(panel, JLabel.class, "Bird nests"));
			assertNotNull(find(panel, JCheckBox.class, "Bird nest alert"));
			select(Skill.MINING);
		});
		SwingUtilities.invokeAndWait(() ->
		{
			assertNotNull(find(panel, JLabel.class, "Clue geodes"));
			assertNotNull(find(panel, JCheckBox.class, "Clue geode alert"));
			assertNotNull(find(panel, JLabel.class, "Actions to level"));
			select(Skill.FARMING);
		});
		SwingUtilities.invokeAndWait(() ->
		{
			assertNotNull(find(panel, JLabel.class, "XP to level"));
			assertNotNull(find(panel, JLabel.class, "Herbs per run"));
		});
	}

	@Test
	public void overviewListsTheNextLevelsAndSkillsGetTheirNewCards() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> panel = new SkillingToolkitPanel(plugin));
		SwingUtilities.invokeAndWait(() ->
		{
			assertNotNull(find(panel, JLabel.class, "Train a skill for estimates"));
			levels.put(Skill.MINING, new SkillProgress.Snapshot(1_000, 50_000, 50));
			levels.put(Skill.FISHING, new SkillProgress.Snapshot(1_150, 50_000, 50));
			panel.refresh();
		});
		SwingUtilities.invokeAndWait(() ->
		{
			assertNotNull(find(panel, JLabel.class, "Fishing 10"));
			assertNotNull(find(panel, JLabel.class, "Mining 10"));
			assertNull(find(panel, JLabel.class, "Train a skill for estimates"));
			select(Skill.MINING);
		});
		SwingUtilities.invokeAndWait(() ->
		{
			assertNotNull(find(panel, JLabel.class, "In sack"));
			assertNotNull(find(panel, JLabel.class, "Room left"));
			assertFalse(find(panel, JCheckBox.class, "Sack full warning").isSelected());
			select(Skill.AGILITY);
		});
		SwingUtilities.invokeAndWait(() ->
		{
			assertNotNull(find(panel, JLabel.class, "Lap time"));
			assertNotNull(find(panel, JLabel.class, "Best lap"));
			select(Skill.FARMING);
		});
		SwingUtilities.invokeAndWait(() ->
		{
			assertFalse(find(panel, JCheckBox.class, "Herb run notification").isSelected());
			select(Skill.HUNTER);
		});
		SwingUtilities.invokeAndWait(() ->
		{
			assertFalse(find(panel, JCheckBox.class, "Ready notification").isSelected());
			select(Skill.THIEVING);
		});
		SwingUtilities.invokeAndWait(() -> assertNotNull(find(panel, JLabel.class, "Pickpockets")));
	}

	@Test
	public void aClosedSidebarIsNotRedrawnUntilItIsOpened() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> panel = new SkillingToolkitPanel(plugin));
		SwingUtilities.invokeAndWait(() ->
		{
			panel.onDeactivate();
			levels.put(Skill.FISHING, new SkillProgress.Snapshot(1_150, 50_000, 50));
			panel.refresh();
		});
		SwingUtilities.invokeAndWait(() ->
		{
			assertNull(find(panel, JLabel.class, "Fishing 10"));
			panel.onActivate();
		});
		SwingUtilities.invokeAndWait(() -> assertNotNull(find(panel, JLabel.class, "Fishing 10")));
	}

	private static <T extends Component> T find(Container parent, Class<T> type, String text)
	{
		for (Component child : parent.getComponents())
		{
			if (!child.isVisible())
			{
				continue;
			}
			if (type.isInstance(child) && (text == null
				|| child instanceof JComboBox && text.equals(child.getAccessibleContext().getAccessibleName())
				|| child instanceof JCheckBox && text.equals(((JCheckBox) child).getText())
				|| child instanceof JLabel && text.equals(((JLabel) child).getText())
				|| child instanceof JButton && text.equals(((JButton) child).getText())))
			{
				return type.cast(child);
			}
			if (child instanceof Container)
			{
				T found = find((Container) child, type, text);
				if (found != null)
				{
					return found;
				}
			}
		}
		return null;
	}
}
