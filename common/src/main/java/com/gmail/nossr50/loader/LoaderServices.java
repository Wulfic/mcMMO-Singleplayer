package com.gmail.nossr50.loader;

import java.nio.file.Path;
import net.neoforged.neoforge.common.ModConfigSpec;

/** What mcMMO asks of the mod loader it runs on, other than events and entity data. */
public interface LoaderServices {

    /** The loader's name as the boot line prints it: Fabric, Quilt, NeoForge or Forge. */
    String name();

    /**
     * The game's shared config directory. mcMMO's own files live in its {@code mcmmo} subdirectory,
     * beside every other mod's config and outside any world save.
     */
    Path configDir();

    /**
     * Register {@code spec} as mcMMO's COMMON config, {@code fileName} relative to {@link #configDir()} (TODO.md
     * 85.R-am). The loader then owns the file: it creates it with the spec's defaults, loads it, and saves it. NeoForge
     * does this natively; Fabric, Quilt and Forge through Forge Config API Port, which mcMMO declares as required.
     */
    void registerCommonConfig(ModConfigSpec spec, String fileName);
}
