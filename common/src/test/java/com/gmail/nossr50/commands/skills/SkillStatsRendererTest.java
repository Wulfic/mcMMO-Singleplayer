package com.gmail.nossr50.commands.skills;

import static org.mockito.Mockito.lenient;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import com.gmail.nossr50.datatypes.player.PlayerProfile;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.PlatformPlayer;
import com.gmail.nossr50.skills.movement.MovementManager;
import com.gmail.nossr50.skills.alchemy.AlchemyManager;
import com.gmail.nossr50.skills.archery.ArcheryManager;
import com.gmail.nossr50.skills.axes.AxesManager;
import com.gmail.nossr50.skills.cooking.CookingManager;
import com.gmail.nossr50.skills.crossbows.CrossbowsManager;
import com.gmail.nossr50.skills.excavation.ExcavationManager;
import com.gmail.nossr50.skills.fishing.FishingManager;
import com.gmail.nossr50.skills.herbalism.HerbalismManager;
import com.gmail.nossr50.skills.hunter.HunterManager;
import com.gmail.nossr50.skills.husbandry.HusbandryManager;
import com.gmail.nossr50.skills.maces.MacesManager;
import com.gmail.nossr50.skills.mining.MiningManager;
import com.gmail.nossr50.skills.repair.RepairManager;
import com.gmail.nossr50.skills.salvage.SalvageManager;
import com.gmail.nossr50.skills.smelting.SmeltingManager;
import com.gmail.nossr50.skills.spears.SpearsManager;
import com.gmail.nossr50.skills.stealth.StealthManager;
import com.gmail.nossr50.skills.swords.SwordsManager;
import com.gmail.nossr50.skills.taming.TamingManager;
import com.gmail.nossr50.skills.tridents.TridentsManager;
import com.gmail.nossr50.skills.unarmed.UnarmedManager;
import com.gmail.nossr50.skills.unarmored.UnarmoredManager;
import com.gmail.nossr50.skills.woodcutting.WoodcuttingManager;
import com.gmail.nossr50.util.McTestRegistries;
import com.gmail.nossr50.util.player.UserManager;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import com.gmail.nossr50.platform.text.TextUtils;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Exercises the {@code /mcstats <skill>} renderer against the real bundled configs: the shared header
 * / sub-skill list (base {@link SkillStatsRenderer}), the Mining effect stats
 * ({@link MiningStatsRenderer}), and the {@link GenericSkillStatsRenderer} fallback. RetroMode is on
 * by default, so every Mining sub-skill has unlocked by level 1000 and none at level 0
 * ({@code skillranks.yml}).
 */
class SkillStatsRendererTest {

    private static final UUID PLAYER_ID = UUID.fromString("00000000-0000-0000-0000-0000000000e7");

    /** An unparsed legacy colour code: the simplified {@code &} form the locale files are written in. */
    private static final Pattern LEGACY_CODE = Pattern.compile("&[0-9a-fk-orA-FK-OR]");

    private McMMOPlayer mmoPlayer;

    /** A field rather than a local: the Hunter tests below stub the kill map on it. */
    private PlayerProfile profile;

    @BeforeAll
    static void bootstrapRegistries() {
        McTestRegistries.bootstrap();
    }

    @BeforeEach
    void setUp(@TempDir Path dataFolder) {
        McMMOMod.setGeneralConfig(new GeneralConfig(dataFolder));
        McMMOMod.setRankConfig(new RankConfig(dataFolder));
        McMMOMod.setAdvancedConfig(new AdvancedConfig(dataFolder));

        final PlatformPlayer platformPlayer = mock(PlatformPlayer.class);
        lenient().when(platformPlayer.locale()).thenReturn(McLocale.ENGLISH);
        when(platformPlayer.getUniqueId()).thenReturn(PLAYER_ID);

        mmoPlayer = mock(McMMOPlayer.class);
        lenient().when(mmoPlayer.locale()).thenReturn(McLocale.ENGLISH);
        when(mmoPlayer.getPlayer()).thenReturn(platformPlayer);

        profile = mock(PlayerProfile.class);
        when(profile.getSkillXpLevel(PrimarySkillType.MINING)).thenReturn(123);
        when(profile.getXpToLevel(PrimarySkillType.MINING)).thenReturn(456);
        when(mmoPlayer.getProfile()).thenReturn(profile);

        when(mmoPlayer.getMiningManager()).thenReturn(new MiningManager(mmoPlayer));
        when(mmoPlayer.getExcavationManager()).thenReturn(new ExcavationManager(mmoPlayer));
        when(mmoPlayer.getSwordsManager()).thenReturn(new SwordsManager(mmoPlayer));
        when(mmoPlayer.getAxesManager()).thenReturn(new AxesManager(mmoPlayer));
        when(mmoPlayer.getUnarmedManager()).thenReturn(new UnarmedManager(mmoPlayer));
        when(mmoPlayer.getCrossbowsManager()).thenReturn(new CrossbowsManager(mmoPlayer));
        when(mmoPlayer.getTridentsManager()).thenReturn(new TridentsManager(mmoPlayer));
        when(mmoPlayer.getMacesManager()).thenReturn(new MacesManager(mmoPlayer));
        when(mmoPlayer.getSpearsManager()).thenReturn(new SpearsManager(mmoPlayer));
        when(mmoPlayer.getRepairManager()).thenReturn(new RepairManager(mmoPlayer));
        when(mmoPlayer.getSalvageManager()).thenReturn(new SalvageManager(mmoPlayer));
        when(mmoPlayer.getSmeltingManager()).thenReturn(new SmeltingManager(mmoPlayer));
        when(mmoPlayer.getWoodcuttingManager()).thenReturn(new WoodcuttingManager(mmoPlayer));
        when(mmoPlayer.getHerbalismManager()).thenReturn(new HerbalismManager(mmoPlayer));
        when(mmoPlayer.getArcheryManager()).thenReturn(new ArcheryManager(mmoPlayer));
        when(mmoPlayer.getMovementManager()).thenReturn(new MovementManager(mmoPlayer));
        when(mmoPlayer.getTamingManager()).thenReturn(new TamingManager(mmoPlayer));
        when(mmoPlayer.getFishingManager()).thenReturn(new FishingManager(mmoPlayer));
        when(mmoPlayer.getAlchemyManager()).thenReturn(new AlchemyManager(mmoPlayer));
        // Pass 2. Without these the renderers below see a null manager and silently emit no stats,
        // which would make every assertion in pass2RenderersEmitAStatsSectionAtMaxLevel vacuous.
        when(mmoPlayer.getHusbandryManager()).thenReturn(new HusbandryManager(mmoPlayer));
        when(mmoPlayer.getStealthManager()).thenReturn(new StealthManager(mmoPlayer));
        when(mmoPlayer.getUnarmoredManager()).thenReturn(new UnarmoredManager(mmoPlayer));
        when(mmoPlayer.getHunterManager()).thenReturn(new HunterManager(mmoPlayer));
        when(mmoPlayer.getCookingManager()).thenReturn(new CookingManager(mmoPlayer));
        // ⚠️ Not optional bookkeeping: RankUtils.getRank(PlatformPlayer, ...) resolves back through
        // UserManager, so an untracked player reads rank 0 for everything and every rank-driven stat
        // line below would silently measure the no-op path.
        UserManager.track(mmoPlayer);
    }

    @AfterEach
    void tearDown() {
        McMMOMod.setGeneralConfig(null);
        McMMOMod.setRankConfig(null);
        McMMOMod.setAdvancedConfig(null);
        UserManager.clearAll();
    }

    private List<String> render(SkillStatsRenderer renderer) {
        final List<String> lines = new ArrayList<>();
        renderer.render(mmoPlayer, line -> lines.add(TextUtils.toText(line).getString()));
        return lines;
    }

    private boolean anyLineContains(List<String> lines, String needle) {
        return lines.stream().anyMatch(line -> line.contains(needle));
    }

    @Test
    void miningAtMaxLevelShowsHeaderSubSkillsAndEffectStats() {
        when(mmoPlayer.getSkillLevel(PrimarySkillType.MINING)).thenReturn(1000);

        final List<String> lines = render(new MiningStatsRenderer());

        assertTrue(anyLineContains(lines, "Mining"), "header carries the skill name");
        // The level line ("LVL: ... XP(...)"); the number itself is MessageFormat-grouped ("1,000"),
        // so assert the stable literal rather than the raw digits.
        assertTrue(anyLineContains(lines, "LVL"), "header shows the level line; lines=" + lines);
        assertTrue(anyLineContains(lines, "Super Breaker"), "sub-skill list names Super Breaker");
        // Effect stats: the Double Drop chance line (stat label from the locale).
        assertTrue(anyLineContains(lines, "Double Drop Chance"),
                "an unlocked skill shows its effect stats; lines=" + lines);
    }

    @Test
    void miningAtZeroShowsLockedSubSkillsAndNoEffectStats() {
        when(mmoPlayer.getSkillLevel(PrimarySkillType.MINING)).thenReturn(0);

        final List<String> lines = render(new MiningStatsRenderer());

        assertTrue(anyLineContains(lines, "Locked"), "locked sub-skills are marked Locked");
        assertFalse(anyLineContains(lines, "Double Drop Chance"),
                "no effect stats before anything is unlocked");
    }

    /**
     * GitHub #17.7 — the "Bonus Drop Chance While Active" line is gone as redundant.
     *
     * <p>⚠️ Paired with a positive assertion on the line that STAYS. On its own, an assertFalse on a
     * label passes just as happily when the whole Mining screen fails to render — which is the exact
     * shape of vacuity this suite has been bitten by before. The duration line proves the screen is
     * really there and really has a Super Breaker block to have dropped a line from.
     */
    @Test
    void miningNoLongerShowsTheRedundantBonusDropChanceWhileActiveLine() {
        when(mmoPlayer.getSkillLevel(PrimarySkillType.MINING)).thenReturn(1000);

        final List<String> lines = render(new MiningStatsRenderer());

        assertTrue(anyLineContains(lines, "Super Breaker Length"),
                "precondition: the Super Breaker block still renders its duration; lines=" + lines);
        assertFalse(anyLineContains(lines, "Bonus Drop Chance While Active"),
                "GitHub #17.7: the redundant line must be gone; lines=" + lines);
    }

    /**
     * GitHub #17.6 — a super-ability duration used to render as a bare "Duration: 5".
     *
     * <p>The value is asserted too, not just the word "Seconds": the unit is applied by
     * {@code calculateLength}, and a template that dropped its argument would still print the word.
     */
    @Test
    void superAbilityDurationCarriesItsUnit() {
        when(mmoPlayer.getSkillLevel(PrimarySkillType.MINING)).thenReturn(1000);

        final List<String> lines = render(new MiningStatsRenderer());

        final String line = lines.stream().filter(l -> l.contains("Super Breaker Length"))
                .findFirst().orElse(null);
        assertNotNull(line, "the Super Breaker duration line must render; lines=" + lines);
        assertTrue(line.matches(".*\\d+ Seconds.*"),
                "GitHub #17.6: the duration must carry its unit, e.g. \"5 Seconds\" — got: " + line);
    }

    /**
     * GitHub #17.2 — the unlocked-ingredient dump is hidden.
     *
     * <p>Again paired with a positive assertion: Concoctions must still report its rank, or this
     * would pass against an Alchemy screen that renders nothing at all.
     */
    @Test
    void alchemyNoLongerDumpsTheIngredientList() {
        when(mmoPlayer.getSkillLevel(PrimarySkillType.ALCHEMY)).thenReturn(1000);

        final List<String> lines = render(new AlchemyStatsRenderer());

        assertTrue(anyLineContains(lines, "Concoctions Rank"),
                "precondition: Concoctions still reports its rank; lines=" + lines);
        assertFalse(anyLineContains(lines, "Ingredients ["),
                "GitHub #17.2: the ingredient list must be hidden; lines=" + lines);
        // The tier-1 ingredient list opens with Blaze Powder, so its absence is a second, independent
        // check that the wall of item names is really gone rather than merely relabelled.
        assertFalse(anyLineContains(lines, "Blaze Powder"),
                "GitHub #17.2: no ingredient names on the stats screen; lines=" + lines);
    }

    /**
     * GitHub #17.3 — sub-skills appeared to have no description in game.
     *
     * <p>They all had one: every SubSkillType carries a one-sentence .Description and
     * SkillLocaleCompletenessTest already asserted so. This screen just never printed it. The case
     * therefore asserts the RENDERED line, which is the thing that was actually broken — a locale
     * assertion would have passed before the fix as happily as after it.
     */
    @Test
    void everySubSkillLineCarriesItsDescription() {
        when(mmoPlayer.getSkillLevel(PrimarySkillType.MINING)).thenReturn(1000);

        final List<String> lines = render(new MiningStatsRenderer());

        // "Super Breaker - ..." is the sub-skill line; "Super Breaker Length: ..." is the stats line.
        final String superBreaker = lines.stream().filter(l -> l.contains("Super Breaker -"))
                .findFirst().orElse(null);
        assertNotNull(superBreaker, "the Super Breaker sub-skill line must render; lines=" + lines);
        // The locale's own text for MINING_SUPER_BREAKER, so the assertion tracks the file rather
        // than a copy of it that could drift.
        assertTrue(superBreaker.contains(SubSkillType.MINING_SUPER_BREAKER.getLocaleDescription(McLocale.ENGLISH)),
                "GitHub #17.3: the line must carry the description — got: " + superBreaker);
    }

    /** The locked half: the description is what tells you what the unlock actually buys. */
    @Test
    void aLockedSubSkillStillShowsWhatItWouldDo() {
        when(mmoPlayer.getSkillLevel(PrimarySkillType.MINING)).thenReturn(0);

        final List<String> lines = render(new MiningStatsRenderer());

        final String locked = lines.stream().filter(l -> l.contains("Super Breaker"))
                .filter(l -> l.contains("Locked")).findFirst().orElse(null);
        assertNotNull(locked, "a level-0 miner must see Super Breaker as Locked; lines=" + lines);
        assertTrue(locked.contains(SubSkillType.MINING_SUPER_BREAKER.getLocaleDescription(McLocale.ENGLISH)),
                "GitHub #17.3: a locked sub-skill still describes itself — got: " + locked);
    }

    @Test
    void gatheringRenderersEmitAStatsSectionAtMaxLevel() {
        // The stats-section header ("Stats") only appears when a dedicated renderer produced effect
        // lines — a robust discriminator from the generic fallback, which never emits it.
        when(mmoPlayer.getSkillLevel(PrimarySkillType.WOODCUTTING)).thenReturn(1000);
        assertTrue(anyLineContains(render(new WoodcuttingStatsRenderer()), "Stats"),
                "Woodcutting shows effect stats at max level");

        when(mmoPlayer.getSkillLevel(PrimarySkillType.EXCAVATION)).thenReturn(1000);
        assertTrue(anyLineContains(render(new ExcavationStatsRenderer()), "Stats"),
                "Excavation shows effect stats at max level");

        when(mmoPlayer.getSkillLevel(PrimarySkillType.HERBALISM)).thenReturn(1000);
        assertTrue(anyLineContains(render(new HerbalismStatsRenderer()), "Stats"),
                "Herbalism shows effect stats at max level");
    }

    /**
     * Owner rulings 27 + 28 (TODO.md §87.E7a): Rupture's lines state the mob numbers only, nothing "vs Players", and
     * the explosion damage at the player's rank (rank 4 at Swords 1000), read from the loaded advanced.yml.
     */
    @Test
    void swordsShowsRuptureAgainstMobsOnlyWithItsExplosion() {
        when(mmoPlayer.getSkillLevel(PrimarySkillType.SWORDS)).thenReturn(1000);
        final List<String> lines = render(new SwordsStatsRenderer());
        assertFalse(anyLineContains(lines, "Players"), "Rupture still prints a number vs players: " + lines);
        final String blast = String.valueOf(McMMOMod.getAdvancedConfig().getRuptureExplosionDamage(false, 4));
        assertTrue(lines.stream().anyMatch(line -> line.contains("Explosion Damage") && line.contains(blast)),
                "Rupture's explosion line must show " + blast + " at rank 4: " + lines);
        final String tick = String.valueOf(McMMOMod.getAdvancedConfig().getRuptureTickDamage(false, 4));
        assertTrue(lines.stream().anyMatch(line -> line.contains("Tick Damage") && line.contains(tick)),
                "Rupture's tick line must show " + tick + " at rank 4: " + lines);
    }

    @Test
    void axesShowsArmorImpactAsTheDurabilityTheHitTakes() {
        // TODO.md §87.E7a-2: Armor Impact rank 3 (Axes 150) is 6.5 x 3 = 19.5, and
        // SkillUtils.handleArmorDurabilityChange takes (int) 19 off a piece. The line used to read
        // "Deal 19.5 Bonus DMG to armor": it is durability, never damage.
        when(mmoPlayer.getSkillLevel(PrimarySkillType.AXES)).thenReturn(150);
        final List<String> lines = render(new AxesStatsRenderer());
        final int durability = (int) (McMMOMod.getAdvancedConfig().getImpactDurabilityDamageMultiplier() * 3);
        assertTrue(lines.stream().anyMatch(line -> line.contains("Armor Impact")
                        && line.contains("Up to " + durability + " durability")),
                "Armor Impact must show the " + durability + " durability rank 3 takes: " + lines);
        assertFalse(anyLineContains(lines, "Bonus DMG to armor"), "Armor Impact still calls durability damage: "
                + lines);
    }

    @Test
    void combatRenderersEmitAStatsSectionAtMaxLevel() {
        when(mmoPlayer.getSkillLevel(PrimarySkillType.SWORDS)).thenReturn(1000);
        assertTrue(anyLineContains(render(new SwordsStatsRenderer()), "Stats"),
                "Swords shows effect stats at max level");

        when(mmoPlayer.getSkillLevel(PrimarySkillType.AXES)).thenReturn(1000);
        assertTrue(anyLineContains(render(new AxesStatsRenderer()), "Stats"),
                "Axes shows effect stats at max level");

        when(mmoPlayer.getSkillLevel(PrimarySkillType.UNARMED)).thenReturn(1000);
        assertTrue(anyLineContains(render(new UnarmedStatsRenderer()), "Stats"),
                "Unarmed shows effect stats at max level");
    }

    @Test
    void weaponAndTamingRenderersEmitAStatsSectionAtMaxLevel() {
        for (PrimarySkillType s : List.of(PrimarySkillType.ARCHERY, PrimarySkillType.CROSSBOWS,
                PrimarySkillType.TRIDENTS, PrimarySkillType.MACES, PrimarySkillType.SPEARS,
                PrimarySkillType.TAMING)) {
            when(mmoPlayer.getSkillLevel(s)).thenReturn(1000);
            assertTrue(anyLineContains(render(SkillStatsRenderer.forSkill(s)), "Stats"),
                    s.name() + " shows effect stats at max level");
        }
    }

    @Test
    void archeryNeverAdvertisesDaze() {
        // Owner ruling 16 (TODO.md §87.E0 E-M3): Daze only ever dazed another Player upstream, the
        // port dropped it with PvP, so it cannot fire here. It used to show twice on this screen: as a
        // sub-skill line ("Daze - Disorients foes...") and as a "Daze Chance" stat. Both halves are
        // asserted, at a level where it would be locked, mid-ladder, and fully unlocked.
        for (int level : new int[] {0, 1, 500, 1000}) {
            when(mmoPlayer.getSkillLevel(PrimarySkillType.ARCHERY)).thenReturn(level);
            final List<String> lines = render(SkillStatsRenderer.forSkill(PrimarySkillType.ARCHERY));
            // The control: the screen rendered its sub-skill list at all, so the absence below is
            // an absence from a real list and not from an empty render.
            assertTrue(anyLineContains(lines, "Skill Shot"), "@" + level + " lines=" + lines);
            assertFalse(anyLineContains(lines, "Daze"), "@" + level + " lines=" + lines);
        }
    }

    @Test
    void miscRenderersEmitAStatsSectionAtMaxLevel() {
        // ⚠️ AGILITY was dropped from this list on 2026-08-17, when its renderer was deleted with
        // the skill. It renders generically now and has no Stats section at all — which is correct,
        // not a regression: its two sub-skills moved to Parkour, Swimming and Flying, and
        // eachParentScreenShowsItsOwnMediumsFleetFootedNumber is where they are asserted instead.
        for (PrimarySkillType s : List.of(PrimarySkillType.REPAIR,
                PrimarySkillType.SALVAGE, PrimarySkillType.SMELTING)) {
            when(mmoPlayer.getSkillLevel(s)).thenReturn(1000);
            assertTrue(anyLineContains(render(SkillStatsRenderer.forSkill(s)), "Stats"),
                    s.name() + " shows effect stats at max level");
        }
    }

    @Test
    void pass2RenderersEmitAStatsSectionAtMaxLevel() {
        // Regression: all four of these shipped without a dedicated renderer and fell through to
        // GenericSkillStatsRenderer, so their .Stat locale keys were written but never read and the
        // screens showed a header and a sub-skill list with no effect values at all.
        for (PrimarySkillType s : List.of(PrimarySkillType.HUSBANDRY, PrimarySkillType.STEALTH,
                PrimarySkillType.UNARMORED, PrimarySkillType.PARKOUR, PrimarySkillType.HUNTER,
                PrimarySkillType.COOKING)) {
            when(mmoPlayer.getSkillLevel(s)).thenReturn(1000);
            assertTrue(anyLineContains(render(SkillStatsRenderer.forSkill(s)), "Stats"),
                    s.name() + " shows effect stats at max level");
        }
    }

    @Test
    void cookingRendersAllThreePassivesAndTheHourlyCap() {
        // ⚠️ The generic-fallback trap, pinned by label rather than by the word "Stats". A skill with
        // no dedicated renderer still emits a header and a sub-skill list, so a screen that lost this
        // renderer entirely would look plausible — it would just never show a single number. Four
        // skills shipped that way, and .Stat keys are exempt from SkillLocaleCompletenessTest, so
        // nothing else in the suite reads these three keys at all.
        when(mmoPlayer.getSkillLevel(PrimarySkillType.COOKING)).thenReturn(1000);

        final List<String> lines = render(SkillStatsRenderer.forSkill(PrimarySkillType.COOKING));

        // ⚠️⚠️ Every line is asserted to carry a NUMBER, not merely its label — and that is the whole
        // point of this test. The first version of it checked labels only and passed while two of the
        // three stats rendered as bare text with the value silently dropped: getStatMessage's
        // isCustom=true path formats the vars INTO the .Stat key, so a key written as a plain label
        // with no {0} placeholder discards them. Both the label and the value are on screen or the
        // screen is lying about being a stats screen.
        for (String label : List.of("Fuel Efficiency Multiplier", "Second Helping Chance",
                "Effect Duration", "Hourly XP Cook Limit")) {
            final String line = lines.stream().filter(l -> l.contains(label)).findFirst()
                    .orElse(null);
            assertNotNull(line, "/mcstats cooking must show " + label + " — got: " + lines);
            assertTrue(line.matches(".*\\d.*"),
                    label + " rendered as a bare label with no value: \"" + line + "\"");
        }
        // The cap is the skill's only anti-farm gate and the one number that explains a dead hour, so
        // it is the shipped value and not a placeholder. Commas stripped: the template renders it
        // through the locale's own number format ("1,200").
        assertTrue(lines.stream().map(l -> l.replace(",", ""))
                        .anyMatch(l -> l.contains(
                                "Hourly XP Cook Limit: " + CookingManager.DEFAULT_MAX_COOKS_PER_HOUR)),
                "the hourly cap must render its actual value — got: " + lines);
    }

    @Test
    void cookingAtLevelZeroShowsNoPassiveStatsButStillShowsTheCap() {
        // The converse. Every passive line is gated on hasUnlocked, so an unranked cook must see none
        // of them — a "Fuel Efficiency: 1" line would advertise a bonus that does not exist. The cap
        // is not rank-gated and is deliberately still shown: it applies from the first cook.
        when(mmoPlayer.getSkillLevel(PrimarySkillType.COOKING)).thenReturn(0);

        final List<String> lines = render(SkillStatsRenderer.forSkill(PrimarySkillType.COOKING));

        for (String label : List.of("Fuel Efficiency Multiplier", "Second Helping Chance",
                "Effect Duration")) {
            assertFalse(anyLineContains(lines, label),
                    "an unranked cook must not be shown " + label + " — got: " + lines);
        }
        assertTrue(anyLineContains(lines, "Hourly XP Cook Limit"));
    }

    @Test
    void hunterRendersBothAxesAndEverySubSkillStatLabel() {
        when(mmoPlayer.getSkillLevel(PrimarySkillType.HUNTER)).thenReturn(1000);
        when(profile.getAllMobKills()).thenReturn(new LinkedHashMap<>(Map.of(
                "minecraft:zombie", 12_004, "minecraft:creeper", 40)));
        when(profile.getMobKills("minecraft:zombie")).thenReturn(12_004);
        when(profile.getMobKills("minecraft:creeper")).thenReturn(40);

        final List<String> lines = render(new HunterStatsRenderer());

        // The horizontal axis: the two totals and the league table underneath them.
        for (String label : List.of("Creatures Hunted", "Creatures Mastered", "Zombie", "12,004",
                "Mastery 3", "Creeper", "no mastery yet")) {
            assertTrue(anyLineContains(lines, label),
                    "Hunter stats missing '" + label + "'; lines=" + lines);
        }
        // The vertical axis, plus the sub-skill whose whole job is telling the player how to use it.
        for (String label : List.of("Trophy Chance", "Highest Tier Reached", "4/4", "Quarry Sense")) {
            assertTrue(anyLineContains(lines, label),
                    "Hunter stats missing '" + label + "'; lines=" + lines);
        }
        assertFalse(anyLineContains(lines, "!Hunter"),
                "a stat line resolved to a locale miss; lines=" + lines);
    }

    @Test
    void anUnknownMobIdIsShownAsItsIdAndNeverAsAPig() {
        // ⚠️ Registries.ENTITY_TYPE is a DefaultedRegistry: its get(Identifier) answers an unknown id
        // with the registry DEFAULT — minecraft:pig — instead of null. The kill map deliberately
        // stores raw strings and resolves them only here (stage 2, so an uninstalled mod cannot cost
        // a player their profile), which makes this screen the one place such keys surface. Read
        // through get(), somebody's 4,000 modded kills would be filed under "Pig", plausibly and
        // silently. Mutation check: swap getOptionalValue for get and this is the test that reddens.
        when(mmoPlayer.getSkillLevel(PrimarySkillType.HUNTER)).thenReturn(1000);
        when(profile.getAllMobKills())
                .thenReturn(new LinkedHashMap<>(Map.of("somemod:dread_beast", 3_000)));
        when(profile.getMobKills("somemod:dread_beast")).thenReturn(3_000);

        final List<String> lines = render(new HunterStatsRenderer());

        assertTrue(anyLineContains(lines, "somemod:dread_beast"),
                "an unresolvable creature keeps its raw id; lines=" + lines);
        assertFalse(anyLineContains(lines, "Pig"),
                "the DefaultedRegistry default must never stand in for a missing mob; lines=" + lines);
    }

    @Test
    void aHunterWhoHasKilledNothingIsToldSoRatherThanShownAnEmptyBlock() {
        when(mmoPlayer.getSkillLevel(PrimarySkillType.HUNTER)).thenReturn(1000);

        final List<String> lines = render(new HunterStatsRenderer());

        assertTrue(anyLineContains(lines, "Nothing hunted yet"), "lines=" + lines);
        assertFalse(anyLineContains(lines, "Creatures Mastered"),
                "no league table without a log; lines=" + lines);
    }

    @Test
    void husbandryRendersEverySubSkillStatLabel() {
        // Pins that each of the six Husbandry stat lines is actually reached — a renderer that
        // emitted only the first would still satisfy the "Stats" header assertion above. The labels
        // are the locale .Stat / .Stat.Extra values, so this also proves those keys resolve rather
        // than rendering as "!Husbandry.SubSkill...!".
        when(mmoPlayer.getSkillLevel(PrimarySkillType.HUSBANDRY)).thenReturn(1000);

        final List<String> lines = render(new HusbandryStatsRenderer());

        for (String label : List.of("Multi-Breed Reach", "Breedings That Pay XP", "Twin Chance",
                "Growth Acceleration", "Double Feed Chance", "Bonus Yield Chance",
                "Tool Durability Save Chance")) {
            assertTrue(anyLineContains(lines, label),
                    "Husbandry stats missing the '" + label + "' line; lines=" + lines);
        }
        assertFalse(anyLineContains(lines, "!Husbandry"),
                "a stat line resolved to a locale miss; lines=" + lines);
    }

    @Test
    void husbandryAtZeroShowsNoEffectStats() {
        when(mmoPlayer.getSkillLevel(PrimarySkillType.HUSBANDRY)).thenReturn(0);

        final List<String> lines = render(new HusbandryStatsRenderer());

        assertTrue(anyLineContains(lines, "Locked"), "locked sub-skills are marked Locked");
        assertFalse(anyLineContains(lines, "Twin Chance"),
                "no effect stats before anything is unlocked; lines=" + lines);
    }

    @Test
    void parkourShowsBothTheRollAndTheGracefulRollChance() {
        // GitHub #4. Two regressions in one screen:
        //  1. Roll moved from AGILITY to PARKOUR (2026-08-03) so its odds are shown beside the level
        //     that actually moves them. Rendering it under /mcstats agility again would show the
        //     three-skill mean and re-create the confusion the move fixed.
        //  2. "Graceful Roll Chance" (the .Stat.Extra label) has existed in the shipped locale since
        //     the Bukkit port and was NEVER rendered by anything, so the doubled number a sneaking
        //     player actually rolls against was invisible everywhere in the game.
        when(mmoPlayer.getSkillLevel(PrimarySkillType.PARKOUR)).thenReturn(500);

        final List<String> lines = render(new ParkourStatsRenderer());

        assertTrue(anyLineContains(lines, "Roll Chance"),
                "the plain roll chance must be shown; lines=" + lines);
        assertTrue(anyLineContains(lines, "Graceful Roll Chance"),
                "the doubled sneaking chance must be shown too; lines=" + lines);
        // 500/1000 * 100 = 50%, and graceful is exactly double it. Asserting the values (not just
        // the labels) is what stops the two lines silently rendering the same number.
        assertTrue(anyLineContains(lines, "50.00%"), "plain roll at Parkour 500; lines=" + lines);
        assertTrue(anyLineContains(lines, "100.00%"), "graceful roll at Parkour 500; lines=" + lines);
        assertFalse(anyLineContains(lines, "!Parkour"),
                "a stat line resolved to a locale miss; lines=" + lines);
    }

    /**
     * Fleet Footed and Second Wind now render on each parent's own screen, showing <b>that medium's
     * body</b> — replacing {@code agilityRendersOnlyItsTwoCrossMediumSubSkills}, which rendered the
     * deleted cross-medium screen.
     *
     * <p>⚠️ Asserted on the <b>value</b>, not the label. All three mediums share the sub-skill's
     * display name, so "Fleet Footed appears on the Swimming screen" is satisfied by a renderer that
     * hardcoded Parkour's medium and printed the land number under a water heading. The three max
     * bonuses differ (0.20 land / 0.50 water / 0.15 air), so the number is what names the medium.
     */
    @Test
    void eachParentScreenShowsItsOwnMediumsFleetFootedNumber() {
        for (PrimarySkillType s : List.of(PrimarySkillType.PARKOUR,
                PrimarySkillType.SWIMMING, PrimarySkillType.FLYING)) {
            when(mmoPlayer.getSkillLevel(s)).thenReturn(1000);
        }

        record Expected(PrimarySkillType skill, String bonus) {}
        for (Expected e : List.of(
                new Expected(PrimarySkillType.PARKOUR, "20.00%"),
                new Expected(PrimarySkillType.SWIMMING, "50.00%"),
                new Expected(PrimarySkillType.FLYING, "15.00%"))) {
            final List<String> lines = render(SkillStatsRenderer.forSkill(e.skill()));
            // ⚠️ Matched on the .Stat LABEL ("Fleet Footed Bonus"), not the sub-skill name. The
            // screen lists every sub-skill by name first ("Fleet Footed - Unlocked") and only then
            // its effect values, so selecting on the name alone picks the roster line and asserts
            // against a string that never carried a number in the first place.
            final String fleetFooted = lines.stream()
                    .filter(line -> line.contains("Fleet Footed Bonus"))
                    .findFirst()
                    .orElse(null);
            assertNotNull(fleetFooted,
                    "/mcstats " + e.skill() + " must show Fleet Footed; lines=" + lines);
            assertTrue(fleetFooted.contains(e.bonus()),
                    e.skill() + "'s Fleet Footed line must show that medium's own bonus "
                            + e.bonus() + ", not another medium's; line=" + fleetFooted);
            assertTrue(anyLineContains(lines, "Second Wind"),
                    "/mcstats " + e.skill() + " must show Second Wind; lines=" + lines);
            assertFalse(anyLineContains(lines, "!Movement"),
                    "a Second Wind line resolved to a locale miss; lines=" + lines);
        }
    }

    // theRetiredSkillHasNoBespokeScreenOfItsOwn was deleted here on 2026-08-17. It asserted that
    // AGILITY fell through to the generic renderer; the constant itself is now gone, which is a
    // strictly stronger statement than the test could make and one the compiler enforces. What a
    // player typing the old name gets instead is pinned by
    // McMMOCommandsTest#everyRetiredSkillNamesALiveLocaleStringAndNoLiveSkill (A-5).

    @Test
    void eachMovedSubSkillRendersOnItsNewParentsScreen() {
        // The converse, and the half that matters most: a sub-skill can be removed from one screen
        // and simply vanish. Assert it ARRIVED, per skill, at a level that unlocks all of them.
        for (PrimarySkillType s : List.of(PrimarySkillType.PARKOUR,
                PrimarySkillType.SWIMMING, PrimarySkillType.FLYING)) {
            when(mmoPlayer.getSkillLevel(s)).thenReturn(1000);
        }

        final List<String> parkour = render(SkillStatsRenderer.forSkill(PrimarySkillType.PARKOUR));
        for (String expected : List.of("Dodge", "Roll Chance", "Sprint Hunger", "Smash",
                "Snow Walker")) {
            assertTrue(anyLineContains(parkour, expected),
                    expected + " must render on /mcstats parkour; lines=" + parkour);
        }

        final List<String> swimming = render(SkillStatsRenderer.forSkill(PrimarySkillType.SWIMMING));
        assertTrue(anyLineContains(swimming, "Breath Extension"), "lines=" + swimming);
        assertTrue(anyLineContains(swimming, "Lake Raider"), "lines=" + swimming);

        final List<String> flying = render(SkillStatsRenderer.forSkill(PrimarySkillType.FLYING));
        assertTrue(anyLineContains(flying, "Descent Slowed"), "lines=" + flying);
        assertTrue(anyLineContains(flying, "Elytra Mending"), "lines=" + flying);
    }

    @Test
    void everyMovementSkillHasItsOwnRendererRatherThanTheGenericOne() {
        // Swimming and Flying fell through to GenericSkillStatsRenderer until 2026-08-10, correctly:
        // they owned no sub-skills at all. Re-parenting gave each of them two, so a generic renderer
        // here would now silently drop real effect lines rather than honestly render nothing.
        assertTrue(SkillStatsRenderer.forSkill(PrimarySkillType.SWIMMING)
                instanceof SwimmingStatsRenderer);
        assertTrue(SkillStatsRenderer.forSkill(PrimarySkillType.FLYING)
                instanceof FlyingStatsRenderer);
        assertTrue(SkillStatsRenderer.forSkill(PrimarySkillType.PARKOUR)
                instanceof ParkourStatsRenderer);
    }

    @Test
    void noRenderedLineLeaksARawColourCode() {
        // Regression: sub-skill lines are built with the simplified "&8"/"&a"/"&7" codes the locale
        // files use, but TextUtils only understands section signs — without normalising first they
        // reached the client as literal "&8Clean Cuts &7- Locked" text. Text#getString() drops applied
        // styles, so any surviving "&<code>" here is an unparsed code, not a real colour.
        // Levels 0 / 500 / 1000 cover the locked, ranked, and fully-unlocked line shapes.
        for (PrimarySkillType s : PrimarySkillType.values()) {
            for (int level : new int[] {0, 500, 1000}) {
                when(mmoPlayer.getSkillLevel(s)).thenReturn(level);
                for (String line : render(SkillStatsRenderer.forSkill(s))) {
                    assertFalse(LEGACY_CODE.matcher(line).find(),
                            s.name() + " @" + level + " leaked an unparsed colour code: " + line);
                }
            }
        }
    }

    @Test
    void everySkillResolvesToANonNullRenderer() {
        // Guards the forSkill switch: every PrimarySkillType maps to a renderer (dedicated or the
        // generic fallback), none throws or returns null.
        for (PrimarySkillType s : PrimarySkillType.values()) {
            assertNotNull(SkillStatsRenderer.forSkill(s), s.name() + " must resolve to a renderer");
        }
    }

    @Test
    void verdantBountyQuotesTheDoubleDropRollItActuallyMakes(@TempDir Path dataFolder) {
        // ⚠️ TODO.md item 1.2. Verdant Bounty is NOT a rank-gated roll like Mining's Mother Lode or
        // Woodcutting's Clean Cuts — it is a rider on Green Terra. rollBonusDropCount() rolls at the
        // HERBALISM_DOUBLE_DROPS probability and returns 2 instead of 1 while the super ability is
        // up. The /mcstats line used to print VERDANT_BOUNTY's own chance, computed from
        // Skills.Herbalism.VerdantBounty.ChanceMax (50.0) — a config key no gameplay code has ever
        // read, describing a roll that does not exist.
        //
        // 🔑 The two lines showing the SAME number is the correct outcome, which is exactly why this
        // needs pinning: it looks like a copy-paste bug to anyone who does not know the mechanic,
        // and "fixing" it back to VERDANT_BOUNTY would restore the defect silently.
        //
        // ⚠️⚠️ Comparing the two rendered numbers CANNOT catch that regression, and a first draft of
        // this test which did was vacuous — a mutation back to VERDANT_BOUNTY left it green. Once
        // the orphan Skills.Herbalism.VerdantBounty block was retired, getMaximumProbability falls
        // back to 100.0 and getMaxBonusLevel to 100/1000 — numerically identical to DoubleDrops at
        // every level. So the wrong source now produces the right number by coincidence: the
        // Damage_Limit shape yet again, where a defect hides because the fallback happens to agree.
        //
        // The discriminator therefore has to be behavioural: RETUNE DoubleDrops and require the
        // Triple line to move with it. A renderer reading VERDANT_BOUNTY stays pinned at the 100.0
        // fallback and reddens.
        final AdvancedConfig retuned = spy(new AdvancedConfig(dataFolder));
        doReturn(42.0).when(retuned).getMaximumProbability(SubSkillType.HERBALISM_DOUBLE_DROPS);
        McMMOMod.setAdvancedConfig(retuned);

        when(mmoPlayer.getSkillLevel(PrimarySkillType.HERBALISM)).thenReturn(1000);

        final List<String> lines = render(new HerbalismStatsRenderer());

        final String doubleLine = lines.stream()
                .filter(l -> l.contains("Double Drop Chance"))
                .findFirst().orElseThrow(() -> new AssertionError("no Double Drop line: " + lines));
        final String tripleLine = lines.stream()
                .filter(l -> l.contains("Triple Drop Chance"))
                .findFirst().orElseThrow(() -> new AssertionError("no Triple Drop line: " + lines));

        // The label must name the condition that actually governs the drop.
        assertTrue(tripleLine.contains("Green Terra"),
                "the Triple Drop line must say it only applies during Green Terra: " + tripleLine);

        final String doubleValue = doubleLine.substring(doubleLine.indexOf("Chance") + 6);
        final String tripleValue = tripleLine.substring(tripleLine.indexOf(')') + 1);
        assertEquals(doubleValue.trim(), tripleValue.trim(),
                "the triple IS the double drop roll, so it must quote the same probability");

        // The load-bearing assertion: the Triple line tracks the retuned DoubleDrops ceiling.
        assertTrue(tripleValue.contains("42"),
                "the Triple Drop line must follow DoubleDrops (retuned to 42.0 above), not "
                        + "VerdantBounty's own 100.0 fallback: " + tripleLine);
    }

    @Test
    void limitBreakIsHiddenFromMcstatsUntilItIsEnabled(@TempDir Path dataFolder) throws Exception {
        // ⚠️ TODO.md item 3.1, and the half that stops the fix from merely relocating the defect.
        // Limit Break ships OFF and adds no damage. Listing it in /mcstats anyway -- with an unlock
        // level and a rank, looking exactly like the sub-skills that do work -- would leave the mod
        // advertising a mechanic the player cannot benefit from, which is the same Tier-1 shape the
        // eight dead plaques had. Both directions are asserted: hidden while off, shown once on, so
        // this cannot be satisfied by a renderer that simply dropped the line forever.
        when(mmoPlayer.getSkillLevel(PrimarySkillType.SWORDS)).thenReturn(1000);

        assertFalse(anyLineContains(render(new SwordsStatsRenderer()), "Limit Break"),
                "Limit Break must not be listed while it is switched off");

        java.nio.file.Files.writeString(dataFolder.resolve("advanced.yml"),
                "Skills:\n    General:\n        LimitBreak:\n            AllowPVE: true\n");
        McMMOMod.setAdvancedConfig(new AdvancedConfig(dataFolder));

        assertTrue(anyLineContains(render(new SwordsStatsRenderer()), "Limit Break"),
                "Limit Break must appear once the player enables it");
    }

    @Test
    void genericRendererShowsHeaderAndSubSkillsForAnySkill() {
        when(mmoPlayer.getSkillLevel(PrimarySkillType.SWORDS)).thenReturn(500);

        final List<String> lines =
                render(new GenericSkillStatsRenderer(PrimarySkillType.SWORDS));

        // ⚠️ This asserted `contains("Swords")` and claimed to be checking the header. It was not:
        // Swords.SkillName is "SWORDS", so the header never contained mixed-case "Swords". The only
        // line that did was the sub-skill entry "Swords Limit Break" -- so a header assertion was
        // being satisfied by a sub-skill name, and it went red the moment Limit Break was hidden
        // from the list (TODO.md item 3.1) rather than when any header broke.
        // 🔑 A substring assertion that does not name which line it expects can pass on the wrong
        // one for years. Both halves are now pinned explicitly.
        assertTrue(anyLineContains(lines, "SWORDS"), "generic header names the skill");
        assertTrue(anyLineContains(lines, "Counter Attack"),
                "generic renderer lists the skill's sub-skills");
        assertFalse(lines.isEmpty(), "generic renderer still emits the header + sub-skill list");
    }
}
