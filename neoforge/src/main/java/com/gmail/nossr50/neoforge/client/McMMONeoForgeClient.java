package com.gmail.nossr50.neoforge.client;

import com.gmail.nossr50.mc.McMMOMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * Client-only entry point for mcMMO on NeoForge, the counterpart of Fabric's {@code McMMOClient}.
 *
 * <p>Registers mcMMO's settings screen: NeoForge's own {@code ConfigurationScreen} over {@code settings.toml}
 * (TODO.md 85.R-am.2), the screen the Mods list's Config button opens.
 */
@Mod(value = McMMOMod.MOD_ID, dist = Dist.CLIENT)
public final class McMMONeoForgeClient {

    public McMMONeoForgeClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (IConfigScreenFactory) (mod, parent) -> new ConfigurationScreen(mod, parent));
    }
}
