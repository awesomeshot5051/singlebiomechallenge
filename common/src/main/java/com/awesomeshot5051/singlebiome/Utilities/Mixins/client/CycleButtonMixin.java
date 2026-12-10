package com.awesomeshot5051.singlebiome.Utilities.Mixins.client;

import net.minecraft.client.gui.components.*;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

/**
 * Right-clicking any cycle button (a button with a list of options) goes back one option,
 * mirroring left-click which goes forward.
 */
@Mixin(CycleButton.class)
public abstract class CycleButtonMixin extends AbstractButton {

    // Minecraft 26.1.2 numbers the mouse buttons like SDL does: left 1, middle 2, right 3 (older versions used 0 and 1).
    @Unique
    private static final int LEFT = 1;
    @Unique
    private static final int RIGHT = 3;

    protected CycleButtonMixin(int x, int y, int width, int height, Component message) {
        super(x, y, width, height, message);
    }

    @Shadow
    private void cycleValue(int delta) {
    }

    @Override
    protected boolean isValidClickButton(MouseButtonInfo buttonInfo) {
        return buttonInfo.button() == LEFT || buttonInfo.button() == RIGHT;
    }

    @Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
    private void singlebiome$rightClickGoesBack(InputWithModifiers input, CallbackInfo ci) {
        if (input instanceof MouseButtonEvent event && event.button() == RIGHT) {
            this.cycleValue(-1);
            ci.cancel();
        }
    }
}
