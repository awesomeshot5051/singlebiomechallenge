package com.awesomeshot5051.singlebiome.fabric.mixin;

import com.awesomeshot5051.singlebiome.Backend.DimensionLock.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.portal.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

/** Fabric counterpart of NeoForge's cancelable EntityTravelToDimensionEvent, for players. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerTeleportMixin {

    @Inject(method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;",
            at = @At("HEAD"), cancellable = true)
    private void singlebiome$lockDimensions(TeleportTransition transition, CallbackInfoReturnable<ServerPlayer> cir) {
        if (DimensionLock.shouldBlockTravel((ServerPlayer) (Object) this, transition.newLevel().dimension())) {
            cir.setReturnValue(null);
        }
    }
}
