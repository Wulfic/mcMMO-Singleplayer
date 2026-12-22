package com.gmail.nossr50.fabric.client;

import com.gmail.nossr50.mc.McMMOMod;
//? if >=26.4 {
/*import fuzs.forgeconfigapiport.fabric.api.v6.client.ConfigScreenFactoryRegistry;
import fuzs.forgeconfigapiport.fabric.neoforge.client.gui.ConfigurationScreen;
*///?} else {
import fuzs.forgeconfigapiport.fabric.api.v5.client.ConfigScreenFactoryRegistry;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
//?}
import net.fabricmc.api.ClientModInitializer;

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
        // FCAP 26.4 (api.v6) hands the factory the ModContainer, and its ConfigurationScreen takes one (javap).
        //? if >=26.4 {
        /*ConfigScreenFactoryRegistry.INSTANCE.register(McMMOMod.MOD_ID,
                (container, parent) -> new ConfigurationScreen(container, parent));
        *///?} else {
        ConfigScreenFactoryRegistry.INSTANCE.register(McMMOMod.MOD_ID,
                (modId, parent) -> new ConfigurationScreen(modId, parent));
        //?}
    }
}
