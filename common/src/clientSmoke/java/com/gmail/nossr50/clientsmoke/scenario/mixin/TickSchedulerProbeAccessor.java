package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.platform.scheduler.TickScheduler;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * mcMMO's scheduled tasks (TODO.md §87.D1). A scenario that ends early leaves its {@code ToolLowerTask} and
 * {@code AbilityDisableTask} scheduled, and they act on the next scenario's tool and ability; a reset cannot cancel
 * them, and their delay is exactly what a mutation changes, so the only honest wait is for none to be left. Each
 * element is a {@code TickScheduler$Entry}: read its task through {@link TickSchedulerEntryProbeAccessor}. Probe jars
 * only.
 */
@Mixin(value = TickScheduler.class, remap = false)
public interface TickSchedulerProbeAccessor {

    @Accessor("active")
    List<?> mcmmoScenario$active();

    /** Tasks scheduled while the pump was running, merged into {@link #mcmmoScenario$active} after it. */
    @Accessor("pending")
    List<?> mcmmoScenario$pending();
}
