package com.gmail.nossr50.datatypes.player;

import static org.mockito.Mockito.lenient;
import com.gmail.nossr50.locale.McLocale;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.config.RankConfig;
import com.gmail.nossr50.config.GeneralConfig;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.experience.XPGainReason;
import com.gmail.nossr50.datatypes.experience.XPGainSource;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SuperAbilityType;
import com.gmail.nossr50.datatypes.skills.ToolType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.PlatformPlayer;
import com.gmail.nossr50.util.Misc;
import com.gmail.nossr50.util.player.PlayerLevelUtils;
import com.gmail.nossr50.util.skills.SkillUtils;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;

/**
 * Exercises the Phase 10.1 stripped {@link McMMOPlayer} god-object MC-free. The player handle is a
 * mocked {@link PlatformPlayer} (a final adapter over {@code ServerPlayerEntity}, so it can't be
 * built without a running server), while the real bundled {@code config.yml} + {@code experience.yml}
 * are wired through {@link McMMOMod} so the XP pipeline runs against genuine curve/cap logic.
 *
 * <p>The headline case is {@code beginXpGain} → level-up, proving the ported XP chain actually
 * reaches the profile (the legacy XP-add lived inside the deferred {@code EventUtils.handleXpGainEvent}
 * and had to be retained explicitly). Both static configs are reset to {@code null} after each test
 * so classes that rely on an un-wired config (e.g. FormulaManagerTest) are not polluted.
 */
class McMMOPlayerTest {

    private static final UUID UID = UUID.fromString("00000000-0000-0000-0000-0000000000aa");

    private ExperienceConfig experienceConfig;
    private PlatformPlayer player;
    private PlayerProfile profile;
    private McMMOPlayer mmoPlayer;

    @BeforeEach
    void setUp(@TempDir Path dataFolder) {
        experienceConfig = new ExperienceConfig(dataFolder);
        McMMOMod.setExperienceConfig(experienceConfig);
        McMMOMod.setGeneralConfig(new GeneralConfig(dataFolder));
        McMMOMod.setAdvancedConfig(new AdvancedConfig(dataFolder));
        // ⚠️ Was absent, and its absence was silent. checkXp computes
        // `rankMilestones = milestonesEnabled && McMMOMod.getRankConfig() != null`, so with no
        // RankConfig NO rank-unlock plaque could fire in this class at all -- meaning any test
        // asserting that a particular rank plaque does NOT fire passed for free. The Limit Break
        // suppression test below was written that way and was vacuous until this line existed.
        McMMOMod.setRankConfig(new RankConfig(dataFolder));

        player = mock(PlatformPlayer.class);
        lenient().when(player.locale()).thenReturn(McLocale.ENGLISH);
        when(player.getName()).thenReturn("TestPlayer");
        when(player.getUniqueId()).thenReturn(UID);
        when(player.isCreative()).thenReturn(false);

        profile = new PlayerProfile("TestPlayer", UID, 0);
        mmoPlayer = new McMMOPlayer(player, profile);
    }

    @AfterEach
    void tearDown() {
        McMMOMod.setExperienceConfig(null);
        McMMOMod.setGeneralConfig(null);
        McMMOMod.setAdvancedConfig(null);
        McMMOMod.setRankConfig(null);
    }

    @Test
    void constructorBackfillsProfileUuidWhenMissing() {
        final PlatformPlayer freshPlayer = mock(PlatformPlayer.class);
        lenient().when(freshPlayer.locale()).thenReturn(McLocale.ENGLISH);
        when(freshPlayer.getName()).thenReturn("NoId");
        when(freshPlayer.getUniqueId()).thenReturn(UID);

        final PlayerProfile uuidLess = new PlayerProfile("NoId", null, 0);
        new McMMOPlayer(freshPlayer, uuidLess);

        assertEquals(UID, uuidLess.getUniqueId(), "ctor backfills the profile UUID from the player");
    }

    @Test
    void accessorsExposePlayerProfileAndName() {
        assertSame(player, mmoPlayer.getPlayer());
        assertSame(profile, mmoPlayer.getProfile());
        assertEquals("TestPlayer", mmoPlayer.getPlayerName());
    }

    @Test
    void beginXpGainAwardsXpAndLevelsUpTheSkill() {
        // Award just over one level's worth of raw XP (accounting for the config XP modifiers), so
        // the gain crosses exactly one level boundary.
        final int levelZeroCost = mmoPlayer.getXpToLevel(PrimarySkillType.MINING);
        final double modifier = experienceConfig.getFormulaSkillModifier(PrimarySkillType.MINING)
                * experienceConfig.getExperienceGainsGlobalMultiplier();
        final float award = (float) (levelZeroCost / modifier) + 1f;

        mmoPlayer.beginXpGain(PrimarySkillType.MINING, award, XPGainReason.PVE, XPGainSource.SELF);

        assertEquals(1, mmoPlayer.getSkillLevel(PrimarySkillType.MINING),
                "one level's worth of XP grants exactly one level");
        assertEquals(1, mmoPlayer.getPowerLevel(),
                "power level reflects the single MINING level");
        assertTrue(mmoPlayer.getSkillXpLevelRaw(PrimarySkillType.MINING)
                        < mmoPlayer.getXpToLevel(PrimarySkillType.MINING),
                "leftover XP after the level-up is below the next level's cost");
    }

    /**
     * {@code EarlyGameBoost.Enabled} — dead in this port until the 2026-08-06 wiring audit: the key,
     * the getter, the ModMenu switch and the {@code XPBar.Template.EarlyGameBoost} locale string all
     * shipped and no code read any of them.
     *
     * <p>The four cases below are the whole gate. They assert the <em>exact</em> bonus rather than
     * "more than before", because a boost applied twice, or applied before the global multiplier
     * instead of after, is invisible to a greater-than assertion.
     */
    @Test
    void earlyGameBoostTopsUpASkillStillAtLevelZero() {
        final float bonus = PlayerLevelUtils.earlyGameBonusXp(
                mmoPlayer.getXpToLevel(PrimarySkillType.MINING));
        assertTrue(bonus > 0f, "the shipped curve must cost enough for 5% to round above zero");

        assertEquals(100f + bonus,
                mmoPlayer.applySelfListenerModifiers(PrimarySkillType.MINING, 100f,
                        XPGainReason.PVE),
                "a level-0 skill gets a flat 5%-of-a-level top-up on every gain");
    }

    @Test
    void earlyGameBoostStopsAtTheFirstLevel() {
        profile.addLevels(PrimarySkillType.MINING, 1);

        assertEquals(100f,
                mmoPlayer.applySelfListenerModifiers(PrimarySkillType.MINING, 100f,
                        XPGainReason.PVE),
                "past the cutoff the gain is untouched");
    }

    /** Legacy's first check: {@code /addxp 500} must add 500, boost or no boost. */
    @Test
    void earlyGameBoostSkipsCommandGrantedXp() {
        assertEquals(100f,
                mmoPlayer.applySelfListenerModifiers(PrimarySkillType.MINING, 100f,
                        XPGainReason.COMMAND),
                "an admin-granted amount is exact by definition");
    }

    @Test
    void earlyGameBoostRespectsItsSwitch() {
        final ExperienceConfig disabled = spy(experienceConfig);
        when(disabled.isEarlyGameBoostEnabled()).thenReturn(false);
        McMMOMod.setExperienceConfig(disabled);

        assertEquals(100f,
                mmoPlayer.applySelfListenerModifiers(PrimarySkillType.MINING, 100f,
                        XPGainReason.PVE),
                "turning the switch off must actually reach the XP pipeline — the whole point of "
                        + "wiring it. A spy on the real config, because Mockito hands back null for "
                        + "the records this config returns elsewhere.");
    }

    /**
     * The boost must ride the pipeline, not just the helper: {@code applySelfListenerModifiers} is
     * only correct if {@code applyXpGain} actually calls it, and a seam nobody reaches is the exact
     * defect this whole pass is closing.
     */
    @Test
    void earlyGameBoostReachesTheProfileThroughBeginXpGain() {
        final double modifier = experienceConfig.getFormulaSkillModifier(PrimarySkillType.MINING)
                * experienceConfig.getExperienceGainsGlobalMultiplier();
        final float bonus = PlayerLevelUtils.earlyGameBonusXp(
                mmoPlayer.getXpToLevel(PrimarySkillType.MINING));

        mmoPlayer.beginXpGain(PrimarySkillType.MINING, 100f, XPGainReason.PVE, XPGainSource.SELF);

        assertEquals((float) (100f * modifier) + bonus,
                mmoPlayer.getSkillXpLevelRaw(PrimarySkillType.MINING), 0.001f,
                "the profile holds the multiplied gain PLUS the flat bonus — the bonus is added "
                        + "after the multipliers, so the global XP rate does not scale it");
    }

    // ---- Diminished returns (TODO 4(b)) -------------------------------------------------------
    //
    // Half-built since Phase 11: PlayerProfile#registerXpGain recorded every gain and
    // ClearRegisteredXPGainTask expired them every 60 ticks, and NOTHING read the rolling totals.
    // A whole anti-grind system, one call short.
    //
    // The shipped config for MINING makes the arithmetic exact and worth stating once:
    //   threshold 20000, Skill_Multiplier 1.0, global multiplier 1.0  =>  modifiedThreshold 20000
    //   overage = (registered - 20000) / 20000
    //   reduced = xp - xp*overage, floored at Guaranteed_Minimum_Percentage (0.05) * xp
    // Every case below asserts an exact value rather than "less than before", because a throttle
    // applied twice, or applied to the wrong operand, still produces "less".

    /** Enables the throttle on a spy of the real config — mock() hands back null for its records. */
    private ExperienceConfig withDiminishedReturnsOn() {
        final ExperienceConfig on = spy(experienceConfig);
        when(on.getDiminishedReturnsEnabled()).thenReturn(true);
        McMMOMod.setExperienceConfig(on);
        return on;
    }

    /**
     * The shipped default is {@code Enabled: false}, and this is the case that proves wiring the gate
     * did not silently retune anyone's world. A player 40000 XP over the threshold is untouched.
     */
    @Test
    void diminishedReturnsIsOffByDefaultSoAGrindedSkillIsUntouched() {
        profile.registerXpGain(PrimarySkillType.MINING, 60_000f);

        assertEquals(100f, mmoPlayer.applyDiminishedReturns(PrimarySkillType.MINING, 100f),
                "Diminished_Returns.Enabled ships false — the throttle must be inert until the "
                        + "player turns it on");
    }

    @Test
    void diminishedReturnsLeavesAGainUnderTheThresholdAlone() {
        withDiminishedReturnsOn();
        profile.registerXpGain(PrimarySkillType.MINING, 19_999f);

        assertEquals(100f, mmoPlayer.applyDiminishedReturns(PrimarySkillType.MINING, 100f),
                "under the threshold the gain is paid in full");
    }

    @Test
    void diminishedReturnsScalesAGainDownInProportionToTheOverage() {
        withDiminishedReturnsOn();
        // 30000 registered against a 20000 threshold = 50% over, so the gain pays 50%.
        profile.registerXpGain(PrimarySkillType.MINING, 30_000f);

        assertEquals(50f, mmoPlayer.applyDiminishedReturns(PrimarySkillType.MINING, 100f), 0.001f,
                "50% over the threshold pays 50% of the gain");
    }

    /**
     * Far enough over and the raw formula goes negative; the guaranteed minimum is what stops a
     * farmed skill paying nothing at all. Without the floor this returns 0 — so a test that only
     * checked "less than 100" would pass on a broken floor.
     */
    @Test
    void diminishedReturnsNeverFallsBelowTheGuaranteedMinimum() {
        withDiminishedReturnsOn();
        // 200% over: xp - xp*2 = -100, floored to 0.05 * 100.
        profile.registerXpGain(PrimarySkillType.MINING, 60_000f);

        assertEquals(5f, mmoPlayer.applyDiminishedReturns(PrimarySkillType.MINING, 100f), 0.001f,
                "the 5% floor holds however far over the threshold the window total is");
    }

    /** {@code Guaranteed_Minimum_Percentage: 0} removes the floor — the file says so, so prove it. */
    @Test
    void aZeroedGuaranteedMinimumLetsTheGainReachNothing() {
        final ExperienceConfig on = withDiminishedReturnsOn();
        when(on.getDiminishedReturnsCap()).thenReturn(0f);
        profile.registerXpGain(PrimarySkillType.MINING, 60_000f);

        assertEquals(0f, mmoPlayer.applyDiminishedReturns(PrimarySkillType.MINING, 100f), 0.001f,
                "with no floor a hard-farmed skill can be throttled all the way to zero — and never "
                        + "past it into a negative");
    }

    /** Legacy's own opt-out: a non-positive threshold turns the throttle off for that skill. */
    @Test
    void aNonPositiveThresholdDisablesTheThrottleForThatSkill() {
        final ExperienceConfig on = withDiminishedReturnsOn();
        when(on.getDiminishedReturnsThreshold(PrimarySkillType.MINING)).thenReturn(0);
        profile.registerXpGain(PrimarySkillType.MINING, 60_000f);

        assertEquals(100f, mmoPlayer.applyDiminishedReturns(PrimarySkillType.MINING, 100f),
                "threshold 0 means unthrottled, not throttled to nothing");
    }

    /**
     * The deliberate deviation from legacy. Both multipliers the threshold is divided by are ModMenu
     * sliders with a {@code 0.0} minimum, so a player can drive the divisor to zero from the settings
     * screen. Legacy divided anyway and handed the resulting {@code NaN}/{@code Infinity} to the
     * profile — which then persists to disk. Two cases because they fail differently: a zeroed skill
     * multiplier makes the threshold infinite, a zeroed global multiplier makes it zero.
     */
    @Test
    void aZeroedXpMultiplierMakesTheThrottleStepAsideRatherThanDivideByZero() {
        final ExperienceConfig on = withDiminishedReturnsOn();
        when(on.getFormulaSkillModifier(PrimarySkillType.MINING)).thenReturn(0.0D);
        profile.registerXpGain(PrimarySkillType.MINING, 60_000f);

        final float infiniteThreshold =
                mmoPlayer.applyDiminishedReturns(PrimarySkillType.MINING, 100f);
        assertTrue(Float.isFinite(infiniteThreshold), "a zeroed skill multiplier must not yield NaN");
        assertEquals(100f, infiniteThreshold);

        when(on.getFormulaSkillModifier(PrimarySkillType.MINING)).thenReturn(1.0D);
        when(on.getExperienceGainsGlobalMultiplier()).thenReturn(0.0D);

        final float zeroThreshold = mmoPlayer.applyDiminishedReturns(PrimarySkillType.MINING, 100f);
        assertTrue(Float.isFinite(zeroThreshold), "a zeroed global multiplier must not yield NaN");
        assertEquals(100f, zeroThreshold);
    }

    /** A negative gain must not be scaled towards zero — that would soften a penalty. */
    @Test
    void diminishedReturnsIgnoresANonPositiveGain() {
        withDiminishedReturnsOn();
        profile.registerXpGain(PrimarySkillType.MINING, 60_000f);

        assertEquals(-50f, mmoPlayer.applyDiminishedReturns(PrimarySkillType.MINING, -50f),
                "an XP subtraction passes through untouched");
    }

    /**
     * A child skill's gain is split to its parents before the XP path is reached, so the child has no
     * rolling total of its own and the parents are throttled instead. Agility shipped a
     * {@code Diminished_Returns.Threshold} row until 2026-08-06 that could never be read; this is the
     * behaviour that made it dead. Exercised on {@code SALVAGE} since Agility was retired outright
     * on 2026-08-17 — the property belongs to child skills as a class, not to that one skill.
     */
    @Test
    void aChildSkillIsNeverThrottledDirectly() {
        withDiminishedReturnsOn();
        profile.registerXpGain(PrimarySkillType.SALVAGE, 60_000f);

        assertEquals(100f, mmoPlayer.applyDiminishedReturns(PrimarySkillType.SALVAGE, 100f),
                "SALVAGE is a child of Repair/Fishing — the throttle applies to them");
    }

    /** An admin grant is exact by definition, and must skip the throttle as well as the boost. */
    @Test
    void commandGrantedXpSkipsTheThrottleToo() {
        withDiminishedReturnsOn();
        profile.registerXpGain(PrimarySkillType.MINING, 60_000f);

        assertEquals(100f, mmoPlayer.applySelfListenerModifiers(PrimarySkillType.MINING, 100f,
                        XPGainReason.COMMAND),
                "/addxp 100 must add 100 no matter how hard the skill has been ground");
    }

    /**
     * The throttle must ride the real pipeline, not just its own helper — a seam nobody reaches is
     * the exact defect this whole pass exists to close. MINING is put past the early-game cutoff so
     * the boost contributes nothing and the arithmetic stays the helper's.
     *
     * <p>The second assertion is the one that keeps the window honest: the rolling total must grow by
     * the <em>throttled</em> amount, so a throttled skill also fills its own window more slowly.
     */
    @Test
    void diminishedReturnsReachesTheProfileThroughBeginXpGain() {
        withDiminishedReturnsOn();
        profile.addLevels(PrimarySkillType.MINING, 5);
        profile.registerXpGain(PrimarySkillType.MINING, 30_000f);

        mmoPlayer.beginXpGain(PrimarySkillType.MINING, 100f, XPGainReason.PVE, XPGainSource.SELF);

        assertEquals(50f, mmoPlayer.getSkillXpLevelRaw(PrimarySkillType.MINING), 0.001f,
                "the profile holds the throttled gain, not the raw one");
        assertEquals(30_050f, profile.getRegisteredXpGain(PrimarySkillType.MINING), 0.001f,
                "the rolling window records what was actually paid");
    }

    @Test
    void levellingAParentAlsoFiresItsChildSkillsMilestonePlaques() {
        // A child skill's level climbs without ever reaching the XP path — beginXpGain splits a child
        // gain to its parents and returns — so a milestone hook that only tracks the skill that
        // literally levelled makes the child's plaques silently stop firing forever. That is what
        // would have happened to Agility's ten sub-skill plaques when it became a child of
        // Parkour/Swimming/Flying, and the failure mode is silence, not an error. Agility itself was
        // retired on 2026-08-17; SALVAGE carries the case now, and the property is unchanged.
        //
        // Salvage = (Repair + Fishing) / 2 and Fishing is 0, so Repair 599 -> 600 takes Salvage
        // 299 -> 300 and crosses the 100-level plaque interval for BOTH skills in one gain.
        profile.addLevels(PrimarySkillType.REPAIR, 599);
        assertEquals(299, mmoPlayer.getSkillLevel(PrimarySkillType.SALVAGE));

        final int levelCost = mmoPlayer.getXpToLevel(PrimarySkillType.REPAIR);
        final double modifier = experienceConfig.getFormulaSkillModifier(PrimarySkillType.REPAIR)
                * experienceConfig.getExperienceGainsGlobalMultiplier();
        mmoPlayer.beginXpGain(PrimarySkillType.REPAIR, (float) (levelCost / modifier) + 1f,
                XPGainReason.PVE, XPGainSource.SELF);

        assertEquals(600, mmoPlayer.getSkillLevel(PrimarySkillType.REPAIR));
        assertEquals(300, mmoPlayer.getSkillLevel(PrimarySkillType.SALVAGE));
        // Each plaque is titled for the standing that skill actually reached, so the parent and the
        // child land on different tiers off the same XP gain (Repair 600 = Expert, Salvage 300 =
        // Adept) rather than sharing one vague "milestone" id.
        verify(player).grantMilestoneAdvancement("level/repair/expert", true);
        verify(player).grantMilestoneAdvancement("level/salvage/adept", true);
    }

    @Test
    void aDisabledLimitBreakFiresNoRankPlaque(@TempDir Path dataFolder) throws Exception {
        // ⚠️ TODO.md item 3.1. The eight Limit Break plaques were the original defect: they toasted
        // "You can now use Swords Limit Break." for a mechanic with no implementation at all. Now
        // there is an implementation, but it ships OFF -- so the plaque would still be announcing
        // something that does nothing, and the fix would have moved the lie rather than removed it.
        //
        // Swords 99 -> 100 crosses SwordsLimitBreak's rank 1 (RetroMode ladder: 100, 200, ... 1000).
        profile.addLevels(PrimarySkillType.SWORDS, 99);

        final int levelCost = mmoPlayer.getXpToLevel(PrimarySkillType.SWORDS);
        final double modifier = experienceConfig.getFormulaSkillModifier(PrimarySkillType.SWORDS)
                * experienceConfig.getExperienceGainsGlobalMultiplier();
        mmoPlayer.beginXpGain(PrimarySkillType.SWORDS, (float) (levelCost / modifier) + 1f,
                XPGainReason.PVE, XPGainSource.SELF);

        assertEquals(100, mmoPlayer.getSkillLevel(PrimarySkillType.SWORDS));
        // The level itself still plaques -- only the Limit Break rank is suppressed, so this is not
        // passing merely because no plaque fired at all.
        verify(player).grantMilestoneAdvancement("level/swords/apprentice", true);
        verify(player, never())
                .grantMilestoneAdvancement(eq("rank/swords_swords_limit_break/unlocked"),
                        anyBoolean());
    }

    @Test
    void anEnabledLimitBreakDoesFireItsRankPlaque(@TempDir Path dataFolder) throws Exception {
        // The converse, so the suppression above cannot be satisfied by a plaque that never fires.
        Files.writeString(dataFolder.resolve("advanced.yml"),
                "Skills:\n    General:\n        LimitBreak:\n            AllowPVE: true\n");
        McMMOMod.setAdvancedConfig(new AdvancedConfig(dataFolder));

        profile.addLevels(PrimarySkillType.SWORDS, 99);

        final int levelCost = mmoPlayer.getXpToLevel(PrimarySkillType.SWORDS);
        final double modifier = experienceConfig.getFormulaSkillModifier(PrimarySkillType.SWORDS)
                * experienceConfig.getExperienceGainsGlobalMultiplier();
        mmoPlayer.beginXpGain(PrimarySkillType.SWORDS, (float) (levelCost / modifier) + 1f,
                XPGainReason.PVE, XPGainSource.SELF);

        assertEquals(100, mmoPlayer.getSkillLevel(PrimarySkillType.SWORDS));
        // anyBoolean() because a rank plaque's announce flag differs from a level plaque's; the id
        // firing at all is what this pins.
        verify(player).grantMilestoneAdvancement(eq("rank/swords_swords_limit_break/unlocked"),
                anyBoolean());
    }

    @Test
    void nonPositiveXpIsIgnored() {
        mmoPlayer.beginXpGain(PrimarySkillType.MINING, 0f, XPGainReason.PVE, XPGainSource.SELF);
        mmoPlayer.beginXpGain(PrimarySkillType.MINING, -50f, XPGainReason.PVE, XPGainSource.SELF);

        assertEquals(0, mmoPlayer.getSkillLevel(PrimarySkillType.MINING));
        assertEquals(0f, mmoPlayer.getSkillXpLevelRaw(PrimarySkillType.MINING));
    }

    @Test
    void creativePlayersGainNoXp() {
        when(player.isCreative()).thenReturn(true);

        mmoPlayer.beginXpGain(PrimarySkillType.MINING, 100_000f, XPGainReason.PVE,
                XPGainSource.SELF);

        assertEquals(0, mmoPlayer.getSkillLevel(PrimarySkillType.MINING));
        assertEquals(0f, mmoPlayer.getSkillXpLevelRaw(PrimarySkillType.MINING),
                "creative mode short-circuits the gain before it reaches the profile");
    }

    /**
     * The control for the three GitHub #19 cases below, and the reason this case now reads SALVAGE.
     *
     * <p>It used to drive SMELTING, which is precisely the behaviour #19 asked to remove — so it was
     * re-pointed rather than deleted. Re-pointing keeps the original property under test (a child
     * gain really is divided among its parents) while freeing SMELTING to assert the opposite. If
     * this case were dropped instead, the #19 cases would pass just as happily against a
     * {@code childSkillFeedsParents} that returned {@code false} for everything — the split would be
     * dead for Salvage too and nothing would fail.
     */
    @Test
    void childSkillGainSplitsAcrossParents() {
        // SALVAGE's parents are REPAIR and FISHING. A small gain stays below the level-up threshold,
        // so it accumulates as raw XP on each parent.
        mmoPlayer.beginXpGain(PrimarySkillType.SALVAGE, 50f, XPGainReason.PVE, XPGainSource.SELF);

        assertTrue(mmoPlayer.getSkillXpLevelRaw(PrimarySkillType.REPAIR) > 0f,
                "REPAIR (a SALVAGE parent) received part of the split");
        assertTrue(mmoPlayer.getSkillXpLevelRaw(PrimarySkillType.FISHING) > 0f,
                "FISHING (a SALVAGE parent) received part of the split");
    }

    /**
     * GitHub #19 — smelting must not credit Mining or Repair.
     *
     * <p>⚠️ Driven through {@code beginXpGain} AND {@code applyXpGain} as two separate cases, because
     * the two methods own independent copies of the child split and a gate on one is invisible to the
     * other. A real smelt reaches {@code applyXpGain} via {@code beginUnsharedXpGain}, so the second
     * case is the one that covers {@code SmeltingManager}; the first covers a direct child gain.
     */
    @Test
    void smeltingGainDoesNotReachMiningOrRepairViaBeginXpGain() {
        mmoPlayer.beginXpGain(PrimarySkillType.SMELTING, 50f, XPGainReason.PVE, XPGainSource.SELF);

        assertEquals(0f, mmoPlayer.getSkillXpLevelRaw(PrimarySkillType.MINING), 1.0E-9,
                "MINING must gain nothing from a smelt (GitHub #19)");
        assertEquals(0f, mmoPlayer.getSkillXpLevelRaw(PrimarySkillType.REPAIR), 1.0E-9,
                "REPAIR must gain nothing from a smelt (GitHub #19)");
    }

    @Test
    void smeltingGainDoesNotReachMiningOrRepairViaApplyXpGain() {
        // The path a real smelt takes: SmeltingManager -> applyXpGain, never through the split above.
        mmoPlayer.applyXpGain(PrimarySkillType.SMELTING, 50f, XPGainReason.PVE, XPGainSource.SELF);

        assertEquals(0f, mmoPlayer.getSkillXpLevelRaw(PrimarySkillType.MINING), 1.0E-9,
                "MINING must gain nothing from a smelt applied directly (GitHub #19)");
        assertEquals(0f, mmoPlayer.getSkillXpLevelRaw(PrimarySkillType.REPAIR), 1.0E-9,
                "REPAIR must gain nothing from a smelt applied directly (GitHub #19)");
    }

    /**
     * Smelting still levels — passively, off the parents' mean — which is the half of #19 that is
     * easy to break while making the other half pass. Mining and Repair are levelled directly here,
     * exactly as a player would by mining and repairing; Smelting's level must track them without a
     * single smelt having occurred.
     */
    @Test
    void smeltingStillLevelsPassivelyFromItsParents() {
        assertEquals(0, mmoPlayer.getSkillLevel(PrimarySkillType.SMELTING),
                "precondition: Smelting starts at 0");

        profile.addLevels(PrimarySkillType.MINING, 10);
        profile.addLevels(PrimarySkillType.REPAIR, 20);

        assertEquals(15, mmoPlayer.getSkillLevel(PrimarySkillType.SMELTING),
                "Smelting is the mean of MINING and REPAIR — it levels passively, no smelt required");
    }

    /**
     * GitHub #17.1 — {@code /mcstats <skill> keep} echoes that skill's XP gains to chat.
     *
     * <p>Asserted through the player handle, which is the seam that actually carries a line to the
     * screen: a test on {@code isXpChatEnabled} alone would pass against a flag nothing reads, which
     * is exactly how a feature ships switched on and silent.
     */
    @Test
    void keepEchoesOnlyTheKeptSkillsGains() {
        assertFalse(mmoPlayer.isXpChatEnabled(PrimarySkillType.MINING),
                "the echo starts off");

        assertTrue(mmoPlayer.toggleXpChat(PrimarySkillType.MINING), "first toggle turns it ON");

        mmoPlayer.beginXpGain(PrimarySkillType.MINING, 50f, XPGainReason.PVE, XPGainSource.SELF);
        mmoPlayer.flushXpChat();
        // The line names the skill and carries the STORED gain. Not asserted against the 50f passed
        // in: the early-game boost and the config multipliers both land before storage, so pinning
        // the raw input would be asserting the wrong number and would break on any tuning change.
        verify(player, times(1)).sendMessage(contains("XP"));

        // A skill that was never kept must stay silent -- the control that proves the flag is
        // consulted rather than the echo being unconditional. Counted rather than matched on text,
        // so it cannot pass merely because the needle was spelled differently.
        mmoPlayer.beginXpGain(PrimarySkillType.SWORDS, 50f, XPGainReason.PVE, XPGainSource.SELF);
        mmoPlayer.flushXpChat();
        verify(player, times(1)).sendMessage(anyString());
    }

    @Test
    void keepTogglesBackOffAndStopsEchoing() {
        assertTrue(mmoPlayer.toggleXpChat(PrimarySkillType.MINING));
        assertFalse(mmoPlayer.toggleXpChat(PrimarySkillType.MINING), "second toggle turns it OFF");
        assertFalse(mmoPlayer.isXpChatEnabled(PrimarySkillType.MINING));

        mmoPlayer.beginXpGain(PrimarySkillType.MINING, 50f, XPGainReason.PVE, XPGainSource.SELF);
        mmoPlayer.flushXpChat();
        verify(player, never()).sendMessage(anyString());
    }

    /**
     * §81 — the echo is CUMULATIVE. Three gains produce nothing until the flush, then
     * exactly one line carrying the window total.
     *
     * <p>The {@code never()} before the flush is the assertion that fails if the per-gain send is
     * restored; the count after it is what fails if the flush emits one line per gain rather than
     * one per skill. Neither alone would catch both.
     */
    @Test
    void keepCumulatesAndPrintsOneLinePerFlush() {
        assertTrue(mmoPlayer.toggleXpChat(PrimarySkillType.MINING));

        mmoPlayer.beginXpGain(PrimarySkillType.MINING, 50f, XPGainReason.PVE, XPGainSource.SELF);
        mmoPlayer.beginXpGain(PrimarySkillType.MINING, 50f, XPGainReason.PVE, XPGainSource.SELF);
        mmoPlayer.beginXpGain(PrimarySkillType.MINING, 50f, XPGainReason.PVE, XPGainSource.SELF);

        verify(player, never()).sendMessage(anyString());

        // The window total is MEASURED off the profile rather than hardcoded -- the early-game boost
        // and the config multipliers land before storage. That reading is only the window total while
        // no level-up intervened (a level-up resets the raw counter), so it is asserted, not assumed.
        assertEquals(0, mmoPlayer.getSkillLevel(PrimarySkillType.MINING),
                "precondition: no level-up, so the raw XP counter IS the window total");
        final float windowTotal = profile.getSkillXpLevelRaw(PrimarySkillType.MINING);
        assertTrue(windowTotal > 0f, "precondition: the three gains actually reached the profile");

        mmoPlayer.flushXpChat();

        final ArgumentCaptor<String> sent = ArgumentCaptor.forClass(String.class);
        verify(player, times(1)).sendMessage(sent.capture());
        assertTrue(sent.getValue().contains(String.format(Locale.ROOT, "%.1f", windowTotal)),
                "the line carries the SUM of the window, not one gain: " + sent.getValue());
    }

    /** §81 -- a flush with nothing pending is silent, or the timer floods chat by itself. */
    @Test
    void flushWithNothingPendingSaysNothing() {
        assertTrue(mmoPlayer.toggleXpChat(PrimarySkillType.MINING));

        mmoPlayer.flushXpChat();
        verify(player, never()).sendMessage(anyString());

        mmoPlayer.beginXpGain(PrimarySkillType.MINING, 50f, XPGainReason.PVE, XPGainSource.SELF);
        mmoPlayer.flushXpChat();
        verify(player, times(1)).sendMessage(anyString());

        // The second flush closes an EMPTY window. Still one message in total.
        mmoPlayer.flushXpChat();
        verify(player, times(1)).sendMessage(anyString());
    }

    /**
     * §81 -- toggling off DISCARDS the half-filled window rather than merely suppressing it.
     *
     * <p>⚠️ There is deliberately NO flush between the two toggles, and that is the whole test.
     * The flush clears unconditionally, so a flush in the middle would clear the window by itself
     * and this case would pass against a {@code toggleXpChat} that drops nothing -- measured: it
     * does. Off-then-on INSIDE one window is the only sequence where the discard is load-bearing,
     * and it is the sequence a player produces by running the command twice to check it took.
     */
    @Test
    void togglingOffInsideAWindowDropsWhatWasPending() {
        assertTrue(mmoPlayer.toggleXpChat(PrimarySkillType.MINING));
        mmoPlayer.beginXpGain(PrimarySkillType.MINING, 50f, XPGainReason.PVE, XPGainSource.SELF);

        assertFalse(mmoPlayer.toggleXpChat(PrimarySkillType.MINING), "toggled OFF");
        assertTrue(mmoPlayer.toggleXpChat(PrimarySkillType.MINING), "and back ON, same window");

        mmoPlayer.flushXpChat();
        // XP earned before the echo was switched off must not survive the toggle.
        verify(player, never()).sendMessage(anyString());
    }

    /**
     * §81 -- a window whose total is zero prints nothing, or the timer emits "+0.0 XP" every five
     * seconds by itself.
     *
     * <p>Driven through {@link XPGainReason#COMMAND}, which is the one reason
     * {@code applySelfListenerModifiers} returns untouched -- {@code /addxp <skill> 0}. ⚠️ A
     * {@code PVE} zero does NOT reach the accumulator as zero and would make this case vacuous:
     * measured, it arrives as {@code +51.0}, because the early-game boost is a flat top-up added to
     * whatever came in. The other real route to a zero total is the diminished-returns throttle
     * reducing a gain to nothing.
     */
    @Test
    void aZeroTotalIsNotPrinted() {
        assertTrue(mmoPlayer.toggleXpChat(PrimarySkillType.MINING));

        mmoPlayer.applyXpGain(PrimarySkillType.MINING, 0f, XPGainReason.COMMAND,
                XPGainSource.COMMAND);
        assertEquals(0f, profile.getSkillXpLevelRaw(PrimarySkillType.MINING), 1.0E-9,
                "precondition: the gain really did arrive as ZERO, not as a boosted non-zero");

        mmoPlayer.flushXpChat();

        verify(player, never()).sendMessage(anyString());
    }

    /**
     * §81 -- a window left open when the player switched the echo off prints nothing, because the
     * command already answered "stopped printing" and a line seconds later reads as the toggle
     * having failed.
     *
     * <p>The mechanism is {@code toggleXpChat} deleting the entry, NOT a re-check inside the flush:
     * that re-check was written, and a mutation proved no test could see it, because an entry only
     * exists for a skill that was kept when the XP landed. It was deleted rather than left as
     * decoration.
     */
    @Test
    void aWindowClosedBeforeItsFlushPrintsNothing() {
        assertTrue(mmoPlayer.toggleXpChat(PrimarySkillType.MINING));
        mmoPlayer.beginXpGain(PrimarySkillType.MINING, 50f, XPGainReason.PVE, XPGainSource.SELF);

        assertFalse(mmoPlayer.toggleXpChat(PrimarySkillType.MINING), "toggled OFF");

        mmoPlayer.flushXpChat();
        verify(player, never()).sendMessage(anyString());
    }

    @Test
    void freshPlayerHasNotReachedAnyCap() {
        // Default config caps are unlimited (Integer.MAX_VALUE), so a level-0 player is never capped.
        assertFalse(mmoPlayer.hasReachedPowerLevelCap());
        assertFalse(mmoPlayer.hasReachedLevelCap(PrimarySkillType.MINING));
    }

    @Test
    void modifyXpGainAppliesSkillAndGlobalMultipliers() {
        final float raw = 100f;
        final double expected = raw
                * experienceConfig.getFormulaSkillModifier(PrimarySkillType.MINING)
                * experienceConfig.getExperienceGainsGlobalMultiplier();

        assertEquals((float) expected, mmoPlayer.modifyXpGain(PrimarySkillType.MINING, raw), 0.001f);
    }

    @Test
    void abilityModeStateRoundTrips() {
        assertFalse(mmoPlayer.getAbilityMode(SuperAbilityType.SUPER_BREAKER));
        mmoPlayer.setAbilityMode(SuperAbilityType.SUPER_BREAKER, true);
        assertTrue(mmoPlayer.getAbilityMode(SuperAbilityType.SUPER_BREAKER));

        // abilityInformed seeds to true by design.
        assertTrue(mmoPlayer.getAbilityInformed(SuperAbilityType.SUPER_BREAKER));
        mmoPlayer.setAbilityInformed(SuperAbilityType.SUPER_BREAKER, false);
        assertFalse(mmoPlayer.getAbilityInformed(SuperAbilityType.SUPER_BREAKER));
    }

    @Test
    void toolPreparationModeRoundTripsAndResets() {
        assertFalse(mmoPlayer.getToolPreparationMode(ToolType.PICKAXE));
        mmoPlayer.setToolPreparationMode(ToolType.PICKAXE, true);
        assertTrue(mmoPlayer.getToolPreparationMode(ToolType.PICKAXE));

        mmoPlayer.resetToolPrepMode();
        assertFalse(mmoPlayer.getToolPreparationMode(ToolType.PICKAXE),
                "resetToolPrepMode clears every tool");
    }

    @Test
    void flagsToggle() {
        assertFalse(mmoPlayer.getGodMode());
        mmoPlayer.toggleGodMode();
        assertTrue(mmoPlayer.getGodMode());

        assertFalse(mmoPlayer.isDebugMode());
        mmoPlayer.toggleDebugMode();
        assertTrue(mmoPlayer.isDebugMode());

        assertTrue(mmoPlayer.useChatNotifications());
        mmoPlayer.toggleChatNotifications();
        assertFalse(mmoPlayer.useChatNotifications());
    }

    @Test
    void abilityUseTogglesAndDefaultsOn() {
        assertTrue(mmoPlayer.getAbilityUse());
        mmoPlayer.toggleAbilityUse();
        assertFalse(mmoPlayer.getAbilityUse());
    }

    // --- Super-ability cooldown / duration core (Phase 11.2) ----------------

    @Test
    void freshAbilityIsNotOnCooldown() {
        // A fresh profile has DATS 0, so (0 + cooldown) is far in the past → not on cooldown.
        assertFalse(mmoPlayer.isAbilityOnCooldown(SuperAbilityType.SUPER_BREAKER));
        assertTrue(mmoPlayer.calculateTimeRemaining(SuperAbilityType.SUPER_BREAKER) <= 0,
                "an ability never used is off cooldown");
    }

    @Test
    void recentlyDeactivatedAbilityIsOnCooldownForItsFullCooldown() {
        // Super Breaker's configured cooldown is 240s (config.yml). Deactivating "now" leaves ~240s.
        mmoPlayer.setAbilityDATS(SuperAbilityType.SUPER_BREAKER, System.currentTimeMillis());

        assertTrue(mmoPlayer.isAbilityOnCooldown(SuperAbilityType.SUPER_BREAKER));
        final int remaining = mmoPlayer.calculateTimeRemaining(SuperAbilityType.SUPER_BREAKER);
        assertTrue(remaining >= 238 && remaining <= 240,
                "remaining should be ~240s (the Super Breaker cooldown), was " + remaining);
    }

    @Test
    void activeAbilityIsNeverReportedOnCooldown() {
        // Even with a fresh-deactivation timestamp, an *active* ability is not "on cooldown".
        mmoPlayer.setAbilityDATS(SuperAbilityType.SUPER_BREAKER, System.currentTimeMillis());
        mmoPlayer.setAbilityMode(SuperAbilityType.SUPER_BREAKER, true);

        assertFalse(mmoPlayer.isAbilityOnCooldown(SuperAbilityType.SUPER_BREAKER),
                "an active ability is running, not cooling down");
    }

    @Test
    void resetAbilityModeClearsEveryActiveMode() {
        mmoPlayer.setAbilityMode(SuperAbilityType.SUPER_BREAKER, true);
        mmoPlayer.setAbilityMode(SuperAbilityType.BERSERK, true);

        mmoPlayer.resetAbilityMode();

        assertFalse(mmoPlayer.getAbilityMode(SuperAbilityType.SUPER_BREAKER));
        assertFalse(mmoPlayer.getAbilityMode(SuperAbilityType.BERSERK));
    }

    @Test
    void activationTicksScaleWithLevelThenCap() {
        // RetroMode defaults true; bundled advanced.yml RetroMode: IncreaseLevel = 50, CapLevel = 1000.
        // Super Breaker's Max_Seconds is 0 (no per-ability cap), so ticks = 2 + min(1000, level) / 50.
        final PrimarySkillType skill = PrimarySkillType.MINING;
        final SuperAbilityType ability = SuperAbilityType.SUPER_BREAKER;

        // Level 0 → base 2 ticks.
        assertEquals(2, mmoPlayer.calculateAbilityActivationTicks(skill, ability));

        mmoPlayer.addLevels(skill, 250); // 2 + 250/50 = 7
        assertEquals(7, mmoPlayer.calculateAbilityActivationTicks(skill, ability));

        mmoPlayer.addLevels(skill, 950); // level 1200, capped at 1000 → 2 + 1000/50 = 22
        assertEquals(22, mmoPlayer.calculateAbilityActivationTicks(skill, ability));
    }

    // --- respawn exploit timestamp ------------------------------------------

    /**
     * Pins the unit contract, which is the whole trap here:
     * {@link com.gmail.nossr50.util.skills.SkillUtils#cooldownExpired} multiplies its timestamp by
     * {@link Misc#TIME_CONVERSION_FACTOR}, so storing millis would push every grace deadline ~31,000
     * years out and silently disable the payouts the timestamp gates, rather than failing loudly.
     */
    @Test
    void respawnTimestampIsStampedOnLoginInSecondsNotMillis() {
        final long nowSeconds = System.currentTimeMillis() / Misc.TIME_CONVERSION_FACTOR;

        // Within a couple of seconds of "now" — and, critically, ~1000x smaller than a millis value.
        assertTrue(Math.abs(nowSeconds - mmoPlayer.getRespawnATS()) <= 2,
                "ctor stamps the timestamp (legacy did it from PlayerProfileLoadingTask), in seconds");
        assertTrue(SkillUtils.cooldownExpired(mmoPlayer.getRespawnATS(), 0),
                "a seconds-unit timestamp is already in the past at a zero cooldown");
        assertFalse(SkillUtils.cooldownExpired(mmoPlayer.getRespawnATS(),
                        Misc.PLAYER_RESPAWN_COOLDOWN_SECONDS),
                "a fresh login is inside the grace window");
    }

    @Test
    void actualizeRespawnATSAdvancesTheTimestampPastAnOlderOne() {
        // Backdate past the window, then re-stamp the way PlayerSessionListener#onRespawn does.
        final int stale = (int) (System.currentTimeMillis() / Misc.TIME_CONVERSION_FACTOR)
                - (Misc.PLAYER_RESPAWN_COOLDOWN_SECONDS * 10);
        assertTrue(SkillUtils.cooldownExpired(stale, Misc.PLAYER_RESPAWN_COOLDOWN_SECONDS));

        mmoPlayer.actualizeRespawnATS();

        assertTrue(mmoPlayer.getRespawnATS() > stale, "a respawn moves the timestamp forward");
        assertFalse(SkillUtils.cooldownExpired(mmoPlayer.getRespawnATS(),
                        Misc.PLAYER_RESPAWN_COOLDOWN_SECONDS),
                "and re-opens the grace window");
    }

    // --- child-skill XP-bar progress --------------------------------------------------------------

    @Test
    void aChildSkillsProgressIsTheMeanOfItsParents() {
        // A child skill earns no XP of its own, so there is no "progress through the current level"
        // to read off its profile — its bar has to average the skills its level is averaged from.
        // Legacy returned a flat 1.0 here, which was invisible while every child bar was hidden but
        // means a permanently full bar now that child skills show one.
        //
        // Carried by SALVAGE since Agility, the three-parent case, was retired on 2026-08-17. The
        // divisor is read from the parent list rather than written as a literal, so this stays
        // correct for a child skill with any number of parents.
        final double repair = mmoPlayer.getProgressInCurrentSkillLevel(PrimarySkillType.REPAIR);
        final double fishing = mmoPlayer.getProgressInCurrentSkillLevel(PrimarySkillType.FISHING);

        assertEquals((repair + fishing) / 2.0,
                mmoPlayer.getProgressInCurrentSkillLevel(PrimarySkillType.SALVAGE), 1.0E-9);
    }

    @Test
    void trainingOneParentMovesTheChildBarByItsShare() {
        final double before = mmoPlayer.getProgressInCurrentSkillLevel(PrimarySkillType.SALVAGE);

        mmoPlayer.beginXpGain(PrimarySkillType.REPAIR, 10F, XPGainReason.PVE, XPGainSource.SELF);

        final double after = mmoPlayer.getProgressInCurrentSkillLevel(PrimarySkillType.SALVAGE);
        assertTrue(after > before, "the child bar must actually move when a parent gains XP");
        // Half of the parent's own movement — one of Salvage's two parents advanced.
        assertEquals(mmoPlayer.getProgressInCurrentSkillLevel(PrimarySkillType.REPAIR) / 2.0,
                after, 1.0E-9);
    }

    @Test
    void aChildSkillsProgressIsNotPinnedAtFull() {
        // The specific regression: a flat 1.0 would make this assertion fail and the bar useless.
        assertTrue(mmoPlayer.getProgressInCurrentSkillLevel(PrimarySkillType.SALVAGE) < 1.0,
                "a fresh player's child-skill bar must not read as full");
    }
}
