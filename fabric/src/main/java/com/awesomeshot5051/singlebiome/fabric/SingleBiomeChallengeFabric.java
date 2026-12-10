package com.awesomeshot5051.singlebiome.fabric;

import com.awesomeshot5051.singlebiome.Main.*;
import com.awesomeshot5051.singlebiome.Utilities.events.*;
import com.awesomeshot5051.singlebiome.Utilities.network.*;
import net.fabricmc.api.*;
import net.fabricmc.fabric.api.entity.event.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.loader.api.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.*;

import java.nio.file.*;

public class SingleBiomeChallengeFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        Platform.set(new Platform() {
            @Override
            public Path configDir() {
                return FabricLoader.getInstance().getConfigDir();
            }

            @Override
            public void sendToggleToServer(ToggleChallengePayload payload) {
                // Only ever called from the client screen.
                com.awesomeshot5051.singlebiome.fabric.client.SingleBiomeChallengeFabricClient.send(payload);
            }
        });
        FabricConfig.load(FabricLoader.getInstance().getConfigDir());

        // --- Server lifecycle ---
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            WorldLoadHandler.onServerAboutToStart(server);
            // Noise settings must be ready before world generation.
            WorldLoadHandler.onServerStarting(server);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            // Mirrors NeoForge's ServerStartingEvent, which fires once the levels are loaded.
            WorldLoadHandler.onServerStarting(server);
            ChallengeProgressManager.onServerStarted(server);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            ChallengeProgressManager.onServerStopped();
            WorldLoadHandler.onServerStopped(server);
        });

        // --- Level load ---
        ServerLevelEvents.LOAD.register((server, level) -> {
            WorldLoadHandler.onLevelLoad(level);
            EndPortalDeferredRestoreHandler.onLevelLoad(level);
        });

        // --- Player tick ---
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                ChallengeProgressManager.onPlayerTick(player);
                WorldLoadHandler.onPlayerTickInEnd(player);
                WorldLoadHandler.onPlayerFirstTick(player);
            }
        });

        // --- Kills (ALLOW_DEATH fires before death is processed, like NeoForge's LivingDeathEvent) ---
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            ChallengeProgressManager.onEntityKilled(entity, source);
            return true;
        });

        // --- Chat: the requirement list when joining ---
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> ChallengeMessages.sendOverview(handler.getPlayer()));

        // --- Network ---
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.serverboundPlay().register(ToggleChallengePayload.TYPE, ToggleChallengePayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ToggleChallengePayload.TYPE, (payload, context) ->
                context.server().execute(() -> ToggleChallengeHandler.handle(context.player(), payload)));

        SingleBiomeChallenge.LOGGER.info("SingleBiomeChallenge mod initialized (Fabric)");
    }
}
