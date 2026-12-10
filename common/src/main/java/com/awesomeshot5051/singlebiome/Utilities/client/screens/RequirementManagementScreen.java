package com.awesomeshot5051.singlebiome.Utilities.client.screens;

import com.awesomeshot5051.singlebiome.Utilities.client.api.*;
import com.awesomeshot5051.singlebiome.Utilities.randomizer.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Biomes.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Blocks.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Dimensions.*;
import com.awesomeshot5051.singlebiome.Utilities.server.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Items.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Mobs.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Structures.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.components.events.*;
import net.minecraft.client.gui.narration.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.*;
import org.jspecify.annotations.*;

import java.util.*;
import java.util.stream.*;

import static com.awesomeshot5051.singlebiome.Utilities.server.ChallengeOption.*;
import static com.awesomeshot5051.singlebiome.Utilities.strings.PrettifyString.*;

public class RequirementManagementScreen extends Screen {

    private final AddChallengeScreen parentScreen;
    private final List<String> currentRequirements;

    // Persistent UI state
    private String searchQuery = "";
    private String currentTab = "Biomes";
    private String selectedResult = "";

    private EditBox searchBox;
    private CycleButton<String> resultSelector;
    private CycleButton<String> tabButton;
    private RequirementSelectionList requirementList;

    public RequirementManagementScreen(AddChallengeScreen parent) {
        super(Component.literal("Add Requirements"));
        this.parentScreen = parent;
        this.currentRequirements = new ArrayList<>(parent.getCurrentRequirements());
    }

    private RequirementManagementScreen(AddChallengeScreen parent,
                                        List<String> requirements,
                                        String tab,
                                        String query,
                                        String selected) {
        super(Component.literal("Add Requirements"));
        this.parentScreen = parent;
        this.currentRequirements = new ArrayList<>(requirements);
        this.currentTab = tab;
        this.searchQuery = query;
        this.selectedResult = selected;
    }

    @Override
    protected void init() {
        this.requirementList = null;

        int centerX = this.width / 2;

        addRenderableWidget(new StringWidget(centerX - 150, 10, 300, 20,
                Component.literal("Add Requirements"), font));

        // ── EDGE CASE 1: Hide Biomes Tab if Single Biome is Active ────────
        boolean isSingleBiome = SingleBiomeAPI.pendingBiome != null && !SingleBiomeAPI.pendingBiome.isEmpty();
        List<String> tabs = new ArrayList<>(List.of("Structures", "Items", "Blocks", "Mobs"));

        if (!isSingleBiome) {
            tabs.add(0, "Biomes"); // Put Biomes back at the front if normal generation
        } else if (currentTab.equals("Biomes")) {
            currentTab = "Structures"; // Fallback if they were on Biomes when it was disabled
        }

        tabButton = CycleButton.builder(Component::literal, currentTab)
                .withValues(tabs)
                .withTooltip(tab -> Tooltip.create(Component.literal("Choose what category of requirement to add")))
                .create(centerX - 150, 30, 300, 20, Component.literal("Category"),
                        (btn, tab) -> {
                            currentTab = tab;
                            selectedResult = "";
                            refreshResults();
                        });
        addRenderableWidget(tabButton);

        searchBox = new EditBox(font, centerX - 150, 55, 300, 20,
                Component.literal("Type to search..."));
        searchBox.setValue(searchQuery);
        searchBox.setTooltip(Tooltip.create(Component.literal("Type here to filter the list of available requirements")));
        searchBox.setResponder(text -> {
            searchQuery = text;
            selectedResult = "";
            refreshResults();
        });
        addRenderableWidget(searchBox);

        refreshResults();

        Button addBtn = Button.builder(Component.literal("Add Selected"),
                        _ -> addSelected())
                .bounds(centerX + 5, 80, 70, 20)
                .tooltip(Tooltip.create(Component.literal("Add the currently selected item to your requirements list")))
                .build();
        addRenderableWidget(addBtn);

        Button randomBtn = Button.builder(Component.literal("Randomize"),
                        _ -> randomizeCurrentCategory())
                .bounds(centerX + 80, 80, 70, 20)
                .tooltip(Tooltip.create(Component.literal("Add a random requirement from the current category.\nItems, blocks and mobs also get a random amount, kept realistic for how hard they are to get.")))
                .build();
        addRenderableWidget(randomBtn);

        int listStartY = 130;
        addRenderableWidget(new StringWidget(centerX - 150, 108, 300, 20,
                Component.literal("Current Requirements:"), font));

        if (currentRequirements.isEmpty()) {
            addRenderableWidget(new StringWidget(centerX - 100, listStartY, 200, 20,
                    Component.literal("No requirements added yet"), font));
        } else {
            // Increased padding to 55 to make room for the warning text and done button
            int listHeight = this.height - listStartY - 55;
            if (listHeight > 0) {
                this.requirementList = new RequirementSelectionList(Minecraft.getInstance(), 300, listHeight, listStartY, 24);
                this.requirementList.setX(centerX - 150);
                for (String req : currentRequirements) {
                    this.requirementList.addEntry(new RequirementSelectionEntry(this.requirementList, req));
                }
                this.addWidget(this.requirementList);
            }
        }

        // ── Warning Label ──────────────────────────────────────────────────
        addRenderableWidget(new StringWidget(centerX - 200, this.height - 50, 400, 20,
                Component.literal("§cWARNING: Ensure your requirements are obtainable in your target biome!"), font));

        // ── Done Button ────────────────────────────────────────────────────
        Button doneBtn = Button.builder(Component.literal("Done"),
                        btn -> {
                            parentScreen.setCurrentRequirements(currentRequirements);
                            Minecraft.getInstance().setScreenAndShow(parentScreen);
                        })
                .bounds(centerX - 50, this.height - 30, 100, 20)
                .tooltip(Tooltip.create(Component.literal("Save requirements and return to the Challenge Settings")))
                .build();
        addRenderableWidget(doneBtn);
    }

    private void refreshResults() {
        if (resultSelector != null) {
            removeWidget(resultSelector);
            resultSelector = null;
        }

        List<String> options = buildOptions();

        String initial = (!selectedResult.isEmpty() && options.contains(selectedResult))
                ? selectedResult
                : options.getFirst();

        resultSelector = CycleButton.builder(Component::literal, initial)
                .withValues(options)
                .withTooltip(val -> Tooltip.create(Component.literal("Select the specific requirement from the filtered results")))
                .create(this.width / 2 - 150, 80, 150, 20,
                        Component.literal("Results"),
                        (_, val) -> selectedResult = val);
        addRenderableWidget(resultSelector);
    }

    private List<String> buildOptions() {
        String query = searchQuery.trim().toLowerCase();

        List<? extends ChallengeOption> raw = getOptionsForCurrentTab();

        List<String> filtered = raw.stream()
                .map(ChallengeOption::displayName)
                .filter(name -> query.isEmpty() || name.toLowerCase().contains(query))
                .collect(Collectors.toList());

        if (filtered.isEmpty()) {
            return List.of("No matches found");
        }
        return filtered;
    }

    private List<? extends ChallengeOption> getOptionsForCurrentTab() {
        switch (currentTab) {
            case "Biomes":
                List<BiomeOption> allBiomes = getDynamicRegistryOptions(parentScreen.getCreateWorldScreen(), Registries.BIOME, BiomeOption::new);
                String targetDim = parentScreen.getDimensionId(); // Fetched from parent
                var screen = parentScreen.getCreateWorldScreen();
                var biomeLookup = screen.getUiState().getSettings().worldgenLoadContext().lookupOrThrow(Registries.BIOME);
                StructureRules.Kind dimensionKind = DimensionOption.kindOf(screen, targetDim);

                // ── EDGE CASE 2: Prevent Progression Paradoxes ────────
                // Hide the biomes that belong to the dimension being locked (decided by biome tags, not by name).
                return allBiomes.stream().filter(opt -> {
                    var holder = biomeLookup.get(net.minecraft.resources.ResourceKey.create(Registries.BIOME, net.minecraft.resources.Identifier.parse(opt.id())));
                    if (holder.isEmpty()) return true;
                    return StructureRules.homeOf(holder.get()) != dimensionKind;
                }).collect(Collectors.toList());

            case "Structures":
                return getDynamicRegistryOptions(parentScreen.getCreateWorldScreen(), Registries.STRUCTURE, StructureOption::new);
            case "Items":
                return getStaticRegistryOptions(BuiltInRegistries.ITEM, ItemOption::new);
            case "Blocks":
                return getStaticRegistryOptions(BuiltInRegistries.BLOCK, BlockOption::new);
            case "Mobs":
                return getStaticRegistryOptions(BuiltInRegistries.ENTITY_TYPE, MobOption::new);
            default:
                return new ArrayList<>();
        }
    }

    private void addSelected() {
        if (resultSelector == null) return;
        String displayValue = resultSelector.getValue();
        if (displayValue.equals("No matches found") || displayValue.isBlank()) return;
        String rawId = null;
        for (ChallengeOption option : getOptionsForCurrentTab()) {
            if (option.displayName().equals(displayValue)) {
                rawId = option.id();
                break;
            }
        }

        if (rawId != null) {
            if (currentTab.equals("Items") || currentTab.equals("Blocks") || currentTab.equals("Mobs")) {
                Minecraft.getInstance().setScreenAndShow(new QuantityPromptScreen(this, rawId, encodedReq -> {
                    if (!currentRequirements.contains(encodedReq)) {
                        currentRequirements.add(encodedReq);
                        selectedResult = displayValue;
                    }
                }));
            } else {
                if (!currentRequirements.contains(rawId)) {
                    currentRequirements.add(rawId);
                    selectedResult = displayValue;
                    rebuildScreen();
                }
            }
        }
    }

    private void randomizeCurrentCategory() {
        RequirementRoller.Category category = switch (currentTab) {
            case "Biomes" -> RequirementRoller.Category.BIOME;
            case "Structures" -> RequirementRoller.Category.STRUCTURE;
            case "Items" -> RequirementRoller.Category.ITEM;
            case "Blocks" -> RequirementRoller.Category.BLOCK;
            case "Mobs" -> RequirementRoller.Category.MOB;
            default -> null;
        };
        if (category == null) return;

        var roller = RandomizerContext.rollerFor(parentScreen.getCreateWorldScreen(), parentScreen.getDimensionId(),
                parentScreen.getEditingIndex(), RandomizerContext.newRandom());
        for (int attempt = 0; attempt < 12; attempt++) {
            String pick = roller.rollOne(category);
            if (pick == null) return;
            String id = pick.contains("#") ? pick.substring(0, pick.indexOf('#')) : pick;
            boolean alreadyRequired = currentRequirements.stream().anyMatch(r -> (r.contains("#") ? r.substring(0, r.indexOf('#')) : r).equals(id));
            if (!alreadyRequired) {
                currentRequirements.add(pick);
                rebuildScreen();
                return;
            }
        }
    }

    private void removeRequirement(String requirement) {
        currentRequirements.remove(requirement);
        rebuildScreen();
    }

    private void rebuildScreen() {
        if (resultSelector != null) {
            selectedResult = resultSelector.getValue();
        }
        clearWidgets();
        init();
    }

    @Override
    public void extractRenderState(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        if (this.requirementList != null) {
            this.requirementList.extractRenderState(graphics, mouseX, mouseY, partialTick);
        }
    }

    public List<String> getCurrentRequirements() {
        return currentRequirements;
    }

    public void setCurrentRequirements(List<String> requirements) {
        currentRequirements.clear();
        currentRequirements.addAll(requirements);
    }

    // ── Inner Classes for Scrollable List ──────────────────────────────────

    class RequirementSelectionList extends ContainerObjectSelectionList<RequirementSelectionEntry> {
        public RequirementSelectionList(Minecraft mc, int width, int height, int y, int itemHeight) {
            super(mc, width, height, y, itemHeight);
        }

        @Override
        public int addEntry(RequirementSelectionEntry entry) {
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

    class RequirementSelectionEntry extends ContainerObjectSelectionList.Entry<RequirementSelectionEntry> {
        private final String rawRequirement;
        private final String displayRequirement;
        private final RequirementSelectionList list;
        private final Button deleteBtn;

        public RequirementSelectionEntry(RequirementSelectionList list, String requirement) {
            this.list = list;
            this.rawRequirement = requirement;
            this.displayRequirement = formatRequirementDisplay(requirement);

            this.deleteBtn = Button.builder(Component.literal("✕"),
                            _ -> removeRequirement(this.rawRequirement))
                    .bounds(0, 0, 20, 20)
                    .tooltip(Tooltip.create(Component.literal("Remove this requirement")))
                    .build();
        }

        private String formatRequirementDisplay(String raw) {
            if (raw.contains("#")) {
                String[] parts = raw.split("#");
                return parts[1] + "x " + prettifyName(parts[0]);
            }
            return prettifyName(raw);
        }

        @Override
        public void extractContent(GuiGraphicsExtractor extractor, int mouseX, int mouseY, boolean hovered, float partialTick) {
            extractor.text(Minecraft.getInstance().font, Component.literal("• " + displayRequirement), this.getX() + 5, this.getY() + 6, 0xFFFFFFFF);

            this.deleteBtn.visible = true;
            this.deleteBtn.setX(this.getX() + this.list.getRowWidth() - 25);
            this.deleteBtn.setY(this.getY() + 2);
            this.deleteBtn.extractRenderState(extractor, mouseX, mouseY, partialTick);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of(this.deleteBtn);
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of(new NarratableEntry() {
                public NarrationPriority narrationPriority() {
                    return NarrationPriority.HOVERED;
                }

                public void updateNarration(NarrationElementOutput output) {
                    output.add(NarratedElementType.TITLE, RequirementSelectionEntry.this.displayRequirement);
                }
            }, this.deleteBtn);
        }
    }
}