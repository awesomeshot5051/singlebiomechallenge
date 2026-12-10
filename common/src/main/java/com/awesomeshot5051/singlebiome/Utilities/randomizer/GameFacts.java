package com.awesomeshot5051.singlebiome.Utilities.randomizer;

import com.awesomeshot5051.singlebiome.Utilities.server.Structures.*;

import java.util.*;

/**
 * Plain data about the game that the randomizer reasons over. Nothing here names a specific item, mob or block:
 * it is filled from the registries and data packs (see {@link FactsBuilder}), or by hand in tests.
 */
public final class GameFacts {

    /** One loot table: where it comes from ({@code blocks}, {@code entities}, {@code chests}, ...) and what it can give. */
    public record LootSource(String type, String owner, Map<String, Double> items) {
    }

    /** Biome id -> the dimension kind its tags say it belongs to. */
    public final Map<String, StructureRules.Kind> biomeKinds = new LinkedHashMap<>();
    /** Biome id -> mobs that naturally spawn in it. */
    public final Map<String, Set<String>> biomeMobs = new HashMap<>();
    /** Biome id -> blocks its features place. */
    public final Map<String, Set<String>> biomeBlocks = new HashMap<>();
    /** Blocks that make up a dimension's terrain regardless of biome (default block and fluid). */
    public final Map<StructureRules.Kind, Set<String>> baseBlocks = new EnumMap<>(StructureRules.Kind.class);
    /** Structure id -> home dimension kind. */
    public final Map<String, StructureRules.Kind> structureKinds = new LinkedHashMap<>();
    /** Structure id -> mobs its spawn overrides add. */
    public final Map<String, Set<String>> structureMobs = new HashMap<>();
    /** Living mobs and their max health. */
    public final Map<String, Double> mobHealth = new LinkedHashMap<>();
    /** Item id -> rarity ordinal (0 common, 1 uncommon, 2 rare, 3 epic). */
    public final Map<String, Integer> itemRarity = new LinkedHashMap<>();
    /** Block id -> the item that represents it. */
    public final Map<String, String> blockItem = new LinkedHashMap<>();
    /** Item id -> its recipes; a recipe is a list of ingredient slots, a slot is the set of items that satisfy it. */
    public final Map<String, List<List<Set<String>>>> recipes = new HashMap<>();
    public final List<LootSource> loot = new ArrayList<>();

    public static final int RARE = 2;
    public static final int EPIC = 3;
}
