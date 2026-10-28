package com.gmail.nossr50.neoforge.mixin;

import com.gmail.nossr50.mc.listeners.HusbandryListener;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.monster.skeleton.Bogged;
import net.minecraft.world.item.ShearsItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Common's {@code ShearableInteractMixin} on NeoForge, the part for Sheep, SnowGolem and Bogged (TODO.md 85.G
 * ruling 9). NeoForge moved their shearing out of {@code mobInteract} and into
 * {@code ShearsItem.interactLivingEntity}, which shears any {@code IShearable} and then calls
 * {@code stack.hurtAndBreak(1, player, slot)} once. That call is where Fabric's {@code mobInteract} damages the
 * shears, so the same handler runs here. {@link NeoForgeMushroomCowShearMixin} has the fourth species.
 *
 * <p>🔴 The species check is parity, not caution. This method shears every {@code IShearable}, including the
 * copper golem that common's javadoc deliberately leaves out, and other mods' mobs. Fabric rolls for these
 * three species only, so NeoForge does too.
 *
 * <p>It's still the player's own interaction: {@code Player.interactOn} reaches this through
 * {@code ItemStack.interactLivingEntity}, inside the HEAD/RETURN pair of
 * {@code NeoForgePlayerEntityInteractMixin}, which is what {@code onShearToolDamaged}'s identity check reads.
 * The sheared entity is the only {@code LivingEntity} parameter ({@code Player} is a different type), and
 * MixinExtras' {@code @Local} refuses at apply time if that stops being true.
 */
@Mixin(ShearsItem.class)
public abstract class NeoForgeShearsItemShearMixin {

    @ModifyArg(
            method = "interactLivingEntity(Lnet/minecraft/world/item/ItemStack;"
                    + "Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/LivingEntity;"
                    + "Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;", allow = 1,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/"
                            + "LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V"),
            index = 0)
    private int mcmmo$saveShearDurability(int damageAmount, @Local(argsOnly = true) LivingEntity sheared) {
        if (!(sheared instanceof Sheep || sheared instanceof SnowGolem || sheared instanceof Bogged)) {
            return damageAmount;
        }
        return HusbandryListener.onShearToolDamaged(sheared, damageAmount);
    }
}
