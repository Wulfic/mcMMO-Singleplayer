package com.gmail.nossr50.fabric.client;

import com.gmail.nossr50.mc.McMMOMod;
import fuzs.forgeconfigapiport.fabric.api.v5.client.ConfigScreenFactoryRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;

/**
 * Client-only entry point for the mcMMO Fabric mod (Fabric and Quilt).
 *
 * <p>Registers mcMMO's settings screen: Forge Config API Port's port of NeoForge's {@code ConfigurationScreen} over
 * {@code settings.toml} (TODO.md 85.R-am). FCAP's own {@code modmenu} entrypoint hands every registered factory to
 * ModMenu, so this is also ModMenu's config button, and mcMMO needs no ModMenu code.
 */
public class McMMOClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ConfigScreenFactoryRegistry.INSTANCE.register(McMMOMod.MOD_ID,
                (modId, parent) -> new ConfigurationScreen(modId, parent));
    }
}
