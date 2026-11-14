package com.gmail.nossr50.skills.alchemy;

import com.gmail.nossr50.config.skills.alchemy.PotionConfig;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.alchemy.AlchemyPotion;
import com.gmail.nossr50.datatypes.skills.alchemy.PotionStage;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.PlatformInventory;
import com.gmail.nossr50.platform.PlatformItem;
import com.gmail.nossr50.platform.Potions;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The brew-resolution half of mcMMO Alchemy (K7): given a brewing-stand inventory, decide whether a
 * configured mcMMO brew applies and, on completion, transform the input potions into their child
 * potions, consume one ingredient, and award the per-stage Alchemy XP.
 *
 * <p>Retargeted from the legacy Bukkit {@code AlchemyPotionBrewer} (which drove a Bukkit
 * {@code BrewerInventory} from a cancelled {@code BrewEvent} + a scheduler-driven
 * {@code AlchemyBrewTask}) onto the vanilla brewing-stand machinery. mcMMO's brewing tree includes
 * recipes vanilla does not know, so it must take over recipe recognition and the actual craft: the
 * {@code fabric/mixin/BrewingStandBlockEntityMixin} injects into the block entity's private
 * {@code canCraft}/{@code craft} statics, forcing {@code canCraft} true for a recognised mcMMO brew
 * (so vanilla still runs the fuel/timer/particles/GUI) and replacing {@code craft} with
 * {@link #finishBrewing}. {@code fabric/listeners/AlchemyListener} supplies the brewing player (owner)
 * for the XP award, and shortens the timer vanilla runs by the owner's Catalysis brew speed
 * ({@link CatalysisTimer}) — between them, that is the whole of the legacy {@code AlchemyBrewTask}.
 *
 * <p>The five brewing-stand slots follow vanilla's layout: three potion bottles (0–2), the ingredient
 * ({@link #INGREDIENT_SLOT} = 3), and the blaze-powder fuel (4). All logic here operates on a
 * {@link PlatformInventory} <em>view</em> of the block entity's own slot list — the same list vanilla
 * mutates — so a transformation here is the brew, exactly as before Phase 2 slice 5 sealed this file
 * off the raw {@code DefaultedList<ItemStack>}.
 *
 * <p><b>Concoctions tiers.</b> Every check here takes the Concoctions tier it is judged at: an
 * ingredient counts only if {@code potions.yml} lists it at that tier or below (the tiers cascade). The
 * caller resolves the tier ({@code AlchemyListener#tierOf}): the stand owner's rank for a brew, tier 1
 * when the stand has no owner (legacy {@code AlchemyBrewCheckTask}). An ingredient above the tier is
 * simply not an mcMMO brew, so a recipe vanilla knows (phantom membrane, rabbit foot) is left to
 * vanilla's own craft and pays no XP (owner ruling, TODO.md §87.C6c).
 *
 * <p><b>Deferred vs legacy:</b> custom potion display (name/lore/colour), cosmetically, in
 * {@link AlchemyPotion}.
 */
public final class AlchemyPotionBrewer {

    /** Ingredient slot in a vanilla brewing-stand inventory (bottles are 0–2, fuel is 4). */
    public static final int INGREDIENT_SLOT = 3;

    private static final int[] BOTTLE_SLOTS = {0, 1, 2};

    private AlchemyPotionBrewer() {
    }

    /**
     * Whether automation (a hopper, a dropper, a loader's item handler: anything that asks the stand's
     * {@code canPlaceItem}) is refused {@code slot} by config.yml's {@code Prevent_Hopper_Transfer_*}
     * switches (TODO.md §87.E9). Ingredients shuts the ingredient slot, Bottles the three bottle slots;
     * the fuel slot is never shut.
     *
     * <p>⚠️ By <b>slot</b>, where legacy refused by <b>item</b>: its {@code InventoryMoveItemEvent}
     * handler counted every non-potion as an "ingredient", so its Ingredients switch also starved the
     * stand of blaze-powder fuel and glass bottles. Neither is what the key names.
     *
     * @param slot the stand slot asked about
     * @param preventIngredients {@code Skills.Alchemy.Prevent_Hopper_Transfer_Ingredients}
     * @param preventBottles {@code Skills.Alchemy.Prevent_Hopper_Transfer_Bottles}
     * @return whether the placement must be refused whatever the item
     */
    public static boolean hopperRefuses(int slot, boolean preventIngredients, boolean preventBottles) {
        if (slot == INGREDIENT_SLOT) {
            return preventIngredients;
        }
        for (int bottleSlot : BOTTLE_SLOTS) {
            if (slot == bottleSlot) {
                return preventBottles;
            }
        }
        return false;
    }

    /** Whether the item is absent (null / empty). */
    public static boolean isEmpty(@Nullable PlatformItem item) {
        return item == null || item.isEmpty();
    }

    /**
     * Whether the ingredient is a Concoctions ingredient at {@code tier} or below. A no-op
     * ({@code false}) when {@link PotionConfig} is not loaded (no world session), so vanilla brewing
     * is untouched.
     *
     * @param tier the Concoctions tier to judge at, 1..8 (out of range reads as tier 1, as legacy)
     */
    public static boolean isValidIngredient(@Nullable PlatformItem ingredient, int tier) {
        if (isEmpty(ingredient)) {
            return false;
        }
        final PotionConfig config = McMMOMod.getPotionConfig();
        if (config == null) {
            return false;
        }
        for (PlatformItem candidate : config.getIngredients(tier)) {
            if (ingredient.matchesItemAndComponents(candidate)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether the brewing stand's contents form a valid mcMMO brew: the ingredient slot holds a
     * recognised Concoctions ingredient and at least one bottle is a configured potion that has a
     * child transition for that ingredient. This is what the {@code canCraft} injection forces true
     * (and what {@link #finishBrewing} re-checks before taking over the craft), so the two stay
     * consistent across the brew, as long as both are asked at the same tier.
     *
     * @param slots the brewing-stand inventory (vanilla's 5-slot list)
     * @param tier  the Concoctions tier the brew is judged at (the stand owner's, or 1)
     */
    public static boolean isValidBrew(@NotNull PlatformInventory slots, int tier) {
        final PotionConfig config = McMMOMod.getPotionConfig();
        if (config == null) {
            return false;
        }
        final PlatformItem ingredient = slots.get(INGREDIENT_SLOT);
        if (!isValidIngredient(ingredient, tier)) {
            return false; // fast path: no valid ingredient → not our brew, skip the potion scan.
        }
        for (int slot : BOTTLE_SLOTS) {
            final PlatformItem bottle = slots.get(slot);
            if (isEmpty(bottle) || Potions.isGlassBottle(bottle)) {
                continue;
            }
            final AlchemyPotion potion = config.getPotion(bottle);
            if (potion != null && potion.getChild(ingredient) != null) {
                return true;
            }
        }
        return false;
    }

    /**
     * Complete an mcMMO brew (the {@code craft} replacement): for every bottle that has a child
     * transition for the ingredient, replace it with the child potion; consume one ingredient; and,
     * when a brewing player is known, award the per-stage Alchemy XP. Port of legacy
     * {@code AlchemyPotionBrewer.finishBrewing} operating on the vanilla inventory list.
     *
     * <p>Unlike legacy (which bailed when the player was {@code null}), an unattended brew — e.g. a
     * hopper-fed stand the player never opened — still completes at tier 1, so custom potions are not
     * left stuck mid-brew; it simply earns no XP. XP is awarded per transformed bottle (amount 1
     * each), matching legacy.
     *
     * @param slots     the brewing-stand inventory to mutate in place
     * @param mmoPlayer the brewing player for the XP award, or {@code null} for an unattended brew
     * @param tier      the Concoctions tier the brew is judged at; an ingredient above it brews nothing
     */
    public static void finishBrewing(@NotNull PlatformInventory slots,
            @Nullable McMMOPlayer mmoPlayer, int tier) {
        final PotionConfig config = McMMOMod.getPotionConfig();
        if (config == null) {
            return;
        }
        final PlatformItem ingredient = slots.get(INGREDIENT_SLOT);
        if (!isValidIngredient(ingredient, tier)) {
            return;
        }

        boolean brewedAny = false;
        for (int slot : BOTTLE_SLOTS) {
            final PlatformItem bottle = slots.get(slot);
            if (isEmpty(bottle) || Potions.isGlassBottle(bottle)
                    || !config.isValidPotion(bottle)) {
                continue;
            }

            final AlchemyPotion input = config.getPotion(bottle);
            final AlchemyPotion output = input == null ? null : input.getChild(ingredient);
            if (output == null) {
                continue;
            }

            slots.set(slot, output.toItem(bottle.getAmount()));
            brewedAny = true;

            if (mmoPlayer != null) {
                final PotionStage potionStage = PotionStage.getPotionStage(input, output);
                final AlchemyManager alchemyManager = mmoPlayer.getAlchemyManager();
                if (alchemyManager != null) {
                    alchemyManager.handlePotionBrewSuccesses(potionStage, 1);
                }
            }
        }

        // Only consume the ingredient if something actually brewed (mirrors the canCraft gate).
        if (brewedAny) {
            consumeIngredient(slots);
        }
    }

    /** Remove one ingredient from the ingredient slot (legacy {@code removeIngredient}). */
    private static void consumeIngredient(@NotNull PlatformInventory slots) {
        final PlatformItem ingredient = slots.get(INGREDIENT_SLOT);
        if (isEmpty(ingredient)) {
            return;
        }
        if (ingredient.getAmount() <= 1) {
            slots.clear(INGREDIENT_SLOT);
        } else {
            ingredient.decrement(1);
        }
    }
}
