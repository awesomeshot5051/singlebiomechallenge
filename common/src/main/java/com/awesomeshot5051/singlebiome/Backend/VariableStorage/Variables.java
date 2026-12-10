package com.awesomeshot5051.singlebiome.Backend.VariableStorage;

import net.minecraft.core.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.levelgen.*;

import java.util.*;
import java.util.concurrent.*;

public class Variables {

    // THE RAM CACHE: Dimension ID -> (Requirement String -> Is Unlocked)
    public static final Map<String, Map<String, Boolean>> PROGRESS_CACHE = new ConcurrentHashMap<>();

    // Challenge goals (encoded goal -> completed), in the order they were set. Rebuilt with the progress cache.
    public static final Map<String, Boolean> GOAL_CACHE = Collections.synchronizedMap(new LinkedHashMap<>());

    // NEW: Cross-dimension toggle state
    public static boolean crossDimensionBiome = false;

    public static Holder<NoiseGeneratorSettings> overworldNoiseSettings;

    // NEW: Stores the exact instance of the Overworld's generator
    public static BiomeSource overworldBiomeSource = null;

    // NEW: Biome ID string for cross-dimension block replacement
    public static String targetBiomeId = null;
    public static boolean worldSpawnSet = false;

    // Dimension types of the dimensions whose biome was replaced (compared by value, so the client's copies match too).
    public static final Set<net.minecraft.world.level.dimension.DimensionType> overriddenDimensionTypes = ConcurrentHashMap.newKeySet();
    // The "Paintbrushes" for the different dimensions
    public static net.minecraft.world.level.levelgen.material.rule.MaterialRule netherSurfaceRules = null;
    public static net.minecraft.world.level.levelgen.material.rule.MaterialRule endSurfaceRules = null;
    public static net.minecraft.world.level.levelgen.material.rule.MaterialRule overworldSurfaceRules = null;
    public static String startingDimension = null;

    /**
     * Checks if a specific dimension has all its requirements met.
     */
    public static boolean isDimensionFullyUnlocked(String dimensionId) {
        Map<String, Boolean> requirements = PROGRESS_CACHE.get(dimensionId);

        // If there are no challenges for this dimension, it's unlocked by default
        if (requirements == null || requirements.isEmpty()) return true;

        // If ANY requirement is false, the dimension is locked
        for (boolean isUnlocked : requirements.values()) {
            if (!isUnlocked) return false;
        }

        // All requirements are true!goo
        return true;
    }

    // Helper to identify the Warped Forest quickly
    public static boolean isWarpedForest(Holder<Biome> holder) {
        return holder.is(Biomes.WARPED_FOREST);
    }
}