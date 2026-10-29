package com.gmail.nossr50.forge.mixin;

import com.gmail.nossr50.forge.ForgeMixinHooks;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * mcMMO's before/after block-break hooks on Forge, at the two points Fabric API's {@code ServerPlayerGameModeMixin}
 * fires {@code PlayerBlockBreakEvents} (TODO.md 85.H ruling 6). Forge's {@code BreakEvent} fires at the head of
 * {@code destroyBlock}, before the game-master and {@code blockActionRestricted} checks, so it is not used.
 *
 * <ul>
 *   <li><b>BEFORE</b>: the INVOKE of {@code ServerPlayer.preventsBlockDrops} in {@code destroyBlock}, the first call
 *       after {@code blockActionRestricted} passes and before anything changes: Forge moved vanilla's
 *       {@code playerWillDestroy}, Fabric API's own target, into {@code onDestroyedByPlayer}, past this point. One
 *       site on every pin (62 to 66, read from bytecode 2026-10-29). {@code false} makes {@code destroyBlock} return
 *       false, and vanilla's caller resends the block, as on Fabric.</li>
 *   <li><b>AFTER</b>: the INVOKE of {@code Block.destroy} in Forge's private {@code removeBlock(BlockPos, boolean)},
 *       which makes it only when the block really was removed, on the creative and the survival path alike. The
 *       state is that helper's own, read before the removal.</li>
 * </ul>
 *
 * <p>⚠️ <b>A stated Forge-only difference</b> (TODO.md 85.H, session 48 ruling 2): Forge damages the tool
 * ({@code ItemStack.mineBlock}) BEFORE {@code removeBlock}, and vanilla after it, on every pin. So on the swing that
 * BREAKS the tool, the AFTER handlers see an empty main hand, and Tree Feller and the Giga Drill bonus don't fire on that
 * one block. {@code ForgeBreakOrderTest} pins the order.
 *
 * <p>The block entity is gone by AFTER, so BEFORE keeps it in a field; AFTER takes it and clears it.
 */
@Mixin(ServerPlayerGameMode.class)
abstract class ForgeBlockBreakMixin {

    @Shadow
    protected ServerLevel level;

    @Shadow
    @Final
    protected ServerPlayer player;

    @Unique
    private @Nullable BlockEntity mcmmo$breakingBlockEntity;

    @Inject(method = "destroyBlock", cancellable = true, allow = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;preventsBlockDrops()Z"))
    private void mcmmo$beforeBreak(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        final BlockState state = this.level.getBlockState(pos);
        final BlockEntity blockEntity = this.level.getBlockEntity(pos);
        if (!ForgeMixinHooks.fireBeforeBreak(this.level, this.player, pos, state, blockEntity)) {
            this.mcmmo$breakingBlockEntity = null;
            cir.setReturnValue(false);
            return;
        }
        this.mcmmo$breakingBlockEntity = blockEntity;
    }

    @Inject(method = "removeBlock(Lnet/minecraft/core/BlockPos;Z)Z", allow = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/Block;destroy(Lnet/minecraft/world/level/LevelAccessor;"
                    + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"))
    private void mcmmo$afterBreak(BlockPos pos, boolean canHarvest, CallbackInfoReturnable<Boolean> cir,
            @Local BlockState state) {
        final BlockEntity blockEntity = this.mcmmo$breakingBlockEntity;
        this.mcmmo$breakingBlockEntity = null;
        ForgeMixinHooks.fireAfterBreak(this.level, this.player, pos, state, blockEntity);
    }
}
