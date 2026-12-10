package com.awesomeshot5051.singlebiome.Utilities.randomizer;

import com.awesomeshot5051.singlebiome.Utilities.server.Structures.*;

import java.util.*;

/**
 * Works out what is obtainable when only some dimensions can be reached, so a randomized challenge never asks
 * for something that is locked behind the very dimension it unlocks.
 * <p>
 * It is a best-effort analysis driven only by data: biomes, structures and mob spawns tell which mobs exist where,
 * biome features and terrain tell which blocks exist where, loot tables and recipes then give the items.
 */
public final class Obtainability {

    /** Mobs at or above this max health are bosses: never required and never counted as a loot source. */
    public static final double BOSS_HEALTH = 150.0;
    /** Mobs at or above this max health are "tough" kills. */
    public static final double TOUGH_HEALTH = 40.0;
    /** Rough chance assumed for an item that is found in structure chests. */
    private static final double CHEST_CHANCE = 0.05;
    private static final double OTHER_CHANCE = 0.3;

    private Obtainability() {
    }

    /**
     * @param allowed    dimension kinds the player can be in
     * @param replaced   dimension kinds whose biomes were replaced by the single biome
     * @param targetBiome the single biome, or null if none is set
     */
    public static Reach compute(GameFacts facts, Set<StructureRules.Kind> allowed, Set<StructureRules.Kind> replaced, String targetBiome) {
        Set<String> biomes = new LinkedHashSet<>();
        for (var entry : facts.biomeKinds.entrySet()) {
            StructureRules.Kind kind = entry.getValue();
            if (!allowed.contains(kind)) continue;
            if (targetBiome != null && replaced.contains(kind)) continue;
            biomes.add(entry.getKey());
        }
        if (targetBiome != null && !replaced.isEmpty() && !Collections.disjoint(replaced, allowed)) {
            biomes.add(targetBiome);
        }

        Set<String> structures = new LinkedHashSet<>();
        for (var entry : facts.structureKinds.entrySet()) {
            StructureRules.Kind home = entry.getValue();
            // Be strict: an Overworld structure is only counted where the Overworld is. It can be allowed to generate in other
            // dimensions, but that depends on the terrain (a monument needs water) so nothing may rely on it.
            if (allowed.contains(home)) structures.add(entry.getKey());
        }

        Set<String> mobs = new LinkedHashSet<>();
        for (String biome : biomes) mobs.addAll(facts.biomeMobs.getOrDefault(biome, Set.of()));
        for (String structure : structures) mobs.addAll(facts.structureMobs.getOrDefault(structure, Set.of()));
        mobs.removeIf(m -> !facts.mobHealth.containsKey(m) || facts.mobHealth.get(m) >= BOSS_HEALTH);

        Set<String> worldBlocks = new LinkedHashSet<>();
        for (String biome : biomes) worldBlocks.addAll(facts.biomeBlocks.getOrDefault(biome, Set.of()));
        for (StructureRules.Kind kind : allowed) worldBlocks.addAll(facts.baseBlocks.getOrDefault(kind, Set.of()));

        Set<String> items = new LinkedHashSet<>();
        for (GameFacts.LootSource source : facts.loot) {
            if (lootAvailable(facts, source, structures, mobs, worldBlocks, allowed)) {
                items.addAll(source.items().keySet());
            }
        }

        // Crafting, smelting, smithing... until nothing new can be made.
        boolean changed = true;
        while (changed) {
            changed = false;
            for (var entry : facts.recipes.entrySet()) {
                if (items.contains(entry.getKey())) continue;
                for (List<Set<String>> recipe : entry.getValue()) {
                    if (craftable(recipe, items)) {
                        items.add(entry.getKey());
                        changed = true;
                        break;
                    }
                }
            }
        }

        Set<String> blocks = new LinkedHashSet<>();
        for (var entry : facts.blockItem.entrySet()) {
            if (items.contains(entry.getValue())) blocks.add(entry.getKey());
        }

        return new Reach(biomes, structures, mobs, items, blocks);
    }

    private static boolean craftable(List<Set<String>> recipe, Set<String> items) {
        for (Set<String> slot : recipe) {
            if (Collections.disjoint(slot, items)) return false;
        }
        return true;
    }

    private static boolean lootAvailable(GameFacts facts, GameFacts.LootSource source, Set<String> structures, Set<String> mobs,
                                         Set<String> worldBlocks, Set<StructureRules.Kind> allowed) {
        switch (source.type()) {
            case "blocks":
                return worldBlocks.contains(source.owner());
            case "entities":
                return mobs.contains(source.owner());
            default:
                Set<String> matchedStructures = structuresFor(facts, source.owner());
                if (!matchedStructures.isEmpty()) return !Collections.disjoint(matchedStructures, structures);
                Set<String> matchedMobs = mobsFor(facts, source.owner());
                if (!matchedMobs.isEmpty()) return !Collections.disjoint(matchedMobs, mobs);
                return allowed.contains(StructureRules.Kind.OVERWORLD);
        }
    }

    private static List<String> tokens(String path) {
        String p = path.contains(":") ? path.substring(path.indexOf(':') + 1) : path;
        List<String> out = new ArrayList<>();
        for (String t : p.split("[/_]")) {
            if (!t.isEmpty()) out.add(t);
        }
        return out;
    }

    /** Structures whose name shares its first word with a loot table (bastion_treasure -> bastion_remnant). */
    private static Set<String> structuresFor(GameFacts facts, String owner) {
        List<String> lootTokens = tokens(owner);
        Set<String> matched = new HashSet<>();
        for (String structure : facts.structureKinds.keySet()) {
            List<String> st = tokens(structure);
            if (st.isEmpty() || lootTokens.isEmpty()) continue;
            if (st.getFirst().length() >= 4 && lootTokens.contains(st.getFirst())) matched.add(structure);
        }
        return matched;
    }

    /** Mobs named by a loot table (gameplay/piglin_bartering -> piglin). */
    private static Set<String> mobsFor(GameFacts facts, String owner) {
        List<String> lootTokens = tokens(owner);
        Set<String> matched = new HashSet<>();
        for (String mob : facts.mobHealth.keySet()) {
            List<String> mt = tokens(mob);
            if (mt.size() == 1 && mt.getFirst().length() >= 4 && lootTokens.contains(mt.getFirst())) matched.add(mob);
        }
        return matched;
    }

    // ── Difficulty ────────────────────────────────────────────────────────

    public static Tier mobTier(GameFacts facts, String mob) {
        double health = facts.mobHealth.getOrDefault(mob, 0.0);
        if (health >= BOSS_HEALTH) return Tier.IMPOSSIBLE;
        if (health >= TOUGH_HEALTH) return Tier.TOUGH;
        return Tier.NORMAL;
    }

    /**
     * @param overworldOnly what can be obtained with nothing but the Overworld (to tell "needs another dimension")
     */
    public static Tier itemTier(GameFacts facts, String item, Reach overworldOnly) {
        int rarity = facts.itemRarity.getOrDefault(item, 0);
        if (rarity >= GameFacts.EPIC) return Tier.IMPOSSIBLE;

        boolean hasRecipe = facts.recipes.containsKey(item);
        boolean blockDrop = false;
        double best = 0.0;
        for (GameFacts.LootSource source : facts.loot) {
            Double chance = source.items().get(item);
            if (chance == null) continue;
            switch (source.type()) {
                case "blocks" -> blockDrop = true;
                case "entities" -> {
                    double health = facts.mobHealth.getOrDefault(source.owner(), 0.0);
                    if (health < BOSS_HEALTH) best = Math.max(best, chance);
                }
                case "chests" -> best = Math.max(best, CHEST_CHANCE);
                default -> best = Math.max(best, Math.min(chance, OTHER_CHANCE));
            }
        }
        if (!hasRecipe && !blockDrop && best < 0.25) return Tier.IMPOSSIBLE;
        if (rarity >= GameFacts.RARE || !overworldOnly.items().contains(item)) return Tier.TOUGH;
        return Tier.NORMAL;
    }
}
