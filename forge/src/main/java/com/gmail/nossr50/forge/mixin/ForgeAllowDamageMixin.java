package com.gmail.nossr50.forge.mixin;

import com.gmail.nossr50.forge.ForgeMixinHooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * mcMMO's damage veto on Forge, at the line Fabric API's {@code ServerLivingEntityEvents.ALLOW_DAMAGE} fires: before
 * {@code isSleeping()} in {@code LivingEntity.hurtServer} (TODO.md 85.H ruling 6). Forge's {@code LivingAttackEvent}
 * fires at the head instead, before the invulnerability and dead checks, so it is not used. {@code Player.hurtServer}
 * reaches this through {@code super}. One site on every pin, read from bytecode 2026-10-29. {@code false} makes
 * {@code hurtServer} return false, as Fabric API's does.
 */
@Mixin(LivingEntity.class)
abstract class ForgeAllowDamageMixin {

    @Inject(method = "hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z",
            cancellable = true, allow = 1,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isSleeping()Z"))
    private void mcmmo$allowDamage(ServerLevel level, DamageSource source, float amount,
            CallbackInfoReturnable<Boolean> cir) {
        if (!ForgeMixinHooks.fireAllowDamage((LivingEntity) (Object) this, source, amount)) {
            cir.setReturnValue(false);
        }
    }
}
