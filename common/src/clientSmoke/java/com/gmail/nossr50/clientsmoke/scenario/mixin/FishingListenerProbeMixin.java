package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.scenario.Fishing;
import com.gmail.nossr50.mc.listeners.FishingListener;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fishing's two readings a scenario cannot take off the world alone (TODO.md §87.E3a). (1) The wait mcMMO hands vanilla
 * is drawn by the bobber's own random inside mcMMO's bounds; both of {@code resolveWaitCountdown}'s draws (vanilla's
 * bounds, Master Angler's) go through {@link Fishing#waitDraw}, which pins them to a bound on request, so the countdown
 * a hook stores IS a bound. (2) The orb {@code boostVanillaXp} was handed and what it returned, at every return. Probe
 * jars only.
 */
@Mixin(value = FishingListener.class, remap = false)
abstract class FishingListenerProbeMixin {

    @Redirect(method = "resolveWaitCountdown", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/Mth;nextInt(Lnet/minecraft/util/RandomSource;II)I"), require = 2, allow = 2)
    private static int mcmmoScenario$pinnedWait(RandomSource random, int min, int max) {
        return Fishing.waitDraw(random, min, max);
    }

    @Inject(method = "boostVanillaXp", at = @At("RETURN"))
    private static void mcmmoScenario$boosted(FishingHook bobber, int experience,
            CallbackInfoReturnable<Integer> cir) {
        Fishing.boosted(experience, cir.getReturnValue());
    }
}
