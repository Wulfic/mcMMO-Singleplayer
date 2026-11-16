package com.gmail.nossr50.mc.compat;

import com.gmail.nossr50.config.compat.CompatFile;
import com.gmail.nossr50.config.compat.CompatTable;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The Minecraft half of the mod compat files (TODO.md §88.C C.3, C-D1 / C-D2): at server start, read every {@code
 * data/<namespace>/mcmmo/compat/*.json} in the server's data packs (each mod jar is one on every loader), check each
 * with {@link CompatFile} against the live registries and their bound tags, log what it found, and install the merged
 * {@link CompatTable} for the world session.
 *
 * <p>Vanilla API only, so no per-loader code. Runs from {@code McMMOMod#onServerStarting} after {@link TagDefaultsScan}
 * (C.2 measured tags bound there on all four loaders). Like the YAML, it is read once per world session: {@code
 * /reload} does not re-read it (88.C NOT doing).
 *
 * <p><b>Fail closed.</b> An unreadable file is an ERROR and is skipped; any other throw installs {@link
 * CompatTable#EMPTY} with an ERROR, so mod files are ignored this session and the YAML and tag defaults answer alone.
 */
public final class CompatLoader {

    private static final Logger LOGGER = LoggerFactory.getLogger("mcMMO/ModCompat");

    /** Under {@code data/<namespace>/}. */
    static final String DIRECTORY = "mcmmo/compat";

    private CompatLoader() {
    }

    /** Read, check, merge and install this session's mod compat files. */
    public static void run(@NotNull MinecraftServer server) {
        CompatTable.reset();
        try {
            final ResourceManager resources = server.getResourceManager();
            final List<String> packOrder = resources.listPacks().map(PackResources::packId).toList();
            // A lambda, not a method reference: the parameter is a Predicate<Identifier> on 26.1.2 / 26.2 and a
            // ResourceManager.Selector on 26.3 (measured, TODO.md 88.C C.3), and a lambda fits both.
            final Map<Identifier, List<Resource>> stacks = resources.listResourceStacks(DIRECTORY,
                    id -> id.getPath().endsWith(".json"));
            final List<Map.Entry<Identifier, List<Resource>>> files = CompatTable.order(
                    new ArrayList<>(stacks.entrySet()), e -> top(e).sourcePackId(), e -> e.getKey().toString(),
                    packOrder);

            final CompatTable.Builder builder = new CompatTable.Builder();
            final CompatFile.Ids ids = new LiveIds();
            int read = 0;
            int refused = 0;
            for (Map.Entry<Identifier, List<Resource>> file : files) {
                final Resource resource = top(file);
                final CompatTable.Source source = new CompatTable.Source(file.getKey().toString(),
                        resource.sourcePackId());
                shadowed(file, source);
                final CompatFile.Result result;
                try (Reader reader = resource.openAsReader()) {
                    result = CompatFile.parse(source.toString(), reader, ids);
                } catch (IOException e) {
                    refused++;
                    LOGGER.error("{}: could not be read; skipped.", source, e);
                    continue;
                }
                log(result.diagnostics());
                if (result.refused()) {
                    refused++;
                } else {
                    read++;
                    builder.add(result, source);
                }
            }
            log(builder.diagnostics());
            final CompatTable table = builder.build();
            CompatTable.install(table);
            if (files.isEmpty()) {
                LOGGER.info("No mod compat files (data/<namespace>/{}/*.json) in this world's data packs.", DIRECTORY);
            } else {
                LOGGER.info("Mod compat files: {} read, {} refused; values: block_xp {}, bonus_drops {}, combat_xp {}, "
                                + "repair {}, salvage {}.",
                        read, refused, table.size(CompatFile.Table.BLOCK_XP),
                        table.size(CompatFile.Table.BONUS_DROPS), table.size(CompatFile.Table.COMBAT_XP),
                        table.size(CompatFile.Table.REPAIR), table.size(CompatFile.Table.SALVAGE));
            }
        } catch (RuntimeException e) {
            CompatTable.reset();
            LOGGER.error("Could not read the mod compat files (data/<namespace>/{}/*.json) at server start; they are "
                    + "ignored this session. config files and tag defaults still apply.", DIRECTORY, e);
        }
    }

    /** The copy in force: the highest-priority pack's (the stack is lowest first), as for every data pack file. */
    private static Resource top(Map.Entry<Identifier, List<Resource>> file) {
        final List<Resource> stack = file.getValue();
        return stack.get(stack.size() - 1);
    }

    private static void shadowed(Map.Entry<Identifier, List<Resource>> file, CompatTable.Source source) {
        final List<Resource> stack = file.getValue();
        for (int i = 0; i < stack.size() - 1; i++) {
            LOGGER.info("{} replaces the copy in pack {} (same path; the higher data pack's file is the one read).",
                    source, stack.get(i).sourcePackId());
        }
    }

    private static void log(List<CompatFile.Diagnostic> diagnostics) {
        for (CompatFile.Diagnostic d : diagnostics) {
            switch (d.level()) {
                case ERROR -> LOGGER.error(d.message());
                case WARN -> LOGGER.warn(d.message());
                case INFO -> LOGGER.info(d.message());
                case DEBUG -> LOGGER.debug(d.message());
            }
        }
    }

    /** The live block, entity type and item registries, with their bound tags. */
    static final class LiveIds implements CompatFile.Ids {

        @Override
        public boolean exists(@NotNull CompatFile.Kind kind, @NotNull String id) {
            final Identifier parsed = Identifier.tryParse(id);
            return parsed != null && registry(kind).containsKey(parsed);
        }

        @Override
        public @Nullable Collection<String> tag(@NotNull CompatFile.Kind kind, @NotNull String tagId) {
            final Identifier parsed = Identifier.tryParse(tagId);
            if (parsed == null) {
                return null;
            }
            return switch (kind) {
                case BLOCK -> members(BuiltInRegistries.BLOCK, Registries.BLOCK, parsed);
                case ENTITY -> members(BuiltInRegistries.ENTITY_TYPE, Registries.ENTITY_TYPE, parsed);
                case ITEM -> members(BuiltInRegistries.ITEM, Registries.ITEM, parsed);
            };
        }

        @Override
        public int maxDamage(@NotNull String itemId) {
            final Identifier parsed = Identifier.tryParse(itemId);
            return parsed == null ? 0 : BuiltInRegistries.ITEM.getOptional(parsed)
                    .map(item -> item.getDefaultInstance().getMaxDamage())
                    .orElse(0);
        }

        private static Registry<?> registry(CompatFile.Kind kind) {
            return switch (kind) {
                case BLOCK -> BuiltInRegistries.BLOCK;
                case ENTITY -> BuiltInRegistries.ENTITY_TYPE;
                case ITEM -> BuiltInRegistries.ITEM;
            };
        }

        private static <T> @Nullable Collection<String> members(Registry<T> registry,
                ResourceKey<? extends Registry<T>> key, Identifier tagId) {
            return registry.get(TagKey.create(key, tagId))
                    .map(set -> set.stream()
                            .map(holder -> registry.getKey(holder.value()))
                            .filter(Objects::nonNull)
                            .map(Identifier::toString)
                            .toList())
                    .orElse(null);
        }
    }
}
