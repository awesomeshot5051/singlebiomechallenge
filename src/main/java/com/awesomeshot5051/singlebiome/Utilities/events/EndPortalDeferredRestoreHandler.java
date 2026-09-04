package com.awesomeshot5051.singlebiome.Utilities.events;

import com.awesomeshot5051.singlebiome.Utilities.data.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.*;
import net.neoforged.neoforge.event.level.*;

@EventBusSubscriber(modid = "singlebiomechallenge")
public class EndPortalDeferredRestoreHandler {

    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel endLevel)) return;
        if (endLevel.dimension() != Level.END) return;

        // Load your challenge data from the Overworld
        ServerLevel overworld = endLevel.getServer().overworld();
        ChallengeSavedData data = ChallengeSavedData.get(overworld);

        WorldLoadHandler.tryDeferredEndPortalRestore(endLevel, data);
    }
}