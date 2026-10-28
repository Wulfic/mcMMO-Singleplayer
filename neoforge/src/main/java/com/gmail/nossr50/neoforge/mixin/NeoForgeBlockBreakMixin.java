package com.gmail.nossr50.neoforge.mixin;

import com.gmail.nossr50.neoforge.NeoForgeBlockBreaks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.item.ItemStack;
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
 * mcMMO's before/after block-break hooks on NeoForge, at the two points Fabric API's
 * {@code ServerPlayerGameModeMixin} fires {@code PlayerBlockBreakEvents} (TODO.md 85.G point 1).
 *
 * <ul>
 *   <li><b>BEFORE</b>: the INVOKE of {@code Block.playerWillDestroy} in {@code destroyBlock}, Fabric API's own
 *       target, with the state and block entity as they stand there (nothing between the method's head and
 *       that call changes either). {@code false} makes {@code destroyBlock} return false, and vanilla's caller
 *       resends the block, as on Fabric.</li>
 *   <li><b>AFTER</b>: the INVOKE of {@code Block.destroy}. NeoForge moved that call out of {@code destroyBlock}
 *       into its patched {@code removeBlock} helper, which makes it only when the block really was removed, so
 *       this fires exactly where Fabric API's does: after removal, before {@code playerDestroy} drops the loot.
 *       The state is the helper's own, {@code playerWillDestroy}'s result, as Fabric API passes.</li>
 * </ul>
 *
 * <p>Fabric API reads the block entity at AFTER from a MixinExtras {@code @Local} by name. Local names are not a
 * contract on NeoForge, so BEFORE keeps it in a field instead; AFTER takes it and clears it.
 */
@Mixin(ServerPlayerGameMode.class)
abstract class NeoForgeBlockBreakMixin {

    @Shadow
    protected ServerLevel level;

    @Shadow
    @Final
    protected ServerPlayer player;

    @Unique
    private @Nullable BlockEntity mcmmo$breakingBlockEntity;

    // allow = 1 on both: one site each on every pin, measured with mixin-allow-audit.py --jar (TODO.md 85.G).
    @Inject(method = "destroyBlock", cancellable = true, allow = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/Block;playerWillDestroy(Lnet/minecraft/world/level/Level;"
                    + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;"
                    + "Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private void mcmmo$beforeBreak(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        final BlockState state = this.level.getBlockState(pos);
        final BlockEntity blockEntity = this.level.getBlockEntity(pos);
        if (!NeoForgeBlockBreaks.fireBefore(this.level, this.player, pos, state, blockEntity)) {
            this.mcmmo$breakingBlockEntity = null;
            cir.setReturnValue(false);
            return;
        }
        this.mcmmo$breakingBlockEntity = blockEntity;
    }

    @Inject(method = "removeBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;"
            + "ZLnet/minecraft/world/item/ItemStack;)Z", allow = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/Block;destroy(Lnet/minecraft/world/level/LevelAccessor;"
                    + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"))
    private void mcmmo$afterBreak(BlockPos pos, BlockState state, boolean canHarvest, ItemStack toolStack,
            CallbackInfoReturnable<Boolean> cir) {
        final BlockEntity blockEntity = this.mcmmo$breakingBlockEntity;
        this.mcmmo$breakingBlockEntity = null;
        NeoForgeBlockBreaks.fireAfter(this.level, this.player, pos, state, blockEntity);
    }
}
