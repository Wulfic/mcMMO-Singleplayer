package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.probe.RecordingLoaderEvents;
import com.gmail.nossr50.mc.listeners.EntityDamageListener;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The unhooked control's reach into mcMMO's damage seam (TODO.md §87.C3, C3-M9). Melee and Unarmored XP run from a
 * COMMON mixin ({@code LivingEntityDamageMixin}) into these two methods, not from a LoaderEvents forward, so the
 * recorder's control mode alone leaves them running and every combat scenario would pass under the control. While the
 * control is active (the recorder was built in control mode in this JVM), both return vanilla's figure untouched.
 * Probe jars only.
 */
@Mixin(value = EntityDamageListener.class, remap = false)
abstract class ControlDamageProbeMixin {

    @Inject(method = "onModifyAppliedDamage", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedDamage(LivingEntity entity, DamageSource source, float amount,
            CallbackInfoReturnable<Float> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(amount);
        }
    }

    @Inject(method = "recordPreArmorDamage", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedPreArmor(LivingEntity entity, DamageSource source, float amount,
            CallbackInfo ci) {
        if (RecordingLoaderEvents.controlActive()) {
            ci.cancel();
        }
    }
}
