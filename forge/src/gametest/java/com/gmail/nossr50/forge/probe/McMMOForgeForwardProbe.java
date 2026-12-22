package com.gmail.nossr50.forge.probe;

import com.gmail.nossr50.clientsmoke.probe.ProbeRun;
import java.nio.file.Path;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * The forward probe on Forge (TODO.md 85.H H.2), written as gate 6's stand-in here (gate 6 deleted, §87.F): on a
 * real server it drives each of mcMMO's server-side forwards and each forge-only mixin copy through vanilla's own code path with a
 * {@link ProbePlayer}, and writes {@code PASS <n>} or {@code FAIL: <names>} to the file {@code -Dmcmmo.forwardProbe}
 * names. Without that property it only registers the probe's modded content (TODO.md 88.C C.6, every run). Common's
 * {@link ProbeRun} has the steps (ruling 9); this is Forge's adapter.
 */
@Mod("mcmmo_gametest")
public final class McMMOForgeForwardProbe {

    public McMMOForgeForwardProbe(FMLJavaModLoadingContext context) {
        // Every run of the probe, whatever it was started for (TODO.md 88.C C.6): content is all or nothing, and on a
        // client its monster's renderer with it (one in view with no renderer crashes).
        McMMOForgeProbeContent.register(context.getModBusGroup());
        // Gate 14's driver (H.3): Forge's @Mod has no dist, so the client half is started from here.
        if (FMLEnvironment.dist == Dist.CLIENT) {
            //? if >=26.4 {
            /*McMMOForgeProbeContentClient.register(context.getModBusGroup());
            *///?} else {
            McMMOForgeProbeContentClient.register();
            //?}
            McMMOForgeClientSmoke.init();
        }
        final String out = System.getProperty("mcmmo.forwardProbe");
        if (out == null || out.isBlank()) {
            ProbeRun.LOGGER.info("mcMMO forward probe: inactive (no -Dmcmmo.forwardProbe)");
            return;
        }
        final ProbeRun run = new ProbeRun(Path.of(out), System.getProperty(ProbeRun.PHASE_PROPERTY),
                ProbePlayer::create);
        ServerStartedEvent.BUS.addListener(event -> run.start(event.getServer()));
        TickEvent.ServerTickEvent.Post.BUS.addListener(event -> run.tick());
        // HIGHEST, so these run before mcMMO's NORMAL listeners: the two cancel steps take Forge's cancel exits. A
        // listener returning true cancels, and EventBus 7 then runs no later one (mcMMO's forward among them).
        PlayerInteractEvent.EntityInteractSpecific.BUS.addListener(Priority.HIGHEST, event -> {
            return run.cancelInteract(event.getTarget());
        });
        ArrowLooseEvent.BUS.addListener(Priority.HIGHEST, event -> {
            return run.cancelArrow();
        });
        ServerStoppedEvent.BUS.addListener(event -> run.writeVerdict());
        ProbeRun.LOGGER.info("mcMMO forward probe: active, verdict to {}", out);
    }
}
