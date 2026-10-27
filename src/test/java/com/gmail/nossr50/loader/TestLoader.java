package com.gmail.nossr50.loader;

import java.nio.file.Path;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * The {@link Loader} unit tests run against. {@link Loader#install} accepts one set of instances per
 * JVM, and tests in one fork share it, so this installs a single {@link EntityData} that forwards to
 * whatever the running test hands {@link #useEntityData}, usually a Mockito mock it then verifies.
 *
 * <p>Fails closed: entity data reached by a test that never called {@link #useEntityData} throws,
 * naming the fix, instead of answering {@code null} and letting a "no marker" test pass for the wrong
 * reason.
 */
public final class TestLoader {

    private static final ForwardingEntityData ENTITY_DATA = new ForwardingEntityData();

    private static final LoaderServices SERVICES = new LoaderServices() {
        @Override
        public String name() {
            return "Test";
        }

        @Override
        public Path configDir() {
            throw new UnsupportedOperationException(
                    "unit tests have no loader config dir; pass the test's own folder instead");
        }
    };

    private TestLoader() {
    }

    public static void install() {
        Loader.install(SERVICES, ENTITY_DATA);
    }

    /** Install, and send every {@link Loader#entityData()} call to {@code delegate}. */
    public static void useEntityData(EntityData delegate) {
        install();
        ENTITY_DATA.delegate = delegate;
    }

    private static final class ForwardingEntityData implements EntityData {

        private volatile @Nullable EntityData delegate;

        private EntityData delegate() {
            final EntityData current = delegate;
            if (current == null) {
                throw new IllegalStateException("this test reached Loader.entityData() without"
                        + " calling TestLoader.useEntityData(...) first");
            }
            return current;
        }

        @Override
        public void setBredBy(Entity animal, UUID breeder) {
            delegate().setBredBy(animal, breeder);
        }

        @Override
        public @Nullable UUID removeBredBy(Entity animal) {
            return delegate().removeBredBy(animal);
        }

        @Override
        public @Nullable String mobOrigin(Entity entity) {
            return delegate().mobOrigin(entity);
        }

        @Override
        public void setMobOrigin(Entity entity, String storageKey) {
            delegate().setMobOrigin(entity, storageKey);
        }
    }
}
