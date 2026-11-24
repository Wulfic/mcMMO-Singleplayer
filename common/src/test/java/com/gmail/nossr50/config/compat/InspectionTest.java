package com.gmail.nossr50.config.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.locale.McLocale;
import com.gmail.nossr50.config.GeneralConfig;
import com.gmail.nossr50.config.compat.GearDefaults.Counts;
import com.gmail.nossr50.config.compat.GearDefaults.ModItem;
import com.gmail.nossr50.config.compat.GearDefaults.Recipe;
import com.gmail.nossr50.config.compat.GearDefaults.Switches;
import com.gmail.nossr50.config.compat.GearDefaults.Vanilla;
import com.gmail.nossr50.config.compat.Inspection.Report;
import com.gmail.nossr50.config.compat.Inspection.Row;
import com.gmail.nossr50.config.compat.Sourced.Origin;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.skills.ItemType;
import com.gmail.nossr50.datatypes.skills.MaterialType;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.skills.CombatXp;
import com.gmail.nossr50.skills.CombatXp.MobCategory;
import com.gmail.nossr50.skills.repair.repairables.RepairableFactory;
import com.gmail.nossr50.skills.repair.repairables.SimpleRepairableManager;
import com.gmail.nossr50.skills.salvage.salvageables.SalvageableFactory;
import com.gmail.nossr50.skills.salvage.salvageables.SimpleSalvageableManager;
import com.gmail.nossr50.util.MaterialMapStore;
import com.gmail.nossr50.util.text.ConfigStringUtils;
import com.gmail.nossr50.util.text.RegistryKeys;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * TODO.md §88.C C.5: {@code /mcmmo inspect}'s rows. Every {@link Origin} is reached for every table that has it, each
 * label names the layer that answered, empty tables collapse into one {@code none} line, and every value shown is the
 * one the gameplay getter returns, so inspect cannot drift from the game.
 */
class InspectionTest {

    private static final CompatTable.Source SOURCE =
            new CompatTable.Source("othermod:mcmmo/compat/othermod.json", "mod/othermod");

    /** Every id exists; one block tag ({@code #othermod:gems}) and one item tag ({@code #othermod:blades}). */
    private static final CompatFile.Ids IDS = new CompatFile.Ids() {
        @Override
        public boolean exists(@NotNull CompatFile.Kind kind, @NotNull String id) {
            return true;
        }

        @Override
        public @Nullable Collection<String> tag(@NotNull CompatFile.Kind kind, @NotNull String tagId) {
            return switch (tagId) {
                case "othermod:gems" -> List.of("othermod:gem_ore");
                default -> null;
            };
        }

        @Override
        public int maxDamage(@NotNull String itemId) {
            return 500;
        }
    };

    private static final String FILE = """
            { "format": 1,
              "block_xp": { "mining": { "othermod:ruby_ore": 1500, "#othermod:gems": 333 } },
              "bonus_drops": { "mining": ["othermod:machine"] },
              "combat_xp": { "othermod:dragonling": 3.0 },
              "repair": { "othermod:filed_sword": { "material": "othermod:ruby", "minimum_quantity": 3 } } }
            """;

    private ExperienceConfig xp;
    private GeneralConfig general;
    private final MaterialMapStore store = new MaterialMapStore();

    @BeforeEach
    void load(@TempDir Path dir) throws Exception {
        new ExperienceConfig(dir);
        new GeneralConfig(dir);
        final Path exp = dir.resolve("experience.yml");
        String yaml = Files.readString(exp);
        final String nl = yaml.contains("\r\n") ? "\r\n" : "\n";
        yaml = insertAfterOnce(yaml, "    Mining:" + nl + "        Sculk: 4" + nl,
                "        \"othermod:zero_ore\": 0" + nl + "        Cobblestone: 0" + nl);
        Files.writeString(exp, yaml);
        xp = new ExperienceConfig(dir);
        general = new GeneralConfig(dir);
        McMMOMod.setExperienceConfig(xp);

        final TagDefaults.Builder tags = new TagDefaults.Builder(true, new int[] {0, 32, 131, 250, 1561, 2031});
        tags.block("othermod:ruby_ore", List.of("c:ores", "minecraft:needs_diamond_tool"), null, 0);
        tags.block("othermod:tin_ore", List.of("c:ores", "minecraft:needs_iron_tool", "minecraft:mineable/pickaxe"),
                null, 0);
        tags.block("othermod:zero_ore", List.of("c:ores"), null, 0);
        tags.block("othermod:zinc_ore", List.of("c:ores", "minecraft:needs_stone_tool"), null, 0);
        tags.block("othermod:salt_ore", List.of("minecraft:ores"), null, 0);
        tags.block("othermod:rice", List.of("minecraft:crops"), "othermod:rice_seeds", 7);
        tags.item("othermod:ruby_sword", List.of("minecraft:swords"), 1800);
        tags.item("othermod:filed_sword", List.of("minecraft:swords"), 500);
        tags.item("othermod:ruby_bow", List.of("c:tools/bow"), 400);
        TagDefaults.install(tags.build());

        final CompatFile.Result file = CompatFile.parse("test", new StringReader(FILE), IDS);
        assertEquals(0, file.rejected(), file.diagnostics().toString());
        CompatTable.install(new CompatTable.Builder().add(file, SOURCE).build());
    }

    @AfterEach
    void clear() {
        McMMOMod.setExperienceConfig(null);
        TagDefaults.reset();
        CompatTable.reset();
        GearDefaults.Resolution.reset();
    }

    private static String insertAfterOnce(String text, String anchor, String insert) {
        final int at = text.indexOf(anchor);
        if (at < 0 || text.indexOf(anchor, at + 1) >= 0) {
            throw new IllegalStateException("anchor must occur exactly once: " + anchor.strip());
        }
        return text.substring(0, at + anchor.length()) + insert + text.substring(at + anchor.length());
    }

    private Report block(String id) {
        final String key = RegistryKeys.key(id);
        return Inspection.block(id, key, ConfigStringUtils.getMaterialConfigString(key), xp, general, store);
    }

    private static Row row(Report report, String table) {
        final Row r = report.row(table);
        assertNotNull(r, "no " + table + " row in " + report.rows());
        return r;
    }

    private static final String MINING_XP = Inspection.xpTable(PrimarySkillType.MINING);
    private static final String MINING_DROPS = Inspection.bonusDropsTable(PrimarySkillType.MINING);

    // --- blocks: one origin each ----------------------------------------------------

    @Test
    void aVanillaRowIsLabelledWithItsFileAndKey() {
        final Report r = block("minecraft:diamond_ore");
        final Row mining = row(r, MINING_XP);
        assertEquals("2400", mining.value());
        assertEquals(Origin.YAML, mining.source().origin());
        assertEquals("experience.yml Experience_Values.Mining.Diamond_Ore", mining.source().label());
        assertEquals("config.yml Bonus_Drops.Mining.Diamond_Ore", row(r, MINING_DROPS).source().label());
        assertEquals(Origin.BUILT_IN, row(r, Inspection.BLOCK_CLASS).source().origin(), "vanilla lists, not tags");
        assertEquals(Origin.NONE, row(r, Inspection.xpTable(PrimarySkillType.WOODCUTTING)).source().origin());
    }

    @Test
    void aModdedOreWithNoRowAndNoFileShowsItsTagDefaultAndTheKeyThatSetsIt() {
        final Report r = block("othermod:tin_ore");
        final Row mining = row(r, MINING_XP);
        assertEquals("1300", mining.value());
        assertEquals("default: ore tag + #minecraft:needs_iron_tool -> experience.yml "
                + "Mod_Defaults.Mining.Ore_Needs_Iron_Tool", mining.source().label());
        final Row drops = row(r, MINING_DROPS);
        assertEquals("on", drops.value());
        assertEquals("default: ore tag -> config.yml Mod_Defaults.Bonus_Drops.Mining", drops.source().label());
        final Row classes = row(r, Inspection.BLOCK_CLASS);
        assertEquals("ore, pickaxe block (Super Breaker)", classes.value());
        assertEquals("default: tags #c:ores or #minecraft:ores, #minecraft:mineable/pickaxe",
                classes.source().label());
    }

    @Test
    void eachOreTierNamesItsOwnToolTagAndItsOwnKey() {
        // One label per tier, each different: a label built from a fixed tier would pass the iron case above alone.
        assertEquals("default: ore tag + #minecraft:needs_stone_tool -> experience.yml "
                + "Mod_Defaults.Mining.Ore_Needs_Stone_Tool", row(block("othermod:zinc_ore"), MINING_XP).source().label());
        assertEquals("900", row(block("othermod:zinc_ore"), MINING_XP).value());
        assertEquals("default: ore tag, no needs_*_tool tag -> experience.yml Mod_Defaults.Mining.Ore",
                row(block("othermod:salt_ore"), MINING_XP).source().label());
        assertEquals("400", row(block("othermod:salt_ore"), MINING_XP).value());
    }

    @Test
    void aFileEntryNamesTheFileAndPackAndATagEntryNamesItsTag() {
        final Row direct = row(block("othermod:ruby_ore"), MINING_XP);
        assertEquals("1500", direct.value(), "the file beats the diamond-tier default");
        assertEquals("mod file othermod:mcmmo/compat/othermod.json (pack mod/othermod)", direct.source().label());
        final Row viaTag = row(block("othermod:gem_ore"), MINING_XP);
        assertEquals("333", viaTag.value());
        assertEquals("mod file othermod:mcmmo/compat/othermod.json (pack mod/othermod) via #othermod:gems",
                viaTag.source().label());
        final Row drops = row(block("othermod:machine"), MINING_DROPS);
        assertEquals("on", drops.value());
        assertEquals(Origin.MOD_FILE, drops.source().origin());
    }

    @Test
    void anExplicitYamlZeroIsASetRowNotNone() {
        final Row zero = row(block("othermod:zero_ore"), MINING_XP);
        assertEquals("0", zero.value());
        assertEquals(Origin.YAML, zero.source().origin(), "the player's 0 beats the ore default and must say so");
        assertTrue(zero.source().isSet());
    }

    @Test
    void aVanillaRowOfZeroIsStillTheRowThoughLoadDropsIt() {
        final Row zero = row(block("minecraft:cobblestone"), MINING_XP);
        assertEquals("0", zero.value());
        assertEquals("experience.yml Experience_Values.Mining.Cobblestone", zero.source().label(),
                "the player wrote 0; inspect must not answer 'no row'");
        assertEquals("none (no experience.yml row)", row(block("minecraft:dirt"), MINING_XP).source().label(),
                "control: a vanilla block with no row");
    }

    @Test
    void theDefaultsSwitchedOffSayWhyNothingAnswered() {
        TagDefaults.install(new TagDefaults.Builder(false, new int[0]).build());
        final Row mining = row(block("othermod:tin_ore"), MINING_XP);
        assertEquals(Origin.NONE, mining.source().origin());
        assertEquals("none (no row, no mod file; Mod_Defaults are off)", mining.source().label());
    }

    @Test
    void lilyPadsBonusDropsAreABuiltInRule() {
        final Row drops = row(block("minecraft:lily_pad"), Inspection.bonusDropsTable(PrimarySkillType.HERBALISM));
        assertEquals("off", drops.value(), "config.yml lists Lily_Pad: true, and the legacy exploit fix overrides it");
        assertEquals(Origin.BUILT_IN, drops.source().origin());
    }

    @Test
    void aModdedCropSaysWhatReplantsIt() {
        final Report r = block("othermod:rice");
        assertEquals("50", row(r, Inspection.xpTable(PrimarySkillType.HERBALISM)).value());
        assertEquals("crop (replants with othermod:rice_seeds)", row(r, Inspection.BLOCK_CLASS).value());
    }

    // --- the chat lines ---------------------------------------------------------------

    @Test
    void everyEmptyTableGoesOnOneNoneLineWithEachReasonOnce() {
        final Report r = block("minecraft:diamond_ore");
        final List<String> lines = r.lines(McLocale.ENGLISH);
        assertEquals(1 + r.set().size() + 1, lines.size(), "header + one per set row + one none line: " + lines);
        assertTrue(lines.get(0).contains("block") && lines.get(0).contains("minecraft:diamond_ore"), lines.get(0));
        final String none = lines.get(lines.size() - 1);
        for (Row unset : r.unset()) {
            assertFalse(lines.subList(1, lines.size() - 1).stream().anyMatch(l -> l.contains(unset.source().label())));
        }
        assertTrue(none.contains("Woodcutting XP") && none.contains("Excavation XP") && none.contains("Herbalism XP"),
                none);
        assertEquals(1, count(none, "no experience.yml row"), "a reason shared by three tables is printed once");
        assertTrue(lines.stream().anyMatch(l -> l.contains("Mining XP") && l.contains("2400")
                && l.contains("experience.yml Experience_Values.Mining.Diamond_Ore")), lines.toString());
    }

    @Test
    void everyTableNameAndSubjectHasALocaleString() {
        final List<Report> reports = List.of(block("othermod:tin_ore"),
                Inspection.item("minecraft:iron_sword", "iron_sword", store, null, null),
                Inspection.entity("minecraft:zombie", MobCategory.MONSTER, false));
        int lines = 0;
        for (Report r : reports) {
            for (String line : r.lines(McLocale.ENGLISH)) {
                assertFalse(line.contains("!Commands"), "a missing locale key prints as !key!: " + line);
                lines++;
            }
        }
        assertTrue(lines >= 9, "the reports rendered: " + lines);
    }

    @Test
    void aReportWithEveryTableSetHasNoNoneLine() {
        final Report r = Inspection.entity("minecraft:zombie", MobCategory.MONSTER, false);
        assertTrue(r.unset().isEmpty());
        assertEquals(1 + r.rows().size(), r.lines(McLocale.ENGLISH).size());
    }

    private static int count(String text, String needle) {
        int n = 0;
        for (int at = text.indexOf(needle); at >= 0; at = text.indexOf(needle, at + 1)) {
            n++;
        }
        return n;
    }

    // --- items ------------------------------------------------------------------------

    @Test
    void aVanillaSwordIsBuiltInAndItsRepairRowIsTheYaml() {
        final SimpleRepairableManager repairs = new SimpleRepairableManager();
        repairs.registerRepairable(RepairableFactory.getRepairable("iron_sword", "iron_ingot", null, 0,
                250, ItemType.TOOL, MaterialType.IRON, 1.0, 2));
        final Report r = Inspection.item("minecraft:iron_sword", "iron_sword", store, repairs,
                new SimpleSalvageableManager());
        assertEquals("sword", row(r, Inspection.ITEM_CLASS).value());
        assertEquals(Origin.BUILT_IN, row(r, Inspection.ITEM_CLASS).source().origin());
        assertEquals("3", row(r, Inspection.WEAPON_TIER).value());
        final Row repair = row(r, Inspection.REPAIR);
        assertEquals("iron_ingot x2, level 0, XP x1.0", repair.value());
        assertEquals("repair.vanilla.yml iron_sword", repair.source().label());
        assertEquals("none (no salvage.vanilla.yml row)", row(r, Inspection.SALVAGE).source().label());
    }

    @Test
    void aModdedSwordShowsItsTagsAndAutomaticAndFileGear() {
        final SimpleRepairableManager repairs = new SimpleRepairableManager();
        final SimpleSalvageableManager salvages = new SimpleSalvageableManager();
        final Counts counts = new Counts(List.of(new Recipe("othermod:ruby_sword", "othermod:ruby_sword", 1,
                List.of(Set.of("othermod:ruby"), Set.of("othermod:ruby"), Set.of("stick")))));
        final GearDefaults.Resolution resolution = GearDefaults.resolve(List.of(
                        new ModItem("othermod:ruby_sword", 1800, List.of("othermod:ruby")),
                        new ModItem("othermod:filed_sword", 500, List.of("othermod:ruby")),
                        new ModItem("othermod:relic_blade", 300, List.of("othermod:relic"))),
                counts, new Vanilla(List.of(), List.of()), CompatTable.current(), k -> false, k -> false,
                new Switches(true, true), k -> ItemType.TOOL);
        repairs.registerRepairables(resolution.repairables());
        salvages.registerSalvageables(resolution.salvageables());
        GearDefaults.Resolution.install(resolution);

        final Report ruby = Inspection.item("othermod:ruby_sword", "othermod:ruby_sword", store, repairs, salvages);
        assertEquals("sword", row(ruby, Inspection.ITEM_CLASS).value());
        assertEquals("default: tags #minecraft:swords", row(ruby, Inspection.ITEM_CLASS).source().label());
        assertEquals(Origin.MOD_DEFAULT, row(ruby, Inspection.WEAPON_TIER).source().origin());
        assertEquals("othermod:ruby x2, level 0, XP x1.0", row(ruby, Inspection.REPAIR).value());
        assertEquals(Origin.AUTOMATIC, row(ruby, Inspection.REPAIR).source().origin());
        assertEquals("othermod:ruby up to x2, level 0, XP x1.0", row(ruby, Inspection.SALVAGE).value());
        assertEquals(Origin.AUTOMATIC, row(ruby, Inspection.SALVAGE).source().origin());

        final Row filed = row(Inspection.item("othermod:filed_sword", "othermod:filed_sword", store, repairs,
                salvages), Inspection.REPAIR);
        assertEquals("othermod:ruby x3, level 0, XP x1.0", filed.value(), "the file's minimum_quantity");
        assertEquals("mod file othermod:mcmmo/compat/othermod.json (pack mod/othermod)", filed.source().label());

        final Row relic = row(Inspection.item("othermod:relic_blade", "othermod:relic_blade", store, repairs,
                salvages), Inspection.SALVAGE);
        assertEquals(Origin.NONE, relic.source().origin());
        assertEquals("none (not salvageable: no crafting or smithing recipe makes it)", relic.source().label());
    }

    @Test
    void aBowsTagSpellingsAreAllNamedBecauseTheClassDoesNotRecordWhichMatched() {
        final Row classes = row(Inspection.item("othermod:ruby_bow", "othermod:ruby_bow", store, null, null),
                Inspection.ITEM_CLASS);
        assertEquals("bow", classes.value());
        assertEquals("default: tags #c:tools/bow or #minecraft:enchantable/bow", classes.source().label());
    }

    @Test
    void outsideAWorldSessionGearSaysSo() {
        final Report r = Inspection.item("minecraft:iron_sword", "iron_sword", store, null, null);
        assertEquals("none (no world session)", row(r, Inspection.REPAIR).source().label());
        assertEquals("none (no world session)", row(r, Inspection.SALVAGE).source().label());
    }

    @Test
    void aPlainItemHasNoClassRowSetAndNoTier() {
        final Report r = Inspection.item("minecraft:stick", "stick", store, null, null);
        assertEquals(Origin.NONE, row(r, Inspection.ITEM_CLASS).source().origin());
        assertNull(r.row(Inspection.WEAPON_TIER), "a tier only for tools and weapons");
    }

    // --- entities -------------------------------------------------------------------

    @Test
    void everyCombatOriginIsReached() {
        assertEquals("experience.yml Experience_Values.Combat.Multiplier.Zombie",
                combat("minecraft:zombie", MobCategory.MONSTER).label());
        assertEquals("mod file othermod:mcmmo/compat/othermod.json (pack mod/othermod)",
                combat("othermod:dragonling", MobCategory.MONSTER).label());
        assertEquals("default: an unlisted modded monster -> experience.yml Mod_Defaults.Combat.Monster",
                combat("othermod:goblin", MobCategory.MONSTER).label());
        assertEquals("experience.yml Experience_Values.Combat.Multiplier.Animals (an unlisted animal)",
                combat("othermod:deer", MobCategory.ANIMAL).label());
        assertEquals(Origin.BUILT_IN, combat("othermod:golem", MobCategory.OTHER).origin());
        assertEquals("none (no experience.yml row)", combat("minecraft:not_listed", MobCategory.MONSTER).label());
        TagDefaults.install(new TagDefaults.Builder(false, new int[0]).build());
        assertEquals(Origin.NONE, combat("othermod:goblin", MobCategory.MONSTER).origin());
    }

    @Test
    void anEstimatedCategorySaysSo() {
        final Row category = row(Inspection.entity("othermod:goblin", MobCategory.MONSTER, true),
                Inspection.MOB_CATEGORY);
        assertEquals("monster", category.value());
        assertEquals("built in: estimated from the type's spawn category", category.source().label());
        assertEquals("built in: the entity's class", row(Inspection.entity("othermod:goblin",
                MobCategory.MONSTER, false), Inspection.MOB_CATEGORY).source().label());
    }

    private static Sourced<?> combat(String id, MobCategory category) {
        return row(Inspection.entity(id, category, false), Inspection.COMBAT_XP).source();
    }

    // --- inspect shows what the game uses -------------------------------------------

    @Test
    void everyValueShownIsTheGameplayGettersValue() {
        final List<String> blocks = List.of("minecraft:diamond_ore", "minecraft:oak_log", "minecraft:wheat",
                "minecraft:cobblestone", "minecraft:lily_pad", "othermod:ruby_ore", "othermod:tin_ore",
                "othermod:gem_ore", "othermod:zero_ore", "othermod:machine", "othermod:rice", "othermod:nothing");
        int checked = 0;
        for (String id : blocks) {
            final String config = ConfigStringUtils.getMaterialConfigString(RegistryKeys.key(id));
            final Report r = block(id);
            for (PrimarySkillType skill : Inspection.XP_SKILLS) {
                assertEquals(Integer.toString(xp.getXp(skill, config)), row(r, Inspection.xpTable(skill)).value(),
                        id + " " + skill);
                checked++;
            }
            for (PrimarySkillType skill : Inspection.BONUS_DROP_SKILLS) {
                assertEquals(general.getDoubleDropsEnabled(skill, config) ? "on" : "off",
                        row(r, Inspection.bonusDropsTable(skill)).value(), id + " " + skill);
                checked++;
            }
        }
        for (String id : List.of("minecraft:zombie", "minecraft:cow", "othermod:dragonling", "othermod:goblin",
                "othermod:golem")) {
            for (MobCategory category : MobCategory.values()) {
                assertEquals(CombatXp.baseXp(id, category) / 10.0, Double.parseDouble(
                        row(Inspection.entity(id, category, false), Inspection.COMBAT_XP).value()), 1e-9, id);
                checked++;
            }
        }
        assertEquals(blocks.size() * 7 + 15, checked, "the loops ran over every case");
    }

    @Test
    void aSourceMustNameSomething() {
        assertThrows(IllegalArgumentException.class, () -> Sourced.of(0, Origin.NONE, " "));
    }
}
