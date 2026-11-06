package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.scenario.Ranged;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The draw the server counted when a player let go of a bow (TODO.md §87.C4, decision 2), so a bow scenario scores the
 * force from vanilla's own figure rather than from the ticks the client held the key (the two can differ by a tick).
 * Vanilla's input, read where mcMMO's own bow mixin reads it, and recorded apart from mcMMO's stamp, so the scenario
 * never grades mcMMO with mcMMO's number. Probe jars only.
 */
@Mixin(BowItem.class)
abstract class BowDrawProbeMixin {

    @Inject(method = "releaseUsing(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;"
            + "Lnet/minecraft/world/entity/LivingEntity;I)Z", at = @At("HEAD"))
    private void mcmmoScenario$recordDraw(ItemStack stack, Level level, LivingEntity user, int remainingUseTicks,
            CallbackInfoReturnable<Boolean> cir) {
        if (user instanceof Player && !level.isClientSide()) {
            Ranged.recordBowDraw(((BowItem) (Object) this).getUseDuration(stack, user) - remainingUseTicks);
        }
    }
}
