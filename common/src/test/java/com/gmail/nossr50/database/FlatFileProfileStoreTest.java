package com.gmail.nossr50.database;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.YamlConfiguration;
import com.gmail.nossr50.datatypes.player.PlayerProfile;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.util.skills.SkillTools;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Round-trips {@link PlayerProfile} data through the {@link FlatFileProfileStore} (MC-free, temp
 * directory). Verifies fresh-profile creation, save→reload fidelity of levels/xp, forward-compat
 * back-fill for skills absent from an old file, that a key naming no current skill is dropped, and
 * that {@link PlayerProfile#save} is a no-op when no store is bound.
 */
class FlatFileProfileStoreTest {

    private static final int STARTING_LEVEL = 0;

    @AfterEach
    void tearDown() {
        McMMOMod.setProfileStore(null);
    }

    @Test
    void loadsFreshProfileWhenNoFileExists(@TempDir Path dir) {
        final FlatFileProfileStore store = new FlatFileProfileStore(dir);
        final UUID uuid = UUID.randomUUID();

        assertFalse(store.hasProfile(uuid));
        final PlayerProfile profile = store.loadProfile(uuid, "Steve", STARTING_LEVEL);

        assertTrue(profile.isLoaded());
        assertEquals("Steve", profile.getPlayerName());
        assertEquals(uuid, profile.getUniqueId());
        assertEquals(STARTING_LEVEL, profile.getSkillLevel(PrimarySkillType.MINING));
    }

    @Test
    void savesAndReloadsLevelsAndXp(@TempDir Path dir) {
        final FlatFileProfileStore store = new FlatFileProfileStore(dir);
        McMMOMod.setProfileStore(store);
        final UUID uuid = UUID.randomUUID();

        final PlayerProfile profile = store.loadProfile(uuid, "Alex", STARTING_LEVEL);
        profile.modifySkill(PrimarySkillType.MINING, 7);
        profile.setSkillXpLevel(PrimarySkillType.MINING, 42.5F);
        profile.addLevels(PrimarySkillType.WOODCUTTING, 3);
        profile.save(true);

        assertTrue(store.hasProfile(uuid));
        assertTrue(Files.exists(dir.resolve(uuid + ".yml")));

        final PlayerProfile reloaded = store.loadProfile(uuid, "Alex", STARTING_LEVEL);
        assertEquals(7, reloaded.getSkillLevel(PrimarySkillType.MINING));
        assertEquals(42.5F, reloaded.getSkillXpLevelRaw(PrimarySkillType.MINING));
        assertEquals(3, reloaded.getSkillLevel(PrimarySkillType.WOODCUTTING));
        // Untouched skill retains the starting level.
        assertEquals(STARTING_LEVEL, reloaded.getSkillLevel(PrimarySkillType.ARCHERY));
    }

    @Test
    void backfillsSkillsMissingFromOldFile(@TempDir Path dir) throws Exception {
        final UUID uuid = UUID.randomUUID();
        // Hand-write a minimal "old" file that only knows about MINING.
        Files.writeString(dir.resolve(uuid + ".yml"),
                "uuid: " + uuid + "\nname: Old\nskills:\n  MINING: 9\n");

        final FlatFileProfileStore store = new FlatFileProfileStore(dir);
        final PlayerProfile profile = store.loadProfile(uuid, "Old", 2);

        assertEquals(9, profile.getSkillLevel(PrimarySkillType.MINING));
        // A skill absent from the file falls back to the supplied starting level.
        assertEquals(2, profile.getSkillLevel(PrimarySkillType.SWORDS));

        // Asserted over the whole enum rather than one hand-picked skill, because this is the
        // regression every NEW skill needs and naming them one at a time means the test only ever
        // covers the skills someone remembered to add. Every save file on disk predates Husbandry,
        // Stealth and Unarmored; a skill the loader failed to pre-populate would come back absent
        // and blow up on first read rather than defaulting quietly.
        for (PrimarySkillType skill : PrimarySkillType.values()) {
            if (skill == PrimarySkillType.MINING) {
                continue; // The one skill the hand-written file actually knows about.
            }
            if (SkillTools.isChildSkill(skill)) {
                // A child skill has no save key at all -- its level is the mean of its parents, so
                // it reads back as whatever they average to (Smelting is Mining+Repair, and this
                // file's Mining 9 drags it to 5). Nothing was defaulted, so there is nothing here
                // for this test to assert; SkillToolsTest#childSkillParents owns that contract.
                continue;
            }
            assertEquals(2, profile.getSkillLevel(skill),
                    () -> skill + " must default to the starting level, not go missing");
        }
    }

    /**
     * The wiki tells a player who updated to 2.0 that copying their world's
     * {@code mcmmo-1.x-backup/players/<uuid>.yml} into {@code mcmmo/players/} brings their levels back
     * (TODO.md §102). That holds only while 2.x reads v1.5.2's file shape: every non-child skill under
     * its v1.5.2 constant name. The names are typed out here, as v1.5.2 wrote them (tag
     * {@code mc26.3-v1.5.2}), not derived from today's enum, so a renamed skill fails this test instead of
     * silently zeroing a restored level. A renamed cooldown key (v1.5.2's placeholder super abilities) is
     * the one loss, and a cooldown is not progress.
     */
    @Test
    void aProfileWrittenByV152LoadsEveryLevelAndXp(@TempDir Path dir) throws Exception {
        final List<String> v152NonChildSkills = List.of("ALCHEMY", "ARCHERY", "AXES", "COOKING", "CROSSBOWS",
                "EXCAVATION", "FISHING", "FLYING", "HERBALISM", "HUNTER", "HUSBANDRY", "MACES", "MINING", "PARKOUR",
                "REPAIR", "SPEARS", "STEALTH", "SWIMMING", "SWORDS", "TAMING", "TRIDENTS", "UNARMED", "UNARMORED",
                "WOODCUTTING");
        final UUID uuid = UUID.randomUUID();
        final StringBuilder file = new StringBuilder()
                .append("uuid: ").append(uuid).append("\nname: Restored\nlastLogin: 1764000000000\n")
                .append("scoreboardTipsShown: 0\nskills:\n");
        for (int i = 0; i < v152NonChildSkills.size(); i++) {
            file.append("  ").append(v152NonChildSkills.get(i)).append(": ").append(100 + i).append('\n');
        }
        file.append("experience:\n");
        for (int i = 0; i < v152NonChildSkills.size(); i++) {
            file.append("  ").append(v152NonChildSkills.get(i)).append(": ").append(i + 0.5).append('\n');
        }
        file.append("cooldowns:\n  BERSERK: 0\n  TRIDENTS_SUPER_ABILITY: 0\n")
                .append("data:\n  CHIMAERA_WING_DATS: 0\nkills:\n  minecraft:zombie: 12\n");
        Files.writeString(dir.resolve(uuid + ".yml"), file);

        final PlayerProfile profile = new FlatFileProfileStore(dir).loadProfile(uuid, "Restored", STARTING_LEVEL);

        assertEquals(v152NonChildSkills, SkillTools.NON_CHILD_SKILLS.stream().map(Enum::name).sorted().toList(),
                "2.x's saved skills differ from v1.5.2's: update the list and the wiki's restore answer");
        for (int i = 0; i < v152NonChildSkills.size(); i++) {
            final PrimarySkillType skill = PrimarySkillType.valueOf(v152NonChildSkills.get(i));
            assertEquals(100 + i, profile.getSkillLevel(skill), () -> skill + " level lost on restore");
            assertEquals((float) (i + 0.5), profile.getSkillXpLevelRaw(skill), () -> skill + " XP lost on restore");
        }
    }

    @Test
    void anUnknownSkillKeyIsIgnoredOnReadAndNotWrittenBack(@TempDir Path dir)
            throws Exception {
        // A key that names no current skill (AGILITY and ACROBATICS are two old spellings; since
        // 2.0 nothing reads either, TODO.md §90.B) is ignored on read and never written back.
        //
        // ⚠️ Both halves matter and only one is obvious. Load ignores it because the loader
        // iterates SkillTools.NON_CHILD_SKILLS; SAVE drops it because saveProfile builds a FRESH
        // YamlConfiguration rather than merging into what was read. The save direction is where
        // the Taming UniqueDataType defect lived.
        final UUID uuid = UUID.randomUUID();
        Files.writeString(dir.resolve(uuid + ".yml"),
                "uuid: " + uuid + "\nname: Veteran\n"
                        + "skills:\n  ACROBATICS: 47\n  AGILITY: 63\n  PARKOUR: 30\n"
                        + "experience:\n  ACROBATICS: 812.5\n  AGILITY: 100.0\n");

        final FlatFileProfileStore store = new FlatFileProfileStore(dir);
        McMMOMod.setProfileStore(store);
        final PlayerProfile profile = store.loadProfile(uuid, "Veteran", STARTING_LEVEL);

        assertEquals(30, profile.getSkillLevel(PrimarySkillType.PARKOUR),
                "an unknown key must not be read into a current skill");

        // Dirty the profile so save() actually rewrites: nothing marks it dirty on load.
        profile.addLevels(PrimarySkillType.MINING, 1);
        profile.save(true);

        final String written = Files.readString(dir.resolve(uuid + ".yml"));
        assertFalse(written.contains("AGILITY"), written);
        assertFalse(written.contains("ACROBATICS"), written);
        assertTrue(written.contains("PARKOUR: 30"), written);
    }

    // --- Hunter's kill counters (D-HU2) -------------------------------------------------------
    //
    // The one open-ended, string-keyed section in the profile. Everything above is a fixed key set
    // derived from an enum's .values(), so a bad entry costs one skill its default; here both the keys
    // AND the entry count come off disk, which makes this the only place a save file can drive an
    // allocation. Each test below pins one of the four guards in FlatFileProfileStore#readMobKills.

    @Test
    void savesAndReloadsMobKillCounters(@TempDir Path dir) {
        final FlatFileProfileStore store = new FlatFileProfileStore(dir);
        McMMOMod.setProfileStore(store);
        final UUID uuid = UUID.randomUUID();

        final PlayerProfile profile = store.loadProfile(uuid, "Hunter", STARTING_LEVEL);
        for (int i = 0; i < 3; i++) {
            profile.incrementMobKills("minecraft:zombie");
        }
        profile.incrementMobKills("minecraft:creeper");
        profile.save(true);

        final PlayerProfile reloaded = store.loadProfile(uuid, "Hunter", STARTING_LEVEL);
        assertEquals(3, reloaded.getMobKills("minecraft:zombie"));
        assertEquals(1, reloaded.getMobKills("minecraft:creeper"));
        assertEquals(0, reloaded.getMobKills("minecraft:skeleton"));
        assertEquals(2, reloaded.getAllMobKills().size());
    }

    @Test
    void aMobIdContainingADotSurvivesTheRoundTrip(@TempDir Path dir) {
        // The trap this exists for: a registry namespace legally contains '.' ([a-z0-9_.-]), and
        // YamlConfiguration's addresses are dot-delimited. Writing this section key-by-key as
        // "kills.<id>" would silently bury a modded id in a phantom subsection and read back 0.
        final FlatFileProfileStore store = new FlatFileProfileStore(dir);
        McMMOMod.setProfileStore(store);
        final UUID uuid = UUID.randomUUID();

        final PlayerProfile profile = store.loadProfile(uuid, "Modded", STARTING_LEVEL);
        profile.incrementMobKills("some.pack:dread.beast");
        profile.incrementMobKills("some.pack:dread.beast");
        profile.save(true);

        final PlayerProfile reloaded = store.loadProfile(uuid, "Modded", STARTING_LEVEL);
        assertEquals(2, reloaded.getMobKills("some.pack:dread.beast"));
        assertEquals(1, reloaded.getAllMobKills().size());
    }

    @Test
    void aCountedKillAloneIsEnoughToMakeTheProfileSave(@TempDir Path dir) {
        // save() is a no-op on a clean profile, so if incrementMobKills failed to dirty it a whole
        // session of mastery progress would vanish on quit -- and nothing would log it.
        final FlatFileProfileStore store = new FlatFileProfileStore(dir);
        McMMOMod.setProfileStore(store);
        final UUID uuid = UUID.randomUUID();

        final PlayerProfile profile = store.loadProfile(uuid, "Dirty", STARTING_LEVEL);
        profile.incrementMobKills("minecraft:zombie");
        profile.save(true);

        assertTrue(store.hasProfile(uuid), "the kill alone must have dirtied the profile");
        assertEquals(1, store.loadProfile(uuid, "Dirty", STARTING_LEVEL)
                .getMobKills("minecraft:zombie"));
    }

    @Test
    void aProfileWithNoKillsWritesNoKillsSectionAtAll(@TempDir Path dir) throws Exception {
        // Keeps every pre-Hunter save byte-identical to what it was, and keeps the section
        // proportional to what the player actually did rather than to the mob roster.
        final FlatFileProfileStore store = new FlatFileProfileStore(dir);
        McMMOMod.setProfileStore(store);
        final UUID uuid = UUID.randomUUID();

        final PlayerProfile profile = store.loadProfile(uuid, "Pacifist", STARTING_LEVEL);
        profile.addLevels(PrimarySkillType.MINING, 1);
        profile.save(true);

        // Asserted through the parser, NOT with a substring search on the raw text: "kills" is a
        // substring of "skills", which every profile writes, so the naive string check passes
        // unconditionally and proves nothing.
        final YamlConfiguration written =
                YamlConfiguration.loadConfiguration(dir.resolve(uuid + ".yml"));
        assertFalse(written.contains("kills"), Files.readString(dir.resolve(uuid + ".yml")));
        assertTrue(written.contains("skills"), "the rest of the profile is still written");
    }

    @Test
    void aProfileWrittenBeforeHunterExistedLoadsWithNoKillCounters(@TempDir Path dir)
            throws Exception {
        // The old-profile regression the plan calls for: every save file on disk predates Hunter, so
        // an absent section must read as "killed nothing", never as a failure.
        final UUID uuid = UUID.randomUUID();
        Files.writeString(dir.resolve(uuid + ".yml"),
                "uuid: " + uuid + "\nname: Veteran\nskills:\n  MINING: 9\n");

        final FlatFileProfileStore store = new FlatFileProfileStore(dir);
        final PlayerProfile profile = store.loadProfile(uuid, "Veteran", 2);

        assertTrue(profile.getAllMobKills().isEmpty());
        assertEquals(0, profile.getMobKills("minecraft:zombie"));
        // And the rest of the profile is untouched by the new section's absence.
        assertEquals(9, profile.getSkillLevel(PrimarySkillType.MINING));
        assertEquals(2, profile.getSkillLevel(PrimarySkillType.HUNTER));
    }

    @Test
    void unusableKillEntriesAreDroppedRatherThanTrusted(@TempDir Path dir) throws Exception {
        // A count is a threshold comparison's input, so a negative or non-numeric one is worse than a
        // missing row: it would reach the mastery resolver as a number no threshold expects.
        final UUID uuid = UUID.randomUUID();
        Files.writeString(dir.resolve(uuid + ".yml"),
                "uuid: " + uuid + "\nname: Corrupt\n"
                        + "kills:\n"
                        + "  minecraft:zombie: 1204\n"
                        + "  minecraft:creeper: -50\n"
                        + "  minecraft:skeleton: 0\n"
                        + "  minecraft:spider: not_a_number\n"
                        + "  minecraft:blaze:\n"
                        + "  '': 77\n");

        final FlatFileProfileStore store = new FlatFileProfileStore(dir);
        final PlayerProfile profile = store.loadProfile(uuid, "Corrupt", STARTING_LEVEL);

        assertEquals(1204, profile.getMobKills("minecraft:zombie"));
        assertEquals(0, profile.getMobKills("minecraft:creeper"), "a negative count is dropped");
        assertEquals(0, profile.getMobKills("minecraft:skeleton"), "a zero is not worth carrying");
        assertEquals(0, profile.getMobKills("minecraft:spider"), "a non-numeric count is dropped");
        assertEquals(0, profile.getMobKills("minecraft:blaze"), "a null count is dropped");
        assertEquals(0, profile.getMobKills(""), "a blank mob id is dropped");
        assertEquals(1, profile.getAllMobKills().size(), profile.getAllMobKills().toString());
    }

    @Test
    void aKillsValueThatIsNotASectionIsIgnored(@TempDir Path dir) throws Exception {
        final UUID uuid = UUID.randomUUID();
        Files.writeString(dir.resolve(uuid + ".yml"),
                "uuid: " + uuid + "\nname: Wrong\nskills:\n  MINING: 4\nkills: nonsense\n");

        final FlatFileProfileStore store = new FlatFileProfileStore(dir);
        final PlayerProfile profile = store.loadProfile(uuid, "Wrong", STARTING_LEVEL);

        // Degrades to "no kills" and leaves the rest of the profile intact, rather than throwing on a
        // cast and costing the player every skill they had.
        assertTrue(profile.getAllMobKills().isEmpty());
        assertEquals(4, profile.getSkillLevel(PrimarySkillType.MINING));
    }

    @Test
    void anOversizedKillSectionIsTruncatedOnReadRatherThanLoadedWhole(@TempDir Path dir)
            throws Exception {
        // [[placed-block-persistence]] defect #16 generalised from one number to a whole collection:
        // never let a size read off disk drive an allocation. 4,096 is ~40x the vanilla mob roster, so
        // reaching it means a modded world or a corrupt file -- both cases where "load it all" is a bug.
        final int oversized = PlayerProfile.MAX_TRACKED_MOB_TYPES + 500;
        final StringBuilder yaml = new StringBuilder(64 * oversized);
        final UUID uuid = UUID.randomUUID();
        yaml.append("uuid: ").append(uuid).append("\nname: Modpack\nkills:\n");
        for (int i = 0; i < oversized; i++) {
            yaml.append("  test:mob_").append(i).append(": 1\n");
        }
        Files.writeString(dir.resolve(uuid + ".yml"), yaml);

        final FlatFileProfileStore store = new FlatFileProfileStore(dir);
        final PlayerProfile profile = store.loadProfile(uuid, "Modpack", STARTING_LEVEL);

        assertEquals(PlayerProfile.MAX_TRACKED_MOB_TYPES, profile.getAllMobKills().size());
    }

    @Test
    void saveIsNoOpWithoutBoundStore(@TempDir Path dir) {
        final FlatFileProfileStore store = new FlatFileProfileStore(dir);
        final UUID uuid = UUID.randomUUID();
        final PlayerProfile profile = store.loadProfile(uuid, "NoStore", STARTING_LEVEL);
        profile.modifySkill(PrimarySkillType.MINING, 5);

        // No store bound → save() degrades to a no-op, nothing written.
        profile.save(true);

        assertFalse(store.hasProfile(uuid));
    }

    @Test
    void aSaveThatFailsLeavesThePreviousProfileWholeWithNoTempBehind(@TempDir Path dir) throws IOException {
        // TODO.md §90.C: a profile used to be written in place, so a failure part-way through truncated a player's
        // progress. Save once for real, then fail the next save at its final step.
        final UUID uuid = UUID.randomUUID();
        final FlatFileProfileStore good = new FlatFileProfileStore(dir);
        final PlayerProfile profile = good.loadProfile(uuid, "Crash", STARTING_LEVEL);
        profile.modifySkill(PrimarySkillType.MINING, 12);
        good.saveProfile(profile);
        final Path file = dir.resolve(uuid + ".yml");
        final byte[] before = Files.readAllBytes(file);

        final FlatFileProfileStore failing = new FlatFileProfileStore(dir, (from, to) -> {
            throw new IOException("injected: the move failed");
        });
        profile.modifySkill(PrimarySkillType.MINING, 99);
        final UncheckedIOException thrown = assertThrows(UncheckedIOException.class,
                () -> failing.saveProfile(profile));

        assertEquals("injected: the move failed", thrown.getCause().getMessage(), "the caller must see the cause");
        assertArrayEquals(before, Files.readAllBytes(file), "a failed save changed the profile on disk");
        try (Stream<Path> files = Files.list(dir)) {
            assertEquals(List.of(file), files.toList(), "a failed save left a temp file beside the profile");
        }
        assertEquals(12, good.loadProfile(uuid, "Crash", STARTING_LEVEL).getSkillLevel(PrimarySkillType.MINING));
    }
}
