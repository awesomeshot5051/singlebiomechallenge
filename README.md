# Single Biome Challenge

A **NeoForge and Fabric** mod that adds two ideas to world creation:

1. **Single biome worlds** – pick one biome and the world generates only that biome, optionally in the Nether and the End too.
2. **Dimension challenges** – lock the Overworld, Nether or End behind requirements the player must complete first.

Everything is set up on the **Create World** screen, with a *Single Biome Challenge* button and a *Spawn* button.

## Supported versions

| Minecraft | NeoForge | Fabric |
|-----------|----------|--------|
| **26.1.2** | 26.1.2.48-beta or newer | Fabric Loader 0.20.1+ with Fabric API 0.155.3+26.1.2 |

Requires **Java 25**. Both loaders are built from the same code (the `common`, `neoforge` and `fabric` modules). Each Minecraft version
lives on its own branch; this branch is for 26.1.2. See `Changelog.md` for what changed in each release.

---

## Features

### Single Biome Mode
Open **Single Biome Challenge** on the Create World screen, search for a biome, press **Set**, then **Done**. The whole world
generates that biome: every cave and every surface.

- The biome list is read from the world's registries, so **biomes added by mods or data packs are listed too**.
- Only **Set** applies the biome; cycling through the list does not.
- **Ocean biomes** produce real ocean (deep ocean biomes a deep sea floor), not land painted with ocean colours.
- Pressing **Done** reloads the Create World data, so the biome is used from the first moment the world is created.

### Apply Biome to All Dimensions
With the toggle **on**, the biome replaces the biomes of **every dimension** of the world: the Nether, the End and any dimension added
by a mod or data pack (otherwise only your spawn dimension is changed and the other dimensions stay vanilla).

Each dimension keeps its own type, terrain and noise settings; only its biome source changes. Dimensions without a biome source (flat and
debug worlds) are left alone. For the vanilla dimensions:

- **Nether:** keeps vanilla's biome layout, and every biome except the **Warped Forest** becomes your biome. The Warped Forest is left
  alone because of its unique features.
- **End:** the whole End uses your biome. The obsidian pillars and their crystals are still placed (the first time a player is in the
  End), so the dragon fight works.
- **Structures** follow simple rules, with no structure named anywhere:
  - a structure always generates in its **own** dimension (Fortresses and Bastions in the Nether, End Cities in the End, ...), however
    the single biome looks;
  - Overworld structures may generate in any dimension;
  - Nether and End structures never appear in another dimension.
- `/locate` and explorer maps can find these structures.

### Custom Spawn Dimension
The **Spawn** button on the Create World screen lets players start in any dimension of the world (the Overworld, the Nether, the End and
**dimensions added by mods or data packs**), with a safe spawn point and respawn handling.

### Dimension Locking (Challenges)
Lock any dimension, vanilla or modded, behind requirements. A player cannot enter it until every requirement is complete.

| Requirement | Completed when the player... |
|-------------|------------------------------|
| Items       | has the item in their inventory (e.g. 50x Gold Ingot) |
| Blocks      | has the block in their inventory (e.g. 10x Diamond Block) |
| Mobs        | has killed the mob (e.g. 100x Zombie) |
| Biomes      | has visited the biome (hidden while Single Biome Mode is on, since that would be impossible) |
| Structures  | has found the structure |

Items, blocks, mobs, structures and biomes come from the game's registries, so **modded ones are available**.

### Progress Screen
Press **J** (rebindable in Controls) to see which dimensions are locked, what is still needed and how far along you are.

**Cheat mode:** with `cheatsEnabled = true`, creative players and operators can toggle requirements by clicking them.

### Quality of life
- **Right-click** any button with a list of options to go back one option (left-click goes forward).

---

## Using it

1. Create a new world and click **Single Biome Challenge**.
2. Search for and **Set** a biome. Turn **Apply Biome to All Dimensions** on if you want the Nether and End changed too.
3. (Optional) **Add Challenge**, choose the dimension to lock, then **Manage Requirements** to add items, blocks, mobs, biomes or structures.
4. Press **Done**, choose a **Spawn** dimension if you want, and create the world.

Progress is saved in the world and checked on the server every second. If you cannot obtain a requirement in your biome, the world has
to be reset.

## Configuration

`config/singlebiomechallenge-common.toml` (the same file and key on NeoForge and Fabric):

```toml
# Let creative players / operators toggle challenge progress in the progress screen.
# This does NOT enable commands.
cheatsEnabled = false
```

## Limitations

- Terrain comes from each dimension's own generator, so a single biome does not reshape land (apart from ocean biomes in the
  Overworld-style dimensions). Mods that replace world generation may behave differently.
- Only dimensions that are defined in the world's data (the dimension registry, which includes data pack and mod dimensions) can be
  listed. Dimensions a mod creates in code while the game is running are not known when the world is created.
- The special handling of the End pillars and the Nether's Warped Forest is only for the vanilla Nether and End; a modded dimension simply
  gets the single biome.
- A world's single biome cannot be changed after it is created.

## Notes for server owners

- All progress is tracked server-side; clients cannot change it.
- Requirements are checked once per second for online players, and progress survives restarts.
- Test your challenge setup before opening the server, and tell players what the requirements are.
