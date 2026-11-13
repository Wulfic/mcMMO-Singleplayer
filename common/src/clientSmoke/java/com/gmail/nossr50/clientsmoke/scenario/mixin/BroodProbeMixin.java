package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.scenario.HusbandryHarvestScenarios;
import com.gmail.nossr50.mc.listeners.HusbandryListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Brood's pin on vanilla's own dice (TODO.md §87.E4b): {@code EggHatchMixin} hands mcMMO vanilla's {@code nextInt(8)} and
 * {@code nextInt(32)}, and a 0 there is vanilla hatching (or making four) by itself. While a Brood round pins them, the
 * roll mcMMO sees is a miss, so a chick, and four of them, can only be Brood's. Pinned at our own method's argument, a
 * common mixin on every loader, rather than at vanilla's call: a second injector on that expression would chain with
 * mcMMO's {@code @ModifyExpressionValue} in an order set by mixin priority. Probe jars only.
 */
@Mixin(value = HusbandryListener.class, remap = false)
abstract class BroodProbeMixin {

    @ModifyVariable(method = "onEggHatchRoll", at = @At("HEAD"), argsOnly = true)
    private static int mcmmoScenario$vanillaHatchRoll(int roll) {
        return HusbandryHarvestScenarios.vanillaEggRoll(roll);
    }

    @ModifyVariable(method = "onFullClutchRoll", at = @At("HEAD"), argsOnly = true)
    private static int mcmmoScenario$vanillaClutchRoll(int roll) {
        return HusbandryHarvestScenarios.vanillaEggRoll(roll);
    }
}
