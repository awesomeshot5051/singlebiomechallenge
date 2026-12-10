package com.awesomeshot5051.singlebiome.Utilities.server;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

import static com.awesomeshot5051.singlebiome.Utilities.strings.PrettifyString.prettifyName;

// 1. The Interface (Allows us to sort any of these generically)
public interface ChallengeOption {
    String id();
    String displayName();

        // 3. The Dynamic Registry Fetcher (For Biomes & Structures)
        static <T extends ChallengeOption> List<T> getDynamicRegistryOptions(CreateWorldScreen screen, ResourceKey<? extends Registry<?>> registryKey, BiFunction<String, String, T> constructor) {
            return screen.getUiState().getSettings().worldgenLoadContext()
                    .lookupOrThrow(registryKey)
                    .listElementIds()
                    .map(key -> {
                        String id = key.identifier().toString();
                        return constructor.apply(id, prettifyName(id));
                    })
                    .sorted(Comparator.comparing(ChallengeOption::displayName))
                    .collect(Collectors.toList());
        }

        // 4. The Static Registry Fetcher (For Items, Blocks, & Mobs)
        static <T extends ChallengeOption> List<T> getStaticRegistryOptions(Registry<?> registry, BiFunction<String, String, T> constructor) {
            return registry.entrySet().stream()
                    .map(e -> {
                        String id = e.getKey().identifier().toString();
                        return constructor.apply(id, prettifyName(id));
                    })
                    .sorted(Comparator.comparing(ChallengeOption::displayName))
                    .collect(Collectors.toList());
        }
}