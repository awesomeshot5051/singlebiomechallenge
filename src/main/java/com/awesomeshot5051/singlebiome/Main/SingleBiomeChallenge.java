package com.awesomeshot5051.singlebiome.Main;

import com.mojang.logging.*;
import net.neoforged.fml.*;
import net.neoforged.fml.common.*;
import net.neoforged.fml.config.*;
import net.neoforged.neoforge.client.gui.*;
import org.slf4j.*;

// The value here should match an entry in META-INF/neoforge.mods.toml
@Mod(SingleBiomeChallenge.MODID)
public class SingleBiomeChallenge {

    public static final String MODID = "singlebiomechallenge";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SingleBiomeChallenge(ModContainer modContainer) {

        // Register the mod config (you can clean Config.java later if you want)
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        ModLoadingContext.get().registerExtensionPoint(
                IConfigScreenFactory.class,
                () -> (_, parentScreen) -> new ConfigurationScreen(modContainer, parentScreen)
        );

        LOGGER.info("SingleBiomeChallenge mod initialized");
    }

}