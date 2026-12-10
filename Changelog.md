# Changelog

Versions are listed newest first. This is the changelog for the `26.1.2` branch (Minecraft 26.1.2, NeoForge 26.1.2.48-beta, Fabric API 0.155.3+26.1.2).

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
