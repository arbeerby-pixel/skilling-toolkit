package com.arber.skillingtoolkit;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import net.runelite.api.Skill;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.QuantityFormatter;

class SkillingToolkitPanel extends PluginPanel
{
	private static final Color XP_COLOR = new Color(255, 220, 80);
	private static final Color PROFIT_COLOR = new Color(70, 255, 100);
	private static final Color COST_COLOR = new Color(255, 90, 90);
	private static final Color ACTION_COLOR = new Color(80, 225, 255);
	private static final Color MUTED_TEXT = new Color(190, 185, 170);
	private static final Color CARD_BACKGROUND = new Color(34, 34, 34);
	private static final Color TOGGLE_ON_BACKGROUND = new Color(36, 58, 36);
	private static final Color TOGGLE_HOVER_BACKGROUND = new Color(54, 67, 54);
	private static final Color TOGGLE_OFF_HOVER_BACKGROUND = new Color(45, 45, 45);
	private static final Color ON_COLOR = new Color(100, 255, 130);
	private static final Color OFF_COLOR = new Color(255, 110, 110);
	private static final PanelSelection OVERVIEW_SELECTION = new PanelSelection("Overview", null);

	private final SkillingToolkitPlugin plugin;
	private final Map<SkillingToolkitStatsPeriod, JButton> periodButtons = new EnumMap<>(SkillingToolkitStatsPeriod.class);
	private final Map<FarmingActivityType, FarmingStatsLabels> farmingStatLabels = new EnumMap<>(FarmingActivityType.class);
	private final List<QuickToggle> quickToggles = new ArrayList<>();
	private final List<Runnable> resourceControls = new ArrayList<>();
	private final List<Consumer<SkillingToolkitStats>> statRows = new ArrayList<>();
	private final AtomicBoolean refreshQueued = new AtomicBoolean();
	private volatile boolean hidden;
	private final PanelSelection[] panelSelections = createPanelSelections();
	private JPanel dynamicContent;
	private PanelSelection selectedPanel = OVERVIEW_SELECTION;
	private JLabel statProfitValue;
	private JLabel statCostValue;
	private JButton statResetGpButton;
	private JLabel statXpValue;
	private JLabel thievingRate;
	private JLabel[] thievingTotals;
	private JLabel statTopSkillValue;
	private JLabel statActiveSkillsValue;
	private JLabel statActionsValue;
	private JLabel statOverviewHerbReadyValue;
	private JLabel statOverviewBirdhouseReadyValue;
	private JLabel statBirdhouseRunsValue;
	private JLabel statBirdhouseXpValue;
	private JLabel statBirdhouseNestsValue;
	private JLabel statBirdhouseNestValue;
	private JLabel statBirdhouseReadyValue;
	private JLabel statBirdhouseAvgNestsValue;
	private JLabel statBirdhouseAvgValueValue;
	private JLabel statImplingsVisibleValue;
	private JLabel statImplingsRememberedValue;
	private JLabel statNearestImplingValue;
	private JPanel activityStatsBody;
	private Skill activityStatsSkill;
	private JPanel miningLootBody;
	private JLabel statusLabel;
	private SkillingToolkitStatsPeriod selectedPeriod = SkillingToolkitStatsPeriod.DAY;

	SkillingToolkitPanel(SkillingToolkitPlugin plugin)
	{
		this.plugin = plugin;
		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

		JPanel content = new JPanel();
		content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
		content.setBackground(ColorScheme.DARK_GRAY_COLOR);
		add(content, BorderLayout.NORTH);

		JLabel title = new JLabel("Skilling Toolkit", SwingConstants.CENTER);
		title.setForeground(ColorScheme.BRAND_ORANGE);
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setAlignmentX(CENTER_ALIGNMENT);
		content.add(title);
		content.add(Box.createVerticalStrut(16));

		addPanelSelector(content);
		content.add(Box.createVerticalStrut(8));

		dynamicContent = new JPanel();
		dynamicContent.setLayout(new BoxLayout(dynamicContent, BoxLayout.Y_AXIS));
		dynamicContent.setBackground(ColorScheme.DARK_GRAY_COLOR);
		content.add(dynamicContent);
		rebuildSelectedPanel();
		refresh();
	}

	@Override
	public void onActivate()
	{
		hidden = false;
		refresh();
	}

	@Override
	public void onDeactivate()
	{
		hidden = true;
	}

	void refresh()
	{
		// Nothing reads a sidebar that is closed; it catches up when it is opened again.
		// One action can update multiple stats and config keys on the same tick.
		if (hidden || !refreshQueued.compareAndSet(false, true))
		{
			return;
		}
		SwingUtilities.invokeLater(() ->
		{
			refreshQueued.set(false);
			resourceControls.forEach(Runnable::run);
			for (Map.Entry<SkillingToolkitStatsPeriod, JButton> entry : periodButtons.entrySet())
			{
				boolean selected = entry.getKey() == selectedPeriod;
				entry.getValue().setBackground(selected ? ColorScheme.BRAND_ORANGE : ColorScheme.DARKER_GRAY_COLOR);
				entry.getValue().setForeground(selected ? Color.BLACK : ColorScheme.TEXT_COLOR);
			}

			SkillingToolkitStats stats = plugin.getStatsSnapshot(selectedPeriod);
			statRows.forEach(row -> row.accept(stats));
			if (statProfitValue != null)
			{
				statProfitValue.setText(formatGp(stats.getProfitValue()));
			}
			if (statCostValue != null)
			{
				statCostValue.setText(formatGp(stats.getCostValue()));
			}
			if (statResetGpButton != null)
			{
				statResetGpButton.setText("Reset " + selectedPeriod.getDisplayName());
				statResetGpButton.setToolTipText("<html><b>Reset " + selectedPeriod.getDisplayName() + " GP</b><br>Sets Profit and Cost to 0 for this selected period only.</html>");
			}
			if (statXpValue != null)
			{
				statXpValue.setText(formatXp(selectedPanel.skill == null ? stats.getXp() : stats.getXp(selectedPanel.skill)));
			}
			if (thievingRate != null)
			{
				thievingRate.setText(formatXpPerHour(stats.getCombinedTheftStats()));
			}
			if (thievingTotals != null)
			{
				ProcessedItemStats total = stats.getCombinedTheftStats();
				long profit = total == null ? 0L : total.getProfit();
				thievingTotals[0].setText(formatCount(total == null ? 0L : total.getProcessed()));
				thievingTotals[1].setText(formatXp(total == null ? 0L : total.getXp()));
				thievingTotals[2].setText(formatGp(total == null ? 0L : total.getOutputValue()));
				thievingTotals[3].setText(formatGp(total == null ? 0L : total.getInputCost()));
				thievingTotals[4].setText(formatProfitGp(profit));
				thievingTotals[4].setForeground(profit >= 0 ? PROFIT_COLOR : COST_COLOR);
			}
			if (statTopSkillValue != null)
			{
				statTopSkillValue.setText(formatTopSkill(stats));
			}
			if (statActiveSkillsValue != null)
			{
				statActiveSkillsValue.setText(formatCount(stats.getActiveSkillCount()));
			}
			if (statActionsValue != null)
			{
				statActionsValue.setText(formatCount(stats.getActions()));
			}
			if (statOverviewHerbReadyValue != null)
			{
				setCountdownText(statOverviewHerbReadyValue, plugin.shouldShowHerbRunCountdown(), plugin.getHerbRunReadyAtMillis());
			}
			if (statOverviewBirdhouseReadyValue != null)
			{
				setCountdownText(statOverviewBirdhouseReadyValue, plugin.shouldShowBirdhouseRunCountdown(), plugin.getBirdhouseRunReadyAtMillis());
			}
			if (statBirdhouseRunsValue != null)
			{
				statBirdhouseRunsValue.setText(formatCount(stats.getBirdhouseRuns()));
				statBirdhouseXpValue.setText(formatXp(stats.getBirdhouseXp()));
				statBirdhouseNestsValue.setText(formatCount(stats.getBirdhouseNests()));
				statBirdhouseNestValue.setText(formatGp(stats.getBirdhouseNestValue()));
				setCountdownText(statBirdhouseReadyValue, plugin.shouldShowBirdhouseRunCountdown(), plugin.getBirdhouseRunReadyAtMillis());
				statBirdhouseAvgNestsValue.setText(formatAverageCount(stats.getBirdhouseNests(), stats.getBirdhouseRuns()));
				statBirdhouseAvgValueValue.setText(formatAverageGp(stats.getBirdhouseNestValue(), stats.getBirdhouseRuns()));
			}
			if (statImplingsVisibleValue != null)
			{
				statImplingsVisibleValue.setText(formatCount(plugin.getTrackedImplingCount()));
				statImplingsRememberedValue.setText(formatCount(plugin.getRememberedImplingCount()));
				statNearestImplingValue.setText(plugin.getNearestImplingSummary());
			}
			for (Map.Entry<FarmingActivityType, FarmingStatsLabels> farmingEntry : farmingStatLabels.entrySet())
			{
				FarmingActivityStats farmingStats = stats.getFarmingActivityStats(farmingEntry.getKey());
				FarmingStatsLabels labels = farmingEntry.getValue();
				labels.runs.setText(formatCount(farmingStats.getRuns()));
				labels.seeds.setText(formatCount(farmingStats.getSeedsUsed()));
				labels.seedCost.setText(formatGp(farmingStats.getSeedCost()));
				labels.harvested.setText(formatCount(farmingStats.getHarvested()));
				labels.harvestValue.setText(formatGp(farmingStats.getHarvestValue()));
				labels.avgHarvested.setText(formatAverageCount(farmingStats.getHarvested(), farmingStats.getRuns()));
				FarmingRun run = plugin.farmingRun(farmingEntry.getKey());
				boolean active = run.active(System.currentTimeMillis());
				labels.start.setText(active ? "Keep open" : "Start run");
				labels.start.setVisible(!run.isManual());
				labels.end.setVisible(active || run.isManual());
				labels.end.setText(run.isManual() && !active ? "Cancel" : "End run");
				labels.runs.setForeground(run.isManual() ? PROFIT_COLOR : ACTION_COLOR);
				if (labels.readyIn != null)
				{
					setCountdownText(labels.readyIn, plugin.shouldShowHerbRunCountdown(), plugin.getHerbRunReadyAtMillis());
				}
				if (labels.profit != null)
				{
					labels.profit.setText(formatProfitGp(farmingStats.getProfit()));
					labels.profit.setForeground(farmingStats.getProfit() >= 0 ? PROFIT_COLOR : COST_COLOR);
				}
			}
			if (activityStatsBody != null)
			{
				refreshActivityStats(stats, activityStatsSkill);
			}
			if (miningLootBody != null)
			{
				refreshMiningLoot(stats);
			}

			refreshQuickControls();
		});
	}

	private void addPanelSelector(JPanel content)
	{
		JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setBackground(ColorScheme.DARK_GRAY_COLOR);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));

		JLabel label = new JLabel("Panel");
		label.setForeground(ColorScheme.TEXT_COLOR);
		label.setFont(FontManager.getRunescapeFont());
		JComboBox<PanelSelection> selector = ToolkitControls.choice(panelSelections);
		selector.setSelectedItem(selectedPanel);
		selector.setToolTipText("<html><b>Panel</b><br>Choose which skill panel to show.</html>");
		selector.addActionListener(e ->
		{
			PanelSelection selection = (PanelSelection) selector.getSelectedItem();
			if (selection == null || selection == selectedPanel)
			{
				return;
			}

			selectedPanel = selection;
			rebuildSelectedPanel();
			refresh();
		});

		row.add(label, BorderLayout.WEST);
		row.add(selector, BorderLayout.CENTER);
		content.add(row);
	}

	private void rebuildSelectedPanel()
	{
		clearPanelState();
		dynamicContent.removeAll();

		if (selectedPanel.skill == null)
		{
			addOverviewPanel(dynamicContent);
		}
		else if (selectedPanel.skill == Skill.FARMING)
		{
			addFarmingPanel(dynamicContent);
		}
		else if (selectedPanel.skill == Skill.HUNTER)
		{
			addHunterPanel(dynamicContent);
		}
		else if (selectedPanel.skill == Skill.MINING)
		{
			addMiningPanel(dynamicContent);
		}
		else
		{
			addSkillPanel(dynamicContent, selectedPanel.skill);
		}

		dynamicContent.revalidate();
		dynamicContent.repaint();
	}

	private void clearPanelState()
	{
		periodButtons.clear();
		farmingStatLabels.clear();
		quickToggles.clear();
		resourceControls.clear();
		statRows.clear();
		statProfitValue = null;
		statCostValue = null;
		statResetGpButton = null;
		statXpValue = null;
		thievingRate = null;
		thievingTotals = null;
		statTopSkillValue = null;
		statActiveSkillsValue = null;
		statActionsValue = null;
		statOverviewHerbReadyValue = null;
		statOverviewBirdhouseReadyValue = null;
		statBirdhouseRunsValue = null;
		statBirdhouseXpValue = null;
		statBirdhouseNestsValue = null;
		statBirdhouseNestValue = null;
		statBirdhouseReadyValue = null;
		statBirdhouseAvgNestsValue = null;
		statBirdhouseAvgValueValue = null;
		statImplingsVisibleValue = null;
		statImplingsRememberedValue = null;
		statNearestImplingValue = null;
		activityStatsBody = null;
		activityStatsSkill = null;
		miningLootBody = null;
		statusLabel = null;
	}

	private void addOverviewPanel(JPanel content)
	{
		addPeriodControls(content);

		JPanel gpCard = collapsibleCard("All skills GP", true, body ->
		{
			statProfitValue = addRow(body, "Profit", PROFIT_COLOR);
			statCostValue = addRow(body, "Cost", COST_COLOR);
			body.add(Box.createVerticalStrut(6));
			statResetGpButton = secondaryButton("Reset Day");
			statResetGpButton.setForeground(COST_COLOR);
			statResetGpButton.setToolTipText("<html><b>Reset Day GP</b><br>Sets all-skills Profit and Cost to 0 for Day only.</html>");
			statResetGpButton.addActionListener(e ->
			{
				plugin.resetGpStatsPeriodQuick(selectedPeriod);
				setStatus(selectedPeriod.getDisplayName() + " GP reset");
			});
			body.add(statResetGpButton);
		});
		content.add(gpCard);
		content.add(Box.createVerticalStrut(8));

		JPanel xpCard = collapsibleCard("XP", true, body ->
		{
			statXpValue = addRow(body, "Total XP", XP_COLOR);
			statTopSkillValue = addRow(body, "Top skill", XP_COLOR);
			statActiveSkillsValue = addRow(body, "Active skills", XP_COLOR);
			statActionsValue = addRow(body, "Actions", ACTION_COLOR);
		});
		content.add(xpCard);
		content.add(Box.createVerticalStrut(8));

		content.add(collapsibleCard("Next levels", true, body ->
		{
			JLabel[][] rows = {addNamedRow(body, ACTION_COLOR), addNamedRow(body, ACTION_COLOR), addNamedRow(body, ACTION_COLOR)};
			statRows.add(stats ->
			{
				Map<Skill, SkillProgress.Snapshot> progress = plugin.getSkillProgressSnapshots();
				List<Skill> soonest = SkillProgress.soonest(progress, rows.length);
				for (int index = 0; index < rows.length; index++)
				{
					boolean used = index < soonest.size();
					rows[index][0].getParent().setVisible(used || index == 0);
					if (used)
					{
						SkillProgress.Snapshot next = progress.get(soonest.get(index));
						String text = soonest.get(index).getName() + " " + (next.level() + 1);
						rows[index][0].setText(text);
						rows[index][0].setToolTipText(text + ": " + formatXp(next.xpLeft()) + " to go at this session's rate.");
						rows[index][1].setText(SkillProgress.formatDuration(next.millisLeft()));
					}
					else if (index == 0)
					{
						rows[0][0].setText("Train a skill for estimates");
						rows[0][0].setToolTipText("Shows the skills closest to a level at this session's XP rate.");
						rows[0][1].setText("");
					}
				}
			});
		}));
		content.add(Box.createVerticalStrut(8));

		JPanel runCountdownCard = collapsibleCard("Run countdowns", true, body ->
		{
			statOverviewHerbReadyValue = addRow(body, "Herb runs", ACTION_COLOR);
			statOverviewBirdhouseReadyValue = addRow(body, "Birdhouses", ACTION_COLOR);
		});
		content.add(runCountdownCard);
		content.add(Box.createVerticalStrut(8));

		addQuickControls(content);
	}

	private void addFarmingPanel(JPanel content)
	{
		addPeriodControls(content);
		JPanel options = new JPanel(new GridLayout(0, 1));
		options.setBackground(CARD_BACKGROUND);
		options.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
		resourceCheck(options, "Crop warnings", "showCropWarnings", plugin.resourceSettings()::showCropWarnings,
			"Mark dead or diseased crops on nearby patches.");
		resourceCheck(options, "Herb run notification", "notifyHerbRun", plugin.resourceSettings()::notifyHerbRun,
			"Notify when the herb run countdown reaches Ready.");
		content.add(options);
		content.add(Box.createVerticalStrut(8));
		content.add(collapsibleCard("Farming XP", true, body ->
		{
			statXpValue = addRow(body, "XP", XP_COLOR);
			addProgressRows(body, Skill.FARMING);
		}));
		content.add(Box.createVerticalStrut(8));
		content.add(farmingStatsCard(FarmingActivityType.HERBS, "Herb runs", "Herbs", "Herb value", true));
		content.add(Box.createVerticalStrut(8));
		content.add(farmingStatsCard(FarmingActivityType.ALLOTMENTS, "Allotments", "Crops", "Crop value", true));
		content.add(Box.createVerticalStrut(8));
		content.add(farmingStatsCard(FarmingActivityType.HOPS, "Hops", "Hops", "Hop value", false));
	}

	private void addHunterPanel(JPanel content)
	{
		addPeriodControls(content);

		JPanel xpCard = collapsibleCard("Hunter XP", true, body ->
		{
			statXpValue = addRow(body, "XP", XP_COLOR);
			addProgressRows(body, Skill.HUNTER);
		});
		content.add(xpCard);
		content.add(Box.createVerticalStrut(8));

		JPanel birdhouseCard = collapsibleCard("Birdhouses", true, body ->
		{
			statBirdhouseRunsValue = addRow(body, "Runs", ACTION_COLOR);
			statBirdhouseXpValue = addRow(body, "XP", XP_COLOR);
			statBirdhouseReadyValue = addRow(body, "Ready in", ACTION_COLOR);
			statBirdhouseNestsValue = addRow(body, "Nests", XP_COLOR);
			statBirdhouseNestValue = addRow(body, "Nest value", PROFIT_COLOR);
			statBirdhouseAvgNestsValue = addRow(body, "Avg nests", XP_COLOR);
			statBirdhouseAvgValueValue = addRow(body, "Avg value", PROFIT_COLOR);
			JPanel notice = new JPanel(new GridLayout(1, 1));
			notice.setBackground(CARD_BACKGROUND);
			notice.setAlignmentX(CENTER_ALIGNMENT);
			resourceCheck(notice, "Ready notification", "notifyBirdhouseRun", plugin.resourceSettings()::notifyBirdhouseRun,
				"Notify when the birdhouse countdown reaches Ready.");
			body.add(notice);
		});
		content.add(birdhouseCard);
		content.add(Box.createVerticalStrut(8));
		content.add(activityStatsCard(Skill.HUNTER, "Hunter activity"));
		content.add(Box.createVerticalStrut(8));

		JPanel implingCard = collapsibleCard("Impling finder", true, body ->
		{
			statImplingsVisibleValue = addRow(body, "Loaded", ACTION_COLOR);
			statImplingsRememberedValue = addRow(body, "Last seen", MUTED_TEXT);
			statNearestImplingValue = addRow(body, "Nearest", XP_COLOR);
			addDivider(body);

			JPanel controls = new JPanel(new GridLayout(0, 2, 4, 4));
			controls.setBackground(CARD_BACKGROUND);
			controls.setMaximumSize(new Dimension(Integer.MAX_VALUE, 124));
			addQuickToggle(controls, "Scanner", "<html><b>Scanner</b><br>Highlight selected implings that are currently loaded.</html>", plugin::isImplingScannerQuickEnabled, plugin::setImplingScannerQuickEnabled);
			addQuickToggle(controls, "Path", "<html><b>Path</b><br>Draw a visual line to the closest selected impling.</html>", plugin::isImplingPathQuickEnabled, plugin::setImplingPathQuickEnabled);
			addQuickToggle(controls, "Finder box", "<html><b>Finder box</b><br>Show a compact nearby-implings box on screen.</html>", plugin::isImplingFinderBoxQuickEnabled, plugin::setImplingFinderBoxQuickEnabled);
			addQuickToggle(controls, "Pulse", "<html><b>Pulse</b><br>Pulse the nearest selected impling in red.</html>", plugin::isImplingPulseQuickEnabled, plugin::setImplingPulseQuickEnabled);
			addQuickToggle(controls, "Memory", "<html><b>Memory</b><br>Keep a short last-seen marker after a selected impling unloads.</html>", plugin::isImplingMemoryQuickEnabled, plugin::setImplingMemoryQuickEnabled);
			body.add(controls);

			addDivider(body);
			JPanel implingTypes = new JPanel(new GridLayout(0, 2, 4, 4));
			implingTypes.setBackground(CARD_BACKGROUND);
			implingTypes.setMaximumSize(new Dimension(Integer.MAX_VALUE, 220));
			for (ImplingType type : ImplingType.values())
			{
				addQuickToggle(
					implingTypes,
					type.getDisplayName(),
					"<html><b>" + type.getDisplayName() + " impling</b><br>Include this impling in the scanner.</html>",
					() -> plugin.isImplingTypeQuickEnabled(type),
					enabled -> plugin.setImplingTypeQuickEnabled(type, enabled));
			}
			body.add(implingTypes);

			statusLabel = new JLabel("Scanner uses loaded NPCs; memory is last seen", SwingConstants.CENTER);
			statusLabel.setForeground(MUTED_TEXT);
			statusLabel.setBorder(BorderFactory.createEmptyBorder(7, 0, 0, 0));
			body.add(centeredRow(statusLabel, CARD_BACKGROUND));
		});
		content.add(implingCard);
	}

	private void addSkillPanel(JPanel content, Skill skill)
	{
		String skillName = formatSkillName(skill);
		addPeriodControls(content);
		if (skill == Skill.FISHING)
		{
			addResourceControls(content, "Fishing spots", "fishingTarget", FishingTarget.values(), plugin.resourceSettings()::fishingTarget);
		}
		else if (skill == Skill.WOODCUTTING)
		{
			addResourceControls(content, "Tree highlights", "woodcuttingTarget", WoodcuttingTarget.values(), plugin.resourceSettings()::woodcuttingTarget);
		}
		else
		{
			addSkillHelpers(content, skill);
		}
		JPanel xpCard = collapsibleCard(skillName + " XP", true, body ->
		{
			statXpValue = addRow(body, "XP", XP_COLOR);
			if (skill == Skill.FISHING)
			{
				addCounterRow(body, "Clue bottles", StatCounter.CLUE_BOTTLES);
			}
			else if (skill == Skill.WOODCUTTING)
			{
				addCounterRow(body, "Bird nests", StatCounter.BIRD_NESTS);
			}
			addProgressRows(body, skill);
		});
		content.add(xpCard);
		addSkillResults(content, skill);
		if (skill == Skill.THIEVING)
		{
			content.add(Box.createVerticalStrut(8));
			content.add(collapsibleCard("All sources", true, body ->
			{
				thievingTotals = new JLabel[] {
					addRow(body, "Actions", XP_COLOR),
					addRow(body, "XP", XP_COLOR),
					addRow(body, "Output", PROFIT_COLOR),
					addRow(body, "Cost", COST_COLOR),
					addRow(body, "Profit", PROFIT_COLOR)
				};
				thievingRate = addRow(body, "XP/hr", XP_COLOR);
				thievingRate.setToolTipText("Combined Thieving XP/hr, excluding breaks over one minute.");
				JLabel success = addRow(body, "Pickpockets", ACTION_COLOR);
				success.setToolTipText("Successful pickpockets out of all attempts in this period.");
				statRows.add(stats ->
				{
					long passed = stats.getCounter(StatCounter.PICKPOCKET_PASSED);
					success.setText(formatShare(passed, passed + stats.getCounter(StatCounter.PICKPOCKET_FAILED)));
				});
			}));
		}

		if (plugin.supportsItemActivityStats(skill))
		{
			content.add(Box.createVerticalStrut(8));
			content.add(activityStatsCard(skill, "Current activity"));
		}
	}

	/** Live progress towards the next level, from this session's XP drops. */
	private void addProgressRows(JPanel body, Skill skill)
	{
		addDivider(body);
		JLabel level = addRow(body, "Level", XP_COLOR);
		JLabel left = addRow(body, "XP to level", XP_COLOR);
		JLabel rate = addRow(body, "XP/hr now", XP_COLOR);
		JLabel time = addRow(body, "Time to level", ACTION_COLOR);
		JLabel actions = addRow(body, "Actions to level", ACTION_COLOR);
		rate.setToolTipText("This session's rate, without breaks over one minute.");
		time.setToolTipText("At this session's XP rate.");
		actions.setToolTipText("At the average of your latest XP drops.");
		statRows.add(stats ->
		{
			SkillProgress.Snapshot progress = plugin.getSkillProgress(skill);
			boolean known = progress != null && progress.known();
			boolean training = known && !progress.maxed();
			level.setText(known ? formatLevel(progress) : "-");
			left.setText(!known ? "-" : progress.maxed() ? "Max" : formatXp(progress.xpLeft()));
			rate.setText(known && progress.xpPerHour > 0 ? formatCount(progress.xpPerHour) + " xp/h" : "-");
			time.setText(training ? SkillProgress.formatDuration(progress.millisLeft()) : "-");
			actions.setText(training && progress.actionsLeft() >= 0 ? formatCount(progress.actionsLeft()) : "-");
		});
	}

	static String formatLevel(SkillProgress.Snapshot progress)
	{
		int level = progress.level();
		return level > 99 ? "99 (virtual " + level + ")" : level + " (" + progress.percent() + "%)";
	}

	static String formatShare(long part, long total)
	{
		return total <= 0 ? "-" : Math.round(part * 100D / total) + "% (" + part + "/" + total + ")";
	}

	private void addCounterRow(JPanel body, String label, StatCounter counter)
	{
		JLabel value = addRow(body, label, ACTION_COLOR);
		statRows.add(stats -> value.setText(formatCount(stats.getCounter(counter))));
	}

	private void addSkillResults(JPanel content, Skill skill)
	{
		if (skill == Skill.AGILITY)
		{
			content.add(Box.createVerticalStrut(8));
			content.add(collapsibleCard("Laps", true, body ->
			{
				addCounterRow(body, "Laps", StatCounter.AGILITY_LAPS);
				JLabel course = addRow(body, "Course", MUTED_TEXT);
				JLabel total = addRow(body, "Course total", ACTION_COLOR);
				JLabel lapXp = addRow(body, "XP per lap", XP_COLOR);
				JLabel lapTime = addRow(body, "Lap time", ACTION_COLOR);
				JLabel bestLap = addRow(body, "Best lap", PROFIT_COLOR);
				JLabel lapsLeft = addRow(body, "Laps to level", ACTION_COLOR);
				lapTime.setToolTipText("Time between your two latest lap messages on this course.");
				bestLap.setToolTipText("Fastest lap on this course since you logged in.");
				lapXp.setToolTipText("Measured between two lap messages on the same course.");
				statRows.add(stats ->
				{
					AgilityLaps laps = plugin.agilityLaps();
					String name = laps.course();
					long xp = laps.lapXp();
					SkillProgress.Snapshot progress = plugin.getSkillProgress(Skill.AGILITY);
					long left = progress == null || !progress.known() || progress.maxed()
						? -1L : SkillProgress.actionsFor(progress.xpLeft(), xp);
					course.setText(name.isEmpty() ? "-" : shorten(name, 19));
					course.setToolTipText(name.isEmpty() ? null : name);
					total.setText(laps.courseTotal() < 0 ? "-" : formatCount(laps.courseTotal()));
					lapXp.setText(xp <= 0 ? "-" : formatXp(xp));
					lapTime.setText(AgilityLaps.formatLapTime(laps.lastLapMillis()));
					bestLap.setText(AgilityLaps.formatLapTime(laps.bestLapMillis()));
					lapsLeft.setText(left < 0 ? "-" : formatCount(left));
				});
			}));
		}
		else if (skill == Skill.COOKING)
		{
			content.add(Box.createVerticalStrut(8));
			content.add(collapsibleCard("Cooking results", true, body ->
			{
				addCounterRow(body, "Cooked", StatCounter.COOKING_COOKED);
				addCounterRow(body, "Burnt", StatCounter.COOKING_BURNT);
				JLabel burnRate = addRow(body, "Burn rate", COST_COLOR);
				burnRate.setToolTipText("Burnt food out of everything you cooked in this period.");
				statRows.add(stats ->
				{
					long burnt = stats.getCounter(StatCounter.COOKING_BURNT);
					burnRate.setText(formatShare(burnt, burnt + stats.getCounter(StatCounter.COOKING_COOKED)));
				});
			}));
		}
		else if (skill == Skill.SAILING)
		{
			content.add(Box.createVerticalStrut(8));
			content.add(collapsibleCard("Boat", true, body ->
			{
				JLabel health = addRow(body, "Boat health", PROFIT_COLOR);
				health.setToolTipText("Hitpoints of the boat you are aboard.");
				addCounterRow(body, "Sails trimmed", StatCounter.SAILS_TRIMMED);
				statRows.add(stats -> health.setText(plugin.getBoatHealth()));
			}));
		}
	}

	private void addSkillHelpers(JPanel content, Skill skill)
	{
		SkillingToolkitConfig config = plugin.resourceSettings();
		JPanel options = new JPanel(new GridLayout(0, 1));
		options.setBackground(CARD_BACKGROUND);
		switch (skill)
		{
			case AGILITY:
				resourceCheck(options, "Marks of Grace", "markGrace", config::markGrace,
					"Highlight nearby Marks of Grace on the ground and minimap, with time left when known.");
				break;
			case THIEVING:
				resourceCheck(options, "Coin pouch space", "coinPouchRoom", config::coinPouchRoom,
					"Show room left in each coin pouch stack, using your Ardougne diary tier.");
				break;
			case RUNECRAFT:
				resourceCheck(options, "Essence pouches", "essencePouches", config::essencePouches,
					"Show stored essence on each pouch. Red with an exclamation mark means the pouch needs repair.");
				break;
			case COOKING:
				resourceCheck(options, "Cooking ranges", "cookingRanges", config::cookingRanges,
					"Highlight the closest nearby cooking range.");
				resourceCheck(options, "Cooking fires", "cookingFires", config::cookingFires,
					"Highlight the closest nearby cooking fire.");
				resourceCheck(options, "Batch counter", "cookingBatch", config::cookingBatch,
					"Estimate actions left from material use. Show Done briefly when supplies run out.");
				break;
			case HERBLORE:
				resourceCheck(options, "Grimy herbs", "grimyHerbs", config::grimyHerbs,
					"Outline unnoted grimy herbs in your inventory.");
				resourceCheck(options, "Batch counter", "herbloreBatch", config::herbloreBatch,
					"Estimate actions left from material use. Show Done briefly when supplies run out.");
				break;
			case FLETCHING:
				resourceCheck(options, "Missing strings", "fletchingStrings", config::fletchingStrings,
					"Mark unstrung bows or crossbows when you are out of matching strings.");
				resourceCheck(options, "Batch counter", "fletchingBatch", config::fletchingBatch,
					"Estimate actions left from material use. Show Done briefly when supplies run out.");
				break;
			case SMITHING:
				resourceCheck(options, "Anvils", "smithingAnvils", config::smithingAnvils,
					"Highlight the closest nearby anvil.");
				resourceCheck(options, "Furnaces", "smithingFurnaces", config::smithingFurnaces,
					"Highlight the closest nearby furnace. Shared with Crafting.");
				resourceCheck(options, "Batch counter", "smithingBatch", config::smithingBatch,
					"Estimate actions left from material use. Show Done briefly when supplies run out.");
				break;
			case CRAFTING:
				resourceCheck(options, "Furnaces", "smithingFurnaces", config::smithingFurnaces,
					"Highlight the closest nearby furnace. Shared with Crafting.");
				resourceCheck(options, "Spinning wheels", "craftingWheels", config::craftingWheels,
					"Highlight the closest nearby spinning wheel.");
				resourceCheck(options, "Looms", "craftingLooms", config::craftingLooms,
					"Highlight the closest nearby loom.");
				resourceCheck(options, "Pottery tools", "craftingPottery", config::craftingPottery,
					"Highlight the nearest pottery wheel and kiln.");
				resourceCheck(options, "Batch counter", "craftingBatch", config::craftingBatch,
					"Estimate actions left from material use. Show Done briefly when supplies run out.");
				break;
			case CONSTRUCTION:
				resourceCheck(options, "Plank sack count", "plankSackCount", config::plankSackCount,
					"Show all stored planks on your plank sack.");
				resourceCheck(options, "Batch counter", "constructionBatch", config::constructionBatch,
					"Estimate actions left from material use. Show Done briefly when supplies run out.");
				break;
			case SAILING:
				resourceCheck(options, "Shipwrecks", "sailingWrecks", config::sailingWrecks,
					"Outline salvage areas: green is ready, grey is depleted, red needs a higher level.");
				resourceCheck(options, "Trim sails", "sailingTrim", config::sailingTrim,
					"Highlight your sails while a gust can be trimmed for a speed boost.");
				resourceCheck(options, "Crystal extractor", "sailingExtractor", config::sailingExtractor,
					"Highlight and announce a crystal mote that is ready to harvest.");
				resourceCheck(options, "Sea encounters", "sailingEncounters", config::sailingEncounters,
					"Mark and announce castaways, lost shipments, clue caskets and other encounters.");
				resourceCheck(options, "Low boat health", "sailingBoatHealth", config::sailingBoatHealth,
					"Warn when your boat drops to a quarter of its hitpoints.");
				resourceCheck(options, "Wreck ran out", "sailingWreckAlert", config::sailingWreckAlert,
					"Flash the screen red when a wreck you are salvaging runs out.");
				break;
			case FIREMAKING:
				resourceCheck(options, "Wintertodt braziers", "wintertodtBraziers", config::wintertodtBraziers,
					"Highlight unlit and broken braziers near you.");
				resourceCheck(options, "Batch counter", "firemakingBatch", config::firemakingBatch,
					"Estimate actions left from material use. Show Done briefly when supplies run out.");
				break;
			default:
				return;
		}
		content.add(collapsibleCard("Skill helpers", true, body -> body.add(options)));
		content.add(Box.createVerticalStrut(8));
	}

	private void addMiningPanel(JPanel content)
	{
		addPeriodControls(content);
		addResourceControls(content, "Rock highlights", "miningTarget", MiningTarget.values(), plugin.resourceSettings()::miningTarget);

		JPanel xpCard = collapsibleCard("Mining XP", true, body ->
		{
			statXpValue = addRow(body, "XP", XP_COLOR);
			addCounterRow(body, "Clue geodes", StatCounter.CLUE_GEODES);
			addProgressRows(body, Skill.MINING);
		});
		content.add(xpCard);
		content.add(Box.createVerticalStrut(8));

		content.add(collapsibleCard("Motherlode sack", true, body ->
		{
			JLabel sack = addRow(body, "In sack", ACTION_COLOR);
			JLabel room = addRow(body, "Room left", PROFIT_COLOR);
			room.setToolTipText("Pay-dirt you can still mine after depositing what you carry.");
			statRows.add(stats ->
			{
				int left = plugin.getMotherlodeRoomLeft();
				sack.setText(plugin.getMotherlodeSack());
				room.setText(left < 0 ? "-" : formatCount(left));
				room.setForeground(left == 0 ? COST_COLOR : PROFIT_COLOR);
			});
			JPanel warning = new JPanel(new GridLayout(1, 1));
			warning.setBackground(CARD_BACKGROUND);
			warning.setAlignmentX(CENTER_ALIGNMENT);
			resourceCheck(warning, "Sack full warning", "motherlodeSack", plugin.resourceSettings()::motherlodeSack,
				"Label and notify when the pay-dirt you carry fills the rest of the sack.");
			body.add(warning);
		}));
		content.add(Box.createVerticalStrut(8));

		JPanel lootCard = collapsibleCard("Mining loot", true, body -> miningLootBody = body);
		content.add(lootCard);
	}

	private <T extends Enum<T>> void addResourceControls(JPanel content, String title, String key, T[] options, Supplier<T> selected)
	{
		SkillingToolkitConfig config = plugin.resourceSettings();
		content.add(collapsibleCard(title, true, body ->
		{
			JComboBox<T> choice = ToolkitControls.choice(options);
			choice.setAlignmentX(CENTER_ALIGNMENT);
			choice.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
			choice.setSelectedItem(selected.get());
			choice.getAccessibleContext().setAccessibleName(title);
			choice.setToolTipText("Choose what to highlight in the game world.");
			choice.addActionListener(event ->
			{
				Object value = choice.getSelectedItem();
				if (value != null && value != selected.get())
				{
					plugin.setResourceOption(key, value);
				}
			});
			resourceControls.add(() ->
			{
				if (choice.getSelectedItem() != selected.get() && !choice.isPopupVisible())
				{
					choice.setSelectedItem(selected.get());
				}
			});
			body.add(choice);
			JPanel settings = new JPanel();
			settings.setLayout(new BoxLayout(settings, BoxLayout.Y_AXIS));
			settings.setBackground(CARD_BACKGROUND);
			settings.setAlignmentX(CENTER_ALIGNMENT);
			settings.setVisible(choice.getSelectedIndex() > 0);
			if (selectedPanel.skill == Skill.FISHING)
			{
				resourceCheck(settings, "Spot moved warning", "fishingMoved", config::fishingMoved,
					"Show a brief warning when your fishing spot disappears.");
			}
			else if (selectedPanel.skill == Skill.MINING)
			{
				resourceCheck(settings, "Rock timers", "miningTimers", config::miningTimers,
					"Rock respawns and approximate time left on your Motherlode vein (~).");
			}
			else
			{
				resourceCheck(settings, "Tree timers", "woodcuttingTimers", config::woodcuttingTimers,
					"Tree respawns and approximate time left while chopping (~).");
			}
			JButton more = ToolkitControls.button("Display options");
			more.setForeground(MUTED_TEXT);
			more.setBackground(CARD_BACKGROUND);
			more.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
			more.setAlignmentX(CENTER_ALIGNMENT);
			ToolkitControls.disclosure(more, false);
			settings.add(more);
			JPanel display = new JPanel(new GridLayout(0, 1));
			display.setBackground(CARD_BACKGROUND);
			display.setVisible(false);
			more.addActionListener(event ->
			{
				display.setVisible(!display.isVisible());
				ToolkitControls.disclosure(more, display.isVisible());
			});
			resourceCheck(display, "Nearest only", "nearestResourceOnly", config::nearestResourceOnly,
				"One highlight per skill. Applies to fishing, mining and woodcutting.");
			resourceCheck(display, "Item icons", "resourceIcons", config::resourceIcons,
				"Show item icons for all resource highlights.");
			resourceCheck(display, "Minimap dots", "resourceMinimap", config::resourceMinimap,
				"Show all highlighted resources on the minimap.");
			resourceCheck(display, "Full inventory warning", "gatheringFull", config::gatheringFull,
				"Warn when your inventory fills during fishing, mining or woodcutting.");
			if (selectedPanel.skill != Skill.FISHING)
			{
				resourceCheck(display, "Respawn highlight", "resourceReady", config::resourceReady,
					"Mark timed rocks and trees in green for a moment when they return.");
				resourceCheck(display, "Outline objects", "resourceOutline", config::resourceOutline,
					"Outline the rock or tree itself instead of the ground under it.");
			}
			settings.add(display);
			resourceControls.add(() -> settings.setVisible(choice.getSelectedIndex() > 0));
			body.add(settings);
			JPanel alerts = new JPanel(new GridLayout(0, 1));
			alerts.setBackground(CARD_BACKGROUND);
			alerts.setAlignmentX(CENTER_ALIGNMENT);
			String drop = selectedPanel.skill == Skill.FISHING ? "Clue bottle"
				: selectedPanel.skill == Skill.MINING ? "Clue geode" : "Bird nest";
			resourceCheck(alerts, drop + " alert", "gatheringDrops", config::gatheringDrops,
				"Label and notify when one drops. Shared by fishing, mining and woodcutting.");
			body.add(alerts);
		}));
		content.add(Box.createVerticalStrut(8));
	}

	private void resourceCheck(JPanel parent, String label, String key, BooleanSupplier selected, String tooltip)
	{
		JCheckBox check = ToolkitControls.toggle(label, selected.getAsBoolean());
		check.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
		check.setAlignmentX(CENTER_ALIGNMENT);
		check.setBackground(CARD_BACKGROUND);
		check.setToolTipText(tooltip);
		check.addActionListener(event -> plugin.setResourceOption(key, check.isSelected()));
		resourceControls.add(() -> check.setSelected(selected.getAsBoolean()));
		parent.add(check);
	}

	private void addPeriodControls(JPanel content)
	{
		JPanel periodPanel = new JPanel(new GridLayout(1, 5, 1, 0));
		periodPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);
		periodPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
		for (SkillingToolkitStatsPeriod period : SkillingToolkitStatsPeriod.values())
		{
			periodPanel.add(periodButton(period));
		}
		content.add(periodPanel);
		content.add(Box.createVerticalStrut(8));
	}

	private JButton periodButton(SkillingToolkitStatsPeriod period)
	{
		JButton button = ToolkitControls.button(period == SkillingToolkitStatsPeriod.ALL_TIME ? "All" : period.getDisplayName());
		button.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
		button.setToolTipText(period.getDisplayName());
		button.addActionListener(e ->
		{
			selectedPeriod = period;
			refresh();
		});
		periodButtons.put(period, button);
		return button;
	}

	private void addQuickControls(JPanel content)
	{
		JPanel quickOptionsCard = collapsibleCard("Quick options", false, body ->
		{
			JPanel toggles = new JPanel(new GridLayout(0, 1, 4, 4));
			toggles.setBackground(CARD_BACKGROUND);
			toggles.setMaximumSize(new Dimension(Integer.MAX_VALUE, 300));
			addQuickToggle(toggles, "Compost", "<html><b>Compost</b><br>Show or hide compost patch markers.</html>", plugin::isCompostQuickEnabled, plugin::setCompostQuickEnabled);
			addQuickToggle(toggles, "Protection", "<html><b>Protection</b><br>Show or hide gardener payment checks.</html>", plugin::isProtectionQuickEnabled, plugin::setProtectionQuickEnabled);
			addQuickToggle(toggles, "Timers", "<html><b>Timers</b><br>Show or hide Anima patch timers.</html>", plugin::isPatchTimerQuickEnabled, plugin::setPatchTimerQuickEnabled);
			addQuickToggle(toggles, "Run timers", "<html><b>Run timers</b><br>Show or hide herb and birdhouse run countdowns in the panel.</html>", plugin::isRunCountdownsQuickEnabled, plugin::setRunCountdownsQuickEnabled);
			addQuickToggle(toggles, "Birdhouses", "<html><b>Birdhouses</b><br>Show or hide seeded birdhouse checks.</html>", plugin::isBirdhouseQuickEnabled, plugin::setBirdhouseQuickEnabled);
			addQuickToggle(toggles, "Inventory", "<html><b>Inventory</b><br>Show or hide inventory spaces infobox.</html>", plugin::isInventoryQuickEnabled, plugin::setInventoryQuickEnabled);
			addQuickToggle(toggles, "Herb sack", "<html><b>Herb sack</b><br>Show or hide herb sack contents on hover.</html>", plugin::isHerbSackViewerQuickEnabled, plugin::setHerbSackViewerQuickEnabled);
			addQuickToggle(toggles, "Clock", "<html><b>Clock</b><br>Show or hide the Trade tab clock.</html>", plugin::isClockQuickEnabled, plugin::setClockQuickEnabled);
			addQuickToggle(toggles, "Chat tabs", "<html><b>Chat tabs</b><br>Show or hide all Skilling Toolkit chat-tab trackers.</html>", plugin::isChatTrackersQuickEnabled, plugin::setChatTrackersQuickEnabled);
			body.add(toggles);

			body.add(Box.createVerticalStrut(8));
			JPanel resetRow = new JPanel(new GridLayout(0, 1, 4, 4));
			resetRow.setBackground(CARD_BACKGROUND);
			resetRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
			JButton resetTrackers = secondaryButton("Reset live trackers");
			resetTrackers.setToolTipText("<html><b>Reset live trackers</b><br>Clears current chat-tab XP, profit, cost, and actions.</html>");
			resetTrackers.addActionListener(e ->
			{
				plugin.resetAllTrackersQuick();
				setStatus("Trackers reset");
			});
			JButton resetMarkers = secondaryButton("Reset all markers");
			resetMarkers.setToolTipText("<html><b>Reset markers</b><br>Clears compost, protection, birdhouse, and patch timer data.</html>");
			resetMarkers.addActionListener(e ->
			{
				plugin.resetAllMarkersQuick();
				setStatus("Markers reset");
			});
			resetRow.add(resetTrackers);
			resetRow.add(resetMarkers);
			body.add(resetRow);

			statusLabel = new JLabel("Detailed options stay in settings", SwingConstants.CENTER);
			statusLabel.setForeground(MUTED_TEXT);
			statusLabel.setBorder(BorderFactory.createEmptyBorder(7, 0, 0, 0));
			body.add(centeredRow(statusLabel, CARD_BACKGROUND));
		});
		content.add(quickOptionsCard);
	}

	private JPanel farmingStatsCard(FarmingActivityType type, String title, String harvestLabel, String valueLabel, boolean showProfit)
	{
		return collapsibleCard(title, true, body ->
		{
			JLabel runs = addRow(body, "Runs", ACTION_COLOR);
			JLabel seeds = addRow(body, "Seeds", XP_COLOR);
			JLabel seedCost = addRow(body, "Seed cost", COST_COLOR);
			JLabel harvested = addRow(body, harvestLabel, XP_COLOR);
			JLabel harvestValue = addRow(body, valueLabel, PROFIT_COLOR);
			JLabel profit = showProfit ? addRow(body, "Profit", PROFIT_COLOR) : null;
			JLabel readyIn = type == FarmingActivityType.HERBS ? addRow(body, "Ready in", ACTION_COLOR) : null;
			addDivider(body);
			JLabel avgHarvested = addRow(body, harvestLabel + " per run", XP_COLOR);
			avgHarvested.setToolTipText("Total harvested divided by runs in the selected period.");
			JPanel controls = new JPanel();
			controls.setLayout(new BoxLayout(controls, BoxLayout.X_AXIS));
			controls.setBackground(CARD_BACKGROUND);
			controls.setAlignmentX(CENTER_ALIGNMENT);
			controls.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
			JButton start = secondaryButton("Start run");
			JButton end = secondaryButton("End run");
			start.setMargin(new java.awt.Insets(2, 2, 2, 2));
			end.setMargin(new java.awt.Insets(2, 2, 2, 2));
			start.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
			end.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
			start.setToolTipText("Keep this run open across breaks. The first patch counts the run.");
			end.setToolTipText("Finish grouping patches. The next patch starts a new run automatically.");
			start.addActionListener(e ->
			{
				plugin.farmingRun(type).keepOpen(System.currentTimeMillis());
				refresh();
			});
			end.addActionListener(e ->
			{
				plugin.farmingRun(type).end();
				refresh();
			});
			controls.add(start);
			controls.add(Box.createHorizontalStrut(4));
			controls.add(end);
			body.add(Box.createVerticalStrut(4));
			body.add(controls);
			farmingStatLabels.put(type, new FarmingStatsLabels(runs, seeds, seedCost, harvested, harvestValue, profit, readyIn, avgHarvested, start, end));
		});
	}

	private JPanel activityStatsCard(Skill skill, String title)
	{
		return collapsibleCard(title, true, body ->
		{
			activityStatsSkill = skill;
			activityStatsBody = body;
		});
	}

	private void refreshActivityStats(SkillingToolkitStats stats, Skill skill)
	{
		if (activityStatsBody == null || skill == null)
		{
			return;
		}

		List<ProcessedItemStats> items = stats.getActivityStats(skill);
		boolean thieving = skill == Skill.THIEVING;
		ProcessedItemStats source = thieving ? stats.getCurrentTheftStats() : null;
		if (unchanged(activityStatsBody, skill + (source == null ? "" : source.serialize()) + signature(items)))
		{
			return;
		}
		activityStatsBody.removeAll();
		if (source == null && items.isEmpty())
		{
			JLabel empty = new JLabel(thieving ? "No thefts yet" : skill == Skill.FISHING ? "No catches yet" : "No activity yet", SwingConstants.CENTER);
			empty.setForeground(MUTED_TEXT);
			empty.setBorder(BorderFactory.createEmptyBorder(5, 0, 1, 0));
			activityStatsBody.add(centeredRow(empty, CARD_BACKGROUND));
			activityStatsBody.revalidate();
			activityStatsBody.repaint();
			return;
		}

		ProcessedItemStats current = source == null ? items.get(0) : source;
		if (source != null)
		{
			items.removeIf(entry -> !source.getActivityName().equals(entry.getActivityName()));
		}
		JLabel item = addRow(activityStatsBody, source != null ? "Source" : "Item", XP_COLOR);
		String name = source == null ? plugin.getStatsItemName(current.getItemId()) : source.getActivityName();
		item.setText(shorten(name, 19));
		item.setToolTipText(name);
		JLabel processed = addRow(activityStatsBody, source != null ? "Actions" : "Processed", XP_COLOR);
		processed.setText(formatCount(current.getProcessed()));
		JLabel xp = addRow(activityStatsBody, "XP", XP_COLOR);
		xp.setText(formatXp(current.getXp()));
		JLabel xpHour = addRow(activityStatsBody, "XP/hr", XP_COLOR);
		xpHour.setText(formatXpPerHour(current));
		JLabel output = addRow(activityStatsBody, "Output", PROFIT_COLOR);
		output.setText(formatGp(current.getOutputValue()));
		JLabel cost = addRow(activityStatsBody, "Cost", COST_COLOR);
		cost.setText(formatGp(current.getInputCost()));
		JLabel profit = addRow(activityStatsBody, "Profit", current.getProfit() >= 0 ? PROFIT_COLOR : COST_COLOR);
		profit.setText(formatProfitGp(current.getProfit()));
		JLabel gpPerXp = addRow(activityStatsBody, "GP/XP", current.getProfit() >= 0 ? PROFIT_COLOR : COST_COLOR);
		gpPerXp.setText(formatGpPerXp(current));

		// Outside thieving the newest item is the one shown above, so the list starts after it.
		int first = source != null ? 0 : 1;
		if (source == null && items.size() <= first)
		{
			activityStatsBody.revalidate();
			activityStatsBody.repaint();
			return;
		}
		addDivider(activityStatsBody);
		JLabel recent = new JLabel(items.isEmpty() ? "No loot recorded" : source != null ? "Recent items" : "Earlier items",
			SwingConstants.CENTER);
		recent.setForeground(MUTED_TEXT);
		recent.setBorder(BorderFactory.createEmptyBorder(0, 0, 2, 0));
		if (source != null)
		{
			recent.setToolTipText("The ten item types you stole most recently from this source. Right-click one to ignore it.");
		}
		activityStatsBody.add(centeredRow(recent, CARD_BACKGROUND));
		// A stall gives many item types; four rows hid most of the loot from that source.
		int limit = Math.min(source != null ? 10 : first + 5, items.size());
		for (int index = first; index < limit; index++)
		{
			ProcessedItemStats recentItem = items.get(index);
			JLabel recentValue = addRow(activityStatsBody, plugin.getStatsItemName(recentItem.getItemId()), recentItem.getProfit() >= 0 ? PROFIT_COLOR : COST_COLOR);
			recentValue.setText(source == null ? formatActivitySummary(recentItem) : formatCount(recentItem.getProcessed()) + " | " + formatGp(recentItem.getOutputValue()));
			if (source != null)
			{
				offerIgnore((JPanel) recentValue.getParent(), recentItem.getItemId());
			}
		}

		activityStatsBody.revalidate();
		activityStatsBody.repaint();
	}

	private void refreshMiningLoot(SkillingToolkitStats stats)
	{
		if (miningLootBody == null)
		{
			return;
		}

		List<ProcessedItemStats> items = stats.getActivityStats(Skill.MINING);
		if (unchanged(miningLootBody, signature(items)))
		{
			return;
		}
		miningLootBody.removeAll();
		long totalValue = 0L;
		for (ProcessedItemStats item : items)
		{
			totalValue += item.getOutputValue();
		}

		JLabel total = addRow(miningLootBody, "Total value", PROFIT_COLOR);
		total.setText(formatGp(totalValue));
		addDivider(miningLootBody);

		if (items.isEmpty())
		{
			JLabel empty = new JLabel("No mining loot yet", SwingConstants.CENTER);
			empty.setForeground(MUTED_TEXT);
			empty.setBorder(BorderFactory.createEmptyBorder(5, 0, 1, 0));
			miningLootBody.add(centeredRow(empty, CARD_BACKGROUND));
		}
		else
		{
			JPanel grid = new JPanel(new GridLayout(0, 1, 4, 4));
			grid.setBackground(CARD_BACKGROUND);
			for (ProcessedItemStats item : items)
			{
				JPanel tile = miningLootTile(item);
				offerIgnore(tile, item.getItemId());
				grid.add(tile);
			}
			miningLootBody.add(grid);
		}

		miningLootBody.revalidate();
		miningLootBody.repaint();
	}

	/** Right-click menu that leaves this item out of loot from now on. */
	private void offerIgnore(JPanel row, int itemId)
	{
		String name = plugin.getStatsItemName(itemId);
		if (itemId <= 0 || name == null || name.isBlank())
		{
			return;
		}
		JMenuItem ignore = new JMenuItem("Ignore " + name);
		ignore.setToolTipText("New " + name + " is left out of loot value, profit and this list. Edit the list in Trackers > Ignored loot.");
		ignore.addActionListener(event -> plugin.ignoreLoot(name));
		JPopupMenu menu = new JPopupMenu();
		menu.add(ignore);
		row.setComponentPopupMenu(menu);
		inheritPopup(row);
	}

	private static void inheritPopup(java.awt.Container parent)
	{
		for (java.awt.Component child : parent.getComponents())
		{
			if (child instanceof JComponent)
			{
				((JComponent) child).setInheritsPopupMenu(true);
				inheritPopup((JComponent) child);
			}
		}
	}

	/** Rows are only rebuilt when what they show has changed, so tooltips and icons stay put between ticks. */
	private boolean unchanged(JPanel body, String signature)
	{
		String shown = selectedPeriod + signature;
		if (shown.equals(body.getClientProperty("shown")) && body.getComponentCount() > 0)
		{
			return true;
		}
		body.putClientProperty("shown", shown);
		return false;
	}

	private String signature(List<ProcessedItemStats> items)
	{
		StringBuilder signature = new StringBuilder();
		for (ProcessedItemStats item : items)
		{
			// Item names arrive a moment after the first time an item is seen.
			signature.append('|').append(item.serialize()).append(plugin.getStatsItemName(item.getItemId()));
		}
		return signature.toString();
	}

	private JLabel[] addNamedRow(JPanel parent, Color valueColor)
	{
		JLabel value = addRow(parent, "-", valueColor);
		JLabel name = (JLabel) ((BorderLayout) value.getParent().getLayout()).getLayoutComponent(BorderLayout.CENTER);
		return new JLabel[] {name, value};
	}

	private JPanel miningLootTile(ProcessedItemStats item)
	{
		JPanel tile = new JPanel(new BorderLayout(4, 0));
		tile.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		tile.setBorder(BorderFactory.createEmptyBorder(3, 3, 3, 3));

		JLabel icon = new JLabel();
		plugin.addStatsItemImage(icon, item.getItemId(), item.getProcessed());
		tile.add(icon, BorderLayout.WEST);

		JPanel details = new JPanel();
		details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
		details.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		JLabel name = new JLabel(shorten(plugin.getStatsItemName(item.getItemId()), 16));
		name.setForeground(ColorScheme.TEXT_COLOR);
		JLabel quantity = new JLabel(formatCount(item.getProcessed()) + " | " + formatGp(item.getOutputValue()));
		quantity.setForeground(PROFIT_COLOR);
		details.add(name);
		details.add(quantity);
		tile.add(details, BorderLayout.CENTER);
		tile.setToolTipText(plugin.getStatsItemName(item.getItemId()) + ": " + formatCount(item.getProcessed()) + " (" + formatGp(item.getOutputValue()) + ")");
		return tile;
	}

	private JButton secondaryButton(String text)
	{
		return ToolkitControls.button(text);
	}

	private void addQuickToggle(JPanel parent, String label, String tooltip, BooleanSupplier isEnabled, Consumer<Boolean> setEnabled)
	{
		JButton button = ToolkitControls.button("");
		button.setToolTipText(tooltip);
		QuickToggle toggle = new QuickToggle(label, isEnabled, setEnabled, button);
		button.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseEntered(MouseEvent event)
			{
				button.setBackground(toggle.isEnabled.getAsBoolean() ? TOGGLE_HOVER_BACKGROUND : TOGGLE_OFF_HOVER_BACKGROUND);
			}

			@Override
			public void mouseExited(MouseEvent event)
			{
				refreshQuickControls();
			}
		});
		button.addActionListener(e ->
		{
			boolean enabled = !toggle.isEnabled.getAsBoolean();
			toggle.setEnabled.accept(enabled);
			setStatus(label + (enabled ? " on" : " off"));
			refresh();
		});
		quickToggles.add(toggle);
		parent.add(button);
	}

	private void refreshQuickControls()
	{
		for (QuickToggle toggle : quickToggles)
		{
			boolean enabled = toggle.isEnabled.getAsBoolean();
			toggle.button.setText(toggle.label + ": " + (enabled ? "On" : "Off"));
			toggle.button.setForeground(enabled ? ON_COLOR : OFF_COLOR);
			toggle.button.setBackground(enabled ? TOGGLE_ON_BACKGROUND : ColorScheme.DARKER_GRAY_COLOR);
		}
	}

	private void setStatus(String text)
	{
		if (statusLabel != null)
		{
			statusLabel.setText(text);
		}
	}

	private JPanel collapsibleCard(String title, boolean initiallyExpanded, Consumer<JPanel> buildBody)
	{
		JPanel card = new JPanel();
		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
		card.setBackground(CARD_BACKGROUND);
		card.setBorder(BorderFactory.createLineBorder(ColorScheme.DARKER_GRAY_COLOR));
		card.setAlignmentX(CENTER_ALIGNMENT);
		card.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

		JButton header = ToolkitControls.button(title);
		header.setFont(FontManager.getRunescapeBoldFont());
		header.setForeground(ColorScheme.BRAND_ORANGE);
		header.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		header.setBorder(BorderFactory.createEmptyBorder(6, 8, 5, 8));
		header.setToolTipText("<html><b>" + title + "</b><br>Click to show or hide this section.</html>");
		header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));

		JPanel headerRow = new JPanel(new BorderLayout());
		headerRow.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		headerRow.setAlignmentX(CENTER_ALIGNMENT);
		headerRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
		headerRow.add(header, BorderLayout.CENTER);

		JPanel body = new JPanel();
		body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
		body.setBackground(CARD_BACKGROUND);
		body.setBorder(BorderFactory.createEmptyBorder(4, 7, 7, 7));
		body.setAlignmentX(CENTER_ALIGNMENT);
		body.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
		buildBody.accept(body);
		body.setVisible(initiallyExpanded);

		ToolkitControls.disclosure(header, initiallyExpanded);
		header.addActionListener(e ->
		{
			boolean expanded = !body.isVisible();
			body.setVisible(expanded);
			ToolkitControls.disclosure(header, expanded);
			card.revalidate();
			card.repaint();
		});

		card.add(headerRow);
		card.add(body);
		return card;
	}

	private JLabel addRow(JPanel parent, String labelText, Color valueColor)
	{
		JPanel row = new JPanel(new BorderLayout(8, 0));
		row.setBackground(parent.getBackground());
		row.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));

		JLabel label = new JLabel(labelText);
		label.setForeground(ColorScheme.TEXT_COLOR);
		JLabel value = new JLabel("0", SwingConstants.RIGHT);
		value.setForeground(valueColor);
		value.setFont(FontManager.getDefaultBoldFont());

		label.setToolTipText(labelText);
		row.add(label, BorderLayout.CENTER);
		row.add(value, BorderLayout.EAST);
		parent.add(row);
		return value;
	}

	private void addDivider(JPanel parent)
	{
		JPanel wrapper = new JPanel(new BorderLayout());
		wrapper.setBackground(parent.getBackground());
		wrapper.setBorder(BorderFactory.createEmptyBorder(5, 0, 4, 0));
		wrapper.setAlignmentX(CENTER_ALIGNMENT);
		wrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, 10));

		JPanel line = new JPanel();
		line.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		line.setPreferredSize(new Dimension(1, 1));

		wrapper.add(line, BorderLayout.CENTER);
		parent.add(wrapper);
	}

	private JPanel centeredRow(JLabel label)
	{
		return centeredRow(label, ColorScheme.DARK_GRAY_COLOR);
	}

	private JPanel centeredRow(JLabel label, Color background)
	{
		JPanel row = new JPanel(new BorderLayout());
		row.setBackground(background);
		row.setAlignmentX(CENTER_ALIGNMENT);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, label.getPreferredSize().height + 8));
		row.add(label, BorderLayout.CENTER);
		return row;
	}

	private String formatTopSkill(SkillingToolkitStats stats)
	{
		Skill skill = stats.getTopSkill();
		if (skill == null)
		{
			return "-";
		}

		return formatSkillName(skill) + " " + QuantityFormatter.quantityToStackSize(stats.getTopSkillXp()).toLowerCase(Locale.ENGLISH);
	}

	private String formatSkillName(Skill skill)
	{
		String name = skill.getName();
		if (name == null || name.isBlank())
		{
			name = skill.name().toLowerCase(Locale.ENGLISH);
			return Character.toUpperCase(name.charAt(0)) + name.substring(1);
		}

		return name;
	}

	private String formatGp(long value)
	{
		return QuantityFormatter.quantityToStackSize(value).toLowerCase(Locale.ENGLISH) + " gp";
	}

	private String formatProfitGp(long value)
	{
		String prefix = value < 0 ? "-" : "";
		return prefix + QuantityFormatter.quantityToStackSize(Math.abs(value)).toLowerCase(Locale.ENGLISH) + " gp";
	}

	private String formatXp(long xp)
	{
		return QuantityFormatter.quantityToStackSize(xp).toLowerCase(Locale.ENGLISH) + " xp";
	}

	private String formatCount(long count)
	{
		return QuantityFormatter.quantityToStackSize(count).toLowerCase(Locale.ENGLISH);
	}

	private String formatAverageCount(long total, long runs)
	{
		if (runs <= 0)
		{
			return "-";
		}

		double average = (double) total / runs;
		long rounded = Math.round(average);
		if (Math.abs(average - rounded) < 0.05)
		{
			return formatCount(rounded);
		}

		if (average >= 1000D)
		{
			return formatCount(rounded);
		}

		return String.format(Locale.ENGLISH, "%.1f", average);
	}

	private String formatAverageGp(long total, long runs)
	{
		if (runs <= 0)
		{
			return "-";
		}

		return formatGp(Math.round((double) total / runs));
	}

	private String formatActivitySummary(ProcessedItemStats item)
	{
		return formatCount(item.getProcessed()) + " | " + formatXp(item.getXp());
	}

	private String formatXpPerHour(ProcessedItemStats item)
	{
		long durationMillis = item == null ? 0L : item.getDurationMillis();
		if (durationMillis < 10_000L || item.getXp() <= 0)
		{
			return "-";
		}

		long xpPerHour = Math.round((double) item.getXp() * 3_600_000D / durationMillis);
		return QuantityFormatter.quantityToStackSize(xpPerHour).toLowerCase(Locale.ENGLISH) + " xp/h";
	}

	private void setCountdownText(JLabel label, boolean enabled, long readyAtMillis)
	{
		if (label == null)
		{
			return;
		}

		if (!enabled)
		{
			label.setText("Off");
			label.setForeground(MUTED_TEXT);
			return;
		}

		long remainingMillis = readyAtMillis - System.currentTimeMillis();
		boolean ready = readyAtMillis > 0L && remainingMillis <= 0L;
		label.setText(formatCountdown(readyAtMillis));
		label.setForeground(ready ? PROFIT_COLOR : ACTION_COLOR);
	}

	private String formatCountdown(long readyAtMillis)
	{
		if (readyAtMillis <= 0L)
		{
			return "-";
		}

		long remainingMillis = readyAtMillis - System.currentTimeMillis();
		if (remainingMillis <= 0L)
		{
			return "Ready";
		}

		long totalMinutes = (remainingMillis + 59_999L) / 60_000L;
		long hours = totalMinutes / 60L;
		long minutes = totalMinutes % 60L;
		if (hours > 0L)
		{
			return hours + "h " + minutes + "m";
		}

		return minutes + "m";
	}

	private String formatGpPerXp(ProcessedItemStats item)
	{
		if (item.getXp() <= 0)
		{
			return "-";
		}

		double gpPerXp = (double) item.getProfit() / item.getXp();
		String prefix = gpPerXp > 0D ? "+" : "";
		double absolute = Math.abs(gpPerXp);
		String number = absolute >= 100D
			? String.format(Locale.ENGLISH, "%.0f", gpPerXp)
			: String.format(Locale.ENGLISH, absolute < 0.1D ? "%.3f" : "%.1f", gpPerXp);
		return prefix + number + " gp/xp";
	}

	private static String shorten(String value, int maxLength)
	{
		if (value == null || value.length() <= maxLength)
		{
			return value == null ? "" : value;
		}

		if (maxLength <= 1)
		{
			return value.substring(0, Math.max(0, maxLength));
		}

		return value.substring(0, maxLength - 1) + ".";
	}

	private static PanelSelection[] createPanelSelections()
	{
		List<PanelSelection> selections = new ArrayList<>();
		selections.add(OVERVIEW_SELECTION);
		for (Skill skill : SkillingToolkitPlugin.SKILLING_TRACKER_SKILLS)
		{
			selections.add(new PanelSelection(getSkillDisplayName(skill), skill));
		}

		return selections.toArray(new PanelSelection[0]);
	}

	private static String getSkillDisplayName(Skill skill)
	{
		String name = skill.getName();
		if (name == null || name.isBlank())
		{
			name = skill.name().toLowerCase(Locale.ENGLISH);
			return Character.toUpperCase(name.charAt(0)) + name.substring(1);
		}

		return name;
	}

	private static final class PanelSelection
	{
		private final String displayName;
		private final Skill skill;

		private PanelSelection(String displayName, Skill skill)
		{
			this.displayName = displayName;
			this.skill = skill;
		}

		@Override
		public String toString()
		{
			return displayName;
		}
	}

	private static final class QuickToggle
	{
		private final String label;
		private final BooleanSupplier isEnabled;
		private final Consumer<Boolean> setEnabled;
		private final JButton button;

		private QuickToggle(String label, BooleanSupplier isEnabled, Consumer<Boolean> setEnabled, JButton button)
		{
			this.label = label;
			this.isEnabled = isEnabled;
			this.setEnabled = setEnabled;
			this.button = button;
		}
	}

	private static final class FarmingStatsLabels
	{
		private final JLabel runs;
		private final JLabel seeds;
		private final JLabel seedCost;
		private final JLabel harvested;
		private final JLabel harvestValue;
		private final JLabel profit;
		private final JLabel readyIn;
		private final JLabel avgHarvested;
		private final JButton start;
		private final JButton end;

		private FarmingStatsLabels(
			JLabel runs,
			JLabel seeds,
			JLabel seedCost,
			JLabel harvested,
			JLabel harvestValue,
			JLabel profit,
			JLabel readyIn,
			JLabel avgHarvested,
			JButton start,
			JButton end)
		{
			this.runs = runs;
			this.seeds = seeds;
			this.seedCost = seedCost;
			this.harvested = harvested;
			this.harvestValue = harvestValue;
			this.profit = profit;
			this.readyIn = readyIn;
			this.avgHarvested = avgHarvested;
			this.start = start;
			this.end = end;
		}
	}
}
