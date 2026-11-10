package com.gmail.nossr50.clientsmoke.scenario.mixin;

import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * A furnace's burn time for the fuel it last lit (TODO.md §87.C6b, C6b-M1): {@code litTotalTime} is what Fuel
 * Efficiency multiplies, private with no getter, the same name and type on every 26.x version (javap, all five).
 * Probe jars only.
 */
@Mixin(AbstractFurnaceBlockEntity.class)
public interface FurnaceProbeAccessor {

    @Accessor("litTotalTime")
    int mcmmoScenario$litTotalTime();
}
