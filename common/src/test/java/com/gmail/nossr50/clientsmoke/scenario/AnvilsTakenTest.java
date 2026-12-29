package com.gmail.nossr50.clientsmoke.scenario;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.gmail.nossr50.util.McTestRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Gate 15's "the salvage took the item" (TODO.md §104 M5). 2.1.1's proof failed a correct salvage: the player already had
 * the 2 ingots it popped back in the empty hand. A salvage that keeps the item must still fail.
 */
class AnvilsTakenTest {

    @BeforeAll
    static void bootstrap() {
        McTestRegistries.bootstrap();
    }

    private static void taken(ItemStack hand) {
        Anvils.checkTaken(hand, "the sword", Items.IRON_SWORD, Items.IRON_INGOT);
    }

    @Test
    void anEmptyHandOrThePoppedYieldInItPasses() {
        assertDoesNotThrow(() -> taken(ItemStack.EMPTY));
        assertDoesNotThrow(() -> taken(new ItemStack(Items.IRON_INGOT, 2)));
    }

    @Test
    void aKeptItemOrAStrangerInTheHandFails() {
        assertThrows(Verdict.Failed.class, () -> taken(new ItemStack(Items.IRON_SWORD)));
        assertThrows(Verdict.Failed.class, () -> taken(new ItemStack(Items.DIAMOND)));
    }
}
