package com.gmail.nossr50.config.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.compat.CompatFile.Diagnostic;
import com.gmail.nossr50.config.compat.CompatFile.Level;
import com.gmail.nossr50.config.compat.CompatFile.Table;
import com.gmail.nossr50.config.compat.CompatTable.Source;
import java.io.StringReader;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * TODO.md §88.C C.3: merging files (C-D3 and the C.3 plan's specificity rule). Same specificity: the later data pack
 * wins and the override names both files. Different specificity: a direct id beats a tag, whatever the order.
 */
class CompatTableTest {

    private static final Source A = new Source("examplemod:mcmmo/compat/a.json", "mod/examplemod");
    private static final Source B = new Source("modpack:mcmmo/compat/b.json", "file/modpack.zip");

    private static CompatFile.Result file(String json) {
        final CompatFile.Result r = CompatFile.parse("test", new StringReader(json), CompatFileTest.IDS);
        assertFalse(r.refused(), r.diagnostics().toString());
        return r;
    }

    private static List<String> messages(CompatTable.Builder b, Level level) {
        return b.diagnostics().stream().filter(d -> d.level() == level).map(Diagnostic::message).toList();
    }

    @AfterEach
    void reset() {
        CompatTable.reset();
    }

    @Test
    void ofTwoDirectEntriesTheLaterPackWinsAndTheOverrideNamesBothFiles() {
        final CompatTable.Builder b = new CompatTable.Builder()
                .add(file("{ \"format\": 1, \"block_xp\": { \"mining\": { \"examplemod:ruby_ore\": 1300 } } }"), A)
                .add(file("{ \"format\": 1, \"block_xp\": { \"mining\": { \"examplemod:ruby_ore\": 900 } } }"), B);
        final CompatTable t = b.build();
        assertEquals(900, t.blockXp("mining", "examplemod:ruby_ore"));
        assertEquals(B, t.entry(Table.BLOCK_XP, "mining", "examplemod:ruby_ore").source());
        final List<String> info = messages(b, Level.INFO);
        assertEquals(1, info.size(), info.toString());
        assertTrue(info.get(0).contains(B.toString()) && info.get(0).contains(A.toString())
                && info.get(0).contains("1300 -> 900"), info.get(0));
    }

    @Test
    void aGearOverrideNamesBothFilesAndBothEntriesAndAnIdenticalOneIsSilent() {
        final String ruby = "{ \"format\": 1, \"salvage\": { \"examplemod:ruby_sword\": "
                + "{ \"material\": \"examplemod:ruby\", \"maximum_quantity\": 2 } } }";
        final String iron = "{ \"format\": 1, \"salvage\": { \"examplemod:ruby_sword\": "
                + "{ \"material\": \"minecraft:iron_ingot\" } } }";
        final CompatTable.Builder b = new CompatTable.Builder().add(file(ruby), A).add(file(iron), B);
        assertEquals(new CompatFile.Gear("minecraft:iron_ingot", null, null, null),
                b.build().salvage("examplemod:ruby_sword"));
        final List<String> info = messages(b, Level.INFO);
        assertEquals(1, info.size(), info.toString());
        assertTrue(info.get(0).contains(B.toString()) && info.get(0).contains(A.toString())
                && info.get(0).contains("examplemod:ruby x2 -> minecraft:iron_ingot"), info.get(0));

        final CompatTable.Builder same = new CompatTable.Builder().add(file(ruby), A).add(file(ruby), B);
        assertEquals(2, same.build().salvage("examplemod:ruby_sword").quantity());
        assertEquals(List.of(), messages(same, Level.INFO));
        assertNull(same.build().repair("examplemod:ruby_sword"), "salvage is not repair");
    }

    @Test
    void twoFilesAgreeingIsNotAnOverrideLine() {
        final CompatTable.Builder b = new CompatTable.Builder()
                .add(file("{ \"format\": 1, \"bonus_drops\": { \"mining\": [\"examplemod:ruby_ore\"] } }"), A)
                .add(file("{ \"format\": 1, \"bonus_drops\": { \"mining\": [\"examplemod:ruby_ore\"] } }"), B);
        assertTrue(b.build().bonusDrops("mining", "examplemod:ruby_ore"));
        assertEquals(List.of(), messages(b, Level.INFO));
    }

    @Test
    void aDirectEntryBeatsATagFromAnyFileInEitherOrder() {
        final String direct = "{ \"format\": 1, \"block_xp\": { \"mining\": { \"examplemod:ruby_ore\": 1300 } } }";
        final String tag = "{ \"format\": 1, \"block_xp\": { \"mining\": { \"#c:ores\": 500 } } }";
        final CompatTable.Builder directFirst = new CompatTable.Builder().add(file(direct), A).add(file(tag), B);
        final CompatTable.Builder tagFirst = new CompatTable.Builder().add(file(tag), B).add(file(direct), A);
        for (CompatTable.Builder b : List.of(directFirst, tagFirst)) {
            final CompatTable t = b.build();
            assertEquals(1300, t.blockXp("mining", "examplemod:ruby_ore"), "the direct value stays");
            assertEquals(A, t.entry(Table.BLOCK_XP, "mining", "examplemod:ruby_ore").source());
            assertEquals(500, t.blockXp("mining", "othermod:tin_ore"), "the tag still fills the gap");
            assertEquals(List.of("block_xp: 1 values from a #tag entry yielded to a file naming the id directly"),
                    messages(b, Level.INFO));
            assertEquals(1, messages(b, Level.DEBUG).size());
        }
    }

    @Test
    void ofTwoTagEntriesTheLaterPackWins() {
        final CompatTable t = new CompatTable.Builder()
                .add(file("{ \"format\": 1, \"combat_xp\": { \"#examplemod:goblins\": 2.0 } }"), A)
                .add(file("{ \"format\": 1, \"combat_xp\": { \"#examplemod:goblins\": 4.0 } }"), B)
                .build();
        assertEquals(4.0, t.combatXp("examplemod:goblin"));
    }

    @Test
    void lookupsAcceptTheEnumSpellingOfASkill() {
        final CompatTable t = new CompatTable.Builder()
                .add(file("{ \"format\": 1, \"block_xp\": { \"herbalism\": { \"othermod:tin_ore\": 50 } } }"), A)
                .build();
        assertEquals(50, t.blockXp("HERBALISM", "othermod:tin_ore"), "consumers pass PrimarySkillType.name()");
        assertNull(t.blockXp("MINING", "othermod:tin_ore"), "control: another skill");
        assertNull(t.blockXp("HERBALISM", "othermod:other"), "control: another id");
    }

    @Test
    void sizeCountsPerTable() {
        final CompatTable t = new CompatTable.Builder().add(file("""
                { "format": 1, "block_xp": { "mining": { "#c:ores": 500 } },
                  "bonus_drops": { "mining": ["examplemod:ruby_ore"] } }
                """), A).build();
        assertEquals(2, t.size(Table.BLOCK_XP));
        assertEquals(1, t.size(Table.BONUS_DROPS));
        assertEquals(0, t.size(Table.COMBAT_XP));
    }

    @Test
    void emptyAnswersNothingAndIsWhatResetInstalls() {
        assertSame(CompatTable.EMPTY, CompatTable.current());
        assertNull(CompatTable.EMPTY.blockXp("mining", "examplemod:ruby_ore"));
        assertFalse(CompatTable.EMPTY.bonusDrops("mining", "examplemod:ruby_ore"));
        assertNull(CompatTable.EMPTY.combatXp("examplemod:goblin"));
        final CompatTable t = new CompatTable.Builder()
                .add(file("{ \"format\": 1, \"combat_xp\": { \"examplemod:goblin\": 2.0 } }"), A).build();
        CompatTable.install(t);
        assertSame(t, CompatTable.current());
        CompatTable.reset();
        assertSame(CompatTable.EMPTY, CompatTable.current());
    }

    // --- file order ----------------------------------------------------------

    private record F(String id, String pack) {
    }

    @Test
    void filesAreOrderedByPackPriorityThenIdAndAnUnknownPackGoesLast() {
        final List<F> files = List.of(new F("b:mcmmo/compat/x.json", "file/top.zip"),
                new F("a:mcmmo/compat/x.json", "file/top.zip"),
                new F("z:mcmmo/compat/x.json", "mod/low"),
                new F("c:mcmmo/compat/x.json", "unlisted"));
        final List<F> ordered = CompatTable.order(files, F::pack, F::id, List.of("vanilla", "mod/low", "file/top.zip"));
        final Function<F, String> id = F::id;
        assertEquals(List.of("z:mcmmo/compat/x.json", "a:mcmmo/compat/x.json", "b:mcmmo/compat/x.json",
                "c:mcmmo/compat/x.json"), ordered.stream().map(id).toList());
    }
}
