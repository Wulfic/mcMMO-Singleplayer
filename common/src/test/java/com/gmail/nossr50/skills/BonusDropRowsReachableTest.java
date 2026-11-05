package com.gmail.nossr50.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.ConfigLoader;
import com.gmail.nossr50.config.YamlConfiguration;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Every {@code Bonus_Drops} row the bundled config.yml switches on for a block skill is reachable under the gathering
 * rule ({@link BlockBreakXp#branch}, owner ruling TODO.md §87.C1): breaking that block with the skill's own tool lands
 * in that skill's branch, where its bonus drops roll. A row no break can reach is a setting that does nothing.
 *
 * <p>Found by gate 15 (§87.C1): Polished_Basalt has a Mining bonus row, no Mining XP, and was missing from the
 * pickaxe list legacy's Mining branch also accepts, so a pickaxe never rolled it. The rows below that stay
 * unreachable are each named with the reason; the list is held exact both ways, so it cannot rot.
 */
class BonusDropRowsReachableTest {

    /**
     * Measured at §87.C2 against {@code legacy/}: dead there too. Legacy's Herbalism branch runs only for a block with
     * Herbalism XP, and the multi-block scan never reaches these: it stops at a vine tip, which is in neither plant
     * set, and a sapling sits below the bamboo it grows into while the scan goes up. Kept, legacy-faithful.
     */
    private static final String NO_XP_OF_ITS_OWN = "no Herbalism XP of its own, and the multi-block scan never reaches "
            + "it (a vine tip, a sapling below its bamboo); dead in legacy too (§87.C2)";

    /** Rows no single-block break reaches, and why. */
    private static final Map<String, String> UNREACHABLE = Map.of(
            "Woodcutting.Shroomlight", "a Herbalism block: Herbalism is the first branch, with any tool",
            "Woodcutting.Crimson_Roots", "a Herbalism block: Herbalism is the first branch, with any tool",
            "Woodcutting.Warped_Roots", "a Herbalism block: Herbalism is the first branch, with any tool",
            "Herbalism.Crimson_Stem", "a Woodcutting block with no Herbalism XP: Herbalism's branch never sees it",
            "Herbalism.Warped_Stem", "a Woodcutting block with no Herbalism XP: Herbalism's branch never sees it",
            "Herbalism.Weeping_Vines", NO_XP_OF_ITS_OWN,
            "Herbalism.Twisting_Vines", NO_XP_OF_ITS_OWN,
            "Herbalism.Bamboo_Sapling", NO_XP_OF_ITS_OWN);

    /** What each skill's own tool is to the rule. Herbalism takes any, so a bare hand. */
    private static final Map<PrimarySkillType, GatherTool> OWN_TOOL = Map.of(
            PrimarySkillType.MINING, GatherTool.PICKAXE,
            PrimarySkillType.WOODCUTTING, GatherTool.AXE,
            PrimarySkillType.HERBALISM, GatherTool.OTHER);

    @BeforeEach
    void loadConfig(@TempDir Path dir) {
        McMMOMod.setExperienceConfig(new ExperienceConfig(dir));
    }

    @AfterEach
    void clearConfig() {
        McMMOMod.setExperienceConfig(null);
    }

    @Test
    void everyBonusRowIsReachableWithItsSkillsOwnTool() {
        final List<String> unreachable = new ArrayList<>();
        int checked = 0;
        try (InputStream in = ConfigLoader.class.getResourceAsStream("/config.yml")) {
            assertTrue(in != null, "the bundled config.yml is not on the test classpath");
            final YamlConfiguration yaml = YamlConfiguration.loadConfiguration(in);
            for (Map.Entry<PrimarySkillType, GatherTool> own : OWN_TOOL.entrySet()) {
                final String section = "Bonus_Drops." + capitalized(own.getKey());
                final YamlConfiguration rows = yaml.getConfigurationSection(section);
                assertTrue(rows != null, "config.yml has no " + section);
                for (String row : rows.getKeys(false)) {
                    if (!yaml.getBoolean(section + "." + row)) {
                        continue;
                    }
                    checked++;
                    final String block = row.toLowerCase(Locale.ROOT);
                    if (BlockBreakXp.branch(block, own.getValue()) != own.getKey()) {
                        unreachable.add(capitalized(own.getKey()) + "." + row);
                    }
                }
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("could not read the bundled config.yml", e);
        }
        // A floor: a reader that finds no rows cannot pass by checking none (Mining alone has 54).
        assertTrue(checked > 100, "only " + checked + " bonus rows were read");
        assertEquals(UNREACHABLE.keySet().stream().sorted().toList(), unreachable.stream().sorted().toList(),
                "the unreachable bonus rows differ from the ones named with a reason (" + checked + " rows checked)");
    }

    private static String capitalized(PrimarySkillType skill) {
        final String name = skill.name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }
}
