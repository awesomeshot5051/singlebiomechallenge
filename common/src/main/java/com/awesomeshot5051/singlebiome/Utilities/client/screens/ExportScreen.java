package com.awesomeshot5051.singlebiome.Utilities.client.screens;

import com.awesomeshot5051.singlebiome.Main.*;
import com.awesomeshot5051.singlebiome.Utilities.preset.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.network.chat.*;
import net.minecraft.world.level.storage.*;

import java.nio.file.*;
import java.util.*;

/** Export submenu of the Edit World screen: where to save the preset, whether to include the world settings, or copy it as a code. */
public class ExportScreen extends Screen {

    private final Screen parent;
    private final LevelStorageSource.LevelStorageAccess access;

    private String folder = PresetStore.presetsFolder().toString();
    private boolean includeWorldSettings = false;
    private String status = "";
    private String codeText = "";

    public ExportScreen(Screen parent, LevelStorageSource.LevelStorageAccess access) {
        super(Component.literal("Export Single Biome Challenge Config"));
        this.parent = parent;
        this.access = access;
    }

    @Override
    protected void init() {
        clearWidgets();
        int centerX = this.width / 2;

        addRenderableWidget(new StringWidget(centerX - 150, 12, 300, 20, this.title, font));
        addRenderableWidget(new StringWidget(centerX - 150, 36, 300, 12, Component.literal("Save to folder:"), font));

        EditBox path = new EditBox(font, centerX - 150, 50, 225, 20, Component.literal("Folder"));
        path.setMaxLength(512);
        path.setValue(folder);
        path.setResponder(text -> folder = text);
        path.setTooltip(Tooltip.create(Component.literal("Type or paste the folder to save the preset in")));
        addRenderableWidget(path);

        addRenderableWidget(Button.builder(Component.literal("Browse..."), _ -> browse())
                .bounds(centerX + 80, 50, 70, 20)
                .tooltip(Tooltip.create(Component.literal("Choose the folder with your system's folder window")))
                .build());

        addRenderableWidget(CycleButton.booleanBuilder(Component.literal("Included"), Component.literal("Not included"), includeWorldSettings)
                .withTooltip(v -> Tooltip.create(Component.literal("Also store the world's seed, game mode, difficulty, cheats, structures and bonus chest, so importing sets them too")))
                .create(centerX - 150, 78, 300, 20, Component.literal("World settings"), (_, value) -> includeWorldSettings = value));

        addRenderableWidget(Button.builder(Component.literal("Export File"), _ -> exportFile())
                .bounds(centerX - 150, 104, 145, 20)
                .tooltip(Tooltip.create(Component.literal("Save the preset as a .json file in that folder")))
                .build());
        addRenderableWidget(Button.builder(Component.literal("Create Export Code"), _ -> exportCode())
                .bounds(centerX + 5, 104, 145, 20)
                .tooltip(Tooltip.create(Component.literal("Make a short text code you can paste anywhere, then use Import Code on the Create World screen")))
                .build());

        if (!codeText.isEmpty()) {
            EditBox code = new EditBox(font, centerX - 150, 132, 300, 20, Component.literal("Export code"));
            code.setMaxLength(100_000);
            code.setValue(codeText);
            code.setEditable(false);
            addRenderableWidget(code);
            addRenderableWidget(Button.builder(Component.literal("Copy Code"), _ -> {
                        Minecraft.getInstance().keyboardHandler.setClipboard(codeText);
                        status = "§aCode copied to the clipboard";
                        init();
                    })
                    .bounds(centerX - 50, 156, 100, 20)
                    .build());
        }

        if (!status.isEmpty()) {
            addRenderableWidget(new StringWidget(centerX - 200, 184, 400, 12, Component.literal(status), font));
        }

        addRenderableWidget(Button.builder(Component.literal("Back"), _ -> onClose())
                .bounds(centerX - 50, this.height - 30, 100, 20)
                .build());
    }

    private ChallengePreset read() throws Exception {
        Optional<ChallengePreset> preset = WorldPresetReader.read(access);
        if (preset.isEmpty()) throw new IllegalStateException("This world has no challenge data");
        ChallengePreset result = preset.get();
        return includeWorldSettings ? result.withWorld(WorldSettingsReader.read(access)) : result;
    }

    private void browse() {
        Path start = folder.isBlank() ? PresetStore.presetsFolder() : Path.of(folder.trim());
        status = "§7Choose a folder in the window...";
        init();
        FileChooser.pickFolder(start, Minecraft.getInstance()::execute,
                picked -> {
                    if (picked != null) folder = picked.toString();
                    status = picked == null ? "§7Nothing chosen." : "";
                    init();
                },
                problem -> {
                    status = "§cCould not open a folder window: " + problem;
                    init();
                });
    }

    private void exportFile() {
        try {
            ChallengePreset preset = read();
            Path target = folder.isBlank() ? PresetStore.presetsFolder() : Path.of(folder.trim());
            Files.createDirectories(target);
            Path file = target.resolve(PresetStore.safeName(access.getLevelId()) + ".json");
            Files.writeString(file, preset.toJsonString());
            PresetStore.writeIntoWorld(preset, access.getLevelPath(LevelResource.ROOT));
            status = "§aSaved " + file;
        } catch (Exception e) {
            SingleBiomeChallenge.LOGGER.error("Could not export the challenge config", e);
            status = "§c" + (e.getMessage() == null ? "Export failed (see log)" : e.getMessage());
        }
        init();
    }

    private void exportCode() {
        try {
            codeText = ExportCode.encode(read());
            Minecraft.getInstance().keyboardHandler.setClipboard(codeText);
            status = "§aCode created (" + codeText.length() + " characters) and copied to the clipboard";
        } catch (Exception e) {
            SingleBiomeChallenge.LOGGER.error("Could not create the export code", e);
            status = "§c" + (e.getMessage() == null ? "Export failed (see log)" : e.getMessage());
        }
        init();
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreenAndShow(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
