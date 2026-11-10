package com.gmail.nossr50.mc.mixin;

import com.gmail.nossr50.mc.listeners.BrewingIngredientSlotPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hands the brewing stand menu's ingredient slot its player, for {@code BrewingStandIngredientSlotMixin}
 * (TODO.md §87.C6c). Vanilla's ingredient slot is built with no reference to the menu or the player.
 *
 * <p>Only the four-argument constructor is hooked: the two-argument one (the client's) delegates to
 * it with a fresh container (javap, every 26.x version), so its TAIL runs for both.
 */
@Mixin(BrewingStandMenu.class)
public abstract class BrewingStandMenuMixin {

    @Shadow
    @Final
    private Slot ingredientSlot;

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;"
            + "Lnet/minecraft/world/Container;Lnet/minecraft/world/inventory/ContainerData;)V",
            allow = 1, at = @At("TAIL"))
    private void mcmmo$handIngredientSlotItsPlayer(int containerId, Inventory inventory,
            Container container, ContainerData data, CallbackInfo ci) {
        ((BrewingIngredientSlotPlayer) this.ingredientSlot).mcmmo$setPlayer(inventory.player);
    }
}
