package com.awesomeshot5051.singlebiome.neoforge;

import com.awesomeshot5051.singlebiome.Main.*;
import com.awesomeshot5051.singlebiome.Utilities.client.hud.*;
import com.awesomeshot5051.singlebiome.Utilities.client.keyboard.*;
import net.minecraft.client.*;
import net.neoforged.api.distmarker.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.*;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.settings.*;

@EventBusSubscriber(modid = SingleBiomeChallenge.MODID, value = Dist.CLIENT)
public class NeoForgeClientEvents {

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        ModKeyBindings.OPEN_CHALLENGE_MENU.setKeyConflictContext(KeyConflictContext.IN_GAME);
        event.register(ModKeyBindings.OPEN_CHALLENGE_MENU);
        ModKeyBindings.TOGGLE_HUD.setKeyConflictContext(KeyConflictContext.IN_GAME);
        event.register(ModKeyBindings.TOGGLE_HUD);
    }

    @SubscribeEvent
    public static void registerHud(RegisterGuiLayersEvent event) {
        event.registerAboveAll(net.minecraft.resources.Identifier.parse("singlebiomechallenge:requirements"), (graphics, tickCounter) -> ChallengeHud.render(graphics));
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ModKeyBindings.onClientTick(Minecraft.getInstance());
    }
}
