package com.gmail.nossr50.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Exercises the MC-free {@link MaterialMapStore} classification tables against real vanilla
 * registry-id paths. This is the shared classification core that {@code ItemUtils}/{@code BlockUtils}
 * (and the repair/salvage/potion configs, and the super-ability tool detection) all delegate to, so
 * these membership checks are proven here without any Minecraft registry.
 */
class MaterialMapStoreTest {

    private MaterialMapStore store;

    @BeforeEach
    void setUp() {
        store = new MaterialMapStore();
    }

    @Test
    void classifiesToolTypesByIdPath() {
        assertTrue(store.isAxe("diamond_axe"));
        assertTrue(store.isAxe("netherite_axe"));
        assertFalse(store.isAxe("diamond_pickaxe"));

        assertTrue(store.isPickAxe("netherite_pickaxe"));
        assertFalse(store.isPickAxe("stone_axe"));

        assertTrue(store.isSword("iron_sword"));
        assertFalse(store.isSword("iron_shovel"));
    }

    @Test
    void toolAndArmorRollUpSetsAreDisjointAndCorrect() {
        assertTrue(store.isTool("diamond_axe"));
        assertTrue(store.isTool("netherite_pickaxe"));
        assertFalse(store.isTool("apple"));
        assertFalse(store.isTool("diamond_chestplate"));

        assertTrue(store.isArmor("diamond_boots"));
        assertFalse(store.isArmor("diamond_axe"));
    }

    /**
     * The turtle shell's registry id is {@code turtle_helmet}; the store used to list {@code turtle_shell}, an id no
     * Minecraft version has, so a mob wearing one was "unarmoured" to Axes (owner ruling 29, TODO.md §87.E7a-2).
     */
    @Test
    void theTurtleShellIsArmourByItsRegistryId() {
        assertTrue(store.isArmor("turtle_helmet"));
        assertTrue(store.isEnchantable("turtle_helmet"));
        assertFalse(store.isArmor("turtle_shell"));
        assertFalse(store.isEnchantable("turtle_shell"));
    }

    /**
     * Upstream's pickaxe list named blocks by their wiki titles, 1.17 snapshot names and category names, none of which
     * is a registry id, so Super Breaker never readied on them (owner ruling 30, TODO.md §87.E7a-3). Each corrected
     * family is read here by its real id; {@code MaterialMapStoreVanillaIdsTest} guards the whole store.
     */
    @Test
    void thePickaxeBlocksUpstreamMeantAreListedByTheirRegistryIds() {
        for (String id : List.of("iron_block", "gold_block", "diamond_block", "emerald_block", "netherite_block",
                "redstone_block", "coal_block", "quartz_block", "amethyst_block", "lapis_block", "lapis_ore",
                "iron_chain", "enchanting_table", "light_weighted_pressure_plate", "heavy_weighted_pressure_plate",
                "copper_block", "waxed_oxidized_copper", "white_concrete", "black_concrete", "red_glazed_terracotta",
                "blue_terracotta", "red_nether_brick_slab", "red_nether_brick_stairs", "exposed_cut_copper_slab",
                "oxidized_cut_copper_stairs", "waxed_oxidized_cut_copper_slab")) {
            assertTrue(store.isIntendedToolPickaxe(id), id);
        }
        for (String dead : List.of("block_of_iron", "concrete", "chain", "lapis_lazuli_ore",
                "semi_weathered_cut_copper_slab", "heat_block")) {
            assertFalse(store.isIntendedToolPickaxe(dead), dead);
        }
        assertTrue(store.isOre("lapis_ore"));
        assertTrue(store.isOre("nether_quartz_ore"));
        assertFalse(store.isOre("quartz_ore"));
        assertTrue(store.isMossyWhiteListed("dirt_path"));
        assertFalse(store.isMossyWhiteListed("grass_path"));
        assertTrue(store.isGoldTool("golden_sword"));
        assertFalse(store.isGoldTool("gold_sword"));
    }

    @Test
    void classifiesMaterialTierSubsets() {
        assertTrue(store.isWoodTool("wooden_axe"));
        assertFalse(store.isWoodTool("diamond_axe"));

        assertTrue(store.isNetheriteTool("netherite_hoe"));
        assertTrue(store.isDiamondArmor("diamond_boots"));
        assertFalse(store.isDiamondArmor("iron_boots"));
    }

    @Test
    void classifiesOres() {
        assertTrue(store.isOre("diamond_ore"));
        assertTrue(store.isOre("coal_ore"));
        assertFalse(store.isOre("stone"));
    }

    @Test
    void classifiesBlockSetsByIdPath() {
        // Block classifiers (formerly Material-typed) now take the registry-path String too.
        assertTrue(store.isMultiBlockPlant("cactus"));
        assertTrue(store.isMultiBlockPlant("sugar_cane"));
        assertFalse(store.isMultiBlockPlant("stone"));
    }

    @Test
    void tierMapCoversArmorAndDefaultsToOne() {
        assertEquals(6, store.getTier("diamond_boots"));
        assertEquals(2, store.getTier("iron_boots"));
        // Tools aren't in the tier map, and unknown ids fall back to tier 1.
        assertEquals(1, store.getTier("diamond_axe"));
        assertEquals(1, store.getTier("not_a_real_item"));
    }

    /**
     * How many creatures a Serrated Strikes / Skull Splitter swing cleaves, per material, for a sword and an axe:
     * legacy's ladder, plus copper at stone's 2 (owner ruling 14, TODO.md §87.D2).
     */
    @Test
    void weaponTierLadderPerMaterial() {
        final Map<String, Integer> ladder = new LinkedHashMap<>();
        ladder.put("wooden", 1);
        ladder.put("golden", 1);
        ladder.put("stone", 2);
        ladder.put("copper", 2);
        ladder.put("iron", 3);
        ladder.put("diamond", 4);
        ladder.put("netherite", 5);
        for (Map.Entry<String, Integer> rung : ladder.entrySet()) {
            for (String kind : new String[] {"_sword", "_axe"}) {
                final String id = rung.getKey() + kind;
                assertEquals((int) rung.getValue(), store.getWeaponTier(id), id);
            }
        }
        assertEquals(store.getWeaponTier("stone_sword"), store.getWeaponTier("copper_sword"),
                "copper cleaves as many as stone");
    }

    /**
     * 🔑 Every sword and axe the store knows cleaves someone. Legacy's hand-written ladder missed copper, so a copper
     * weapon's AoE struck nobody; this walks the store's own lists, so the next material missed fails here.
     */
    @Test
    void everySwordAndAxeHasAWeaponTier() {
        final Set<String> weapons = store.weaponIds();
        assertTrue(weapons.size() >= 14, "the sword + axe lists hold " + weapons.size() + " ids, expected 7 materials"
                + " x 2 at least");
        for (String id : weapons) {
            assertTrue(store.getWeaponTier(id) > 0, id + " has no weapon tier: its AoE would strike nobody");
        }
    }

    /** A bare fist, a non-tool and an unknown id cleave nobody; the armour table is a different ladder. */
    @Test
    void anythingElseHasWeaponTierZero() {
        assertEquals(0, store.getWeaponTier("air"));
        assertEquals(0, store.getWeaponTier("stick"));
        assertEquals(0, store.getWeaponTier("not_a_real_item"));
        assertEquals(0, store.getWeaponTier("diamond_chestplate"));
    }

    @Test
    void unknownIdIsNeverClassified() {
        assertFalse(store.isAxe("not_a_real_item"));
        assertFalse(store.isTool("not_a_real_item"));
        assertFalse(store.isArmor("not_a_real_item"));
        assertFalse(store.isOre("not_a_real_item"));
    }

    @Test
    void classifiesHylianLuckFlowers() {
        // Exactly the nine small flowers legacy TreasureConfig lists individually for the Flowers group.
        assertTrue(store.isHylianLuckFlower("poppy"));
        assertTrue(store.isHylianLuckFlower("allium"));
        assertTrue(store.isHylianLuckFlower("white_tulip"));
        // Not one of the nine (oxeye_daisy is a small flower in vanilla, but legacy omits it).
        assertFalse(store.isHylianLuckFlower("oxeye_daisy"));
        assertFalse(store.isHylianLuckFlower("oak_sapling"));
        assertFalse(store.isHylianLuckFlower("stone"));
    }

    @Test
    void classifiesMultiBlockPlantsByGrowthDirection() {
        // Grow upwards from the ground: a break takes the column above it.
        assertTrue(store.isMultiBlockPlant("sugar_cane"));
        assertTrue(store.isMultiBlockPlant("bamboo"));
        assertTrue(store.isMultiBlockPlant("chorus_plant"));
        assertTrue(store.isMultiBlockPlant("tall_grass"));

        // Hang downwards from a ceiling: a break takes the vines below it.
        assertTrue(store.isMultiBlockHangingPlant("weeping_vines_plant"));
        assertTrue(store.isMultiBlockHangingPlant("cave_vines_plant"));
        assertTrue(store.isMultiBlockHangingPlant("pale_hanging_moss"));

        // PORT (upstream bug, fixed): legacy listed the misspelled "twisted_vines_plant" as a hanging
        // plant. The real block is `twisting_vines_plant` and it grows *upwards*.
        assertTrue(store.isMultiBlockPlant("twisting_vines_plant"));
        assertFalse(store.isMultiBlockHangingPlant("twisting_vines_plant"));
        assertFalse(store.isMultiBlockHangingPlant("twisted_vines_plant"));
        assertFalse(store.isMultiBlockPlant("twisted_vines_plant"));

        assertFalse(store.isMultiBlockPlant("stone"));
        assertFalse(store.isMultiBlockHangingPlant("stone"));
    }

    @Test
    void classifiesHylianLuckBushBlocks() {
        // The non-sapling members of the Bushes group (saplings come from the live SAPLINGS tag).
        assertTrue(store.isHylianLuckBushBlock("fern"));
        assertTrue(store.isHylianLuckBushBlock("short_grass"));
        assertTrue(store.isHylianLuckBushBlock("dead_bush"));
        assertFalse(store.isHylianLuckBushBlock("oak_sapling"));
        assertFalse(store.isHylianLuckBushBlock("poppy"));
    }
}
