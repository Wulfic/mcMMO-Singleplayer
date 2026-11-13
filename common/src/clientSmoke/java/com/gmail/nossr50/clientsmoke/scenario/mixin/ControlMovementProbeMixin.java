package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.probe.RecordingLoaderEvents;
import com.gmail.nossr50.clientsmoke.scenario.TravelXp;
import com.gmail.nossr50.skills.movement.Medium;
import com.gmail.nossr50.skills.movement.MovementManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The unhooked control's reach into travel XP (TODO.md §87.C7, C7-M4 and call 5). The recorder passes the end-tick
 * forward through under the control, because mcMMO's scheduler rides it too, so the movement tracker still runs: travel
 * pays nothing here instead. Fall XP needs no seam (it rides allowDamage, which the control cuts). The same cut serves
 * {@link TravelXp}: a scenario scoring a level-scaled perk holds its level still (§87.E5a). Probe jars only.
 */
@Mixin(value = MovementManager.class, remap = false)
abstract class ControlMovementProbeMixin {

    @Inject(method = "onMovementTick", at = @At("HEAD"), cancellable = true)
    private void mcmmoScenario$unhookedTravel(Medium medium, double distance, CallbackInfoReturnable<Float> cir) {
        if (RecordingLoaderEvents.controlActive() || TravelXp.frozen()) {
            cir.setReturnValue(0F);
        }
    }

    /** Lead Lungs (§87.E5a): the same sweep, so the same cut: vanilla's drain alone. */
    @Inject(method = "consumeLeadLungsAirTopUp", at = @At("HEAD"), cancellable = true)
    private void mcmmoScenario$unhookedLeadLungs(CallbackInfoReturnable<Integer> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(0);
        }
    }

    /** Solar Wings (§87.E5a): the same sweep, so the same cut: no repair. */
    @Inject(method = "getSolarWingsRepairAmount", at = @At("HEAD"), cancellable = true)
    private void mcmmoScenario$unhookedSolarWings(boolean grounded, CallbackInfoReturnable<Integer> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(0);
        }
    }
}
