package com.awesomeshot5051.singlebiome.Main;

import com.awesomeshot5051.singlebiome.Utilities.client.keyboard.ModKeyBindings;
import com.awesomeshot5051.singlebiome.Utilities.client.screens.*;
import net.minecraft.client.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.*;

@Mod(value = SingleBiomeChallenge.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = SingleBiomeChallenge.MODID, value = Dist.CLIENT)
public class SingleBiomeChallengeClient {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        SingleBiomeChallenge.LOGGER.info("SingleBiomeChallenge client setup complete");
    }

    // Register the keybinding (required in 26.1)
    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        ModKeyBindings.registerKeys(event);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity().level().isClientSide()) {
            if (ModKeyBindings.OPEN_CHALLENGE_MENU.consumeClick()) {
                Minecraft.getInstance().setScreen(new ChallengeProgressScreen());
            }
        }
    }
}