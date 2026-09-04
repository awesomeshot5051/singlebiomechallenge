package com.awesomeshot5051.singlebiome.Utilities.Mixins.server;

import net.minecraft.world.level.dimension.end.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;

@Mixin(EnderDragonFight.class)
public interface EndDragonFightInvoker {

    @Invoker("spawnExitPortal")
    void singlebiome$spawnExitPortal(boolean activated);
}
