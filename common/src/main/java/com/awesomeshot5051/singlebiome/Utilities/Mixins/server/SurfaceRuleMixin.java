package com.awesomeshot5051.singlebiome.Utilities.Mixins.server;

import com.awesomeshot5051.singlebiome.Backend.VariableStorage.*;
import com.awesomeshot5051.singlebiome.Utilities.events.*;
import net.minecraft.core.*;
import net.minecraft.tags.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.levelgen.*;
import org.spongepowered.asm.mixin.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Dimensions.*;
import net.minecraft.world.level.chunk.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.level.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Structures.*;

@Mixin(SurfaceSystem.class)
public abstract class SurfaceRuleMixin {

    // Remember whether this chunk's biome was replaced, so only those chunks get new rules.
    @Inject(method = "buildSurface", at = @At("HEAD"))
    private void singlebiome$rememberBiomes(RandomState randomState, BiomeManager biomeManager, Registry<Biome> biomes, boolean useLegacyRandom,
                                            WorldGenerationContext generationContext, ChunkAccess protoChunk, NoiseChunk noiseChunk,
                                            SurfaceRules.RuleSource ruleSource, CallbackInfo ci) {
        var pos = protoChunk.getPos();
        Holder<Biome> sampled = biomeManager.getBiome(new BlockPos(pos.getMiddleBlockX(), 64, pos.getMiddleBlockZ()));
        OverriddenDimensions.enterSurface(StructureRules.isSingleBiomeSet(List.of(sampled)));
    }

    @ModifyVariable(
            method = "buildSurface",
            at = @At("HEAD"),
            argsOnly = true)
    private SurfaceRules.RuleSource singlebiome$swapSurfaceRules(SurfaceRules.RuleSource ruleSource) {
        if (WorldLoadHandler.targetBiomeOverride == null || !OverriddenDimensions.surfaceIsOverridden()) {
            return ruleSource;
        }

        Holder<Biome> target = WorldLoadHandler.targetBiomeOverride;

        // Special case for Nether biomes - use Nether's base surface rules
        if (target.is(BiomeTags.IS_NETHER)) {
            if (Variables.netherSurfaceRules != null) {
                return Variables.netherSurfaceRules;
            }
        }
        // Special case for End biomes - use End's base surface rules
        else if (target.is(BiomeTags.IS_END)) {
            if (Variables.endSurfaceRules != null) {
                return Variables.endSurfaceRules;
            }
        }
        // Overworld biomes (ocean, plains, etc.) - use Overworld's surface rules
        // This ensures correct water placement and surface blocks in any dimension
        else if (Variables.overworldNoiseSettings != null) {
            return Variables.overworldNoiseSettings.value().surfaceRule();
        }

        // Ultimate fallback
        return ruleSource;
    }
}