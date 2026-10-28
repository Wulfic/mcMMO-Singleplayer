package com.gmail.nossr50.neoforge;

import com.gmail.nossr50.loader.Loader;
import com.gmail.nossr50.mc.McMMOMod;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/** mcMMO's NeoForge entrypoint: install the NeoForge implementations of the loader seam, then start mcMMO. */
@Mod(McMMOMod.MOD_ID)
public final class McMMONeoForge {

    public McMMONeoForge(IEventBus modBus) {
        // FIRST, before any server can start, for the reason McMMOFabric registers its attachments first:
        // an attachment type that is not registered when an entity is read loses that entity's marker.
        McMMONeoForgeAttachments.register(modBus);
        Loader.install(NeoForgeLoaderServices.INSTANCE, McMMONeoForgeAttachments.INSTANCE);
        McMMOMod.init(new NeoForgeLoaderEvents());
    }
}
