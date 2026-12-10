package com.awesomeshot5051.singlebiome.Utilities.client.screens;

import com.awesomeshot5051.singlebiome.Utilities.client.api.*;
import com.awesomeshot5051.singlebiome.Utilities.randomizer.*;
import com.awesomeshot5051.singlebiome.Utilities.data.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Dimensions.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.worldselection.*;
import net.minecraft.network.chat.*;
import org.jspecify.annotations.*;

import java.util.*;

import static com.awesomeshot5051.singlebiome.Utilities.strings.PrettifyString.*;

public class AddChallengeScreen extends Screen {

    private final SingleBiomeChallengeScreen parentScreen;
    private final Integer editingIndex; // null = add new, otherwise = edit index

    private CycleButton<String> dimensionSelector;
    private EditBox requirementInput;
    private final List<String> currentRequirements = new ArrayList<>();

    // Bug 2 Fix: Persist the selected dimension across screen rebuilds
    private String currentDimensionDisplay;

    public AddChallengeScreen(SingleBiomeChallengeScreen parent) {
        this(parent, null);
    }

    public AddChallengeScreen(SingleBiomeChallengeScreen parent, Integer editingIndex) {
        super(Component.literal(editingIndex == null ? "Add Challenge" : "Edit Challenge"));
        this.parentScreen = parent;
        this.editingIndex = editingIndex;

        if (editingIndex != null) {
            DimensionChallenge challenge = SingleBiomeAPI.pendingChallenges.get(editingIndex);
            currentRequirements.addAll(challenge.requirements());
            currentDimensionDisplay = DimensionOption.displayFor(challenge.dimensionId());
        } else {
            currentDimensionDisplay = "The Nether";
        }
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int y = 40;

        // Title
        addRenderableWidget(new StringWidget(centerX - 100, 15, 200, 20,
                title, font));

        // Dimension selector
        addRenderableWidget(new StringWidget(centerX - 120, y, 240, 20,
                Component.literal("Dimension to Lock"), font));
        y += 22;

        List<DimensionOption> dimensionOptions = DimensionOption.getAll(parentScreen.getCreateWorldScreen());
        dimDisplays = dimensionOptions.stream().map(DimensionOption::displayName).toList();
        dimIds = dimensionOptions.stream().map(DimensionOption::id).toList();
        if (!dimDisplays.contains(currentDimensionDisplay)) currentDimensionDisplay = dimDisplays.getFirst();

        dimensionSelector = CycleButton.builder(Component::literal, currentDimensionDisplay)
                .withValues(dimDisplays)
                .create(centerX - 120, y, 160, 20,
                        Component.literal("Dimension"),
                        (btn, val) -> currentDimensionDisplay = val); // Updates cache on click
        dimensionSelector.setTooltip(Tooltip.create(Component.literal("The Dimension to lock behind the requirements below")));
        addRenderableWidget(dimensionSelector);

        addRenderableWidget(Button.builder(Component.literal("Randomize"), _ -> randomizeDimension())
                .bounds(centerX + 45, y, 75, 20)
                .tooltip(Tooltip.create(Component.literal("Pick a random dimension to lock (never the one you spawn in)")))
                .build());

        y += 40;

        // === REQUIREMENTS ===
        addRenderableWidget(new StringWidget(centerX - 120, y, 240, 20,
                Component.literal("Requirements"), font));

        Button manageButton = Button.builder(
                        Component.literal("Manage Requirements (" + currentRequirements.size() + ")"),
                        _ -> Minecraft.getInstance().setScreenAndShow(new RequirementManagementScreen(this)))
                .bounds(centerX - 100, y + 22, 200, 20).build();
        manageButton.setTooltip(Tooltip.create(Component.literal("Add or edit the requirements to access the locked dimension")));
        addRenderableWidget(manageButton);

        addRenderableWidget(Button.builder(Component.literal("Randomize requirements"), _ -> randomizeRequirements())
                .bounds(centerX - 100, y + 46, 200, 20)
                .tooltip(Tooltip.create(Component.literal("Pick a random dimension to lock and replace the requirements with a random set.\nAny category can be left out, and several can be required.")))
                .build());

        // Save/Add button
        String buttonText = editingIndex == null ? "Add Challenge" : "Save Changes";
        Button saveButton = Button.builder(Component.literal(buttonText),
                        btn -> saveChallenge())
                .bounds(centerX - 110, this.height - 50, 100, 20).build();

        // Bug 1 Fix: Grey out the save button if no requirements exist
        if (currentRequirements.isEmpty()) {
            saveButton.active = false;
            saveButton.setTooltip(Tooltip.create(Component.literal("You must add at least 1 requirement!")));
        }
        addRenderableWidget(saveButton);

        Button cancelButton = Button.builder(Component.literal("Cancel"),
                        _ -> Minecraft.getInstance().setScreenAndShow(parentScreen))
                .bounds(centerX + 10, this.height - 50, 100, 20).build();
        addRenderableWidget(cancelButton);
    }

    // Filled from the world's dimension registry in init(), so modded dimensions are included.
    List<String> dimDisplays = List.of("Overworld", "The Nether", "The End");
    List<String> dimIds = List.of("minecraft:overworld", "minecraft:the_nether", "minecraft:the_end");

    private void randomizeDimension() {
        String id = RandomizerContext.randomLockableDimension(parentScreen.getCreateWorldScreen(), RandomizerContext.newRandom());
        if (id == null) return;
        currentDimensionDisplay = DimensionOption.displayFor(id);
        clearWidgets();
        init();
    }

    private void randomizeRequirements() {
        var random = RandomizerContext.newRandom();
        String id = RandomizerContext.randomLockableDimension(parentScreen.getCreateWorldScreen(), random);
        if (id == null) return;
        List<String> requirements = RandomizerContext.randomRequirements(parentScreen.getCreateWorldScreen(), id, editingIndex, random);
        if (requirements.isEmpty()) return;
        currentDimensionDisplay = DimensionOption.displayFor(id);
        setCurrentRequirements(requirements);
        clearWidgets();
        init();
    }

    public Integer getEditingIndex() {
        return editingIndex;
    }

    private void saveChallenge() {
        // Safety check for Bug 1
        if (currentRequirements.isEmpty()) return;

        String selectedDisplay = dimensionSelector.getValue();

        int index = dimDisplays.indexOf(selectedDisplay);
        String dimensionId = (index >= 0) ? dimIds.get(index) : "minecraft:the_nether";

        // Bug 3 Fix: Merge identical dimension challenges
        int existingIndex = -1;
        for (int i = 0; i < SingleBiomeAPI.pendingChallenges.size(); i++) {
            if (SingleBiomeAPI.pendingChallenges.get(i).dimensionId().equals(dimensionId)) {
                // Make sure we aren't just finding the one we are actively editing
                if (editingIndex == null || editingIndex != i) {
                    existingIndex = i;
                    break;
                }
            }
        }

        if (existingIndex != -1) {
            // A challenge for this dimension already exists, so we merge them!
            DimensionChallenge existing = SingleBiomeAPI.pendingChallenges.get(existingIndex);
            List<String> mergedRequirements = new ArrayList<>(existing.requirements());

            for (String req : currentRequirements) {
                if (!mergedRequirements.contains(req)) {
                    mergedRequirements.add(req);
                }
            }

            // Update the existing entry with the merged list
            SingleBiomeAPI.pendingChallenges.set(existingIndex, new DimensionChallenge(dimensionId, mergedRequirements));

            // If we were editing a different challenge and changed its dimension to conflict with this one,
            // we should delete the old one since it's now merged.
            if (editingIndex != null) {
                SingleBiomeAPI.pendingChallenges.remove(editingIndex.intValue());
            }

        } else {
            // Normal Save / Add (No conflicts)
            DimensionChallenge newChallenge = new DimensionChallenge(dimensionId, new ArrayList<>(currentRequirements));
            if (editingIndex != null) {
                SingleBiomeAPI.pendingChallenges.set(editingIndex, newChallenge);
            } else {
                SingleBiomeAPI.pendingChallenges.add(newChallenge);
            }
        }

        Minecraft.getInstance().setScreenAndShow(parentScreen);
    }

    public List<String> getCurrentRequirements() {
        return currentRequirements;
    }

    public void setCurrentRequirements(List<String> requirements) {
        currentRequirements.clear();
        currentRequirements.addAll(requirements);
    }

    public CreateWorldScreen getCreateWorldScreen() {
        return parentScreen.getCreateWorldScreen();
    }

    public String getDimensionId() {
        int index = dimDisplays.indexOf(dimensionSelector.getValue());
        return (index >= 0) ? dimIds.get(index) : "minecraft:the_nether";
    } // Use whatever your variable is named

    @Override
    public void extractRenderState(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }
}