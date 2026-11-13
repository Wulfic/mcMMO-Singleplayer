package com.gmail.nossr50.config.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.gmail.nossr50.loader.LoaderServices;
import com.gmail.nossr50.mc.client.settings.McMMOSettings;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * <b>"Is settings.toml new?" is answered before the loader creates it</b> (TODO.md 85.R-am, M4 point 3). Every loader
 * writes the file with the spec's defaults as it registers it. Asked after that, a brand-new install looks like an
 * existing one, the seed never runs, and every player's YAML values are silently replaced by defaults.
 */
class SettingsRegistrationTest {

    /** A loader that does what the real ones do on register: write the file. */
    private static final class CreatingLoader implements LoaderServices {
        final Path dir;
        final List<String> registered = new ArrayList<>();

        CreatingLoader(Path dir) {
            this.dir = dir;
        }

        @Override
        public boolean isPoisonDamage(net.minecraft.world.damagesource.DamageSource source) {
            return false;
        }

        @Override
        public String name() {
            return "Creating";
        }

        @Override
        public Path configDir() {
            return dir;
        }

        @Override
        public void registerCommonConfig(ModConfigSpec spec, String fileName) {
            registered.add(fileName);
            try {
                Files.createDirectories(dir.resolve(fileName).getParent());
                Files.writeString(dir.resolve(fileName), "# written by the loader\n");
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }

    @Test
    void aNewInstallIsFreshEvenThoughRegisteringCreatesTheFile(@TempDir Path dir) {
        final McMMOSettingsSpec settings = new McMMOSettingsSpec(McMMOSettings.all());
        final CreatingLoader loader = new CreatingLoader(dir);

        settings.register(loader);

        assertEquals(List.of(McMMOSettingsSpec.FILE_NAME), loader.registered);
        assertTrue(Files.exists(dir.resolve(McMMOSettingsSpec.FILE_NAME)), "the fake loader must create the file");
        assertTrue(settings.isFresh(), "fresh was read after the loader created the file: the seed would never run");
    }

    /**
     * Forge's mitigation (ForgeLoaderServices): the file is made correct BEFORE the loader opens it, so the loader has
     * nothing to correct and never re-saves it at load, which is the save that races itself on Windows (M25 C4).
     */
    @Test
    void writeCorrectedCreatesCompletesAndOtherwiseLeavesTheFileAlone(@TempDir Path dir) throws IOException {
        final McMMOSettingsSpec settings = new McMMOSettingsSpec(McMMOSettings.all());
        final Path file = dir.resolve(McMMOSettingsSpec.FILE_NAME);

        settings.markFresh(!Files.exists(file));
        assertTrue(McMMOSettingsSpec.writeCorrected(settings.spec(), file), "a missing file must be written");
        assertTrue(settings.isFresh(), "writing the file must not make a new install look like an existing one");
        // Read RAW: SettingsFixture.loaded corrects and saves the file itself, which would hide a writer that wrote
        // nothing (the mutation that first survived this test, M25 C4).
        assertTrue(settings.spec().isCorrect(raw(file)), "the written file is not correct for the spec");
        final String correct = SettingsFixture.sha256(file);

        assertFalse(McMMOSettingsSpec.writeCorrected(settings.spec(), file), "a correct file was written again");
        assertEquals(correct, SettingsFixture.sha256(file), "a correct file's bytes changed");

        Files.writeString(file, "[general]\n\tgeneral_save_interval = 30\n");
        assertTrue(McMMOSettingsSpec.writeCorrected(settings.spec(), file), "an incomplete file must be completed");
        final CommentedFileConfig completed = raw(file);
        assertTrue(settings.spec().isCorrect(completed), "the completed file is not correct for the spec");
        assertEquals(30, completed.<Integer>get("general.general_save_interval"),
                "completing the file threw away a valid value the player set");
        assertFalse(McMMOSettingsSpec.writeCorrected(settings.spec(), file), "the completed file is correct");
    }

    /** A valid key BEFORE the error: ruling 13 says even that value is not carried over, the file gets the defaults. */
    private static final String MALFORMED = "[general]\n\tgeneral_save_interval = 7\n\tgeneral_ = = 30\n";

    /**
     * A settings.toml the player broke by hand: Forge refuses to start on it, so writeCorrected recovers it the way the
     * other three loaders do, backing it up first (TODO.md 85.R-am ruling 12). An older backup is never replaced.
     */
    @Test
    void writeCorrectedBacksUpAMalformedFileThenWritesTheDefaults(@TempDir Path dir) throws IOException {
        final McMMOSettingsSpec settings = new McMMOSettingsSpec(McMMOSettings.all());
        final Path file = dir.resolve(McMMOSettingsSpec.FILE_NAME);
        Files.createDirectories(file.getParent());
        final Path older = file.resolveSibling("settings-1.toml.bak");
        Files.writeString(older, "an older backup\n");
        Files.writeString(file, MALFORMED);

        assertTrue(McMMOSettingsSpec.writeCorrected(settings.spec(), file), "a malformed file must be rewritten");
        assertEquals(MALFORMED, Files.readString(file.resolveSibling("settings-2.toml.bak")),
                "the player's file is not in the next free backup");
        assertEquals("an older backup\n", Files.readString(older), "an existing backup was replaced");
        assertTrue(settings.spec().isCorrect(raw(file)), "the rewritten file is not correct for the spec");

        final Path fresh = dir.resolve("fresh").resolve(McMMOSettingsSpec.FILE_NAME);
        assertTrue(McMMOSettingsSpec.writeCorrected(settings.spec(), fresh));
        final int byDefault = raw(fresh).<Integer>get("general.general_save_interval");
        assertNotEquals(7, byDefault, "pick a planted value that is not the default");
        assertEquals(byDefault, raw(file).<Integer>get("general.general_save_interval"),
                "a value from the half-parsed file survived the rewrite instead of the default (ruling 13)");
    }

    /** Fail closed: a backup that cannot be made, or does not match, means the player's file is not touched. */
    @Test
    void aMalformedFileThatCannotBeBackedUpIsNotOverwritten(@TempDir Path dir) throws IOException {
        final McMMOSettingsSpec settings = new McMMOSettingsSpec(McMMOSettings.all());
        final Path file = dir.resolve(McMMOSettingsSpec.FILE_NAME);
        Files.createDirectories(file.getParent());
        Files.writeString(file, MALFORMED);

        assertFalse(McMMOSettingsSpec.writeCorrected(settings.spec(), file, (from, to) -> {
            throw new IOException("disk full (planted)");
        }), "a file with no backup was reported written");
        assertEquals(MALFORMED, Files.readString(file), "the player's file was overwritten with no backup");

        assertFalse(McMMOSettingsSpec.writeCorrected(settings.spec(), file,
                (from, to) -> Files.writeString(to, "truncated")), "a file with a wrong backup was reported written");
        assertEquals(MALFORMED, Files.readString(file), "the player's file was overwritten over a wrong backup");
    }

    private static CommentedFileConfig raw(Path file) {
        try (CommentedFileConfig config = CommentedFileConfig.builder(file).sync().build()) {
            config.load();
            return config;
        }
    }

    @Test
    void anExistingFileIsNotFresh(@TempDir Path dir) throws IOException {
        Files.createDirectories(dir.resolve(McMMOSettingsSpec.FILE_NAME).getParent());
        Files.writeString(dir.resolve(McMMOSettingsSpec.FILE_NAME), "[general]\n");
        final McMMOSettingsSpec settings = new McMMOSettingsSpec(McMMOSettings.all());

        settings.register(new CreatingLoader(dir));

        assertFalse(settings.isFresh(), "an existing settings.toml would be re-seeded over the player's edits");
    }
}
