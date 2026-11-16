package com.gmail.nossr50.skills.crossbows;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.config.GeneralConfig;
import com.gmail.nossr50.config.RankConfig;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.datatypes.skills.SuperAbilityType;
import com.gmail.nossr50.datatypes.skills.ToolType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.PlatformPlayer;
import com.gmail.nossr50.util.player.UserManager;
import com.gmail.nossr50.util.skills.RankUtils;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Proves the Crossbows numeric cores (Phase 10.3) against the real bundled configs — the twin of
 * ArcheryManagerTest. Powered Shot bonus is {@code rank * RankDamageMultiplier(10.0) / 100}, capped at
 * {@code oldDamage + MaxDamage(9.0)}; Trick Shot's max bounce count equals its rank. With RetroMode on,
 * Powered Shot unlocks at level 1 (rank 1 → 100 → 150) and Trick Shot at level 50 (rank 1 → 200 → 400).
 */
class CrossbowsManagerTest {

    private PlatformPlayer platformPlayer;
    private McMMOPlayer mmoPlayer;
    private CrossbowsManager crossbowsManager;

    @BeforeEach
    void setUp(@TempDir Path dataFolder) {
        McMMOMod.setGeneralConfig(new GeneralConfig(dataFolder));
        McMMOMod.setRankConfig(new RankConfig(dataFolder));
        McMMOMod.setAdvancedConfig(new AdvancedConfig(dataFolder));

        platformPlayer = mock(PlatformPlayer.class);
        when(platformPlayer.getUniqueId())
                .thenReturn(UUID.fromString("00000000-0000-0000-0000-0000000000c1"));

        mmoPlayer = mock(McMMOPlayer.class);
        when(mmoPlayer.getPlayer()).thenReturn(platformPlayer);
        UserManager.track(mmoPlayer);

        crossbowsManager = new CrossbowsManager(mmoPlayer);
    }

    @AfterEach
    void tearDown() {
        McMMOMod.setGeneralConfig(null);
        McMMOMod.setRankConfig(null);
        McMMOMod.setAdvancedConfig(null);
        UserManager.clearAll();
    }

    private void atCrossbowsLevel(int level) {
        when(mmoPlayer.getSkillLevel(PrimarySkillType.CROSSBOWS)).thenReturn(level);
    }

    @Test
    void poweredShotLockedBelowRankOne() {
        atCrossbowsLevel(0);
        assertFalse(crossbowsManager.canPoweredShot(), "rank 0 → Powered Shot locked");
    }

    @Test
    void poweredShotUnlocksAtRankOne() {
        atCrossbowsLevel(1); // RetroMode Powered Shot Rank_1 = 1
        assertTrue(crossbowsManager.canPoweredShot(), "rank 1 → Powered Shot unlocked");
    }

    @Test
    void poweredShotScalesWithRankAndIsCapped() {
        atCrossbowsLevel(0); // rank 0 → no bonus
        assertEquals(10.0D, crossbowsManager.poweredShot(10.0D), 1e-9, "rank 0 → unchanged");

        atCrossbowsLevel(1); // rank 1 → +10%
        assertEquals(11.0D, crossbowsManager.poweredShot(10.0D), 1e-9, "rank 1 → +10% of 10");

        atCrossbowsLevel(100); // rank 2 → +20%
        assertEquals(12.0D, crossbowsManager.poweredShot(10.0D), 1e-9, "rank 2 → +20% of 10");
    }

    @Test
    void trickShotMaxBounceCountEqualsRank() {
        atCrossbowsLevel(0);
        assertEquals(0, crossbowsManager.getTrickShotMaxBounceCount(), "rank 0 → 0 bounces");

        atCrossbowsLevel(50); // Trick Shot rank 1
        assertEquals(1, crossbowsManager.getTrickShotMaxBounceCount(), "rank 1 → 1 bounce");

        atCrossbowsLevel(200); // Trick Shot rank 2
        assertEquals(2, crossbowsManager.getTrickShotMaxBounceCount(), "rank 2 → 2 bounces");
    }

    // --- Trick Shot's ricochet gate (TODO.md §87.E8; owner rulings 34 + 35) ------------------------------------------

    private static final double GLANCING = Math.toRadians(60.0D);
    private static final double STEEP = Math.toRadians(30.0D);

    @Test
    void trickShotNeverBouncesBelowItsUnlock() {
        // Ruling 34: upstream checked the cap only from the second bounce, so Crossbows 0 got one ricochet.
        atCrossbowsLevel(49);
        assertFalse(crossbowsManager.canTrickShot(0, GLANCING), "Crossbows 49: Trick Shot is locked");
        atCrossbowsLevel(0);
        assertFalse(crossbowsManager.canTrickShot(0, Math.toRadians(89.0D)), "Crossbows 0, the shallowest graze");
    }

    @Test
    void trickShotsFirstBounceWantsAGlancingHit() {
        atCrossbowsLevel(50);
        assertTrue(crossbowsManager.canTrickShot(0, GLANCING), "60 degrees off head-on bounces");
        assertFalse(crossbowsManager.canTrickShot(0, STEEP), "30 degrees off head-on sticks");
        assertTrue(crossbowsManager.canTrickShot(0, Math.PI / 4.0D), "45 exactly is not 'too steep'");
        assertFalse(crossbowsManager.canTrickShot(0, Double.NaN), "an angle that cannot be measured never bounces");
    }

    @Test
    void trickShotBouncesUpToItsRankAndOnlyTheFirstIsAngleChecked() {
        atCrossbowsLevel(50); // rank 1
        assertFalse(crossbowsManager.canTrickShot(1, GLANCING), "rank 1: a second bounce is over the cap");

        atCrossbowsLevel(400); // rank 3
        assertTrue(crossbowsManager.canTrickShot(1, STEEP), "a later bounce has no angle check");
        assertTrue(crossbowsManager.canTrickShot(2, Double.NaN), "nor needs a measurable angle");
        assertFalse(crossbowsManager.canTrickShot(3, GLANCING), "rank 3: a fourth bounce is over the cap");
    }

    @Test
    void trickShotRefusesANegativeBounceCount() {
        atCrossbowsLevel(400);
        assertFalse(crossbowsManager.canTrickShot(-1, GLANCING));
    }

    // --- Super Shotgun (88.E E.3) -------------------------------------------------------------------

    @Test
    void superShotgunActivatesOnlyFromAReadiedCrossbow() {
        assertFalse(crossbowsManager.canActivateAbility(), "a crossbow that was never readied fired Super Shotgun");

        when(mmoPlayer.getToolPreparationMode(ToolType.CROSSBOW)).thenReturn(true);
        assertTrue(crossbowsManager.canActivateAbility(), "a readied crossbow did not offer Super Shotgun");

        when(mmoPlayer.getToolPreparationMode(ToolType.CROSSBOW)).thenReturn(false);
        when(mmoPlayer.getToolPreparationMode(ToolType.BOW)).thenReturn(true);
        assertFalse(crossbowsManager.canActivateAbility(), "a readied BOW offered the crossbow's Super Shotgun");
    }

    @Test
    void aShotFansOutOnlyWhenSuperShotgunIsUnlockedAndOn() {
        final int unlock = RankUtils.getRankUnlockLevel(SubSkillType.CROSSBOWS_SUPER_SHOTGUN, 1);
        assertTrue(unlock > 0, "Super Shotgun has no rank 1 in skillranks.yml");

        when(mmoPlayer.getAbilityMode(SuperAbilityType.SUPER_SHOTGUN)).thenReturn(true);
        atCrossbowsLevel(unlock - 1);
        assertFalse(crossbowsManager.canUseSuperShotgun(), "extra bolts one level below the unlock");

        atCrossbowsLevel(unlock);
        assertTrue(crossbowsManager.canUseSuperShotgun(), "no extra bolts at the unlock while the ability was on");

        when(mmoPlayer.getAbilityMode(SuperAbilityType.SUPER_SHOTGUN)).thenReturn(false);
        assertFalse(crossbowsManager.canUseSuperShotgun(), "extra bolts while the ability was off");
    }
}
