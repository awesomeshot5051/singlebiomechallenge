package com.awesomeshot5051.singlebiome.Utilities.client.screens;

import com.awesomeshot5051.singlebiome.Utilities.client.*;
import com.awesomeshot5051.singlebiome.Utilities.client.api.*;
import com.awesomeshot5051.singlebiome.Utilities.data.datapack.*;
import com.awesomeshot5051.singlebiome.Utilities.preset.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Dimensions.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.worldselection.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.*;
import net.minecraft.world.*;

import java.nio.file.*;
import java.util.*;

/**
 * Imports a custom challenge from a preset file or an export code: sets the biome, toggles, spawn dimension, locked dimensions,
 * requirements and goals in one go (and the world settings too, if the preset has them).
 */
public class PresetImportScreen extends Screen {

    private final CreateWorldScreen createWorldScreen;
    private final List<Path> files = new ArrayList<>();

    private Path chosen;
    private String typedPath = "";
    private String code = "";
    private List<String> status = List.of();
    private boolean imported;

    public PresetImportScreen(CreateWorldScreen createWorldScreen) {
        super(Component.literal("Import Custom Challenge"));
        this.createWorldScreen = createWorldScreen;
    }

    @Override
    protected void init() {
        clearWidgets();
        files.clear();
        files.addAll(PresetStore.listShared());
        int centerX = this.width / 2;

        addRenderableWidget(new StringWidget(centerX - 150, 10, 300, 20, this.title, font));

        // ── From a file ──
        if (files.isEmpty()) {
            addRenderableWidget(new StringWidget(centerX - 150, 36, 300, 20,
                    Component.literal("§7No presets yet. Export one from a world's Edit menu."), font));
        } else {
            if (chosen == null || !files.contains(chosen)) chosen = files.getFirst();
            List<String> names = files.stream().map(p -> p.getFileName().toString()).toList();
            addRenderableWidget(CycleButton.builder(Component::literal, chosen.getFileName().toString())
                    .withValues(names)
                    .withTooltip(v -> Tooltip.create(Component.literal("Presets in config/singlebiomechallenge/presets, newest first")))
                    .create(centerX - 150, 36, 300, 20, Component.literal("Preset"), (_, value) -> {
                        for (Path p : files) if (p.getFileName().toString().equals(value)) chosen = p;
                    }));
        }

        EditBox path = new EditBox(font, centerX - 150, 60, 225, 20, Component.literal("Or the full path of a preset file"));
        path.setValue(typedPath);
        path.setMaxLength(512);
        path.setHint(Component.literal("Or the full path of a preset file"));
        path.setResponder(text -> typedPath = text);
        addRenderableWidget(path);

        addRenderableWidget(Button.builder(Component.literal("Browse..."), _ -> browse())
                .bounds(centerX + 80, 60, 70, 20)
                .tooltip(Tooltip.create(Component.literal("Open a file window to find a preset anywhere on your computer")))
                .build());

        addRenderableWidget(Button.builder(Component.literal("Import File"), _ -> importFile())
                .bounds(centerX - 150, 84, 300, 20)
                .tooltip(Tooltip.create(Component.literal("Replaces the current Single Biome Challenge setup with the preset")))
                .build());

        // ── From an export code ──
        EditBox codeBox = new EditBox(font, centerX - 150, 116, 225, 20, Component.literal("Export code"));
        codeBox.setMaxLength(100_000);
        codeBox.setValue(code);
        codeBox.setHint(Component.literal("Or paste an export code (SBC1-...)"));
        codeBox.setResponder(text -> code = text);
        addRenderableWidget(codeBox);

        addRenderableWidget(Button.builder(Component.literal("Import Code"), _ -> importCode())
                .bounds(centerX + 80, 116, 70, 20)
                .tooltip(Tooltip.create(Component.literal("Import the pasted export code")))
                .build());

        addRenderableWidget(Button.builder(Component.literal(imported ? "Done" : "Cancel"), _ -> leave())
                .bounds(centerX - 50, 144, 100, 20)
                .build());

        int y = 172;
        for (String line : status) {
            if (y > this.height - 14) break;
            addRenderableWidget(new StringWidget(centerX - 200, y, 400, 12, Component.literal(line), font));
            y += 12;
        }
    }

    /** Back to Create World; after an import the world data is reloaded so the chosen biome is really used. */
    private void leave() {
        if (!imported) {
            Minecraft.getInstance().setScreenAndShow(createWorldScreen);
            return;
        }
        var settings = createWorldScreen.getUiState().getSettings();
        DataPackWriter.updateVirtualPackState(settings.worldgenLoadContext(), settings.datapackDimensions());
        WorldgenRefresher.reload(createWorldScreen);
    }

    @Override
    public void onClose() {
        leave();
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
                    importFile();
                },
                problem -> {
                    status = List.of("§cCould not open a file window: " + problem);
                    init();
                });
    }

    private void importFile() {
        Path file = typedPath.isBlank() ? chosen : Path.of(typedPath.trim());
        if (file == null) {
            status = List.of("§cChoose a preset first.");
            init();
            return;
        }
        try {
            apply(PresetStore.read(file), file.getFileName().toString());
        } catch (Exception e) {
            status = List.of("§cCould not read that preset: " + e.getMessage());
            init();
        }
    }

    private void importCode() {
        try {
            apply(ExportCode.decode(code), "the export code");
        } catch (Exception e) {
            status = List.of("§c" + e.getMessage());
            init();
        }
    }

    private void apply(ChallengePreset loaded, String source) {
        var settings = createWorldScreen.getUiState().getSettings();
        var biomes = settings.worldgenLoadContext().lookupOrThrow(Registries.BIOME);
        var structures = settings.worldgenLoadContext().lookupOrThrow(Registries.STRUCTURE);
        Set<String> dimensions = new HashSet<>();
        for (DimensionOption option : DimensionOption.getAll(createWorldScreen)) dimensions.add(option.id());

        PresetValidator.Result result = PresetValidator.validate(loaded,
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

        boolean worldSettings = preset.world() != null;
        if (worldSettings) applyWorldSettings(preset.world());

        List<String> lines = new ArrayList<>();
        lines.add("§aImported " + source + ": "
                + (preset.biome().isEmpty() ? "no single biome" : "biome " + preset.biome()) + ", "
                + preset.challenges().size() + " locked dimension(s), " + preset.goals().size() + " goal(s)"
                + (worldSettings ? ", world settings" : ""));
        if (!result.problems().isEmpty()) {
            lines.add("§e" + result.problems().size() + " thing(s) did not fit this world and were skipped:");
            for (String problem : result.problems()) lines.add("§7- " + problem);
        }
        status = lines;
        imported = true;
        init();
    }

    /** Sets the vanilla options on the Create World screen, exactly as if they had been typed in. */
    private void applyWorldSettings(ChallengePreset.WorldSettings world) {
        var state = createWorldScreen.getUiState();
        state.setSeed(world.seed());
        state.setGameMode(WorldCreationUiState.SelectedGameMode.valueOf(world.gameMode()));
        state.setDifficulty(Difficulty.valueOf(world.difficulty()));
        state.setAllowCommands(world.allowCommands());
        state.setGenerateStructures(world.generateStructures());
        state.setBonusChest(world.bonusChest());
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
