package com.gmail.nossr50.config.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.compat.CompatFile.Diagnostic;
import com.gmail.nossr50.config.compat.CompatFile.Kind;
import com.gmail.nossr50.config.compat.CompatFile.Level;
import com.gmail.nossr50.config.compat.CompatFile.Result;
import com.gmail.nossr50.config.compat.CompatFile.Table;
import com.gmail.nossr50.config.compat.CompatFile.Value;
import java.io.StringReader;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * TODO.md §88.C C.3: schema v1 (C-D5). Every refusal refuses the whole file with one ERROR; every rejection is a WARN
 * naming the entry while its good sibling is kept, so a reader that skips too much or too little fails here.
 */
class CompatFileTest {

    static final String SOURCE = "examplemod:mcmmo/compat/test.json (pack mod/examplemod)";

    /** A small game: three modded blocks, two modded mobs, a vanilla block and mob, and a few tags. */
    static final CompatFile.Ids IDS = new CompatFile.Ids() {
        private final Set<String> blocks = Set.of("examplemod:ruby_ore", "examplemod:dark_ruby_ore",
                "othermod:tin_ore", "minecraft:stone");
        private final Set<String> entities = Set.of("examplemod:goblin", "examplemod:wraith", "minecraft:zombie");
        private final Map<String, List<String>> blockTags = Map.of(
                "examplemod:ruby_ores", List.of("examplemod:ruby_ore", "examplemod:dark_ruby_ore"),
                "c:ores", List.of("minecraft:iron_ore", "minecraft:diamond_ore", "examplemod:ruby_ore",
                        "othermod:tin_ore"),
                "examplemod:empty", List.of());
        private final Map<String, List<String>> entityTags = Map.of(
                "examplemod:goblins", List.of("examplemod:goblin", "minecraft:zombie"));

        @Override
        public boolean exists(@NotNull Kind kind, @NotNull String id) {
            return (kind == Kind.BLOCK ? blocks : entities).contains(id);
        }

        @Override
        public @Nullable Collection<String> tag(@NotNull Kind kind, @NotNull String tagId) {
            return (kind == Kind.BLOCK ? blockTags : entityTags).get(tagId);
        }
    };

    static Result parse(String json) {
        return CompatFile.parse(SOURCE, new StringReader(json), IDS);
    }

    static List<String> at(Result r, Level level) {
        return r.diagnostics().stream().filter(d -> d.level() == level).map(Diagnostic::message).toList();
    }

    /** "table|skill|key" -> number, for compact assertions. */
    static Map<String, Double> values(Result r) {
        return r.values().stream().collect(Collectors.toMap(
                v -> v.table().jsonName() + "|" + (v.skill() == null ? "" : v.skill()) + "|" + v.key(),
                Value::number));
    }

    static void assertOneWarnNaming(Result r, String fragment) {
        final List<String> hits = at(r, Level.WARN).stream().filter(m -> m.contains(fragment)).toList();
        assertEquals(1, hits.size(), "exactly one WARN naming " + fragment + ", got " + at(r, Level.WARN));
    }

    // --- a good file ----------------------------------------------------------

    @Test
    void aFullV1FileIsReadWhole() {
        final Result r = parse("""
                { "format": 1,
                  "$schema": "https://example.invalid/mcmmo-compat.schema.json",
                  "block_xp": { "mining": { "examplemod:ruby_ore": 1300 }, "excavation": {} },
                  "bonus_drops": { "mining": ["examplemod:ruby_ore", "othermod:tin_ore"] },
                  "combat_xp": { "examplemod:goblin": 2.5 } }
                """);
        assertFalse(r.refused());
        assertEquals(Map.of(
                "block_xp|mining|examplemod:ruby_ore", 1300.0,
                "bonus_drops|mining|examplemod:ruby_ore", 1.0,
                "bonus_drops|mining|othermod:tin_ore", 1.0,
                "combat_xp||examplemod:goblin", 2.5), values(r));
        assertEquals(4, r.accepted());
        assertEquals(0, r.rejected());
        assertEquals(List.of(), at(r, Level.WARN), "$schema and an empty skill table are not rejections");
        assertEquals(List.of(), at(r, Level.ERROR));
        assertEquals(List.of(SOURCE + ": 4 entries accepted (4 values), 0 rejected"), at(r, Level.INFO));
    }

    @Test
    void everyDiagnosticNamesTheFile() {
        final Result r = parse("{ \"format\": 1, \"block_xp\": { \"mining\": { \"absentmod:x\": 5 } } }");
        assertFalse(r.diagnostics().isEmpty());
        r.diagnostics().forEach(d -> assertTrue(d.message().startsWith(SOURCE + ": "), d.message()));
    }

    // --- the whole file refused -------------------------------------------------

    @ParameterizedTest
    @ValueSource(strings = {
        "{",                                     // not JSON
        "{ \"format\": 1 } { }",                 // trailing content
        "[ { \"format\": 1 } ]",                 // not an object
        "\"format\"",                            // a string
        "{ \"block_xp\": {} }",                  // no format
        "{ \"format\": \"1\" }",                 // format as a string
        "{ \"format\": 1.5 }",                   // not whole
        "{ \"format\": 0 }",                     // below 1
        "{ \"format\": -1 }",
        "{ \"format\": null }",
        "{ \"format\": 99999999999 }",           // out of int range
        "{ \"format\": 2, \"combat_xp\": { \"examplemod:goblin\": 2.5 } }", // newer than this mcMMO
    })
    void aFileThatCannotBeTrustedWholeIsRefusedWithOneErrorAndGivesNothing(String json) {
        final Result r = parse(json);
        assertTrue(r.refused(), json);
        assertEquals(List.of(), r.values(), "a refused file contributes no value: " + json);
        assertEquals(1, at(r, Level.ERROR).size(), json + " -> " + r.diagnostics());
        assertEquals(0, r.accepted());
    }

    @Test
    void aNewerFormatSaysWhichAndToUpdate() {
        final String error = at(parse("{ \"format\": 2 }"), Level.ERROR).get(0);
        assertTrue(error.contains("format 2") && error.contains("format 1") && error.contains("Update mcMMO"), error);
    }

    @Test
    void anOlderOrEqualFormatIsRead() {
        assertFalse(parse("{ \"format\": 1 }").refused());
        assertFalse(parse("{ \"format\": 1.0 }").refused(), "1.0 is the whole number 1");
    }

    // --- tables and skills ------------------------------------------------------

    @Test
    void anUnknownTableIsWarnedAndTheRestKept() {
        final Result r = parse("""
                { "format": 1, "smelting_xp": { "examplemod:ruby": 5 },
                  "combat_xp": { "examplemod:goblin": 2.0 } }
                """);
        assertOneWarnNaming(r, "\"smelting_xp\" is not a table");
        assertEquals(Map.of("combat_xp||examplemod:goblin", 2.0), values(r));
        assertEquals(1, r.rejected());
    }

    @Test
    void aSkillTheTableDoesNotTakeIsWarned() {
        final Result r = parse("""
                { "format": 1,
                  "block_xp": { "fishing": { "examplemod:ruby_ore": 5 }, "Mining": { "examplemod:ruby_ore": 6 },
                                "mining": { "examplemod:ruby_ore": 7 } },
                  "bonus_drops": { "excavation": ["examplemod:ruby_ore"] } }
                """);
        assertOneWarnNaming(r, "\"block_xp.fishing\"");
        assertOneWarnNaming(r, "\"block_xp.Mining\"");
        assertOneWarnNaming(r, "\"bonus_drops.excavation\"");
        assertEquals(Map.of("block_xp|mining|examplemod:ruby_ore", 7.0), values(r));
    }

    @Test
    void aTableOfTheWrongShapeIsWarned() {
        final Result r = parse("""
                { "format": 1, "block_xp": [1], "bonus_drops": { "mining": { "examplemod:ruby_ore": true } },
                  "combat_xp": { "examplemod:goblin": 2.0 } }
                """);
        assertOneWarnNaming(r, "\"block_xp\" must be a JSON object");
        assertOneWarnNaming(r, "\"bonus_drops.mining\" must be a JSON list");
        assertEquals(Map.of("combat_xp||examplemod:goblin", 2.0), values(r));
    }

    @Test
    void repairAndSalvageAreCountedAndNamedNotAppliedNotRejected() {
        final Result r = parse("""
                { "format": 1,
                  "repair": { "examplemod:ruby_sword": { "material": "examplemod:ruby" } },
                  "salvage": { "examplemod:ruby_sword": {}, "examplemod:ruby_axe": {} } }
                """);
        assertEquals(3, r.later());
        assertEquals(0, r.rejected());
        assertEquals(List.of(), r.values());
        assertEquals(2, at(r, Level.INFO).stream().filter(m -> m.contains("not applied by this mcMMO build"))
                .count());
    }

    // --- entries ----------------------------------------------------------------

    @Test
    void eachBadIdIsWarnedByNameAndItsGoodSiblingKept() {
        final Result r = parse("""
                { "format": 1, "block_xp": { "mining": {
                    "ruby_ore": 10, "ExampleMod:Ruby_Ore": 11, "minecraft:stone": 12, "stone": 13,
                    "absentmod:x": 14, "#absentmod:ores": 15, "#minecraft:not a tag": 16,
                    "examplemod:ruby_ore": 1300 } },
                  "combat_xp": { "minecraft:zombie": 3.0, "examplemod:wraith": 1.5 } }
                """);
        assertOneWarnNaming(r, "\"ruby_ore\": has no namespace; write it as <mod id>:ruby_ore");
        assertOneWarnNaming(r, "\"ExampleMod:Ruby_Ore\": is not a valid id");
        assertOneWarnNaming(r, "\"minecraft:stone\": a mod file cannot set a minecraft: value");
        assertOneWarnNaming(r, "\"stone\": has no namespace");
        assertOneWarnNaming(r, "\"absentmod:x\": no block with this id");
        assertOneWarnNaming(r, "\"#absentmod:ores\": no block tag with this id");
        assertOneWarnNaming(r, "\"#minecraft:not a tag\": is not a valid id");
        assertOneWarnNaming(r, "\"minecraft:zombie\": a mod file cannot set a minecraft: value");
        assertEquals(8, r.rejected());
        assertEquals(Map.of("block_xp|mining|examplemod:ruby_ore", 1300.0, "combat_xp||examplemod:wraith", 1.5),
                values(r));
    }

    @Test
    void anEntityIdIsCheckedAgainstEntitiesNotBlocks() {
        final Result r = parse("{ \"format\": 1, \"combat_xp\": { \"examplemod:ruby_ore\": 2.0 } }");
        assertOneWarnNaming(r, "no entity type with this id");
        assertEquals(List.of(), r.values());
    }

    @Test
    void eachBadNumberIsWarnedByNameAndItsGoodSiblingKept() {
        final Result r = parse("""
                { "format": 1,
                  "block_xp": {
                    "mining": { "examplemod:ruby_ore": "100", "othermod:tin_ore": 1.5,
                                "examplemod:dark_ruby_ore": 900 },
                    "woodcutting": { "examplemod:ruby_ore": 0, "othermod:tin_ore": -3,
                                     "examplemod:dark_ruby_ore": 3000000000 },
                    "herbalism": { "examplemod:ruby_ore": null, "othermod:tin_ore": 50 } },
                  "combat_xp": { "examplemod:goblin": 0, "examplemod:wraith": -1.0 } }
                """);
        assertOneWarnNaming(r, "\"block_xp.mining\" \"examplemod:ruby_ore\": \"100\" is not a whole number");
        assertOneWarnNaming(r, "\"othermod:tin_ore\": 1.5 is not a whole number");
        assertOneWarnNaming(r, "\"block_xp.woodcutting\" \"examplemod:ruby_ore\": 0 XP; a mod file sets positive");
        assertOneWarnNaming(r, "\"othermod:tin_ore\": -3 XP");
        assertOneWarnNaming(r, "3000000000 is not a whole number");
        assertOneWarnNaming(r, "\"block_xp.herbalism\" \"examplemod:ruby_ore\": null");
        assertOneWarnNaming(r, "\"examplemod:goblin\": 0 is not a positive multiplier");
        assertOneWarnNaming(r, "\"examplemod:wraith\": -1.0 is not a positive multiplier");
        assertEquals(8, r.rejected());
        assertEquals(Map.of("block_xp|mining|examplemod:dark_ruby_ore", 900.0,
                "block_xp|herbalism|othermod:tin_ore", 50.0), values(r));
    }

    @Test
    void anInfiniteMultiplierIsRejected() {
        final Result r = parse("{ \"format\": 1, \"combat_xp\": { \"examplemod:goblin\": 1e400 } }");
        assertOneWarnNaming(r, "is not a positive multiplier");
        assertEquals(List.of(), r.values());
    }

    @Test
    void aNonStringBonusDropsMemberIsWarned() {
        final Result r = parse("{ \"format\": 1, \"bonus_drops\": { \"mining\": [5, \"examplemod:ruby_ore\"] } }");
        assertOneWarnNaming(r, "\"bonus_drops.mining\": 5 is not an id string");
        assertEquals(Map.of("bonus_drops|mining|examplemod:ruby_ore", 1.0), values(r));
    }

    @Test
    void aDuplicateKeyIsWarnedAndTheLaterValueUsed() {
        final Result r = parse("""
                { "format": 1, "block_xp": { "mining": { "examplemod:ruby_ore": 100, "examplemod:ruby_ore": 200 } } }
                """);
        assertOneWarnNaming(r, "\"block_xp.mining.examplemod:ruby_ore\" appears twice; the later value is used");
        assertEquals(Map.of("block_xp|mining|examplemod:ruby_ore", 200.0), values(r));
    }

    // --- tags ---------------------------------------------------------------------

    @Test
    void aTagExpandsToItsNonVanillaMembersOnlyAndSaysHowMany() {
        final Result r = parse("{ \"format\": 1, \"block_xp\": { \"mining\": { \"#c:ores\": 500 } } }");
        assertEquals(Map.of("block_xp|mining|examplemod:ruby_ore", 500.0, "block_xp|mining|othermod:tin_ore", 500.0),
                values(r), "minecraft:iron_ore and minecraft:diamond_ore are never set by a file");
        assertTrue(at(r, Level.INFO).stream().anyMatch(m -> m.contains("\"#c:ores\": expands to 2 ids (2 minecraft: "
                + "members skipped")), at(r, Level.INFO).toString());
        assertTrue(r.values().stream().allMatch(Value::fromTag));
        assertEquals(1, r.accepted(), "a tag entry is one entry");
    }

    @Test
    void anEntityTagSkipsItsVanillaMembersToo() {
        final Result r = parse("{ \"format\": 1, \"combat_xp\": { \"#examplemod:goblins\": 3.0 } }");
        assertEquals(Map.of("combat_xp||examplemod:goblin", 3.0), values(r));
    }

    @Test
    void anEmptyTagIsAcceptedAndSaysItExpandsToNothing() {
        final Result r = parse("{ \"format\": 1, \"bonus_drops\": { \"mining\": [\"#examplemod:empty\"] } }");
        assertEquals(0, r.rejected());
        assertEquals(List.of(), r.values());
        assertTrue(at(r, Level.INFO).stream().anyMatch(m -> m.contains("expands to 0 ids")));
    }

    @Test
    void aDirectIdBeatsATagInTheSameFileWhicheverComesFirst() {
        final Result tagFirst = parse("""
                { "format": 1, "block_xp": { "mining": { "#examplemod:ruby_ores": 500, "examplemod:ruby_ore": 1300 } } }
                """);
        final Result tagLast = parse("""
                { "format": 1, "block_xp": { "mining": { "examplemod:ruby_ore": 1300, "#examplemod:ruby_ores": 500 } } }
                """);
        for (Result r : List.of(tagFirst, tagLast)) {
            assertEquals(Map.of("block_xp|mining|examplemod:ruby_ore", 1300.0,
                    "block_xp|mining|examplemod:dark_ruby_ore", 500.0), values(r));
        }
    }

    @Test
    void ofTwoTagsCoveringAnIdTheLaterWins() {
        final Result r = parse("""
                { "format": 1, "block_xp": { "mining": { "#examplemod:ruby_ores": 500, "#c:ores": 700 } } }
                """);
        assertEquals(700.0, values(r).get("block_xp|mining|examplemod:ruby_ore"));
        assertEquals(500.0, values(r).get("block_xp|mining|examplemod:dark_ruby_ore"));
    }

    // --- the WARN cap -------------------------------------------------------------

    @Test
    void pastTheCapRejectionsAreCountedExactlyAndKeptAtDebug() {
        final StringBuilder json = new StringBuilder("{ \"format\": 1, \"block_xp\": { \"mining\": {");
        for (int i = 0; i < 30; i++) {
            json.append("\"absentmod:block_").append(i).append("\": 5, ");
        }
        json.append("\"examplemod:ruby_ore\": 1300 } } }");
        final Result r = parse(json.toString());
        assertEquals(30, r.rejected());
        final List<String> warns = at(r, Level.WARN);
        assertEquals(CompatFile.WARN_CAP + 1, warns.size());
        assertTrue(warns.get(warns.size() - 1).contains("5 more rejected entries not shown"), warns.toString());
        assertEquals(5, at(r, Level.DEBUG).size());
        assertEquals(Map.of("block_xp|mining|examplemod:ruby_ore", 1300.0), values(r));
        assertTrue(at(r, Level.INFO).get(at(r, Level.INFO).size() - 1).contains("30 rejected"));
    }

    @Test
    void tablesAreKnownByTheirJsonNames() {
        assertEquals("block_xp", Table.BLOCK_XP.jsonName());
        assertEquals("bonus_drops", Table.BONUS_DROPS.jsonName());
        assertEquals("combat_xp", Table.COMBAT_XP.jsonName());
    }
}
