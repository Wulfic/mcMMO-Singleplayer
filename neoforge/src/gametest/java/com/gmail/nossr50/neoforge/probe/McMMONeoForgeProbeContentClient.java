package com.gmail.nossr50.neoforge.probe;

import com.gmail.nossr50.clientsmoke.fixture.ProbeContent;
import com.gmail.nossr50.clientsmoke.fixture.ProbeContentClient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The client half of {@link McMMONeoForgeProbeContent}: the probe's monster renderer. Physical client only. */
final class McMMONeoForgeProbeContentClient {

    private McMMONeoForgeProbeContentClient() {
    }

    static void register(IEventBus modBus) {
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class,
                event -> event.registerEntityRenderer(ProbeContent.monster(), ProbeContentClient.monsterRenderer()));
    }
}
