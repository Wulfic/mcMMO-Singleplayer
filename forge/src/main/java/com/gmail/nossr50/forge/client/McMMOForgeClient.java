package com.gmail.nossr50.forge.client;

import com.gmail.nossr50.mc.McMMOMod;

/**
 * Client-only half of mcMMO on Forge, the counterpart of Fabric's {@code McMMOClient} and NeoForge's
 * {@code McMMONeoForgeClient}: a stub, so the client side is wired from the start. The settings screen (R-am.2) comes
 * after 85.H (TODO.md 85.H ruling 2). {@code McMMOForge} calls it on a physical client only.
 */
public final class McMMOForgeClient {

    private McMMOForgeClient() {
    }

    public static void init() {
        McMMOMod.LOGGER.info("mcMMO (Forge) client scaffold online.");
    }
}
