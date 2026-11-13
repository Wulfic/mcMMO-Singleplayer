package com.gmail.nossr50.clientsmoke.scenario.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * One scheduled task's runnable (TODO.md §87.D1), for {@link TickSchedulerProbeAccessor}'s entries. The entry class is
 * private, so it is named by string. Probe jars only.
 */
@Mixin(targets = "com.gmail.nossr50.platform.scheduler.TickScheduler$Entry", remap = false)
public interface TickSchedulerEntryProbeAccessor {

    @Accessor("task")
    Runnable mcmmoScenario$task();

    /** Ticks before the task runs (TODO.md §87.E6b: a Call of the Wild summon's lifespan, then moved to the next tick). */
    @Accessor("remaining")
    long mcmmoScenario$remaining();

    @Accessor("remaining")
    void mcmmoScenario$setRemaining(long remaining);
}
