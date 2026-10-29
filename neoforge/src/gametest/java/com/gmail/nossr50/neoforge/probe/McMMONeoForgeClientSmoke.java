package com.gmail.nossr50.neoforge.probe;

import com.gmail.nossr50.clientsmoke.ClientSmoke;
import com.gmail.nossr50.clientsmoke.probe.ProbeRecorder;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Runs common's {@link ClientSmoke} (gate 14 on NeoForge, TODO.md 85.G M14) when the harness asks for it with
 * {@code -Dmcmmo.clientSmoke}. NeoForge has no client game-test API, so this feeds the smoke its ticks and screens.
 * The forward counts are the probe's {@link ProbeRecorder}: {@code McMMONeoForgeProbeMixin} wraps every forward in
 * this jar, client or server.
 */
@Mod(value = "mcmmo_gametest", dist = Dist.CLIENT)
public final class McMMONeoForgeClientSmoke {

    public McMMONeoForgeClientSmoke() {
        ClientSmoke.fromSystemProperty(ProbeRecorder::count).ifPresentOrElse(smoke -> {
            NeoForge.EVENT_BUS.addListener(ScreenEvent.Init.Post.class, event -> smoke.onScreenOpened(event.getScreen()));
            NeoForge.EVENT_BUS.addListener(ScreenEvent.Closing.class, event -> smoke.onScreenClosed(event.getScreen()));
            NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> smoke.tick(Minecraft.getInstance()));
        }, () -> McMMOForwardProbe.LOGGER.info("mcMMO client smoke: inactive (no -D{})", ClientSmoke.PROPERTY));
    }
}
