package com.gmail.nossr50.neoforge.probe;

import com.gmail.nossr50.clientsmoke.probe.ProbeRun;
import java.nio.file.Path;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

/**
 * The forward probe (TODO.md 85.G M13), written as gate 6's stand-in on NeoForge (gate 6 deleted, §87.F): on a real
 * server it drives each of mcMMO's server-side forwards and each neoforge-only mixin copy through vanilla's own code path with a FakePlayer, and
 * writes {@code PASS <n>} or {@code FAIL: <names>} to the file {@code -Dmcmmo.forwardProbe} names. Without that
 * property it only registers the probe's modded content (TODO.md 88.C C.6, every run). Common's {@link ProbeRun} has
 * the steps (85.H ruling 9); this is NeoForge's adapter.
 */
@Mod("mcmmo_gametest")
public final class McMMOForwardProbe {

    static final Logger LOGGER = ProbeRun.LOGGER;

    public McMMOForwardProbe(IEventBus modBus) {
        // Every run of the probe, whatever it was started for (TODO.md 88.C C.6): content is all or nothing.
        McMMONeoForgeProbeContent.register(modBus);
        final String out = System.getProperty("mcmmo.forwardProbe");
        if (out == null || out.isBlank()) {
            LOGGER.info("mcMMO forward probe: inactive (no -Dmcmmo.forwardProbe)");
            return;
        }
        final ProbeRun run = new ProbeRun(Path.of(out), System.getProperty(ProbeRun.PHASE_PROPERTY),
                FakePlayerFactory::get);
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, event -> run.start(event.getServer()));
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, event -> run.tick());
        // HIGHEST, so these run before mcMMO's NORMAL listeners: the two cancel steps take NeoForge's cancel exits.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, PlayerInteractEvent.EntityInteract.class, event -> {
            if (run.cancelInteract(event.getTarget())) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ArrowLooseEvent.class, event -> {
            if (run.cancelArrow()) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, event -> run.writeVerdict());
        LOGGER.info("mcMMO forward probe: active, verdict to {}", out);
    }
}
