package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.probe.RecordingLoaderEvents;
import com.gmail.nossr50.platform.SkillAttributeService;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * The unhooked control's reach into mcMMO's attribute modifiers (TODO.md §87.E5a): Fleet Footed (land and water),
 * Padfoot and Iron Skin are written every tick by the end-tick sweep, which the recorder passes through under the
 * control (mcMMO's scheduler rides it too). Under the control every write is 0, which removes the modifier, so every
 * attribute is vanilla's. Probe jars only.
 */
@Mixin(value = SkillAttributeService.class, remap = false)
abstract class ControlAttributeProbeMixin {

    @ModifyVariable(method = "set", at = @At("HEAD"), argsOnly = true)
    private static double mcmmoScenario$unhookedAttribute(double amount) {
        return RecordingLoaderEvents.controlActive() ? 0.0D : amount;
    }
}
