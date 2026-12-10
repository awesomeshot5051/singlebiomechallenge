package com.awesomeshot5051.singlebiome.neoforge;

import com.awesomeshot5051.singlebiome.Main.*;
import com.awesomeshot5051.singlebiome.Utilities.network.*;
import net.neoforged.fml.*;
import net.neoforged.fml.common.*;
import net.neoforged.fml.config.*;
import net.neoforged.fml.loading.*;
import net.neoforged.neoforge.client.gui.*;
import net.neoforged.neoforge.client.network.*;
import net.neoforged.neoforge.common.*;

import java.nio.file.*;

@Mod(SingleBiomeChallenge.MODID)
public class SingleBiomeChallengeNeoForge {

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue CHEATS_ENABLED = BUILDER
            .comment("Allow creative players or players with cheats enabled to manually toggle challenge progress in the progress screen.")
            .comment("This does NOT enable commands - only the in-game GUI toggling.")
            .define("cheatsEnabled", false);

    public static final ModConfigSpec SPEC = BUILDER.build();

    public SingleBiomeChallengeNeoForge(ModContainer modContainer) {
        Platform.set(new Platform() {
            @Override
            public Path configDir() {
                return FMLPaths.CONFIGDIR.get();
            }

            @Override
            public void sendToggleToServer(ToggleChallengePayload payload) {
                ClientPacketDistributor.sendToServer(payload);
            }
        });
        Config.CHEATS_ENABLED = CHEATS_ENABLED::get;

        modContainer.registerConfig(ModConfig.Type.COMMON, SPEC);
        if (FMLEnvironment.getDist().isClient()) {
            ClientHooks.registerConfigScreen(modContainer);
        }
        SingleBiomeChallenge.LOGGER.info("SingleBiomeChallenge mod initialized");
    }

    /** Isolated so the server never loads client-only classes. */
    private static final class ClientHooks {
        static void registerConfigScreen(ModContainer modContainer) {
            modContainer.registerExtensionPoint(IConfigScreenFactory.class, (container, parent) -> new ConfigurationScreen(container, parent));
        }
    }
}
