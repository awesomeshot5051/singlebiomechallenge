package com.awesomeshot5051.singlebiome.Utilities.Mixins.server;

import com.awesomeshot5051.singlebiome.Utilities.server.Structures.*;
import net.minecraft.world.level.levelgen.structure.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

import java.util.*;

@Mixin(Structure.class)
public abstract class StructureMixin {

    /**
     * In a dimension whose biome was replaced: Nether and End structures stay in their own dimension, everything
     * else is left to vanilla (the biome check itself is waived below).
     */
    @Inject(method = "findValidGenerationPoint", at = @At("HEAD"), cancellable = true)
    private void singlebiome$filterByDimension(Structure.GenerationContext context, CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir) {
        StructureRules.Kind dimension = StructureRules.dimensionOf(context.chunkGenerator());
        if (dimension == null || !StructureRules.isOverridden(context.chunkGenerator())) return;

        Structure structure = (Structure) (Object) this;
        if (!StructureRules.mayGenerate(StructureRules.homeOf(structure.biomes()), dimension)) {
            cir.setReturnValue(Optional.empty());
        }
    }
}
