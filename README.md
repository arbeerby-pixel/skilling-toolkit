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
- **Thieving**: the bottom of each coin pouch stack shows how many more fit at your Ardougne diary tier (+5 means room for five). Full stacks show **Full**.
- **Runecraft**: see the essence inside each pouch. A red exclamation point indicates a degraded pouch.
- **Herblore**: highlights unnoted grimy herbs in green. **Fletching**: highlights common unstrung bows and crossbows in orange if you have no matching strings.
- **Construction**: see the total in your plank sack. Stored planks count toward Construction batches.
- **Firemaking**: highlights broken or unlit Wintertodt braziers. The highlight disappears once lit.
- **Cooking**, **Smithing** and **Crafting**: highlight the closest supported station of each selected type within 12 tiles on your floor. Includes ranges, fires, anvils, furnaces, spinning wheels, looms and pottery tools. Furnace settings are shared. Proximity does not guarantee a walking route or access.

**Batch counter** is available independently for Cooking, Herblore, Fletching, Smithing, Crafting, Construction and Firemaking. The infobox uses the last observed material costs and XP to estimate how many more actions fit in your current supplies. Hover for the limiting material. A batch that stops with supplies left briefly shows **Idle** after about seven seconds. **Done** means not enough material for one more identical action. Banking clears the estimate. Variable recipes, multiple actions in one tick and changes without XP may affect it; the counter does not modify GP or XP history.

### Resource highlights

- Choose a resource in **Fishing**, **Mining** or **Woodcutting**, or in **Resource highlights** in settings. Each filter defaults to **Off**. The highlights work with the sidebar closed.
- Fishing marks loaded spots in blue, the current spot in yellow, and a flying fish at a minnow spot in red. **Spot moved warning** briefly labels the old tile when your active spot disappears.
- Mining highlights supported rocks and Motherlode veins in orange. Woodcutting marks supported, choppable trees in green. Both search within 12 tiles.
- **Rock timers** and **Tree timers** show blue respawn countdowns for selected resources when the game reports a timer and the toolkit has seen the live resource disappear. **Respawn highlight** marks the resource green for three seconds when it actually returns, not just when the clock expires. Leaving the area or hopping worlds clears local timers.
- A yellow **~** marks estimated time left on the tree you are chopping or your Motherlode vein. It turns orange near the end. Estimates start with your first observed swing or pay-dirt, so another player's earlier work can shorten them. No active estimate is shown for ordinary single-ore rocks or player-grown trees.
- **Display options** includes a shared **Full inventory warning** (off by default) for fishing, mining and woodcutting. It appears briefly when the last free slot fills during gathering.
- **Nearest only**, **Item icons** and **Minimap dots** apply to all three skills. Distance is straight to the resource, not a walking route. If you also use RuneLite's Fishing overlays, disable overlapping visuals in one plugin.

### Farming

- Enable **Crop warnings** to label dead and diseased crops directly above supported patches.
- Grey and colored compost bucket markers show whether a patch still needs compost.
- Gardener payment checks mark protected crops on supported patches.
- Attas, Iasor, and Kronos timers show their remaining lifetime in hours and minutes.
- Farming run statistics track herb, allotment, and hops runs with per-run averages.
- Runs start on a harvest, planting, or confirmed clear and group activity of the same type for 15 minutes after the last action. Use **Start run** or **Keep open** for a longer break, then **End run**. Starting and cancelling without working a patch does not add a run.
- Seed box planting uses the patch state or the change in box contents, with Farming XP as confirmation. Open herb sack harvests are estimated from the crop and XP when herbs bypass the inventory.
- Saved patch state survives RuneLite restarts and can be reset from the plugin settings or sidebar.

### Hunter

- Seeded bird houses receive a check marker until they are ready or emptied.
- Birdhouse statistics track runs, Hunter XP, nests, nest value, and per-run averages.
- Nest value uses the empty nest price for all types. Opening a nest does not add another nest or the value of its contents.

### Thieving

- Current activity groups XP, loot value, costs, profit and GP/XP by stall or pickpocket target. Recent items show names, quantities and values for that source.
- The Thieving XP card combines rates across sources. Both rates exclude gaps longer than one minute. Older item history has no source information and is not assigned to a stall retroactively.

### Mining

- The Mining panel shows a loot log with real item icons, names, quantities, and total value.
- Motherlode Mine sack withdrawals are tracked as ore rewards without counting pay-dirt a second time.
- Motherlode Mine gems found through chat messages are included in the loot log.

### Trackers and interface

- Dynamic chat-tab trackers show XP, top skill, profit, cost, and actions in the order they become active.
- When PvM Toolkit is also enabled, explicit PvM chat-tab choices stay stable; the `All` chat tab can still switch manually between toolkit views.
- The Trade tab remains a local 24-hour clock.
- The inventory infobox shows free slots and inventory value.
- The herb sack viewer shows the last checked sack contents and estimated value when hovering the sack.
- Sidebar statistics include an overview plus a skill dropdown with dedicated skill panels ready for detailed trackers.
- Statistics are available for day, week, month, year, and all time.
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
