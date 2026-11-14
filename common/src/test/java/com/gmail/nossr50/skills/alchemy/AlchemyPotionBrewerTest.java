package com.gmail.nossr50.skills.alchemy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.gmail.nossr50.config.GeneralConfig;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.config.skills.alchemy.PotionConfig;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.alchemy.AlchemyPotion;
import com.gmail.nossr50.datatypes.skills.alchemy.PotionStage;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.PlatformInventory;
import com.gmail.nossr50.platform.PlatformItem;
import com.gmail.nossr50.util.McTestRegistries;
import java.nio.file.Path;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.NonNullList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Exercises {@link AlchemyPotionBrewer} — the K7 brew-resolution + inventory-mutation core — against
 * the real bundled {@code potions.yml}. Like {@code PotionConfigTest} this resolves potions/ingredients
 * against the live registries, so it runs under the {@code fabric-loader-junit} ("Knot") harness.
 *
 * <p>Uses the shipped {@code AWKWARD + SUGAR → SWIFTNESS} transition (a stage-2 brew), the same
 * recipe {@code PotionConfigTest} pins, and drives it through a hand-built 5-slot brewing-stand
 * inventory (bottles 0–2, ingredient 3, fuel 4) exactly as the vanilla {@code craft} mixin would.
 */
class AlchemyPotionBrewerTest {

    private static final int TIER_1 = 1;
    private static final int TIER_8 = 8;

    @BeforeAll
    static void bootstrap() {
        McTestRegistries.bootstrap();
    }

    private PotionConfig potionConfig;

    @BeforeEach
    void setUp(@TempDir Path dir) {
        McMMOMod.setGeneralConfig(new GeneralConfig(dir));
        McMMOMod.setExperienceConfig(new ExperienceConfig(dir));
        potionConfig = new PotionConfig(dir);
        McMMOMod.setPotionConfig(potionConfig);
    }

    @AfterEach
    void tearDown() {
        McMMOMod.setPotionConfig(null);
        McMMOMod.setExperienceConfig(null);
        McMMOMod.setGeneralConfig(null);
    }

    /**
     * A 5-slot brewing stand: an Awkward potion in bottle slot 0 and {@code ingredient} in slot 3.
     *
     * <p>Built as a real {@link DefaultedList} and handed over as a {@link PlatformInventory} view,
     * exactly as {@code AlchemyListener} wraps the block entity's own slot list — so the tests still
     * assert against the underlying vanilla stacks the mixin would see.
     */
    private NonNullList<ItemStack> awkwardStandWith(ItemStack ingredient) {
        final AlchemyPotion awkward = potionConfig.getPotion("POTION_OF_AWKWARD");
        assertNotNull(awkward, "POTION_OF_AWKWARD is in the bundled tree");
        final NonNullList<ItemStack> slots = NonNullList.withSize(5, ItemStack.EMPTY);
        slots.set(0, awkward.toItem(1).unwrap());
        slots.set(AlchemyPotionBrewer.INGREDIENT_SLOT, ingredient);
        return slots;
    }

    /** The brewing-stand view the production path operates on. */
    private static PlatformInventory view(NonNullList<ItemStack> slots) {
        return new PlatformInventory(slots);
    }

    @Test
    void isValidBrewRecognisesAConfiguredTransition() {
        assertTrue(AlchemyPotionBrewer.isValidBrew(view(awkwardStandWith(new ItemStack(Items.SUGAR))), TIER_1),
                "Awkward + Sugar is a shipped brew");
    }

    @Test
    void isValidBrewRejectsANonIngredient() {
        assertFalse(AlchemyPotionBrewer.isValidBrew(view(awkwardStandWith(new ItemStack(Items.DIRT))), TIER_8),
                "dirt is not a brewing ingredient");
    }

    @Test
    void isValidBrewRejectsAnEmptyIngredientSlot() {
        assertFalse(AlchemyPotionBrewer.isValidBrew(view(awkwardStandWith(ItemStack.EMPTY)), TIER_8),
                "no ingredient → not a brew");
    }

    @Test
    void finishBrewingTransformsTheBottleAndConsumesTheIngredient() {
        final NonNullList<ItemStack> slots = awkwardStandWith(new ItemStack(Items.SUGAR));

        AlchemyPotionBrewer.finishBrewing(view(slots), null, TIER_1); // unattended → tier 1, no XP.

        final AlchemyPotion brewed = potionConfig.getPotion(new PlatformItem(slots.get(0)));
        assertNotNull(brewed, "the brewed bottle is still a recognised potion");
        assertEquals("POTION_OF_SWIFTNESS", brewed.getPotionConfigName(),
                "Awkward brewed into Swiftness");
        assertTrue(slots.get(AlchemyPotionBrewer.INGREDIENT_SLOT).isEmpty(),
                "the single sugar was consumed");
    }

    @Test
    void finishBrewingDecrementsAStackedIngredient() {
        final NonNullList<ItemStack> slots = awkwardStandWith(new ItemStack(Items.SUGAR, 2));

        AlchemyPotionBrewer.finishBrewing(view(slots), null, TIER_1);

        final ItemStack ingredient = slots.get(AlchemyPotionBrewer.INGREDIENT_SLOT);
        assertTrue(ingredient.is(Items.SUGAR), "the ingredient stack survives");
        assertEquals(1, ingredient.getCount(), "exactly one sugar consumed");
    }

    @Test
    void finishBrewingLeavesTheStandUntouchedForANonIngredient() {
        final NonNullList<ItemStack> slots = awkwardStandWith(new ItemStack(Items.DIRT));

        AlchemyPotionBrewer.finishBrewing(view(slots), null, TIER_1);

        assertEquals("POTION_OF_AWKWARD", potionConfig.getPotion(new PlatformItem(slots.get(0))).getPotionConfigName(),
                "the potion is unchanged when the ingredient is not a valid brew");
        assertTrue(slots.get(AlchemyPotionBrewer.INGREDIENT_SLOT).is(Items.DIRT),
                "the non-ingredient is not consumed");
    }

    @Test
    void finishBrewingAwardsTheStageXpToTheBrewer() {
        final NonNullList<ItemStack> slots = awkwardStandWith(new ItemStack(Items.SUGAR));

        final McMMOPlayer mmoPlayer = mock(McMMOPlayer.class);
        final AlchemyManager alchemyManager = mock(AlchemyManager.class);
        when(mmoPlayer.getAlchemyManager()).thenReturn(alchemyManager);

        AlchemyPotionBrewer.finishBrewing(view(slots), mmoPlayer, TIER_1);

        // Awkward → Swiftness is a stage-2 brew (see PotionConfigTest); one bottle → amount 1.
        verify(alchemyManager).handlePotionBrewSuccesses(PotionStage.TWO, 1);
    }

    @Test
    void finishBrewingAwardsNoXpForANonBrew() {
        final NonNullList<ItemStack> slots = awkwardStandWith(new ItemStack(Items.DIRT));

        final McMMOPlayer mmoPlayer = mock(McMMOPlayer.class);

        AlchemyPotionBrewer.finishBrewing(view(slots), mmoPlayer, TIER_1);

        verifyNoInteractions(mmoPlayer);
    }

    // --- Concoctions tiers (TODO.md §87.C6c): potions.yml puts CARROT in tier 2 and GOLDEN_APPLE in
    // tier 8, and the tiers cascade. Each case has both sides, so a gate that is always open or always
    // shut fails one of them.

    @Test
    void anIngredientCountsOnlyFromItsOwnTier() {
        final NonNullList<ItemStack> slots = awkwardStandWith(new ItemStack(Items.CARROT));
        assertFalse(AlchemyPotionBrewer.isValidBrew(view(slots), TIER_1),
                "Awkward + Carrot is a tier-2 brew: no brew at tier 1");
        assertTrue(AlchemyPotionBrewer.isValidBrew(view(slots), 2),
                "Awkward + Carrot brews at tier 2");
    }

    @Test
    void theTiersCascade() {
        assertTrue(AlchemyPotionBrewer.isValidBrew(view(awkwardStandWith(new ItemStack(Items.SUGAR))), TIER_8),
                "a tier-1 ingredient still brews at tier 8");
        assertFalse(AlchemyPotionBrewer.isValidBrew(view(awkwardStandWith(new ItemStack(Items.GOLDEN_APPLE))), 7),
                "the tier-8 golden apple is no brew at tier 7");
        assertTrue(AlchemyPotionBrewer.isValidBrew(view(awkwardStandWith(new ItemStack(Items.GOLDEN_APPLE))), TIER_8),
                "the golden apple brews at tier 8");
    }

    @Test
    void anOutOfRangeTierReadsAsTierOne() {
        // Legacy PotionConfig.getIngredients: anything but 2..8 is tier 1.
        assertTrue(AlchemyPotionBrewer.isValidIngredient(new PlatformItem(new ItemStack(Items.SUGAR)), 0),
                "tier 0 still has the tier-1 ingredients");
        assertFalse(AlchemyPotionBrewer.isValidIngredient(new PlatformItem(new ItemStack(Items.CARROT)), 0),
                "tier 0 has nothing above tier 1");
    }

    @Test
    void finishBrewingBelowTheIngredientsTierTouchesNothingAndPaysNothing() {
        final NonNullList<ItemStack> slots = awkwardStandWith(new ItemStack(Items.GOLDEN_APPLE));
        final McMMOPlayer mmoPlayer = mock(McMMOPlayer.class);

        AlchemyPotionBrewer.finishBrewing(view(slots), mmoPlayer, 7);

        assertEquals("POTION_OF_AWKWARD", potionConfig.getPotion(new PlatformItem(slots.get(0))).getPotionConfigName(),
                "an above-tier ingredient brews nothing");
        assertTrue(slots.get(AlchemyPotionBrewer.INGREDIENT_SLOT).is(Items.GOLDEN_APPLE),
                "the above-tier ingredient is not consumed");
        verifyNoInteractions(mmoPlayer);
    }

    @Test
    void finishBrewingAtTheIngredientsTierBrewsAndPays() {
        final NonNullList<ItemStack> slots = awkwardStandWith(new ItemStack(Items.GOLDEN_APPLE));
        final McMMOPlayer mmoPlayer = mock(McMMOPlayer.class);
        final AlchemyManager alchemyManager = mock(AlchemyManager.class);
        when(mmoPlayer.getAlchemyManager()).thenReturn(alchemyManager);

        AlchemyPotionBrewer.finishBrewing(view(slots), mmoPlayer, TIER_8);

        assertEquals("POTION_OF_RESISTANCE", potionConfig.getPotion(new PlatformItem(slots.get(0))).getPotionConfigName(),
                "Awkward + Golden Apple brews Resistance at tier 8");
        assertTrue(slots.get(AlchemyPotionBrewer.INGREDIENT_SLOT).isEmpty(), "the golden apple was consumed");
        verify(alchemyManager).handlePotionBrewSuccesses(PotionStage.TWO, 1);
    }

    // --- Prevent_Hopper_Transfer_* by slot (TODO.md §87.E9, E9-M6) -----------------------------

    @Test
    void hopperRefusesShutsOnlyTheSlotEachSwitchNames() {
        for (int slot = 0; slot < 5; slot++) {
            assertFalse(AlchemyPotionBrewer.hopperRefuses(slot, false, false),
                    "both switches off (the shipped default): slot " + slot + " must stay open");
        }
        assertTrue(AlchemyPotionBrewer.hopperRefuses(AlchemyPotionBrewer.INGREDIENT_SLOT, true, false));
        for (int bottle = 0; bottle < 3; bottle++) {
            assertFalse(AlchemyPotionBrewer.hopperRefuses(bottle, true, false),
                    "Ingredients must not shut bottle slot " + bottle);
            assertTrue(AlchemyPotionBrewer.hopperRefuses(bottle, false, true),
                    "Bottles must shut bottle slot " + bottle);
        }
        assertFalse(AlchemyPotionBrewer.hopperRefuses(AlchemyPotionBrewer.INGREDIENT_SLOT, false, true),
                "Bottles must not shut the ingredient slot");
        // Legacy refused every non-potion item under Ingredients, blaze powder included: the fuel
        // slot is never shut here, by either switch.
        assertFalse(AlchemyPotionBrewer.hopperRefuses(4, true, true), "the fuel slot is never shut");
    }
}
