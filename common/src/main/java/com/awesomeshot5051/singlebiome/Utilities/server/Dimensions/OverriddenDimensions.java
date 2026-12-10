package com.awesomeshot5051.singlebiome.Utilities.server.Dimensions;

import com.awesomeshot5051.singlebiome.Backend.VariableStorage.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Structures.*;
import net.minecraft.core.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.dimension.*;

import java.util.*;

/**
 * Remembers which dimensions had their biome replaced, so the mixins that adjust a dimension (its light and ceiling,
 * its surface blocks) only touch those and leave every other dimension, modded ones included, exactly as it is.
 */
public final class OverriddenDimensions {

    private static final Map<DimensionType, Boolean> TYPE_CACHE = Collections.synchronizedMap(new IdentityHashMap<>());
    private static final ThreadLocal<Boolean> SURFACE_OVERRIDDEN = ThreadLocal.withInitial(() -> false);

    private OverriddenDimensions() {
    }

    // ── Dimension types (hasCeiling / hasSkyLight) ────────────────────────────

    public static void register(DimensionType type) {
        Variables.overriddenDimensionTypes.add(type);
        TYPE_CACHE.clear();
    }

    public static void clear() {
        Variables.overriddenDimensionTypes.clear();
        TYPE_CACHE.clear();
    }

    /** Dimension types are records, so the client's copy equals the server's; the identity cache keeps this cheap. */
    public static boolean isOverridden(DimensionType type) {
        if (Variables.overriddenDimensionTypes.isEmpty()) return false;
        return TYPE_CACHE.computeIfAbsent(type, Variables.overriddenDimensionTypes::contains);
    }

    // ── Surface building ──────────────────────────────────────────────────────

    public static void enterSurface(boolean overridden) {
        SURFACE_OVERRIDDEN.set(overridden);
    }

    /** True while building the surface of a chunk whose biomes were replaced. */
    public static boolean surfaceIsOverridden() {
        return SURFACE_OVERRIDDEN.get();
    }
}
