package com.gmail.nossr50.config.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.compat.CompatFile.Level;
import com.gmail.nossr50.config.compat.GearDefaults.Counts;
import com.gmail.nossr50.config.compat.GearDefaults.ModItem;
import com.gmail.nossr50.config.compat.GearDefaults.Origin;
import com.gmail.nossr50.config.compat.GearDefaults.Recipe;
import com.gmail.nossr50.config.compat.GearDefaults.Resolution;
import com.gmail.nossr50.config.compat.GearDefaults.SelfCheck;
import com.gmail.nossr50.config.compat.GearDefaults.Switches;
import com.gmail.nossr50.config.compat.GearDefaults.Vanilla;
import com.gmail.nossr50.datatypes.skills.ItemType;
import com.gmail.nossr50.datatypes.skills.MaterialType;
import com.gmail.nossr50.skills.repair.repairables.Repairable;
import com.gmail.nossr50.skills.repair.repairables.RepairableFactory;
import com.gmail.nossr50.skills.salvage.salvageables.Salvageable;
import com.gmail.nossr50.skills.salvage.salvageables.SalvageableFactory;
import java.io.StringReader;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * TODO.md §88.C C.4: Repair and Salvage for other mods' gear. The count rule (smallest over recipes, one-result recipes
 * only, smithing's addition slot), the not-salvageable refusal, the vanilla family and level floor, and the merge
 * YAML row → mod file → automatic, each asserted on the {@link Repairable} / {@link Salvageable} that gets registered.
 */
class GearDefaultsTest {

    // --- a small game -------------------------------------------------------

    private static final List<Recipe> RECIPES = List.of(
            // ruby_sword: shaped 2 rubies + a stick, and a pricier shapeless 3 rubies. The cheaper one counts.
            new Recipe("examplemod:ruby_sword", "examplemod:ruby_sword", 1,
                    List.of(Set.of("examplemod:ruby"), Set.of("examplemod:ruby"), Set.of())),
            new Recipe("examplemod:ruby_sword_shapeless", "examplemod:ruby_sword", 1,
                    List.of(Set.of("examplemod:ruby"), Set.of("examplemod:ruby"), Set.of("examplemod:ruby"))),
            // ruby_pick: the only recipe makes TWO, so it does not count (halving 1 slot would mint).
            new Recipe("examplemod:ruby_pick_pair", "examplemod:ruby_pickaxe", 2, List.of(Set.of("examplemod:ruby"))),
            // obsidian_sword: a smithing transform, its addition slot only.
            new Recipe("examplemod:obsidian_upgrade", "examplemod:obsidian_sword", 1,
                    List.of(Set.of("examplemod:obsidian"))),
            // wood_club: the repair set is two planks, the recipe takes only the second one.
            new Recipe("examplemod:wood_club", "examplemod:wood_club", 1,
                    List.of(Set.of("spruce_planks"), Set.of("spruce_planks"), Set.of())),
            // odd_sword: made, but not from its repair material.
            new Recipe("examplemod:odd_sword", "examplemod:odd_sword", 1, List.of(Set.of("examplemod:ruby"))),
            // mega_hammer: 4 ruby at 40000 durability, above legacy's short (§94 M1).
            new Recipe("examplemod:mega_hammer", "examplemod:mega_hammer", 1, List.of(Set.of("examplemod:ruby"),
                    Set.of("examplemod:ruby"), Set.of("examplemod:ruby"), Set.of("examplemod:ruby"))),
            // fancy_sword: 2 diamonds, a vanilla material with a vanilla Salvage lock.
            new Recipe("examplemod:fancy_sword", "examplemod:fancy_sword", 1,
                    List.of(Set.of("diamond"), Set.of("diamond"), Set.of())),
            // vanilla, for the self-check
            new Recipe("minecraft:iron_sword", "iron_sword", 1, List.of(Set.of("iron_ingot"), Set.of("iron_ingot"),
                    Set.of())),
            new Recipe("minecraft:diamond_sword", "diamond_sword", 1, List.of(Set.of("diamond"), Set.of("diamond"),
                    Set.of("diamond"))));

    private static final Counts COUNTS = new Counts(RECIPES);

    private static final List<ModItem> ITEMS = List.of(
            new ModItem("examplemod:ruby_sword", 500, List.of("examplemod:ruby")),
            new ModItem("examplemod:ruby_pickaxe", 520, List.of("examplemod:ruby")),
            new ModItem("examplemod:obsidian_sword", 900, List.of("examplemod:obsidian")),
            new ModItem("examplemod:wood_club", 80, List.of("oak_planks", "spruce_planks")),
            new ModItem("examplemod:relic_blade", 300, List.of("examplemod:relic")),
            new ModItem("examplemod:odd_sword", 300, List.of("examplemod:odd")),
            new ModItem("examplemod:fancy_sword", 1700, List.of("diamond")),
            new ModItem("examplemod:mega_hammer", 40000, List.of("examplemod:ruby")),
            new ModItem("examplemod:no_set_sword", 300, List.of()),
            new ModItem("iron_sword", 250, List.of("iron_ingot")));

    /** The live vanilla tables: iron is IRON by two rows to one, diamond salvage locked at 50, a modded row ignored. */
    private static final Vanilla VANILLA = new Vanilla(
            List.of(repairable("iron_sword", "iron_ingot", MaterialType.IRON, 2),
                    repairable("iron_pickaxe", "iron_ingot", MaterialType.IRON, 3),
                    repairable("shears", "iron_ingot", MaterialType.OTHER, 2),
                    repairable("diamond_sword", "diamond", MaterialType.DIAMOND, 2),
                    repairable("othermod:yaml_sword", "examplemod:ruby", MaterialType.GOLD, 2)),
            List.of(salvageable("diamond_sword", "diamond", 50), salvageable("diamond_pickaxe", "diamond", 60),
                    salvageable("iron_sword", "iron_ingot", 0),
                    salvageable("othermod:yaml_sword", "diamond", 5)));

    private static final Function<String, ItemType> TYPE =
            key -> key.endsWith("_sword") ? ItemType.TOOL : ItemType.OTHER;

    private static Repairable repairable(String key, String material, MaterialType type, int quantity) {
        return RepairableFactory.getRepairable(key, material, null, 0, 250, ItemType.TOOL, type, 1.0,
                quantity);
    }

    private static Salvageable salvageable(String key, String material, int level) {
        return SalvageableFactory.getSalvageable(key, material, level, 2, 250, ItemType.TOOL,
                MaterialType.OTHER, 1.0);
    }

    /** Every id exists and takes 100 damage: the file reader's own checks are CompatFileTest's. */
    private static final CompatFile.Ids ANY = new CompatFile.Ids() {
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

    private static CompatTable files(String json) {
        final CompatFile.Result r = CompatFile.parse("test", new StringReader(json), ANY);
        assertEquals(List.of(), r.diagnostics().stream().filter(d -> d.level() != Level.INFO).toList());
        return new CompatTable.Builder().add(r, new CompatTable.Source("examplemod:mcmmo/compat/gear.json",
                "mod/examplemod")).build();
    }

    private static Resolution resolve(CompatTable files, Set<String> yaml, Switches switches) {
        return GearDefaults.resolve(ITEMS, COUNTS, VANILLA, files, yaml::contains, yaml::contains, switches, TYPE);
    }

    private static Resolution automatic() {
        return resolve(CompatTable.EMPTY, Set.of(), new Switches(true, true));
    }

    private static Map<String, Repairable> repairs(Resolution r) {
        return r.repairables().stream().collect(Collectors.toMap(Repairable::getItemMaterial, x -> x));
    }

    private static Map<String, Salvageable> salvages(Resolution r) {
        return r.salvageables().stream().collect(Collectors.toMap(Salvageable::getItemMaterial, x -> x));
    }

    @AfterEach
    void reset() {
        Resolution.reset();
    }

    // --- the count rule -------------------------------------------------------

    @Test
    void theCountIsTheSmallestOverTheRecipesMakingTheItem() {
        assertEquals(2, COUNTS.count("examplemod:ruby_sword", "examplemod:ruby"), "2 shaped beats 3 shapeless");
        assertEquals(1, COUNTS.count("examplemod:obsidian_sword", "examplemod:obsidian"), "smithing addition");
        assertEquals(0, COUNTS.count("examplemod:ruby_sword", "examplemod:obsidian"), "no slot takes it");
        assertEquals(0, COUNTS.count("examplemod:relic_blade", "examplemod:relic"), "no recipe makes it");
    }

    @Test
    void aRecipeMakingMoreThanOneIsNotCounted() {
        assertEquals(0, COUNTS.count("examplemod:ruby_pickaxe", "examplemod:ruby"));
        assertEquals(1, COUNTS.recipesFor("examplemod:ruby_pickaxe"), "it is seen, just not counted");
    }

    @Test
    void theSalvageMaterialIsTheFirstSetMemberARecipeUses() {
        assertEquals("spruce_planks", COUNTS.salvageMaterial("examplemod:wood_club",
                List.of("oak_planks", "spruce_planks")));
        assertNull(COUNTS.salvageMaterial("examplemod:odd_sword", List.of("examplemod:odd")));
    }

    // --- automatic Salvage ----------------------------------------------------

    @Test
    void automaticSalvageGivesBackTheRecipeCountOfTheCountedMaterial() {
        final Map<String, Salvageable> s = salvages(automatic());
        assertEquals(2, s.get("examplemod:ruby_sword").getMaximumQuantity());
        assertEquals("examplemod:ruby", s.get("examplemod:ruby_sword").getSalvageMaterial());
        assertEquals(1, s.get("examplemod:obsidian_sword").getMaximumQuantity());
        assertEquals("spruce_planks", s.get("examplemod:wood_club").getSalvageMaterial());
        assertEquals(2, s.get("examplemod:wood_club").getMaximumQuantity());
        assertEquals(1.0, s.get("examplemod:ruby_sword").getXpMultiplier());
        assertEquals(ItemType.TOOL, s.get("examplemod:ruby_sword").getSalvageItemType());
        assertEquals(500, s.get("examplemod:ruby_sword").getMaximumDurability());
    }

    @Test
    void gearNoRecipeUsesTheMaterialOfIsNotSalvageableAndSaysWhy() {
        final Resolution r = automatic();
        final Map<String, Salvageable> s = salvages(r);
        assertFalse(s.containsKey("examplemod:relic_blade"));
        assertFalse(s.containsKey("examplemod:odd_sword"));
        assertFalse(s.containsKey("examplemod:ruby_pickaxe"), "its only recipe makes two");
        assertEquals("no crafting or smithing recipe makes it", r.notSalvageableReason("examplemod:relic_blade"));
        assertEquals("none of the 1 recipes making it uses its repair material (examplemod:odd)",
                r.notSalvageableReason("examplemod:odd_sword"));
        assertTrue(r.summary().contains("3 not salvageable"), r.summary());
    }

    @Test
    void automaticSalvageNeedsTheLevelVanillaGearOfTheSameMaterialNeeds() {
        final Map<String, Salvageable> s = salvages(automatic());
        assertEquals(50, s.get("examplemod:fancy_sword").getMinimumLevel(),
                "diamond: the lowest vanilla diamond lock (50, not 60; the modded yaml row's 5 is not vanilla)");
        assertEquals(0, s.get("examplemod:ruby_sword").getMinimumLevel(), "a material vanilla never salvages to");
    }

    // --- automatic Repair -----------------------------------------------------

    @Test
    void automaticRepairUsesTheSalvageMaterialAndItsCount() {
        final Map<String, Repairable> r = repairs(automatic());
        assertEquals("examplemod:ruby", r.get("examplemod:ruby_sword").getRepairMaterial());
        assertEquals(2, r.get("examplemod:ruby_sword").getMinimumQuantity());
        assertEquals("spruce_planks", r.get("examplemod:wood_club").getRepairMaterial(), "the material a recipe uses");
        // Where the count and the name's shape disagree, the count wins (M13 survived without these two).
        assertEquals(2, r.get("examplemod:wood_club").getMinimumQuantity(), "counted 2; a _club has no shape (1)");
        assertEquals(1, r.get("examplemod:obsidian_sword").getMinimumQuantity(), "smithing counted 1; a _sword is 2");
        assertEquals(0, r.get("examplemod:fancy_sword").getMinimumLevel(), "Repair has no level floor");
        assertEquals(1.0, r.get("examplemod:ruby_sword").getXpMultiplier());
    }

    @Test
    void withoutACountRepairFallsBackToTheNameShapeThenOne() {
        final Map<String, Repairable> r = repairs(automatic());
        assertEquals("examplemod:odd", r.get("examplemod:odd_sword").getRepairMaterial(), "the set's first member");
        assertEquals(2, r.get("examplemod:odd_sword").getMinimumQuantity(), "a _sword is 2");
        assertEquals(1, r.get("examplemod:relic_blade").getMinimumQuantity(), "an unknown shape is 1");
        assertEquals(3, r.get("examplemod:ruby_pickaxe").getMinimumQuantity(),
                "a _pickaxe is 3 (its two-result recipe is not a count)");
    }

    @Test
    void repairXpIsPaidAtTheFamilyVanillaUsesMostForTheMaterial() {
        final Map<String, Repairable> r = repairs(automatic());
        assertEquals(MaterialType.DIAMOND, r.get("examplemod:fancy_sword").getRepairMaterialType());
        assertEquals(MaterialType.OTHER, r.get("examplemod:ruby_sword").getRepairMaterialType(),
                "only a vanilla row names a family (the modded yaml row's GOLD is not read)");
        assertEquals(MaterialType.IRON, VANILLA.family("iron_ingot"), "two IRON rows beat one OTHER row");
    }

    @Test
    void aTieBetweenFamiliesGoesToTheEarlierOneSoMapOrderNeverDecides() {
        final Vanilla tie = new Vanilla(List.of(repairable("a", "x", MaterialType.LEATHER, 1),
                repairable("b", "x", MaterialType.STRING, 1)), List.of());
        assertEquals(MaterialType.STRING, tie.family("x"));
    }

    // --- what is never resolved -------------------------------------------------

    @Test
    void vanillaAndSetlessItemsGetNothingAutomatic() {
        final Resolution r = automatic();
        for (String key : List.of("iron_sword", "examplemod:no_set_sword")) {
            assertFalse(repairs(r).containsKey(key), key);
            assertFalse(salvages(r).containsKey(key), key);
        }
        assertFalse(r.summary().contains("refused"), r.summary());
    }

    @Test
    void anItemAbove32767DurabilityGetsBothEntriesAtItsWholeDurability() {
        // Legacy held durability as a short: 40000 wrapped to -25536, so C.4 refused the item (§94 M1 widened it).
        final Resolution r = automatic();
        final Repairable repair = repairs(r).get("examplemod:mega_hammer");
        final Salvageable salvage = salvages(r).get("examplemod:mega_hammer");
        assertNotNull(repair, r.summary());
        assertNotNull(salvage, r.summary());
        assertEquals(40000, repair.getMaximumDurability());
        assertEquals(40000, salvage.getMaximumDurability());
        assertEquals(40000 / repair.getMinimumQuantity(), repair.getBaseRepairDurability());
        assertEquals(40000 / salvage.getMaximumQuantity(), salvage.getBaseSalvageDurability());
        assertEquals(4, repair.getMinimumQuantity(), "counted from its recipe");
        assertEquals(10000, repair.getBaseRepairDurability());
        assertEquals(10000, salvage.getBaseSalvageDurability());
    }

    @Test
    void aYamlRowIsLeftAloneTableByTable() {
        final Resolution r = resolve(CompatTable.EMPTY, Set.of("examplemod:ruby_sword"), new Switches(true, true));
        assertFalse(repairs(r).containsKey("examplemod:ruby_sword"));
        assertFalse(salvages(r).containsKey("examplemod:ruby_sword"));
        assertNull(r.repairOrigin("examplemod:ruby_sword"));
        assertTrue(repairs(r).containsKey("examplemod:obsidian_sword"), "control");
    }

    @Test
    void theSwitchesTurnOffEachAutomaticTableAlone() {
        final Resolution noRepair = resolve(CompatTable.EMPTY, Set.of(), new Switches(false, true));
        assertEquals(List.of(), noRepair.repairables());
        assertFalse(noRepair.salvageables().isEmpty());
        final Resolution noSalvage = resolve(CompatTable.EMPTY, Set.of(), new Switches(true, false));
        assertEquals(List.of(), noSalvage.salvageables());
        assertFalse(noSalvage.repairables().isEmpty());
        assertNull(noSalvage.notSalvageableReason("examplemod:relic_blade"), "off is not a refusal");
    }

    // --- mod files --------------------------------------------------------------

    private static final String FILE = """
            { "format": 1,
              "repair": { "examplemod:ruby_sword": { "material": "minecraft:iron_ingot", "minimum_level": 3 },
                          "examplemod:no_set_sword": { "material": "examplemod:ruby", "minimum_quantity": 4,
                                                       "xp_multiplier": 2.5 } },
              "salvage": { "examplemod:ruby_sword": { "material": "examplemod:ruby" },
                           "examplemod:fancy_sword": { "material": "minecraft:diamond", "maximum_quantity": 1,
                                                       "minimum_level": 10 },
                           "examplemod:relic_blade": { "material": "examplemod:relic" },
                           "examplemod:odd_sword": { "material": "examplemod:odd" } } }
            """;

    @Test
    void aFileEntryBeatsTheAutomaticOneAndItsUnstatedFieldsAreFilledForItsOwnMaterial() {
        final Resolution r = resolve(files(FILE), Set.of(), new Switches(true, true));
        final Repairable sword = repairs(r).get("examplemod:ruby_sword");
        assertEquals("iron_ingot", sword.getRepairMaterial(), "the file's material, keyed like every table");
        assertEquals(3, sword.getMinimumLevel());
        assertEquals(2, sword.getMinimumQuantity(), "no recipe uses iron: the _sword shape");
        assertEquals(MaterialType.IRON, sword.getRepairMaterialType());
        assertEquals(Origin.FILE, r.repairOrigin("examplemod:ruby_sword"));
        assertEquals(Origin.AUTOMATIC, r.repairOrigin("examplemod:obsidian_sword"));

        final Salvageable salvage = salvages(r).get("examplemod:ruby_sword");
        assertEquals(2, salvage.getMaximumQuantity(), "unstated: the recipe count for the file's material");
        assertEquals(0, salvage.getMinimumLevel());
        final Salvageable fancy = salvages(r).get("examplemod:fancy_sword");
        assertEquals(1, fancy.getMaximumQuantity(), "stated: used as given");
        assertEquals(10, fancy.getMinimumLevel(), "stated: beats the vanilla floor");
        assertEquals(Origin.FILE, r.salvageOrigin("examplemod:fancy_sword"));
    }

    @Test
    void aFileGivesGearWithNoRepairSetAnEntryEvenWithTheSwitchesOff() {
        final Resolution r = resolve(files(FILE), Set.of(), new Switches(false, false));
        final Repairable club = repairs(r).get("examplemod:no_set_sword");
        assertEquals("examplemod:ruby", club.getRepairMaterial());
        assertEquals(4, club.getMinimumQuantity());
        assertEquals(2.5, club.getXpMultiplier());
        assertFalse(repairs(r).containsKey("examplemod:obsidian_sword"), "no file entry, switch off");
    }

    @Test
    void aFileSalvageEntryWithNoQuantityToFindIsWarnedAndSkippedNeverGuessed() {
        final Resolution r = resolve(files(FILE), Set.of(), new Switches(true, true));
        assertFalse(salvages(r).containsKey("examplemod:relic_blade"));
        assertEquals(1, r.diagnostics().size(), r.diagnostics().toString());
        assertTrue(r.diagnostics().get(0).message().contains("salvage entry for examplemod:relic_blade")
                && r.diagnostics().get(0).message().contains("add \"maximum_quantity\""));
        // The odd sword has no count either, but its name has a shape: 2.
        assertEquals(2, salvages(r).get("examplemod:odd_sword").getMaximumQuantity());
    }

    @Test
    void aYamlRowBeatsAFileEntry() {
        final Resolution r = resolve(files(FILE), Set.of("examplemod:ruby_sword"), new Switches(true, true));
        assertFalse(repairs(r).containsKey("examplemod:ruby_sword"));
        assertFalse(salvages(r).containsKey("examplemod:ruby_sword"));
    }

    @Test
    void theResolutionIsInstalledAndResetLikeTheOtherSessionTables() {
        final Resolution r = automatic();
        Resolution.install(r);
        assertEquals(r, Resolution.current());
        Resolution.reset();
        assertEquals(Resolution.EMPTY, Resolution.current());
        assertEquals(List.of(), Resolution.EMPTY.repairables());
    }

    // --- the self-check -----------------------------------------------------------

    @Test
    void theSelfCheckComparesVanillaCountsWithTheShippedTable() {
        final List<Repairable> shipped = List.of(
                repairable("iron_sword", "iron_ingot", MaterialType.IRON, 2),
                repairable("diamond_sword", "diamond", MaterialType.DIAMOND, 2),
                repairable("netherite_sword", "netherite_scrap", MaterialType.NETHERITE, 4),
                repairable("elytra", "phantom_membrane", MaterialType.OTHER, 1),
                repairable("othermod:yaml_sword", "examplemod:ruby", MaterialType.OTHER, 2));
        final Map<String, List<String>> sets = Map.of("iron_sword", List.of("iron_ingot"),
                "diamond_sword", List.of("diamond"), "netherite_sword", List.of("netherite_ingot"),
                "elytra", List.of("phantom_membrane"), "othermod:yaml_sword", List.of("examplemod:ruby"));
        final SelfCheck check = SelfCheck.of(shipped, sets, COUNTS);
        assertEquals(1, check.agree());
        assertEquals(List.of("diamond_sword 3 (shipped 2)"), check.differ());
        assertEquals(List.of("elytra"), check.noRecipe());
        assertEquals(1, check.notComparable(), "netherite: shipped scrap, set ingot");
        assertTrue(check.line().contains("1 vanilla items agree with the shipped repair table, 1 differ"),
                check.line());
    }
}
