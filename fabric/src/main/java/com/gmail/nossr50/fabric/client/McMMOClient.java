package com.gmail.nossr50.fabric.client;

import com.gmail.nossr50.config.settings.McMMOSettingsSpec;
import com.gmail.nossr50.loader.Loader;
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
        // The seed runs before the screen is built (M24 design point B): a player who opens it at the title menu, before
        // any world, sees their own YAML values on a new settings.toml, not the defaults.
        ConfigScreenFactoryRegistry.INSTANCE.register(McMMOMod.MOD_ID, (modId, parent) -> {
            McMMOSettingsSpec.get().ensureSeeded(Loader.services().configDir().resolve(McMMOMod.MOD_ID));
            return new ConfigurationScreen(modId, parent);
        });
    }
}
