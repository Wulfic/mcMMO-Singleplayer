package com.gmail.nossr50.clientsmoke.scenario;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * The vanilla part of this Minecraft's registries: what gate 15's registry-wide sweeps iterate (TODO.md 88.C C.6).
 *
 * <p>The probe registers modded content ({@code clientsmoke.fixture.ProbeContent}) on every run, and it is tagged like
 * vanilla's ({@code #minecraft:swords}, {@code #c:ores}, ...). A sweep that says "every sword this Minecraft tags" and
 * computes its expectation from a vanilla name or a vanilla config row would sweep it too and judge it by the wrong
 * rule. Modded content is the {@code compat.*} scenarios', each expectation stated there. {@code VanillaSweepRatchetTest}
 * fails on any registry iteration in this package that does not come through here.
 */
final class Vanilla {

    private Vanilla() {
    }

    /** Every {@code minecraft:} item, in registry order. */
    static List<Item> items() {
        return of(BuiltInRegistries.ITEM);
    }

    /** Every {@code minecraft:} block, in registry order. */
    static List<Block> blocks() {
        return of(BuiltInRegistries.BLOCK);
    }

    /** Every {@code minecraft:} entity type, in registry order. */
    static List<EntityType<?>> entityTypes() {
        return of(BuiltInRegistries.ENTITY_TYPE);
    }

    static boolean is(Identifier id) {
        return Identifier.DEFAULT_NAMESPACE.equals(id.getNamespace());
    }

    private static <T> List<T> of(Registry<T> registry) {
        final List<T> vanilla = new ArrayList<>();
        for (T entry : registry) {
            if (is(registry.getKey(entry))) {
                vanilla.add(entry);
            }
        }
        Verdict.require(!vanilla.isEmpty(), registry.key().identifier() + " has no minecraft: entry");
        return vanilla;
    }
}
