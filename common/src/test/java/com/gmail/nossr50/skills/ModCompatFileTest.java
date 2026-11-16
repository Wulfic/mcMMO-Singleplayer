package com.gmail.nossr50.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.GeneralConfig;
import com.gmail.nossr50.config.compat.CompatFile;
import com.gmail.nossr50.config.compat.CompatTable;
import com.gmail.nossr50.config.compat.TagDefaults;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.skills.CombatXp.MobCategory;
import com.gmail.nossr50.util.text.ConfigStringUtils;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * TODO.md §88.C C.3: the whole chain <b>player YAML → mod file → tag default</b> through the real consumers and the
 * real bundled YAML. Each file value is asserted beside its control (the same id with no file, or with a YAML row), so
 * a consumer that skips the file, or asks it before the YAML, fails.
 */
class ModCompatFileTest {

    private ExperienceConfig xp;
    private GeneralConfig general;

    /** Every id the file below names exists; no tags are used here (CompatFileTest covers them). */
    private static final CompatFile.Ids ALL_EXIST = new CompatFile.Ids() {
        @Override
        public boolean exists(@NotNull CompatFile.Kind kind, @NotNull String id) {
            return true;
        }

        @Override
        public @Nullable Collection<String> tag(@NotNull CompatFile.Kind kind, @NotNull String tagId) {
            return null;
        }

        @Override
        public int maxDamage(@NotNull String itemId) {
            return 100;
        }
    };

    private static final String FILE = """
            { "format": 1,
              "block_xp": {
                "mining": { "othermod:ruby_ore": 1300, "othermod:five_ore": 900, "othermod:zero_ore": 900,
                            "othermod:machine": 77 },
                "excavation": { "othermod:peat": 40 } },
              "bonus_drops": { "mining": ["othermod:machine", "othermod:vetoed_ore"] },
              "combat_xp": { "othermod:dragonling": 3.0, "othermod:goblin": 9.0, "othermod:deer": 1.5,
                             "othermod:golem": 0.5 } }
            """;

    @BeforeEach
    void load(@TempDir Path dir) throws Exception {
        new ExperienceConfig(dir);
        new GeneralConfig(dir);
        final Path exp = dir.resolve("experience.yml");
        String yaml = Files.readString(exp);
        final String nl = yaml.contains("\r\n") ? "\r\n" : "\n";
        yaml = insertAfterOnce(yaml, "    Mining:" + nl + "        Sculk: 4" + nl,
                "        \"othermod:zero_ore\": 0" + nl + "        \"othermod:five_ore\": 5" + nl);
        yaml = insertAfterOnce(yaml, "        Multiplier:" + nl + "            Animals: 1.0" + nl,
                "            \"othermod:goblin\": 2.5" + nl);
        Files.writeString(exp, yaml);
        final Path cfg = dir.resolve("config.yml");
        String conf = Files.readString(cfg);
        conf = insertAfterOnce(conf, "    Mining:" + nl + "        Tuff: true" + nl,
                "        \"othermod:vetoed_ore\": false" + nl);
        Files.writeString(cfg, conf);
        xp = new ExperienceConfig(dir);
        general = new GeneralConfig(dir);
        McMMOMod.setExperienceConfig(xp);

        final TagDefaults.Builder tags = new TagDefaults.Builder(true, new int[] {0, 32, 131, 250, 1561, 2031});
        tags.block("othermod:ruby_ore", List.of("c:ores", "minecraft:needs_diamond_tool"), null, 0);
        tags.block("othermod:tin_ore", List.of("c:ores", "minecraft:needs_iron_tool"), null, 0);
        TagDefaults.install(tags.build());

        final CompatFile.Result file = CompatFile.parse("test", new StringReader(FILE), ALL_EXIST);
        assertEquals(0, file.rejected(), file.diagnostics().toString());
        CompatTable.install(new CompatTable.Builder()
                .add(file, new CompatTable.Source("othermod:mcmmo/compat/othermod.json", "mod/othermod")).build());
    }

    @AfterEach
    void clear() {
        McMMOMod.setExperienceConfig(null);
        TagDefaults.reset();
        CompatTable.reset();
    }

    private static String insertAfterOnce(String text, String anchor, String insert) {
        final int at = text.indexOf(anchor);
        if (at < 0 || text.indexOf(anchor, at + 1) >= 0) {
            throw new IllegalStateException("anchor must occur exactly once: " + anchor.strip());
        }
        return text.substring(0, at + anchor.length()) + insert + text.substring(at + anchor.length());
    }

    // --- XP -------------------------------------------------------------------

    @Test
    void theFileBeatsTheTagDefault() {
        assertEquals(1300, xp.getXp(PrimarySkillType.MINING, "othermod:ruby_ore"), "file, over the diamond tier");
        assertEquals(1300, xp.getXp(PrimarySkillType.MINING, "othermod:tin_ore"), "control: tag default, no file");
        CompatTable.reset();
        assertEquals(2400, xp.getXp(PrimarySkillType.MINING, "othermod:ruby_ore"), "control: no file, the default");
    }

    @Test
    void aYamlRowBeatsTheFileAZeroIncluded() {
        assertEquals(5, xp.getXp(PrimarySkillType.MINING, "othermod:five_ore"));
        assertEquals(0, xp.getXp(PrimarySkillType.MINING, "othermod:zero_ore"), "the player's 0 beats the file's 900");
        assertFalse(xp.doesBlockGiveSkillXP(PrimarySkillType.MINING, "othermod:zero_ore"));
    }

    @Test
    void aFiledBlockWithNoTagDefaultPaysTheFileValue() {
        assertEquals(77, xp.getXp(PrimarySkillType.MINING, "othermod:machine"));
        assertTrue(xp.doesBlockGiveSkillXP(PrimarySkillType.MINING, "othermod:machine"));
        assertEquals(40, xp.getXp(PrimarySkillType.EXCAVATION, "othermod:peat"), "Excavation has no default; a file");
        assertEquals(0, xp.getXp(PrimarySkillType.WOODCUTTING, "othermod:machine"), "control: another skill");
    }

    @Test
    void vanillaIsUntouched() {
        assertEquals(2400, xp.getXp(PrimarySkillType.MINING,
                ConfigStringUtils.getMaterialConfigString("minecraft:diamond_ore")));
        assertEquals(0, xp.getXp(PrimarySkillType.MINING,
                ConfigStringUtils.getMaterialConfigString("minecraft:cobblestone")));
    }

    // --- bonus drops ----------------------------------------------------------

    @Test
    void theFileTurnsBonusDropsOnAndAYamlFalseBeatsIt() {
        assertTrue(general.getDoubleDropsEnabled(PrimarySkillType.MINING, "othermod:machine"), "file");
        assertFalse(general.getDoubleDropsEnabled(PrimarySkillType.MINING, "othermod:vetoed_ore"),
                "the player's false beats the file");
        assertFalse(general.getDoubleDropsEnabled(PrimarySkillType.WOODCUTTING, "othermod:machine"),
                "control: another skill");
        CompatTable.reset();
        assertFalse(general.getDoubleDropsEnabled(PrimarySkillType.MINING, "othermod:machine"),
                "control: no file, not an ore, no default");
    }

    // --- combat ---------------------------------------------------------------

    @Test
    void theFileSetsEachCategorysMultiplierAndAYamlRowBeatsIt() {
        final double zombie = CombatXp.baseXp("minecraft:zombie", MobCategory.MONSTER);
        assertTrue(zombie > 0, "control");
        // Zombie is 2.0 in the shipped file, so ratios pin the multipliers without restating the x10 scalar.
        assertEquals(1.5, CombatXp.baseXp("othermod:dragonling", MobCategory.MONSTER) / zombie, 1e-9,
                "file 3.0 over Mod_Defaults.Combat.Monster 1.0");
        assertEquals(1.25, CombatXp.baseXp("othermod:goblin", MobCategory.MONSTER) / zombie, 1e-9,
                "YAML 2.5 beats the file's 9.0");
        assertEquals(0.75, CombatXp.baseXp("othermod:deer", MobCategory.ANIMAL) / zombie, 1e-9,
                "file 1.5 over the Animals 1.0 fallback");
        assertEquals(0.25, CombatXp.baseXp("othermod:golem", MobCategory.OTHER) / zombie, 1e-9,
                "file 0.5 under the OTHER 1.0 floor");
        assertEquals(0.5, CombatXp.baseXp("othermod:unfiled", MobCategory.MONSTER) / zombie, 1e-9,
                "control: no file entry, the monster default");
        CompatTable.reset();
        assertEquals(0.5, CombatXp.baseXp("othermod:dragonling", MobCategory.MONSTER) / zombie, 1e-9,
                "control: no file, the monster default");
    }
}
