package com.awesomeshot5051.singlebiome.Utilities.Mixins.client;

import com.awesomeshot5051.singlebiome.Utilities.client.api.*;
import com.awesomeshot5051.singlebiome.Utilities.client.screens.*;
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

        // Native injection using addRenderableWidget.
        // Initial bounds don't matter because the render tracker instantly positions it.
        this.singleBiome$challengeButton = this.addRenderableWidget(Button.builder(
                Component.literal("Single Biome Challenge"),
                _ -> Minecraft.getInstance().setScreen(new SingleBiomeChallengeScreen((CreateWorldScreen) (Object) this))
        ).tooltip(Tooltip.create(Component.literal("Set up a Single Biome Challenge"))).bounds(0, 0, 210, 20).build());

        // Setup the starting dimension cyclic button
        List<String> dimDisplays = List.of("Spawn: Overworld", "Spawn: The Nether", "Spawn: The End");
        this.singleBiome$startingDimButton = this.addRenderableWidget(CycleButton.builder(Component::literal, "Spawn: Overworld")
                .withValues(dimDisplays)
                .create(0, 0, 210, 20, Component.empty(), (_, val) -> {
                    if (val.contains("Nether")) {
                        SingleBiomeAPI.pendingStartingDimension = "minecraft:the_nether";
                    } else if (val.contains("End")) {
                        SingleBiomeAPI.pendingStartingDimension = "minecraft:the_end";
                    } else {
                        SingleBiomeAPI.pendingStartingDimension = "minecraft:overworld";
                    }
                }));
        this.singleBiome$startingDimButton.setTooltip(Tooltip.create(Component.literal("Set your starting Dimension")));
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void singleBiome$trackVanillaButton(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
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
                this.singleBiome$challengeButton.visible = this.singleBiome$targetWidget.visible;
                this.singleBiome$startingDimButton.visible = this.singleBiome$targetWidget.visible;
            } else {
                this.singleBiome$challengeButton.visible = false;
                this.singleBiome$startingDimButton.visible = false;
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