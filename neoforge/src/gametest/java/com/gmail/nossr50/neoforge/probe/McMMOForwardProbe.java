package com.gmail.nossr50.neoforge.probe;

import java.nio.file.Path;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The forward probe (TODO.md 85.G M13), gate 6's stand-in on NeoForge: on a real server it drives each of mcMMO's
 * server-side forwards and each neoforge-only mixin copy through vanilla's own code path with a FakePlayer, and
 * writes {@code PASS <n>} or {@code FAIL: <names>} to the file {@code -Dmcmmo.forwardProbe} names. Without that
 * property it does nothing. {@link ProbeRun} has the steps.
 */
@Mod("mcmmo_gametest")
public final class McMMOForwardProbe {

    static final Logger LOGGER = LoggerFactory.getLogger("mcmmo_gametest");

    public McMMOForwardProbe() {
        final String out = System.getProperty("mcmmo.forwardProbe");
        if (out == null || out.isBlank()) {
            LOGGER.info("mcMMO forward probe: inactive (no -Dmcmmo.forwardProbe)");
            return;
        }
        final ProbeRun run = new ProbeRun(Path.of(out));
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, event -> run.start(event.getServer()));
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, event -> run.tick());
        // HIGHEST, so these run before mcMMO's NORMAL listeners: the two cancel steps take NeoForge's cancel exits.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, PlayerInteractEvent.EntityInteract.class,
                run::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ArrowLooseEvent.class, run::onArrowLoose);
        NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, event -> run.writeVerdict());
        LOGGER.info("mcMMO forward probe: active, verdict to {}", out);
    }
}
