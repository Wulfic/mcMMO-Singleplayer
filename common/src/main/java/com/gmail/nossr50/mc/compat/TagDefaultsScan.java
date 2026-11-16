package com.gmail.nossr50.mc.compat;

import com.gmail.nossr50.config.compat.TagDefaults;
import com.gmail.nossr50.platform.BlockUtils;
import com.gmail.nossr50.util.MaterialMapStore;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The Minecraft half of {@link TagDefaults} (TODO.md §88.C C.2): at server start, hand every non-{@code minecraft} item
 * and block in the live registries, with the ids of the tags it is in, to {@link TagDefaults.Builder}, and install the
 * result for the world session.
 *
 * <p>Runs from {@code McMMOMod#onServerStarting}, after the configs load. Tags are bound by then on every loader: the
 * server's data packs (and so its tags) are loaded before the server object exists. That is a claim, so the summary
 * line also counts {@code #minecraft:swords}' <b>vanilla</b> members: a non-zero count is the in-game proof that the
 * scan read bound tags, and gate 14 reads it on each loader. An unbound holder throws, and that is caught below.
 *
 * <p><b>Fail closed.</b> Any throw installs {@link TagDefaults#EMPTY} and logs an ERROR: other mods' content then gets
 * no defaults this session (C.1's behaviour), and vanilla is untouched either way.
 */
public final class TagDefaultsScan {

    private static final Logger LOGGER = LoggerFactory.getLogger("mcMMO/ModDefaults");

    private TagDefaultsScan() {
    }

    /**
     * Build and install this session's defaults.
     *
     * @param enabled {@code config.yml} {@code Mod_Defaults.Enabled}
     * @param store   the vanilla classification, for the durability ladder's thresholds
     */
    public static void run(boolean enabled, @NotNull MaterialMapStore store) {
        TagDefaults.reset();
        if (!enabled) {
            LOGGER.info("Defaults for other mods' items, blocks and mobs are off (config.yml Mod_Defaults.Enabled: "
                    + "false): only rows naming their full id apply.");
            return;
        }
        try {
            final int[] thresholds = tierThresholds(store);
            final TagDefaults.Builder builder = new TagDefaults.Builder(true, thresholds);
            int moddedItems = 0;
            int moddedBlocks = 0;
            for (Holder.Reference<Item> holder : (Iterable<Holder.Reference<Item>>)
                    BuiltInRegistries.ITEM.listElements()::iterator) {
                if (isVanilla(holder)) {
                    continue;
                }
                moddedItems++;
                builder.item(holder.key().identifier().toString(), tagIds(holder),
                        holder.value().getDefaultInstance().getMaxDamage());
            }
            for (Holder.Reference<Block> holder : (Iterable<Holder.Reference<Block>>)
                    BuiltInRegistries.BLOCK.listElements()::iterator) {
                if (isVanilla(holder)) {
                    continue;
                }
                moddedBlocks++;
                final Block block = holder.value();
                final Item seed = block.asItem();
                final BlockUtils.AgeableState age = BlockUtils.getAgeableState(block.defaultBlockState());
                builder.block(holder.key().identifier().toString(), tagIds(holder),
                        seed == Items.AIR ? null : BuiltInRegistries.ITEM.getKey(seed).toString(),
                        age == null ? 0 : age.maxAge());
            }
            final TagDefaults defaults = builder.build();
            TagDefaults.install(defaults);
            LOGGER.info("Defaults for other mods' content: {} modded items, {} modded blocks scanned; {}; tier "
                            + "ladder {}; tags bound: #minecraft:swords has {} vanilla members.",
                    moddedItems, moddedBlocks, defaults.summary(), Arrays.toString(thresholds),
                    vanillaSwordCount());
        } catch (RuntimeException e) {
            TagDefaults.reset();
            LOGGER.error("Could not read other mods' tags at server start; their items, blocks and mobs get no mcMMO "
                    + "defaults this session (rows naming their full id still apply). Vanilla is unaffected.", e);
        }
    }

    private static boolean isVanilla(@NotNull Holder.Reference<?> holder) {
        return "minecraft".equals(holder.key().identifier().getNamespace());
    }

    private static @NotNull List<String> tagIds(@NotNull Holder.Reference<?> holder) {
        return holder.tags().map(tag -> tag.location().toString()).toList();
    }

    /**
     * The durability ladder (owner, session 116): for each tier 1 – 5, the lowest {@code max_damage} of any vanilla
     * sword or axe {@link MaterialMapStore#getWeaponTier} puts there, read from the live items. So the ladder is this
     * Minecraft version's own, and a vanilla weapon fed through it gets its own tier.
     */
    static int @NotNull [] tierThresholds(@NotNull MaterialMapStore store) {
        final int[] thresholds = new int[6];
        for (String key : store.weaponIds()) {
            final int tier = store.getWeaponTier(key);
            if (tier <= 0 || tier >= thresholds.length) {
                continue;
            }
            final var item = BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(key));
            if (item.isEmpty()) {
                continue; // a weapon this version does not have (copper below 1.21.9)
            }
            final int durability = item.get().getDefaultInstance().getMaxDamage();
            if (durability > 0 && (thresholds[tier] == 0 || durability < thresholds[tier])) {
                thresholds[tier] = durability;
            }
        }
        return thresholds;
    }

    /** {@code #minecraft:swords}' vanilla member count: non-zero only when tags are bound. */
    private static long vanillaSwordCount() {
        return BuiltInRegistries.ITEM.listElements()
                .filter(TagDefaultsScan::isVanilla)
                .filter(holder -> holder.is(ItemTags.SWORDS))
                .count();
    }
}
