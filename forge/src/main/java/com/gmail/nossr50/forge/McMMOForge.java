package com.gmail.nossr50.forge;

import com.gmail.nossr50.forge.client.McMMOForgeClient;
import com.gmail.nossr50.loader.Loader;
import com.gmail.nossr50.mc.McMMOMod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * mcMMO's Forge entrypoint: install the Forge implementations of the loader seam, then start mcMMO. Forge's
 * {@code @Mod} has no {@code dist}, so the client half is started from here, on a physical client only.
 */
@Mod(McMMOMod.MOD_ID)
public final class McMMOForge {

    public McMMOForge(FMLJavaModLoadingContext context) {
        Loader.install(ForgeLoaderServices.INSTANCE, ForgeEntityData.INSTANCE);
        McMMOMod.init(new ForgeLoaderEvents());
        if (FMLEnvironment.dist == Dist.CLIENT) {
            McMMOForgeClient.init(context);
        }
    }
}
