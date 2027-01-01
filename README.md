# Skilling Toolkit

Skilling Toolkit brings practical skilling helpers and session tracking into one RuneLite plugin.

> **Development status**
>
> Skilling Toolkit is still in active development. If you find something that does not work as expected, or have an idea for a useful new feature, we would love to hear your feedback and suggestions.

## Community

Join the Arber Plugins Discord for feature suggestions, bug reports, support, and plugin updates:

https://discord.gg/utYem4XhQS

## Features

### Skill helpers

Each helper is optional and starts off. Enable it from the relevant skill in the sidebar or in **Skill helpers** in settings. Switching panels does not disable a helper.

- **Agility**: marks nearby Marks of Grace on the ground and minimap. The label shows remaining time when available and turns red for the last 30 seconds.
- **Sailing**: five helpers that only run while you are aboard a boat. See **Sailing** below.
- **Thieving**: the bottom of each coin pouch stack shows how many more fit at your Ardougne diary tier (+5 means room for five). Full stacks show **Full**.
- **Runecraft**: see the essence inside each pouch. A red exclamation point indicates a degraded pouch.
- **Herblore**: highlights unnoted grimy herbs in green. **Fletching**: highlights common unstrung bows and crossbows in orange if you have no matching strings.
- **Construction**: see the total in your plank sack. Stored planks count toward Construction batches.
- **Firemaking**: highlights broken or unlit Wintertodt braziers. The highlight disappears once lit.
- **Cooking**, **Smithing** and **Crafting**: highlight the closest supported station of each selected type within 12 tiles on your floor. Includes ranges, fires, anvils, furnaces, spinning wheels, looms and pottery tools. Furnace settings are shared. Proximity does not guarantee a walking route or access.

**Batch counter** is available independently for Cooking, Herblore, Fletching, Smithing, Crafting, Construction and Firemaking. It stays visible through a failed iron smelt, and thread is counted as five items per piece. The infobox uses the last observed material costs and XP to estimate how many more actions fit in your current supplies. Hover for the limiting material, the XP left in your supplies and whether they reach the next level. A batch that stops with supplies left briefly shows **Idle** after about seven seconds. **Done** means not enough material for one more identical action. Banking clears the estimate. Variable recipes, multiple actions in one tick and changes without XP may affect it; the counter does not modify GP or XP history.

### Level progress

- Every skill panel shows your level with the percentage towards the next one, **XP to level**, **XP/hr now**, **Time to level** and **Actions to level**. Virtual levels are shown past 99.
- The rate covers this session only and leaves out breaks longer than one minute, so it does not drop while you bank or stand still. It appears after about 30 seconds of training.
- **Actions to level** uses the average of your last eight XP drops, so it follows what you are doing right now. All five values reset when you log into another account.
- **Next levels** in the overview lists up to three skills you are training this session, the one closest to its next level first, with the time left at the current rate.

### Sailing

- Sailing has its own panel with XP for every period, level progress, **Boat health** and a **Sails trimmed** counter.
- **Shipwrecks** outlines the salvage area of nearby wrecks: green is ready, grey is depleted and red with a level label needs a higher Sailing level. The outline stays visible while your boat is inside the area.
- **Trim sails** highlights your sails while a gust can be trimmed, including Fremennik, ghost and pirate sails. **Crystal extractor** highlights the extractor and notifies you once when a mote is ready to harvest.
- **Sea encounters** marks castaways, lost shipments, clue caskets, clue turtles, giant clams, mysterious glows and the ocean man, with one notification per encounter.
- **Low boat health** shows a red label and notifies you once when your boat drops to a quarter of its hitpoints.
- **Wreck ran out** flashes the screen red for a few seconds and notifies you when a shipwreck you are salvaging runs out. Only the wrecks your boat was in reach of while salvaging gave Sailing XP are watched, so other wrecks nearby never trigger it, and sailing away ends the watch.
- Notifications follow your RuneLite notification settings. Resource highlights for fishing, mining and woodcutting are hidden while you are aboard.

### Skill results

- **Agility**: lap counter for the selected period, the course name and your total laps there, measured XP per lap and **Laps to level**. XP per lap, **Lap time** and **Best lap** appear after the second lap message on the same course. A pause of more than ten minutes between two laps is not counted as a lap time.
- **Cooking**: cooked and burnt food with the burn rate. Food counts as cooked when a Cooking XP drop comes with an ingredient leaving your inventory and a product arriving, so XP lamps and quest rewards are not counted. Wine is not counted, because its XP arrives after it ferments.
- **Thieving**: **Pickpockets** in **All sources** shows successful pickpockets out of all attempts.
- **Fishing**, **Mining** and **Woodcutting**: clue bottles, clue geodes and bird nests found in the selected period. Clue geodes are counted while you mine and clue bottles while you fish, each with its own count. Turn on the **Clue bottle**, **Clue geode** or **Bird nest alert** in the highlight card for a label above your character and a notification when one drops. It is one shared setting, off by default.

### Resource highlights

- Choose a resource in **Fishing**, **Mining** or **Woodcutting**, or in **Resource highlights** in settings. Each filter defaults to **Off**. The highlights work with the sidebar closed.
- Fishing marks loaded spots in blue, the current spot in yellow, and a flying fish at a minnow spot in red. **Spot moved warning** briefly labels the old tile when your active spot disappears.
- Mining highlights supported rocks and Motherlode veins in orange, including the rocks in the Trahaearn mine in Prifddinas. Woodcutting marks supported, choppable trees in green. Both search within 12 tiles.
- **Rock timers** and **Tree timers** show blue respawn countdowns for selected resources when the game reports a timer and the toolkit has seen the live resource disappear. **Respawn highlight** marks the resource green for three seconds when it actually returns, not just when the clock expires. Leaving the area or hopping worlds clears local timers.
- A yellow **~** marks estimated time left on the tree you are chopping or your Motherlode vein. It turns orange near the end. Estimates start with your first observed swing or pay-dirt, so another player's earlier work can shorten them. No active estimate is shown for ordinary single-ore rocks or player-grown trees.
- **Display options** includes a shared **Full inventory warning** (off by default) for fishing, mining and woodcutting. It appears briefly when the last free slot fills during gathering.
- **Nearest only**, **Item icons** and **Minimap dots** apply to all three skills. Distance is straight to the resource, not a walking route. If you also use RuneLite's Fishing overlays, disable overlapping visuals in one plugin.
- **Outline objects** under the Mining and Woodcutting display options outlines the rock, tree or workstation itself instead of the ground under it. Fishing spots keep the tile. It is off by default.

### Farming

- Enable **Crop warnings** to label dead and diseased crops directly above supported patches.
- Grey and colored compost bucket markers show whether a patch still needs compost.
- Gardener payment checks mark protected crops on supported patches.
- Attas, Iasor, and Kronos timers show their remaining lifetime in hours and minutes.
- Farming run statistics track herb, allotment, and hops runs with per-run averages.
- Runs start on a harvest, planting, or confirmed clear and group activity of the same type for 15 minutes after the last action. Use **Start run** or **Keep open** for a longer break, then **End run**. Starting and cancelling without working a patch does not add a run.
- Seed box planting uses the patch state or the change in box contents, with Farming XP as confirmation. The seed is counted on the same game tick as that XP, and the planting click is remembered for one minute while you walk to the patch. Filling or emptying the seed box is not counted as planting. Open herb sack harvests are estimated from the crop and XP when herbs bypass the inventory, and the estimate waits up to 90 seconds for you to reach the patch.
- **Herb run notification** in the Farming panel notifies you once when the herb run countdown reaches zero. It is off by default.
- Saved patch state survives RuneLite restarts and can be reset from the plugin settings or sidebar.

### Hunter

- Seeded bird houses receive a check marker until they are ready or emptied.
- **Ready notification** in the Birdhouses card notifies you once when the birdhouse countdown reaches zero. It is off by default.
- Run countdowns of an hour or more are shown as hours and minutes, for example **1h20**.
- Birdhouse statistics track runs, Hunter XP, nests, nest value, and per-run averages.
- Nest value uses the empty nest price for all types. Opening a nest does not add another nest or the value of its contents.

### Thieving

- Current activity groups XP, loot value, costs, profit and GP/XP by stall or pickpocket target. Recent items show names, quantities and values for up to ten item types from that source.
- **Recent items** lists the ten item types you stole most recently from the current source in the selected period. An item leaves the list when ten newer types have been stolen from that source, or when the period ends.
- Right-click an item in **Recent items** or in the Mining loot log and choose **Ignore** to leave it out of loot value, profit and item lists from then on. Loot that is already counted stays. Edit the list in **Trackers > Ignored loot**: item names separated by commas, with `*` for any text, for example `* seed`. Farming and birdhouse run statistics are not affected.
- The XP rate of each item counts only the time you spent on that item. Each period keeps up to 60 Thieving item types and 30 item types for every other skill.
- **All sources** adds up actions, XP, loot value, costs and profit for every stall and target in the selected period, with a combined XP rate. Both rates exclude gaps longer than one minute. Older item history has no source information and is not assigned to a stall retroactively.

### Mining

- The Mining panel shows a loot log with real item icons, names, quantities, and total value.
- Motherlode Mine sack withdrawals are tracked as ore rewards without counting pay-dirt a second time.
- Motherlode Mine gems found through chat messages are included in the loot log.
- The **Motherlode sack** card shows the pay-dirt in the sack against its capacity, with the upgraded sack detected, and **Room left** after the pay-dirt you carry.
- **Sack full warning** shows a **Sack full** label and notifies you once when the pay-dirt you carry fills the rest of the sack. It is off by default.

### Trackers and interface

- Dynamic chat-tab trackers show XP, top skill, profit, cost, and actions in the order they become active.
- When PvM Toolkit is also enabled, explicit PvM chat-tab choices stay stable; the `All` chat tab can still switch manually between toolkit views.
- The Trade tab remains a local 24-hour clock.
- The inventory infobox shows free slots and inventory value.
- The herb sack viewer shows the last checked sack contents and estimated value when hovering the sack.
- Sidebar statistics include an overview plus a skill dropdown with dedicated skill panels ready for detailed trackers.
- Statistics are available for day, week, month, year, and all time. They are saved every six seconds, when you log out and when RuneLite closes.
- Resetting a period's overview GP leaves the live chat trackers, other periods, XP and individual skill statistics unchanged.
- Inventory value can use either Grand Exchange guide prices or RuneLite prices.
- Price tracking ignores common skilling transformations such as herb cleaning, birdhouse crafting, price checker returns, and opened bird nests.

Skilling Toolkit coordinates its chat tabs and inventory infobox with PvM Toolkit when both plugins are enabled. Each plugin also works independently.

## Development

Java 11 is required. Start the RuneLite development client with:

```powershell
.\gradlew.bat run
```

## License

Skilling Toolkit is licensed under the BSD 2-Clause License. See `LICENSE`.
