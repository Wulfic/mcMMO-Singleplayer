package com.gmail.nossr50.forge.probe;

import com.gmail.nossr50.clientsmoke.fixture.ProbeContent;
import com.gmail.nossr50.clientsmoke.fixture.ProbeContentClient;
import net.minecraftforge.client.event.EntityRenderersEvent;

/** The client half of {@link McMMOForgeProbeContent}: the probe's monster renderer. Physical client only. */
final class McMMOForgeProbeContentClient {

    private McMMOForgeProbeContentClient() {
    }

    static void register() {
        EntityRenderersEvent.RegisterRenderers.BUS.addListener(
                event -> event.registerEntityRenderer(ProbeContent.monster(), ProbeContentClient.monsterRenderer()));
    }
}
