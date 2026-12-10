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

    protected CycleButtonMixin(int x, int y, int width, int height, Component message) {
        super(x, y, width, height, message);
    }

    @Shadow
    private void cycleValue(int delta) {
    }

    @Override
    protected boolean isValidClickButton(MouseButtonInfo buttonInfo) {
        return buttonInfo.button() == 0 || buttonInfo.button() == 1;
    }

    @Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
    private void singlebiome$rightClickGoesBack(InputWithModifiers input, CallbackInfo ci) {
        if (input instanceof MouseButtonEvent event && event.button() == 1) {
            this.cycleValue(-1);
            ci.cancel();
        }
    }
}
