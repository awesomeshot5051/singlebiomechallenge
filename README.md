# Single Biome Challenge

A **NeoForge and Fabric** mod that adds four ideas to world creation:

1. **Single biome worlds** – pick one biome and the world generates only that biome, optionally in the Nether and the End too.
2. **Dimension challenges** – lock the Overworld, Nether or End behind requirements the player must complete first.
3. **Randomizer** *(new in 4.0.0)* – let the mod pick the biome, the locked dimensions and every requirement for you.
4. **Challenge goals and presets** *(new in 4.0.0)* – give the challenge an optional goal to win, and export / import whole setups.

Everything is set up on the **Create World** screen, with a *Single Biome Challenge* button and a *Spawn* button.

## Supported versions

Version **4.1.0** is the current release line (4.0.0 introduced the randomizer, goals, presets, the HUD and the challenge card). Each Minecraft version lives on its own branch of the repository
(`26.1.2`, `26.3` and `26.4`), and every feature in this README is available on all of them.

| Minecraft | Branch | NeoForge | Fabric |
|-----------|--------|----------|--------|
| **26.1.2** | `26.1.2` | 26.1.2.48-beta or newer | Fabric Loader 0.20.1+ with Fabric API 0.155.3+26.1.2 |
| **26.3** | `26.3` | 26.3.0.119 or newer | Fabric Loader 0.20.1+ with Fabric API 0.169.0+26.3 |
| **26.4** | `26.4` | 26.4.0.4-beta or newer | Fabric Loader 0.20.1+ with Fabric API 0.169.3+26.4 |

Requires **Java 25**. Both loaders are built from the same code (the `common`, `neoforge` and `fabric` modules); jars are named
`<loader>-<minecraft version>-<mod version>.jar`. See `Changelog.md` for what changed in each release.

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

### Randomizer
*New in 4.0.0.* Everything can be randomized, always within the rules of the challenge.

| Button | Where | What it does |
|--------|-------|--------------|
| **Randomize All** | next to *Target Biome* on the first screen | Fills in everything as if you had: the target biome (or none), the *Apply Biome to All Dimensions* toggle, the spawn dimension, which dimensions are locked and every requirement. |
| **Randomize requirements** | under *Manage Requirements* | Picks a random dimension to lock and replaces the requirements with a random set. Any category can be left out and several can be required. |
| **Randomize** | next to *Dimension to Lock* | Picks a random dimension to lock (never the one you spawn in). |
| **Randomize** | next to *Add Selected* in *Manage Requirements* | Adds one random requirement from the category you are on. |

**Amounts.** Items, blocks and mobs get a random amount, based on how hard they are to get:

| Difficulty | Amount | Examples |
|------------|--------|----------|
| Normal | 1 - 64 | planks, iron ingots, zombies |
| Tough | 1 - 16 | netherite, anything that needs another dimension, rare items, strong mobs |
| Near impossible | 0 - 1 | a trident, an elytra (0 means "not required") |

This is worked out from the game's own data (recipes, loot tables, mob spawns, rarity and health) and nothing is hardcoded, so modded
content is rated too.

**It never breaks the challenge.** A requirement is never locked behind the dimension it unlocks: if the End is locked, nothing that can
only be found in the End is chosen to unlock the Nether, and a dimension may only rely on dimensions that are unlocked before it. Bosses
are never required, and the dimension you spawn in is never locked. The check is deliberately strict: a structure only counts where its own dimension is, so a challenge never relies on an Overworld structure showing up in the End (or Nether). Biomes, structures and mobs are exact; for items and blocks this is a
best-effort analysis of the recipes and loot.

### Challenge Goals
*New in 4.0.0.* Optional. Press **Challenge Goals** on the Single Biome Challenge screen to set what the player has to achieve to win.
A world can have several goals; the challenge is complete when **all** of them are done. Each goal is announced in chat when it is completed,
the last one shows a "Challenge complete!" title, and goals appear at the top of the HUD and on the progress screen.

| Goal | Done when the player... |
|------|-------------------------|
| Defeat the Ender Dragon | has killed the dragon |
| Defeat the Wither | has killed a Wither |
| Escape the Nether | enters the Overworld (for worlds that start in the Nether) |
| Reach a Dimension | enters the chosen dimension |
| Unlock All Dimensions | has completed every dimension lock |
| Complete All Requirements | has completed every requirement |
| Obtain an Item | has the chosen item (and amount) in their inventory |
| Kill a Mob | has killed the chosen mob the chosen number of times |
| Find a Structure | has found the chosen structure |
| Visit a Biome | has visited the chosen biome |
| Survive for Days | has survived the chosen number of **Minecraft days** without dying (one day is 24,000 ticks, 20 real minutes; the count restarts when you die) |

Only goals that make sense for the world are offered (no dragon without an End, no "escape the Nether" unless you start there).
**Randomize** in the goal screen adds a random one, and **Randomize All** may add up to two. The randomizer only picks the big milestones
(dragon, Wither, reaching a dimension, unlocking everything, completing every requirement, surviving); it never picks "obtain an item",
"kill a mob", "find a structure" or "visit a biome", because that is what requirements are for. Those four can still be added by hand.

### Export and import presets
*Presets are new in 4.0.0; the export screen, export codes and world settings are new in 4.1.0.* A preset is a small JSON file (or a one-line **export code**) with everything that is set up: the single biome,
*Apply Biome to All Dimensions*, the spawn dimension, every locked dimension with its requirements and amounts, and the goals.
Optionally it also holds the vanilla **world settings**: seed, game mode (survival, hardcore or creative), difficulty, allow cheats,
generate structures and bonus chest.

- **Export:** select a world, press **Edit**, then **Export Single Biome Challenge Config...**. In the export screen:
  - choose the **folder** to save in (type or paste a path, or press **Browse...** for your system's folder window; the default is
    `config/singlebiomechallenge/presets`),
  - switch **World settings** between *Not included* and *Included*,
  - press **Export File** to write `<world>.json` there (a copy is also kept in the world's own folder), or
  - press **Create Export Code** to get a code such as `SBC1-H4sIAAAA...` (shown on screen and copied to the clipboard). It is the preset
    compressed into plain text, a few hundred characters, so it can be pasted into chat or a message.
- **Import:** on the Create World screen press **Import Custom Challenge** (to the right of **Single Biome Challenge**). Pick a preset
  from the list, press **Browse...** to choose a file anywhere on your computer with your system's file window (Windows, macOS, and Linux
  with zenity or kdialog), or type a path, then press **Import File**. Or paste an export code and press **Import Code**.
  Everything is filled in automatically, replacing the current setup, and the world settings too if the preset has them.
- Anything that does not exist in the new world (a biome, dimension, item or mob from a mod that is not installed, a locked spawn
  dimension, ...) is skipped, and the import screen lists what was skipped and why.

### Challenge card
*New in 4.0.0.* The first time you load into a new world, a full-screen **challenge card** lists everything that is set up: the biome,
the spawn dimension, which dimensions are locked, every requirement and the goals. Press **Clear** to close it; it is only shown once
per world (the same list is also posted in chat). It can be exported:

- **Export Text** saves it to `config/singlebiomechallenge/summaries/<world>.txt` and copies it to the clipboard.
- **Export Screenshot** saves a screenshot of just the card to your normal screenshots folder.
- The JSON preset (see above) is the machine-readable version.

Turn the card off with **Challenge Card on First Load** in the mod's config screen (NeoForge) or the Mod Menu options (Fabric).
It is shown in singleplayer and when hosting a LAN world.

### Requirements HUD and chat
*New in 4.0.0.*

- **HUD** in the top left: for each locked dimension, what is still to do. Items, blocks and mobs show how many you have out of how many
  you need (`12/64`), biomes and structures show `Visited` / `Not Visited`. Completed entries turn green.
- **Ctrl + H** shows or hides it (the key is rebindable in **Controls**; Ctrl has to be held).
- **Options** (NeoForge: the mod's config screen; Fabric: Mod Menu, which is optional, or edit the `.properties` file, see *Configuration*):
  - *Requirements HUD*: shown or hidden.
  - *List*: **Show all** lists every locked dimension, **Show next** only the next one to unlock (for example the End only appears once
    the Nether is unlocked).
  - *Size*: from 40% to 150%.
  - *Icons*: **Show Item Icons** (icons only, no names; the default), **Hide Item Icons** (names instead of icons) or
    **Show Item Icons and Labels** (both).
- **Format:** `have/need`, for example `12/64` next to an icon, or `Oak Log: 12/64` when names are shown.
- **Chat:** the full requirement list is posted when you join the world, and every completed requirement (and every unlocked dimension)
  is announced.

The HUD uses the same data as the progress screen, so it works in singleplayer and when hosting a LAN world; a client connected to a
dedicated server sees no list.

### Quality of life
- **Right-click** any button with a list of options to go back one option (left-click goes forward).

---

## Using it

1. Create a new world and click **Single Biome Challenge**.
2. Search for and **Set** a biome. Turn **Apply Biome to All Dimensions** on if you want the Nether and End changed too.
3. (Optional) **Add Challenge**, choose the dimension to lock, then **Manage Requirements** to add items, blocks, mobs, biomes or structures.
   Or press any **Randomize** button, or **Randomize All** to do the whole setup for you.
4. Press **Done**, choose a **Spawn** dimension if you want, and create the world.
5. The first time you load the world, the **challenge card** shows everything that is set up (press **Clear** to close it). Then press
   **Ctrl + H** for the requirements list and **J** for the progress screen. The HUD list, the challenge card and the progress
   screen only work in singleplayer and on a LAN world you host: they do **not** appear when you are connected to a dedicated server
   (the chat messages do).

Progress is saved in the world and checked on the server every second. If you cannot obtain a requirement in your biome, the world has
to be reset.

## Configuration

Client options (the requirements HUD list, size and icons, its visibility, and *Challenge Card on First Load*): see *Requirements HUD and
chat* and *Challenge card* above. On NeoForge they are in the mod's config screen and stored in `singlebiomechallenge-client.toml`.

**Fabric without Mod Menu.** Mod Menu is optional, but it is the only in-game way to reach these options. Without it, edit
`config/singlebiomechallenge-client.properties` (created the first time an option is changed in game; create it yourself
if it is missing) while the game is closed:

```properties
# true or false
hudVisible=true
# SHOW_ALL or SHOW_NEXT
hudMode=SHOW_NEXT
# 40 to 150 (percent)
hudScale=70
# ICONS, HIDDEN or ICONS_AND_LABELS
hudIconMode=ICONS
# true or false
showSummaryCard=true
```

Ctrl + H (the key is set in **Controls**) still toggles the HUD in game with or without Mod Menu.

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
- The randomizer's analysis of which items and blocks are obtainable is best effort; if a random requirement turns out to be impossible
  in your world, remove it in *Manage Requirements* or press **Randomize** again.

## Notes for server owners

- All progress is tracked server-side; clients cannot change it.
- Requirements are checked once per second for online players, and progress survives restarts.
- Test your challenge setup before opening the server, and tell players what the requirements are (the chat list on join does this).
