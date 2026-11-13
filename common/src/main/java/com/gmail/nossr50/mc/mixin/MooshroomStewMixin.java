package com.gmail.nossr50.mc.mixin;

import com.gmail.nossr50.mc.listeners.HusbandryListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Husbandry's milk verb, mooshroom variant (Pass 2 stage 4): a bowl of stew out of a mooshroom.
 *
 * <p>The same verb as {@link CowMilkMixin} and it shares that one payout and that one per-animal
 * cooldown, so a mooshroom cannot be milked and then stewed for two awards in the same breath. Pricing
 * the soup differently would make the <em>variant</em> the thing this skill rewards rather than the
 * act of keeping the animal, which is the boundary rule the whole skill is organised around.
 *
 * <p>This needs its own mixin only because {@code MooshroomEntity} overrides {@code interactMob} to
 * add the bowl and flower routes before falling through to {@code super} — which is where the ordinary
 * bucket-milking still happens, so that half is already covered.
 *
 * <p><b>The flower route is deliberately not hooked.</b> Feeding a brown mooshroom a flower changes
 * which effects its stew will carry; it harvests nothing and produces nothing, so it is not a harvest
 * verb. It also lives on a different branch, so excluding it costs nothing.
 */
@Mixin(MushroomCow.class)
public abstract class MooshroomStewMixin {

    /**
     * Pay the milk verb for a bowl of stew, and let {@code Bountiful Harvest} hand over a second one.
     *
     * <p>Anchored on the four-argument {@code ItemUsage.exchangeStack} — a <em>different overload</em>
     * from the three-argument one the bucket path uses, which is what keeps the two hooks from
     * colliding on a mooshroom that inherits both paths.
     *
     * <p>A {@code @ModifyArg} on the filled stack (index 2), as in {@link CowMilkMixin} (TODO.md §87.E4b): vanilla
     * has already written a brown mooshroom's stew effects onto that stack, so the bonus copy carries them.
     */
    @ModifyArg(method = "mobInteract(Lnet/minecraft/world/entity/player/Player;"
            + "Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;", allow = 1,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemUtils;createFilledResult("
                            + "Lnet/minecraft/world/item/ItemStack;"
                            + "Lnet/minecraft/world/entity/player/Player;"
                            + "Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/item/ItemStack;"),
            index = 2)
    private ItemStack mcmmo$onStewed(ItemStack held, Player player, ItemStack filled, boolean preventDuplicates) {
        HusbandryListener.onMilked((Entity) (Object) this, player, filled);
        return filled;
    }
}
