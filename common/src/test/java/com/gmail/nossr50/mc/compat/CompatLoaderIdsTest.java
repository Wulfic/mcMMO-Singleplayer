package com.gmail.nossr50.mc.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.compat.CompatFile.Kind;
import com.gmail.nossr50.util.McTestRegistries;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * TODO.md §88.C C.3: {@link CompatLoader.LiveIds} reads the registry each table names, against this Minecraft
 * version's real registries. Bound tags exist only in a running server, so the live tag expansion is proven by the
 * dev-server smoke ({@code #minecraft:logs}); here only "no such tag" and a malformed id.
 */
class CompatLoaderIdsTest {

    @BeforeAll
    static void bootstrap() {
        McTestRegistries.bootstrap();
    }

    private final CompatLoader.LiveIds ids = new CompatLoader.LiveIds();

    @Test
    void anIdIsLookedUpInItsOwnRegistry() {
        assertTrue(ids.exists(Kind.BLOCK, "minecraft:stone"));
        assertFalse(ids.exists(Kind.ENTITY, "minecraft:stone"), "stone is no entity type");
        assertTrue(ids.exists(Kind.ENTITY, "minecraft:zombie"));
        assertFalse(ids.exists(Kind.BLOCK, "minecraft:zombie"), "zombie is no block");
        assertFalse(ids.exists(Kind.BLOCK, "absentmod:ruby_ore"));
    }

    /** TODO.md §88.C C.4: an item's durability, for the repair / salvage tables. */
    @Test
    void anItemsMaxDamageIsItsDefaultStacksAndZeroWhenItTakesNone() {
        assertTrue(ids.exists(Kind.ITEM, "minecraft:iron_sword"));
        assertFalse(ids.exists(Kind.ITEM, "minecraft:zombie"), "zombie is no item");
        assertEquals(250, ids.maxDamage("minecraft:iron_sword"));
        assertEquals(0, ids.maxDamage("minecraft:iron_ingot"), "takes no damage");
        assertEquals(0, ids.maxDamage("absentmod:sword"), "no such item");
        assertEquals(0, ids.maxDamage("Not An Id"), "malformed");
    }

    /**
     * A malformed tag id never reaches the registry. (A well-formed one does, and in a unit JVM the registry throws
     * "Tags not bound": the absent-tag answer is the dev-server smoke's, and an unbound-tags throw in a real server is
     * caught by {@code CompatLoader.run}, which installs nothing.)
     */
    @Test
    void aMalformedTagIdIsNullWithoutAskingTheRegistry() {
        assertNull(ids.tag(Kind.BLOCK, "Not A Tag"));
        assertNull(ids.tag(Kind.ENTITY, "Not A Tag"));
        assertNull(ids.tag(Kind.ITEM, "Not A Tag"));
    }
}
