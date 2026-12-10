package com.awesomeshot5051.singlebiome.Utilities.Mixins.server;

import com.awesomeshot5051.singlebiome.Backend.VariableStorage.*;
import com.awesomeshot5051.singlebiome.Utilities.events.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Dimensions.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Structures.*;
import net.minecraft.core.*;
import net.minecraft.tags.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.material.*;
import net.minecraft.world.level.levelgen.material.rule.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

import java.util.*;

/**
 * In 26.3 the surface is built by MaterialSystem.buildSurface, which takes the dimension's MaterialRule as an argument:
 * for chunks whose biome was replaced we swap that rule for the target biome's dimension rule.
 */
@Mixin(MaterialSystem.class)
public abstract class SurfaceRuleMixin {

    // Remember whether this chunk's biome was replaced, so only those chunks get new rules.
    @Inject(method = "buildSurface", at = @At("HEAD"))
    private void singlebiome$rememberBiomes(RandomState randomState, BiomeManager biomeManager, WorldGenerationContext generationContext,
                                            ChunkAccess protoChunk, NoiseChunk noiseChunk, MaterialRule rule, Set<Holder<Biome>> biomes,
                                            CallbackInfo ci) {
        var pos = protoChunk.getPos();
        Holder<Biome> sampled = biomeManager.getBiome(new BlockPos(pos.getMiddleBlockX(), 64, pos.getMiddleBlockZ()));
        OverriddenDimensions.enterSurface(StructureRules.isSingleBiomeSet(List.of(sampled)));
    }

    @ModifyVariable(method = "buildSurface", at = @At("HEAD"), argsOnly = true)
    private MaterialRule singlebiome$swapSurfaceRules(MaterialRule rule) {
        if (WorldLoadHandler.targetBiomeOverride == null || !OverriddenDimensions.surfaceIsOverridden()) {
            return rule;
        }

        Holder<Biome> target = WorldLoadHandler.targetBiomeOverride;

        if (target.is(BiomeTags.IS_NETHER)) {
            if (Variables.netherSurfaceRules != null) return Variables.netherSurfaceRules;
        } else if (target.is(BiomeTags.IS_END)) {
            if (Variables.endSurfaceRules != null) return Variables.endSurfaceRules;
        } else if (Variables.overworldNoiseSettings != null) {
            // Overworld biomes (ocean, plains, etc.): the Overworld's rule gives correct water and surface blocks in any dimension.
            return Variables.overworldNoiseSettings.value().materialRule().value();
        }
        return rule;
    }
}
