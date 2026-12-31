# Changelog

## [0.0.17] - 2026-12-31

### Fixed
- Pressure Ball no longer crashes the server tick when a configured right-click item returns a null `ActionResult` or a null result stack from `onItemRightClick`.

## [0.0.16] - 2026-12-30

### Fixed
- Client GUI state now uses the final, uncancelled `GuiOpenEvent` result, keeping the Stress Ball in sync when other mods cancel or redirect GUI opens and closes.
- Removed unused NBT serialization code from the transient GUI state capability.

## [0.0.15] - 2026-12-28

### Changed
- Client GUI state is now driven by GUI and world-join events instead of a per-tick check, removing the last idle-time client overhead.
- Target distance comparisons now use squared distances instead of square roots.

## [0.0.14] - 2026-12-28

### Changed
- Replaced all seven static `WeakHashMap` state maps with a transient per-entity capability, so tracking state lives and dies with the player entity. This removes the reliance on `Entity#equals` (which compares entity IDs), eliminates `World` references held by mining progress, and drops the logout/respawn/dimension/server-stop cleanup events.
- Position, timer and cooldown state now use primitive fields on the capability instead of boxed `Integer`/`Long` map values, removing per-tick allocations and map lookups.

### Fixed
- Right-click equipping now checks for the Baubles capability before accessing it and returns `PASS` when no slot is available, instead of throwing on entities without Baubles or swallowing vanilla right-clicks.
- Added null guards for the server connection in the GUI state network message.

## [0.0.13] - 2026-12-28

### Fixed
- Fixed a server crash when a bauble wearer had no network connection (e.g. AFK fake players): the arm swing packet is now only sent when `EntityPlayerMP#connection` is non-null.
- Per-player state is now keyed by the player entity instead of UUID, so a fake player sharing a real player's UUID cannot corrupt movement, mining or right-click state. `WeakHashMap` keys also release automatically when entities are unloaded.
- State maps are now cleared when the server stops, preventing stale world references and timestamps from carrying over between worlds.

### Changed
- Removed redundant `EntityWolf` / `EntityOcelot` checks (both already covered by `EntityTameable`).
- Position tracking reuses a single mutable `Position` per player instead of allocating a `Vec3d` every tick.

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
