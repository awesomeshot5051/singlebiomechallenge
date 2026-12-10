package com.awesomeshot5051.singlebiome.Utilities.Mixins.server;

import com.awesomeshot5051.singlebiome.Utilities.events.*;
import net.minecraft.core.*;
import net.minecraft.tags.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.dimension.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Dimensions.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(DimensionType.class)
public abstract class DimensionTypeMixin {

    @Inject(method = "hasCeiling", at = @At("HEAD"), cancellable = true)
    private void singlebiome$toggleCeiling(CallbackInfoReturnable<Boolean> cir) {
        Holder<Biome> target = WorldLoadHandler.targetBiomeOverride;
        if (target != null && OverriddenDimensions.isOverridden((DimensionType) (Object) this)) {
            // If the target biome is NOT a Nether biome, remove the ceiling.
            // This allows Overworld Oceans in the Nether to have a sky.
            if (!target.is(BiomeTags.IS_NETHER)) {
                cir.setReturnValue(false);
            }
        }
    }

    @Inject(method = "hasSkyLight", at = @At("HEAD"), cancellable = true)
    private void singlebiome$toggleSkyLight(CallbackInfoReturnable<Boolean> cir) {
        Holder<Biome> target = WorldLoadHandler.targetBiomeOverride;
        if (target != null && OverriddenDimensions.isOverridden((DimensionType) (Object) this)) {
            // Force skylight based on the biome type.
            // Overworld biomes get skylight; Nether/End biomes do not.
            cir.setReturnValue(!target.is(BiomeTags.IS_NETHER));
        }
    }
}