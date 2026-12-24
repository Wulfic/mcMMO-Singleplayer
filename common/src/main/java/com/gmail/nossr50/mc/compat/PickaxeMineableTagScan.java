package com.gmail.nossr50.mc.compat;

import com.gmail.nossr50.util.PickaxeMineableTag;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The Minecraft half of {@link PickaxeMineableTag} (TODO.md §104 M3, ruling R-ar): at server start, read the bound
 * {@code #minecraft:mineable/pickaxe} from the live block registry and install its members for the world session.
 *
 * <p>Runs from {@code McMMOMod#onServerStarting} beside {@link TagDefaultsScan}, whose note on why tags are bound by
 * then applies here too. A count of zero is logged as a WARN: vanilla's tag is never empty, so zero means unbound tags
 * or a data pack that emptied it, and Super Breaker then falls back to upstream's hand list.
 *
 * <p><b>Fail closed.</b> Any throw installs nothing and logs an ERROR: the hand list alone decides, as upstream does.
 */
public final class PickaxeMineableTagScan {

    private static final Logger LOGGER = LoggerFactory.getLogger("mcMMO/PickaxeTag");

    private PickaxeMineableTagScan() {
    }

    /** Read and install this session's members; never throws. */
    public static void run() {
        PickaxeMineableTag.reset();
        try {
            final List<String> ids = BuiltInRegistries.BLOCK.listElements()
                    .filter(holder -> holder.is(BlockTags.MINEABLE_WITH_PICKAXE))
                    .map(PickaxeMineableTagScan::id)
                    .toList();
            final int installed = PickaxeMineableTag.install(ids);
            if (installed == 0) {
                LOGGER.warn("#minecraft:mineable/pickaxe has no vanilla blocks this session ({} members in all); "
                        + "Super Breaker uses mcMMO's built-in pickaxe block list only.", ids.size());
            } else {
                LOGGER.info("Pickaxe blocks: {} vanilla blocks in #minecraft:mineable/pickaxe ({} members in all) "
                        + "start Super Breaker.", installed, ids.size());
            }
        } catch (RuntimeException e) {
            PickaxeMineableTag.reset();
            LOGGER.error("Could not read #minecraft:mineable/pickaxe at server start; Super Breaker uses mcMMO's "
                    + "built-in pickaxe block list only this session.", e);
        }
    }

    private static String id(Holder.Reference<Block> holder) {
        return holder.key().identifier().toString();
    }
}
