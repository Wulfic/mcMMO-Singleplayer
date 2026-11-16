package com.gmail.nossr50.config.compat;

import com.gmail.nossr50.util.text.RegistryKeys;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * What another mod's items and blocks are, read from their tags, for the ids no config row names (TODO.md §88.C C.2,
 * C-D6).
 *
 * <p>Built from plain strings, so every rule here is unit-tested without Minecraft: {@code mc/compat/TagDefaultsScan}
 * walks the live registries at server start and hands each non-{@code minecraft} entry's tag ids (and durability,
 * seed, max age) to a {@link Builder}. The answers are keyed like every other table ({@link RegistryKeys#key}): the
 * whole id, {@code othermod:ruby_ore}.
 *
 * <p>🔑 <b>Vanilla is never classified here</b> (C-D3). A {@code minecraft:} id handed to the builder is skipped, so a
 * vanilla block the shipped YAML or the player left without a row stays without one, and a data pack that tags a
 * vanilla block {@code c:ores} cannot give it Mining XP behind the player's back.
 *
 * <p>Precedence is the caller's: every consumer asks its YAML first (an explicit row wins, {@code 0} / {@code false}
 * included), and only an id with no row reaches these defaults.
 *
 * <p>One instance is installed per world session ({@link #install}); {@link #EMPTY} (disabled, knows nothing) is
 * installed until then and after the session stops, and whenever the scan failed: fail closed, vanilla untouched.
 */
public final class TagDefaults {

    /** What an item is, for every skill, super ability and sub-skill that asks. An item may be several (a paxel). */
    public enum ItemClass {
        SWORD, AXE, PICKAXE, SHOVEL, HOE, SPEAR, BOW, CROSSBOW, TRIDENT, MACE,
        HEAD_ARMOR, CHEST_ARMOR, LEG_ARMOR, FOOT_ARMOR;

        /** Whether this class is a tool or weapon ({@code MaterialMapStore#isTool}'s vanilla set has every one). */
        public boolean isTool() {
            return ordinal() <= MACE.ordinal();
        }

        public boolean isArmor() {
            return !isTool();
        }
    }

    /** An ore's harvest tier, from vanilla's {@code needs_*_tool} block tags; picks its default Mining XP. */
    public enum OreTier {
        /** In no {@code needs_*_tool} tag. */
        ANY,
        STONE,
        IRON,
        DIAMOND
    }

    /** Item tag id → the class it confers. Two spellings per ranged weapon: vanilla's enchantable tag + {@code c:}. */
    static final Map<String, ItemClass> ITEM_TAGS = Map.ofEntries(
            Map.entry("minecraft:swords", ItemClass.SWORD),
            Map.entry("minecraft:axes", ItemClass.AXE),
            Map.entry("minecraft:pickaxes", ItemClass.PICKAXE),
            Map.entry("minecraft:shovels", ItemClass.SHOVEL),
            Map.entry("minecraft:hoes", ItemClass.HOE),
            Map.entry("minecraft:spears", ItemClass.SPEAR),
            Map.entry("c:tools/spear", ItemClass.SPEAR),
            Map.entry("minecraft:enchantable/bow", ItemClass.BOW),
            Map.entry("c:tools/bow", ItemClass.BOW),
            Map.entry("minecraft:enchantable/crossbow", ItemClass.CROSSBOW),
            Map.entry("c:tools/crossbow", ItemClass.CROSSBOW),
            Map.entry("minecraft:enchantable/trident", ItemClass.TRIDENT),
            Map.entry("c:tools/trident", ItemClass.TRIDENT),
            Map.entry("minecraft:enchantable/mace", ItemClass.MACE),
            Map.entry("c:tools/mace", ItemClass.MACE),
            Map.entry("minecraft:head_armor", ItemClass.HEAD_ARMOR),
            Map.entry("minecraft:chest_armor", ItemClass.CHEST_ARMOR),
            Map.entry("minecraft:leg_armor", ItemClass.LEG_ARMOR),
            Map.entry("minecraft:foot_armor", ItemClass.FOOT_ARMOR));

    /** {@code minecraft:ores} exists on 26.3 only; {@code c:ores} ships on every loader build measured (C.2). */
    static final Set<String> ORE_TAGS = Set.of("c:ores", "minecraft:ores");
    static final String NEEDS_DIAMOND = "minecraft:needs_diamond_tool";
    static final String NEEDS_IRON = "minecraft:needs_iron_tool";
    static final String NEEDS_STONE = "minecraft:needs_stone_tool";
    static final String MINEABLE_PICKAXE = "minecraft:mineable/pickaxe";
    static final String LEAVES = "minecraft:leaves";
    static final String LOGS = "minecraft:logs";
    static final String CROPS = "minecraft:crops";

    /** Nothing classified, nothing defaulted. Installed before the first scan, after a session, and on any failure. */
    public static final TagDefaults EMPTY = new Builder(false, new int[0]).build();

    private static volatile @NotNull TagDefaults current = EMPTY;

    private final boolean enabled;
    private final Map<ItemClass, Set<String>> itemClasses;
    private final Map<String, Integer> weaponTiers;
    private final Map<String, OreTier> ores;
    private final Set<String> pickaxeMineable;
    private final Set<String> leaves;
    private final Set<String> logs;
    private final Map<String, Crop> crops;

    /** A crop's replant facts: the item that plants it (its key), and its {@code age} property's maximum. */
    public record Crop(@Nullable String seedKey, int maxAge) {
    }

    private TagDefaults(Builder b) {
        this.enabled = b.enabled;
        final Map<ItemClass, Set<String>> classes = new EnumMap<>(ItemClass.class);
        b.itemClasses.forEach((c, ids) -> classes.put(c, Set.copyOf(ids)));
        this.itemClasses = Collections.unmodifiableMap(classes);
        this.weaponTiers = Map.copyOf(b.weaponTiers);
        this.ores = Map.copyOf(b.ores);
        this.pickaxeMineable = Set.copyOf(b.pickaxeMineable);
        this.leaves = Set.copyOf(b.leaves);
        this.logs = Set.copyOf(b.logs);
        this.crops = Map.copyOf(b.crops);
    }

    // --- the installed instance ---------------------------------------------

    /** The defaults in force for this world session ({@link #EMPTY} outside one). */
    public static @NotNull TagDefaults current() {
        return current;
    }

    /** Install this session's defaults. */
    public static void install(@NotNull TagDefaults defaults) {
        current = defaults;
    }

    /** Back to {@link #EMPTY}: at session stop, after a failed scan, and in tests. */
    public static void reset() {
        current = EMPTY;
    }

    // --- queries (keys are RegistryKeys.key output) -------------------------

    /** {@code false} for {@link #EMPTY} and when {@code config.yml} {@code Mod_Defaults.Enabled} is off. */
    public boolean enabled() {
        return enabled;
    }

    public boolean is(@NotNull ItemClass itemClass, @NotNull String key) {
        final Set<String> ids = itemClasses.get(itemClass);
        return ids != null && ids.contains(key);
    }

    /** Any tool or weapon class. */
    public boolean isTool(@NotNull String key) {
        for (ItemClass c : ItemClass.values()) {
            if (c.isTool() && is(c, key)) {
                return true;
            }
        }
        return false;
    }

    /** Any armor slot. */
    public boolean isArmor(@NotNull String key) {
        for (ItemClass c : ItemClass.values()) {
            if (c.isArmor() && is(c, key)) {
                return true;
            }
        }
        return false;
    }

    /** The ladder tier of a classified modded tool or weapon, or {@code 0} for anything else (as vanilla's store). */
    public int weaponTier(@NotNull String key) {
        return weaponTiers.getOrDefault(key, 0);
    }

    /** The ore's tier, or {@code null} when it is not a modded ore. */
    public @Nullable OreTier ore(@NotNull String key) {
        return ores.get(key);
    }

    public boolean isPickaxeMineable(@NotNull String key) {
        return pickaxeMineable.contains(key);
    }

    public boolean isLeaves(@NotNull String key) {
        return leaves.contains(key);
    }

    public boolean isLog(@NotNull String key) {
        return logs.contains(key);
    }

    /** The crop's replant facts, or {@code null} when it is not a modded crop. */
    public @Nullable Crop crop(@NotNull String key) {
        return crops.get(key);
    }

    /** One line for the boot log: what this session classified. */
    public @NotNull String summary() {
        if (!enabled) {
            return "disabled";
        }
        final StringBuilder sb = new StringBuilder();
        for (ItemClass c : ItemClass.values()) {
            final Set<String> ids = itemClasses.get(c);
            sb.append(c.name().toLowerCase(Locale.ROOT)).append('=').append(ids == null ? 0 : ids.size()).append(' ');
        }
        sb.append("ores=").append(ores.size())
                .append(" pickaxe_mineable=").append(pickaxeMineable.size())
                .append(" logs=").append(logs.size())
                .append(" leaves=").append(leaves.size())
                .append(" crops=").append(crops.size());
        return sb.toString();
    }

    // --- the durability ladder ----------------------------------------------

    /**
     * A tool's tier by its durability (owner, session 116): the highest tier whose threshold it reaches, floor 1.
     * {@code thresholds[t]} is the lowest durability of any vanilla sword or axe of tier {@code t} (index 0 unused,
     * {@code <= 0} = no such tier), read from the live items, so a vanilla weapon fed through here gets its own tier.
     * An unbreakable item ({@code maxDamage <= 0}) is tier 1: it has no durability to compare.
     */
    public static int ladderTier(int maxDamage, int @NotNull [] thresholds) {
        int tier = 1;
        for (int t = 1; t < thresholds.length; t++) {
            if (thresholds[t] > 0 && maxDamage >= thresholds[t]) {
                tier = t;
            }
        }
        return tier;
    }

    // --- building -----------------------------------------------------------

    /** Collects one session's registry entries. Not thread-safe; built once on the server thread. */
    public static final class Builder {

        private final boolean enabled;
        private final int[] tierThresholds;
        private final Map<ItemClass, Set<String>> itemClasses = new EnumMap<>(ItemClass.class);
        private final Map<String, Integer> weaponTiers = new HashMap<>();
        private final Map<String, OreTier> ores = new HashMap<>();
        private final Set<String> pickaxeMineable = new HashSet<>();
        private final Set<String> leaves = new HashSet<>();
        private final Set<String> logs = new HashSet<>();
        private final Map<String, Crop> crops = new HashMap<>();

        /**
         * @param enabled        {@code config.yml} {@code Mod_Defaults.Enabled}; {@code false} builds a snapshot that
         *                       classifies nothing whatever it is fed
         * @param tierThresholds see {@link #ladderTier}
         */
        public Builder(boolean enabled, int @NotNull [] tierThresholds) {
            this.enabled = enabled;
            this.tierThresholds = tierThresholds.clone();
        }

        /** Skip a vanilla id, or everything when disabled; otherwise the id's table key. */
        private @Nullable String moddedKey(@NotNull String registryId) {
            if (!enabled) {
                return null;
            }
            final String key = RegistryKeys.key(registryId);
            return RegistryKeys.isVanilla(key) ? null : key;
        }

        /**
         * One item and the ids of every tag it is in.
         *
         * @param maxDamage its default {@code max_damage}, {@code 0} when it has none
         * @return whether it was classified as anything
         */
        public boolean item(@NotNull String registryId, @NotNull Collection<String> tagIds, int maxDamage) {
            final String key = moddedKey(registryId);
            if (key == null) {
                return false;
            }
            boolean classified = false;
            boolean tool = false;
            for (String tag : tagIds) {
                final ItemClass c = ITEM_TAGS.get(tag);
                if (c != null) {
                    itemClasses.computeIfAbsent(c, k -> new HashSet<>()).add(key);
                    classified = true;
                    tool |= c.isTool();
                }
            }
            if (tool) {
                weaponTiers.put(key, ladderTier(maxDamage, tierThresholds));
            }
            return classified;
        }

        /**
         * One block and the ids of every tag it is in.
         *
         * @param seedRegistryId the item that places it ({@code Block#asItem}), {@code null} when none does
         * @param maxAge         its {@code age} property's maximum, {@code 0} when it has none
         * @return whether it was classified as anything
         */
        public boolean block(@NotNull String registryId, @NotNull Collection<String> tagIds,
                @Nullable String seedRegistryId, int maxAge) {
            final String key = moddedKey(registryId);
            if (key == null) {
                return false;
            }
            boolean classified = false;
            if (tagIds.stream().anyMatch(ORE_TAGS::contains)) {
                ores.put(key, tagIds.contains(NEEDS_DIAMOND) ? OreTier.DIAMOND
                        : tagIds.contains(NEEDS_IRON) ? OreTier.IRON
                        : tagIds.contains(NEEDS_STONE) ? OreTier.STONE
                        : OreTier.ANY);
                classified = true;
            }
            if (tagIds.contains(MINEABLE_PICKAXE)) {
                pickaxeMineable.add(key);
                classified = true;
            }
            if (tagIds.contains(LEAVES)) {
                leaves.add(key);
                classified = true;
            }
            if (tagIds.contains(LOGS)) {
                logs.add(key);
                classified = true;
            }
            if (tagIds.contains(CROPS)) {
                // Replant needs both: the item that plants it, and an age to replant at (owner, session 116).
                final String seedKey = seedRegistryId == null ? null : RegistryKeys.key(seedRegistryId);
                final boolean replantable = seedKey != null && !"air".equals(seedKey) && maxAge > 0;
                crops.put(key, new Crop(replantable ? seedKey : null, maxAge));
                classified = true;
            }
            return classified;
        }

        public @NotNull TagDefaults build() {
            return new TagDefaults(this);
        }
    }
}
