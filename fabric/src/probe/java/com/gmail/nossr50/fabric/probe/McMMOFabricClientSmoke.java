package com.gmail.nossr50.fabric.probe;

import com.gmail.nossr50.clientsmoke.ClientDriver;
import com.gmail.nossr50.clientsmoke.ClientSmoke;
import com.gmail.nossr50.clientsmoke.probe.ProbeRecorder;
import com.gmail.nossr50.mc.McMMOMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;

/**
 * Runs common's {@link ClientSmoke} (gate 14 on a real Fabric or Quilt install, TODO.md 85.F F.3b) when the harness
 * asks for it with {@code -Dmcmmo.clientSmoke}, or gate 15's scenarios with
 * {@code -Dmcmmo.scenarios} (TODO.md §87, {@link ClientDriver}). Fabric's client game test runs only from the
 * source tree, so this
 * feeds the smoke its ticks and screens beside the BUILT jar. The forward counts are {@link ProbeRecorder}:
 * {@code McMMOFabricProbeMixin} wraps every forward mcMMO registers. {@link McMMOFabricScreenCheck} is this loader's
 * screen check: mcMMO's FCAP settings screen (TODO.md 85.R-am, ruling 19).
 */
public final class McMMOFabricClientSmoke implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        // Unconditional: the probe's monster is registered on every run, and one in view with no renderer crashes.
        McMMOFabricProbeContentClient.register();
        ClientDriver.fromSystemProperties(ProbeRecorder::count, new McMMOFabricScreenCheck()).ifPresentOrElse(smoke -> {
            ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
                smoke.onScreenOpened(screen);
                ScreenEvents.remove(screen).register(smoke::onScreenClosed);
            });
            ClientTickEvents.END_CLIENT_TICK.register(smoke::tick);
        }, () -> McMMOMod.LOGGER.info("mcMMO client smoke: inactive (no {})", ClientDriver.properties()));
    }
}
