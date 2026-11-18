package com.gmail.nossr50.mc.client.settings;

import com.gmail.nossr50.config.settings.McMMOSettingsSpec;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * mcMMO's own settings screen over {@code settings.toml}, for Forge: the one loader with no config screen to lend
 * (TODO.md 85.R-am, M4 point 5; R-am.3). Fabric / Quilt (Forge Config API Port) and NeoForge show NeoForge's
 * {@code ConfigurationScreen} over the same spec instead, and only Forge registers this one.
 *
 * <p>A list of the catalogue's categories, then one {@link Category} screen per category, built from vanilla widgets
 * and the spec's values only. A category's Done writes that category's edits and its Cancel drops them (ruling 3); the
 * edits are a {@link SettingsDraft}, which is where that is tested. Every setting is {@code worldRestart()}, and the
 * screen says so. No search, undo or reset: those are NeoForge's screen, not this one's (M4's NOT list).
 */
public final class McMMOSettingsScreen extends Screen {

    private static final Logger LOGGER = LoggerFactory.getLogger("mcMMO/Settings");

    /** The width of vanilla's options lists. */
    private static final int ROW_WIDTH = 310;
    private static final int LABEL_WIDTH = 200;
    private static final int BOX_WIDTH = 100;
    private static final int ROW_HEIGHT = 20;
    private static final int SPACING = 4;
    private static final int FOOTER_BUTTON_WIDTH = 150;
    /** ARGB, as {@link EditBox#DEFAULT_TEXT_COLOR} is. */
    private static final int INVALID_TEXT_COLOR = 0xFFFF5555;

    private final @Nullable Screen parent;
    private HeaderAndFooterLayout layout;
    private ScrollableLayout body;

    public McMMOSettingsScreen(@Nullable Screen parent) {
        super(Component.translatable(McMMOSettingsSpec.TRANSLATION_PREFIX + "title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        layout = new HeaderAndFooterLayout(this);
        layout.addTitleHeader(title, font);
        final LinearLayout list = LinearLayout.vertical().spacing(SPACING);
        final McMMOSettingsSpec settings = McMMOSettingsSpec.get();
        if (settings.spec().isLoaded()) {
            for (String category : McMMOSettings.categories()) {
                list.addChild(Button.builder(sectionLabel(category),
                        button -> show(minecraft, new Category(this, settings, category))).width(ROW_WIDTH).build());
            }
        } else {
            LOGGER.error("config/{} is not loaded, so the settings screen has nothing to edit; the loader's log says "
                    + "why it did not load", McMMOSettingsSpec.FILE_NAME);
            list.addChild(text(font, Component.translatable(SettingsScreenText.NOT_LOADED)));
        }
        list.addChild(text(font, Component.translatable(SettingsScreenText.RESTART)));
        body = new ScrollableLayout(minecraft, list, layout.getContentHeight());
        layout.addToContents(body);
        layout.addToFooter(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).width(ROW_WIDTH).build());
        layout.visitWidgets(this::addRenderableWidget);
        repositionElements();
    }

    @Override
    protected void repositionElements() {
        arrange(layout, body);
    }

    /** Back to the screen this was opened from (Forge's Mods list), never Forge's layer pop. */
    @Override
    public void onClose() {
        show(minecraft, parent);
    }

    /**
     * One category's settings: a toggle per boolean, a label and a text box per number (red, with the allowed range,
     * while it does not hold a value in it). Done saves this category's edits and returns to the list; Cancel and
     * Escape return to it with nothing saved.
     */
    public static final class Category extends Screen {

        private final McMMOSettingsScreen list;
        private final SettingsDraft draft;
        private final Map<ConfigSetting, AbstractWidget> controls = new LinkedHashMap<>();
        private HeaderAndFooterLayout layout;
        private ScrollableLayout body;
        private Button done;

        Category(@NotNull McMMOSettingsScreen list, @NotNull McMMOSettingsSpec settings, @NotNull String category) {
            super(sectionLabel(category));
            this.list = list;
            this.draft = SettingsDraft.forCategory(settings, category);
        }

        /** This category's settings, in screen order. */
        public @NotNull List<ConfigSetting> rows() {
            return draft.rows();
        }

        /** The widget that edits {@code row}: a {@code CycleButton<Boolean>} or an {@link EditBox}. */
        public @Nullable AbstractWidget control(@NotNull ConfigSetting row) {
            return controls.get(row);
        }

        @Override
        protected void init() {
            controls.clear();
            layout = new HeaderAndFooterLayout(this);
            layout.addTitleHeader(title, font);
            final LinearLayout rows = LinearLayout.vertical().spacing(SPACING);
            for (ConfigSetting row : draft.rows()) {
                if (row.kind() == ConfigSetting.Kind.BOOLEAN) {
                    rows.addChild(toggle(row));
                } else {
                    rows.addChild(number(row));
                }
            }
            rows.addChild(text(font, Component.translatable(SettingsScreenText.RESTART)));
            body = new ScrollableLayout(minecraft, rows, layout.getContentHeight());
            layout.addToContents(body);
            final LinearLayout footer = layout.addToFooter(LinearLayout.horizontal().spacing(ROW_WIDTH
                    - 2 * FOOTER_BUTTON_WIDTH));
            done = footer.addChild(Button.builder(CommonComponents.GUI_DONE, button -> save())
                    .width(FOOTER_BUTTON_WIDTH).build());
            footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
                    .width(FOOTER_BUTTON_WIDTH).build());
            done.active = draft.isValid();
            layout.visitWidgets(this::addRenderableWidget);
            repositionElements();
        }

        @Override
        protected void repositionElements() {
            arrange(layout, body);
        }

        /** Cancel: the draft is dropped, so nothing reaches the spec. */
        @Override
        public void onClose() {
            show(minecraft, list);
        }

        private AbstractWidget toggle(ConfigSetting row) {
            final CycleButton<Boolean> button = CycleButton.onOffBuilder((Boolean) draft.value(row))
                    .create(label(row), (cycle, value) -> draft.setBoolean(row, value));
            button.setWidth(ROW_WIDTH);
            final Component tooltip = tooltip(row);
            if (tooltip != null) {
                button.setTooltip(Tooltip.create(tooltip));
            }
            controls.put(row, button);
            return button;
        }

        private LinearLayout number(ConfigSetting row) {
            // 🔑 A StringWidget with a max width is only as wide as its text (getWidth() = min(max, text), javap
            // 26.1.2 / 26.3), so a fixed gap left every box where its label's text ended, no two in a column (seen in
            // gate 14's screenshot, TODO.md §92 M2). The gap is what is left of the row, so every box ends at its edge.
            final StringWidget name = new StringWidget(LABEL_WIDTH, ROW_HEIGHT, label(row), font)
                    .setMaxWidth(LABEL_WIDTH, StringWidget.TextOverflow.SCROLLING);
            final LinearLayout line = LinearLayout.horizontal().spacing(ROW_WIDTH - name.getWidth() - BOX_WIDTH);
            line.addChild(name);
            final EditBox box = new EditBox(font, BOX_WIDTH, ROW_HEIGHT, label(row));
            // Text a rebuild finds still invalid stays on screen, so the player sees what Done is waiting on.
            final String pending = draft.invalid().get(row);
            box.setValue(pending != null ? pending : SettingsDraft.format(row, draft.value(row)));
            mark(row, box, pending == null);
            box.setResponder(text -> {
                mark(row, box, draft.setText(row, text));
                done.active = draft.isValid();
            });
            line.addChild(box);
            controls.put(row, box);
            return line;
        }

        private static void mark(ConfigSetting row, EditBox box, boolean valid) {
            box.setTextColor(valid ? EditBox.DEFAULT_TEXT_COLOR : INVALID_TEXT_COLOR);
            final Component tooltip = valid ? tooltip(row) : Component.translatable(SettingsScreenText.INVALID,
                    bound(row, row.min()), bound(row, row.max()));
            if (tooltip != null) {
                box.setTooltip(Tooltip.create(tooltip));
            }
        }

        private void save() {
            if (!draft.isValid()) {
                LOGGER.warn("config/{}: Done pressed with {} invalid; nothing saved", McMMOSettingsSpec.FILE_NAME,
                        draft.invalid().keySet().stream().map(ConfigSetting::id).toList());
                return;
            }
            try {
                draft.commit();
            } catch (RuntimeException e) {
                LOGGER.error("config/{}: the {} settings were not saved; the screen stays open with the edits",
                        McMMOSettingsSpec.FILE_NAME, title.getString(), e);
                done.setMessage(Component.translatable(SettingsScreenText.SAVE_FAILED));
                done.active = false;
                return;
            }
            show(minecraft, list);
        }
    }

    /** As vanilla's own scrolling screens arrange theirs (RestrictionsScreen, 26.1.2 – 26.3). */
    private static void arrange(HeaderAndFooterLayout layout, ScrollableLayout body) {
        body.arrangeElements();
        body.setMaxHeight(layout.getContentHeight());
        layout.arrangeElements();
    }

    /** Show {@code screen} the way vanilla's own buttons do on this Minecraft (javap, 26.1.2 vs 26.2 / 26.3). */
    static void show(Minecraft minecraft, @Nullable Screen screen) {
        //? if >=26.2 {
        minecraft.gui.setScreen(screen);
        //?} else {
        /*minecraft.setScreen(screen);
        *///?}
    }

    private static StringWidget text(Font font, Component text) {
        return new StringWidget(text, font).setMaxWidth(ROW_WIDTH, StringWidget.TextOverflow.SCROLLING);
    }

    private static Component sectionLabel(String category) {
        return Component.translatable(McMMOSettingsSpec.TRANSLATION_PREFIX + McMMOSettings.sectionId(category));
    }

    private static Component label(ConfigSetting row) {
        return Component.translatable(McMMOSettingsSpec.TRANSLATION_PREFIX + row.id());
    }

    /** The catalogue's tooltip, plus the allowed range on a number; null when there is neither. */
    private static @Nullable Component tooltip(ConfigSetting row) {
        final List<Component> lines = new ArrayList<>();
        if (row.tooltip() != null) {
            lines.add(Component.translatable(McMMOSettingsSpec.TRANSLATION_PREFIX + row.id() + ".tooltip"));
        }
        if (row.kind() != ConfigSetting.Kind.BOOLEAN && row.min() != null && row.max() != null) {
            lines.add(Component.translatable(SettingsScreenText.RANGE, bound(row, row.min()), bound(row, row.max())));
        }
        return lines.isEmpty() ? null : CommonComponents.joinLines(lines);
    }

    private static String bound(ConfigSetting row, @Nullable Double bound) {
        return bound == null ? "-" : SettingsDraft.format(row, bound);
    }
}
