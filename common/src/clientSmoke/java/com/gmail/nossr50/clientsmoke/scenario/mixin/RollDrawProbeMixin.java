package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.scenario.Rolls;
import com.gmail.nossr50.util.random.RollDraw;
import java.util.OptionalDouble;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hands mcMMO's roll the draw a scenario set ({@link Rolls}); the natural draw when none is set. Probe jars only. */
@Mixin(value = RollDraw.class, remap = false)
abstract class RollDrawProbeMixin {

    @Inject(method = "next()D", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$forcedDraw(CallbackInfoReturnable<Double> cir) {
        final OptionalDouble forced = Rolls.forcedDraw();
        if (forced.isPresent()) {
            cir.setReturnValue(forced.getAsDouble());
        }
    }
}
