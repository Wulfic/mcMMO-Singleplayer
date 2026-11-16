package com.gmail.nossr50.mc.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.compat.TagDefaults;
import com.gmail.nossr50.util.MaterialMapStore;
import com.gmail.nossr50.util.McTestRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * TODO.md §88.C C.2 (owner, session 116): the durability ladder a modded weapon's tier is read from is built from this
 * Minecraft version's own vanilla swords and axes, and puts each of them on its own rung. A ladder with two tiers
 * overlapping (a durability change in some version), or a rung with no weapon, fails here rather than in a fight.
 */
class TagDefaultsScanLadderTest {

    @BeforeAll
    static void bootstrap() {
        McTestRegistries.bootstrap();
    }

    @Test
    void everyVanillaSwordAndAxeFedThroughTheLiveLadderGetsItsOwnTier() {
        final MaterialMapStore store = new MaterialMapStore();
        final int[] ladder = TagDefaultsScan.tierThresholds(store);
        for (int tier = 1; tier <= 5; tier++) {
            assertTrue(ladder[tier] > 0, "tier " + tier + " has a weapon on this version");
        }
        int checked = 0;
        for (String key : store.weaponIds()) {
            final var item = BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(key));
            if (item.isEmpty()) {
                continue;
            }
            final int durability = item.get().getDefaultInstance().getMaxDamage();
            assertEquals(store.getWeaponTier(key), TagDefaults.ladderTier(durability, ladder),
                    key + " (" + durability + ") on ladder " + java.util.Arrays.toString(ladder));
            checked++;
        }
        assertTrue(checked >= 14, "swords and axes of seven tiers were checked, not " + checked);
    }
}
