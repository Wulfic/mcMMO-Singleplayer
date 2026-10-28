package com.gmail.nossr50.neoforge.client;

import com.gmail.nossr50.mc.McMMOMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

/**
 * Client-only entry point for mcMMO on NeoForge, the counterpart of Fabric's {@code McMMOClient}: a stub, so the
 * client side is wired from the start. The settings screen (R-am.2) is a later milestone (TODO.md 85.G ruling 3).
 */
@Mod(value = McMMOMod.MOD_ID, dist = Dist.CLIENT)
public final class McMMONeoForgeClient {

    public McMMONeoForgeClient() {
        McMMOMod.LOGGER.info("mcMMO (NeoForge) client scaffold online.");
    }
}
