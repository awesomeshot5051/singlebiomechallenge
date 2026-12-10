package com.awesomeshot5051.singlebiome.Backend.DimensionLock;

import com.awesomeshot5051.singlebiome.Backend.VariableStorage.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.*;

public class DimensionLock {

    /**
     * Called by the loader when an entity is about to travel to another dimension.
     *
     * @return true if the travel must be cancelled.
     */
    public static boolean shouldBlockTravel(Object entity, ResourceKey<Level> toDim) {
        if (!(entity instanceof ServerPlayer player)) {
            return false;
        }

        ResourceKey<Level> fromDim = player.level().dimension();
        String targetId = toDim.identifier().toString();

        // Allow ALL movement inside the End (including teleports, commands, etc.)
        if (fromDim == Level.END && toDim == Level.END) {
            return false;
        }

        // Normal dimension locking for everything else
        if (!Variables.isDimensionFullyUnlocked(targetId)) {
            player.sendSystemMessage(Component.literal(
                    "§cThis dimension is locked! You have not met the requirements yet.\n" +
                            "Press §bJ§c to see what you need to unlock"
            ));
            return true;
        }
        return false;
    }
}
