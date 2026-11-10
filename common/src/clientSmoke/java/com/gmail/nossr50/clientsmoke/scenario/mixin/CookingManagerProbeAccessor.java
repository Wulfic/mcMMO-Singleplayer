package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.skills.cooking.CookingManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Cooking's hourly cap window (TODO.md §87.C6b call 4). The window lives in the player's manager and survives the
 * scenario reset, so every Cooking scenario closes it first; the cap scenario moves its stored start an hour back, as
 * §87.A M5 moves a stored cooldown, instead of waiting 72,000 ticks. Probe jars only.
 */
@Mixin(value = CookingManager.class, remap = false)
public interface CookingManagerProbeAccessor {

    @Accessor("cookWindowOpen")
    void mcmmoScenario$setCookWindowOpen(boolean open);

    @Accessor("cookWindowStartTick")
    void mcmmoScenario$setCookWindowStartTick(long tick);
}
