package com.gmail.nossr50.fabric.probe;

import com.gmail.nossr50.clientsmoke.fixture.ProbeContent;
import com.gmail.nossr50.clientsmoke.fixture.ProbeContentClient;
import net.minecraft.client.renderer.entity.EntityRenderers;

/**
 * The client half of {@link McMMOFabricProbeContent}: the probe's monster renderer. Client entrypoint only. Vanilla's
 * {@code EntityRenderers.register}, which Fabric API's transitive access wideners open (its own
 * {@code EntityRendererRegistry} is deprecated in 0.161.0).
 */
final class McMMOFabricProbeContentClient {

    private McMMOFabricProbeContentClient() {
    }

    static void register() {
        EntityRenderers.register(ProbeContent.monster(), ProbeContentClient.monsterRenderer());
    }
}
