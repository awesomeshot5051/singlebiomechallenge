package com.awesomeshot5051.singlebiome.Utilities.client.screens;

import com.awesomeshot5051.singlebiome.Main.*;
import com.awesomeshot5051.singlebiome.Utilities.preset.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.network.chat.*;
import org.jspecify.annotations.*;

import java.io.*;
import java.nio.charset.*;
import java.nio.file.*;
import java.util.*;

/** The challenge card: everything that is set up for the world, shown once when you first load into it. */
public class SummaryScreen extends Screen {

    private static final int LINE = 12;

    private final ChallengePreset preset;
    private final String worldName;
    private final List<ChallengeSummary.Line> lines;

    private int scroll;
    private String status = "";
    private int captureFrames = -1;
    private final List<AbstractWidget> buttons = new ArrayList<>();

    public SummaryScreen(ChallengePreset preset, String worldName) {
        super(Component.literal("Single Biome Challenge"));
        this.preset = preset;
        this.worldName = worldName;
        this.lines = ChallengeSummary.lines(preset);
    }

    @Override
    protected void init() {
        buttons.clear();
        int centerX = this.width / 2;
        int y = this.height - 28;
        buttons.add(addRenderableWidget(Button.builder(Component.literal("Export Text"), _ -> exportText())
                .bounds(centerX - 155, y, 100, 20)
                .tooltip(Tooltip.create(Component.literal("Save the card as a text file (and copy it to the clipboard)")))
                .build()));
        buttons.add(addRenderableWidget(Button.builder(Component.literal("Export Screenshot"), _ -> startCapture())
                .bounds(centerX - 50, y, 100, 20)
                .tooltip(Tooltip.create(Component.literal("Save a screenshot of the card to your screenshots folder")))
                .build()));
        buttons.add(addRenderableWidget(Button.builder(Component.literal("Clear"), _ -> onClose())
                .bounds(centerX + 55, y, 100, 20)
                .tooltip(Tooltip.create(Component.literal("Close the card. It is only shown the first time you load the world.")))
                .build()));
    }

    private int panelLeft() {
        return this.width / 2 - Math.min(this.width - 40, 320) / 2;
    }

    private int panelRight() {
        return this.width / 2 + Math.min(this.width - 40, 320) / 2;
    }

    private int top() {
        return 14;
    }

    private int bottom() {
        return this.height - 38;
    }

    @Override
    public void extractRenderState(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.fill(panelLeft() - 6, top() - 6, panelRight() + 6, bottom() + 4, 0xC0000000);

        int y = top() - scroll;
        for (ChallengeSummary.Line line : lines) {
            if (y >= top() - LINE && y <= bottom() - LINE + 4) {
                switch (line.kind()) {
                    case TITLE -> graphics.centeredText(font, Component.literal("§6§l" + line.text()), this.width / 2, y, 0xFFFFFFFF);
                    case HEADING -> graphics.text(font, Component.literal("§e" + line.text() + ":"), panelLeft(), y, 0xFFFFFFFF, true);
                    case ITEM -> graphics.text(font, Component.literal("§7- §f" + line.text()), panelLeft() + 8, y, 0xFFFFFFFF, true);
                    case TEXT -> graphics.text(font, Component.literal("§f" + line.text()), panelLeft() + 4, y, 0xFFFFFFFF, true);
                    default -> {
                    }
                }
            }
            y += LINE;
        }
        if (!status.isEmpty() && captureFrames < 0) {
            graphics.centeredText(font, Component.literal(status), this.width / 2, this.height - 40, 0xFF55FF55);
        }
    }

    private int maxScroll() {
        return Math.max(0, lines.size() * LINE - (bottom() - top()));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) (scrollY * LINE * 2)));
        return true;
    }

    // ── Exports ───────────────────────────────────────────────────────────

    private Path summariesFolder() {
        return Platform.get().configDir().resolve("singlebiomechallenge").resolve("summaries");
    }

    private void exportText() {
        try {
            Path folder = summariesFolder();
            Files.createDirectories(folder);
            Path file = folder.resolve(PresetStore.safeName(worldName) + ".txt");
            String text = ChallengeSummary.toText(preset);
            Files.writeString(file, text, StandardCharsets.UTF_8);
            Minecraft.getInstance().keyboardHandler.setClipboard(text);
            status = "Saved to summaries/" + file.getFileName() + " and copied to the clipboard";
        } catch (IOException e) {
            SingleBiomeChallenge.LOGGER.error("Could not export the summary", e);
            status = "§cExport failed (see log)";
        }
    }

    /** Hides the buttons for a couple of frames so the screenshot only shows the card, then takes it. */
    private void startCapture() {
        captureFrames = 3;
        for (AbstractWidget button : buttons) button.visible = false;
    }

    @Override
    public void tick() {
        super.tick();
        if (captureFrames < 0) return;
        if (--captureFrames > 0) return;
        captureFrames = -1;
        Minecraft mc = Minecraft.getInstance();
        try {
            Screenshot.grab(mc.gameDirectory, mc.gameRenderer.mainRenderTarget(), message -> status = "Screenshot saved to the screenshots folder");
        } catch (RuntimeException e) {
            SingleBiomeChallenge.LOGGER.error("Could not take the screenshot", e);
            status = "§cScreenshot failed (see log)";
        }
        for (AbstractWidget button : buttons) button.visible = true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
