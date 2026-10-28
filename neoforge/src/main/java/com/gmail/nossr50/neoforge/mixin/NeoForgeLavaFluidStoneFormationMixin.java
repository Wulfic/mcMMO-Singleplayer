package com.gmail.nossr50.neoforge.mixin;

import com.gmail.nossr50.platform.BlockUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.LavaFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Common's {@code LavaFluidStoneFormationMixin} on NeoForge, which drops it ({@code neoforge_mixins_dropped},
 * TODO.md 85.G ruling 7). The reasoning is that class's javadoc. The handler is the same, and
 * {@code NeoForgeMixinVariantsTest} holds them equal.
 *
 * <p>The only difference is the target. NeoForge places the stone through
 * {@code level.setBlock(pos, EventHooks.fireFluidPlaceBlockEvent(...), 3)} on every node, measured on all three
 * patched jars. Vanilla 26.3 calls {@code setBlockAndUpdate} there instead, which NeoForge's 26.3 has zero of, so
 * common's 26.3 target would bind nothing. {@code allow = 1} keeps the sibling's guard: exactly one such call.
 */
@Mixin(LavaFluid.class)
public abstract class NeoForgeLavaFluidStoneFormationMixin {

    @Inject(
            method = "spreadTo(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;"
                    + "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;"
                    + "Lnet/minecraft/world/level/material/FluidState;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/LevelAccessor;setBlock"
                            + "(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"),
            allow = 1)
    private void mcmmo$onLavaFormedStone(LevelAccessor world, BlockPos pos, BlockState state,
            Direction direction, FluidState fluidState, CallbackInfo ci) {
        if (world instanceof ServerLevel serverWorld) {
            BlockUtils.markLavaFormed(serverWorld, pos, Blocks.STONE);
        }
    }
}
