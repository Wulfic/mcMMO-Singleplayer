package com.gmail.nossr50.forge;

import com.gmail.nossr50.loader.EntityData;
import com.gmail.nossr50.mc.McMMOMod;
import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * {@link EntityData} on Forge: the same two markers as Fabric's {@code McMMOAttachments} and NeoForge's
 * {@code McMMONeoForgeAttachments}, kept in the entity's {@code getPersistentData()} tag (TODO.md 85.H ruling 8), which
 * Forge saves under {@code ForgeData} with the entity. Forge 26.x has no data attachments. The keys are common's
 * {@link EntityData#BRED_BY_ID} and {@link EntityData#MOB_ORIGIN_ID} under {@code mcmmo:}.
 *
 * <p>⚠️ A world moved between loaders loses both markers: each loader stores them in its own place (TODO.md 85.G
 * ruling 4, a stated gap).
 *
 * <p>A key that is present but doesn't decode (another mod wrote it, or the tag was edited) is logged and read as no
 * marker, never guessed at.
 */
final class ForgeEntityData implements EntityData {

    private static final String BRED_BY = McMMOMod.MOD_ID + ":" + BRED_BY_ID;
    private static final String MOB_ORIGIN = McMMOMod.MOD_ID + ":" + MOB_ORIGIN_ID;
    /** Every key this class writes: what {@link #keepThroughLoad} carries through {@code Entity.load}. */
    static final List<String> MARKERS = List.of(BRED_BY, MOB_ORIGIN);

    static final ForgeEntityData INSTANCE = new ForgeEntityData();

    private ForgeEntityData() {
    }

    @Override
    public void setBredBy(Entity animal, UUID breeder) {
        animal.getPersistentData().store(BRED_BY, UUIDUtil.CODEC, breeder);
    }

    @Override
    public @Nullable UUID removeBredBy(Entity animal) {
        final CompoundTag data = animal.getPersistentData();
        final UUID breeder = read(animal, data, BRED_BY, UUIDUtil.CODEC);
        data.remove(BRED_BY);
        return breeder;
    }

    @Override
    public @Nullable String mobOrigin(Entity entity) {
        return read(entity, entity.getPersistentData(), MOB_ORIGIN, Codec.STRING);
    }

    @Override
    public void setMobOrigin(Entity entity, String storageKey) {
        entity.getPersistentData().store(MOB_ORIGIN, Codec.STRING, storageKey);
    }

    /**
     * What {@code Entity.load} assigns as the persistent tag, given the tag the entity {@code held} before the load
     * and the one decoded from its NBT ({@code loaded}, {@code null} when the NBT has no {@code ForgeData}). Each of
     * mcMMO's keys in {@code held} is copied in where {@code loaded} lacks it; a key {@code loaded} carries wins, so a
     * saved mob reads back what was saved. Forge assigns the tag unconditionally, which erased the origin a spawner's
     * mob was stamped with at creation (TODO.md 87.F, D-87F-1).
     *
     * @return {@code loaded}, with the missing keys added; a new tag when {@code loaded} is {@code null} and there is a
     *     key to keep; {@code null} only when {@code loaded} is and there is nothing to keep
     */
    static @Nullable CompoundTag keepThroughLoad(@Nullable CompoundTag held, @Nullable CompoundTag loaded) {
        if (held == null) {
            return loaded;
        }
        CompoundTag result = loaded;
        for (String key : MARKERS) {
            final Tag kept = held.get(key);
            if (kept == null || (result != null && result.contains(key))) {
                continue;
            }
            if (result == null) {
                result = new CompoundTag();
            }
            result.put(key, kept.copy());
        }
        return result;
    }

    private static <T> @Nullable T read(Entity entity, CompoundTag data, String key, Codec<T> codec) {
        if (!data.contains(key)) {
            return null;
        }
        final Optional<T> value = data.read(key, codec);
        if (value.isEmpty()) {
            McMMOMod.LOGGER.warn("{} on {} ({}) holds {}, which doesn't decode; read as no marker", key,
                    entity.getType(), entity.getUUID(), data.get(key));
            return null;
        }
        return value.get();
    }
}
