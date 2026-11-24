package com.gmail.nossr50.config.compat;

import com.gmail.nossr50.config.GeneralConfig;
import com.gmail.nossr50.config.compat.Sourced.Origin;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.locale.McLocale;
import com.gmail.nossr50.skills.CombatXp;
import com.gmail.nossr50.skills.repair.repairables.Repairable;
import com.gmail.nossr50.skills.repair.repairables.RepairableManager;
import com.gmail.nossr50.skills.salvage.salvageables.Salvageable;
import com.gmail.nossr50.skills.salvage.salvageables.SalvageableManager;
import com.gmail.nossr50.util.MaterialMapStore;
import com.gmail.nossr50.util.text.RegistryKeys;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * What {@code /mcmmo inspect} says about one block, item or entity (TODO.md §88.C C.5, C-D8): per table the value the
 * game uses <b>and</b> where it came from.
 *
 * <p>🔑 Every number here is read through the same resolver gameplay calls ({@link Sourced}): {@link
 * ExperienceConfig#xpSourced}, {@link GeneralConfig#bonusDropsSourced}, {@link CombatXp#baseSourced}, the item
 * classifiers on {@link MaterialMapStore}, and the session's Repair / Salvage managers. Nothing is re-derived, so
 * inspect cannot report a value the game does not use.
 *
 * <p>Minecraft-free: the caller hands in the id, its config string and (for an entity) its category; {@code
 * McMMOCommands} does the looking and the chat. Each table with a value is one {@link Row}; every table that answered
 * nothing goes on one {@code none} line (owner, session 119), with each distinct reason once.
 */
public final class Inspection {

    private Inspection() {
    }

    /** What is inspected. */
    public enum Subject { BLOCK, ITEM, ENTITY }

    /** One table. {@code value} is already rendered; {@code table} is a {@code Commands.Inspect.Table.*} suffix. */
    public record Row(@NotNull String table, @NotNull String value, @NotNull Sourced<?> source) {
    }

    /** The whole answer for one id. */
    public record Report(@NotNull Subject subject, @NotNull String id, @NotNull List<Row> rows) {

        /** The rows that answered something. */
        public @NotNull List<Row> set() {
            return rows.stream().filter(r -> r.source().isSet()).toList();
        }

        /** The rows that answered nothing, for the one {@code none} line. */
        public @NotNull List<Row> unset() {
            return rows.stream().filter(r -> !r.source().isSet()).toList();
        }

        /** One row by table, or {@code null}. */
        public @Nullable Row row(@NotNull String table) {
            return rows.stream().filter(r -> r.table().equals(table)).findFirst().orElse(null);
        }

        /**
         * The chat lines, in {@code &}-colour form: a header, one line per set row, and one {@code none} line when
         * any table answered nothing, in {@code locale}.
         */
        public @NotNull List<String> lines(@NotNull McLocale locale) {
            final List<String> lines = new ArrayList<>();
            lines.add(LocaleLoader.getString(locale, "Commands.Inspect.Header",
                    LocaleLoader.getString(locale, "Commands.Inspect.Subject." + capital(subject.name())), id));
            for (Row r : set()) {
                lines.add(LocaleLoader.getString(locale, "Commands.Inspect.Row", tableName(locale, r.table()), r.value(),
                        r.source().label()));
            }
            final List<Row> unset = unset();
            if (!unset.isEmpty()) {
                final List<String> names = unset.stream().map(r -> tableName(locale, r.table())).toList();
                final Set<String> reasons = new LinkedHashSet<>();
                unset.forEach(r -> reasons.add(r.source().detail()));
                lines.add(LocaleLoader.getString(locale, "Commands.Inspect.None", String.join(", ", names),
                        String.join("; ", reasons)));
            }
            return lines;
        }
    }

    // --- the tables ---------------------------------------------------------------

    /** The skills a block pays XP in, and the ones with bonus drops (C-D5's {@code block_xp} / {@code bonus_drops}). */
    static final List<PrimarySkillType> XP_SKILLS = List.of(PrimarySkillType.MINING, PrimarySkillType.WOODCUTTING,
            PrimarySkillType.EXCAVATION, PrimarySkillType.HERBALISM);
    static final List<PrimarySkillType> BONUS_DROP_SKILLS = List.of(PrimarySkillType.MINING,
            PrimarySkillType.WOODCUTTING, PrimarySkillType.HERBALISM);

    public static final String BLOCK_CLASS = "Block_Class";
    public static final String ITEM_CLASS = "Item_Class";
    public static final String WEAPON_TIER = "Weapon_Tier";
    public static final String REPAIR = "Repair";
    public static final String SALVAGE = "Salvage";
    public static final String MOB_CATEGORY = "Mob_Category";
    public static final String COMBAT_XP = "Combat_Xp";

    public static @NotNull String xpTable(@NotNull PrimarySkillType skill) {
        return "Xp." + capital(skill.name());
    }

    public static @NotNull String bonusDropsTable(@NotNull PrimarySkillType skill) {
        return "Bonus_Drops." + capital(skill.name());
    }

    // --- block --------------------------------------------------------------------

    /**
     * @param key          the block's table key ({@link RegistryKeys#key}: {@code diamond_ore}, {@code othermod:x})
     * @param configString its config string ({@code Diamond_Ore}; for another mod's id, the same as {@code key})
     */
    public static @NotNull Report block(@NotNull String id, @NotNull String key, @NotNull String configString,
            @NotNull ExperienceConfig xp, @NotNull GeneralConfig general, @NotNull MaterialMapStore store) {
        final List<Row> rows = new ArrayList<>();
        for (PrimarySkillType skill : XP_SKILLS) {
            final Sourced<Integer> s = xp.xpSourced(skill, configString);
            rows.add(new Row(xpTable(skill), Integer.toString(s.value()), s));
        }
        for (PrimarySkillType skill : BONUS_DROP_SKILLS) {
            final Sourced<Boolean> s = general.bonusDropsSourced(skill, configString);
            rows.add(new Row(bonusDropsTable(skill), s.value() ? "on" : "off", s));
        }
        rows.add(blockClass(key, store));
        return new Report(Subject.BLOCK, id, rows);
    }

    private static Row blockClass(String key, MaterialMapStore store) {
        final List<String> classes = new ArrayList<>();
        final Set<String> tags = new TreeSet<>();
        if (store.isOre(key)) {
            classes.add("ore");
            tags.add("#c:ores or #minecraft:ores");
        }
        if (store.isIntendedToolPickaxe(key)) {
            classes.add("pickaxe block (Super Breaker)");
            tags.add("#" + TagDefaults.MINEABLE_PICKAXE);
        }
        if (store.isTreeFellerDestructible(key)) {
            classes.add("leaves (Tree Feller)");
            tags.add("#" + TagDefaults.LEAVES);
        }
        final TagDefaults defaults = TagDefaults.current();
        if (defaults.isLog(key)) {
            classes.add("log");
            tags.add("#" + TagDefaults.LOGS);
        }
        final TagDefaults.Crop crop = defaults.crop(key);
        if (crop != null) {
            classes.add(crop.seedKey() == null ? "crop (not replanted: no seed item or age)"
                    : "crop (replants with " + crop.seedKey() + ")");
            tags.add("#" + TagDefaults.CROPS);
        }
        return classRow(BLOCK_CLASS, key, classes, tags, "not an ore, pickaxe block or leaves in mcMMO's lists",
                "in no ore, mineable/pickaxe, leaves, logs or crops tag");
    }

    // --- item ---------------------------------------------------------------------

    /** The item classifiers gameplay asks, in display order. */
    private static Map<String, Predicate<String>> itemClassifiers(MaterialMapStore store) {
        final Map<String, Predicate<String>> m = new LinkedHashMap<>();
        m.put("sword", store::isSword);
        m.put("axe", store::isAxe);
        m.put("pickaxe", store::isPickAxe);
        m.put("shovel", store::isShovel);
        m.put("hoe", store::isHoe);
        m.put("spear", store::isSpear);
        m.put("bow", store::isBow);
        m.put("crossbow", store::isCrossbow);
        m.put("trident", store::isTrident);
        m.put("mace", store::isMace);
        m.put("armor", store::isArmor);
        return m;
    }

    /**
     * @param key the item's table key ({@link RegistryKeys#key})
     * @param repairs  the session's Repair manager, {@code null} outside a world session
     * @param salvages the session's Salvage manager, {@code null} outside a world session
     */
    public static @NotNull Report item(@NotNull String id, @NotNull String key, @NotNull MaterialMapStore store,
            @Nullable RepairableManager repairs, @Nullable SalvageableManager salvages) {
        final List<Row> rows = new ArrayList<>();
        final List<String> classes = new ArrayList<>();
        final Set<String> tags = new TreeSet<>();
        for (Map.Entry<String, Predicate<String>> c : itemClassifiers(store).entrySet()) {
            if (c.getValue().test(key)) {
                classes.add(c.getKey());
            }
        }
        // TagDefaults keeps the class, not which spelling of its tag matched, so each class names all of them.
        final TagDefaults defaults = TagDefaults.current();
        final Map<TagDefaults.ItemClass, Set<String>> spellings = new LinkedHashMap<>();
        TagDefaults.ITEM_TAGS.forEach((tag, itemClass) -> {
            if (defaults.is(itemClass, key)) {
                spellings.computeIfAbsent(itemClass, k -> new TreeSet<>()).add("#" + tag);
            }
        });
        spellings.values().forEach(s -> tags.add(String.join(" or ", s)));
        rows.add(classRow(ITEM_CLASS, key, classes, tags, "not a tool, weapon or armor in mcMMO's lists",
                "in no tool, weapon or armor tag"));
        if (store.isTool(key)) {
            final int tier = store.getWeaponTier(key);
            rows.add(new Row(WEAPON_TIER, Integer.toString(tier), RegistryKeys.isVanilla(key)
                    ? Sourced.of(tier, Origin.BUILT_IN, "by material")
                    : Sourced.of(tier, Origin.MOD_DEFAULT, "durability ladder against vanilla swords and axes")));
        }
        rows.add(repairRow(key, repairs));
        rows.add(salvageRow(key, salvages));
        return new Report(Subject.ITEM, id, rows);
    }

    private static Row repairRow(String key, @Nullable RepairableManager manager) {
        final Repairable r = manager == null ? null : manager.getRepairable(key);
        if (r == null) {
            return new Row(REPAIR, "-", Sourced.of("", Origin.NONE, notRegistered(key, manager, "repair")));
        }
        final String value = r.getRepairMaterial() + " x" + r.getMinimumQuantity() + ", level " + r.getMinimumLevel()
                + ", XP x" + r.getXpMultiplier();
        return new Row(REPAIR, value, gearSource(key, GearDefaults.Resolution.current().repairOrigin(key),
                CompatFile.Table.REPAIR, "repair.vanilla.yml"));
    }

    private static Row salvageRow(String key, @Nullable SalvageableManager manager) {
        final Salvageable s = manager == null ? null : manager.getSalvageable(key);
        if (s == null) {
            final String why = GearDefaults.Resolution.current().notSalvageableReason(key);
            return new Row(SALVAGE, "-", Sourced.of("", Origin.NONE,
                    why != null ? "not salvageable: " + why : notRegistered(key, manager, "salvage")));
        }
        final String value = s.getSalvageMaterial() + " up to x" + s.getMaximumQuantity() + ", level "
                + s.getMinimumLevel() + ", XP x" + s.getXpMultiplier();
        return new Row(SALVAGE, value, gearSource(key, GearDefaults.Resolution.current().salvageOrigin(key),
                CompatFile.Table.SALVAGE, "salvage.vanilla.yml"));
    }

    /** A registered entry's source: GearScan's origin when it registered it, otherwise the YAML file's row. */
    private static Sourced<String> gearSource(String key, @Nullable GearDefaults.Origin origin, CompatFile.Table table,
            String yamlFile) {
        if (origin == GearDefaults.Origin.FILE) {
            final CompatTable.Entry entry = CompatTable.current().entry(table, null, key);
            if (entry != null) {
                return Sourced.modFile("", entry);
            }
        }
        if (origin == GearDefaults.Origin.AUTOMATIC) {
            return Sourced.of("", Origin.AUTOMATIC, "its repairable component + the recipes making it");
        }
        return Sourced.of("", Origin.YAML, yamlFile + " " + key);
    }

    private static String notRegistered(String key, @Nullable Object manager, String table) {
        if (manager == null) {
            return "no world session";
        }
        return RegistryKeys.isVanilla(key) ? "no " + table + ".vanilla.yml row"
                : "no row, no mod file, no automatic entry";
    }

    // --- entity -------------------------------------------------------------------

    /**
     * @param category  the category the combat path uses for this entity
     * @param estimated {@code true} when the category could not be read from an instance (by-id inspect, and the
     *                  type would not construct): it is then the type's spawn category
     */
    public static @NotNull Report entity(@NotNull String id, @NotNull CombatXp.MobCategory category,
            boolean estimated) {
        final List<Row> rows = new ArrayList<>();
        final String name = category.name().toLowerCase(Locale.ROOT);
        rows.add(new Row(MOB_CATEGORY, name, estimated
                ? Sourced.of(name, Origin.BUILT_IN, "estimated from the type's spawn category")
                : Sourced.of(name, Origin.BUILT_IN, "the entity's class")));
        final Sourced<Double> combat = CombatXp.baseSourced(id, category);
        rows.add(new Row(COMBAT_XP, Double.toString(combat.value()), combat));
        return new Report(Subject.ENTITY, id, rows);
    }

    // --- helpers ------------------------------------------------------------------

    private static Row classRow(String table, String key, List<String> classes, Set<String> tags,
            String vanillaNone, String moddedNone) {
        final boolean vanilla = RegistryKeys.isVanilla(key);
        if (classes.isEmpty()) {
            return new Row(table, "-", Sourced.of("", Origin.NONE, vanilla ? vanillaNone : moddedNone));
        }
        final String value = String.join(", ", classes);
        return new Row(table, value, vanilla
                ? Sourced.of(value, Origin.BUILT_IN, "mcMMO's vanilla lists")
                : Sourced.of(value, Origin.MOD_DEFAULT, "tags " + String.join(", ", tags)));
    }

    private static String tableName(McLocale locale, String table) {
        return LocaleLoader.getString(locale, "Commands.Inspect.Table." + table);
    }

    private static String capital(String name) {
        final String lower = name.toLowerCase(Locale.ROOT);
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}
