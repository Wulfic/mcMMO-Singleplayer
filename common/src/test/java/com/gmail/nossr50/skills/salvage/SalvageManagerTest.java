package com.gmail.nossr50.skills.salvage;

import static org.mockito.Mockito.lenient;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

import com.gmail.nossr50.locale.McLocale;
import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.config.GeneralConfig;
import com.gmail.nossr50.config.RankConfig;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.platform.PlatformPlayer;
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
 * Proves the Salvage numeric cores (Phase 10.3) against the real bundled configs.
 *
 * <p>RetroMode is on by default (skillranks.yml): Scrap Collector ranks unlock at Salvage levels
 * {1,100,150,200,250,300,350,400}; Arcane Salvage ranks at {100,250,350,500,650,750,850,1000}.
 * advanced.yml: Arcane Salvage ExtractFullEnchant Rank_1 2.5.
 */
class SalvageManagerTest {

    private McMMOPlayer mmoPlayer;
    private PlatformPlayer platformPlayer;
    private SalvageManager salvageManager;

    @BeforeEach
    void setUp(@TempDir Path dataFolder) {
        McMMOMod.setGeneralConfig(new GeneralConfig(dataFolder));
        McMMOMod.setRankConfig(new RankConfig(dataFolder));
        McMMOMod.setAdvancedConfig(new AdvancedConfig(dataFolder));

        platformPlayer = mock(PlatformPlayer.class);
        lenient().when(platformPlayer.locale()).thenReturn(McLocale.ENGLISH);
        when(platformPlayer.getUniqueId())
                .thenReturn(UUID.fromString("00000000-0000-0000-0000-0000000000c1"));

        mmoPlayer = mock(McMMOPlayer.class);
        lenient().when(mmoPlayer.locale()).thenReturn(McLocale.ENGLISH);
        when(mmoPlayer.getPlayer()).thenReturn(platformPlayer);
        UserManager.track(mmoPlayer);

        salvageManager = new SalvageManager(mmoPlayer);
    }

    @AfterEach
    void tearDown() {
        McMMOMod.setGeneralConfig(null);
        McMMOMod.setRankConfig(null);
        McMMOMod.setAdvancedConfig(null);
        UserManager.clearAll();
    }

    private void atSalvageLevel(int level) {
        when(mmoPlayer.getSkillLevel(PrimarySkillType.SALVAGE)).thenReturn(level);
    }

    @Test
    void salvageableAmountScalesWithDamage() {
        // pristine (0 damage) -> full base yield
        assertEquals(5, SalvageManager.calculateSalvageableAmount(0, 100, 5));
        // half-damaged -> floor(5 * 0.5) = 2
        assertEquals(2, SalvageManager.calculateSalvageableAmount(50, 100, 5));
        // fully damaged -> nothing
        assertEquals(0, SalvageManager.calculateSalvageableAmount(100, 100, 5));
        // above 32767 (§94 M1): a quarter-damaged 40000 item -> floor(4 * 0.75) = 3
        assertEquals(3, SalvageManager.calculateSalvageableAmount(10000, 40000, 4));
    }

    @Test
    void salvageLimitIsOneAtRankOneThenDoublesPerRank() {
        atSalvageLevel(1); // Scrap Collector rank 1
        assertEquals(1, SalvageManager.getSalvageLimit(platformPlayer), "rank 1 -> exactly 1");
        atSalvageLevel(100); // rank 2 (RetroMode)
        assertEquals(4, SalvageManager.getSalvageLimit(platformPlayer), "rank 2 -> 4");
        atSalvageLevel(400); // rank 8 (max)
        assertEquals(16, SalvageManager.getSalvageLimit(platformPlayer), "rank 8 -> 16");
    }

    @Test
    void arcaneSalvageRankAndFullEnchantChanceLadder() {
        atSalvageLevel(0);
        assertEquals(0, salvageManager.getArcaneSalvageRank(), "no Arcane Salvage below 100");
        assertEquals(0.0, salvageManager.getExtractFullEnchantChance(), 1.0e-9);

        atSalvageLevel(100); // Arcane Salvage rank 1 (RetroMode)
        assertEquals(1, salvageManager.getArcaneSalvageRank());
        assertEquals(2.5, salvageManager.getExtractFullEnchantChance(), 1.0e-9);
    }

    @Test
    void failedAllEnchantsWhenEveryExtractFailed() {
        assertEquals(true, salvageManager.failedAllEnchants(3, 3));
        assertEquals(false, salvageManager.failedAllEnchants(2, 3));
    }

    @Test
    void arcaneSalvageRequiresTheSubskillToBeUnlocked() {
        atSalvageLevel(0);
        assertFalse(salvageManager.canArcaneSalvage(), "no rank -> no book, enchants lost");

        atSalvageLevel(100); // Arcane Salvage rank 1 (RetroMode)
        assertTrue(salvageManager.canArcaneSalvage(), "rank 1 -> the per-enchant roll runs");
    }

    @Test
    void arcaneSalvageExtractsFullyPartiallyOrNotAtAllByTheTwoRolls() {
        // EnchantLossEnabled + EnchantDowngradeEnabled both default true.
        atSalvageLevel(100);
        assertEquals(SalvageManager.ArcaneOutcome.FULL,
                salvageManager.resolveEnchantOutcome(3, true, false),
                "the full-extract roll wins outright");
        assertEquals(SalvageManager.ArcaneOutcome.PARTIAL,
                salvageManager.resolveEnchantOutcome(3, false, true),
                "full failed, partial succeeded -> one level lower");
        assertEquals(SalvageManager.ArcaneOutcome.FAILED,
                salvageManager.resolveEnchantOutcome(3, false, false),
                "both rolls failed -> nothing extracted");
    }

    @Test
    void aLevelOneEnchantHasNoPartialExtraction() {
        // There is no level 0 to extract, so it is all or nothing.
        atSalvageLevel(100);
        assertEquals(SalvageManager.ArcaneOutcome.FAILED,
                salvageManager.resolveEnchantOutcome(1, false, true),
                "level 1 cannot be partially extracted even when the partial roll succeeds");
    }

    @Test
    void checkConfirmationArmsOnFirstClickThenProceedsOnSecond() {
        // Confirm_Required defaults true. A stale last-use is expired -> first click only arms
        // (returns false); recording "now" makes the next click within the 3s window proceed.
        salvageManager.setLastAnvilUse(0);
        assertFalse(salvageManager.checkConfirmation(true), "first click merely arms the salvage");

        salvageManager.setLastAnvilUse((int) (System.currentTimeMillis() / 1000L));
        assertTrue(salvageManager.checkConfirmation(true),
                "a second click within the window proceeds");
    }

    @Test
    void anvilPlacementAndUsageStateRoundTrips() {
        assertEquals(false, salvageManager.getPlacedAnvil());
        salvageManager.togglePlacedAnvil();
        assertEquals(true, salvageManager.getPlacedAnvil());

        salvageManager.setLastAnvilUse(99);
        assertEquals(99, salvageManager.getLastAnvilUse());
    }

    /** The Salvage twin of {@code RepairManagerTest#theAnvilHintFiresOnceThenLatches}. */
    @Test
    void theAnvilHintFiresOnceThenLatches() {
        assertFalse(salvageManager.getPlacedAnvil(), "no anvil placed yet");

        salvageManager.placedAnvilCheck();
        assertTrue(salvageManager.getPlacedAnvil(), "placing the first anvil latches the flag");

        salvageManager.placedAnvilCheck();
        assertTrue(salvageManager.getPlacedAnvil(),
                "a later anvil neither re-notifies nor un-latches");
    }

    /** As Repair's: the latch sits outside both gates, so silencing the hint still marks it shown. */
    @Test
    void theLatchStillSetsWhenBothFeedbackSwitchesAreOff() {
        final GeneralConfig silenced = spy(McMMOMod.getGeneralConfig());
        doReturn(false).when(silenced).getSalvageAnvilMessagesEnabled();
        doReturn(false).when(silenced).getSalvageAnvilPlaceSoundsEnabled();
        McMMOMod.setGeneralConfig(silenced);
        assertFalse(McMMOMod.getGeneralConfig().getSalvageAnvilMessagesEnabled(),
                "fixture failed to disable the anvil message — the rest of this test proves nothing");

        salvageManager.placedAnvilCheck();

        assertTrue(salvageManager.getPlacedAnvil(),
                "the placed-anvil latch must set even with all feedback disabled");
    }

    /**
     * ⚠️ Salvage's hint is <b>not</b> a copy of Repair's, and both differences look like the kind of
     * boilerplate a transcription would smooth over. This pins the locale key; the sound differs too
     * (Salvage uses {@code sendSound}/MASTER where Repair uses {@code sendCategorizedSound}/BLOCKS).
     * Writing this body from Repair's rather than from legacy's produced both mistakes at once.
     */
    @Test
    void salvageUsesItsOwnLocaleKeyNotRepairs() {
        assertNotNull(LocaleLoader.getString(McLocale.ENGLISH, "Salvage.Listener.Anvil"),
                "Salvage.Listener.Anvil must exist — it is the key placedAnvilCheck sends");
        assertNotEquals(LocaleLoader.getString(McLocale.ENGLISH, "Salvage.Listener.Anvil"),
                LocaleLoader.getString(McLocale.ENGLISH, "Repair.Listener.Anvil"),
                "the two anvil hints describe different blocks and must not share a message");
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
    void enchantLossOffExtractsEveryEnchantInFull(@TempDir Path dataFolder) throws IOException {
        McMMOMod.setAdvancedConfig(new AdvancedConfig(dataFolder));
        assertEquals(SalvageManager.ArcaneOutcome.FAILED,
                new SalvageManager(mmoPlayer).resolveEnchantOutcome(3, false, false),
                "shipped: both rolls lost -> the enchant is lost");
        withSwitchOff(dataFolder, "EnchantLossEnabled");
        assertEquals(SalvageManager.ArcaneOutcome.FULL,
                new SalvageManager(mmoPlayer).resolveEnchantOutcome(3, false, false),
                "EnchantLossEnabled: false must extract it in full on the same lost rolls");
    }

    @Test
    void enchantDowngradeOffHasNoPartialFallback(@TempDir Path dataFolder) throws IOException {
        McMMOMod.setAdvancedConfig(new AdvancedConfig(dataFolder));
        assertEquals(SalvageManager.ArcaneOutcome.PARTIAL,
                new SalvageManager(mmoPlayer).resolveEnchantOutcome(3, false, true),
                "shipped: full roll lost, partial roll won -> one level lower");
        withSwitchOff(dataFolder, "EnchantDowngradeEnabled");
        assertEquals(SalvageManager.ArcaneOutcome.FAILED,
                new SalvageManager(mmoPlayer).resolveEnchantOutcome(3, false, true),
                "EnchantDowngradeEnabled: false must lose it on the same rolls, never a partial");
    }
}
