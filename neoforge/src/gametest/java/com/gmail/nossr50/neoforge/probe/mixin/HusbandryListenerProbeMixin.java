package com.gmail.nossr50.neoforge.probe.mixin;

import com.gmail.nossr50.mc.listeners.HusbandryListener;
import com.gmail.nossr50.clientsmoke.probe.ProbeRecorder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Counts the handlers {@code NeoForgePlayerEntityInteractMixin} (begin / end), {@code NeoForgeShearsItemShearMixin}
 * and {@code NeoForgeMushroomCowShearMixin} (the shear, by the sheared entity's species) call.
 */
@Mixin(value = HusbandryListener.class, remap = false)
abstract class HusbandryListenerProbeMixin {

    @Inject(method = "beginPlayerInteraction", at = @At("HEAD"))
    private static void mcmmoProbe$begin(Player player, Entity target, CallbackInfo ci) {
        ProbeRecorder.record("husbandry.beginPlayerInteraction");
    }

    @Inject(method = "endPlayerInteraction", at = @At("HEAD"))
    private static void mcmmoProbe$end(CallbackInfo ci) {
        ProbeRecorder.record("husbandry.endPlayerInteraction");
    }

    @Inject(method = "onShearToolDamaged", at = @At("HEAD"))
    private static void mcmmoProbe$shear(LivingEntity sheared, int damageAmount, CallbackInfoReturnable<Integer> cir) {
        ProbeRecorder.record("husbandry.onShearToolDamaged."
                + (sheared == null ? "null" : EntityType.getKey(sheared.getType()).getPath()));
    }
}
