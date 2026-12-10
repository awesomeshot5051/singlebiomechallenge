package com.awesomeshot5051.singlebiome.Utilities.randomizer;

import java.util.*;
import java.util.random.*;

/**
 * Picks random requirements from what is {@link Reach reachable}. Biomes and structures are plain ids; items, blocks and
 * mobs carry a quantity ("minecraft:zombie#12") whose range depends on how hard the thing is to get.
 */
public final class RequirementRoller {

    public enum Category {BIOME, STRUCTURE, ITEM, BLOCK, MOB}

    private static final int PICK_ATTEMPTS = 12;
    private static final double CATEGORY_CHANCE = 0.55;
    private static final int MAX_PER_CATEGORY = 3;

    private final GameFacts facts;
    private final Reach reach;
    private final Reach overworldOnly;
    private final RandomGenerator random;

    public RequirementRoller(GameFacts facts, Reach reach, Reach overworldOnly, RandomGenerator random) {
        this.facts = facts;
        this.reach = reach;
        this.overworldOnly = overworldOnly;
        this.random = random;
    }

    private List<String> pool(Category category) {
        Collection<String> source = switch (category) {
            case BIOME -> reach.biomes();
            case STRUCTURE -> reach.structures();
            case ITEM -> reach.items();
            case BLOCK -> reach.blocks();
            case MOB -> reach.mobs();
        };
        List<String> pool = new ArrayList<>(source);
        if (category == Category.ITEM) pool.removeIf(i -> !facts.itemRarity.containsKey(i));
        Collections.sort(pool);
        return pool;
    }

    private Tier tierOf(Category category, String id) {
        return switch (category) {
            case MOB -> Obtainability.mobTier(facts, id);
            case ITEM -> Obtainability.itemTier(facts, id, overworldOnly);
            case BLOCK -> Obtainability.itemTier(facts, facts.blockItem.getOrDefault(id, id), overworldOnly);
            default -> Tier.NORMAL;
        };
    }

    /** One random requirement of the given category, or null if the category has nothing to offer. */
    public String rollOne(Category category) {
        List<String> pool = pool(category);
        if (pool.isEmpty()) return null;
        for (int attempt = 0; attempt < PICK_ATTEMPTS; attempt++) {
            String id = pool.get(random.nextInt(pool.size()));
            if (category == Category.BIOME || category == Category.STRUCTURE) return id;
            int quantity = tierOf(category, id).roll(random);
            if (quantity > 0) return id + "#" + quantity;
        }
        return null;
    }

    /**
     * A random set of requirements: every category may or may not be required, and each can contribute several
     * entries. Always returns at least one requirement unless nothing at all is reachable.
     */
    public List<String> rollSet(boolean includeBiomes) {
        List<Category> categories = new ArrayList<>(List.of(Category.values()));
        if (!includeBiomes) categories.remove(Category.BIOME);

        Set<String> result = new LinkedHashSet<>();
        for (Category category : categories) {
            if (random.nextDouble() >= CATEGORY_CHANCE) continue;
            addPicks(result, category, 1 + random.nextInt(MAX_PER_CATEGORY));
        }
        // Everything came up "not required": force at least one.
        List<Category> shuffled = new ArrayList<>(categories);
        Collections.shuffle(shuffled, new Random(random.nextLong()));
        for (Category category : shuffled) {
            if (!result.isEmpty()) break;
            addPicks(result, category, 1);
        }
        return new ArrayList<>(result);
    }

    private void addPicks(Set<String> into, Category category, int count) {
        Set<String> seenIds = new HashSet<>();
        for (int i = 0; i < count; i++) {
            String pick = rollOne(category);
            if (pick == null) return;
            String id = pick.contains("#") ? pick.substring(0, pick.indexOf('#')) : pick;
            if (seenIds.add(id)) into.add(pick);
        }
    }
}
