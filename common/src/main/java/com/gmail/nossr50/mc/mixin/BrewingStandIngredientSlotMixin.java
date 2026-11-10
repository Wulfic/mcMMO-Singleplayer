package com.gmail.nossr50.mc.mixin;

import com.gmail.nossr50.mc.listeners.AlchemyListener;
import com.gmail.nossr50.mc.listeners.BrewingIngredientSlotPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets a player put an mcMMO Concoctions ingredient in a brewing stand's ingredient slot by hand
 * (owner ruling 4, TODO.md §87.C6c).
 *
 * <p>Vanilla's slot accepts only what vanilla brews with ({@code PotionBrewing#isIngredient}, a
 * {@code RecipePropertySet} from 26.3; NeoForge and Forge keep the same call), so mcMMO's own
 * ingredients (carrot, quartz, apple, golden apple, …) could never go in. One HEAD hook covers every
 * route a player has: a click and a right-click ask {@code mayPlace} directly, and a shift-click's
 * {@code quickMoveStack} asks it before {@code moveItemStackTo}, which asks it again (javap, every
 * 26.x version).
 *
 * <p>A {@code true} only widens: an item mcMMO does not accept at the player's tier falls through to
 * vanilla's own answer, so every vanilla ingredient still goes in. The player arrives from the menu's
 * constructor ({@code BrewingStandMenuMixin}); the decision is the server's, see
 * {@link AlchemyListener#mayPlaceByHand}.
 */
@Mixin(targets = "net.minecraft.world.inventory.BrewingStandMenu$IngredientsSlot")
public abstract class BrewingStandIngredientSlotMixin implements BrewingIngredientSlotPlayer {

    /** The player whose menu holds this slot; {@code null} until the menu's constructor ends. */
    @Unique
    private Player mcmmo$player;

    @Override
    public void mcmmo$setPlayer(Player player) {
        this.mcmmo$player = player;
    }

    @Inject(method = "mayPlace", allow = 1, at = @At("HEAD"), cancellable = true)
    private void mcmmo$acceptMcMMOIngredientByHand(ItemStack stack,
            CallbackInfoReturnable<Boolean> cir) {
        if (AlchemyListener.mayPlaceByHand(mcmmo$player, stack)) {
            cir.setReturnValue(true);
        }
    }
}
