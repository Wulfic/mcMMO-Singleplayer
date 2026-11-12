package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.probe.RecordingLoaderEvents;
import com.gmail.nossr50.mc.listeners.FishingListener;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The unhooked control's reach into a reel (TODO.md §87.E3a). Shake, Ice Fishing, Master Angler's wait and the orb
 * boost run through the COMMON {@code FishingWaitTimeMixin} / {@code FishingBobberUseMixin} into
 * {@code FishingListener}, not through a LoaderEvents forward, so the recorder's control mode alone would leave them on
 * (the catch itself is cut by {@code FishingCatchProbeMixin}). Under the control the wait is vanilla's own draw of
 * vanilla's bounds and the orb is vanilla's. Probe jars only.
 */
@Mixin(value = FishingListener.class, remap = false)
abstract class ControlFishingProbeMixin {

    @Inject(method = "onEntityHooked", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedShake(FishingHook bobber, CallbackInfo ci) {
        if (RecordingLoaderEvents.controlActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "tryIceFishing", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedIce(FishingHook bobber, CallbackInfo ci) {
        if (RecordingLoaderEvents.controlActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "resolveWaitCountdown", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedWait(FishingHook bobber, RandomSource random, int vanillaMinWaitTicks,
            int vanillaMaxWaitTicks, int lureReductionTicks, CallbackInfoReturnable<Integer> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(Mth.nextInt(random, vanillaMinWaitTicks, vanillaMaxWaitTicks));
        }
    }

    @Inject(method = "boostVanillaXp", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedOrb(FishingHook bobber, int experience,
            CallbackInfoReturnable<Integer> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(experience);
        }
    }
}
