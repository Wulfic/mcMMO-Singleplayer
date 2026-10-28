package com.gmail.nossr50.neoforge;

import com.gmail.nossr50.loader.LoaderServices;
import java.nio.file.Path;
import net.neoforged.fml.loading.FMLPaths;

/** {@link LoaderServices} on NeoForge's FML. */
final class NeoForgeLoaderServices implements LoaderServices {

    static final NeoForgeLoaderServices INSTANCE = new NeoForgeLoaderServices();

    private NeoForgeLoaderServices() {
    }

    @Override
    public String name() {
        return "NeoForge";
    }

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }
}
