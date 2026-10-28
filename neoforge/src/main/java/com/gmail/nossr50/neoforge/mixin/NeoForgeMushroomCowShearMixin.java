package com.gmail.nossr50.neoforge.mixin;

import com.gmail.nossr50.mc.listeners.HusbandryListener;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Common's {@code ShearableInteractMixin} on NeoForge, MushroomCow's part (TODO.md 85.G ruling 9). NeoForge drops
 * the common mixin ({@code neoforge_mixins_dropped}). The reasoning is that class's javadoc. The handler is the
 * same, and {@code NeoForgeMixinVariantsTest} holds it equal.
 *
 * <p>Only MushroomCow, because it is the one species of the four whose {@code mobInteract} still shears on
 * NeoForge. Sheep, SnowGolem and Bogged read {@code if (false && itemStack.is(Items.SHEARS))} there (javac drops
 * the branch, so they have no site at all), and their shearing moved to {@code ShearsItem.interactLivingEntity}:
 * {@link NeoForgeShearsItemShearMixin}. Measured on all three nodes' patched jars, 2026-10-28.
 */
@Mixin(MushroomCow.class)
public abstract class NeoForgeMushroomCowShearMixin {

    @ModifyArg(
            method = "mobInteract(Lnet/minecraft/world/entity/player/Player;"
                    + "Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;", allow = 1,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/"
                            + "LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V"),
            index = 0)
    private int mcmmo$saveShearDurability(int damageAmount) {
        return HusbandryListener.onShearToolDamaged((LivingEntity) (Object) this, damageAmount);
    }
}
