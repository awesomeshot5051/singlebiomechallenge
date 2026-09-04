package com.awesomeshot5051.singlebiome.Backend.DimensionLock;

import com.awesomeshot5051.singlebiome.Backend.VariableStorage.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.*;
import net.neoforged.neoforge.event.entity.*;

@EventBusSubscriber(modid = "singlebiomechallenge")
public class DimensionLock {

    @SubscribeEvent
    public static void onDimensionTravel(EntityTravelToDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        ResourceKey<Level> fromDim = player.level().dimension();
        ResourceKey<Level> toDim = event.getDimension();
        String targetId = toDim.identifier().toString();

        // Allow ALL movement inside the End (including teleports, commands, etc.)
        if (fromDim == Level.END && toDim == Level.END) {
            return;
        }

        // Normal dimension locking for everything else
        if (!Variables.isDimensionFullyUnlocked(targetId)) {
            event.setCanceled(true);
            player.sendSystemMessage(Component.literal(
                    "§cThis dimension is locked! You have not met the requirements yet.\n" +
                            "Press §bJ§c to see what you need to unlock"
            ));
        }
    }
}