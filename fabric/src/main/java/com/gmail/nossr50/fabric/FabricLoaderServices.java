package com.gmail.nossr50.fabric;

import com.gmail.nossr50.loader.LoaderServices;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** {@link LoaderServices} on Fabric Loader. */
final class FabricLoaderServices implements LoaderServices {

    static final FabricLoaderServices INSTANCE = new FabricLoaderServices();

    private FabricLoaderServices() {
    }

    @Override
    public String name() {
        return "Fabric";
    }

    @Override
    public Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }
}
