package com.gmail.nossr50.fabric.probe;

import com.gmail.nossr50.clientsmoke.ClientSmoke;
import com.gmail.nossr50.clientsmoke.SettingsScreenWalk;
import com.gmail.nossr50.mc.McMMOMod;
//? if >=26.4 {
/*import fuzs.forgeconfigapiport.fabric.api.v6.client.ConfigScreenFactoryRegistry;
*///?} else {
import fuzs.forgeconfigapiport.fabric.api.v5.client.ConfigScreenFactoryRegistry;
//?}
import fuzs.forgeconfigapiport.fabric.impl.client.core.ConfigScreenFactoryRegistryImpl;
import java.util.Map;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
// FCAP 26.4 moved its ConfigurationScreen port into its own package (javap of FCAP 26.4.4, TODO.md §103).
//? if >=26.4 {
/*import fuzs.forgeconfigapiport.fabric.neoforge.client.gui.ConfigurationScreen;
*///?} else {
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
//?}
import org.jetbrains.annotations.Nullable;

/**
 * Gate 14's look at mcMMO's settings screen on Fabric and Quilt (TODO.md 85.R-am, rulings 15 + 19): the screen mcMMO
 * REGISTERED with Forge Config API Port opens, and its section list holds one button per catalogue category.
 *
 * <p>FCAP's public registry is write-only, so the factory is read from its impl's
 * {@code getConfigScreenFactories}, the same map FCAP's own Mod Menu entrypoint hands Mod Menu (javap: identical on
 * 26.1.5, 26.2.1 and 26.3.1). A registry that is not that impl, or has no {@code mcmmo} entry, is a FAIL, never a skip.
 * 🔑 With exactly one config file, FCAP's port presses that file's button itself while it is being built, as
 * NeoForge's own screen does ({@code addOptions}: {@code count == 1} → {@code autoClose}, javap of 26.1.5, 26.2.1 and
 * 26.3.1), so the client lands straight on the section list, and that is what this expects. The shown screen is read
 * from the client: Fabric's {@code AFTER_INIT} for a screen opened inside another's {@code init} reaches the smoke
 * before its parent's, and M25's version of this check, which trusted it, passed on a stale screen (TODO.md M26).
 * {@link SettingsScreenWalk} does the loader-free rest.
 */
final class McMMOFabricScreenCheck implements ClientSmoke.ScreenCheck {

    @Override
    public @Nullable String check(Minecraft minecraft, Screen title, Supplier<Screen> shown) {
        if (!(ConfigScreenFactoryRegistry.INSTANCE instanceof ConfigScreenFactoryRegistryImpl registry)) {
            return "FCAP's ConfigScreenFactoryRegistry.INSTANCE is a " + ConfigScreenFactoryRegistry.INSTANCE.getClass()
                    .getName() + ", not the ConfigScreenFactoryRegistryImpl this check reads";
        }
        final Map<String, UnaryOperator<Screen>> factories = registry.getConfigScreenFactories(factory -> factory);
        final UnaryOperator<Screen> factory = factories.get(McMMOMod.MOD_ID);
        if (factory == null) {
            return "mcMMO registered no screen with FCAP (registered: " + factories.keySet() + ")";
        }
        try {
            return walk(minecraft, factory, title);
        } finally {
            SettingsScreenWalk.open(minecraft, title);
        }
    }

    /** The same registered factory {@link #check} walks, for the screenshots (TODO.md §92 M2). */
    @Override
    public @Nullable Screen settingsScreen(Minecraft minecraft, Screen parent) {
        if (!(ConfigScreenFactoryRegistry.INSTANCE instanceof ConfigScreenFactoryRegistryImpl registry)) {
            return null;
        }
        final UnaryOperator<Screen> factory = registry.getConfigScreenFactories(f -> f).get(McMMOMod.MOD_ID);
        return factory == null ? null : factory.apply(parent);
    }

    private static @Nullable String walk(Minecraft minecraft, UnaryOperator<Screen> factory, Screen title) {
        final Screen top = factory.apply(title);
        if (!(top instanceof ConfigurationScreen)) {
            return "mcMMO's factory built a " + top.getClass().getName() + ", not FCAP's ConfigurationScreen";
        }
        SettingsScreenWalk.open(minecraft, top);
        final Screen section = SettingsScreenWalk.current(minecraft);
        if (!(section instanceof ConfigurationScreen.ConfigurationSectionScreen)) {
            return "the ConfigurationScreen did not open the section list itself (one config file auto-opens); the "
                    + "client shows " + (section == null ? "no screen" : section.getClass().getName() + " "
                    + SettingsScreenWalk.labels(SettingsScreenWalk.widgets(section)));
        }
        return SettingsScreenWalk.sectionListProblems(section);
    }
}
