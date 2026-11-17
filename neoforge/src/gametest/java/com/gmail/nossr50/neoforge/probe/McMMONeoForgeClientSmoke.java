package com.gmail.nossr50.neoforge.probe;

import com.gmail.nossr50.clientsmoke.ClientDriver;
import com.gmail.nossr50.clientsmoke.ClientSmoke;
import com.gmail.nossr50.clientsmoke.probe.ProbeRecorder;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Runs common's {@link ClientSmoke} (gate 14 on NeoForge, TODO.md 85.G M14) when the harness asks for it with
 * {@code -Dmcmmo.clientSmoke}, or gate 15's scenarios with {@code -Dmcmmo.scenarios} (TODO.md §87,
 * {@link ClientDriver}). NeoForge has no client game-test API, so this feeds the smoke its ticks and screens.
 * The forward counts are the probe's {@link ProbeRecorder}: {@code McMMONeoForgeProbeMixin} wraps every forward in
 * this jar, client or server. {@link McMMONeoForgeScreenCheck} is this loader's screen check: mcMMO's settings screen
 * (TODO.md 85.R-am.2).
 *
 * <p>A screen is reported when it OPENS ({@code ScreenEvent.Opening}, which {@code setScreen} posts for every screen
 * it shows, before {@code init}), not after its init: {@code Init.Post} fires on a screen's FIRST init only, so the
 * title screen shown again after the settings screen went unreported, and a screen opened inside another's
 * {@code init} (NeoForge's settings screen opening its own section list) posted its {@code Init.Post} BEFORE its
 * parent's (both read in 26.3.0.99's patched sources; M26 gate 14 failed on it, x5). LOWEST, so it is the screen
 * that actually opens after any other listener replaced it; a cancelled open is not delivered at all.
 */
@Mod(value = "mcmmo_gametest", dist = Dist.CLIENT)
public final class McMMONeoForgeClientSmoke {

    public McMMONeoForgeClientSmoke(IEventBus modBus) {
        // Unconditional: the probe's monster is registered on every run, and one in view with no renderer crashes.
        McMMONeoForgeProbeContentClient.register(modBus);
        ClientDriver.fromSystemProperties(ProbeRecorder::count, new McMMONeoForgeScreenCheck()).ifPresentOrElse(smoke -> {
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ScreenEvent.Opening.class,
                    event -> smoke.onScreenOpened(event.getNewScreen()));
            NeoForge.EVENT_BUS.addListener(ScreenEvent.Closing.class, event -> smoke.onScreenClosed(event.getScreen()));
            NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> smoke.tick(Minecraft.getInstance()));
        }, () -> McMMOForwardProbe.LOGGER.info("mcMMO client smoke: inactive (no {})", ClientDriver.properties()));
    }
}
