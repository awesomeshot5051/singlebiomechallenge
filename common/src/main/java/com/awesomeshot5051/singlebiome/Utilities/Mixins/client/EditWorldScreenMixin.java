package com.awesomeshot5051.singlebiome.Utilities.Mixins.client;

import com.awesomeshot5051.singlebiome.Main.*;
import com.awesomeshot5051.singlebiome.Utilities.preset.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.layouts.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.worldselection.*;
import net.minecraft.network.chat.*;
import net.minecraft.world.level.storage.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

import java.nio.file.*;
import java.util.*;

/** Adds "Export Single Biome Challenge Config" to the Edit World screen. */
@Mixin(EditWorldScreen.class)
public abstract class EditWorldScreenMixin extends Screen {

    protected EditWorldScreenMixin(Component title) {
        super(title);
    }

    @Shadow
    @Final
    private LinearLayout layout;

    @Shadow
    @Final
    private LevelStorageSource.LevelStorageAccess levelAccess;

    @Unique
    private Button singlebiome$exportButton;

    /**
     * Runs on every init, so it does not depend on when the screen's constructor registered its widgets (this was
     * missing on NeoForge): the button is created once, put into the layout above the last row, and (re)registered.
     */
    @Inject(method = "init", at = @At("HEAD"))
    private void singlebiome$addExportButton(CallbackInfo ci) {
        if (this.singlebiome$exportButton == null) {
            this.singlebiome$exportButton = Button.builder(Component.literal("Export Single Biome Challenge Config"), b -> singlebiome$export(b))
                    .width(200)
                    .tooltip(Tooltip.create(Component.literal("Save this world's Single Biome Challenge setup as a preset file you can import when creating a world")))
                    .build();

            // Put the button above the last row (Save / Cancel) instead of below it.
            List<LayoutElement> children = new ArrayList<>();
            this.layout.visitChildren(children::add);
            this.layout.removeChildren();
            for (int i = 0; i < children.size(); i++) {
                if (i == children.size() - 1) this.layout.addChild(this.singlebiome$exportButton);
                this.layout.addChild(children.get(i));
            }
            if (children.isEmpty()) this.layout.addChild(this.singlebiome$exportButton);
        }
        if (!this.children().contains(this.singlebiome$exportButton)) {
            this.addRenderableWidget(this.singlebiome$exportButton);
        }
    }

    @Unique
    private void singlebiome$export(Button button) {
        try {
            Optional<ChallengePreset> preset = WorldPresetReader.read(this.levelAccess);
            if (preset.isEmpty()) {
                button.setMessage(Component.literal("This world has no challenge data"));
                return;
            }
            Path shared = PresetStore.writeShared(preset.get(), this.levelAccess.getLevelId());
            PresetStore.writeIntoWorld(preset.get(), this.levelAccess.getLevelPath(net.minecraft.world.level.storage.LevelResource.ROOT));
            button.setMessage(Component.literal("Exported to presets/" + shared.getFileName()));
        } catch (Exception e) {
            SingleBiomeChallenge.LOGGER.error("Could not export the challenge config", e);
            button.setMessage(Component.literal("Export failed (see log)"));
        }
    }
}
