package com.gmail.nossr50.forge.probe;

import com.gmail.nossr50.clientsmoke.fixture.ProbeContent;
import com.gmail.nossr50.clientsmoke.fixture.ProbeContentClient;
//? if >=26.4 {
/*import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.RegisterEvent;
*///?} else {
import net.minecraftforge.client.event.EntityRenderersEvent;
//?}

/** The client half of {@link McMMOForgeProbeContent}: the probe's monster renderer. Physical client only. */
final class McMMOForgeProbeContentClient {

    private McMMOForgeProbeContentClient() {
    }

    // 26.4 made entity renderers a client registry; Forge 68 posts RegisterEvent for it (GameData) and removed
    // RegisterRenderers. The key is the entity type's id, as vanilla's EntityRenderers (TODO.md §103).
    //? if >=26.4 {
    /*static void register(BusGroup modBusGroup) {
        RegisterEvent.getBus(modBusGroup).addListener(event -> {
            if (event.getRegistryKey().equals(ClientRegistries.ENTITY_RENDERER)) {
                event.register(ClientRegistries.ENTITY_RENDERER,
                        helper -> helper.register(ProbeContent.MONSTER, ProbeContentClient.monsterRenderer()));
            }
        });
    }
    *///?} else {
    static void register() {
        EntityRenderersEvent.RegisterRenderers.BUS.addListener(
                event -> event.registerEntityRenderer(ProbeContent.monster(), ProbeContentClient.monsterRenderer()));
    }
    //?}
}
