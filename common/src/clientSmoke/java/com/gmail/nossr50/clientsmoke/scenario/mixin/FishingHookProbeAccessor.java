package com.gmail.nossr50.clientsmoke.scenario.mixin;

import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * A hook's bite (TODO.md §87.C5a, C5-M7): {@code nibble} counts down the ticks a fish is on the line, and is private
 * with no getter (the same name and type on every 26.x version, javap 26.1 and 26.3). Probe jars only.
 */
@Mixin(FishingHook.class)
public interface FishingHookProbeAccessor {

    @Accessor("nibble")
    int mcmmoScenario$nibble();

    /** The countdown Master Angler shortens (TODO.md §87.E3a, E3-M2): same name and type on 26.1, 26.2 and 26.3. */
    @Accessor("timeUntilLured")
    int mcmmoScenario$timeUntilLured();
}
