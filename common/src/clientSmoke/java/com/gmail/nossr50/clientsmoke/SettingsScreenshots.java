package com.gmail.nossr50.clientsmoke;

import com.gmail.nossr50.config.settings.McMMOSettingsSpec;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.mc.client.settings.ConfigSetting;
import com.gmail.nossr50.mc.client.settings.McMMOSettings;
import com.gmail.nossr50.mc.client.settings.McMMOSettingsScreen;
import com.gmail.nossr50.mc.client.settings.SettingsDraft;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * mcMMO's settings screens, SEEN (TODO.md §92 M2): the loader screen checks walk them inside one call, so no frame was
 * ever drawn while one was up, and "nobody has seen it rendered" was literally true. This keeps each screen up across
 * rendered frames and saves a screenshot of it to {@code <game dir>/screenshots/}: the section list, the Skills
 * section and, on Forge (mcMMO's own screen), a number box holding an out-of-range value, where Done must be inactive
 * until the value is back in range. A person opens the PNGs; the checks here are what a picture cannot hold.
 *
 * <p>Client thread, one {@link #tick} per client tick. It ends on {@code title}, as a loader screen check must.
 */
final class SettingsScreenshots {

    /** Rendered frames a screen gets before its picture: its layout, fade-in and tooltips settle. */
    private static final int SETTLE_TICKS = 20;
    /** NeoForge's label for a section button (as {@link SettingsScreenWalk} reads it). */
    private static final String SECTION_KEY = "neoforge.configuration.uitext.section";
    static final String LIST_SHOT = "mcmmo-settings-list.png";
    static final String SKILLS_SHOT = "mcmmo-settings-skills.png";
    static final String INVALID_SHOT = "mcmmo-settings-invalid-number.png";

    private enum Stage { OPEN, LIST, SKILLS, INVALID, DONE }

    private final Screen title;
    private final Screen top;
    private Stage stage = Stage.OPEN;
    private int settle;
    private Screen list;
    private final List<String> taken = new ArrayList<>();
    private @Nullable String problem;

    SettingsScreenshots(Screen title, Screen top) {
        this.title = title;
        this.top = top;
    }

    boolean done() {
        return stage == Stage.DONE;
    }

    /** Null when every screen was shown, pictured and held; else what went wrong. Read once {@link #done}. */
    @Nullable String problem() {
        return problem;
    }

    List<String> taken() {
        return List.copyOf(taken);
    }

    void tick(Minecraft minecraft) {
        try {
            step(minecraft);
        } catch (RuntimeException | AssertionError e) {
            McMMOMod.LOGGER.error("mcMMO client smoke: the settings screenshots failed in {}", stage, e);
            end(minecraft, stage + ": " + e);
        }
    }

    private void step(Minecraft minecraft) {
        switch (stage) {
            case OPEN -> {
                SettingsScreenWalk.open(minecraft, top);
                list = SettingsScreenWalk.current(minecraft);
                if (list == null) {
                    end(minecraft, "the settings screen did not open");
                    return;
                }
                next(Stage.LIST);
            }
            case LIST -> {
                if (settled(minecraft, list)) {
                    shoot(minecraft, LIST_SHOT, list);
                    final AbstractButton skills = sectionButton(list, McMMOSettings.categories().stream()
                            .filter(category -> McMMOSettings.sectionId(category).equals("skills")).findFirst()
                            .orElseThrow(() -> new AssertionError("the catalogue has no Skills category")));
                    SettingsScreenWalk.press(skills);
                    final Screen shown = SettingsScreenWalk.current(minecraft);
                    if (shown == null || shown == list) {
                        end(minecraft, "the Skills button opened nothing");
                        return;
                    }
                    next(Stage.SKILLS);
                }
            }
            case SKILLS -> {
                final Screen skills = SettingsScreenWalk.current(minecraft);
                if (settled(minecraft, skills)) {
                    McMMOMod.LOGGER.info("mcMMO client smoke: the Skills section on screen: {}",
                            SettingsScreenWalk.labels(SettingsScreenWalk.widgets(skills)));
                    shoot(minecraft, SKILLS_SHOT, skills);
                    if (!(list instanceof McMMOSettingsScreen forgeList)) {
                        end(minecraft, null); // NeoForge's own screen: its number boxes are NeoForge's, not ours.
                        return;
                    }
                    SettingsScreenWalk.open(minecraft, forgeList);
                    SettingsScreenWalk.press(sectionButton(forgeList, numberRow().category()));
                    if (!(SettingsScreenWalk.current(minecraft) instanceof McMMOSettingsScreen.Category)) {
                        end(minecraft, "the " + numberRow().category() + " button did not open a category screen");
                        return;
                    }
                    final String held = makeInvalid(minecraft);
                    if (held != null) {
                        end(minecraft, held);
                        return;
                    }
                    next(Stage.INVALID);
                }
            }
            case INVALID -> {
                final Screen category = SettingsScreenWalk.current(minecraft);
                if (settled(minecraft, category)) {
                    shoot(minecraft, INVALID_SHOT, category);
                    end(minecraft, restoreValid(minecraft));
                }
            }
            case DONE -> {
            }
        }
    }

    /**
     * True once {@code screen} has been the client's screen, with no overlay over it, for {@link #SETTLE_TICKS} ticks
     * in a row. 🔴 The loading overlay outlives {@code isGameLoadFinished} while it fades: the first picture taken
     * without this wait was the Mojang logo, not the screen.
     */
    private boolean settled(Minecraft minecraft, @Nullable Screen screen) {
        if (screen == null || SettingsScreenWalk.current(minecraft) != screen) {
            throw new AssertionError("the client left the screen being pictured; it shows "
                    + SettingsScreenWalk.current(minecraft));
        }
        //? if >=26.2 {
        final boolean overlaid = minecraft.gui.overlay() != null;
        //?} else {
        /*final boolean overlaid = minecraft.getOverlay() != null;
        *///?}
        if (overlaid) {
            settle = 0;
            return false;
        }
        return ++settle >= SETTLE_TICKS;
    }

    private void shoot(Minecraft minecraft, String name, Screen screen) {
        //? if >=26.2 {
        final var target = minecraft.gameRenderer.mainRenderTarget();
        //?} else {
        /*final var target = minecraft.getMainRenderTarget();
        *///?}
        Screenshot.grab(minecraft.gameDirectory, name, target, 1, message -> McMMOMod.LOGGER.info(
                "mcMMO client smoke: screenshot of {} ({}): {}", screen.getClass().getSimpleName(),
                screen.getTitle().getString(), message.getString()));
        taken.add(name);
    }

    /** The first number setting in the catalogue: the one whose box is made invalid. */
    private static ConfigSetting numberRow() {
        return McMMOSettingsSpec.get().catalogue().stream()
                .filter(row -> row.kind() != ConfigSetting.Kind.BOOLEAN && row.min() != null)
                .findFirst().orElseThrow(() -> new AssertionError("the catalogue has no bounded number setting"));
    }

    /** Forge's category screen: the number box given a value below its minimum; Done must go inactive. */
    private @Nullable String makeInvalid(Minecraft minecraft) {
        final McMMOSettingsScreen.Category screen = (McMMOSettingsScreen.Category) SettingsScreenWalk.current(minecraft);
        final ConfigSetting row = numberRow();
        if (!(screen.control(row) instanceof EditBox box)) {
            return row.id() + "'s control is " + screen.control(row) + ", not a text box";
        }
        final AbstractButton done = button(screen, CommonComponents.GUI_DONE.getString());
        if (!done.active) {
            return "Done is inactive before any edit";
        }
        final String column = boxesInOneColumn(screen);
        if (column != null) {
            return column;
        }
        box.setValue(SettingsDraft.format(row, row.min() - 1.0D));
        if (done.active) {
            return row.id() + " holds '" + box.getValue() + "', below its minimum " + row.min()
                    + ", and Done is still active";
        }
        McMMOMod.LOGGER.info("mcMMO client smoke: {} holds '{}' (minimum {}); Done is inactive", row.id(),
                box.getValue(), row.min());
        return null;
    }

    /**
     * Every number box on {@code screen} ends at the same x, the row's right edge, so they read as one column. The
     * first screenshot of this screen showed each box floating where its label's text ended (TODO.md §92 M2).
     */
    private static @Nullable String boxesInOneColumn(McMMOSettingsScreen.Category screen) {
        final List<String> edges = new ArrayList<>();
        for (ConfigSetting row : screen.rows()) {
            if (screen.control(row) instanceof EditBox box) {
                edges.add(row.id() + "@" + (box.getX() + box.getWidth()));
            }
        }
        final long distinct = edges.stream().map(edge -> edge.substring(edge.indexOf('@'))).distinct().count();
        if (edges.size() < 2) {
            return "the category screen holds " + edges.size() + " number box(es); a column needs two to measure";
        }
        return distinct == 1 ? null : "the number boxes do not end in one column: " + edges;
    }

    /** The same box back in range: Done active again; then Cancel, which saves nothing. */
    private @Nullable String restoreValid(Minecraft minecraft) {
        final McMMOSettingsScreen.Category screen = (McMMOSettingsScreen.Category) SettingsScreenWalk.current(minecraft);
        final ConfigSetting row = numberRow();
        final EditBox box = (EditBox) screen.control(row);
        box.setValue(SettingsDraft.format(row, McMMOSettingsSpec.get().value(row)));
        final AbstractButton done = button(screen, CommonComponents.GUI_DONE.getString());
        if (!done.active) {
            return row.id() + " is back to '" + box.getValue() + "' and Done is still inactive";
        }
        SettingsScreenWalk.press(button(screen, CommonComponents.GUI_CANCEL.getString()));
        return null;
    }

    /**
     * The button that opens {@code category}. Forge's list (mcMMO's own) is one button named for it; NeoForge's
     * section list (native, or Forge Config API Port's) is a label through its section key ("Skills...") with an
     * "Edit..." button after it, so that label's next button is the one.
     */
    private static AbstractButton sectionButton(Screen screen, String category) {
        final String key = McMMOSettingsSpec.TRANSLATION_PREFIX + McMMOSettings.sectionId(category);
        final String plain = I18n.get(key);
        final String neoforge = Component.translatable(SECTION_KEY, Component.translatable(key)).getString();
        final List<AbstractWidget> widgets = SettingsScreenWalk.widgets(screen);
        final List<AbstractButton> found = new ArrayList<>();
        for (int i = 0; i < widgets.size(); i++) {
            final String message = widgets.get(i).getMessage().getString();
            if (widgets.get(i) instanceof AbstractButton button && message.equals(plain)) {
                found.add(button);
            } else if (message.equals(neoforge)) {
                for (int j = i + 1; j < widgets.size(); j++) {
                    if (widgets.get(j) instanceof AbstractButton button) {
                        found.add(button);
                        break;
                    }
                }
            }
        }
        if (found.size() != 1) {
            throw new AssertionError("'" + plain + "' is on " + screen.getClass().getSimpleName() + " " + found.size()
                    + " time(s): " + SettingsScreenWalk.labels(SettingsScreenWalk.widgets(screen)));
        }
        return found.get(0);
    }

    private static AbstractButton button(Screen screen, String label) {
        for (AbstractWidget widget : SettingsScreenWalk.widgets(screen)) {
            if (widget instanceof AbstractButton button && button.getMessage().getString().equals(label)) {
                return button;
            }
        }
        throw new AssertionError("no '" + label + "' button on " + screen.getClass().getSimpleName());
    }

    private void next(Stage to) {
        stage = to;
        settle = 0;
    }

    private void end(Minecraft minecraft, @Nullable String why) {
        problem = why;
        stage = Stage.DONE;
        SettingsScreenWalk.open(minecraft, title);
    }
}
