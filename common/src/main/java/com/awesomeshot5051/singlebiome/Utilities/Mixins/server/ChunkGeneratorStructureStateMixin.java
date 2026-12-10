package com.awesomeshot5051.singlebiome.Utilities.Mixins.server;

import com.awesomeshot5051.singlebiome.Utilities.server.Structures.*;
import net.minecraft.core.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.structure.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

import java.util.*;

@Mixin(ChunkGeneratorStructureState.class)
public abstract class ChunkGeneratorStructureStateMixin {

    /**
     * Vanilla drops a structure set from a dimension when none of the dimension's biomes can host it, which with a
     * single biome removes almost everything. Keep every set; {@link StructureMixin} then decides per structure
     * which ones may really generate in this dimension.
     */
    @Inject(method = "hasBiomesForStructureSet", at = @At("HEAD"), cancellable = true)
    private static void singlebiome$keepStructureSets(
            StructureSet structureSet,
            BiomeSource biomeSource,
            CallbackInfoReturnable<Boolean> cir) {

        if (StructureRules.isSingleBiomeSet(biomeSource.possibleBiomes())) {
            cir.setReturnValue(true);
        }
    }

    /**
     * Vanilla builds a second list, used by /locate and explorer maps, that again requires the dimension's
     * biomes to match a structure's biomes. Without this, structures generate but can never be located.
     * Treat every biome as present while the single biome is active; {@link StructureMixin} still decides per
     * structure whether it may generate.
     */
    @ModifyVariable(method = "generatePositions", at = @At("STORE"), ordinal = 0)
    private Set<Holder<Biome>> singlebiome$everyBiomeCounts(Set<Holder<Biome>> possibleBiomes) {
        if (!StructureRules.isSingleBiomeSet(possibleBiomes)) return possibleBiomes;
        return new AbstractSet<>() {
            @Override
            public Iterator<Holder<Biome>> iterator() {
                return possibleBiomes.iterator();
            }

            @Override
            public int size() {
                return possibleBiomes.size();
            }

            @Override
            public boolean contains(Object o) {
                return true;
            }
        };
    }
}
