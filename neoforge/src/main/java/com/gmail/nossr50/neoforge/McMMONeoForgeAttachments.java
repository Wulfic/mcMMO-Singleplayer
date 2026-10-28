package com.gmail.nossr50.neoforge;

import com.gmail.nossr50.loader.EntityData;
import com.gmail.nossr50.mc.McMMOMod;
import com.mojang.serialization.Codec;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * {@link EntityData} on NeoForge's data attachments: the same two markers as Fabric's {@code McMMOAttachments},
 * whose javadoc explains why each is persistent and why neither copies on death. The ids are common's
 * {@link EntityData#BRED_BY_ID} and {@link EntityData#MOB_ORIGIN_ID} under {@code mcmmo}.
 *
 * <p>⚠️ Registered on the mod bus before any world loads, as on Fabric: an attachment whose type is not
 * registered when an entity is read is dropped with that entity's data.
 *
 * <p>Every read checks {@code hasData} first, so the default supplier never runs. It throws, so a read that
 * skipped the check fails loudly instead of storing a made-up marker on the entity.
 */
public final class McMMONeoForgeAttachments implements EntityData {

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, McMMOMod.MOD_ID);

    static final DeferredHolder<AttachmentType<?>, AttachmentType<UUID>> BRED_BY =
            ATTACHMENT_TYPES.register(BRED_BY_ID, () -> AttachmentType.<UUID>builder(noDefault(BRED_BY_ID))
                    .serialize(UUIDUtil.CODEC.fieldOf("value"))
                    .build());

    static final DeferredHolder<AttachmentType<?>, AttachmentType<String>> MOB_ORIGIN =
            ATTACHMENT_TYPES.register(MOB_ORIGIN_ID, () -> AttachmentType.<String>builder(noDefault(MOB_ORIGIN_ID))
                    .serialize(Codec.STRING.fieldOf("value"))
                    .build());

    /** The {@link EntityData} that {@code McMMONeoForge} installs. */
    static final McMMONeoForgeAttachments INSTANCE = new McMMONeoForgeAttachments();

    private McMMONeoForgeAttachments() {
    }

    static void register(IEventBus modBus) {
        ATTACHMENT_TYPES.register(modBus);
    }

    private static <T> Supplier<T> noDefault(String id) {
        return () -> {
            throw new IllegalStateException("mcmmo:" + id + " was read without a hasData check; "
                    + "an entity with no marker has no value to default to");
        };
    }

    @Override
    public void setBredBy(Entity animal, UUID breeder) {
        animal.setData(BRED_BY.get(), breeder);
    }

    @Override
    public @Nullable UUID removeBredBy(Entity animal) {
        return animal.hasData(BRED_BY.get()) ? animal.removeData(BRED_BY.get()) : null;
    }

    @Override
    public @Nullable String mobOrigin(Entity entity) {
        return entity.hasData(MOB_ORIGIN.get()) ? entity.getData(MOB_ORIGIN.get()) : null;
    }

    @Override
    public void setMobOrigin(Entity entity, String storageKey) {
        entity.setData(MOB_ORIGIN.get(), storageKey);
    }
}
