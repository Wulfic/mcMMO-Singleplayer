package com.gmail.nossr50.config.settings;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.electronwill.nightconfig.core.io.WritingMode;
import com.gmail.nossr50.mc.client.settings.McMMOSettings;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import net.neoforged.fml.config.IConfigSpec;

/**
 * Loads a {@link McMMOSettingsSpec} from a TOML file the way a loader does (correct, then accept), with no loader on
 * the classpath. Measured in TODO.md 85.R-am M25 C3: {@code ModConfigSpec} needs no FCAP or NeoForge service for this.
 */
public final class SettingsFixture {

    private SettingsFixture() {
    }

    /** A new spec over the real catalogue, loaded from {@code toml} (created with defaults if absent). */
    public static McMMOSettingsSpec loaded(Path toml) {
        final McMMOSettingsSpec settings = new McMMOSettingsSpec(McMMOSettings.all());
        load(settings, toml);
        return settings;
    }

    public static void load(McMMOSettingsSpec settings, Path toml) {
        try {
            Files.createDirectories(toml.getParent());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        final CommentedFileConfig file = CommentedFileConfig.builder(toml).sync().writingMode(WritingMode.REPLACE).build();
        file.load();
        if (!settings.spec().isCorrect(file)) {
            settings.spec().correct(file);
            file.save();
        }
        settings.spec().acceptConfig(new IConfigSpec.ILoadedConfig() {
            @Override
            public CommentedConfig config() {
                return file;
            }

            @Override
            public void save() {
                file.save();
            }
        });
    }

    public static String sha256(Path file) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
