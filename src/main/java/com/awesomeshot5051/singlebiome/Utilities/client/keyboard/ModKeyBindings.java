package com.awesomeshot5051.singlebiome.Utilities.client.keyboard;

import com.mojang.blaze3d.platform.*;
import net.minecraft.client.*;
import net.minecraft.resources.*;
import net.neoforged.api.distmarker.*;
import net.neoforged.fml.common.*;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.settings.*;
import org.lwjgl.glfw.*;

@EventBusSubscriber(modid = "singlebiomechallenge", value = Dist.CLIENT)
public class ModKeyBindings {

    // Define the category (no change needed here)
    public static final KeyMapping.Category SB_CATEGORY = new KeyMapping.Category(Identifier.parse("singlebiomechallenge:main"));

    public static final KeyMapping OPEN_CHALLENGE_MENU = new KeyMapping(
            "key.singlebiomechallenge.open_progress",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_J,
            SB_CATEGORY
    );

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN_CHALLENGE_MENU);
    }
}