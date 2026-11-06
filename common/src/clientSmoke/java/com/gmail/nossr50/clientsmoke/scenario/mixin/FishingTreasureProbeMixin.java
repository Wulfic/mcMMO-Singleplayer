package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.scenario.Rolls;
import com.gmail.nossr50.datatypes.treasure.FishingTreasure;
import com.gmail.nossr50.skills.fishing.FishingManager;
import java.util.Optional;
import java.util.function.IntUnaryOperator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Treasure Hunter's roll, pinned off while every roll is OFF (TODO.md §87.C5a, call 4). It draws from the JVM's own
 * random, not {@code RollDraw} (§87.A M1), and at any level a catch's XP fits in it has a tier of at least 1, so it
 * would add a treasure's XP to the catch's about one time in eleven (C5-M6). Treasure is 87.E's. Probe jars only.
 */
@Mixin(value = FishingManager.class, remap = false)
abstract class FishingTreasureProbeMixin {

    @Inject(method = "rollFishingTreasure", at = @At("HEAD"), cancellable = true)
    private void mcmmoScenario$noTreasure(double diceRoll, int luckOfTheSea, IntUnaryOperator bucketPicker,
            CallbackInfoReturnable<Optional<FishingTreasure>> cir) {
        if (Rolls.isOff()) {
            cir.setReturnValue(Optional.empty());
        }
    }
}
