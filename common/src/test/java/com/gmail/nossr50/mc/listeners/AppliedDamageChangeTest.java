package com.gmail.nossr50.mc.listeners;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import com.gmail.nossr50.util.McTestRegistries;
import net.minecraft.world.entity.LivingEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The hand-off NeoForge needs (TODO.md §87.C3): NeoForge discards the damage seam's return value, so the common mixin
 * records mcMMO's change and NeoForge's {@code LivingDamageEvent.Pre} listener takes it. A change must reach exactly
 * the entity it was made for, exactly once: a stale or misdirected one would add damage to the wrong hit.
 */
class AppliedDamageChangeTest {

    @BeforeAll
    static void bootstrapRegistries() {
        McTestRegistries.bootstrap();
    }

    private final LivingEntity hit = mock(LivingEntity.class);
    private final LivingEntity other = mock(LivingEntity.class);

    @AfterEach
    void clear() {
        EntityDamageListener.takeAppliedDamageChange(hit);
    }

    @Test
    void aRecordedChangeIsTakenOnceByItsOwnEntity() {
        EntityDamageListener.recordAppliedDamageChange(hit, 2.5F);

        assertEquals(2.5F, EntityDamageListener.takeAppliedDamageChange(hit));
        assertEquals(0.0F, EntityDamageListener.takeAppliedDamageChange(hit), "a change was handed over twice");
    }

    @Test
    void aReductionIsHandedOverToo() {
        // Roll and Dodge reduce: the change is negative, and NeoForge must apply it just the same.
        EntityDamageListener.recordAppliedDamageChange(hit, -3.0F);

        assertEquals(-3.0F, EntityDamageListener.takeAppliedDamageChange(hit));
    }

    @Test
    void anotherEntityNeverGetsItAndItIsGoneAfterwards() {
        EntityDamageListener.recordAppliedDamageChange(hit, 2.5F);

        assertEquals(0.0F, EntityDamageListener.takeAppliedDamageChange(other));
        assertEquals(0.0F, EntityDamageListener.takeAppliedDamageChange(hit), "a misdirected take left it behind");
    }

    @Test
    void anUnchangedHitClearsAnEarlierChange() {
        // A hit mcMMO left alone records 0; a change left over from an earlier hit must not ride on it.
        EntityDamageListener.recordAppliedDamageChange(hit, 2.5F);
        EntityDamageListener.recordAppliedDamageChange(hit, 0.0F);

        assertEquals(0.0F, EntityDamageListener.takeAppliedDamageChange(hit));
    }
}
