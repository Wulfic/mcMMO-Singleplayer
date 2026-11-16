package com.gmail.nossr50.platform;

import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.util.text.RegistryKeys;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Adapter that replaces {@code org.bukkit.Material} lookups with vanilla registry lookups.
 *
 * <p>mcMMO used the {@code Material} enum (90 distinct constants, ~292 {@code getType()} call
 * sites) as its universal item/block identity. Bukkit's {@code Material} names are UPPER_SNAKE
 * and, in modern Minecraft, map 1:1 to vanilla registry paths (e.g. {@code DIAMOND_PICKAXE} ->
 * {@code minecraft:diamond_pickaxe}). This resolver turns a Bukkit-style name (or a namespaced
 * id string, as {@code Material.matchMaterial} accepted) into an {@link Item} or {@link Block}.
 *
 * <p>CONVERSION_TODO.md Phase 2: "Map org.bukkit.Material enum -> net.minecraft Item/Block
 * registries (registry lookups, not enum switches)." Ported code should hold {@link Item}/
 * {@link Block}/{@link Identifier} instead of the enum, resolving once at load rather than
 * per-call where possible.
 *
 * <p>Registries are only populated after Minecraft's bootstrap, so these methods must be called
 * at/after server start, never during static init of a config that loads at mod-load time.
 */
public final class Materials {

    private Materials() {}

    /**
     * Pre-1.13 Bukkit {@code Material} names that still ship in mcMMO's own YAML, mapped to their
     * modern registry paths.
     *
     * <p><b>A deliberate fix, not a transcription (CONVERSION_TODO §F, upstream defect #16.)</b>
     * Bukkit renamed these in the 1.13 "flattening"; a name that is no longer a {@code Material}
     * constant resolves to nothing upstream either, so the shipped entry silently does nothing —
     * the same shape as the stale {@code Shake} section names in {@code fishing_treasures.yml}
     * (defect #10). Aliasing here makes the shipped config mean what it says.
     *
     * <p>Kept deliberately minimal: only names the bundled configs actually contain go in, so this
     * never becomes a speculative port of Bukkit's whole legacy-material table. Today that is one
     * entry — {@code potions.yml}'s {@code WATER_LILY} ingredient, which boot logged as unresolvable.
     */
    private static final Map<String, String> LEGACY_NAME_ALIASES = Map.of(
            "water_lily", "lily_pad");

    /**
     * Normalize a Bukkit {@code Material} name (or an already-namespaced id) to an
     * {@link Identifier}. Unqualified names resolve to the {@code minecraft} namespace, and the
     * handful of pre-1.13 names still present in the shipped configs are aliased to their modern
     * registry paths first (see {@link #LEGACY_NAME_ALIASES}).
     *
     * @return the identifier, or {@code null} if the string is not a valid identifier
     */
    public static @Nullable Identifier idOf(@NotNull String name) {
        final String trimmed = name.trim().toLowerCase(Locale.ROOT);
        if (trimmed.isEmpty()) {
            return null;
        }
        // Alias only unqualified names: an explicitly namespaced id is the caller being specific,
        // and another mod's "foo:water_lily" is not ours to rewrite.
        if (trimmed.indexOf(':') >= 0) {
            return Identifier.tryParse(trimmed);
        }
        return Identifier.withDefaultNamespace(LEGACY_NAME_ALIASES.getOrDefault(trimmed, trimmed));
    }

    /** Resolve an item by Bukkit-style name / namespaced id, empty if unknown. */
    public static @NotNull Optional<Item> item(@NotNull String name) {
        final Identifier id = idOf(name);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
            McMMOMod.LOGGER.warn("No vanilla item for material name '{}'", name);
            return Optional.empty();
        }
        return Optional.of(BuiltInRegistries.ITEM.getValue(id));
    }

    /**
     * Resolve a Bukkit-style name / namespaced id into a single-item stack, empty if unknown — the
     * {@link PlatformItem} form of {@link #item(String)}, for Minecraft-free config code that needs
     * to hold an item rather than just test for one.
     */
    public static @NotNull Optional<PlatformItem> stack(@NotNull String name) {
        return item(name).map(item -> new PlatformItem(new ItemStack(item)));
    }

    /** Resolve a block by Bukkit-style name / namespaced id, empty if unknown. */
    public static @NotNull Optional<Block> block(@NotNull String name) {
        final Identifier id = idOf(name);
        if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) {
            McMMOMod.LOGGER.warn("No vanilla block for material name '{}'", name);
            return Optional.empty();
        }
        return Optional.of(BuiltInRegistries.BLOCK.getValue(id));
    }

    /** Whether a vanilla item exists for the given name. Does not log on miss. */
    public static boolean isItem(@NotNull String name) {
        final Identifier id = idOf(name);
        return id != null && BuiltInRegistries.ITEM.containsKey(id);
    }

    /**
     * Whether the item registry has actually populated yet.
     *
     * <p>⚠️⚠️ <b>This is the converse check that makes a negative answer from {@link #isItem}
     * meaningful.</b> "This Minecraft version does not have that item" and "Minecraft's bootstrap has
     * not run" are the same observation from the outside — both make {@code containsId} answer
     * {@code false} for everything. Any caller that concludes something from an <em>absence</em>
     * (see {@code SkillAvailability}) has to rule the second one out first, or an empty registry
     * reads as "this version is missing every item" on every version.
     *
     * <p>{@code iron_sword} and {@code stone} are chosen because they predate every supported version
     * by roughly a decade, so neither can be missing for an honest reason. Mirrors
     * {@code McTestRegistries#itemRegistryIsPopulated}, which exists for the same argument on the
     * test side.
     */
    public static boolean itemRegistryIsPopulated() {
        return BuiltInRegistries.ITEM.containsKey(Identifier.withDefaultNamespace("iron_sword"))
                && BuiltInRegistries.ITEM.containsKey(Identifier.withDefaultNamespace("stone"));
    }

    /**
     * Every item or block id outside the {@code minecraft} namespace whose path is {@code path},
     * sorted, de-duplicated (a block and its item share an id). Empty on a vanilla-only game. Feeds
     * {@code ConfigIdSkips}' warning for a bare YAML key a player meant for a modded id (§88.C C-D4);
     * a whole-registry scan, so it is only called for a key that already missed.
     */
    public static @NotNull List<String> moddedIdsWithPath(@NotNull String path) {
        final TreeSet<String> ids = new TreeSet<>();
        for (Identifier id : BuiltInRegistries.ITEM.keySet()) {
            if (id.getPath().equals(path) && !RegistryKeys.VANILLA_NAMESPACE.equals(id.getNamespace())) {
                ids.add(id.toString());
            }
        }
        for (Identifier id : BuiltInRegistries.BLOCK.keySet()) {
            if (id.getPath().equals(path) && !RegistryKeys.VANILLA_NAMESPACE.equals(id.getNamespace())) {
                ids.add(id.toString());
            }
        }
        return List.copyOf(ids);
    }

    /** Whether a vanilla block exists for the given name. Does not log on miss. */
    public static boolean isBlock(@NotNull String name) {
        final Identifier id = idOf(name);
        return id != null && BuiltInRegistries.BLOCK.containsKey(id);
    }

    /**
     * The table key ({@link McKeys}) of an item resolved by name: {@code diamond_axe} for a vanilla
     * item, the whole id ({@code othermod:ruby_sword}) for another namespace; empty if the name
     * resolves to no item.
     *
     * <p>Deliberately the round-trip name → {@code Item} → key, not {@code idOf(name)}: it is the
     * resolved item's own canonical id that keys {@link com.gmail.nossr50.util.MaterialMapStore} and
     * the repair/salvage tables, and the input name may be a pre-1.13 alias
     * ({@link #LEGACY_NAME_ALIASES}) that differs from it. 🔴 It used to return the bare path, so a
     * repair row for {@code othermod:ruby_sword} keyed as {@code ruby_sword} (§88.C C-D4).
     */
    public static @NotNull Optional<String> itemKey(@NotNull String name) {
        return item(name).map(McKeys::of);
    }

    /**
     * The vanilla maximum durability of the item resolved by {@code name}, or {@code 0} when the item
     * is unknown or not damageable.
     *
     * <p>Reads it off a probe {@code ItemStack} rather than the {@code Item}, because since the
     * component rewrite max damage is a stack component — {@code Item#getMaxDamage()} is not the same
     * question. Callers treat {@code <= 0} as "not damageable, fall back to the configured value".
     */
    public static int maxDamage(@NotNull String name) {
        return item(name).map(item -> new ItemStack(item).getMaxDamage()).orElse(0);
    }
}
