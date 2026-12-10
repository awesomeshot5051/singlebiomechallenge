package com.awesomeshot5051.singlebiome.Utilities.server.Dimensions;

import com.awesomeshot5051.singlebiome.Utilities.server.*;
import net.minecraft.client.gui.screens.worldselection.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Structures.*;
import net.minecraft.core.*;
import net.minecraft.resources.*;
import net.minecraft.world.level.dimension.*;

import java.util.*;

import static com.awesomeshot5051.singlebiome.Utilities.strings.PrettifyString.*;

/**
 * A dimension the player can pick on the Create World screen. The list is read from the world's dimension registry,
 * so dimensions added by mods or data packs are included.
 */
public record DimensionOption(String id, String displayName) implements ChallengeOption {

    private static final List<String> VANILLA_ORDER = List.of("minecraft:overworld", "minecraft:the_nether", "minecraft:the_end");

    /** Every dimension of the world being created: the three vanilla ones first, then the others by name. */
    public static List<DimensionOption> getAll(CreateWorldScreen screen) {
        Registry<LevelStem> stems = screen.getUiState().getSettings().datapackDimensions();
        List<DimensionOption> options = new ArrayList<>();
        for (var key : stems.registryKeySet()) {
            String id = key.identifier().toString();
            options.add(new DimensionOption(id, displayFor(id)));
        }
        options.sort(Comparator
                .comparingInt((DimensionOption o) -> {
                    int index = VANILLA_ORDER.indexOf(o.id());
                    return index >= 0 ? index : VANILLA_ORDER.size();
                })
                .thenComparing(DimensionOption::displayName));
        // Always offer the three vanilla dimensions, even if the registry could not be read.
        for (String vanilla : VANILLA_ORDER) {
            if (options.stream().noneMatch(o -> o.id().equals(vanilla))) {
                options.add(VANILLA_ORDER.indexOf(vanilla), new DimensionOption(vanilla, displayFor(vanilla)));
            }
        }
        return options;
    }

    /** A readable, unique name: "The Nether" for vanilla, "Some Dimension (modid)" for everything else. */
    public static String displayFor(String id) {
        return switch (id) {
            case "minecraft:overworld" -> "Overworld";
            case "minecraft:the_nether" -> "The Nether";
            case "minecraft:the_end" -> "The End";
            default -> {
                String namespace = id.contains(":") ? id.substring(0, id.indexOf(':')) : "minecraft";
                yield "minecraft".equals(namespace) ? prettifyName(id) : prettifyName(id) + " (" + namespace + ")";
            }
        };
    }

    /** Which kind of dimension (Overworld-like, Nether-like, End-like) this dimension generates, from its noise settings. */
    public static StructureRules.Kind kindOf(CreateWorldScreen screen, String id) {
        // The three vanilla dimensions are known by id; only modded ones need their generator inspected.
        switch (id) {
            case "minecraft:overworld" -> { return StructureRules.Kind.OVERWORLD; }
            case "minecraft:the_nether" -> { return StructureRules.Kind.NETHER; }
            case "minecraft:the_end" -> { return StructureRules.Kind.END; }
            default -> { }
        }
        Registry<LevelStem> stems = screen.getUiState().getSettings().datapackDimensions();
        var stem = stems.getOptional(ResourceKey.create(net.minecraft.core.registries.Registries.LEVEL_STEM, Identifier.parse(id)));
        StructureRules.Kind kind = stem.map(s -> StructureRules.dimensionOf(s.generator())).orElse(null);
        return kind != null ? kind : StructureRules.Kind.OVERWORLD;
    }
}
