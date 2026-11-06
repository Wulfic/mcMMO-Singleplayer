package com.gmail.nossr50.mc.mixin;

import com.gmail.nossr50.mc.listeners.HusbandryListener;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DriedGhastBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Husbandry's ghastling hooks (TODO.md §87.C5b, owner ruling 1): who placed a dried ghast block, and the ghastling it
 * hatches, so the ghastling's growing up pays the raise verb to its placer.
 *
 * <p>A happy ghast never breeds (its {@code canFallInLove} is a constant false on every 26.x version, measured), so
 * the breeding seam never marks a ghastling. These are the only two points that see one being made by a player:
 * {@code setPlacedBy} is where vanilla hands a block its placer (a dispenser passes none), and
 * {@code spawnGhastling} is the one method that creates a ghastling from the block, called from
 * {@code tickWaterlogged} once the block is fully hydrated. Both are declared on {@code DriedGhastBlock} itself on
 * every 26.x version, and the hatch adds the ghastling with exactly one {@code addFreshEntity}.
 */
@Mixin(DriedGhastBlock.class)
public abstract class DriedGhastBlockMixin {

    @Inject(method = "setPlacedBy", allow = 1, at = @At("TAIL"))
    private void mcmmo$onPlaced(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack,
            CallbackInfo ci) {
        HusbandryListener.onDriedGhastPlaced(level, pos, placer);
    }

    @ModifyArg(method = "spawnGhastling", allow = 1,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private Entity mcmmo$onHatched(Entity ghastling, @Local(argsOnly = true) ServerLevel level,
            @Local(argsOnly = true) BlockPos pos) {
        HusbandryListener.onGhastlingHatched(level, pos, ghastling);
        return ghastling;
    }
}
