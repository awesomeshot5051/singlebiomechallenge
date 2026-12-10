package com.awesomeshot5051.singlebiome.Utilities.client.screens;

import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.network.chat.*;
import org.jspecify.annotations.*;

import java.util.function.*;

public class QuantityPromptScreen extends Screen {

    private final Screen parent;
    private final String rawId;
    private final Consumer<String> onConfirm;
    private EditBox quantityBox;

    public QuantityPromptScreen(Screen parent, String rawId, Consumer<String> onConfirm) {
        super(Component.literal("Enter Quantity"));
        this.parent = parent;
        this.rawId = rawId;
        this.onConfirm = onConfirm;
    }

    @Override
    protected void init() {
        clearWidgets();
        int centerX = this.width / 2;

        addRenderableWidget(new StringWidget(centerX - 100, 40, 200, 20,
                Component.literal("Amount to require:"), font));

        quantityBox = new EditBox(font, centerX - 50, 70, 100, 20, Component.literal("Quantity"));
        quantityBox.setValue("1");
        // Restrict input to numbers only (vanilla has no EditBox filter; NeoForge-only setFilter must not be used in common)
        quantityBox.setResponder(text -> {
            if (!text.matches("\\d*")) {
                quantityBox.setValue(text.replaceAll("\\D", ""));
            }
        });
        addRenderableWidget(quantityBox);

        // Confirm Button
        addRenderableWidget(Button.builder(Component.literal("Confirm"), btn -> {
            String val = quantityBox.getValue();
            if (val.isEmpty()) val = "1";

            // Encode the data: "minecraft:zombie#50"
            onConfirm.accept(rawId + "#" + val);
            Minecraft.getInstance().setScreenAndShow(parent);

        }).bounds(centerX - 105, 110, 100, 20).build());

        // Cancel Button
        addRenderableWidget(Button.builder(Component.literal("Cancel"), btn -> {
            Minecraft.getInstance().setScreenAndShow(parent);
        }).bounds(centerX + 5, 110, 100, 20).build());
    }

    @Override
    public void extractRenderState(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
//        this.extractBackground(graphics, mouseX, mouseY, partialTick);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}