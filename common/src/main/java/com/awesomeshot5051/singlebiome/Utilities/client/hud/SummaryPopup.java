package com.awesomeshot5051.singlebiome.Utilities.client.hud;

import com.awesomeshot5051.singlebiome.Utilities.client.screens.*;
import com.awesomeshot5051.singlebiome.Utilities.data.*;
import com.awesomeshot5051.singlebiome.Utilities.preset.*;
import net.minecraft.client.*;

/** Opens the challenge card once, the first time a player loads into a world that has a challenge (singleplayer / LAN host). */
public final class SummaryPopup {

    private static boolean checked;

    private SummaryPopup() {
    }

    public static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            checked = false; // left the world: check again next time
            return;
        }
        if (checked || mc.gui.screen() != null || mc.player.tickCount < 40) return;
        var server = mc.getSingleplayerServer();
        if (server == null) {
            checked = true;
            return;
        }
        checked = true;
        if (!ClientSettings.showSummaryCard.getAsBoolean()) return;

        server.execute(() -> {
            ChallengeSavedData data = ChallengeSavedData.get(server.overworld());
            if (data.isSummaryShown()) return;
            data.setSummaryShown(true);
            ChallengePreset preset = ChallengePreset.fromSavedData(data);
            boolean hasChallenge = !preset.biome().isEmpty() || !preset.challenges().isEmpty() || !preset.goals().isEmpty();
            if (!hasChallenge) return;
            String worldName = server.getWorldData().getLevelName();
            mc.execute(() -> {
                if (mc.gui.screen() == null) mc.setScreenAndShow(new SummaryScreen(preset, worldName));
            });
        });
    }
}
