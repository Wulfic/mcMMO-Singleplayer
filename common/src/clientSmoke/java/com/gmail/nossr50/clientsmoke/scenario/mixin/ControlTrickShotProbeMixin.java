package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.probe.RecordingLoaderEvents;
import com.gmail.nossr50.skills.crossbows.CrossbowsManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The unhooked control's reach into Trick Shot (TODO.md §87.E8). The ricochet runs from the COMMON
 * {@code AbstractArrowTrickShotMixin}, not a LoaderEvents forward, so the recorder's control mode alone would leave it
 * on; under the control no bolt ricochets. Probe jars only.
 */
@Mixin(value = CrossbowsManager.class, remap = false)
abstract class ControlTrickShotProbeMixin {

    @Inject(method = "canTrickShot", at = @At("HEAD"), cancellable = true)
    private void mcmmoScenario$unhookedTrickShot(int bouncesSoFar, double incidenceRadians,
            CallbackInfoReturnable<Boolean> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(false);
        }
    }
}
