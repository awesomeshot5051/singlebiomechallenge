package com.awesomeshot5051.singlebiome.Utilities.server.Biomes;

import com.awesomeshot5051.singlebiome.Utilities.server.*;
import net.minecraft.client.gui.screens.worldselection.*;
import net.minecraft.core.registries.*;

import java.util.*;
import java.util.stream.*;

import static com.awesomeshot5051.singlebiome.Utilities.strings.PrettifyString.prettifyName;

public record BiomeOption(String id, String displayName) implements ChallengeOption {
    public static List<BiomeOption> getAllBiomeOptions(CreateWorldScreen createWorldScreen) {
        return createWorldScreen.getUiState()
                .getSettings()
                .worldgenLoadContext()
                .lookupOrThrow(Registries.BIOME)
                .listElementIds()
                .map(key -> {
                    String id = key.identifier().toString();
                    String display = prettifyName(id);
                    return new BiomeOption(id, display);
                })
                .sorted(Comparator.comparing(BiomeOption::displayName))
                .collect(Collectors.toList());
    }
}