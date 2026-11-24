package com.gmail.nossr50.skills.repair;

import static org.mockito.Mockito.lenient;
import com.gmail.nossr50.locale.McLocale;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.config.GeneralConfig;
import com.gmail.nossr50.config.RankConfig;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.experience.XPGainReason;
import com.gmail.nossr50.datatypes.experience.XPGainSource;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.ItemType;
import com.gmail.nossr50.datatypes.skills.MaterialType;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.PlatformPlayer;
import com.gmail.nossr50.skills.repair.repairables.Repairable;
import com.gmail.nossr50.skills.repair.repairables.RepairableFactory;
import com.gmail.nossr50.util.player.UserManager;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Proves the Repair numeric cores (Phase 10.3) against the real bundled configs.
 *
 * <p>RetroMode is on by default (skillranks.yml): Repair Mastery unlocks at level 1, Super Repair at
 * 400, Arcane Forging ranks at {100,250,350,500,650,750,850,1000}. advanced.yml: Repair Mastery
 * MaxBonusPercentage 200.0, MaxBonusLevel(RetroMode) 1000; Arcane Forging Keep_Enchants_Chance
 * Rank_1 10.0, Downgrades_Chance Rank_1 75.0.
 */
class RepairManagerTest {

    private McMMOPlayer mmoPlayer;
    private RepairManager repairManager;

    @BeforeEach
    void setUp(@TempDir Path dataFolder) {
        McMMOMod.setGeneralConfig(new GeneralConfig(dataFolder));
        McMMOMod.setRankConfig(new RankConfig(dataFolder));
        McMMOMod.setAdvancedConfig(new AdvancedConfig(dataFolder));
        McMMOMod.setExperienceConfig(new ExperienceConfig(dataFolder));

        PlatformPlayer platformPlayer = mock(PlatformPlayer.class);
        lenient().when(platformPlayer.locale()).thenReturn(McLocale.ENGLISH);
        when(platformPlayer.getUniqueId())
                .thenReturn(UUID.fromString("00000000-0000-0000-0000-0000000000b1"));

        mmoPlayer = mock(McMMOPlayer.class);
        lenient().when(mmoPlayer.locale()).thenReturn(McLocale.ENGLISH);
        when(mmoPlayer.getPlayer()).thenReturn(platformPlayer);
        UserManager.track(mmoPlayer);

        repairManager = new RepairManager(mmoPlayer);
    }

    @AfterEach
    void tearDown() {
        McMMOMod.setGeneralConfig(null);
        McMMOMod.setRankConfig(null);
        McMMOMod.setAdvancedConfig(null);
        McMMOMod.setExperienceConfig(null);
        UserManager.clearAll();
    }

    private void atRepairLevel(int level) {
        when(mmoPlayer.getSkillLevel(PrimarySkillType.REPAIR)).thenReturn(level);
    }

    @Test
    void percentageRepairedIsTheDurabilityFractionOfMax() {
        assertEquals(0.25f, repairManager.getPercentageRepaired(1000, 500,
                2000), 1.0e-6f);
        assertEquals(1.0f, repairManager.getPercentageRepaired(2000, 0,
                2000), 1.0e-6f);
    }

    @Test
    void repairMasteryScalesTheRepairAmountWithSkillLevel() {
        // Repair Mastery unlocked at level 1. At level 500 skillLevelBonusCalc =
        // (200/1000)*(500/100) = 1.0 (below the 2.0 cap) -> base 100 gains +100 -> 200 repaired.
        atRepairLevel(500);
        assertEquals(800, repairManager.repairCalculate(1000, 100, false),
                "1000 damage - 200 repaired = 800");
    }

    @Test
    void repairMasteryBonusIsCappedAtMaxBonusPercentage() {
        // At level 1500 skillLevelBonusCalc = 3.0 but caps at 2.0 -> base 100 gains +200 -> 300.
        atRepairLevel(1500);
        assertEquals(700, repairManager.repairCalculate(1000, 100, false),
                "capped bonus: 1000 - 300 = 700");
    }

    @Test
    void withoutRepairMasteryUnlockedTheBaseAmountIsUsed() {
        atRepairLevel(0); // Repair Mastery not yet unlocked (unlocks at 1)
        assertEquals(900, repairManager.repairCalculate(1000, 100, false),
                "no mastery: 1000 - 100 = 900");
    }

    @Test
    void durabilityAbove32767RepairsByTheRealAmountAndNeverWraps() {
        // §94 M1: legacy clamped to Short.MAX_VALUE, so 40000 damage could never be fully repaired.
        atRepairLevel(0);
        assertEquals(30000, repairManager.repairCalculate(40000, 10000, false));
        assertEquals(0, repairManager.repairCalculate(40000, 40000, false), "a full repair above 32767");
        assertEquals(0, repairManager.repairCalculate(40000, 0, false), "a non-positive amount is a full repair");
        assertEquals(0.25f, repairManager.getPercentageRepaired(40000, 30000, 40000), 1.0e-6f);
    }

    @Test
    void superRepairDoublesTheRepairAmount() {
        atRepairLevel(0); // isolate Super Repair from Repair Mastery
        assertEquals(800, repairManager.repairCalculate(1000, 100, true),
                "Super Repair doubles 100 -> 200 repaired -> 1000 - 200 = 800");
    }

    @Test
    void arcaneForgingChancesLadderWithRank() {
        atRepairLevel(0);
        assertEquals(0, repairManager.getArcaneForgingRank(), "no Arcane Forging rank below 100");
        assertEquals(0.0, repairManager.getKeepEnchantChance(), 1.0e-9);

        atRepairLevel(100); // Arcane Forging rank 1 (RetroMode)
        assertEquals(1, repairManager.getArcaneForgingRank());
        assertEquals(10.0, repairManager.getKeepEnchantChance(), 1.0e-9);
        assertEquals(75.0, repairManager.getDowngradeEnchantChance(), 1.0e-9);
    }

    @Test
    void withoutAnArcaneForgingRankEnchantsCannotBeKeptAtAll() {
        // Legacy strips every enchantment from a repaired item below the first rank threshold.
        atRepairLevel(0);
        assertFalse(repairManager.canKeepEnchants(), "no rank -> total enchantment loss");

        atRepairLevel(100); // Arcane Forging rank 1 (RetroMode)
        assertTrue(repairManager.canKeepEnchants(), "rank 1 -> the per-enchant roll runs");
    }

    @Test
    void arcaneForgingKeepsDowngradesOrLosesAnEnchantByTheTwoRolls() {
        atRepairLevel(100);
        // Downgrades_Enabled defaults true. The second roll is inverted: success = NOT downgraded.
        assertEquals(RepairManager.ArcaneOutcome.LOST,
                repairManager.resolveEnchantOutcome(3, false, true),
                "a failed keep roll strips the enchantment regardless of the downgrade roll");
        assertEquals(RepairManager.ArcaneOutcome.KEPT,
                repairManager.resolveEnchantOutcome(3, true, true),
                "kept, and the downgrade was avoided");
        assertEquals(RepairManager.ArcaneOutcome.DOWNGRADED,
                repairManager.resolveEnchantOutcome(3, true, false),
                "kept, but the downgrade was not avoided");
    }

    @Test
    void arcaneForgingConfigTogglesDefaultToOn() {
        // Both ship enabled, so a repair can cost enchantments and a kept one can be downgraded.
        // These gate the roll from outside it (May_Lose_Enchants) and inside it (Downgrades_Enabled).
        assertTrue(repairManager.isArcaneForgingEnchantLossEnabled(),
                "May_Lose_Enchants defaults true");
        assertTrue(repairManager.isArcaneForgingDowngradeEnabled(),
                "Downgrades_Enabled defaults true");
    }

    @Test
    void aLevelOneEnchantIsNeverDowngraded() {
        // There is no level 0 to drop to, so a surviving level-1 enchant is kept outright.
        atRepairLevel(100);
        assertEquals(RepairManager.ArcaneOutcome.KEPT,
                repairManager.resolveEnchantOutcome(1, true, false),
                "level 1 cannot be downgraded even when the downgrade roll is not avoided");
    }

    @Test
    void awardRepairXpUsesTheDurabilityFractionMaterialFactorAndBase() {
        // Iron repairable: max durability 250, XP multiplier 1.0. experience.yml Repair.Base = 1000.0,
        // Repair.Iron = 2.5. Fully repaired (250 -> 0 damage): 1.0 * 1.0 * 1000 * 2.5 = 2500 XP.
        final Repairable ironPick = RepairableFactory.getRepairable("iron_pickaxe", "iron_ingot",
                null, 0, 250, ItemType.TOOL, MaterialType.IRON, 1.0, 2);

        repairManager.awardRepairXp(250, 0, ironPick);

        verify(mmoPlayer).beginXpGain(PrimarySkillType.REPAIR, 2500.0f, XPGainReason.PVE,
                XPGainSource.SELF);
    }

    @Test
    void checkConfirmationArmsOnFirstClickThenProceedsOnSecond() {
        // Confirm_Required defaults true. A stale last-use (0) is expired, so the first click only
        // arms + returns false; recording "now" as the last use makes the next click within the 3s
        // window return true (proceed with the repair).
        repairManager.setLastAnvilUse(0);
        assertFalse(repairManager.checkConfirmation(true), "first click merely arms the repair");

        repairManager.setLastAnvilUse((int) (System.currentTimeMillis() / 1000L));
        assertTrue(repairManager.checkConfirmation(true),
                "a second click within the window proceeds");
    }

    @Test
    void anvilPlacementAndUsageStateRoundTrips() {
        assertEquals(false, repairManager.getPlacedAnvil());
        repairManager.togglePlacedAnvil();
        assertEquals(true, repairManager.getPlacedAnvil());

        repairManager.setLastAnvilUse(42);
        assertEquals(42, repairManager.getLastAnvilUse());
    }

    /**
     * The anvil hint is one-shot: the first placement latches the flag, and every later placement is
     * a no-op. Ports legacy's early {@code if (getPlacedAnvil()) return;}.
     */
    @Test
    void theAnvilHintFiresOnceThenLatches() {
        assertFalse(repairManager.getPlacedAnvil(), "no anvil placed yet");

        repairManager.placedAnvilCheck();
        assertTrue(repairManager.getPlacedAnvil(), "placing the first anvil latches the flag");

        // A second placement must not un-latch it — togglePlacedAnvil() flips, so an unguarded
        // second call would flip it back to false and re-arm the hint on every other anvil.
        repairManager.placedAnvilCheck();
        assertTrue(repairManager.getPlacedAnvil(), "a later anvil neither re-notifies nor un-latches");
    }

    /**
     * ⚠️ The latch is deliberately <em>outside</em> both config gates, as in legacy: turning the
     * message and the sound off silences the hint but must still mark it as shown. Moving
     * {@code togglePlacedAnvil()} inside a gate — the tidy-looking refactor — would leave the flag
     * false forever with both switches off, which matters because the same flag is what a future
     * caller would read to know whether the player has been told.
     */
    @Test
    void theLatchStillSetsWhenBothFeedbackSwitchesAreOff() {
        final GeneralConfig silenced = spy(McMMOMod.getGeneralConfig());
        doReturn(false).when(silenced).getRepairAnvilMessagesEnabled();
        doReturn(false).when(silenced).getRepairAnvilPlaceSoundsEnabled();
        McMMOMod.setGeneralConfig(silenced);
        assertFalse(McMMOMod.getGeneralConfig().getRepairAnvilMessagesEnabled(),
                "fixture failed to disable the anvil message — the rest of this test proves nothing");

        repairManager.placedAnvilCheck();

        assertTrue(repairManager.getPlacedAnvil(),
                "the placed-anvil latch must set even with all feedback disabled");
    }

    // --- the two switches OFF (TODO.md §87.E9, E9-M7; gate 15 runs them only ON) ---------------

    /** advanced.yml with {@code key: true} rewritten to {@code false}, loaded the way the mod loads it. */
    private static void withSwitchOff(Path dataFolder, String key) throws IOException {
        final Path file = dataFolder.resolve("advanced.yml");
        final String shipped = Files.readString(file);
        assertTrue(shipped.contains(key + ": true"), "advanced.yml no longer ships " + key + ": true");
        Files.writeString(file, shipped.replace(key + ": true", key + ": false"));
        McMMOMod.setAdvancedConfig(new AdvancedConfig(dataFolder));
    }

    @Test
    void mayLoseEnchantsOffSkipsArcaneForgingAltogether(@TempDir Path dataFolder) throws IOException {
        McMMOMod.setAdvancedConfig(new AdvancedConfig(dataFolder));
        assertTrue(new RepairManager(mmoPlayer).rollsArcaneForging(false),
                "shipped: a repair rolls Arcane Forging");
        assertFalse(new RepairManager(mmoPlayer).rollsArcaneForging(true),
                "the enchant-bypass perk skips it");
        withSwitchOff(dataFolder, "May_Lose_Enchants");
        assertFalse(new RepairManager(mmoPlayer).rollsArcaneForging(false),
                "May_Lose_Enchants: false must leave every enchantment untouched (no roll at all)");
    }

    @Test
    void downgradesOffKeepsASurvivingEnchantAtFullLevel(@TempDir Path dataFolder) throws IOException {
        McMMOMod.setAdvancedConfig(new AdvancedConfig(dataFolder));
        assertEquals(RepairManager.ArcaneOutcome.DOWNGRADED,
                new RepairManager(mmoPlayer).resolveEnchantOutcome(3, true, false),
                "shipped: a kept level-3 enchant whose downgrade roll was not avoided drops a level");
        withSwitchOff(dataFolder, "Downgrades_Enabled");
        assertEquals(RepairManager.ArcaneOutcome.KEPT,
                new RepairManager(mmoPlayer).resolveEnchantOutcome(3, true, false),
                "Downgrades_Enabled: false must keep it at full level on the same rolls");
        assertEquals(RepairManager.ArcaneOutcome.LOST,
                new RepairManager(mmoPlayer).resolveEnchantOutcome(3, false, false),
                "...but a lost keep roll still strips it (that is May_Lose_Enchants' job)");
    }
}
