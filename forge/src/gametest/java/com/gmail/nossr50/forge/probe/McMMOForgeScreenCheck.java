package com.gmail.nossr50.forge.probe;

import com.gmail.nossr50.clientsmoke.ClientSmoke;
import com.gmail.nossr50.clientsmoke.SettingsScreenWalk;
import com.gmail.nossr50.clientsmoke.probe.ProbeRun;
import com.gmail.nossr50.config.settings.McMMOSettingsSpec;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.mc.client.settings.ConfigSetting;
import com.gmail.nossr50.mc.client.settings.McMMOSettings;
import com.gmail.nossr50.mc.client.settings.McMMOSettingsScreen;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.CommonComponents;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;

/**
 * Gate 14's look at mcMMO's own settings screen on Forge (TODO.md 85.R-am.3): the factory mcMMO REGISTERED is the one
 * Forge's Mods list asks for ({@link ConfigScreenHandler#getScreenFactoryFor}), and it builds a
 * {@link McMMOSettingsScreen} that lists every catalogue category once. Every category opens onto a screen holding a
 * control for each of its settings, and Cancel goes back to the list. No factory is a FAIL, never a skip.
 *
 * <p>Then the one edit a player makes, through the screen's own buttons (ruling 4): Mining's switch flipped and
 * cancelled leaves {@code settings.toml}'s bytes alone; flipped and Done writes {@code mining_enabled = false}; flipped
 * back and Done writes {@code true}. Whatever the outcome, the switch ends on, as it started (ClientSmoke checks that
 * before this runs), so world 1 sees Mining on.
 *
 * <p>The shown screen is read from the client ({@link SettingsScreenWalk#current}), not from the screen events.
 */
final class McMMOForgeScreenCheck implements ClientSmoke.ScreenCheck {

    private static final String SWITCH = "mining_enabled";

    @Override
    public @Nullable String check(Minecraft minecraft, Screen title, Supplier<Screen> shown) {
        final Optional<? extends ModContainer> container = ModList.getModContainerById(McMMOMod.MOD_ID);
        if (container.isEmpty()) {
            return "Forge's mod list has no " + McMMOMod.MOD_ID;
        }
        final Optional<BiFunction<Minecraft, Screen, Screen>> factory =
                ConfigScreenHandler.getScreenFactoryFor(container.get().getModInfo());
        if (factory.isEmpty()) {
            return "mcMMO registered no ConfigScreenFactory: the Mods list has no Config button for it";
        }
        final McMMOSettingsSpec settings = McMMOSettingsSpec.get();
        final ConfigSetting mining = settings.catalogue().stream().filter(row -> row.id().equals(SWITCH)).findFirst()
                .orElse(null);
        if (mining == null) {
            return "the settings catalogue has no " + SWITCH + " row";
        }
        final Path toml = minecraft.gameDirectory.toPath().resolve("config").resolve(McMMOSettingsSpec.FILE_NAME);
        try {
            return walk(minecraft, factory.get().apply(minecraft, title), settings, mining, toml);
        } finally {
            if (!Boolean.TRUE.equals(settings.value(mining))) {
                settings.set(mining, true);
                settings.spec().save();
                ProbeRun.LOGGER.warn("mcMMO client smoke: the screen check stopped with {} off; switched back on in {}",
                        SWITCH, toml);
            }
            SettingsScreenWalk.open(minecraft, title);
        }
    }

    /** The same registered factory {@link #check} walks, for the screenshots (TODO.md §92 M2). */
    @Override
    public @Nullable Screen settingsScreen(Minecraft minecraft, Screen parent) {
        return ModList.getModContainerById(McMMOMod.MOD_ID)
                .flatMap(mod -> ConfigScreenHandler.getScreenFactoryFor(mod.getModInfo()))
                .map(factory -> factory.apply(minecraft, parent)).orElse(null);
    }

    private static @Nullable String walk(Minecraft minecraft, Screen top, McMMOSettingsSpec settings,
            ConfigSetting mining, Path toml) {
        if (!(top instanceof McMMOSettingsScreen list)) {
            return "mcMMO's factory built a " + top.getClass().getName() + ", not McMMOSettingsScreen";
        }
        SettingsScreenWalk.open(minecraft, list);
        if (SettingsScreenWalk.current(minecraft) != list) {
            return "the settings screen was opened, but the client shows " + describe(minecraft);
        }
        McMMOMod.LOGGER.info("mcMMO client smoke: mcMMO's settings screen opened; its list: {}",
                SettingsScreenWalk.labels(SettingsScreenWalk.widgets(list)));
        final List<String> problems = new ArrayList<>();
        for (String category : McMMOSettings.categories()) {
            final String problem = category.equals(mining.category())
                    ? flipMining(minecraft, list, category, settings, mining, toml)
                    : openAndCancel(minecraft, list, category);
            if (problem != null) {
                problems.add(category + ": " + problem);
            }
        }
        return problems.isEmpty() ? null : String.join("; ", problems);
    }

    /** Open {@code category} from the list: null = it did not open, and {@code why} says so. */
    private static McMMOSettingsScreen.@Nullable Category open(Minecraft minecraft, McMMOSettingsScreen list,
            String category, StringBuilder why) {
        if (SettingsScreenWalk.current(minecraft) != list) {
            why.append("the list is not shown before opening it; the client shows ").append(describe(minecraft));
            return null;
        }
        final String label = I18n.get(McMMOSettingsSpec.TRANSLATION_PREFIX + McMMOSettings.sectionId(category));
        final List<AbstractButton> buttons = buttons(list, label);
        if (buttons.size() != 1) {
            why.append("'").append(label).append("' is on the list ").append(buttons.size()).append(" time(s)");
            return null;
        }
        SettingsScreenWalk.press(buttons.get(0));
        if (!(SettingsScreenWalk.current(minecraft) instanceof McMMOSettingsScreen.Category screen)) {
            why.append("its button opened ").append(describe(minecraft));
            return null;
        }
        final List<AbstractWidget> onScreen = SettingsScreenWalk.widgets(screen);
        final List<String> missing = new ArrayList<>();
        for (ConfigSetting row : McMMOSettings.byCategory(category)) {
            final AbstractWidget control = screen.control(row);
            if (control == null || !onScreen.contains(control)) {
                missing.add(row.id());
            }
        }
        if (!screen.rows().equals(McMMOSettings.byCategory(category)) || !missing.isEmpty()) {
            why.append("the screen holds ").append(screen.rows().size()).append(" of the catalogue's ")
                    .append(McMMOSettings.byCategory(category).size()).append(" settings, no control on screen for ")
                    .append(missing);
            return null;
        }
        return screen;
    }

    private static @Nullable String openAndCancel(Minecraft minecraft, McMMOSettingsScreen list, String category) {
        final StringBuilder why = new StringBuilder();
        final McMMOSettingsScreen.Category screen = open(minecraft, list, category, why);
        if (screen == null) {
            return why.toString();
        }
        return pressAndReturn(minecraft, screen, list, CommonComponents.GUI_CANCEL.getString());
    }

    /** Ruling 4: Cancel writes nothing, Done writes false, Done writes true again. */
    private static @Nullable String flipMining(Minecraft minecraft, McMMOSettingsScreen list, String category,
            McMMOSettingsSpec settings, ConfigSetting mining, Path toml) {
        final String before = sha256(toml);
        String problem = flip(minecraft, list, category, mining, true, CommonComponents.GUI_CANCEL.getString());
        if (problem != null) {
            return problem;
        }
        if (!before.equals(sha256(toml)) || !Boolean.TRUE.equals(settings.value(mining))) {
            return "Cancel after flipping " + SWITCH + " changed " + toml + " or the spec";
        }
        for (boolean from : new boolean[] {true, false}) {
            problem = flip(minecraft, list, category, mining, from, CommonComponents.GUI_DONE.getString());
            if (problem != null) {
                return problem;
            }
            final boolean to = !from;
            if (!Boolean.valueOf(to).equals(settings.value(mining))) {
                return "Done after flipping " + SWITCH + " to " + to + " left the spec at " + settings.value(mining);
            }
            final String text = read(toml);
            if (!text.matches("(?s).*\\b" + SWITCH + "\\s*=\\s*" + to + "\\b.*")) {
                return "Done after flipping " + SWITCH + " to " + to + ": " + toml + " does not say " + SWITCH + " = "
                        + to;
            }
        }
        McMMOMod.LOGGER.info("mcMMO client smoke: {} flipped through the settings screen: Cancel left {} as it was, "
                + "Done wrote false, Done wrote true", SWITCH, toml);
        return null;
    }

    /** Open {@code category}, flip Mining's switch (it must show {@code from}), then press {@code button}. */
    private static @Nullable String flip(Minecraft minecraft, McMMOSettingsScreen list, String category,
            ConfigSetting mining, boolean from, String button) {
        final StringBuilder why = new StringBuilder();
        final McMMOSettingsScreen.Category screen = open(minecraft, list, category, why);
        if (screen == null) {
            return why.toString();
        }
        if (!(screen.control(mining) instanceof CycleButton<?> toggle)) {
            return SWITCH + "'s control is " + screen.control(mining) + ", not a toggle";
        }
        if (!Boolean.valueOf(from).equals(toggle.getValue())) {
            return SWITCH + "'s toggle shows " + toggle.getValue() + " where the spec says " + from;
        }
        SettingsScreenWalk.press(toggle);
        if (!Boolean.valueOf(!from).equals(toggle.getValue())) {
            return "pressing " + SWITCH + "'s toggle left it on " + toggle.getValue();
        }
        return pressAndReturn(minecraft, screen, list, button);
    }

    private static @Nullable String pressAndReturn(Minecraft minecraft, Screen screen, McMMOSettingsScreen list,
            String label) {
        final List<AbstractButton> buttons = buttons(screen, label);
        if (buttons.size() != 1) {
            return "'" + label + "' is on the category screen " + buttons.size() + " time(s)";
        }
        SettingsScreenWalk.press(buttons.get(0));
        if (SettingsScreenWalk.current(minecraft) != list) {
            return "'" + label + "' did not go back to the list; the client shows " + describe(minecraft);
        }
        return null;
    }

    private static List<AbstractButton> buttons(Screen screen, String label) {
        final List<AbstractButton> out = new ArrayList<>();
        for (AbstractWidget widget : SettingsScreenWalk.widgets(screen)) {
            if (widget instanceof AbstractButton button && button.getMessage().getString().equals(label)) {
                out.add(button);
            }
        }
        return out;
    }

    private static String describe(Minecraft minecraft) {
        final Screen screen = SettingsScreenWalk.current(minecraft);
        return screen == null ? "no screen" : screen.getClass().getName() + " "
                + SettingsScreenWalk.labels(SettingsScreenWalk.widgets(screen));
    }

    private static String read(Path toml) {
        try {
            return Files.readString(toml, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("could not read " + toml + ": " + e, e);
        }
    }

    private static String sha256(Path toml) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(toml)));
        } catch (IOException e) {
            throw new AssertionError("could not read " + toml + ": " + e, e);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
