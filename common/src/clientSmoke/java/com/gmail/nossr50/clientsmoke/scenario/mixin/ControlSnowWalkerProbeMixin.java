package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.probe.RecordingLoaderEvents;
import com.gmail.nossr50.mc.listeners.PlayerMovementTracker;
import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The unhooked control's reach into Snow Walker (TODO.md §87.E5b, E5b-M7). The end-tick sweep publishes who may walk on
 * powder snow, and the recorder passes that sweep through under the control (mcMMO's scheduler rides it); the COMMON
 * {@code PowderSnowBlockMixin} reads the published set on both sides. Under the control nobody is in it, so powder snow
 * is vanilla's. Probe jars only.
 */
@Mixin(value = PlayerMovementTracker.class, remap = false)
abstract class ControlSnowWalkerProbeMixin {

    @Inject(method = "canWalkOnPowderSnow", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedSnowWalker(UUID uuid, CallbackInfoReturnable<Boolean> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(false);
        }
    }
}
