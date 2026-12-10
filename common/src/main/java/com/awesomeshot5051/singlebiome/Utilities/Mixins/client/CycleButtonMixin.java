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
@Mixin(AbstractCycleButton.class)
public abstract class CycleButtonMixin extends AbstractButton {

    protected CycleButtonMixin(int x, int y, int width, int height, Component message) {
        super(x, y, width, height, message);
    }

    @Shadow
    private void cycleValue(int delta) {
    }

    @Override
    protected boolean isValidClickButton(MouseButtonInfo buttonInfo) {
        return buttonInfo.isLeftMouse() || buttonInfo.isRightMouse();
    }

    @Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
    private void singlebiome$rightClickGoesBack(InputWithModifiers input, CallbackInfo ci) {
        if (input instanceof MouseButtonEvent event && event.isRightMouse()) {
            this.cycleValue(-1);
            ci.cancel();
        }
    }
}
