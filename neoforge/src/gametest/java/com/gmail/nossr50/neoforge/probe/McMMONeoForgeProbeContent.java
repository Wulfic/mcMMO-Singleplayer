package com.gmail.nossr50.neoforge.probe;

import com.gmail.nossr50.clientsmoke.fixture.ProbeContent;
import com.gmail.nossr50.clientsmoke.probe.ProbeRun;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Registers common's {@link ProbeContent} on NeoForge (TODO.md 88.C C.6), from the mod bus's {@link RegisterEvent},
 * one registry per event; the monster's attributes from {@link EntityAttributeCreationEvent}.
 */
final class McMMONeoForgeProbeContent {

    private McMMONeoForgeProbeContent() {
    }

    static void register(IEventBus modBus) {
        modBus.addListener(RegisterEvent.class, event -> {
            if (event.getRegistryKey().equals(Registries.BLOCK)) {
                event.register(Registries.BLOCK, helper -> ProbeContent.blocks().forEach(helper::register));
            } else if (event.getRegistryKey().equals(Registries.ITEM)) {
                event.register(Registries.ITEM, helper -> ProbeContent.items().forEach(helper::register));
                ProbeRun.LOGGER.info("mcMMO probe content: registered {} blocks, {} items under {}",
                        ProbeContent.blocks().size(), ProbeContent.items().size(), ProbeContent.NAMESPACE);
            } else if (event.getRegistryKey().equals(Registries.ENTITY_TYPE)) {
                event.register(Registries.ENTITY_TYPE, helper -> helper.register(ProbeContent.MONSTER,
                        ProbeContent.monster()));
                ProbeRun.LOGGER.info("mcMMO probe content: registered 1 entity type under {}", ProbeContent.NAMESPACE);
            }
        });
        modBus.addListener(EntityAttributeCreationEvent.class,
                event -> event.put(ProbeContent.monster(), Zombie.createAttributes().build()));
    }
}
