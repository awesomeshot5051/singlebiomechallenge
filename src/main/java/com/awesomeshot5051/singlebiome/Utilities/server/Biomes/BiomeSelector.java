package com.awesomeshot5051.singlebiome.Utilities.server.Biomes;

import com.awesomeshot5051.singlebiome.Utilities.client.api.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.network.chat.*;

import java.util.*;

public class BiomeSelector {
    public static CycleButton<String> getBiomeSelectorButton(List<BiomeOption> biomeOptions,String initialBiomeDisplay,List<String> biomeDisplayNames,int centerX,int y ){
        return CycleButton.builder(
                        Component::literal,
                        initialBiomeDisplay)
                .withValues(biomeDisplayNames)
                .create(centerX - 120, y, 240, 20,
                        Component.literal("Select Biome"),
                        (btn, selectedDisplay) -> {
                            if ("None (Disabled)".equals(selectedDisplay)) {
                                SingleBiomeAPI.pendingBiome = "";
                            } else {
                                biomeOptions.stream()
                                        .filter(opt -> opt.displayName().equals(selectedDisplay))
                                        .findFirst()
                                        .ifPresent(opt -> SingleBiomeAPI.pendingBiome = opt.id());
                            }
                        });
    }
}
