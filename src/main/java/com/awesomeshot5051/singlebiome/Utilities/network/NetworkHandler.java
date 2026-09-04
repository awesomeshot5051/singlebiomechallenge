package com.awesomeshot5051.singlebiome.Utilities.network;

import com.awesomeshot5051.singlebiome.Backend.VariableStorage.*;
import com.awesomeshot5051.singlebiome.Main.*;
import com.awesomeshot5051.singlebiome.Utilities.data.*;
import com.awesomeshot5051.singlebiome.Utilities.events.*;
import net.minecraft.server.level.*;
import net.minecraft.server.permissions.*;
import net.minecraft.world.level.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.*;
import net.neoforged.neoforge.network.event.*;
import net.neoforged.neoforge.network.registration.*;

@EventBusSubscriber(modid = "singlebiomechallenge")
public class NetworkHandler {

    @SubscribeEvent
    public static void register(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar("singlebiomechallenge");

        registrar.playToServer(
                ToggleChallengePayload.TYPE,
                ToggleChallengePayload.STREAM_CODEC,
                (payload, context) -> {
                    // Always enqueue work to execute safely on the main server thread
                    context.enqueueWork(() -> {
                        if (context.player() instanceof ServerPlayer player) {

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
                    });
                }
        );
    }
}