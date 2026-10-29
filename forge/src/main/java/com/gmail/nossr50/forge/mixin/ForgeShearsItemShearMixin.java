package com.gmail.nossr50.forge.mixin;

import com.gmail.nossr50.mc.listeners.HusbandryListener;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.monster.skeleton.Bogged;
import net.minecraft.world.item.ShearsItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Common's {@code ShearableInteractMixin} on Forge 62 / 63 / 64, the 26.1.2 node only (TODO.md 85.H): that node drops
 * the common mixin ({@code forge_mixins_dropped}), and 26.2 / 26.3 drop this one ({@code forge_variants_dropped}), where
 * Forge shears in {@code mobInteract} again and the common mixin binds.
 *
 * <p>On 62 / 63 / 64 Forge turns the shearing in all four species' {@code mobInteract} off ({@code if (false && ...)},
 * so javac drops the branch and the common mixin has no site), and {@code ShearsItem.interactLivingEntity} shears any
 * {@code IForgeShearable} instead, then calls {@code stack.hurtAndBreak(1, player, slot)} once if anything dropped. That
 * call is where Fabric's {@code mobInteract} damages the shears, so the same handler runs here. Read from the patches
 * and bytecode of every pin, 2026-10-29. NeoForge does the same for three of the species
 * ({@code NeoForgeShearsItemShearMixin}); Forge also moves MushroomCow.
 *
 * <p>🔴 The species check is parity, not caution. This method shears every {@code IForgeShearable}, including other
 * mods' mobs. Fabric rolls for these four species only, so Forge does too.
 *
 * <p>It's still the player's own interaction: {@code Player.interactOn} reaches this through
 * {@code ItemStack.interactLivingEntity}, inside the HEAD/RETURN pair of {@code ForgePlayerEntityInteractMixin}, which
 * is what {@code onShearToolDamaged}'s identity check reads. The sheared entity is the only {@code LivingEntity}
 * parameter ({@code Player} is a different type), and MixinExtras' {@code @Local} refuses at apply time if that stops
 * being true.
 */
@Mixin(ShearsItem.class)
public abstract class ForgeShearsItemShearMixin {

    @ModifyArg(
            method = "interactLivingEntity(Lnet/minecraft/world/item/ItemStack;"
                    + "Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/LivingEntity;"
                    + "Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;", allow = 1,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/"
                            + "LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V"),
            index = 0)
    private int mcmmo$saveShearDurability(int damageAmount, @Local(argsOnly = true) LivingEntity sheared) {
        if (!(sheared instanceof Sheep || sheared instanceof SnowGolem || sheared instanceof Bogged
                || sheared instanceof MushroomCow)) {
            return damageAmount;
        }
        return HusbandryListener.onShearToolDamaged(sheared, damageAmount);
    }
}
