package com.awesomeshot5051.singlebiome.neoforge;

import com.awesomeshot5051.singlebiome.Main.*;
import com.awesomeshot5051.singlebiome.Utilities.client.hud.*;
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

    // Client options: shown in the mod's config screen and used by the requirements HUD.
    private static final ModConfigSpec.Builder CLIENT_BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue HUD_VISIBLE = CLIENT_BUILDER
            .comment("Show the requirements list in the top left corner (Ctrl + H toggles it in game).")
            .define("hudVisible", true);

    public static final ModConfigSpec.EnumValue<ClientSettings.HudMode> HUD_MODE = CLIENT_BUILDER
            .comment("SHOW_ALL lists every locked dimension, SHOW_NEXT only the next one to unlock.")
            .defineEnum("hudMode", ClientSettings.HudMode.SHOW_NEXT);

    public static final ModConfigSpec.IntValue HUD_SCALE = CLIENT_BUILDER
            .comment("Size of the requirements list in percent.")
            .defineInRange("hudScale", ClientSettings.DEFAULT_SCALE, ClientSettings.MIN_SCALE, ClientSettings.MAX_SCALE);

    public static final ModConfigSpec.EnumValue<ClientSettings.IconMode> HUD_ICONS = CLIENT_BUILDER
            .comment("ICONS: icons only for items, blocks and mobs. HIDDEN: names instead of icons. ICONS_AND_LABELS: both.")
            .defineEnum("hudIcons", ClientSettings.IconMode.ICONS);

    public static final ModConfigSpec.BooleanValue SHOW_SUMMARY_CARD = CLIENT_BUILDER
            .comment("Show the challenge card (everything that is set up) the first time you load into a new world.")
            .define("showSummaryCard", true);

    public static final ModConfigSpec CLIENT_SPEC = CLIENT_BUILDER.build();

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
        modContainer.registerConfig(ModConfig.Type.CLIENT, CLIENT_SPEC);
        ClientSettings.hudVisible = HUD_VISIBLE::get;
        ClientSettings.setHudVisible = value -> {
            HUD_VISIBLE.set(value);
            CLIENT_SPEC.save();
        };
        ClientSettings.hudMode = HUD_MODE::get;
        ClientSettings.setHudMode = value -> {
            HUD_MODE.set(value);
            CLIENT_SPEC.save();
        };
        ClientSettings.showSummaryCard = SHOW_SUMMARY_CARD::get;
        ClientSettings.setShowSummaryCard = value -> {
            SHOW_SUMMARY_CARD.set(value);
            CLIENT_SPEC.save();
        };
        ClientSettings.hudScale = HUD_SCALE::get;
        ClientSettings.setHudScale = value -> {
            HUD_SCALE.set(Math.max(ClientSettings.MIN_SCALE, Math.min(ClientSettings.MAX_SCALE, value)));
            CLIENT_SPEC.save();
        };
        ClientSettings.hudIconMode = HUD_ICONS::get;
        ClientSettings.setHudIconMode = value -> {
            HUD_ICONS.set(value);
            CLIENT_SPEC.save();
        };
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
