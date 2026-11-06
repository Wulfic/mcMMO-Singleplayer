package com.gmail.nossr50.skills.taming;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gmail.nossr50.datatypes.mobs.MobOrigin;
import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Which spawn origins pay Taming XP (owner ruling, TODO.md §87.C5a C5-M4: legacy refused egg and spawner creatures).
 * Every constant is pinned, so a new origin fails here until someone decides it, rather than being paid by default.
 */
class TamingOriginTest {

    private static final Map<MobOrigin, Boolean> RULING = new EnumMap<>(Map.of(
            MobOrigin.NATURAL, true,
            MobOrigin.BRED, true,
            MobOrigin.STRUCTURE, true,
            MobOrigin.PLAYER_PLACED, false,
            MobOrigin.SPAWNER, false,
            MobOrigin.UNKNOWN, false));

    @Test
    void everyOriginHasTheRuledAnswer() {
        assertEquals(MobOrigin.values().length, RULING.size(),
                "a MobOrigin constant has no Taming ruling: decide whether taming it pays, then add it here");
        for (MobOrigin origin : MobOrigin.values()) {
            assertEquals(RULING.get(origin), TamingManager.paysForOrigin(origin), origin.name());
        }
    }
}
