package com.gmail.nossr50.forge.mixin;

import com.gmail.nossr50.skills.archery.Archery;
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
 * Common's {@code BowShootMixin} on Forge, which drops it ({@code forge_mixins_dropped}, TODO.md 85.H). The reasoning is
 * that class's javadoc. The handlers are the same, and {@code ForgeMixinVariantsTest} holds them equal.
 *
 * <p>The only difference is {@code allow = 5} at RETURN. Forge adds a fifth exit, the ArrowLooseEvent's cancel
 * ({@code if (timeHeld < 0) return false;}), on every pin (62 to 66, read from the patches 2026-10-29), the same exit
 * NeoForge adds. It must clear the force like every other exit. Under common's {@code allow = 4}, Mixin refuses the
 * class at load.
 */
@Mixin(BowItem.class)
public abstract class ForgeBowShootMixin {

    @Inject(
            method = "releaseUsing(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;"
                    + "Lnet/minecraft/world/entity/LivingEntity;I)Z", allow = 1,
            at = @At("HEAD"))
    private void mcmmo$captureBowForce(ItemStack stack, Level world, LivingEntity user,
            int remainingUseTicks, CallbackInfoReturnable<Boolean> cir) {
        if (!(user instanceof Player)) {
            return;
        }
        final BowItem bow = (BowItem) (Object) this;
        final int useTicks = bow.getUseDuration(stack, user) - remainingUseTicks;
        Archery.beginBowShot(BowItem.getPowerForTime(useTicks));
    }

    @Inject(
            method = "releaseUsing(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;"
                    + "Lnet/minecraft/world/entity/LivingEntity;I)Z", allow = 5,
            at = @At("RETURN"))
    private void mcmmo$clearBowForce(ItemStack stack, Level world, LivingEntity user,
            int remainingUseTicks, CallbackInfoReturnable<Boolean> cir) {
        Archery.endBowShot();
    }
}
