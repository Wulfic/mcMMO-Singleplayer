package com.gmail.nossr50.clientsmoke;

import com.gmail.nossr50.config.settings.McMMOSettingsSpec;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.mc.client.settings.McMMOSettings;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * The loader-free half of each loader's {@link ClientSmoke.ScreenCheck} on mcMMO's settings screen (TODO.md 85.R-am,
 * rulings 15 + 19; shared since M26): open a screen the way the screen's own buttons do, walk its widgets, press a
 * button in code the way a click reaches it, and check the section list. Finding the screen, and which class it must
 * be, is each loader's: NeoForge's {@code ConfigurationScreen} is native there and Forge Config API Port's port on
 * Fabric, and this source set names no loader.
 */
public final class SettingsScreenWalk {

    /** NeoForge's label for a section button: {@code Component.translatable(SECTION, <section's own label>)}. */
    private static final String SECTION_KEY = "neoforge.configuration.uitext.section";

    /** A press with no key or button held. A button's press ignores the input; it only has to be one. */
    private static final InputWithModifiers NO_INPUT = new InputWithModifiers() {
        @Override
        public int input() {
            return 0;
        }

        @Override
        public int modifiers() {
            return 0;
        }
    };

    private SettingsScreenWalk() {
    }

    /**
     * Null when the section list holds each catalogue category's label exactly once and every section key is
     * translated, else what is wrong with it. Logs the list either way.
     */
    public static @Nullable String sectionListProblems(Screen section) {
        final List<String> onScreen = labels(widgets(section));
        final List<String> problems = new ArrayList<>();
        for (String category : McMMOSettings.categories()) {
            final String key = McMMOSettingsSpec.TRANSLATION_PREFIX + McMMOSettings.sectionId(category);
            if (I18n.get(key).equals(key)) {
                problems.add(key + " has no translation");
            }
            final String label = Component.translatable(SECTION_KEY, Component.translatable(key)).getString();
            final long count = onScreen.stream().filter(label::equals).count();
            if (count != 1) {
                problems.add("'" + label + "' is on the section list " + count + " time(s)");
            }
        }
        McMMOMod.LOGGER.info("mcMMO client smoke: mcMMO's settings screen opened; its section list: {}", onScreen);
        return problems.isEmpty() ? null : String.join("; ", problems) + " (the list: " + onScreen + ")";
    }

    /** The way the screen's own buttons open a screen on this Minecraft (javap of FCAP's pins and NeoForge's sources). */
    public static void open(Minecraft minecraft, Screen screen) {
        //? if >=26.2 {
        minecraft.gui.setScreen(screen);
        //?} else {
        /*minecraft.setScreen(screen);
        *///?}
    }

    /**
     * The screen the client shows now, read from the client itself (javap, 26.1.2 vs 26.2 / 26.3). A screen opened from
     * inside another's {@code init} reaches a loader's screen events in the wrong order, so they cannot answer this.
     */
    public static @Nullable Screen current(Minecraft minecraft) {
        //? if >=26.2 {
        return minecraft.gui.screen();
        //?} else {
        /*return minecraft.screen;
        *///?}
    }

    public static void press(AbstractButton button) {
        button.onPress(NO_INPUT);
    }

    /** Every widget on the screen, nested lists' entries included. */
    public static List<AbstractWidget> widgets(Screen screen) {
        final List<AbstractWidget> out = new ArrayList<>();
        screen.children().forEach(child -> collect(child, out));
        return out;
    }

    public static List<String> labels(List<? extends AbstractWidget> widgets) {
        final List<String> out = new ArrayList<>();
        widgets.forEach(widget -> out.add(widget.getMessage().getString()));
        return out;
    }

    private static void collect(GuiEventListener listener, List<AbstractWidget> out) {
        if (listener instanceof AbstractWidget widget) {
            out.add(widget);
        }
        if (listener instanceof ContainerEventHandler container) {
            container.children().forEach(child -> collect(child, out));
        }
    }
}
