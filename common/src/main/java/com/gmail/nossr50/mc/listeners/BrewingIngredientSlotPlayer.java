package com.gmail.nossr50.mc.listeners;

import net.minecraft.world.entity.player.Player;

/**
 * Hands a brewing stand menu's ingredient slot the player who opened the menu, so the slot can ask
 * {@link AlchemyListener#mayPlaceByHand} at that player's Concoctions tier (TODO.md §87.C6c).
 *
 * <p>Implemented on vanilla's {@code BrewingStandMenu$IngredientsSlot} by
 * {@code BrewingStandIngredientSlotMixin}, and called by {@code BrewingStandMenuMixin} at the end of
 * the menu's constructor. It lives outside the mixin package because Mixin refuses to load a plain
 * class from there.
 */
public interface BrewingIngredientSlotPlayer {

    /** The player whose menu this slot belongs to. */
    void mcmmo$setPlayer(Player player);
}
