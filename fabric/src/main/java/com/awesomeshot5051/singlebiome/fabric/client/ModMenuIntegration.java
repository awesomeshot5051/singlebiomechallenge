package com.awesomeshot5051.singlebiome.fabric.client;

import com.awesomeshot5051.singlebiome.Utilities.client.hud.*;
import com.terraformersmc.modmenu.api.*;

/** Lets Mod Menu open the HUD options (Mod Menu is optional; this class is only loaded when it is installed). */
public class ModMenuIntegration implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return HudSettingsScreen::new;
    }
}
