package com.gmail.nossr50.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.skills.BlockBreakXp;
import com.gmail.nossr50.skills.GatherTool;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Super Breaker on every vanilla pickaxe block (TODO.md §104 M3, ruling R-ar): the session's vanilla members of
 * {@code #minecraft:mineable/pickaxe} count as pickaxe blocks beside upstream's hand list, and pay no XP for it.
 */
class PickaxeMineableTagTest {

    /** In the tag, not in upstream's hand list, and no Mining XP row: one of the 301 measured on 26.4.1 (§104 M3). */
    private static final String UNLISTED = "deepslate_tiles";

    @BeforeEach
    void load(@TempDir Path dir) {
        McMMOMod.setExperienceConfig(new ExperienceConfig(dir));
        PickaxeMineableTag.reset();
    }

    @AfterEach
    void clear() {
        McMMOMod.setExperienceConfig(null);
        PickaxeMineableTag.reset();
    }

    @Test
    void installKeepsVanillaIdsOnly() {
        assertEquals(2, PickaxeMineableTag.install(List.of("minecraft:white_concrete", "tuff_bricks",
                "othermod:machine")));
        assertTrue(PickaxeMineableTag.contains("white_concrete"));
        assertTrue(PickaxeMineableTag.contains("tuff_bricks"));
        assertFalse(PickaxeMineableTag.contains("othermod:machine"), "a modded block is TagDefaults', behind "
                + "Mod_Defaults.Enabled, never this set's");
        assertFalse(McMMOMod.getMaterialMapStore().isIntendedToolPickaxe("othermod:machine"));
    }

    @Test
    void aTaggedVanillaBlockStartsSuperBreakerAndPaysNoXp() {
        final MaterialMapStore store = McMMOMod.getMaterialMapStore();
        assertFalse(store.isIntendedToolPickaxe(UNLISTED), "precondition: " + UNLISTED + " is in the hand list");
        assertFalse(BlockRules.affectedBySuperBreaker(UNLISTED), "precondition: " + UNLISTED + " has a Mining XP row");
        assertNull(BlockBreakXp.branch("minecraft:" + UNLISTED, GatherTool.PICKAXE));

        PickaxeMineableTag.install(List.of("minecraft:" + UNLISTED));

        assertTrue(store.isIntendedToolPickaxe(UNLISTED));
        assertTrue(BlockRules.affectedBySuperBreaker(UNLISTED));
        assertEquals(PrimarySkillType.MINING, BlockBreakXp.branch("minecraft:" + UNLISTED, GatherTool.PICKAXE));
        assertNull(BlockBreakXp.resolve("minecraft:" + UNLISTED, GatherTool.PICKAXE), "the tag paid XP: XP is "
                + "experience.yml's alone");
        assertNull(BlockBreakXp.branch("minecraft:" + UNLISTED, GatherTool.AXE), "an axe is not a pickaxe");

        PickaxeMineableTag.reset();
        assertFalse(BlockRules.affectedBySuperBreaker(UNLISTED), "a reset session kept the tag");
    }

    @Test
    void theHandListAndXpRowsAreTheFloorWithNoTag() {
        assertEquals(0, PickaxeMineableTag.size());
        assertTrue(BlockRules.affectedBySuperBreaker("iron_block"), "the hand list");
        assertTrue(BlockRules.affectedBySuperBreaker("stone"), "a Mining XP row");
        assertFalse(BlockRules.affectedBySuperBreaker("oak_planks"));
    }
}
