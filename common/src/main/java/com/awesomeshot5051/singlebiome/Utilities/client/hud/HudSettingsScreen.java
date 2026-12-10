package com.awesomeshot5051.singlebiome.Utilities.client.hud;

import net.minecraft.client.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.network.chat.*;

import java.util.*;

/** Small options screen for the requirements HUD (opened from Mod Menu on Fabric). */
public class HudSettingsScreen extends Screen {

    private final Screen parent;

    public HudSettingsScreen(Screen parent) {
        super(Component.literal("Single Biome Challenge - HUD"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        addRenderableWidget(new StringWidget(centerX - 150, 20, 300, 20, this.title, this.font));

        addRenderableWidget(CycleButton.booleanBuilder(Component.literal("Shown"), Component.literal("Hidden"), ClientSettings.hudVisible.getAsBoolean())
                .withTooltip(v -> Tooltip.create(Component.literal("Show the requirements list in the top left. Press Ctrl + the key set in Controls to toggle it in game.")))
                .create(centerX - 100, 60, 200, 20, Component.literal("Requirements HUD"), (_, value) -> ClientSettings.setHudVisible.accept(value)));

        addRenderableWidget(CycleButton.<ClientSettings.HudMode>builder(mode -> Component.literal(mode.label()), ClientSettings.hudMode.get())
                .withValues(List.of(ClientSettings.HudMode.values()))
                .withTooltip(v -> Tooltip.create(Component.literal("Show all: every locked dimension. Show next: only the next dimension to unlock.")))
                .create(centerX - 100, 90, 200, 20, Component.literal("List"), (_, value) -> ClientSettings.setHudMode.accept(value)));

        List<Integer> sizes = new ArrayList<>();
        for (int percent = ClientSettings.MIN_SCALE; percent <= ClientSettings.MAX_SCALE; percent += 10) sizes.add(percent);
        int current = Math.round(ClientSettings.hudScale.getAsInt() / 10f) * 10;
        addRenderableWidget(CycleButton.<Integer>builder(percent -> Component.literal(percent + "%"), sizes.contains(current) ? current : ClientSettings.DEFAULT_SCALE)
                .withValues(sizes)
                .withTooltip(v -> Tooltip.create(Component.literal("How big the requirements list is drawn")))
                .create(centerX - 100, 120, 200, 20, Component.literal("Size"), (_, value) -> ClientSettings.setHudScale.accept(value)));

        addRenderableWidget(CycleButton.<ClientSettings.IconMode>builder(mode -> Component.literal(mode.label()), ClientSettings.hudIconMode.get())
                .withValues(List.of(ClientSettings.IconMode.values()))
                .withTooltip(v -> Tooltip.create(Component.literal("Icons only (names are skipped for items, blocks and mobs), no icons (names instead), or both")))
                .create(centerX - 100, 150, 200, 20, Component.literal("Icons"), (_, value) -> ClientSettings.setHudIconMode.accept(value)));

        addRenderableWidget(CycleButton.booleanBuilder(Component.literal("On"), Component.literal("Off"), ClientSettings.showSummaryCard.getAsBoolean())
                .withTooltip(v -> Tooltip.create(Component.literal("Show the challenge card (everything that is set up) the first time you load into a new world")))
                .create(centerX - 100, 180, 200, 20, Component.literal("Challenge Card on First Load"), (_, value) -> ClientSettings.setShowSummaryCard.accept(value)));

        addRenderableWidget(Button.builder(Component.literal("Done"), _ -> onClose()).bounds(centerX - 50, this.height - 30, 100, 20).build());
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreenAndShow(parent);
    }
}
