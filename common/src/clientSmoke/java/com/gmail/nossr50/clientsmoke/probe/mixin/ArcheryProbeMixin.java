package com.gmail.nossr50.clientsmoke.probe.mixin;

import com.gmail.nossr50.clientsmoke.probe.ProbeRecorder;
import com.gmail.nossr50.skills.archery.Archery;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Counts the two handlers the loader's bow mixin calls, at HEAD and at every RETURN of the bow's release. */
@Mixin(value = Archery.class, remap = false)
abstract class ArcheryProbeMixin {

    @Inject(method = "beginBowShot", at = @At("HEAD"))
    private static void mcmmoProbe$begin(double drawForce, CallbackInfo ci) {
        ProbeRecorder.record("archery.beginBowShot");
    }

    @Inject(method = "endBowShot", at = @At("HEAD"))
    private static void mcmmoProbe$end(CallbackInfo ci) {
        ProbeRecorder.record("archery.endBowShot");
    }
}
