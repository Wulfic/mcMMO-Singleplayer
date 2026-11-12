package com.gmail.nossr50.clientsmoke.scenario.mixin;

import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * The hunger bar's exhaustion (TODO.md §87.E3b, E3b-M3): what Athlete scales is private with no getter, and its
 * setter is how a window starts from zero (same name and type on 26.1 and 26.3, javap). Probe jars only.
 */
@Mixin(FoodData.class)
public interface FoodDataProbeAccessor {

    @Accessor("exhaustionLevel")
    float mcmmoScenario$exhaustion();

    @Accessor("exhaustionLevel")
    void mcmmoScenario$setExhaustion(float exhaustion);
}
