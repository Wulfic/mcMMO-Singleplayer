package com.gmail.nossr50.fabric;

import com.gmail.nossr50.loader.Loader;
import com.gmail.nossr50.mc.McMMOMod;
import net.fabricmc.api.ModInitializer;

/** mcMMO's Fabric entrypoint: install the Fabric implementations of the loader seam, then start mcMMO. */
public final class McMMOFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        // FIRST, and before any server can start: persistent data attachments are resolved by
        // identifier as an entity is read from disk, and an unregistered identifier is dropped with
        // a warning rather than kept. Registering these late — lazily on first use, say — would
        // silently discard mcMMO state written into last session's world. See McMMOAttachments.
        McMMOAttachments.register();
        Loader.install(FabricLoaderServices.INSTANCE, McMMOAttachments.INSTANCE);
        McMMOMod.init(new FabricLoaderEvents());
    }
}
