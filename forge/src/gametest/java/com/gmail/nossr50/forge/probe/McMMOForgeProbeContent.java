package com.gmail.nossr50.forge.probe;

import com.gmail.nossr50.clientsmoke.fixture.ProbeContent;
import com.gmail.nossr50.clientsmoke.probe.ProbeRun;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.RegisterEvent;

/**
 * Registers common's {@link ProbeContent} on Forge (TODO.md 88.C C.6), from the mod bus group's {@link RegisterEvent},
 * one registry per event; the monster's attributes from {@link EntityAttributeCreationEvent} (a static bus on
 * EventBus 7, measured on 66.1.0).
 */
final class McMMOForgeProbeContent {

    private McMMOForgeProbeContent() {
    }

    static void register(BusGroup modBusGroup) {
        RegisterEvent.getBus(modBusGroup).addListener(event -> {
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
        EntityAttributeCreationEvent.BUS.addListener(
                event -> event.put(ProbeContent.monster(), Zombie.createAttributes().build()));
    }
}
