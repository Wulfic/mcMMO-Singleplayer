package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.probe.RecordingLoaderEvents;
import com.gmail.nossr50.mc.listeners.AthleteListener;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The unhooked control's reach into the hunger bar (TODO.md §87.E3b, E3b-M4). Athlete runs through the COMMON
 * {@code HungerManagerExhaustionMixin} into {@code AthleteListener}, not through a LoaderEvents forward, so the
 * recorder's control mode alone would leave it on; under the control every exhaustion is vanilla's. Probe jars only.
 */
@Mixin(value = AthleteListener.class, remap = false)
abstract class ControlAthleteProbeMixin {

    @Inject(method = "scaleExhaustion", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedAthlete(FoodData hungerManager, float exhaustion,
            CallbackInfoReturnable<Float> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(exhaustion);
        }
    }
}
