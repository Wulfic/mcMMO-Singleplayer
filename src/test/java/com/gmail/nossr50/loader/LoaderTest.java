package com.gmail.nossr50.loader;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The install-once rule of {@link Loader}. Two loader entrypoints in one game, or a test that mixes
 * fixtures, must fail at install with a message, not run with whichever installed last.
 */
class LoaderTest {

    @BeforeEach
    @AfterEach
    void forgetTheInstalledLoader() {
        // Other test classes in this fork reinstall TestLoader on their next use.
        Loader.uninstall();
    }

    private static LoaderServices services(String name) {
        final LoaderServices services = mock(LoaderServices.class);
        when(services.name()).thenReturn(name);
        return services;
    }

    @Test
    void readingBeforeInstallThrowsAndSaysWhy() {
        final IllegalStateException services = assertThrows(IllegalStateException.class,
                Loader::services);
        assertTrue(services.getMessage().contains("no loader installed"), services.getMessage());
        assertThrows(IllegalStateException.class, Loader::entityData);
    }

    @Test
    void installedInstancesAreWhatCommonCodeReads() {
        final LoaderServices services = services("Fabric");
        final EntityData entityData = mock(EntityData.class);

        Loader.install(services, entityData);

        assertSame(services, Loader.services());
        assertSame(entityData, Loader.entityData());
    }

    @Test
    void installingTheSameInstancesAgainIsANoOp() {
        final LoaderServices services = services("Fabric");
        final EntityData entityData = mock(EntityData.class);
        Loader.install(services, entityData);

        Loader.install(services, entityData);

        assertSame(services, Loader.services());
    }

    @Test
    void aSecondLoaderIsRefusedAndTheFirstStaysInstalled() {
        final LoaderServices fabric = services("Fabric");
        final EntityData fabricData = mock(EntityData.class);
        Loader.install(fabric, fabricData);

        final IllegalStateException refused = assertThrows(IllegalStateException.class,
                () -> Loader.install(services("NeoForge"), mock(EntityData.class)));
        assertTrue(refused.getMessage().contains("Fabric"), refused.getMessage());
        assertThrows(IllegalStateException.class,
                () -> Loader.install(fabric, mock(EntityData.class)),
                "the same services with a different EntityData is a second fixture too");

        assertSame(fabric, Loader.services());
        assertSame(fabricData, Loader.entityData());
    }

    @Test
    void nullsAreRefused() {
        assertThrows(NullPointerException.class, () -> Loader.install(null, mock(EntityData.class)));
        assertThrows(NullPointerException.class, () -> Loader.install(services("Fabric"), null));
    }
}
