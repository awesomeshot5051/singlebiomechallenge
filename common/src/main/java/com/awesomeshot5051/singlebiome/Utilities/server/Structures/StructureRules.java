package com.awesomeshot5051.singlebiome.Utilities.server.Structures;

import com.awesomeshot5051.singlebiome.Utilities.events.*;
import net.minecraft.core.*;
import net.minecraft.tags.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.*;

import java.util.*;

/**
 * Decides which structures may generate in a dimension whose biome has been replaced by the single biome.
 * <p>
 * Nothing here names a structure. A structure's "home" dimension comes from the biome tags of its own biome list
 * (is_nether / is_end, anything else counts as Overworld), so modded structures that use those tags work too.
 * <ul>
 *     <li>A structure may always generate in its own dimension, whatever the single biome is.</li>
 *     <li>Overworld structures may generate in any dimension.</li>
 *     <li>Nether and End structures never generate in another dimension.</li>
 * </ul>
 */
public final class StructureRules {

    public enum Kind {OVERWORLD, NETHER, END}

    private StructureRules() {
    }

    /** The dimension a noise generator produces, or null for generators we know nothing about (flat, debug, ...). */
    public static Kind dimensionOf(ChunkGenerator generator) {
        if (!(generator instanceof NoiseBasedChunkGenerator noise)) return null;
        var settings = noise.generatorSettings();
        if (settings.is(NoiseGeneratorSettings.NETHER)) return Kind.NETHER;
        if (settings.is(NoiseGeneratorSettings.END)) return Kind.END;
        return Kind.OVERWORLD;
    }

    /** The home dimension of a single biome, from its tags. */
    public static Kind homeOf(Holder<Biome> biome) {
        if (biome.is(BiomeTags.IS_NETHER)) return Kind.NETHER;
        if (biome.is(BiomeTags.IS_END)) return Kind.END;
        return Kind.OVERWORLD;
    }

    /** The home dimension of a structure, from the biomes it can naturally generate in. */
    public static Kind homeOf(HolderSet<Biome> structureBiomes) {
        boolean nether = false;
        boolean end = false;
        for (Holder<Biome> biome : structureBiomes) {
            if (biome.is(BiomeTags.IS_NETHER)) nether = true;
            else if (biome.is(BiomeTags.IS_END)) end = true;
        }
        if (nether) return Kind.NETHER;
        if (end) return Kind.END;
        return Kind.OVERWORLD;
    }

    /**
     * Whether the single biome has replaced this generator's biomes. Decided from the biome source itself, so it
     * works for any dimension, including modded ones: it can only produce the single biome (plus the Warped Forest,
     * which the Nether keeps).
     */
    public static boolean isOverridden(ChunkGenerator generator) {
        return generator != null && isSingleBiomeSet(generator.getBiomeSource().possibleBiomes());
    }

    /** True if the biomes are only the single biome, plus the Warped Forest kept in the Nether. */
    public static boolean isSingleBiomeSet(Iterable<Holder<Biome>> possibleBiomes) {
        Holder<Biome> target = WorldLoadHandler.targetBiomeOverride;
        if (target == null) return false;
        boolean hasTarget = false;
        for (Holder<Biome> biome : possibleBiomes) {
            if (biome.equals(target)) hasTarget = true;
            else if (!biome.is(Biomes.WARPED_FOREST)) return false;
        }
        return hasTarget;
    }

    /** Whether a structure with the given home may generate in the given dimension. */
    public static boolean mayGenerate(Kind home, Kind dimension) {
        return home == Kind.OVERWORLD || home == dimension;
    }
}
