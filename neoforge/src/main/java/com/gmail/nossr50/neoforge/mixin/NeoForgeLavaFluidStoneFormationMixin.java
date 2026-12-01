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
 * <p>The only difference is the target. NeoForge places the stone with the result of
 * {@code EventHooks.fireFluidPlaceBlockEvent(...)}, and which call takes it depends on the NeoForge BUILD, not only
 * on the Minecraft version (measured from each build's patched {@code LavaFluid.spreadTo}, TODO.md §98):
 * <ul>
 *   <li>{@code LevelAccessor.setBlock(pos, state, 3)}: 26.1.0.19-beta, 26.1.1.15-beta, 26.1.2.124 and .130,
 *       26.2.0.93 and .95, 26.3.0.99;</li>
 *   <li>{@code LevelAccessor.setBlockAndUpdate(pos, state)}: 26.3.0.118, inside the 26.3 node's declared range.</li>
 * </ul>
 * So the injector names both, and {@code allow = 1} keeps the sibling's guard: exactly one of them, in total, on
 * any build. With the first form only, 26.3.0.118 bound nothing and the server never started. Common's own target
 * ({@code ServerLevel.setBlockAndUpdate}, vanilla 26.3's owner) matches neither NeoForge form.
 */
@Mixin(LavaFluid.class)
public abstract class NeoForgeLavaFluidStoneFormationMixin {

    @Inject(
            method = "spreadTo(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;"
                    + "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;"
                    + "Lnet/minecraft/world/level/material/FluidState;)V",
            at = {
                @At(
                        value = "INVOKE",
                        target = "Lnet/minecraft/world/level/LevelAccessor;setBlock"
                                + "(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"),
                @At(
                        value = "INVOKE",
                        target = "Lnet/minecraft/world/level/LevelAccessor;setBlockAndUpdate"
                                + "(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z")
            },
            allow = 1)
    private void mcmmo$onLavaFormedStone(LevelAccessor world, BlockPos pos, BlockState state,
            Direction direction, FluidState fluidState, CallbackInfo ci) {
        if (world instanceof ServerLevel serverWorld) {
            BlockUtils.markLavaFormed(serverWorld, pos, Blocks.STONE);
        }
    }
}
