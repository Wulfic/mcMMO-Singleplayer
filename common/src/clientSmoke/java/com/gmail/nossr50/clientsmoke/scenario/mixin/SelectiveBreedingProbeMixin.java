package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.scenario.HusbandryBreedScenarios;
import com.gmail.nossr50.skills.husbandry.HusbandryManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Selective Breeding's one reading a scenario cannot take off the foal alone (TODO.md §87.E4a, E4-M4): the roll vanilla
 * made for each of the three attributes, before mcMMO biased it. The foal shows only the result. Probe jars only.
 */
@Mixin(value = HusbandryManager.class, remap = false)
abstract class SelectiveBreedingProbeMixin {

    @Inject(method = "applyStatBias", at = @At("RETURN"))
    private void mcmmoScenario$biased(double rolled, double min, double max, CallbackInfoReturnable<Double> cir) {
        HusbandryBreedScenarios.biased(rolled, min, max, cir.getReturnValue());
    }
}
