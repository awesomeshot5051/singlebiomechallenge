package com.awesomeshot5051.singlebiome.Main;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue CHEATS_ENABLED = BUILDER
            .comment("Allow creative players or players with cheats enabled to manually toggle challenge progress in the progress screen.")
            .comment("This does NOT enable commands - only the in-game GUI toggling.")
            .define("cheatsEnabled", false);

    public static final ModConfigSpec SPEC = BUILDER.build();
}