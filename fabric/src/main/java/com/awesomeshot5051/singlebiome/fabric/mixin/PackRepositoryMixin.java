package com.awesomeshot5051.singlebiome.fabric.mixin;

import com.awesomeshot5051.singlebiome.Utilities.data.datapack.*;
import net.minecraft.server.packs.repository.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

import java.util.*;

/**
 * Fabric counterpart of NeoForge's AddPackFindersEvent (SERVER_DATA): appends the virtual
 * single-biome data pack to every server-side pack repository.
 */
@Mixin(PackRepository.class)
public abstract class PackRepositoryMixin {

    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
    private static RepositorySource[] singlebiome$addVirtualPack(RepositorySource[] sources) {
        boolean server = false;
        for (RepositorySource source : sources) {
            if (source instanceof ServerPacksSource) {
                server = true;
                break;
            }
        }
        if (!server) return sources;

        List<RepositorySource> all = new ArrayList<>(Arrays.asList(sources));
        DataPackWriter.onAddPackFinders(all::add);
        return all.toArray(new RepositorySource[0]);
    }
}
