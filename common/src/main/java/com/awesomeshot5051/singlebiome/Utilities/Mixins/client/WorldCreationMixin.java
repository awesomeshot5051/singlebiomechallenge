package com.awesomeshot5051.singlebiome.Utilities.Mixins.client;

import com.awesomeshot5051.singlebiome.Utilities.client.api.*;
import com.awesomeshot5051.singlebiome.Utilities.client.screens.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Dimensions.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.components.events.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.worldselection.*;
import net.minecraft.network.chat.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

import java.util.*;

@Mixin(CreateWorldScreen.class)
public abstract class WorldCreationMixin extends Screen {

    @Unique
    private Button singleBiome$challengeButton;
    @Unique
    private CycleButton<String> singleBiome$startingDimButton;
    @Unique
    private AbstractWidget singleBiome$targetWidget;

    protected WorldCreationMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void singleBiome$addCustomButton(CallbackInfo ci) {
        // Reset the tracker on screen init/resize
        this.singleBiome$targetWidget = null;

        // Re-Create World: the copied biome only exists in memory, so write the virtual pack and reload the
        // world creation context (exactly what the challenge screen's Done button does) before anything is generated.
        if (SingleBiomeAPI.pendingPackRefresh) {
            SingleBiomeAPI.pendingPackRefresh = false;
            CreateWorldScreen self = (CreateWorldScreen) (Object) this;
            Minecraft.getInstance().execute(() -> {
                var settings = self.getUiState().getSettings();
                com.awesomeshot5051.singlebiome.Utilities.data.datapack.DataPackWriter.updateVirtualPackState(settings.worldgenLoadContext(), settings.datapackDimensions());
                com.awesomeshot5051.singlebiome.Utilities.client.WorldgenRefresher.reload(self);
            });
        }

        // Native injection using addRenderableWidget.
        // Initial bounds don't matter because the render tracker instantly positions it.
        this.singleBiome$challengeButton = this.addRenderableWidget(Button.builder(
                Component.literal("Single Biome Challenge"),
                _ -> Minecraft.getInstance().setScreenAndShow(new SingleBiomeChallengeScreen((CreateWorldScreen) (Object) this))
        ).tooltip(Tooltip.create(Component.literal("Set up a Single Biome Challenge"))).bounds(0, 0, 210, 20).build());

        // Setup the starting dimension cyclic button: every dimension of the world (modded ones included)
        List<DimensionOption> dimensionOptions = DimensionOption.getAll((CreateWorldScreen) (Object) this);
        List<String> dimDisplays = dimensionOptions.stream().map(o -> "Spawn: " + o.displayName()).toList();
        String currentDisplay = "Spawn: " + DimensionOption.displayFor(SingleBiomeAPI.pendingStartingDimension);
        if (!dimDisplays.contains(currentDisplay)) {
            currentDisplay = dimDisplays.getFirst();
            SingleBiomeAPI.pendingStartingDimension = dimensionOptions.getFirst().id();
        }
        this.singleBiome$startingDimButton = this.addRenderableWidget(CycleButton.builder(Component::literal, currentDisplay)
                .withValues(dimDisplays)
                .displayOnlyValue()
                .create(0, 0, 210, 20, Component.empty(), (_, val) -> {
                    int index = dimDisplays.indexOf(val);
                    if (index >= 0) {
                        SingleBiomeAPI.pendingStartingDimension = dimensionOptions.get(index).id();
                    }
                }));
        this.singleBiome$startingDimButton.setTooltip(Tooltip.create(Component.literal("Set your starting Dimension")));
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void singleBiome$trackVanillaButton(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (this.singleBiome$challengeButton != null && this.singleBiome$startingDimButton != null) {

            // Search the nested layout tree for the vanilla button
            if (this.singleBiome$targetWidget == null) {
                this.singleBiome$targetWidget = singleBiome$findTargetWidget(this.children());
            }

            // Lock our custom button's layout to the vanilla button's live layout
            if (this.singleBiome$targetWidget != null) {
                this.singleBiome$challengeButton.setX(this.singleBiome$targetWidget.getX());
                this.singleBiome$challengeButton.setWidth(this.singleBiome$targetWidget.getWidth());

                // Position exactly 4 pixels below the vanilla button
                this.singleBiome$challengeButton.setY(this.singleBiome$targetWidget.getY() + this.singleBiome$targetWidget.getHeight() + 4);

                // Position the dimension selector exactly 4 pixels below the challenge button
                this.singleBiome$startingDimButton.setX(this.singleBiome$challengeButton.getX());
                this.singleBiome$startingDimButton.setWidth(this.singleBiome$challengeButton.getWidth());
                this.singleBiome$startingDimButton.setY(this.singleBiome$challengeButton.getY() + this.singleBiome$challengeButton.getHeight() + 4);

                // Inherit visibility so it cleanly disappears if the user switches to the "World" tab
                this.singleBiome$challengeButton.setVisible(this.singleBiome$targetWidget.isVisible());
                this.singleBiome$startingDimButton.setVisible(this.singleBiome$targetWidget.isVisible());
            } else {
                this.singleBiome$challengeButton.setVisible(false);
                this.singleBiome$startingDimButton.setVisible(false);
            }
        }
    }

    /**
     * Recursively searches the screen's layout containers to find the vanilla "Allow Commands" button.
     */
    @Unique
    private AbstractWidget singleBiome$findTargetWidget(List<? extends GuiEventListener> children) {
        for (GuiEventListener child : children) {
            if (child instanceof AbstractWidget widget) {
                String text = widget.getMessage().getString().toLowerCase();
                if (text.contains("commands") || text.contains("cheats")) {
                    return widget;
                }
            }
            if (child instanceof ContainerEventHandler container) {
                AbstractWidget found = singleBiome$findTargetWidget(container.children());
                if (found != null) return found;
            }
        }
        return null;
    }
}