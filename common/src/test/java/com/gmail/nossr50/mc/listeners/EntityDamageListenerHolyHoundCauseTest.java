package com.gmail.nossr50.mc.listeners;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.gmail.nossr50.loader.TestLoader;
import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Which hits Holy Hound heals back (TODO.md §87.E6a). Gate 15 on NeoForge 26.3 found the Poison effect's damage there is
 * {@code neoforge:poison}, not vanilla's {@code minecraft:magic}, so a wolf at Holy Hound's unlock still lost every
 * poison hit on NeoForge. The predicate now asks the loader for its own poison type
 * ({@code LoaderServices#isPoisonDamage}); NeoForge's answer itself is proven in game, on every NeoForge cell.
 */
class EntityDamageListenerHolyHoundCauseTest {

    @AfterEach
    void plainLoader() {
        TestLoader.usePoisonDamage(source -> false);
    }

    /** A damage source of exactly {@code type} ({@code null}: of no vanilla type, as a loader's own type is). */
    private static DamageSource of(@Nullable ResourceKey<DamageType> type) {
        final DamageSource source = mock(DamageSource.class);
        when(source.is(any(ResourceKey.class))).thenAnswer(call -> type != null && type.equals(call.getArgument(0)));
        return source;
    }

    @Test
    void vanillasMagicIndirectMagicAndWitherAreHealedBack() {
        TestLoader.usePoisonDamage(source -> false);
        for (ResourceKey<DamageType> type : List.of(DamageTypes.MAGIC, DamageTypes.INDIRECT_MAGIC, DamageTypes.WITHER)) {
            assertTrue(EntityDamageListener.isHolyHoundCause(of(type)), type + " is a Holy Hound cause");
        }
    }

    @Test
    void aLoadersOwnPoisonTypeIsHealedBackToo() {
        final DamageSource neoForgePoison = of(null);
        TestLoader.usePoisonDamage(source -> source == neoForgePoison);
        assertTrue(EntityDamageListener.isHolyHoundCause(neoForgePoison), "the loader's poison damage (neoforge:poison "
                + "on NeoForge) must be a Holy Hound cause, as vanilla's magic poison is");
    }

    @Test
    void anythingElseIsNot() {
        TestLoader.usePoisonDamage(source -> false);
        for (ResourceKey<DamageType> type : List.of(DamageTypes.MOB_ATTACK, DamageTypes.ON_FIRE, DamageTypes.FALL)) {
            assertFalse(EntityDamageListener.isHolyHoundCause(of(type)), type + " is not a Holy Hound cause");
        }
        assertFalse(EntityDamageListener.isHolyHoundCause(of(null)), "a type nobody named is not a Holy Hound cause");
    }
}
