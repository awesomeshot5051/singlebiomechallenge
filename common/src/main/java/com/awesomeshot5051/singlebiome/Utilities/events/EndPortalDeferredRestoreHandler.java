package com.awesomeshot5051.singlebiome.Utilities.events;

import com.awesomeshot5051.singlebiome.Utilities.data.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.*;

public class EndPortalDeferredRestoreHandler {

    public static void onLevelLoad(ServerLevel endLevel) {
        if (endLevel.dimension() != Level.END) return;

        // Load your challenge data from the Overworld
        ServerLevel overworld = endLevel.getServer().overworld();
        ChallengeSavedData data = ChallengeSavedData.get(overworld);

        WorldLoadHandler.tryDeferredEndPortalRestore(endLevel, data);
    }
}
