package com.awesomeshot5051.singlebiome.Utilities.Mixins.server;

import com.awesomeshot5051.singlebiome.Utilities.events.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.tags.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.levelgen.structure.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

import java.util.*;

@Mixin(Structure.class)
public abstract class StructureMixin {

    @Inject(method = "findValidGenerationPoint", at = @At("HEAD"), cancellable = true)
    private void singlebiome$filterByDimension(Structure.GenerationContext context, CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir) {
        if (WorldLoadHandler.targetBiomeOverride == null) return;

        Structure structure = (Structure) (Object) this;

        // 1. Identify current dimension
        int minY = context.heightAccessor().getMinY();
        int height = context.heightAccessor().getHeight();
        boolean isNetherGen = (minY == 0 && height == 128);

        // 2. Identify structure's native dimension
        boolean isNetherStruct = false;
        for (Holder<Biome> b : structure.biomes()) {
            if (b.is(BiomeTags.IS_NETHER)) {
                isNetherStruct = true;
                break;
            }
        }

        // 3. Get Structure ID for Critical Exceptions
        Registry<Structure> registry = context.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        String structId = registry.getResourceKey(structure)
                .map(ResourceKey::identifier)
                .map(Object::toString)
                .orElse("");

        // CRITICAL EXCEPTIONS: Fortress and Stronghold always pass
        if (structId.equals("minecraft:stronghold") || structId.equals("minecraft:fortress")) return;

        // 4. Dimension Locking: Only allow structures native to the current dimension
        if (isNetherGen != isNetherStruct) {
            cir.setReturnValue(Optional.empty());
        }
    }

    @Inject(method = "isValidBiome", at = @At("HEAD"), cancellable = true)
    private static void singlebiome$forceValidInDimension(Structure.GenerationStub stub, Structure.GenerationContext context, CallbackInfoReturnable<Boolean> cir) {
        if (WorldLoadHandler.targetBiomeOverride != null) {
            // Once a structure passes the dimension-locking bouncer above,
            // we force it to accept the single biome as valid.
            cir.setReturnValue(true);
        }
    }
}