package com.awesomeshot5051.singlebiome.Main;

import java.util.function.Supplier;

/**
 * Loader-independent view of the mod config. Each loader module installs the real source
 * (NeoForge ModConfigSpec / a Fabric properties file) at startup.
 */
public class Config {

    /** Allow creative players or players with cheats enabled to manually toggle challenge progress in the progress screen. */
    public static Supplier<Boolean> CHEATS_ENABLED = () -> false;
}
