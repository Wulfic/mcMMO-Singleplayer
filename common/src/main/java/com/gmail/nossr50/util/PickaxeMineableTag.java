package com.gmail.nossr50.util;

import com.gmail.nossr50.util.text.RegistryKeys;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import org.jetbrains.annotations.NotNull;

/**
 * This world session's <b>vanilla</b> members of {@code #minecraft:mineable/pickaxe}, keyed like every other table
 * ({@link RegistryKeys#key}: {@code deepslate_tiles}). TODO.md §104 M3, ruling R-ar.
 *
 * <p>Upstream decides "a block a pickaxe is meant for" from a hand-written list
 * ({@code MaterialMapStore#intendedToolPickAxe}), and that list misses much of the tag: measured on 26.4.1, 301 of the
 * tag's 563 vanilla blocks (the copper families, deepslate / tuff / calcite bricks and tiles, most slabs, stairs and
 * walls, shulker boxes) were in neither it nor a Mining XP row, so a readied pickaxe striking one never started Super
 * Breaker. {@link MaterialMapStore#isIntendedToolPickaxe}
 * now asks this set too.
 *
 * <p>What it widens is <b>which blocks count as pickaxe blocks</b>: Super Breaker's activation and the Mining branch a
 * pickaxe break belongs to. XP and bonus drops stay keyed to {@code experience.yml} and {@code config.yml} rows, so a
 * data pack that tags a block here can never pay XP for it.
 *
 * <p>Plain strings, Minecraft-free: {@code mc/compat/PickaxeMineableTagScan} reads the bound tag at server start and
 * {@link #install}s it. Empty before then, after the session stops, and when the scan failed: the hand list is the
 * floor, so a failed scan leaves upstream's behaviour, never less. Other mods' blocks are not kept here; they stay
 * {@code TagDefaults}', behind {@code config.yml} {@code Mod_Defaults.Enabled}.
 */
public final class PickaxeMineableTag {

    private static volatile @NotNull Set<String> current = Set.of();

    private PickaxeMineableTag() {
    }

    /**
     * Install this session's members.
     *
     * @param registryIds the tag's block ids ({@code "minecraft:deepslate_tiles"}); every non-{@code minecraft} id is
     *                    dropped
     * @return how many vanilla blocks were installed
     */
    public static int install(@NotNull Collection<String> registryIds) {
        final Set<String> vanilla = new HashSet<>();
        for (String id : registryIds) {
            final String key = RegistryKeys.key(id);
            if (RegistryKeys.isVanilla(key)) {
                vanilla.add(key);
            }
        }
        current = Set.copyOf(vanilla);
        return current.size();
    }

    /** Back to empty: at session stop, before every scan, after a failed one, and in tests. */
    public static void reset() {
        current = Set.of();
    }

    /** Whether this key (a {@link RegistryKeys#key}) is a vanilla member of the tag this session. */
    public static boolean contains(@NotNull String key) {
        return current.contains(key);
    }

    /** How many vanilla blocks are installed ({@code 0} outside a session). */
    public static int size() {
        return current.size();
    }
}
