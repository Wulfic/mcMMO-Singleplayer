package com.gmail.nossr50.neoforge;

import com.gmail.nossr50.loader.Loader;
import com.gmail.nossr50.mc.McMMOMod;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/** mcMMO's NeoForge entrypoint: install the NeoForge implementations of the loader seam, then start mcMMO. */
@Mod(McMMOMod.MOD_ID)
public final class McMMONeoForge {

    public McMMONeoForge(IEventBus modBus, ModContainer container) {
        // FIRST, before any server can start, for the reason McMMOFabric registers its attachments first:
        // an attachment type that is not registered when an entity is read loses that entity's marker.
        McMMONeoForgeAttachments.register(modBus);
        Loader.install(new NeoForgeLoaderServices(container), McMMONeoForgeAttachments.INSTANCE);
        McMMOMod.init(new NeoForgeLoaderEvents());
        // NeoForge discards the damage seam's return value; this applies mcMMO's change (TODO.md §87.C3).
        NeoForgeAppliedDamage.register();
    }
}
