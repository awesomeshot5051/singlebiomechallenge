package com.awesomeshot5051.singlebiome.Utilities.client.screens;

import com.awesomeshot5051.singlebiome.Utilities.client.api.*;
import com.awesomeshot5051.singlebiome.Utilities.randomizer.*;
import com.awesomeshot5051.singlebiome.Utilities.data.*;
import com.awesomeshot5051.singlebiome.Utilities.data.datapack.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Biomes.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.components.events.*;
import net.minecraft.client.gui.narration.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.worldselection.*;
import net.minecraft.network.chat.*;
import org.jspecify.annotations.*;

import java.util.*;
import java.util.stream.*;

import static com.awesomeshot5051.singlebiome.Utilities.server.Biomes.BiomeOption.*;
import static com.awesomeshot5051.singlebiome.Utilities.strings.PrettifyString.*;

public class SingleBiomeChallengeScreen extends Screen {

    private final CreateWorldScreen parentScreen;
    private ChallengeSelectionList challengeList;

    // Persistent UI state for the Biome Search
    private String searchQuery = "";
    private String selectedResult = "";
    private CycleButton<String> biomeSelector;
    private List<BiomeOption> allBiomes;
    private int selectorY = 0;

    public SingleBiomeChallengeScreen(CreateWorldScreen parent) {
        super(Component.literal("Single Biome Challenge Settings"));
        this.parentScreen = parent;
    }

    @Override
    protected void init() {
        clearWidgets();
        this.challengeList = null; // Prevent "ghost" lists from rendering over each other

        int centerX = width / 2;
        this.allBiomes = getAllBiomeOptions(parentScreen);

        // === TITLE ===
        addRenderableWidget(new StringWidget(
                centerX - 160, 10, 320, 20,
                Component.literal("Single Biome Challenge"), font));

        // === CURRENT BIOME LABEL ===
        String currentBiomeName = SingleBiomeAPI.pendingBiome.isEmpty() ? "None (Disabled)" : prettifyName(SingleBiomeAPI.pendingBiome);
        addRenderableWidget(new StringWidget(
                centerX - 150, 25, 220, 20,
                Component.literal("Target Biome: " + currentBiomeName), font));

        addRenderableWidget(Button.builder(Component.literal("Randomize All"), _ -> randomizeAll())
                .bounds(centerX + 75, 23, 75, 18)
                .tooltip(Tooltip.create(Component.literal("Randomize everything: target biome, cross-dimension toggle, spawn dimension, locked dimensions and their requirements")))
                .build());

        // === SEARCH BOX ===
        EditBox searchBox = new EditBox(font, centerX - 150, 45, 300, 20, Component.literal("Search Biomes..."));
        searchBox.setValue(searchQuery);
        searchBox.setResponder(text -> {
            searchQuery = text;
            selectedResult = "";
            refreshResults();
        });
        searchBox.setTooltip(Tooltip.create(Component.literal("Filter for a specific biome to lock generation to")));
        addRenderableWidget(searchBox);

        // === FILTERED SELECTOR & APPLY BUTTONS ===
        selectorY = 70;
        refreshResults(); // Builds the CycleButton at y = 70

        addRenderableWidget(Button.builder(Component.literal("Set"), btn -> {
                    if (biomeSelector != null) {
                        String val = biomeSelector.getValue();
                        if (!val.equals("No matches found")) {
                            for (BiomeOption opt : allBiomes) {
                                if (opt.displayName().equals(val)) {
                                    SingleBiomeAPI.pendingBiome = opt.id();
                                    rebuildScreen();
                                    return;
                                }
                            }
                        }
                    }
                }).bounds(centerX + 45, 70, 50, 20)
                .tooltip(Tooltip.create(Component.literal("Set the currently selected biome as the Single Biome to generate throughout the world")))
                .build());

        addRenderableWidget(Button.builder(Component.literal("Clear"), _ -> {
                    SingleBiomeAPI.pendingBiome = "";
                    rebuildScreen();
                }).bounds(centerX + 100, 70, 50, 20)
                .tooltip(Tooltip.create(Component.literal("Clear the current Single Biome restriction")))
                .build());

        // === CROSS-DIMENSION TOGGLE ===
        CycleButton<Boolean> crossDimensionToggle = CycleButton.booleanBuilder(
                        Component.literal("ON"), Component.literal("OFF"), SingleBiomeAPI.pendingCrossDimension
                )
                // Use \n for a new line and §c for Red Text
                .withTooltip(val -> Tooltip.create(Component.literal("Force the single biome listed above to be generated across both the Nether and the Overworld\n§cWARNING: THIS IS NOT PERFECT, AND MAY BREAK STRUCTURE GENERATION")))
                .create(centerX - 150, 95, 300, 20, Component.literal("Apply Biome to All Dimensions"),
                        (_, val) -> SingleBiomeAPI.pendingCrossDimension = val);
        addRenderableWidget(crossDimensionToggle);

        // === ADD CHALLENGE + GOALS ===
        Button addChallengeBtn = Button.builder(Component.literal("Add Challenge"),
                        _ -> Minecraft.getInstance().setScreenAndShow(new AddChallengeScreen(this)))
                .bounds(centerX - 150, 120, 148, 20)
                .tooltip(Tooltip.create(Component.literal("Add an extra challenge of having to fulfill specified requirements to access other dimensions")))
                .build();
        addRenderableWidget(addChallengeBtn);

        addRenderableWidget(Button.builder(Component.literal("Challenge Goals (" + SingleBiomeAPI.pendingGoals.size() + ")"),
                        _ -> Minecraft.getInstance().setScreenAndShow(new GoalScreen(this)))
                .bounds(centerX + 2, 120, 148, 20)
                .tooltip(Tooltip.create(Component.literal("Optional: set what the player has to achieve to win (defeat the dragon, obtain an item, ...)")))
                .build());


        // === CHALLENGE LIST ===
        int listY = 150; // Shifted down to accommodate the new toggle
        if (SingleBiomeAPI.pendingChallenges.isEmpty()) {
            addRenderableWidget(new StringWidget(centerX - 100, listY, 200, 20,
                    Component.literal("No challenges added yet"), font));
        } else {
            int listHeight = height - listY - 40; // 40 pixels padding for the done button
            if (listHeight > 0) {
                this.challengeList = new ChallengeSelectionList(Minecraft.getInstance(), 300, listHeight, listY, 28);
                this.challengeList.setX(centerX - 150);
                for (int i = 0; i < SingleBiomeAPI.pendingChallenges.size(); i++) {
                    this.challengeList.addEntry(new ChallengeSelectionEntry(this.challengeList, SingleBiomeAPI.pendingChallenges.get(i), i));
                }
                this.addWidget(this.challengeList);
            }
        }

        // === IMPORT BUTTON (left of Done) ===
        addRenderableWidget(Button.builder(Component.literal("Import"),
                        _ -> Minecraft.getInstance().setScreenAndShow(new PresetImportScreen(this)))
                .bounds(centerX - 105, height - 30, 100, 20)
                .tooltip(Tooltip.create(Component.literal("Import a Single Biome Challenge config exported from another world")))
                .build());

        // === DONE BUTTON ===
        addRenderableWidget(Button.builder(Component.literal("Done"),
                        btn -> {
                            var settings = parentScreen.getUiState().getSettings();
                            DataPackWriter.updateVirtualPackState(settings.worldgenLoadContext(), settings.datapackDimensions());
                            // Reload world creation data so the chosen biome is really used (returns to the Create World screen).
                            com.awesomeshot5051.singlebiome.Utilities.client.WorldgenRefresher.reload(parentScreen);
                        })
                .bounds(centerX + 5, height - 30, 100, 20)
                .tooltip(Tooltip.create(Component.literal("Save Challenge Settings and return to World Creation")))
                .build());

    }

    // ── Result Selector Logic ──────────────────────────────────────────────

    private void refreshResults() {
        if (biomeSelector != null) {
            removeWidget(biomeSelector);
            biomeSelector = null;
        }

        String query = searchQuery.trim().toLowerCase();

        List<String> filtered = allBiomes.stream()
                .map(BiomeOption::displayName)
                .filter(n -> n.toLowerCase().contains(query))
                .sorted()
                .collect(Collectors.toList());

        List<String> options = filtered.isEmpty() ? List.of("No matches found") : filtered;

        String initial = (!selectedResult.isEmpty() && options.contains(selectedResult))
                ? selectedResult
                : options.getFirst();

        biomeSelector = CycleButton.builder(Component::literal, initial)
                .withValues(options)
                // Add the tooltip directly to the builder so it persists when the button is recreated
                .withTooltip(val -> Tooltip.create(Component.literal("Select a biome from the filtered results")))
                .create(this.width / 2 - 150, selectorY, 190, 20,
                        Component.literal("Results"),
                        (btn, val) -> selectedResult = val);
        addRenderableWidget(biomeSelector);
    }

    private void randomizeAll() {
        List<String> biomeIds = allBiomes.stream().map(BiomeOption::id).toList();
        RandomizerContext.randomizeAll(parentScreen, biomeIds, RandomizerContext.newRandom());
        selectedResult = "";
        rebuildScreen();
    }

    private void rebuildScreen() {
        if (biomeSelector != null) {
            selectedResult = biomeSelector.getValue();
        }
        init();
    }

    // ── Boilerplate ────────────────────────────────────────────────────────

    @Override
    public void extractRenderState(@NonNull GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        if (this.challengeList != null) {
            this.challengeList.extractRenderState(graphics);
        }
    }

    public CreateWorldScreen getCreateWorldScreen() {
        return parentScreen;
    }

    // ── Inner Classes for Scrollable List (26.1 Container Paradigm) ────────

    class ChallengeSelectionList extends ContainerObjectSelectionList<ChallengeSelectionEntry> {
        public ChallengeSelectionList(Minecraft mc, int width, int height, int y, int itemHeight) {
            super(mc, width, height, y, itemHeight);
        }

        @Override
        public int addEntry(@NonNull ChallengeSelectionEntry entry) {
            return super.addEntry(entry);
        }

        @Override
        protected int scrollBarX() {
            return this.getX() + this.width - 6;
        }

        @Override
        public int getRowWidth() {
            return this.width - 20;
        }
    }

    class ChallengeSelectionEntry extends ContainerObjectSelectionList.Entry<ChallengeSelectionEntry> {
        private final DimensionChallenge challenge;
        private final int index;
        private final ChallengeSelectionList list;
        private final Button editBtn;
        private final Button deleteBtn;

        public ChallengeSelectionEntry(ChallengeSelectionList list, DimensionChallenge challenge, int index) {
            this.list = list;
            this.challenge = challenge;
            this.index = index;

            this.editBtn = Button.builder(Component.literal("✏"),
                            _ -> Minecraft.getInstance().setScreenAndShow(new AddChallengeScreen(SingleBiomeChallengeScreen.this, this.index)))
                    .bounds(0, 0, 20, 20)
                    .tooltip(Tooltip.create(Component.literal("Edit challenge")))
                    .build();

            this.deleteBtn = Button.builder(Component.literal("✕"),
                            _ -> {
                                SingleBiomeAPI.pendingChallenges.remove(this.index);
                                Minecraft.getInstance().setScreenAndShow(new SingleBiomeChallengeScreen(parentScreen));
                            })
                    .bounds(0, 0, 20, 20)
                    .tooltip(Tooltip.create(Component.literal("Delete challenge")))
                    .build();
        }

        @Override
        public void extractContent(GuiGraphicsExtractor extractor, boolean hovered) {
            extractor.text(Minecraft.getInstance().font, Component.literal("→ " + prettifyName(challenge.dimensionId())), this.getX() + 5, this.getY() + 10, 0xFFFFFFFF);

            this.editBtn.setVisible(true);
            this.editBtn.setX(this.getX() + this.list.getRowWidth() - 50);
            this.editBtn.setY(this.getY() + 4);
            this.editBtn.extractRenderState(extractor);

            this.deleteBtn.setVisible(true);
            this.deleteBtn.setX(this.getX() + this.list.getRowWidth() - 25);
            this.deleteBtn.setY(this.getY() + 4);
            this.deleteBtn.extractRenderState(extractor);
        }

        @Override
        public @NonNull List<? extends GuiEventListener> children() {
            return List.of(this.editBtn, this.deleteBtn);
        }

        @Override
        public @NonNull List<? extends NarratableEntry> narratables() {
            return List.of(new NarratableEntry() {
                public @NonNull NarrationPriority narrationPriority(@NonNull NarrationTrigger trigger) {
                    return NarrationPriority.HOVERED;
                }

                public void updateNarration(@NonNull NarrationElementOutput output) {
                    output.add(NarratedElementType.TITLE, prettifyName(challenge.dimensionId()));
                }
            }, this.editBtn, this.deleteBtn);
        }
    }
}