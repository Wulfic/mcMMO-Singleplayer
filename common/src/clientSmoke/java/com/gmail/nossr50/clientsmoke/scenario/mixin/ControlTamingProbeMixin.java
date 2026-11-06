package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.probe.RecordingLoaderEvents;
import com.gmail.nossr50.mc.listeners.TamingListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The unhooked control's reach into Taming (TODO.md §87.C5a, C5-M9). Taming XP runs from two COMMON mixins on
 * vanilla's tame methods into {@code TamingListener.onEntityTamed}, not from a LoaderEvents forward, so the recorder's
 * control mode alone would leave it paying. While the control is active, mcMMO never hears a tame. Probe jars only.
 */
@Mixin(value = TamingListener.class, remap = false)
abstract class ControlTamingProbeMixin {

    @Inject(method = "onEntityTamed", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedTame(Player owner, Entity tamed, CallbackInfo ci) {
        if (RecordingLoaderEvents.controlActive()) {
            ci.cancel();
        }
    }
}
