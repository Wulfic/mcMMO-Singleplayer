package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.probe.RecordingLoaderEvents;
import com.gmail.nossr50.skills.hunter.HunterManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The unhooked control's reach into Trophy Hunter (TODO.md §87.E8). The bonus loot roll runs from the COMMON
 * {@code LivingEntityTrophyHunterMixin}, not a LoaderEvents forward, so the recorder's control mode alone would leave
 * it on; under the control no kill rolls its loot twice (and no draw is made). Probe jars only.
 */
@Mixin(value = HunterManager.class, remap = false)
abstract class ControlTrophyHunterProbeMixin {

    @Inject(method = "rollTrophyDrop", at = @At("HEAD"), cancellable = true)
    private void mcmmoScenario$unhookedTrophyHunter(int tier, CallbackInfoReturnable<Boolean> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(false);
        }
    }
}
