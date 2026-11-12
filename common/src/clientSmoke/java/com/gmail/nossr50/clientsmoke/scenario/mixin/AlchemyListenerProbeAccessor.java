package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.mc.listeners.AlchemyListener;
import java.util.Map;
import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Who owns each brewing stand (TODO.md §87.E2b). The map is cleared only when the server stops, and an earlier scenario
 * may have claimed a stand at the same position, so Catalysis's unowned twin is made unowned here, not assumed to be.
 * Probe jars only.
 */
@Mixin(value = AlchemyListener.class, remap = false)
public interface AlchemyListenerProbeAccessor {

    @Accessor("BREWING_STAND_OWNERS")
    static Map<Long, UUID> mcmmoScenario$owners() {
        throw new AssertionError("mixin accessor not applied");
    }
}
