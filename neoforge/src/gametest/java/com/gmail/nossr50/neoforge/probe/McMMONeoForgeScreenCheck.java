package com.gmail.nossr50.neoforge.probe;

import com.gmail.nossr50.clientsmoke.ClientSmoke;
import com.gmail.nossr50.clientsmoke.SettingsScreenWalk;
import com.gmail.nossr50.mc.McMMOMod;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import org.jetbrains.annotations.Nullable;

/**
 * Gate 14's look at mcMMO's settings screen on NeoForge (TODO.md 85.R-am.2): the factory mcMMO REGISTERED is the one
 * NeoForge's Mods list asks for ({@link IConfigScreenFactory#getForMod}), it builds NeoForge's own
 * {@link ConfigurationScreen}, and its section list holds one button per catalogue category. No factory is a FAIL,
 * never a skip.
 *
 * <p>🔑 With exactly one config file, NeoForge's screen presses that file's button itself while it is being built
 * ({@code addOptions}: {@code count == 1} → {@code autoClose}, read in the 26.1.2.124 and 26.3.0.99 sources), so the
 * client lands straight on the section list. That is what this expects: a screen that stays on the file list means
 * a second config was registered, and FAILS. The shown screen is read from the client, not from the screen events,
 * which reach the smoke out of order for a screen opened inside another's {@code init}.
 */
final class McMMONeoForgeScreenCheck implements ClientSmoke.ScreenCheck {

    @Override
    public @Nullable String check(Minecraft minecraft, Screen title, Supplier<Screen> shown) {
        final Optional<? extends ModContainer> container = ModList.get().getModContainerById(McMMOMod.MOD_ID);
        if (container.isEmpty()) {
            return "NeoForge's mod list has no " + McMMOMod.MOD_ID;
        }
        final Optional<IConfigScreenFactory> factory = IConfigScreenFactory.getForMod(container.get().getModInfo());
        if (factory.isEmpty()) {
            return "mcMMO registered no IConfigScreenFactory: the Mods list has no Config button for it";
        }
        try {
            return walk(minecraft, title, factory.get().createScreen(container.get(), title));
        } finally {
            SettingsScreenWalk.open(minecraft, title);
        }
    }

    /** The same registered factory {@link #check} walks, for the screenshots (TODO.md §92 M2). */
    @Override
    public @Nullable Screen settingsScreen(Minecraft minecraft, Screen parent) {
        final Optional<? extends ModContainer> container = ModList.get().getModContainerById(McMMOMod.MOD_ID);
        return container.flatMap(mod -> IConfigScreenFactory.getForMod(mod.getModInfo()))
                .map(factory -> factory.createScreen(container.get(), parent)).orElse(null);
    }

    private static @Nullable String walk(Minecraft minecraft, Screen title, Screen top) {
        if (!(top instanceof ConfigurationScreen)) {
            return "mcMMO's factory built a " + top.getClass().getName() + ", not NeoForge's ConfigurationScreen";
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
