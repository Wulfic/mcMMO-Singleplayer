package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.skills.movement.MovementManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Parkour's fall-XP cooldown (TODO.md §87.C7, C7-M3). It lives in the player's manager on the wall clock and survives
 * the scenario reset, so the fall scenario clears it first, as §87.A M5 moves a stored cooldown. Probe jars only.
 */
@Mixin(value = MovementManager.class, remap = false)
public interface MovementManagerProbeAccessor {

    @Accessor("rollXPCooldown")
    void mcmmoScenario$setRollXpCooldown(long cooldown);

    @Accessor("rollXPIntervalLengthen")
    void mcmmoScenario$setRollXpIntervalLengthen(long lengthen);
}
