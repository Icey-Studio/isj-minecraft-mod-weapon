package com.minhphuc.weapons.mixin;

import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RangedAttribute.class)
public abstract class RangedAttributeMixin extends Attribute {

    protected RangedAttributeMixin(String descriptionId, double defaultValue) {
        super(descriptionId, defaultValue);
    }

    @Inject(method = "sanitizeValue", at = @At("HEAD"), cancellable = true)
    private void weapons$expandScaleLimit(double value, CallbackInfoReturnable<Double> cir) {
        if ("attribute.name.generic.scale".equals(this.getDescriptionId())) {
            cir.setReturnValue(Double.isNaN(value) ? 1.0D : Math.clamp(value, 0.01D, 1024.0D));
        }
    }
}
