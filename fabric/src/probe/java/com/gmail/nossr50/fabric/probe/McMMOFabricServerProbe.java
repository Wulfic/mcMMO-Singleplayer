package com.gmail.nossr50.fabric.probe;

import com.gmail.nossr50.clientsmoke.probe.ProbeRun;
import java.nio.file.Path;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/**
 * The server half of the probe (TODO.md 85.R-am M26 part B): on a real Fabric or Quilt server it runs common's
 * {@link ProbeRun} in its persistence scope, so {@code boot-check --probe} can stamp mcMMO's two entity markers in
 * boot 1 and read them back in boot 2. That is the only check that Fabric API's persistent attachments write them
 * into the save. Without {@code -Dmcmmo.forwardProbe} it only registers the probe's modded content (TODO.md 88.C C.6,
 * every run), so the client smoke's runs are otherwise untouched.
 * Fabric's forward paths are not driven here: ruling 3 left them to gate 6 (carpet), and since TODO.md §87.F they are
 * gate 15's (a real client, a real player).
 */
public final class McMMOFabricServerProbe implements ModInitializer {

    @Override
    public void onInitialize() {
        // Every run of the probe, whatever it was started for (TODO.md 88.C C.6): content is all or nothing.
        McMMOFabricProbeContent.register();
        final String out = System.getProperty("mcmmo.forwardProbe");
        if (out == null || out.isBlank()) {
            ProbeRun.LOGGER.info("mcMMO forward probe: inactive (no -Dmcmmo.forwardProbe)");
            return;
        }
        final ProbeRun run = ProbeRun.persistenceOnly(Path.of(out), System.getProperty(ProbeRun.PHASE_PROPERTY));
        ServerLifecycleEvents.SERVER_STARTED.register(run::start);
        ServerTickEvents.END_SERVER_TICK.register(server -> run.tick());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> run.writeVerdict());
        ProbeRun.LOGGER.info("mcMMO forward probe: active, verdict to {}", out);
    }
}
