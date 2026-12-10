package com.awesomeshot5051.singlebiome.fabric.client;

import com.awesomeshot5051.singlebiome.Utilities.client.keyboard.*;
import com.awesomeshot5051.singlebiome.Utilities.network.*;
import net.fabricmc.api.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.client.keymapping.v1.*;
import net.fabricmc.fabric.api.client.networking.v1.*;

public class SingleBiomeChallengeFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        KeyMappingHelper.registerKeyMapping(ModKeyBindings.OPEN_CHALLENGE_MENU);
        ClientTickEvents.END_CLIENT_TICK.register(ModKeyBindings::onClientTick);
    }

    public static void send(ToggleChallengePayload payload) {
        ClientPlayNetworking.send(payload);
    }
}
