package com.awesomeshot5051.singlebiome.Utilities.client.screens;

import com.awesomeshot5051.singlebiome.Utilities.client.api.*;
import com.awesomeshot5051.singlebiome.Utilities.preset.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Dimensions.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.worldselection.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.*;

import java.nio.file.*;
import java.util.*;

/** Imports a preset file: sets the biome, toggles, spawn dimension, locked dimensions, requirements and goals in one go. */
public class PresetImportScreen extends Screen {

    private final SingleBiomeChallengeScreen parentScreen;
    private final CreateWorldScreen createWorldScreen;
    private final List<Path> files = new ArrayList<>();

    private Path chosen;
    private String typedPath = "";
    private List<String> status = List.of();
    private boolean imported;

    public PresetImportScreen(SingleBiomeChallengeScreen parent) {
        super(Component.literal("Import Single Biome Challenge Config"));
        this.parentScreen = parent;
        this.createWorldScreen = parent.getCreateWorldScreen();
    }

    @Override
    protected void init() {
        clearWidgets();
        files.clear();
        files.addAll(PresetStore.listShared());
        int centerX = this.width / 2;

        addRenderableWidget(new StringWidget(centerX - 150, 10, 300, 20, this.title, font));

        if (files.isEmpty()) {
            addRenderableWidget(new StringWidget(centerX - 150, 40, 300, 20,
                    Component.literal("§7No presets yet. Export one from a world's Edit menu."), font));
        } else {
            if (chosen == null || !files.contains(chosen)) chosen = files.getFirst();
            List<String> names = files.stream().map(p -> p.getFileName().toString()).toList();
            addRenderableWidget(CycleButton.builder(Component::literal, chosen.getFileName().toString())
                    .withValues(names)
                    .withTooltip(v -> Tooltip.create(Component.literal("Presets in config/singlebiomechallenge/presets, newest first")))
                    .create(centerX - 150, 40, 300, 20, Component.literal("Preset"), (_, value) -> {
                        for (Path p : files) if (p.getFileName().toString().equals(value)) chosen = p;
                    }));
        }

        EditBox path = new EditBox(font, centerX - 150, 66, 225, 20, Component.literal("Or the full path of a preset file"));
        path.setValue(typedPath);
        path.setMaxLength(512);
        path.setHint(Component.literal("Or the full path of a preset file"));
        path.setResponder(text -> typedPath = text);
        addRenderableWidget(path);

        addRenderableWidget(Button.builder(Component.literal("Browse..."), _ -> browse())
                .bounds(centerX + 80, 66, 70, 20)
                .tooltip(Tooltip.create(Component.literal("Open a file window to find a preset anywhere on your computer")))
                .build());

        addRenderableWidget(Button.builder(Component.literal("Import"), _ -> doImport())
                .bounds(centerX - 105, 92, 100, 20)
                .tooltip(Tooltip.create(Component.literal("Replaces the current Single Biome Challenge setup with the preset")))
                .build());
        addRenderableWidget(Button.builder(Component.literal(imported ? "Back" : "Cancel"), _ -> Minecraft.getInstance().setScreenAndShow(parentScreen))
                .bounds(centerX + 5, 92, 100, 20)
                .build());

        int y = 122;
        for (String line : status) {
            if (y > this.height - 20) break;
            addRenderableWidget(new StringWidget(centerX - 200, y, 400, 12, Component.literal(line), font));
            y += 12;
        }
    }

    private void browse() {
        Minecraft mc = Minecraft.getInstance();
        status = List.of("§7Choose a preset in the file window...");
        init();
        FileChooser.pickJson(PresetStore.presetsFolder(), mc::execute,
                picked -> {
                    if (picked == null) {
                        status = List.of("§7Nothing chosen.");
                        init();
                        return;
                    }
                    typedPath = picked.toString();
                    doImport();
                },
                problem -> {
                    status = List.of("§cCould not open a file window: " + problem);
                    init();
                });
    }

    private void doImport() {
        Path file = typedPath.isBlank() ? chosen : Path.of(typedPath.trim());
        if (file == null) {
            status = List.of("§cChoose a preset first.");
            init();
            return;
        }
        try {
            var settings = createWorldScreen.getUiState().getSettings();
            var biomes = settings.worldgenLoadContext().lookupOrThrow(Registries.BIOME);
            var structures = settings.worldgenLoadContext().lookupOrThrow(Registries.STRUCTURE);
            Set<String> dimensions = new HashSet<>();
            for (DimensionOption option : DimensionOption.getAll(createWorldScreen)) dimensions.add(option.id());

            PresetValidator.Result result = PresetValidator.validate(PresetStore.read(file),
                    id -> exists(biomes, Registries.BIOME, id),
                    id -> exists(structures, Registries.STRUCTURE, id),
                    dimensions::contains);

            ChallengePreset preset = result.preset();
            SingleBiomeAPI.pendingBiome = preset.biome();
            SingleBiomeAPI.pendingCrossDimension = preset.crossDimension();
            SingleBiomeAPI.pendingStartingDimension = preset.startingDimension();
            SingleBiomeAPI.pendingChallenges.clear();
            SingleBiomeAPI.pendingChallenges.addAll(preset.challenges());
            SingleBiomeAPI.pendingGoals.clear();
            SingleBiomeAPI.pendingGoals.addAll(preset.goals());

            List<String> lines = new ArrayList<>();
            lines.add("§aImported " + file.getFileName() + ": "
                    + (preset.biome().isEmpty() ? "no single biome" : "biome " + preset.biome()) + ", "
                    + preset.challenges().size() + " locked dimension(s), " + preset.goals().size() + " goal(s)");
            if (!result.problems().isEmpty()) {
                lines.add("§e" + result.problems().size() + " thing(s) did not fit this world and were skipped:");
                for (String problem : result.problems()) lines.add("§7- " + problem);
            }
            status = lines;
            imported = true;
        } catch (Exception e) {
            status = List.of("§cCould not read that preset: " + e.getMessage());
        }
        init();
    }

    private static <T> boolean exists(net.minecraft.core.HolderLookup.RegistryLookup<T> lookup, ResourceKey<? extends net.minecraft.core.Registry<T>> registry, String id) {
        Identifier identifier = Identifier.tryParse(id);
        return identifier != null && lookup.get(ResourceKey.create(registry, identifier)).isPresent();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
