package com.awesomeshot5051.singlebiome.Utilities.Mixins.server;

import com.awesomeshot5051.singlebiome.Utilities.events.*;
import net.minecraft.world.attribute.*;
import net.minecraft.world.attribute.modifier.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(EnvironmentAttributeMap.class)
public abstract class EnvironmentAttributeMapMixin {

    @SuppressWarnings("unchecked")
    @Inject(method = "get", at = @At("HEAD"), cancellable = true)
    private <T> void singlebiome$overrideEvaporation(
            EnvironmentAttribute<T> attribute,
            CallbackInfoReturnable<EnvironmentAttributeMap.Entry<T, ?>> cir) {

        if (WorldLoadHandler.targetBiomeOverride != null
                && attribute == EnvironmentAttributes.WATER_EVAPORATES) {
            // AttributeModifier.override() is a pre-existing singleton whose
            // Argument type IS the Value type — it simply replaces whatever
            // the base value is with the argument we provide.
            // The Entry constructor is: Entry(Argument argument, AttributeModifier<Value, Argument> modifier)
            // With override(), Argument == Value == Boolean, so we pass FALSE directly.
            T falseValue = (T) Boolean.FALSE;
            AttributeModifier<T, T> overrideModifier = AttributeModifier.override();
            cir.setReturnValue(new EnvironmentAttributeMap.Entry<>(falseValue, overrideModifier));
        }
    }
}