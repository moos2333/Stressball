# Changelog

## [0.0.12] - 2026-12-12

### Fixed
- Per-player state was only cleared on logout. After death or a dimension change the player entity is recreated with `ticksExisted` reset to zero, but the cached right-click timestamp survived — automatic right-click use stayed inactive until the new entity's tick counter caught up with the old value. State is now cleared on respawn and dimension change as well.
- The right-click interval now uses world time instead of `ticksExisted`, so it is unaffected by entity recreation.
- A malformed `config/stressball.json` used to leave every list empty, silently disabling the blacklists, right-click actions and auto-mining. It now falls back to the built-in defaults.

## [0.0.11] - 2026-11-21

### Fixed
- Pressure Ball auto-mining broke blocks faster than mining by hand. Vanilla loses 5 ticks after every break (`PlayerControllerMP#blockHitDelay`) plus one tick zeroing the progress on the first click of a block; neither was reproduced, so stone with a diamond pickaxe took 6 ticks instead of 12 (roughly twice the vanilla rate). Auto-mining now matches hand mining tick for tick.
- Auto-mining time is now accumulated from `IBlockState#getPlayerRelativeBlockHardness` instead of raw `ItemStack#getDestroySpeed`, so tool Efficiency, Haste, Mining Fatigue and the underwater penalty apply exactly as in vanilla.
- Wearing two Pressure Balls advanced the same mining progress twice per game tick, doubling mining speed.
- Pressure Ball dropped items from blocks below the held tool's harvest level (wooden pickaxe on iron ore or obsidian). Breaking and drops now follow `Block#canHarvestBlock`, exactly like `PlayerInteractionManager#tryHarvestBlock`.
- Auto-mined dirt, sand and gravel took ~3.3x longer than vanilla, because the 30/100 hardness factor used the item-level harvest check, which is false for blocks that do not require a tool at all.
