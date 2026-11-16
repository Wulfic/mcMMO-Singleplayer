package com.gmail.nossr50.platform;

import com.gmail.nossr50.util.text.RegistryKeys;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/**
 * The table key of a block, item or entity type: {@link RegistryKeys#key} over its registry id (TODO.md §88.C C-D4).
 * A vanilla id keys by its path ({@code oak_log}), any other namespace by its whole id ({@code othermod:ruby_ore}).
 *
 * <p>🔑 Every lookup into a table mcMMO keys on a registry id goes through here. Never {@code getKey(x).getPath()}:
 * that strips the namespace and lets another mod's {@code diamond_ore} pay vanilla's row.
 * {@code RegistryKeyRatchetTest} fails on a new one.
 */
public final class McKeys {

    private McKeys() {}

    public static @NotNull String of(@NotNull Identifier id) {
        return RegistryKeys.key(id.toString());
    }

    public static @NotNull String of(@NotNull Block block) {
        return of(BuiltInRegistries.BLOCK.getKey(block));
    }

    public static @NotNull String of(@NotNull BlockState state) {
        return of(state.getBlock());
    }

    public static @NotNull String of(@NotNull Item item) {
        return of(BuiltInRegistries.ITEM.getKey(item));
    }

    /** An empty stack is {@code minecraft:air}, key {@code air}, which is in no tool / armor / repair table. */
    public static @NotNull String of(@NotNull ItemStack stack) {
        return of(stack.getItem());
    }

    public static @NotNull String of(@NotNull EntityType<?> type) {
        return of(BuiltInRegistries.ENTITY_TYPE.getKey(type));
    }
}
