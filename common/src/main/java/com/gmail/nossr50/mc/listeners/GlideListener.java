package com.gmail.nossr50.mc.listeners;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/**
 * Flying's elytra perks, split out of {@link com.gmail.nossr50.mc.mixin.LivingEntityGlideMixin} so the mixin stays a
 * one-line seam: <b>Fleet Footed (air)</b> lengthens each tick's horizontal step and <b>Glide</b> shortens each tick's
 * downward step.
 *
 * <p>⚠️ <b>The STEP, never the velocity (owner ruling 22, TODO.md §87.E5, E5-M1).</b> Until 2026-11-12 both scaled the
 * velocity {@code updateFallFlyingMovement} returns, which {@code travelFallFlying} stores and reads back the next tick,
 * so the factor compounded: ×1.15 a tick against vanilla's 0.99 drag is unbounded speed from Flying 68, and Glide's cut
 * compounded into a near-hover. Scaling only the vector handed to {@code move} leaves vanilla's momentum exactly
 * vanilla's, so the player moves 15 % farther and drops 50 % less <em>per tick</em> and nothing feeds back.
 *
 * <p><b>Both logical sides run the mixin</b>, because a player's own client simulates its flight and the server never
 * sends a player their own velocity. ⚠️ So the handler must not touch mcMMO's rank or profile state: that is the client
 * thread, and {@code RankUtils}' cache is a plain {@code HashMap} (E5-M2). The server tick sweep
 * ({@link PlayerMovementTracker}) works the two factors out and {@link #publish}es them; the handler only reads this
 * concurrent map, so both sides apply the same numbers for the cost of a hash lookup. Snow Walker's pattern.
 */
public final class GlideListener {

    /** One player's published elytra factors; absent when neither perk applies. */
    record GlideFactors(double forwardBonus, double descentReduction) {
    }

    private static final Map<UUID, GlideFactors> PUBLISHED = new ConcurrentHashMap<>();

    private GlideListener() {
    }

    /**
     * Server thread: the factors {@code uuid}'s glide applies from now on. Written only when they change, so the steady
     * state is one lookup per player per tick; a pair with nothing to apply removes the entry.
     *
     * @param forwardBonus     Fleet Footed (air): the fraction added to each tick's horizontal step
     * @param descentReduction Glide: the fraction taken off each tick's downward step
     */
    public static void publish(@NotNull UUID uuid, double forwardBonus, double descentReduction) {
        if (forwardBonus <= 0 && descentReduction <= 0) {
            PUBLISHED.remove(uuid);
            return;
        }
        final GlideFactors factors = new GlideFactors(Math.max(0, forwardBonus), Math.max(0, descentReduction));
        if (!factors.equals(PUBLISHED.get(uuid))) {
            PUBLISHED.put(uuid, factors);
        }
    }

    /** A player's factors dropped (disconnect). */
    public static void forget(@NotNull UUID uuid) {
        PUBLISHED.remove(uuid);
    }

    /** Every player's factors dropped (server stop). */
    public static void clear() {
        PUBLISHED.clear();
    }

    /**
     * Either side: the step {@code entity} takes this tick, with its published elytra perks applied.
     *
     * @param entity the gliding entity; mobs glide too, and have no mcMMO data
     * @param step   the vector vanilla is about to {@code move} by (its stored velocity)
     * @return the scaled step, or {@code step} itself when nothing applies
     */
    public static @NotNull Vec3 scaleGlideStep(@NotNull LivingEntity entity, @NotNull Vec3 step) {
        if (!(entity instanceof Player)) {
            return step;
        }
        final GlideFactors factors = PUBLISHED.get(entity.getUUID());
        return factors == null ? step : scale(step, factors.forwardBonus(), factors.descentReduction());
    }

    /**
     * The pure math: x and z × {@code 1 + forwardBonus}; y × {@code 1 - descentReduction} only while it is downward.
     * Upward motion is never scaled: the sub-skill is "descend slower", not "climb on a thermal".
     *
     * @return the scaled step, or {@code step} itself when both factors are 0
     */
    static @NotNull Vec3 scale(@NotNull Vec3 step, double forwardBonus, double descentReduction) {
        if (forwardBonus <= 0 && descentReduction <= 0) {
            return step;
        }
        final double forward = 1.0 + Math.max(0, forwardBonus);
        final double y = step.y < 0 ? step.y * (1.0 - Math.max(0, descentReduction)) : step.y;
        return new Vec3(step.x * forward, y, step.z * forward);
    }

    /** Test seam: the factors published for {@code uuid}, or {@code null}. */
    static GlideFactors published(@NotNull UUID uuid) {
        return PUBLISHED.get(uuid);
    }
}
