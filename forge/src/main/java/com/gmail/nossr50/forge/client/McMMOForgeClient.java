package com.gmail.nossr50.forge.client;

import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.mc.client.settings.McMMOSettingsScreen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Client-only half of mcMMO on Forge, the counterpart of Fabric's {@code McMMOClient} and NeoForge's
 * {@code McMMONeoForgeClient}. {@code McMMOForge} calls it on a physical client only.
 *
 * <p>Registers mcMMO's settings screen: its own {@link McMMOSettingsScreen} over {@code settings.toml}, because no
 * library lends Forge 26.x one (TODO.md 85.R-am.3). It is what Forge's Mods list opens on mcMMO's Config button.
 */
public final class McMMOForgeClient {

    private McMMOForgeClient() {
    }

    public static void init(FMLJavaModLoadingContext context) {
        context.getContainer().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> new McMMOSettingsScreen(parent)));
        McMMOMod.LOGGER.info("mcMMO (Forge) client: settings screen registered on the Mods list.");
    }
}
