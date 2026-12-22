package com.gmail.nossr50.platform;

import java.util.Collections;
import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * Adapter over a world position, replacing {@code org.bukkit.block.Block} (~55 refs, 87
 * {@code getType()} calls — the heaviest block surface). Bukkit's {@code Block} is location-bound
 * (knows its world + coordinates), whereas Yarn splits identity ({@link Block}), snapshot
 * ({@link BlockState}) and location ({@link BlockPos}). This wrapper re-bundles them as
 * {@code (World, BlockPos)} so ported code keeps the Bukkit mental model.
 *
 * <p>Grounded in mined usage: getType/setType, getState, getRelative, getX/Y/Z, getWorld,
 * getDrops. Bukkit {@code getType()} returned a {@code Material}; here use {@link #getBlock()}
 * / {@link #getTypeId()} and compare against {@link Materials} lookups.
 */
public final class PlatformBlock {

    private final Level world;
    private final BlockPos pos;

    public PlatformBlock(@NotNull Level world, @NotNull BlockPos pos) {
        this.world = world;
        this.pos = pos;
    }

    public @NotNull Level getWorld() {
        return world;
    }

    public @NotNull BlockPos getPos() {
        return pos;
    }

    public int getX() {
        return pos.getX();
    }

    public int getY() {
        return pos.getY();
    }

    public int getZ() {
        return pos.getZ();
    }

    // --- Type / state (Bukkit getType / getState / getBlockData) -------------

    /** Live {@link BlockState} at this position (Bukkit {@code getBlockData}/{@code getState}). */
    public @NotNull BlockState getState() {
        return world.getBlockState(pos);
    }

    /** The block identity at this position (Bukkit {@code getType()} intent). */
    public @NotNull Block getBlock() {
        return getState().getBlock();
    }

    /** Registry id of the current block, e.g. {@code minecraft:stone}. */
    public @NotNull Identifier getTypeId() {
        return BuiltInRegistries.BLOCK.getKey(getBlock());
    }

    public boolean isAir() {
        return getState().isAir();
    }

    /** Bukkit {@code setType(Material)}: set to a block's default state. */
    public void setType(@NotNull Block block) {
        world.setBlockAndUpdate(pos, block.defaultBlockState());
    }

    /** Bukkit {@code setBlockData(BlockData)}: set to a specific state. */
    public void setState(@NotNull BlockState state) {
        world.setBlockAndUpdate(pos, state);
    }

    // --- Navigation (Bukkit getRelative) ------------------------------------

    public @NotNull PlatformBlock getRelative(@NotNull Direction direction) {
        return new PlatformBlock(world, pos.relative(direction));
    }

    public @NotNull PlatformBlock getRelative(@NotNull Direction direction, int distance) {
        return new PlatformBlock(world, pos.relative(direction, distance));
    }

    // --- Drops (Bukkit getDrops) --------------------------------------------

    /**
     * Items this block would drop if broken now. Requires a server world (drops are
     * server-authoritative); returns empty on the logical client.
     */
    public @NotNull List<ItemStack> getDrops() {
        if (!(world instanceof ServerLevel serverWorld)) {
            return Collections.emptyList();
        }
        final BlockEntity blockEntity = world.getBlockEntity(pos);
        // 26.4 removed the 4-argument getDrops; on 26.3 it was the 6-argument one with no entity and an empty tool
        // (javap of both bodies), which is what this passes.
        //? if >=26.4 {
        /*return Block.getDrops(getState(), serverWorld, pos, blockEntity, null, ItemStack.EMPTY);
        *///?} else {
        return Block.getDrops(getState(), serverWorld, pos, blockEntity);
        //?}
    }
}
