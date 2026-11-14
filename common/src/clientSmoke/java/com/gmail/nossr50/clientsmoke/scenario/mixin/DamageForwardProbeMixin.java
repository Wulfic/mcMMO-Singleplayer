package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.scenario.DamageProbe;
import com.gmail.nossr50.mc.listeners.EntityDamageListener;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Records each hit's figure in and out of mcMMO's damage seam ({@link DamageProbe}, TODO.md §87.E8). Under the
 * unhooked control {@code ControlDamageProbeMixin} returns early from the seam's HEAD, which skips every RETURN
 * injection, so no {@code out} is recorded and a scenario reading one cannot pass there. Probe jars only.
 */
@Mixin(value = EntityDamageListener.class, remap = false)
abstract class DamageForwardProbeMixin {

    @Inject(method = "onModifyAppliedDamage", at = @At("HEAD"))
    private static void mcmmoScenario$damageIn(LivingEntity entity, DamageSource source, float amount,
            CallbackInfoReturnable<Float> cir) {
        DamageProbe.entered(entity, amount);
    }

    @Inject(method = "onModifyAppliedDamage", at = @At("RETURN"))
    private static void mcmmoScenario$damageOut(LivingEntity entity, DamageSource source, float amount,
            CallbackInfoReturnable<Float> cir) {
        DamageProbe.returned(entity, cir.getReturnValue());
    }
}
