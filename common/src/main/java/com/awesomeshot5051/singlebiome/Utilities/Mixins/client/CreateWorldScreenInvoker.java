package com.awesomeshot5051.singlebiome.Utilities.Mixins.client;

import com.mojang.datafixers.util.*;
import net.minecraft.client.gui.screens.worldselection.*;
import net.minecraft.server.packs.repository.*;
import net.minecraft.world.level.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;

import java.nio.file.*;
import java.util.function.*;

@Mixin(CreateWorldScreen.class)
public interface CreateWorldScreenInvoker {

    @Invoker("getDataPackSelectionSettings")
    Pair<Path, PackRepository> singlebiome$getDataPackSelectionSettings(WorldDataConfiguration dataConfiguration);

    @Invoker("applyNewPackConfig")
    void singlebiome$applyNewPackConfig(PackRepository packRepository, WorldDataConfiguration newConfig, Consumer<WorldDataConfiguration> onAbort);
}
