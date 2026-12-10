package com.awesomeshot5051.singlebiome.neoforge;

import com.awesomeshot5051.singlebiome.Backend.DimensionLock.*;
import com.awesomeshot5051.singlebiome.Main.*;
import com.awesomeshot5051.singlebiome.Utilities.data.datapack.*;
import com.awesomeshot5051.singlebiome.Utilities.events.*;
import com.awesomeshot5051.singlebiome.Utilities.network.*;
import net.minecraft.server.level.*;
import net.minecraft.server.packs.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.*;
import net.neoforged.neoforge.event.*;
import net.neoforged.neoforge.event.entity.*;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.level.*;
import net.neoforged.neoforge.event.server.*;
import net.neoforged.neoforge.event.tick.*;
import net.neoforged.neoforge.network.event.*;
import net.neoforged.neoforge.network.registration.*;

/** Forwards NeoForge events to the shared handlers in common. */
@EventBusSubscriber(modid = SingleBiomeChallenge.MODID)
public class NeoForgeEvents {

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        WorldLoadHandler.onServerAboutToStart(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        WorldLoadHandler.onServerStarting(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        ChallengeProgressManager.onServerStarted(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ChallengeProgressManager.onServerStopped();
        WorldLoadHandler.onServerStopped(event.getServer());
    }

    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        WorldLoadHandler.onLevelLoad(level);
        EndPortalDeferredRestoreHandler.onLevelLoad(level);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ChallengeProgressManager.onPlayerTick(player);
        WorldLoadHandler.onPlayerTickInEnd(player);
        WorldLoadHandler.onPlayerFirstTick(player);
    }

    @SubscribeEvent
    public static void onPlayerJoin(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) ChallengeMessages.sendOverview(player);
    }

    @SubscribeEvent
    public static void onEntityKilled(LivingDeathEvent event) {
        ChallengeProgressManager.onEntityKilled(event.getEntity(), event.getSource());
    }

    @SubscribeEvent
    public static void onDimensionTravel(EntityTravelToDimensionEvent event) {
        if (DimensionLock.shouldBlockTravel(event.getEntity(), event.getDimension())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA) return;
        DataPackWriter.onAddPackFinders(event::addRepositorySource);
    }

    @SubscribeEvent
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(SingleBiomeChallenge.MODID);
        registrar.playToServer(
                ToggleChallengePayload.TYPE,
                ToggleChallengePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ToggleChallengeHandler.handle(player, payload);
                    }
                })
        );
    }
}
