package com.gmail.nossr50.fabric.probe;

import com.gmail.nossr50.clientsmoke.ClientSmoke;
import com.gmail.nossr50.config.settings.McMMOSettingsSpec;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.mc.client.settings.McMMOSettings;
import fuzs.forgeconfigapiport.fabric.api.v5.client.ConfigScreenFactoryRegistry;
import fuzs.forgeconfigapiport.fabric.impl.client.core.ConfigScreenFactoryRegistryImpl;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import org.jetbrains.annotations.Nullable;

/**
 * Gate 14's look at mcMMO's settings screen on Fabric and Quilt (TODO.md 85.R-am, rulings 15 + 19): the screen mcMMO
 * REGISTERED with Forge Config API Port opens, and its section list holds one button per catalogue category.
 *
 * <p>FCAP's public registry is write-only, so the factory is read from its impl's
 * {@code getConfigScreenFactories}, the same map FCAP's own Mod Menu entrypoint hands Mod Menu (javap: identical on
 * 26.1.5, 26.2.1 and 26.3.1). A registry that is not that impl, or has no {@code mcmmo} entry, is a FAIL, never a skip.
 * The screens are walked through their own buttons, pressed in code, the way a click reaches them.
 */
final class McMMOFabricScreenCheck implements ClientSmoke.ScreenCheck {

    /** FCAP's label for a section button: {@code Component.translatable(SECTION, <section's own label>)}. */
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
            return walk(minecraft, title, shown, factory);
        } finally {
            open(minecraft, title);
        }
    }

    private static @Nullable String walk(Minecraft minecraft, Screen title, Supplier<Screen> shown,
            UnaryOperator<Screen> factory) {
        final Screen top = factory.apply(title);
        if (!(top instanceof ConfigurationScreen)) {
            return "mcMMO's factory built a " + top.getClass().getName() + ", not FCAP's ConfigurationScreen";
        }
        open(minecraft, top);
        if (shown.get() != top) {
            return "the ConfigurationScreen was set but never shown";
        }
        final String done = CommonComponents.GUI_DONE.getString();
        final List<AbstractButton> files = new ArrayList<>();
        for (AbstractWidget widget : widgets(top)) {
            if (widget instanceof AbstractButton button && !button.getMessage().getString().equals(done)) {
                files.add(button);
            }
        }
        if (files.size() != 1) {
            return "the ConfigurationScreen lists " + files.size() + " config buttons, want 1 (settings.toml): "
                    + labels(files);
        }
        files.get(0).onPress(NO_INPUT);
        final Screen section = shown.get();
        if (!(section instanceof ConfigurationScreen.ConfigurationSectionScreen)) {
            return "pressing '" + files.get(0).getMessage().getString() + "' opened "
                    + (section == null ? "no screen" : section.getClass().getName()) + ", not the section list";
        }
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
        McMMOMod.LOGGER.info("mcMMO client smoke: mcMMO's FCAP screen opened; its section list: {}", onScreen);
        return problems.isEmpty() ? null : String.join("; ", problems) + " (the list: " + onScreen + ")";
    }

    /** The way FCAP's own buttons open a screen on this Minecraft (javap of each pin: 26.1.5 vs 26.2.1 / 26.3.1). */
    private static void open(Minecraft minecraft, Screen screen) {
        //? if >=26.2 {
        minecraft.gui.setScreen(screen);
        //?} else {
        /*minecraft.setScreen(screen);
        *///?}
    }

    /** Every widget on the screen, nested lists' entries included. */
    private static List<AbstractWidget> widgets(Screen screen) {
        final List<AbstractWidget> out = new ArrayList<>();
        screen.children().forEach(child -> collect(child, out));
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

    private static List<String> labels(List<? extends AbstractWidget> widgets) {
        final List<String> out = new ArrayList<>();
        widgets.forEach(widget -> out.add(widget.getMessage().getString()));
        return out;
    }
}
