package com.gmail.nossr50.loader;

import java.util.UUID;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * mcMMO state stored on an entity itself, so it is saved with the entity and deleted with it. Each
 * loader backs it with its own persistent entity storage; the Fabric implementation is
 * {@code McMMOAttachments}, whose javadoc explains why this state cannot live in a side table.
 *
 * <p>⚠️ An implementation must keep the storage ids it shipped with. The ids are what a saved world
 * holds, and changing one silently drops every marker written under the old one. Every loader builds
 * them from the two paths below under {@code McMMOMod.MOD_ID}, so the loaders cannot drift apart. They
 * still store them under different NBT keys, so a world moved between loaders loses both markers
 * (TODO.md 85.G ruling 4).
 */
public interface EntityData {

    /** The storage id path of the bred-by marker, {@code mcmmo:bred_by}. Shipped; never change it. */
    String BRED_BY_ID = "bred_by";

    /** The storage id path of the mob-origin marker, {@code mcmmo:mob_origin}. Shipped; never change it. */
    String MOB_ORIGIN_ID = "mob_origin";

    /** Mark {@code animal} as bred by {@code breeder} (Husbandry's raise payout). */
    void setBredBy(Entity animal, UUID breeder);

    /**
     * Take the bred-by marker off {@code animal} and return it, or {@code null} if it has none. Read
     * and removal are one call so the payout can happen once per animal.
     */
    @Nullable UUID removeBredBy(Entity animal);

    /** The stored mob-origin key, or {@code null} for an entity with no marker. */
    @Nullable String mobOrigin(Entity entity);

    /** Store {@code storageKey} as the entity's mob-origin marker. */
    void setMobOrigin(Entity entity, String storageKey);
}
