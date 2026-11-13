package com.gmail.nossr50.loader;

import net.minecraft.world.damagesource.DamageSource;
import java.util.function.Predicate;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.common.ModConfigSpec;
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
            final Path dir = configDir;
            if (dir == null) {
                throw new UnsupportedOperationException("unit tests have no loader config dir; pass the test's own "
                        + "folder instead, or call TestLoader.useConfigDir first");
            }
            return dir;
        }

        @Override
        public void registerCommonConfig(ModConfigSpec spec, String fileName) {
            REGISTERED_CONFIGS.add(fileName);
        }

        @Override
        public boolean isPoisonDamage(DamageSource source) {
            return poisonDamage.test(source);
        }
    };

    /** What this loader calls its own poison damage: nothing, as on Fabric, until a test says otherwise. */
    private static volatile Predicate<DamageSource> poisonDamage = source -> false;

    /** Install, with {@link LoaderServices#isPoisonDamage} answering {@code isPoison}, as NeoForge's would. */
    public static void usePoisonDamage(Predicate<DamageSource> isPoison) {
        install();
        poisonDamage = isPoison;
    }

    private static volatile @Nullable Path configDir;

    /** Every config file name registered through this loader, in order (TODO.md 85.R-am). */
    public static final List<String> REGISTERED_CONFIGS = new CopyOnWriteArrayList<>();

    /** Install, with {@link LoaderServices#configDir()} answering {@code dir}. */
    public static void useConfigDir(Path dir) {
        install();
        configDir = dir;
    }

    /** Back to failing closed, so a later test class in the same fork cannot reach a folder it never chose. */
    public static void clearConfigDir() {
        configDir = null;
    }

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
