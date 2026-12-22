package com.gmail.nossr50.neoforge.probe;

import com.gmail.nossr50.clientsmoke.fixture.ProbeContent;
import com.gmail.nossr50.clientsmoke.fixture.ProbeContentClient;
import net.neoforged.bus.api.IEventBus;
//? if >=26.4 {
/*import net.minecraft.client.core.registries.ClientRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
*///?} else {
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
//?}

/** The client half of {@link McMMONeoForgeProbeContent}: the probe's monster renderer. Physical client only. */
final class McMMONeoForgeProbeContentClient {

    private McMMONeoForgeProbeContentClient() {
    }

    static void register(IEventBus modBus) {
        // 26.4 made entity renderers a client registry; NeoForge posts RegisterEvent for it (ClientRegistryManager)
        // and removed RegisterRenderers. The key is the entity type's id, as vanilla's EntityRenderers (TODO.md §103).
        //? if >=26.4 {
        /*modBus.addListener(RegisterEvent.class, event -> {
            if (event.getRegistryKey().equals(ClientRegistries.ENTITY_RENDERER)) {
                event.register(ClientRegistries.ENTITY_RENDERER,
                        helper -> helper.register(ProbeContent.MONSTER, ProbeContentClient.monsterRenderer()));
            }
        });
        *///?} else {
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class,
                event -> event.registerEntityRenderer(ProbeContent.monster(), ProbeContentClient.monsterRenderer()));
        //?}
    }
}
