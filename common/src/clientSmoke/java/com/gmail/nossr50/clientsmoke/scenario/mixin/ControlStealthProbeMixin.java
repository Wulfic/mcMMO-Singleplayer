package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.probe.RecordingLoaderEvents;
import com.gmail.nossr50.skills.stealth.StealthManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The unhooked control's reach into sneak XP (TODO.md §87.C7, call 5): the same end-tick sweep as travel, so the same
 * cut. Probe jars only.
 */
@Mixin(value = StealthManager.class, remap = false)
abstract class ControlStealthProbeMixin {

    @Inject(method = "onSneakTick", at = @At("HEAD"), cancellable = true)
    private void mcmmoScenario$unhookedSneak(double distance, CallbackInfoReturnable<Float> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(0F);
        }
    }
}
