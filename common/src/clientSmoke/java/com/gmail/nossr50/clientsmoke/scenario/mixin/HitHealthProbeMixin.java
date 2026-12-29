package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.probe.ProbeRecorder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A hit's "after" health and its server tick, read where the hit landed (TODO.md §92 M1, §104 M5): {@code Actions.attack} polled it a server tick or
 * more later, and a creature that heals in {@code aiStep} (an allay 1 every 10 ticks, a horse 1 in 900) read one health
 * high, so a correct payment failed {@code combat.xp.every_entity} on whichever creature healed in that window. Every
 * return of vanilla's {@code actuallyHurt}, the method that takes the health, on every loader; mcMMO's own damage
 * hook runs inside it, so the reading is after mcMMO's change too. A vanilla method, not mcMMO's, so the reading
 * holds under the unhooked control. Probe jars only.
 */
@Mixin(LivingEntity.class)
abstract class HitHealthProbeMixin {

    @Inject(method = "actuallyHurt(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)V",
            at = @At("RETURN"))
    private void mcmmoScenario$healthWhereTheHitLanded(ServerLevel level, DamageSource source, float amount,
            CallbackInfo ci) {
        final LivingEntity self = (LivingEntity) (Object) this;
        ProbeRecorder.recordHurt(self.getId(), self.getHealth(), level.getServer().getTickCount());
    }
}
