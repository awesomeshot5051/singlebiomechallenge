package com.awesomeshot5051.singlebiome.Utilities.network;

import com.awesomeshot5051.singlebiome.Backend.VariableStorage.*;
import com.awesomeshot5051.singlebiome.Main.*;
import com.awesomeshot5051.singlebiome.Utilities.data.*;
import com.awesomeshot5051.singlebiome.Utilities.events.*;
import net.minecraft.server.level.*;
import net.minecraft.server.permissions.*;
import net.minecraft.world.level.*;

/** Server-side handling of {@link ToggleChallengePayload}; must be called on the server thread. */
public class ToggleChallengeHandler {

    public static void handle(ServerPlayer player, ToggleChallengePayload payload) {
        // 1. Secure Server-Side Cheat Check
        if (player.permissions().hasPermission(Permissions.COMMANDS_OWNER) || Config.CHEATS_ENABLED.get()) {
            ServerLevel level = player.level().getLevel().getServer().overworld();
            ChallengeSavedData data = ChallengeSavedData.get(level);

            // 2. Perform the exact same logic as a natural completion
            if (payload.state()) {
                data.markRequirementComplete(payload.dimension(), payload.requirement());
            } else {
                data.resetRequirement(payload.dimension(), payload.requirement());
            }
            if (Variables.isDimensionFullyUnlocked(Level.OVERWORLD.identifier().toString())) {
                ChallengeProgressManager.handleOverworldUnlockIfNeeded(player, data);
            }

            // 3. Save to disk and sync back to all clients
            ChallengeProgressManager.rebuildCache(data);
        }
    }
}
