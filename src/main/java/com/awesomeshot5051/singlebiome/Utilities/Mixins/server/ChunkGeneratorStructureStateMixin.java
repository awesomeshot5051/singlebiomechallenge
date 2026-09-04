package com.awesomeshot5051.singlebiome.Utilities.Mixins.server;

import com.awesomeshot5051.singlebiome.Utilities.events.*;
import net.minecraft.core.*;
import net.minecraft.tags.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.structure.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ChunkGeneratorStructureState.class)
public abstract class ChunkGeneratorStructureStateMixin {

    @Inject(method = "hasBiomesForStructureSet", at = @At("HEAD"), cancellable = true)
    private static void singlebiome$forceNativeDimensionStructures(
            StructureSet structureSet,
            BiomeSource biomeSource,
            CallbackInfoReturnable<Boolean> cir) {

        if (WorldLoadHandler.targetBiomeOverride == null) return;

        // 1. Identify the current generation dimension
        boolean isNetherGen = false;
        for (Holder<Biome> b : biomeSource.possibleBiomes()) {
            if (b.equals(WorldLoadHandler.targetBiomeOverride)) continue;
            if (b.is(BiomeTags.IS_NETHER)) {
                isNetherGen = true;
                break;
            }
        }

        // 2. Check if this structure set natively belongs to this dimension
        boolean setIsNether = false;
        for (StructureSet.StructureSelectionEntry entry : structureSet.structures()) {
            for (Holder<Biome> b : entry.structure().value().biomes()) {
                if (b.is(BiomeTags.IS_NETHER)) {
                    setIsNether = true;
                    break;
                }
            }
        }

        // 3. Logic: If the structure's native dimension matches the current generation,
        // force it to 'true' so it stays on the to-do list regardless of the single biome.
        if (isNetherGen == setIsNether) {
            cir.setReturnValue(true);
        }
    }
}