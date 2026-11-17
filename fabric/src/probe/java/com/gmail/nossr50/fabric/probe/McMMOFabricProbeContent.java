package com.gmail.nossr50.fabric.probe;

import com.gmail.nossr50.clientsmoke.fixture.ProbeContent;
import com.gmail.nossr50.clientsmoke.probe.ProbeRun;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.monster.zombie.Zombie;

/**
 * Registers common's {@link ProbeContent} on Fabric and Quilt (TODO.md 88.C C.6): straight into the registries from
 * {@code onInitialize}, where they still take entries, in block, item, entity-type order.
 */
final class McMMOFabricProbeContent {

    private McMMOFabricProbeContent() {
    }

    static void register() {
        ProbeContent.blocks().forEach((id, block) -> Registry.register(BuiltInRegistries.BLOCK, id, block));
        ProbeContent.items().forEach((id, item) -> Registry.register(BuiltInRegistries.ITEM, id, item));
        Registry.register(BuiltInRegistries.ENTITY_TYPE, ProbeContent.MONSTER, ProbeContent.monster());
        FabricDefaultAttributeRegistry.register(ProbeContent.monster(), Zombie.createAttributes());
        ProbeRun.LOGGER.info("mcMMO probe content: registered {} blocks, {} items, 1 entity type under {}",
                ProbeContent.blocks().size(), ProbeContent.items().size(), ProbeContent.NAMESPACE);
    }
}
