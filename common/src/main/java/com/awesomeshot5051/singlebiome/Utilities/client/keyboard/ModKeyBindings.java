package com.awesomeshot5051.singlebiome.Utilities.client.keyboard;

import com.awesomeshot5051.singlebiome.Utilities.client.hud.*;
import com.awesomeshot5051.singlebiome.Utilities.client.screens.*;
import com.mojang.blaze3d.platform.*;
import net.minecraft.client.*;
import org.lwjgl.glfw.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.*;

public class ModKeyBindings {

    public static final KeyMapping.Category SB_CATEGORY = new KeyMapping.Category(Identifier.parse("singlebiomechallenge:main"));

    public static final KeyMapping OPEN_CHALLENGE_MENU = new KeyMapping(
            "key.singlebiomechallenge.open_progress",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_J,
            SB_CATEGORY
    );

    /** Toggles the requirements HUD. The key is rebindable in Controls; it only fires while Ctrl is held (Ctrl + H by default). */
    public static final KeyMapping TOGGLE_HUD = new KeyMapping(
            "key.singlebiomechallenge.toggle_hud",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            SB_CATEGORY
    );

    /** Call once per client tick, after the world has loaded. */
    public static void onClientTick(Minecraft mc) {
        SummaryPopup.tick(mc);
        if (mc.player == null) return;
        while (OPEN_CHALLENGE_MENU.consumeClick()) {
            mc.setScreenAndShow(new ChallengeProgressScreen());
        }
        while (TOGGLE_HUD.consumeClick()) {
            if (!mc.hasControlDown()) continue;
            ClientSettings.toggleVisible();
            mc.player.sendOverlayMessage(Component.literal("Requirements HUD: " + (ClientSettings.hudVisible.getAsBoolean() ? "shown" : "hidden")));
        }
    }
}
