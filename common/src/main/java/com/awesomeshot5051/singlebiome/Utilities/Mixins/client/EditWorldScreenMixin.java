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
     * missing on NeoForge): the button is created once, added to the layout, and (re)registered.
     */
    @Inject(method = "init", at = @At("HEAD"))
    private void singlebiome$addExportButton(CallbackInfo ci) {
        if (this.singlebiome$exportButton == null) {
            this.singlebiome$exportButton = Button.builder(Component.literal("Export Single Biome Challenge Config..."), b -> singlebiome$export(b))
                    .width(200)
                    .tooltip(Tooltip.create(Component.literal("Export this world's Single Biome Challenge setup as a preset file or a code you can import when creating a world")))
                    .build();

            // 26.1.2's layout cannot reorder children, so the button goes at the end (below Save / Cancel).
            this.layout.addChild(this.singlebiome$exportButton);
        }
        if (!this.children().contains(this.singlebiome$exportButton)) {
            this.addRenderableWidget(this.singlebiome$exportButton);
        }
    }

    @Unique
    private void singlebiome$export(Button button) {
        net.minecraft.client.Minecraft.getInstance().setScreenAndShow(new com.awesomeshot5051.singlebiome.Utilities.client.screens.ExportScreen(this, this.levelAccess));
    }
}
