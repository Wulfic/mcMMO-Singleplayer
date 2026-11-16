package com.gmail.nossr50.config.compat;

import com.gmail.nossr50.config.compat.CompatFile.Diagnostic;
import com.gmail.nossr50.config.compat.CompatFile.Level;
import com.gmail.nossr50.datatypes.skills.ItemType;
import com.gmail.nossr50.datatypes.skills.MaterialType;
import com.gmail.nossr50.skills.repair.repairables.Repairable;
import com.gmail.nossr50.skills.repair.repairables.RepairableFactory;
import com.gmail.nossr50.skills.salvage.salvageables.Salvageable;
import com.gmail.nossr50.skills.salvage.salvageables.SalvageableFactory;
import com.gmail.nossr50.util.skills.SkillUtils;
import com.gmail.nossr50.util.text.RegistryKeys;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Repair and Salvage for other mods' gear (TODO.md §88.C C.4, C-D6): the automatic entries an item gets from its own
 * {@code minecraft:repairable} component and the recipes that make it, and the merge <b>YAML row → mod file →
 * automatic</b>.
 *
 * <p>🔑 <b>Salvage never mints.</b> The automatic Salvage quantity is the number of a crafting or smithing recipe's
 * ingredient slots that take the material, the <b>smallest</b> over every recipe making the item, so salvaging gives
 * back at most what the cheapest way to make it cost. A recipe making more than one item is not counted (gear does
 * not stack; dividing slots between results is how a count would round up). No recipe uses the material → <b>not
 * salvageable</b>, with the reason kept for {@code /mcmmo inspect} (C.5).
 *
 * <p>Minecraft-free: items, recipes and repair sets arrive as {@link RegistryKeys#key} strings, built by {@code
 * mc/compat/GearScan} at server start, so every rule here is unit-tested without a game. Vanilla items are never
 * resolved here (C-D3): {@code repair.vanilla.yml} / {@code salvage.vanilla.yml} are theirs alone. The vanilla tables
 * are only <em>read</em>, for the Repair XP family and the Salvage level floor (owner, session 118).
 */
public final class GearDefaults {

    private GearDefaults() {
    }

    /**
     * A crafting or smithing recipe that makes a damageable item.
     *
     * @param id          the recipe id, for a stable order
     * @param result      the item key it makes
     * @param resultCount how many it makes
     * @param slots       per ingredient slot, the item keys it accepts (smithing: the addition slot only)
     */
    public record Recipe(@NotNull String id, @NotNull String result, int resultCount,
            @NotNull List<Set<String>> slots) {
    }

    /**
     * Another mod's damageable item.
     *
     * @param repairSet the item keys its {@code minecraft:repairable} component accepts, in the component's order;
     *                  empty when it has none
     */
    public record ModItem(@NotNull String key, int maxDamage, @NotNull List<String> repairSet) {
    }

    /** Where a modded item's Repair / Salvage entry came from. A YAML row is not resolved here at all. */
    public enum Origin { FILE, AUTOMATIC }

    // --- the count rule ------------------------------------------------------

    /** The recipes, by the item they make. */
    public static final class Counts {

        private final Map<String, List<Recipe>> byResult = new HashMap<>();

        public Counts(@NotNull Collection<Recipe> recipes) {
            final List<Recipe> sorted = new ArrayList<>(recipes);
            sorted.sort(Comparator.comparing(Recipe::id));
            for (Recipe r : sorted) {
                byResult.computeIfAbsent(r.result(), k -> new ArrayList<>()).add(r);
            }
        }

        /**
         * The fewest slots taking {@code material} in any one-result recipe making {@code item}; 0 when no recipe
         * making it takes the material at all.
         */
        public int count(@NotNull String item, @NotNull String material) {
            int best = 0;
            for (Recipe r : byResult.getOrDefault(item, List.of())) {
                if (r.resultCount() != 1) {
                    continue;
                }
                final int n = (int) r.slots().stream().filter(slot -> slot.contains(material)).count();
                if (n > 0 && (best == 0 || n < best)) {
                    best = n;
                }
            }
            return best;
        }

        /** The first member of the repair set some recipe making the item takes, or {@code null}. */
        public @Nullable String salvageMaterial(@NotNull String item, @NotNull List<String> repairSet) {
            for (String material : repairSet) {
                if (count(item, material) > 0) {
                    return material;
                }
            }
            return null;
        }

        /** How many recipes make the item (any result count), for a not-salvageable reason. */
        public int recipesFor(@NotNull String item) {
            return byResult.getOrDefault(item, List.of()).size();
        }
    }

    // --- what vanilla's own tables say ------------------------------------------

    /**
     * Read from the live vanilla rows: the {@link MaterialType} vanilla Repair uses most for a material (Repair XP is
     * paid per family), and the lowest Salvage level vanilla requires for gear returning a material (owner, session
     * 118: a modded diamond sword keeps the diamond Salvage lock). Only {@code minecraft:} rows are read.
     */
    public static final class Vanilla {

        private final Map<String, MaterialType> families = new HashMap<>();
        private final Map<String, Integer> salvageFloors = new HashMap<>();

        public Vanilla(@NotNull Collection<Repairable> repairables, @NotNull Collection<Salvageable> salvageables) {
            final Map<String, Map<MaterialType, Integer>> votes = new HashMap<>();
            for (Repairable r : repairables) {
                if (RegistryKeys.isVanilla(r.getItemMaterial())) {
                    votes.computeIfAbsent(r.getRepairMaterial(), k -> new EnumMap<>(MaterialType.class))
                            .merge(r.getRepairMaterialType(), 1, Integer::sum);
                }
            }
            // Most rows wins; a tie goes to the earlier family in the enum, so the answer never depends on map order.
            votes.forEach((material, byType) -> families.put(material, byType.entrySet().stream()
                    .max(Comparator.<Map.Entry<MaterialType, Integer>>comparingInt(Map.Entry::getValue)
                            .thenComparing(Map.Entry::getKey, Comparator.reverseOrder()))
                    .orElseThrow().getKey()));
            for (Salvageable s : salvageables) {
                if (RegistryKeys.isVanilla(s.getItemMaterial())) {
                    salvageFloors.merge(s.getSalvageMaterial(), s.getMinimumLevel(), Math::min);
                }
            }
        }

        public @NotNull MaterialType family(@NotNull String material) {
            return families.getOrDefault(material, MaterialType.OTHER);
        }

        public int salvageFloor(@NotNull String material) {
            return salvageFloors.getOrDefault(material, 0);
        }
    }

    // --- resolving --------------------------------------------------------------

    /** The switches: {@code config.yml} {@code Mod_Defaults.Repair} / {@code .Salvage}, each under {@code .Enabled}. */
    public record Switches(boolean repair, boolean salvage) {
    }

    /** One session's modded Repair / Salvage entries, with where each came from. */
    public static final class Resolution {

        /** Nothing resolved: installed before and after a session and when the scan failed. */
        public static final Resolution EMPTY = new Resolution(List.of(), List.of(), Map.of(), Map.of(), Map.of(),
                List.of(), 0);

        private static volatile @NotNull Resolution current = EMPTY;

        private final List<Repairable> repairables;
        private final List<Salvageable> salvageables;
        private final Map<String, Origin> repairOrigins;
        private final Map<String, Origin> salvageOrigins;
        private final Map<String, String> notSalvageable;
        private final List<Diagnostic> diagnostics;
        private final int tooDurable;

        private Resolution(List<Repairable> repairables, List<Salvageable> salvageables,
                Map<String, Origin> repairOrigins, Map<String, Origin> salvageOrigins,
                Map<String, String> notSalvageable, List<Diagnostic> diagnostics, int tooDurable) {
            this.repairables = List.copyOf(repairables);
            this.salvageables = List.copyOf(salvageables);
            this.repairOrigins = Map.copyOf(repairOrigins);
            this.salvageOrigins = Map.copyOf(salvageOrigins);
            this.notSalvageable = Map.copyOf(notSalvageable);
            this.diagnostics = List.copyOf(diagnostics);
            this.tooDurable = tooDurable;
        }

        public static @NotNull Resolution current() {
            return current;
        }

        public static void install(@NotNull Resolution resolution) {
            current = resolution;
        }

        public static void reset() {
            current = EMPTY;
        }

        /** The entries to register, each for a key no YAML row registered. */
        public @NotNull List<Repairable> repairables() {
            return repairables;
        }

        public @NotNull List<Salvageable> salvageables() {
            return salvageables;
        }

        public @Nullable Origin repairOrigin(@NotNull String key) {
            return repairOrigins.get(key);
        }

        public @Nullable Origin salvageOrigin(@NotNull String key) {
            return salvageOrigins.get(key);
        }

        /** Why an item with a repair set got no automatic Salvage entry, or {@code null}. */
        public @Nullable String notSalvageableReason(@NotNull String key) {
            return notSalvageable.get(key);
        }

        public @NotNull List<Diagnostic> diagnostics() {
            return diagnostics;
        }

        /** One line: what each table got, from where. */
        public @NotNull String summary() {
            return "repair " + count(repairOrigins, Origin.FILE) + " from mod files + "
                    + count(repairOrigins, Origin.AUTOMATIC) + " automatic; salvage " + count(salvageOrigins,
                    Origin.FILE) + " from mod files + " + count(salvageOrigins, Origin.AUTOMATIC) + " automatic, "
                    + notSalvageable.size() + " not salvageable (no crafting or smithing recipe uses their repair "
                    + "material); " + tooDurable + " refused (durability above " + CompatFile.MAX_DURABILITY + ")";
        }

        private static long count(Map<String, Origin> origins, Origin origin) {
            return origins.values().stream().filter(o -> o == origin).count();
        }
    }

    /**
     * Resolve every modded item: a YAML row (the predicates) wins and is left alone, then a mod file's entry with its
     * unstated fields filled from the automatic values for <em>its</em> material, then the automatic entry.
     *
     * @param yamlRepairs  whether {@code repair.vanilla.yml} already registered the key
     * @param yamlSalvages whether {@code salvage.vanilla.yml} already registered the key
     * @param itemType     the tool / armor / other classification (Repair permissions only)
     */
    public static @NotNull Resolution resolve(@NotNull Collection<ModItem> items, @NotNull Counts counts,
            @NotNull Vanilla vanilla, @NotNull CompatTable files, @NotNull Predicate<String> yamlRepairs,
            @NotNull Predicate<String> yamlSalvages, @NotNull Switches switches,
            @NotNull Function<String, ItemType> itemType) {
        final List<Repairable> repairables = new ArrayList<>();
        final List<Salvageable> salvageables = new ArrayList<>();
        final Map<String, Origin> repairOrigins = new LinkedHashMap<>();
        final Map<String, Origin> salvageOrigins = new LinkedHashMap<>();
        final Map<String, String> notSalvageable = new LinkedHashMap<>();
        final List<Diagnostic> diagnostics = new ArrayList<>();
        int tooDurable = 0;

        final List<ModItem> sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparing(ModItem::key));
        for (ModItem item : sorted) {
            final String key = item.key();
            if (RegistryKeys.isVanilla(key) || item.maxDamage() <= 0) {
                continue; // C-D3: vanilla is the YAML's; an undamageable item has nothing to repair
            }
            if (item.maxDamage() > CompatFile.MAX_DURABILITY) {
                tooDurable++; // the mod file reader already refused its entries, naming them
                continue;
            }
            final short durability = (short) item.maxDamage();
            final ItemType type = itemType.apply(key);

            if (!yamlRepairs.test(key)) {
                final CompatFile.Gear gear = files.repair(key);
                if (gear != null) {
                    final String material = RegistryKeys.key(gear.material());
                    repairables.add(RepairableFactory.getRepairable(key, material, null,
                            gear.minimumLevel() == null ? 0 : gear.minimumLevel(), durability, type,
                            vanilla.family(material), gear.xpMultiplier() == null ? 1.0 : gear.xpMultiplier(),
                            gear.quantity() != null ? gear.quantity() : repairQuantity(counts, key, material)));
                    repairOrigins.put(key, Origin.FILE);
                } else if (switches.repair() && !item.repairSet().isEmpty()) {
                    final String counted = counts.salvageMaterial(key, item.repairSet());
                    final String material = counted != null ? counted : item.repairSet().get(0);
                    repairables.add(RepairableFactory.getRepairable(key, material, null, 0, durability, type,
                            vanilla.family(material), 1.0, repairQuantity(counts, key, material)));
                    repairOrigins.put(key, Origin.AUTOMATIC);
                }
            }

            if (!yamlSalvages.test(key)) {
                final CompatFile.Gear gear = files.salvage(key);
                if (gear != null) {
                    final String material = RegistryKeys.key(gear.material());
                    final int quantity = gear.quantity() != null ? gear.quantity()
                            : fileSalvageQuantity(counts, key, material);
                    if (quantity <= 0) {
                        diagnostics.add(new Diagnostic(Level.WARN, "salvage entry for " + key + ": no "
                                + "\"maximum_quantity\" and no crafting or smithing recipe making it uses " + material
                                + ", so mcMMO cannot tell how much to give back; add \"maximum_quantity\". Skipped."));
                    } else {
                        salvageables.add(SalvageableFactory.getSalvageable(key, material,
                                gear.minimumLevel() != null ? gear.minimumLevel() : vanilla.salvageFloor(material),
                                quantity, durability, type, vanilla.family(material),
                                gear.xpMultiplier() == null ? 1.0 : gear.xpMultiplier()));
                        salvageOrigins.put(key, Origin.FILE);
                    }
                } else if (switches.salvage() && !item.repairSet().isEmpty()) {
                    final String material = counts.salvageMaterial(key, item.repairSet());
                    if (material == null) {
                        notSalvageable.put(key, counts.recipesFor(key) == 0
                                ? "no crafting or smithing recipe makes it"
                                : "none of the " + counts.recipesFor(key) + " recipes making it uses its repair "
                                        + "material (" + String.join(", ", item.repairSet()) + ")");
                    } else {
                        salvageables.add(SalvageableFactory.getSalvageable(key, material,
                                vanilla.salvageFloor(material), counts.count(key, material), durability, type,
                                vanilla.family(material), 1.0));
                        salvageOrigins.put(key, Origin.AUTOMATIC);
                    }
                }
            }
        }
        return new Resolution(repairables, salvageables, repairOrigins, salvageOrigins, notSalvageable, diagnostics,
                tooDurable);
    }

    /** Repair's minimum quantity: the recipe count, else the name's shape (a {@code _sword} is 2), else 1. */
    static int repairQuantity(@NotNull Counts counts, @NotNull String item, @NotNull String material) {
        final int counted = counts.count(item, material);
        if (counted > 0) {
            return counted;
        }
        return Math.max(SkillUtils.getRepairAndSalvageQuantities(item), 1);
    }

    /** A file salvage entry's unstated quantity: the recipe count, else the name's shape, else 0 (= skip it). */
    static int fileSalvageQuantity(@NotNull Counts counts, @NotNull String item, @NotNull String material) {
        final int counted = counts.count(item, material);
        return counted > 0 ? counted : SkillUtils.getRepairAndSalvageQuantities(item);
    }

    // --- the in-game self-check ---------------------------------------------------

    /**
     * The count rule run over vanilla's own gear, against the shipped table (it is never applied to vanilla, C-D3).
     * Only items whose shipped repair material is in their own repair set are compared, so a netherite piece (shipped
     * material: scrap; repair set: ingot) is left out. Logged at server start: it proves the recipe reader on every
     * loader.
     */
    public record SelfCheck(int agree, @NotNull List<String> differ, @NotNull List<String> noRecipe, int notComparable) {

        public static @NotNull SelfCheck of(@NotNull Collection<Repairable> shipped,
                @NotNull Map<String, List<String>> repairSets, @NotNull Counts counts) {
            int agree = 0;
            int notComparable = 0;
            final List<String> differ = new ArrayList<>();
            final List<String> noRecipe = new ArrayList<>();
            final List<Repairable> sorted = new ArrayList<>(shipped);
            sorted.sort(Comparator.comparing(Repairable::getItemMaterial));
            for (Repairable r : sorted) {
                final String key = r.getItemMaterial();
                if (!RegistryKeys.isVanilla(key)) {
                    continue;
                }
                final List<String> set = repairSets.get(key);
                if (set == null || !set.contains(r.getRepairMaterial())) {
                    notComparable++;
                    continue;
                }
                final int counted = counts.count(key, r.getRepairMaterial());
                if (counted == 0) {
                    noRecipe.add(key);
                } else if (counted == r.getMinimumQuantity()) {
                    agree++;
                } else {
                    differ.add(key + " " + counted + " (shipped " + r.getMinimumQuantity() + ")");
                }
            }
            return new SelfCheck(agree, differ, noRecipe, notComparable);
        }

        public @NotNull String line() {
            return "recipe count check: " + agree + " vanilla items agree with the shipped repair table, "
                    + differ.size() + " differ" + (differ.isEmpty() ? "" : " " + differ) + ", " + noRecipe.size()
                    + " have no recipe using their material" + (noRecipe.isEmpty() ? "" : " " + noRecipe) + ", "
                    + notComparable + " not comparable (shipped material outside the item's repair set)";
        }
    }
}
