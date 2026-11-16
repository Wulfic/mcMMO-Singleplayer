package com.gmail.nossr50.config.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.compat.TagDefaults.Crop;
import com.gmail.nossr50.config.compat.TagDefaults.ItemClass;
import com.gmail.nossr50.config.compat.TagDefaults.OreTier;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * TODO.md §88.C C.2: the tag rules, over a fake tag view (plain strings), with no Minecraft.
 *
 * <p>Every test that expects a classification also names one that must not happen, so a builder that classifies
 * everything, or nothing, fails here.
 */
class TagDefaultsTest {

    /** Vanilla's own ladder on 26.x (gold 32, stone 131, iron 250, diamond 1561, netherite 2031); index 0 unused. */
    private static final int[] LADDER = {0, 32, 131, 250, 1561, 2031};

    private static TagDefaults.Builder builder() {
        return new TagDefaults.Builder(true, LADDER);
    }

    @AfterEach
    void resetInstalled() {
        TagDefaults.reset();
    }

    @Test
    void everyItemTagConfersItsClassAndNoOther() {
        // Floor: the map is the rule table; an emptied map would pass the loop vacuously.
        assertEquals(19, TagDefaults.ITEM_TAGS.size());
        final Set<ItemClass> seen = EnumSet.noneOf(ItemClass.class);
        for (Map.Entry<String, ItemClass> rule : TagDefaults.ITEM_TAGS.entrySet()) {
            final TagDefaults.Builder b = builder();
            assertTrue(b.item("othermod:thing", List.of(rule.getKey()), 250), rule.getKey());
            final TagDefaults d = b.build();
            for (ItemClass c : ItemClass.values()) {
                assertEquals(c == rule.getValue(), d.is(c, "othermod:thing"), rule.getKey() + " -> " + c);
            }
            seen.add(rule.getValue());
        }
        assertEquals(EnumSet.allOf(ItemClass.class), seen, "every class is reachable from some tag");
    }

    @Test
    void anItemInNoKnownTagIsNothing() {
        final TagDefaults.Builder b = builder();
        assertFalse(b.item("othermod:gem", List.of("c:gems", "minecraft:trim_materials"), 0));
        final TagDefaults d = b.build();
        assertFalse(d.isTool("othermod:gem"));
        assertFalse(d.isArmor("othermod:gem"));
        assertEquals(0, d.weaponTier("othermod:gem"));
    }

    @Test
    void vanillaIdsAreNeverClassifiedWhateverTheirTags() {
        final TagDefaults.Builder b = builder();
        assertFalse(b.item("minecraft:stick", List.of("minecraft:swords"), 0));
        assertFalse(b.item("stick", List.of("minecraft:swords"), 0), "a bare id is minecraft's too");
        assertFalse(b.block("minecraft:stone", List.of("c:ores", "minecraft:logs", "minecraft:crops"), null, 0));
        assertTrue(b.item("othermod:blade", List.of("minecraft:swords"), 250), "control: a modded one is");
        final TagDefaults d = b.build();
        assertFalse(d.is(ItemClass.SWORD, "stick"));
        assertNull(d.ore("stone"));
        assertFalse(d.isLog("stone"));
        assertNull(d.crop("stone"));
        assertTrue(d.is(ItemClass.SWORD, "othermod:blade"));
    }

    @Test
    void keysAreTheWholeLowerCaseId() {
        final TagDefaults.Builder b = builder();
        b.item("OtherMod:Blade", List.of("minecraft:swords"), 250);
        assertTrue(b.build().is(ItemClass.SWORD, "othermod:blade"));
    }

    @Test
    void aDisabledBuilderClassifiesNothing() {
        final TagDefaults.Builder b = new TagDefaults.Builder(false, LADDER);
        assertFalse(b.item("othermod:blade", List.of("minecraft:swords"), 250));
        assertFalse(b.block("othermod:ruby_ore", List.of("c:ores"), null, 0));
        final TagDefaults d = b.build();
        assertFalse(d.enabled());
        assertFalse(d.is(ItemClass.SWORD, "othermod:blade"));
        assertNull(d.ore("othermod:ruby_ore"));
        assertEquals("disabled", d.summary());
        assertFalse(TagDefaults.EMPTY.enabled());
    }

    @Test
    void anOresTierIsItsHighestNeedsToolTag() {
        final TagDefaults.Builder b = builder();
        b.block("othermod:a", List.of("c:ores", "minecraft:needs_iron_tool", "minecraft:needs_diamond_tool"), null, 0);
        b.block("othermod:b", List.of("minecraft:needs_stone_tool", "c:ores", "minecraft:needs_iron_tool"), null, 0);
        b.block("othermod:c", List.of("minecraft:ores", "minecraft:needs_stone_tool"), null, 0);
        b.block("othermod:d", List.of("c:ores"), null, 0);
        b.block("othermod:e", List.of("minecraft:needs_diamond_tool", "minecraft:mineable/pickaxe"), null, 0);
        final TagDefaults d = b.build();
        assertEquals(OreTier.DIAMOND, d.ore("othermod:a"));
        assertEquals(OreTier.IRON, d.ore("othermod:b"));
        assertEquals(OreTier.STONE, d.ore("othermod:c"), "#minecraft:ores (26.3) counts as well as #c:ores");
        assertEquals(OreTier.ANY, d.ore("othermod:d"));
        assertNull(d.ore("othermod:e"), "a needs_*_tool block in no ore tag is no ore");
        assertTrue(d.isPickaxeMineable("othermod:e"));
        assertFalse(d.isPickaxeMineable("othermod:d"));
    }

    @Test
    void blockTagsLogsLeavesCrops() {
        final TagDefaults.Builder b = builder();
        b.block("othermod:log", List.of("minecraft:logs", "minecraft:mineable/axe"), "othermod:log", 0);
        b.block("othermod:leaves", List.of("minecraft:leaves"), "othermod:leaves", 0);
        b.block("othermod:rice", List.of("minecraft:crops"), "othermod:rice_seeds", 7);
        b.block("othermod:odd_crop", List.of("minecraft:crops"), null, 3);
        b.block("othermod:ageless_crop", List.of("minecraft:crops"), "othermod:pod", 0);
        b.block("othermod:air_seed_crop", List.of("minecraft:crops"), "minecraft:air", 5);
        final TagDefaults d = b.build();
        assertTrue(d.isLog("othermod:log"));
        assertFalse(d.isLog("othermod:leaves"));
        assertTrue(d.isLeaves("othermod:leaves"));
        assertFalse(d.isLeaves("othermod:log"));
        assertEquals(new Crop("othermod:rice_seeds", 7), d.crop("othermod:rice"));
        assertEquals(new Crop(null, 3), d.crop("othermod:odd_crop"), "a crop with no seed item is a crop, no replant");
        assertEquals(new Crop(null, 0), d.crop("othermod:ageless_crop"), "and so is one with no age");
        assertEquals(new Crop(null, 5), d.crop("othermod:air_seed_crop"), "air is no seed");
        assertNull(d.crop("othermod:log"));
    }

    @Test
    void theDurabilityLadderPicksTheHighestTierReachedFloorOne() {
        assertEquals(1, TagDefaults.ladderTier(0, LADDER), "unbreakable: no durability to compare");
        assertEquals(1, TagDefaults.ladderTier(31, LADDER), "below gold's 32: still floor 1");
        assertEquals(1, TagDefaults.ladderTier(32, LADDER));
        assertEquals(1, TagDefaults.ladderTier(130, LADDER));
        assertEquals(2, TagDefaults.ladderTier(131, LADDER));
        assertEquals(2, TagDefaults.ladderTier(249, LADDER));
        assertEquals(3, TagDefaults.ladderTier(250, LADDER));
        assertEquals(4, TagDefaults.ladderTier(1561, LADDER));
        assertEquals(4, TagDefaults.ladderTier(2030, LADDER));
        assertEquals(5, TagDefaults.ladderTier(2031, LADDER));
        assertEquals(5, TagDefaults.ladderTier(99_999, LADDER));
        // A tier this version has no weapon for (threshold 0) is skipped, never matched by everything.
        assertEquals(1, TagDefaults.ladderTier(200, new int[] {0, 32, 0, 250, 0, 0}));
        assertEquals(3, TagDefaults.ladderTier(300, new int[] {0, 32, 0, 250, 0, 0}));
    }

    @Test
    void toolsGetALadderTierArmorDoesNot() {
        final TagDefaults.Builder b = builder();
        b.item("othermod:ruby_sword", List.of("minecraft:swords"), 1800);
        b.item("othermod:paxel", List.of("minecraft:pickaxes", "minecraft:axes", "minecraft:shovels"), 300);
        b.item("othermod:ruby_helmet", List.of("minecraft:head_armor"), 400);
        final TagDefaults d = b.build();
        assertEquals(4, d.weaponTier("othermod:ruby_sword"));
        assertEquals(3, d.weaponTier("othermod:paxel"));
        assertTrue(d.is(ItemClass.PICKAXE, "othermod:paxel"));
        assertTrue(d.is(ItemClass.AXE, "othermod:paxel"));
        assertTrue(d.is(ItemClass.SHOVEL, "othermod:paxel"));
        assertFalse(d.is(ItemClass.HOE, "othermod:paxel"));
        assertTrue(d.isTool("othermod:paxel"));
        assertFalse(d.isArmor("othermod:paxel"));
        assertEquals(0, d.weaponTier("othermod:ruby_helmet"));
        assertTrue(d.isArmor("othermod:ruby_helmet"));
        assertFalse(d.isTool("othermod:ruby_helmet"));
    }

    @Test
    void installCurrentReset() {
        assertSame(TagDefaults.EMPTY, TagDefaults.current(), "EMPTY until a session installs one");
        final TagDefaults d = builder().build();
        TagDefaults.install(d);
        assertSame(d, TagDefaults.current());
        TagDefaults.reset();
        assertSame(TagDefaults.EMPTY, TagDefaults.current());
    }

    @Test
    void theSummaryCountsWhatWasClassified() {
        final TagDefaults.Builder b = builder();
        b.item("othermod:blade", List.of("minecraft:swords"), 250);
        b.block("othermod:ruby_ore", List.of("c:ores", "minecraft:mineable/pickaxe"), null, 0);
        final String summary = b.build().summary();
        assertTrue(summary.contains("sword=1 "), summary);
        assertTrue(summary.contains("axe=0 "), summary);
        assertTrue(summary.contains("ores=1 pickaxe_mineable=1 logs=0"), summary);
    }
}
