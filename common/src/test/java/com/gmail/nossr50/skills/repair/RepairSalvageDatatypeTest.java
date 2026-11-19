package com.gmail.nossr50.skills.repair;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gmail.nossr50.datatypes.skills.ItemType;
import com.gmail.nossr50.datatypes.skills.MaterialType;
import com.gmail.nossr50.skills.repair.repairables.Repairable;
import com.gmail.nossr50.skills.repair.repairables.RepairableFactory;
import com.gmail.nossr50.skills.salvage.salvageables.Salvageable;
import com.gmail.nossr50.skills.salvage.salvageables.SalvageableFactory;
import org.junit.jupiter.api.Test;

/**
 * MC-free coverage for the repair/salvage datatypes: base-durability math and the lazy
 * minimum-quantity resolution that falls back to the standard vanilla recipe-count table when the
 * config does not specify a quantity ({@code minQuantity == -1}).
 */
class RepairSalvageDatatypeTest {

    @Test
    void repairableResolvesMinimumQuantityFromRecipeCountWhenUnset() {
        // Diamond pickaxe: no explicit MinimumQuantity in the config -> table says 3 diamonds.
        Repairable pick = RepairableFactory.getRepairable("diamond_pickaxe", "diamond", null, 0,
                1561, ItemType.TOOL, MaterialType.DIAMOND, 1.0, -1);

        assertEquals(3, pick.getMinimumQuantity());
        // Base repair durability = maxDurability / minimumQuantity.
        assertEquals((1561 / 3), pick.getBaseRepairDurability());
    }

    @Test
    void repairableHonoursExplicitMinimumQuantity() {
        // Trident config sets MinimumQuantity: 16 explicitly.
        Repairable trident = RepairableFactory.getRepairable("trident", "prismarine_crystals", null,
                0, 250, ItemType.TOOL, MaterialType.OTHER, 3.0, 16);

        assertEquals(16, trident.getMinimumQuantity());
        assertEquals((250 / 16), trident.getBaseRepairDurability());
    }

    @Test
    void durabilityAbove32767IsHeldWholeNotWrappedNegative() {
        // §94 M1: as a short, 40000 was -25536 and every derived amount was negative.
        Repairable repair = RepairableFactory.getRepairable("othermod:mega_hammer", "othermod:ruby", null, 0,
                40000, ItemType.TOOL, MaterialType.OTHER, 1.0, 4);
        Salvageable salvage = SalvageableFactory.getSalvageable("othermod:mega_hammer", "othermod:ruby", 0, 4,
                40000, ItemType.TOOL, MaterialType.OTHER, 1.0);

        assertEquals(40000, repair.getMaximumDurability());
        assertEquals(10000, repair.getBaseRepairDurability());
        assertEquals(40000, salvage.getMaximumDurability());
        assertEquals(10000, salvage.getBaseSalvageDurability());
    }

    @Test
    void salvageableComputesBaseDurabilityFromMaxQuantity() {
        Salvageable helmet = SalvageableFactory.getSalvageable("iron_helmet", "iron_ingot", 0, 5,
                165, ItemType.ARMOR, MaterialType.IRON, 2.0);

        assertEquals(5, helmet.getMaximumQuantity());
        assertEquals((165 / 5), helmet.getBaseSalvageDurability());
    }
}
