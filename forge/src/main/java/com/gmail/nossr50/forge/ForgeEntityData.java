package com.gmail.nossr50.forge;

import com.gmail.nossr50.loader.EntityData;
import com.gmail.nossr50.mc.McMMOMod;
import com.mojang.serialization.Codec;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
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
