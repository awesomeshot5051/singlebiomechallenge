package com.awesomeshot5051.singlebiome.Utilities.Mixins.server;

import com.awesomeshot5051.singlebiome.Utilities.server.Structures.*;
import net.minecraft.world.level.levelgen.structure.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

/** 26.4 moved the biome check from Structure.isValidBiome (static) onto GenerationContext. */
@Mixin(Structure.GenerationContext.class)
public abstract class StructureGenerationContextMixin {

    @Shadow
    public abstract net.minecraft.world.level.chunk.ChunkGenerator chunkGenerator();

    /** A structure that passed the dimension filter in StructureMixin is accepted regardless of the single biome. */
    @Inject(method = "isValidBiome", at = @At("HEAD"), cancellable = true)
    private void singlebiome$forceValidInDimension(Structure.GenerationStub stub, CallbackInfoReturnable<Boolean> cir) {
        if (StructureRules.isOverridden(this.chunkGenerator())) {
            cir.setReturnValue(true);
        }
    }
}
