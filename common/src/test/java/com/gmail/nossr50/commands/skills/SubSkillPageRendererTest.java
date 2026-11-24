package com.gmail.nossr50.commands.skills;

import static org.mockito.Mockito.lenient;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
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
import com.gmail.nossr50.platform.text.TextUtils;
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
import com.gmail.nossr50.skills.movement.MovementManager;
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
import com.gmail.nossr50.util.skills.RankUtils;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The sub-skill pages of {@code /mining blast-mining} (TODO.md 88.D), against the real bundled configs (RetroMode, so
 * levels run 0 - 1000). The player is the fully stubbed one {@link SkillStatsRendererTest} uses, with every skill at
 * the one level held in {@link #level}.
 */
class SubSkillPageRendererTest {

    private static final UUID PLAYER_ID = UUID.fromString("00000000-0000-0000-0000-0000000000e8");
    private static final Pattern LEGACY_CODE = Pattern.compile("&[0-9a-fk-orA-FK-OR]");
    private static final String SWITCH = "'the.switch' in config/settings.toml";
    private static final int MAX = 1000;

    private McMMOPlayer mmoPlayer;
    private Path dataFolder;
    private int level;

    @BeforeAll
    static void bootstrapRegistries() {
        McTestRegistries.bootstrap();
    }

    @BeforeEach
    void setUp(@TempDir Path tempDir) {
        dataFolder = tempDir;
        McMMOMod.setGeneralConfig(new GeneralConfig(dataFolder));
        McMMOMod.setRankConfig(new RankConfig(dataFolder));
        McMMOMod.setAdvancedConfig(new AdvancedConfig(dataFolder));

        final PlatformPlayer platformPlayer = mock(PlatformPlayer.class);
        lenient().when(platformPlayer.locale()).thenReturn(McLocale.ENGLISH);
        when(platformPlayer.getUniqueId()).thenReturn(PLAYER_ID);
        mmoPlayer = mock(McMMOPlayer.class);
        lenient().when(mmoPlayer.locale()).thenReturn(McLocale.ENGLISH);
        when(mmoPlayer.getPlayer()).thenReturn(platformPlayer);
        when(mmoPlayer.getProfile()).thenReturn(mock(PlayerProfile.class));
        when(mmoPlayer.getSkillLevel(any(PrimarySkillType.class))).thenAnswer(call -> level);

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
        when(mmoPlayer.getHusbandryManager()).thenReturn(new HusbandryManager(mmoPlayer));
        when(mmoPlayer.getStealthManager()).thenReturn(new StealthManager(mmoPlayer));
        when(mmoPlayer.getUnarmoredManager()).thenReturn(new UnarmoredManager(mmoPlayer));
        when(mmoPlayer.getHunterManager()).thenReturn(new HunterManager(mmoPlayer));
        when(mmoPlayer.getCookingManager()).thenReturn(new CookingManager(mmoPlayer));
        // RankUtils.getRank(PlatformPlayer, ...) resolves back through UserManager: untracked reads rank 0.
        UserManager.track(mmoPlayer);
    }

    @AfterEach
    void tearDown() {
        McMMOMod.setGeneralConfig(null);
        McMMOMod.setRankConfig(null);
        McMMOMod.setAdvancedConfig(null);
        UserManager.clearAll();
    }

    private List<String> page(SubSkillType subSkill, int atLevel) {
        level = atLevel;
        final List<String> lines = new ArrayList<>();
        SubSkillPageRenderer.render(mmoPlayer, subSkill, SWITCH, line -> lines.add(TextUtils.toText(line).getString()));
        return lines;
    }

    private static boolean has(List<String> lines, String needle) {
        return lines.stream().anyMatch(line -> line.contains(needle));
    }

    /** All 116 (111 + Shockwave, Explosive Shot, Super Shotgun, Tempest and Skewer, 88.E E.1 – E.5): a header naming the sub-skill and its skill, the description, a state line, every code parsed. */
    @Test
    void everySubSkillRendersItsHeaderDescriptionAndStateAtZeroAndAtMax() {
        int pages = 0;
        for (SubSkillType subSkill : SubSkillType.values()) {
            final String skillName = McMMOMod.getSkillTools().getLocalizedSkillName(McLocale.ENGLISH, subSkill.getParentSkill());
            for (int at : new int[] {0, MAX}) {
                final List<String> lines = page(subSkill, at);
                final String where = subSkill + " at Lv." + at + ": " + lines;
                assertTrue(lines.size() >= 3, where);
                assertTrue(lines.get(0).contains(subSkill.getLocaleName(McLocale.ENGLISH)) && lines.get(0).contains(skillName), where);
                assertEquals(subSkill.getLocaleDescription(McLocale.ENGLISH), lines.get(1), where);
                assertTrue(has(lines, "Available at every level") || has(lines, "Unlocked at Lv.")
                        || has(lines, "Locked: unlocks at Lv.") || has(lines, "Rank "), "no state line; " + where);
                for (String line : lines) {
                    assertFalse(LEGACY_CODE.matcher(line).find(), "unparsed colour code in '" + line + "'; " + where);
                }
                pages++;
            }
        }
        assertEquals(2 * 116, pages);
    }

    @Test
    void aLockedSubSkillSaysWhereItUnlocksAndShowsNoValues() {
        final List<String> lines = page(SubSkillType.MINING_BLAST_MINING, 0);
        assertTrue(has(lines, "Locked: unlocks at Lv.100 (you are Lv.0)."), lines.toString());
        assertTrue(has(lines, "Ranks: 1 (Lv.100), 2 (Lv.250)"), "the ladder shows while locked too: " + lines);
        assertFalse(has(lines, "Blast Mining:"), "a locked sub-skill has no current value: " + lines);
    }

    @Test
    void aSubSkillPartWayUpItsLadderSaysWhatUnlocksNext() {
        final List<String> lines = page(SubSkillType.MINING_BLAST_MINING, 260);
        assertTrue(has(lines, "Rank 2/8"), lines.toString());
        assertTrue(has(lines, "Next: rank 3 at Lv.350 (you are Lv.260)."), lines.toString());
        assertTrue(has(lines, "Blast Mining: Rank 2/8"), "its current value is on its page: " + lines);
    }

    @Test
    void aSubSkillAtItsTopRankSaysSo() {
        final List<String> lines = page(SubSkillType.MINING_BLAST_MINING, MAX);
        assertTrue(has(lines, "Rank 8/8"), lines.toString());
        assertTrue(has(lines, "8 (Lv.1000)"), lines.toString());
        assertTrue(has(lines, "You have reached the highest rank."), lines.toString());
        assertFalse(has(lines, "Next: rank"), lines.toString());
    }

    @Test
    void aRanklessSubSkillIsAvailableAtEveryLevel() {
        final List<String> lines = page(SubSkillType.PARKOUR_ROLL, 0);
        assertTrue(has(lines, "Available at every level"), lines.toString());
        assertFalse(has(lines, "Ranks:"), "a rank-less sub-skill has no ladder: " + lines);
    }

    /** The page shows its own values only: Double Drops' page has its chance and not Mother Lode's. */
    @Test
    void aPageShowsTheValuesItsSubSkillOwnsAndNoOthers() {
        final List<String> doubleDrops = page(SubSkillType.MINING_DOUBLE_DROPS, MAX);
        assertTrue(has(doubleDrops, "Unlocked at Lv.1."), doubleDrops.toString());
        assertTrue(has(doubleDrops, "Double Drop Chance"), doubleDrops.toString());
        assertFalse(has(doubleDrops, "Triple Drop Chance"),
                "Mother Lode's value on Double Drops' page: " + doubleDrops);
        assertFalse(has(doubleDrops, "Super Breaker Length"), doubleDrops.toString());

        // Keyed to Blast Mining, gated by Bigger Bombs: it belongs on Bigger Bombs' page (StatLine#ownedBy).
        assertTrue(has(page(SubSkillType.MINING_BIGGER_BOMBS, MAX), "Blast Radius Increase"));
        assertFalse(has(page(SubSkillType.MINING_BLAST_MINING, MAX), "Blast Radius Increase"));
    }

    @Test
    void limitBreakSaysItIsSwitchedOffAndWhereToSwitchItOnUntilItIs() {
        final List<String> off = page(SubSkillType.ARCHERY_ARCHERY_LIMIT_BREAK, MAX);
        assertTrue(has(off, "Switched off.") && has(off, SWITCH), off.toString());
        assertFalse(has(page(SubSkillType.ARCHERY_SKILL_SHOT, MAX), "Switched off."), "not every sub-skill is off");

        final AdvancedConfig on = spy(new AdvancedConfig(dataFolder));
        doReturn(true).when(on).canApplyLimitBreakPVE();
        McMMOMod.setAdvancedConfig(on);
        final List<String> enabled = page(SubSkillType.ARCHERY_ARCHERY_LIMIT_BREAK, MAX);
        assertFalse(has(enabled, "Switched off."), "Limit Break is on and the page still says off: " + enabled);
        assertTrue(has(enabled, "Rank 10/10"), enabled.toString());
    }

    @Test
    void dazeSaysItNeverFiresInSingleplayer() {
        assertTrue(has(page(SubSkillType.ARCHERY_DAZE, MAX), "Never fires in singleplayer."));
        assertFalse(has(page(SubSkillType.ARCHERY_ARROW_RETRIEVAL, MAX), "Never fires in singleplayer."));
    }

    /**
     * The owner rule: at every level where some rank of the skill changes (and one below it), every value line belongs
     * to a sub-skill of that skill that the player has unlocked. A line tagged to the wrong sub-skill shows on a page
     * whose sub-skill is still locked, and fails here. Ends with a floor: every skill owns a value at the top level.
     */
    @Test
    void everyValueLineIsOwnedByAnUnlockedSubSkillOfItsSkill() {
        for (PrimarySkillType skill : PrimarySkillType.values()) {
            final TreeSet<Integer> levels = new TreeSet<>(List.of(0, MAX));
            for (SubSkillType subSkill : SubSkillTokens.subSkillsOf(skill)) {
                for (int rank = 1; rank <= RankUtils.getHighestRank(subSkill); rank++) {
                    final int unlock = RankUtils.getRankUnlockLevel(subSkill, rank);
                    levels.add(unlock);
                    levels.add(Math.max(0, unlock - 1));
                }
            }
            int ownedAtMax = 0;
            for (int at : levels) {
                level = at;
                for (StatLine line : SkillStatsRenderer.forSkill(skill).statLines(mmoPlayer)) {
                    if (line.owner() == null) {
                        continue;
                    }
                    assertEquals(skill, line.owner().getParentSkill(), skill + " Lv." + at + ": " + line);
                    assertTrue(RankUtils.hasUnlockedSubskill(mmoPlayer, line.owner()),
                            skill + " Lv." + at + ": a value of locked " + line.owner() + ": " + line.text());
                    if (at == MAX) {
                        ownedAtMax++;
                    }
                }
            }
            assertTrue(ownedAtMax > 0, skill + " owns no value line at Lv." + MAX + ", so its pages show none");
        }
    }
}
