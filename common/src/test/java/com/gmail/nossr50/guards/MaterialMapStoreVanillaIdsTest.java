package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.util.MaterialMapStore;
import com.gmail.nossr50.util.NodePaths;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * Every id {@link MaterialMapStore} lists is a real vanilla block or item id on at least one Minecraft version this
 * band ships (owner ruling 30, TODO.md §87.E7a-3).
 *
 * <p>The store came from upstream with 60 ids no Java Edition version has ever had: wiki-page names
 * ({@code block_of_iron}), 1.17 snapshot names ({@code semi_weathered_cut_copper_slab}), Education Edition blocks, and
 * category names ({@code concrete}). A dead id fails silently: the membership test is simply false, so Super Breaker never
 * readied on an iron block and a mob in a turtle shell was "unarmoured" (ruling 29). Nothing else reads these strings
 * against a registry, so this test is the only thing that can notice the next one.
 *
 * <p>The sets are found by <b>reflection</b> over the live store, not by a list kept here, so a set added tomorrow is
 * covered the day it is added. The comparison set is {@code scripts/mc-ids.txt} (a fact about Minecraft, generated from
 * each version's registry dump) unioned over every version any node of this band declares in
 * {@code supported_minecraft_versions.<node>}: the store is common code with no Stonecutter condition, so one id must
 * hold on some version the band ships, not on this node's version alone.
 */
class MaterialMapStoreVanillaIdsTest {

    /** Floors against a vacuous pass: the store held 642 ids in 30-odd sets when this was written. */
    private static final int MIN_IDS = 600;
    private static final int MIN_SETS = 20;

    private static final Pattern SUPPORTED = Pattern.compile(
            "^\\s*supported_minecraft_versions\\.[0-9.]+\\s*=\\s*(\\S.*?)\\s*$", Pattern.MULTILINE);

    @Test
    void everyStoreIdIsAVanillaBlockOrItemIdOnAVersionTheBandShips() throws Exception {
        final Set<String> bandVersions = bandVersions();
        final Set<String> vanilla = vanillaIds(bandVersions);

        final Map<String, Set<String>> deadBySet = new TreeMap<>();
        int ids = 0;
        final Map<String, Set<String>> sets = storeSets(new MaterialMapStore());
        for (Map.Entry<String, Set<String>> set : sets.entrySet()) {
            for (String id : set.getValue()) {
                ids++;
                if (!vanilla.contains(id)) {
                    deadBySet.computeIfAbsent(set.getKey(), k -> new TreeSet<>()).add(id);
                }
            }
        }

        assertTrue(sets.size() >= MIN_SETS, "only " + sets.size() + " String sets found on MaterialMapStore");
        assertTrue(ids >= MIN_IDS, "only " + ids + " ids found across the store's sets");
        assertEquals(Map.of(), deadBySet, "ids no version in " + bandVersions + " has (scripts/mc-ids.txt):");
    }

    /** The converse: the comparison set itself is real, so an empty manifest read cannot pass the test above. */
    @Test
    void theComparisonSetHoldsKnownIdsAndRefusesAKnownDeadOne() throws IOException {
        final Set<String> vanilla = vanillaIds(bandVersions());
        assertTrue(vanilla.contains("iron_block"));
        assertTrue(vanilla.contains("wooden_sword"));
        assertTrue(vanilla.size() > 1500, "manifest union holds only " + vanilla.size() + " ids");
        assertTrue(!vanilla.contains("block_of_iron"));
    }

    private static Set<String> bandVersions() throws IOException {
        final String props = Files.readString(NodePaths.repo("gradle.properties"), StandardCharsets.UTF_8);
        final Set<String> versions = new TreeSet<>();
        final Matcher m = SUPPORTED.matcher(props);
        while (m.find()) {
            for (String v : m.group(1).split(",")) {
                versions.add(v.trim());
            }
        }
        assertTrue(versions.size() >= 3, "supported_minecraft_versions.<node> keys read: " + versions);
        return versions;
    }

    /** Block and item ids of every listed version, from {@code scripts/mc-ids.txt}'s {@code ## <v>} sections. */
    private static Set<String> vanillaIds(Set<String> versions) throws IOException {
        final List<String> lines = Files.readAllLines(NodePaths.repo("scripts", "mc-ids.txt"), StandardCharsets.UTF_8);
        final Set<String> ids = new HashSet<>();
        final Set<String> seen = new TreeSet<>();
        boolean inVersion = false;
        boolean inKind = false;
        for (String line : lines) {
            if (line.startsWith("## ")) {
                inVersion = versions.contains(line.substring(3).trim());
                if (inVersion) {
                    seen.add(line.substring(3).trim());
                }
                inKind = false;
            } else if (line.startsWith("### ")) {
                final String kind = line.substring(4).trim().split("\\s+")[0];
                inKind = kind.equals("block") || kind.equals("item");
            } else if (!line.isBlank() && !line.startsWith("#") && inVersion && inKind) {
                ids.add(line.trim());
            }
        }
        assertEquals(versions, seen, "scripts/mc-ids.txt has no section for some version the band ships");
        return ids;
    }

    /**
     * Every {@code Set<String>} field's members, and every {@code Map<String, ?>} field's keys ({@code tierValue} keys
     * items by id too), by field name.
     */
    private static Map<String, Set<String>> storeSets(MaterialMapStore store) throws IllegalAccessException {
        final Map<String, Set<String>> sets = new TreeMap<>();
        for (Field field : MaterialMapStore.class.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())
                    || !(field.getGenericType() instanceof ParameterizedType type)
                    || type.getActualTypeArguments()[0] != String.class) {
                continue;
            }
            field.setAccessible(true);
            final Object value = field.get(store);
            final Iterable<?> members;
            if (value instanceof Set<?> set) {
                members = set;
            } else if (value instanceof Map<?, ?> map) {
                members = map.keySet();
            } else {
                continue;
            }
            final Set<String> ids = new TreeSet<>();
            for (Object id : members) {
                ids.add(String.class.cast(id));
            }
            sets.put(field.getName(), ids);
        }
        return sets;
    }
}
