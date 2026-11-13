package com.gmail.nossr50.mc.listeners;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link GlideListener}: Flying's elytra perks scale the tick's STEP by factors the server thread published (owner
 * ruling 22, TODO.md §87.E5, E5-M1 / E5-M2). The in-game half, that the step and not the stored velocity is what
 * moves, is gate 15's {@code flying.glide.step}.
 *
 * <p>Runs under the {@code fabric-loader-junit} registry harness because mocking a {@link Player} loads the entity
 * class hierarchy.
 */
class GlideListenerTest {

    private static final double EPSILON = 1e-12;

    @BeforeAll
    static void bootstrapRegistries() {
        com.gmail.nossr50.util.McTestRegistries.bootstrap();
    }

    @AfterEach
    void forgetEveryone() {
        GlideListener.clear();
    }

    private static Player player(UUID uuid) {
        final Player player = mock(Player.class);
        when(player.getUUID()).thenReturn(uuid);
        return player;
    }

    // --- the math ---------------------------------------------------------------------------------------------------

    @Test
    void forwardScalesTheHorizontalAndGlideTheDownwardStep() {
        final Vec3 scaled = GlideListener.scale(new Vec3(1.0, -0.4, 2.0), 0.15, 0.5);

        assertEquals(1.15, scaled.x, EPSILON);
        assertEquals(-0.2, scaled.y, EPSILON);
        assertEquals(2.3, scaled.z, EPSILON);
    }

    @Test
    void anUpwardStepIsNeverShortenedOrLengthened() {
        // "Descend slower", not "climb on a thermal": a rising step is vanilla's.
        assertEquals(0.3, GlideListener.scale(new Vec3(1.0, 0.3, 0.0), 0.15, 0.5).y, EPSILON);
    }

    @Test
    void nothingToApplyHandsBackTheSameStep() {
        final Vec3 step = new Vec3(1.0, -0.4, 2.0);

        assertSame(step, GlideListener.scale(step, 0.0, 0.0));
    }

    // --- the published factors --------------------------------------------------------------------------------------

    @Test
    void aPlayerGlidesByTheFactorsPublishedForThem() {
        final UUID uuid = UUID.randomUUID();
        GlideListener.publish(uuid, 0.15, 0.5);

        final Vec3 scaled = GlideListener.scaleGlideStep(player(uuid), new Vec3(1.0, -0.4, 0.0));

        assertEquals(1.15, scaled.x, EPSILON);
        assertEquals(-0.2, scaled.y, EPSILON);
    }

    @Test
    void aPlayerWithNothingPublishedGlidesAsVanilla() {
        final Vec3 step = new Vec3(1.0, -0.4, 0.0);
        GlideListener.publish(UUID.randomUUID(), 0.15, 0.5);

        assertSame(step, GlideListener.scaleGlideStep(player(UUID.randomUUID()), step));
    }

    @Test
    void aMobIsNeverScaled() {
        final Vec3 step = new Vec3(1.0, -0.4, 0.0);

        assertSame(step, GlideListener.scaleGlideStep(mock(Chicken.class), step));
    }

    @Test
    void publishingNothingToApplyRemovesTheEntry() {
        final UUID uuid = UUID.randomUUID();
        GlideListener.publish(uuid, 0.15, 0.0);
        GlideListener.publish(uuid, 0.0, 0.0);

        assertNull(GlideListener.published(uuid));
    }

    @Test
    void forgetAndClearDropTheFactors() {
        final UUID one = UUID.randomUUID();
        final UUID two = UUID.randomUUID();
        GlideListener.publish(one, 0.1, 0.1);
        GlideListener.publish(two, 0.1, 0.1);

        GlideListener.forget(one);
        assertNull(GlideListener.published(one));
        assertEquals(new GlideListener.GlideFactors(0.1, 0.1), GlideListener.published(two));

        GlideListener.clear();
        assertNull(GlideListener.published(two));
    }

    @Test
    void anUnchangedPublishKeepsTheSameEntry() {
        final UUID uuid = UUID.randomUUID();
        GlideListener.publish(uuid, 0.15, 0.5);
        final GlideListener.GlideFactors first = GlideListener.published(uuid);

        GlideListener.publish(uuid, 0.15, 0.5);

        // Written only on change: the steady state is a lookup, not a put, every tick for every player.
        assertSame(first, GlideListener.published(uuid));
    }
}
