package com.gmail.nossr50.forge;

import com.gmail.nossr50.loader.LoaderServices;
import java.nio.file.Path;
import net.minecraftforge.fml.loading.FMLPaths;

/** {@link LoaderServices} on Forge's FML. */
final class ForgeLoaderServices implements LoaderServices {

    static final ForgeLoaderServices INSTANCE = new ForgeLoaderServices();

    private ForgeLoaderServices() {
    }

    @Override
    public String name() {
        return "Forge";
    }

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }
}
