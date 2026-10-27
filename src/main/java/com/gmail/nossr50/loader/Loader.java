package com.gmail.nossr50.loader;

import java.util.Objects;
import org.jetbrains.annotations.VisibleForTesting;

/**
 * The loader mcMMO is running on. The loader's entrypoint installs its implementations here before
 * anything else of mcMMO's runs; common code reads them back.
 *
 * <p>Installing the same instances again is a no-op, so a test fixture can install from more than one
 * test class. Installing different ones throws: two entrypoints ran, or a test mixed fixtures.
 */
public final class Loader {

    private static volatile LoaderServices services;
    private static volatile EntityData entityData;

    private Loader() {
    }

    public static synchronized void install(LoaderServices newServices, EntityData newEntityData) {
        Objects.requireNonNull(newServices, "services");
        Objects.requireNonNull(newEntityData, "entityData");
        if (services != null && (services != newServices || entityData != newEntityData)) {
            throw new IllegalStateException("a loader is already installed (" + services.name()
                    + "); two entrypoints ran, or a test installed a second fixture");
        }
        services = newServices;
        entityData = newEntityData;
    }

    public static LoaderServices services() {
        final LoaderServices installed = services;
        if (installed == null) {
            throw notInstalled();
        }
        return installed;
    }

    public static EntityData entityData() {
        final EntityData installed = entityData;
        if (installed == null) {
            throw notInstalled();
        }
        return installed;
    }

    /**
     * Forget the installed loader, so {@code LoaderTest} can exercise {@link #install} from a clean
     * state. Nothing in the mod calls this; a test fixture reinstalls on its next use.
     */
    @VisibleForTesting
    static synchronized void uninstall() {
        services = null;
        entityData = null;
    }

    private static IllegalStateException notInstalled() {
        return new IllegalStateException("no loader installed: mcMMO's loader entrypoint has not run");
    }
}
