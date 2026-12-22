package com.gmail.nossr50.fabric.probe;

import com.gmail.nossr50.clientsmoke.fixture.ProbeContent;
import com.gmail.nossr50.clientsmoke.fixture.ProbeContentClient;
//? if >=26.4 {
/*import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;
*///?} else {
import net.minecraft.client.renderer.entity.EntityRenderers;
//?}

/**
 * The client half of {@link McMMOFabricProbeContent}: the probe's monster renderer. Client entrypoint only. Vanilla's
 * {@code EntityRenderers.register}, which Fabric API's transitive access wideners open (its own
 * {@code EntityRendererRegistry} is deprecated in 0.161.0).
 */
final class McMMOFabricProbeContentClient {

    private McMMOFabricProbeContentClient() {
    }

    static void register() {
        // 26.4 made entity renderers a client registry (BuiltInClientRegistries.ENTITY_RENDERER), keyed by the entity
        // type's id, which is what vanilla's own EntityRenderers.register does (javap, TODO.md §103).
        //? if >=26.4 {
        /*Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, ProbeContent.MONSTER, ProbeContentClient.monsterRenderer());
        *///?} else {
        EntityRenderers.register(ProbeContent.monster(), ProbeContentClient.monsterRenderer());
        //?}
    }
}
