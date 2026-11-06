package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.skills.husbandry.HusbandryManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Opens a fresh breed award window (TODO.md §87.C5b, C5b-M8). The window lives in the player's manager and survives
 * the scenario reset, so a sweep of 26 breedings would hit the cap after 8; each breeding clears it first, and the cap
 * has its own scenario. Probe jars only.
 */
@Mixin(value = HusbandryManager.class, remap = false)
public interface HusbandryManagerProbeAccessor {

    @Accessor("breedWindowOpen")
    void mcmmoScenario$setBreedWindowOpen(boolean open);
}
