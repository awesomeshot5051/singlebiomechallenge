package com.awesomeshot5051.singlebiome.Utilities.client.screens;

import com.awesomeshot5051.singlebiome.Backend.VariableStorage.*;
import com.awesomeshot5051.singlebiome.Main.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.components.events.*;
import net.minecraft.client.gui.narration.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.network.chat.*;
import net.minecraft.server.permissions.*;
import org.jspecify.annotations.*;

import java.util.*;

import static com.awesomeshot5051.singlebiome.Utilities.strings.PrettifyString.*;

public class ChallengeProgressScreen extends Screen {

    private ProgressList progressList;

    public ChallengeProgressScreen() {
        super(Component.literal("Single Biome Challenge Progress"));
    }

    @Override
    protected void init() {
        clearWidgets();
        this.progressList = null;

        int centerX = this.width / 2;

        boolean canCheat = Minecraft.getInstance().player != null &&
                (Minecraft.getInstance().player.isCreative() ||
                        Minecraft.getInstance().player.permissions().hasPermission(Permissions.COMMANDS_ADMIN) ||
                        Config.CHEATS_ENABLED.get());

        // Screen title
        addRenderableWidget(new StringWidget(
                centerX - 150, 10, 300, 20,
                this.title, font));

        // Scrollable list occupying the space between the title and the close button
        int listStartY = 35;
        int listEndY = this.height - 40;
        int listHeight = listEndY - listStartY;

        if (listHeight > 0 && (!Variables.PROGRESS_CACHE.isEmpty() || !Variables.GOAL_CACHE.isEmpty())) {
            this.progressList = new ProgressList(Minecraft.getInstance(), 300, listHeight, listStartY, 24, canCheat);
            this.progressList.setX(centerX - 150);
            addWidget(this.progressList);
        }

        // Close button
        addRenderableWidget(Button.builder(Component.literal("Close"), btn -> this.onClose())
                .bounds(centerX - 50, this.height - 30, 100, 20)
                .build());
    }

    // Helper to parse the # token for a clean UI
    private static String formatRequirementDisplay(String raw) {
        if (raw.contains("#")) {
            String[] parts = raw.split("#");
            return parts[1] + " x " + prettifyName(parts[0]);
        }
        return prettifyName(raw);
    }

    private void toggleProgress(String dim, String req) {
        Map<String, Boolean> requirements = Variables.PROGRESS_CACHE.get(dim);
        if (requirements != null) {
            boolean current = requirements.getOrDefault(req, false);
            requirements.put(req, !current);

            com.awesomeshot5051.singlebiome.Main.Platform.get().sendToggleToServer(
                    new com.awesomeshot5051.singlebiome.Utilities.network.ToggleChallengePayload(dim, req, !current)
            );

            // Save scroll position before rebuild
            double savedScroll = this.progressList != null ? this.progressList.scrollAmount() : 0;

            clearWidgets();
            init();

            // Restore scroll position after rebuild
            if (this.progressList != null) {
                this.progressList.setScrollAmount(savedScroll);
            }
        }
    }

    @Override
    public void extractRenderState(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        if (this.progressList != null) {
            this.progressList.extractRenderState(graphics, mouseX, mouseY, partialTick);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ── Scrollable list ────────────────────────────────────────────────────

    class ProgressList extends ContainerObjectSelectionList<ProgressList.BaseEntry> {

        public ProgressList(Minecraft mc, int width, int height, int y, int itemHeight, boolean canCheat) {
            super(mc, width, height, y, itemHeight);

            if (!Variables.GOAL_CACHE.isEmpty()) {
                addEntry(new DimHeaderEntry("Challenge Goals"));
                List<Map.Entry<String, Boolean>> goals;
                synchronized (Variables.GOAL_CACHE) {
                    goals = new ArrayList<>(Variables.GOAL_CACHE.entrySet());
                }
                for (Map.Entry<String, Boolean> goalEntry : goals) {
                    var goal = com.awesomeshot5051.singlebiome.Utilities.data.ChallengeGoal.decode(goalEntry.getKey());
                    if (goal != null) addEntry(new DimHeaderEntry((goalEntry.getValue() ? "§a✔ " : "§d★ §f") + goal.describe()));
                }
            }

            for (Map.Entry<String, Map<String, Boolean>> dimEntry : Variables.PROGRESS_CACHE.entrySet()) {
                String dimId = dimEntry.getKey();
                String dimName = prettifyName(dimId);

                // Dimension header row
                addEntry(new DimHeaderEntry(dimName));

                for (Map.Entry<String, Boolean> reqEntry : dimEntry.getValue().entrySet()) {
                    addEntry(new RequirementEntry(dimId, dimName, reqEntry.getKey(), reqEntry.getValue(), canCheat));
                }
            }
        }

        @Override
        protected int scrollBarX() {
            return this.getX() + this.width - 6;
        }

        @Override
        public int getRowWidth() {
            return this.width - 20;
        }

        // ── Dimension header row ───────────────────────────────────────────

        class DimHeaderEntry extends BaseEntry {
            private final StringWidget label;

            DimHeaderEntry(String dimName) {
                this.label = new StringWidget(0, 0, ProgressList.this.getRowWidth(), 20,
                        Component.literal("§6§l" + dimName), Minecraft.getInstance().font);
            }

            @Override
            public void extractContent(@NonNull GuiGraphicsExtractor extractor, int mouseX, int mouseY, boolean hovered, float partialTick) {
                label.setX(ProgressList.this.getX() + 5);
                label.setY(this.getY() + 2);
                label.extractRenderState(extractor, mouseX, mouseY, partialTick);
            }

            @Override
            public @NonNull List<? extends GuiEventListener> children() {
                return List.of();
            }

            @Override
            public @NonNull List<? extends NarratableEntry> narratables() {
                return List.of();
            }
        }

        // ── Requirement row ────────────────────────────────────────────────

        class RequirementEntry extends BaseEntry {
            private final Button toggleBtn;

            RequirementEntry(String dimId, String dimName, String rawReqId, boolean isDone, boolean canCheat) {
                String displayReq = formatRequirementDisplay(rawReqId);
                String status = isDone ? "§a[COMPLETE]" : "§c[LOCKED]";

                // Tooltip: "You must complete this to unlock <Dimension>"
                String tooltipText = isDone
                        ? displayReq + " — already completed"
                        : "You must complete this to unlock " + dimName;

                this.toggleBtn = Button.builder(
                                Component.literal(displayReq + "  " + status),
                                _ -> {
                                    if (canCheat) {
                                        toggleProgress(dimId, rawReqId);
                                    }
                                })
                        .bounds(0, 0, ProgressList.this.getRowWidth(), 20)
                        .tooltip(Tooltip.create(Component.literal(tooltipText)))
                        .build();

                this.toggleBtn.active = canCheat;
            }

            @Override
            public void extractContent(@NonNull GuiGraphicsExtractor extractor, int mouseX, int mouseY, boolean hovered, float partialTick) {
                this.toggleBtn.setX(ProgressList.this.getX() + 5);
                this.toggleBtn.setY(this.getY() + 2);
                this.toggleBtn.extractRenderState(extractor, mouseX, mouseY, partialTick);
            }

            @Override
            public @NonNull List<? extends GuiEventListener> children() {
                return List.of(this.toggleBtn);
            }

            @Override
            public @NonNull List<? extends NarratableEntry> narratables() {
                return List.of(this.toggleBtn);
            }
        }

        // ── Shared base ────────────────────────────────────────────────────

        abstract static class BaseEntry extends ContainerObjectSelectionList.Entry<BaseEntry> {
        }
    }
}