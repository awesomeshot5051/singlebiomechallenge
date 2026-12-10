# Changelog

Versions are listed newest first. This is the changelog for the `26.4` branch (Minecraft 26.4, NeoForge 26.4.0.4-beta, Fabric API 0.169.3+26.4).

## 4.1.0

### Added
- **Export screen, export codes and world settings.** *Export Single Biome Challenge Config...* on the world's Edit screen now opens an
  export screen:
  - pick the folder to save in (type or paste a path, or *Browse...* for your system's folder window),
  - choose whether to include the vanilla **world settings** (seed, game mode, difficulty, allow cheats, generate structures, bonus chest),
  - *Export File* writes the JSON preset (a copy is also kept in the world folder), and
  - *Create Export Code* makes a one-line code (`SBC1-...`, the preset compressed to text, a few hundred characters) that is shown and
    copied to the clipboard.
- **Import Custom Challenge** on the Create World screen (to the right of *Single Biome Challenge*): pick a saved preset, *Browse...* for a
  file anywhere on your computer, or paste an export code. World settings in a preset are applied too, and anything that does not exist in
  the new world is skipped and listed.

### Changed
- The import button moved from the Single Biome Challenge screen to the Create World screen and is now called *Import Custom Challenge*.
  The two buttons share one row with the gap exactly in the middle, and *Done* is centered on the challenge screen again.
- Challenge Goals screen: *Add Goal* and *Randomize* are centered directly under the goal selector.
- Documentation: how to change the Fabric client options without Mod Menu (edit `config/singlebiomechallenge-client.properties`), that the
  HUD list, challenge card and progress screen are not available on dedicated servers, and that *Survive for Days* counts Minecraft days
  (20 real minutes each).
- Fabric: the Minecraft version range in `fabric.mod.json` is generated from `minecraft_version` in `gradle.properties`.
- Build tools updated: ModDevGradle 2.0.150 and Gradle 9.9.3.

### Fixed
- *Export Single Biome Challenge Config* did not show up on the Edit World screen on NeoForge; the button is now created and registered
  every time the screen opens.
- The randomizer's soft-lock check was too generous about structures: it counted Overworld structures (ocean monuments, swamp huts,
  abandoned camps) as available in the End and Nether because they are *allowed* to generate there, so a world could start in the End with
  the Overworld locked behind a guardian, a cat and Overworld items. A structure now only counts in its own dimension, and a world like
  that is a test.

## 4.0.0

### Added
- **Randomizer.** Everything can be randomized, always within the rules of the challenge:
  - *Randomize All* (next to Target Biome on the first screen) fills in the target biome (or none), the cross-dimension toggle, the spawn
    dimension, which dimensions are locked and every requirement, as if you had filled it in yourself.
  - *Randomize requirements* (under Manage Requirements) picks a random dimension to lock and replaces the requirements with a random set.
    Any category (biomes, structures, items, blocks, mobs) may be left out and several may be required.
  - *Randomize* (next to Dimension to Lock) picks a random dimension to lock; it never picks the dimension you spawn in.
  - *Randomize* (under Add Selected on Manage Requirements) adds one random requirement from the current category.
  - Amounts are rolled from how hard something is to get: 1-64 normally, 1-16 for tough things (rare, or only reachable through another
    dimension, like netherite), 0-1 for near impossible things (loot- or boss-only drops, like a trident; 0 means "not required").
    This is worked out from the game's data (recipes, loot tables, spawns, rarity, health), nothing is hardcoded, so modded content works too.
  - A requirement is never locked behind the dimension it unlocks: biomes, structures, mobs, blocks and items that need a still-locked
    dimension are never chosen (best effort for items and blocks), bosses are never required, and a dimension may only rely on dimensions
    that are unlocked before it.
- **Requirements HUD** in the top left: for each locked dimension, what is still to do. Items, blocks and mobs show their icon and
  `have/need`, e.g. `12/64` (no name by default; with names it reads `Oak Log: 12/64`); biomes and structures show `Visited` / `Not Visited`. Toggle with Ctrl + H (the key is rebindable
  in Controls). Options, in the NeoForge config screen and, on Fabric, in Mod Menu (optional):
  - *List*: **Show all** lists every locked dimension, **Show next** only the next one to unlock.
  - *Size*: 40% to 150% (default 70%).
  - *Icons*: **Show Item Icons**, **Hide Item Icons** (names instead) or **Show Item Icons and Labels**.
- **Challenge goals** (optional, several allowed, all must be done): Defeat the Ender Dragon, Defeat the Wither, Escape the Nether, Reach a
  Dimension, Unlock All Dimensions, Complete All Requirements, Obtain an Item, Kill a Mob, Find a Structure, Visit a Biome, Survive for
  Days. Set with the new *Challenge Goals* button, shown at the top of the HUD and on the progress screen, announced in chat, with a
  "Challenge complete!" title when the last one is done. Goals are saved with the world and carried over by Re-Create World. The
  randomizer only picks the milestone goals that fit the world (never the dragon without an End), not the item / mob / structure / biome
  ones, which duplicate requirements.
- **Export / import presets.** *Export Single Biome Challenge Config* on the world's Edit screen writes a JSON preset (single biome, all
  dimensions toggle, spawn dimension, locks, requirements, goals) to `config/singlebiomechallenge/presets` and into the world folder.
  *Import* (left of Done) lists the saved presets, has a *Browse...* button that opens your system's file window, and fills everything in;
  whatever does not exist in the new world is skipped and listed.
- **Challenge card.** A full-screen summary (biome, spawn, locked dimensions, requirements, goals) shown once the first time you load into
  a new world, with *Clear*, *Export Text* (file + clipboard) and *Export Screenshot* buttons. Optional: *Challenge Card on First Load* in
  the NeoForge config screen / Mod Menu.
- **Chat.** The full requirement list is posted when you join a world, and every completed requirement (and unlocked dimension) is announced.
- README rewritten to cover every 4.0.0 feature; 4.0.0 is released for Minecraft 26.1.2, 26.3 and 26.4.
- Unit tests (`./gradlew :common:test`) that check the generated data pack, the randomizer against the real game data (including that no
  randomized challenge can be soft locked), goals, presets and the challenge card.
- Options for the HUD and the challenge card are stored per loader (`singlebiomechallenge-client.toml` on NeoForge,
  `singlebiomechallenge-client.properties` on Fabric).

### Changed
- Import has a **Browse...** button that opens your system's file window.
- Translations for the new text: the NeoForge config screen (names, descriptions and option values), the Controls entries and the Mod Menu description.
- HUD counters read `12/64` (or `Oak Log: 12/64` with names) instead of `x 12/64`.
- Fabric: Mod Menu is a suggested (optional) mod and is available in the development run; it is never bundled.
- Manage Requirements: the results selector is shorter and sits on one line with *Add Selected* and *Randomize*, which gives the
  requirements list more room.
- Updated to Minecraft 26.4: new GUI render API, surface rules moved to the new material-rule system, new NeoForge config types, and moved
  structure biome check.

### Fixed
- Right-click to go back on option buttons did not work: Minecraft 26.4 renumbered the mouse buttons (left is 1, right is 3), and the
  mod still used the old numbers.
- *Export Single Biome Challenge Config* was missing from the Edit World screen (the button was added to the layout but never registered
  as a widget on some setups); it is now added when the screen opens.
- The goal randomizer no longer picks goals that duplicate requirements (obtain an item, kill a mob, find a structure, visit a biome) or
  goals that finish together (unlock all dimensions + complete all requirements, escape the Nether + reach the Overworld). Added a
  *Defeat the Wither* goal.
- Import and Done are now centered around the middle of the screen with a gap between them.
- Starting in the End with the Overworld not locked: the End's exit portal sent you back to the End (your respawn point was set there).
  The respawn point is now only set in the End while the Overworld is locked.
- The randomizer could create challenges that can never be finished, for example starting in the End with the Overworld locked behind a
  Nether biome. It now follows how travel really works (the Overworld is the hub between the Nether and the End), every randomizer button
  only asks for things reachable at that point, and Randomize All double-checks the whole result and drops any lock that could not be unlocked.
- Re-Create World now carries the single biome over to the new world (the data pack was never written, so the copy generated as a normal world).
- The generated data pack declared an outdated pack format, so Minecraft 26.4 could treat it as incompatible and not apply the biome.

## 3.1.0

### Fixed
- On the Add Challenge > Manage Requirements screen, the Biomes tab only listed Nether and End biomes (no Overworld biomes) when locking
  the Nether. The dimension being locked was sometimes misidentified as Overworld, so the Overworld biomes were hidden as a "paradox".
  The three vanilla dimensions are now identified directly, so locking the Nether hides only Nether biomes.

## 3.0.0

### Modded dimensions
- **Dimensions added by mods or data packs are now supported everywhere**, not just the Overworld, the Nether and the End. The dimension
  lists are read from the world's dimension registry:
  - the **Spawn** button on the Create World screen lists every dimension;
  - **Add Challenge** can lock any dimension;
  - **Apply Biome to All Dimensions** replaces the biome of every dimension that has a noise-based generator. Each dimension is read from
    its own definition and only its biome source is replaced, so it keeps its own dimension type, terrain and noise settings. Dimensions
    without a biome source (flat and debug worlds) are left alone.
- Which structures may generate in a modded dimension follows the dimension's noise settings (Nether-like, End-like or Overworld-like),
  and which biomes are hidden from the "visit a biome" requirement is decided by biome tags instead of biome names.
- Biomes added by mods were already listed; they are now also usable for dimensions that are not the vanilla three.

### Fixed
- The light/ceiling adjustment and the surface-block swap meant for a dimension whose biome was replaced were applied to **every**
  dimension, so with the biome applied to only one dimension (for example only the Overworld) the other dimensions' surface blocks, light
  and ceiling were changed too. They now only apply to dimensions whose biome was actually replaced.
- Whether a dimension has had its biome replaced is now read from the dimension's biome source rather than from a list of dimension names.

## 2.10.0

### Multiloader
- SingleBiomeChallenge is now a **multiloader project: NeoForge and Fabric** from one codebase (`common`, `neoforge` and `fabric` modules).
  The Create World screen, the biome and challenge logic, the progress screen and the mixins are shared; each loader supplies its own
  events, networking, config and key binding.
- Fabric config lives in `config/singlebiomechallenge-common.toml` (same file name and key as NeoForge: `cheatsEnabled`).

### Added
- **Right-click** on any button with a list of options (the biome results, the spawn dimension, the dimension and tab selectors) goes
  back one option. Left-click still goes forward.
- Ocean biomes now generate real ocean (see the fixes below).
- `Changelog.md`, and the `buildAll`, `previewAll`, `checkAll` and `publishAll` Gradle tasks (jars in `dist/`, upload to CurseForge and Modrinth).

### Fixed
1. **The chosen biome was not used when creating the world.** Minecraft builds a new world from the data it loaded when Create World was
   opened, before a biome was picked, so the biome only applied to a later load, if at all (you could spawn in a different biome than the
   one you chose, and other biomes still generated). Pressing **Done** now reloads the Create World data so the biome is really used.
2. **The biome was lost in the Nether and the End when the world was loaded again.** The copy of the data pack saved in the world folder
   ignored the "apply to all dimensions" setting, so only the Overworld kept it. It is now written from the saved world data.
3. **"Apply Biome to All Dimensions" was switched off every time the world was loaded.** It is only changed while a world is being created.
4. **Ocean biomes were not oceans.** A fixed biome only changes the biome label; the terrain comes from the noise router, so an "ocean"
   world was land with ocean colouring. Ocean biomes now also force deep (`deep_*` biomes) or regular ocean terrain in the Overworld.
5. **The Warped Forest was replaced in the Nether.** With the biome applied to all dimensions the Nether keeps vanilla's five-biome layout
   and every biome except the Warped Forest becomes your biome. Fortresses and Bastions no longer depend on a fixed single biome.
6. **Bastion Remnants never generated.** The Nether was recognised by a height of 128, but its dimension type is 256 tall, so Bastions were
   blocked. The Nether is now recognised by its noise settings.
7. **The obsidian pillars (and their end crystals) were missing in the End.** They belong to the vanilla `the_end` biome. They are now placed
   once, the first time a player is in the End, when the End uses your biome.
8. **Structures were dropped or leaked between dimensions.** Overworld structure lists were built before the biome settings were read, the
   Overworld and the End were treated as one dimension, and Fortresses and Strongholds were exempt by name. Now, by biome tag and without
   naming any structure: a structure always generates in its own dimension, Overworld structures may generate anywhere, and Nether and End
   structures never leave their dimension. Worlds with the biome in only one dimension keep the other dimensions vanilla.
9. **`/locate` and explorer maps could not find End Cities** (and other structures) when the biome was not one the structure normally uses.
   Vanilla builds a second structure list for locating that rechecked the biomes; it now accepts every biome while a single biome is active.
10. **Client-only mixins were listed for dedicated servers**, which logged errors at server start. They are now in the mixin config's
    `client` list.

### Development
- Output jars are named `<loader>-<minecraft version>-<mod version>.jar` (for example `neoforge-26.1.2-2.10.0.jar`) and copied to `dist/`.
