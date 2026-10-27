package com.gmail.nossr50.loader;

import java.nio.file.Path;

/** What mcMMO asks of the mod loader it runs on, other than events and entity data. */
public interface LoaderServices {

    /** The loader's name as the boot line prints it: Fabric, Quilt, NeoForge or Forge. */
    String name();

    /**
     * The game's shared config directory. mcMMO's own files live in its {@code mcmmo} subdirectory,
     * beside every other mod's config and outside any world save.
     */
    Path configDir();
}
