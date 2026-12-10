package com.awesomeshot5051.singlebiome.Utilities.Mixins.server;

import com.awesomeshot5051.singlebiome.Backend.VariableStorage.*;
import com.awesomeshot5051.singlebiome.Utilities.events.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Structures.*;
import net.minecraft.core.*;
import net.minecraft.tags.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.material.*;
import net.minecraft.world.level.levelgen.material.rule.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

import java.util.*;

/**
 * 26.4 folded the old SurfaceSystem into ChunkTerrainBuilder, which compiles a single MaterialRule once.
 * For columns whose biome was replaced we swap that evaluator for one compiled from the target biome's dimension rule.
 */
@Mixin(ChunkTerrainBuilder.class)
public abstract class SurfaceRuleMixin {

    @Shadow
    @Final
    private MaterialRuleContext ruleContext;

    @Shadow
    @Final
    private RuleEvaluator ruleEvaluator;

    @Unique
    private final Map<MaterialRule, RuleEvaluator> singlebiome$evaluators = new IdentityHashMap<>();

    @Redirect(
            method = "fillColumn",
            at = @At(value = "FIELD", target = "Lnet/minecraft/world/level/levelgen/ChunkTerrainBuilder;ruleEvaluator:Lnet/minecraft/world/level/levelgen/material/rule/RuleEvaluator;"))
    private RuleEvaluator singlebiome$swapRuleEvaluator(ChunkTerrainBuilder self) {
        if (WorldLoadHandler.targetBiomeOverride == null
                || !StructureRules.isSingleBiomeSet(List.of(this.ruleContext.getBiome()))) {
            return this.ruleEvaluator;
        }

        MaterialRule replacement = singlebiome$pickRule(WorldLoadHandler.targetBiomeOverride);
        if (replacement == null) {
            return this.ruleEvaluator;
        }
        synchronized (this.singlebiome$evaluators) {
            return this.singlebiome$evaluators.computeIfAbsent(replacement, r -> r.compile(this.ruleContext));
        }
    }

    @Unique
    private static MaterialRule singlebiome$pickRule(Holder<Biome> target) {
        if (target.is(BiomeTags.IS_NETHER)) {
            return Variables.netherSurfaceRules;
        } else if (target.is(BiomeTags.IS_END)) {
            return Variables.endSurfaceRules;
        } else if (Variables.overworldNoiseSettings != null) {
            // Overworld biomes (ocean, plains, etc.): the Overworld's rule gives correct water and surface blocks in any dimension.
            return Variables.overworldNoiseSettings.value().materialRule().value();
        }
        return null;
    }
}
