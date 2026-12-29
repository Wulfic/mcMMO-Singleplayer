package com.gmail.nossr50.clientsmoke.scenario;

import com.gmail.nossr50.clientsmoke.probe.ProbeRecorder;
import java.util.OptionalDouble;

/**
 * A strike's "before" health, taken where the hit itself reached mcMMO (TODO.md §87 T2), and its "after", taken where
 * the hit landed (§92 M1).
 *
 * <p>{@link Actions#attack} and {@link Ranged} first read the target's health while they wait for a full charge or
 * aim the shot, some ticks before the hit lands. A creature that heals in between makes that reading stale: a horse
 * or camel at 1 health heals 1 in 900 ticks ({@code AbstractHorse.aiStep}), so a kill credited 2 damage and paid
 * twice what the stale 1 predicted (quilt-26.1.2's zombie horse in T2's grid, a camel in 87.C3). The loader's damage
 * forward runs before {@code actuallyHurt} on every loader, so the health it saw is the hit's true "before".
 */
final class Health {

    private Health() {
    }

    /**
     * Server thread, in the poll that saw the hit: replace {@code key.before} with the health at the target's first
     * damage forward numbered above {@code forwardsBefore}, keep the earlier reading as {@code key.polled}, and note
     * the two when they differ. With no forward kept for the target, {@code key.before} stays the polled reading.
     */
    static void atTheHit(ScenarioContext ctx, String key, int entityId, int forwardsBefore) {
        final float polled = ctx.recallFloat(key + ".before");
        ctx.remember(key + ".polled", polled);
        final OptionalDouble atHit = ProbeRecorder.healthAtFirstDamageAfter(entityId, forwardsBefore);
        if (atHit.isEmpty()) {
            return;
        }
        final float before = (float) atHit.getAsDouble();
        ctx.remember(key + ".before", before);
        if (before != polled) {
            ctx.note(String.format("%s: the target had %.2f health when polled and %.2f as the hit landed", key,
                    polled, before));
        }
    }

    /**
     * Server thread, in the poll that saw the hit: {@code key.after} is the health where the target's last
     * {@code actuallyHurt} since {@code forwardsBefore} returned, or {@code polled} when none is kept (a creature that
     * handles its own hits, or a player, whose {@code actuallyHurt} is its own). The poll runs a server tick or more
     * after the hit, and a creature that heals in {@code aiStep} reads high there: an allay at 13 polled 14 and a
     * correct 16 XP read as one health too many (§92 M1, two whole-registry runs, a different victim each time).
     * {@code key.tick} is the server tick of that same hurt, or of the poll when none is kept (§104 M5).
     */
    static void afterTheHit(ScenarioContext ctx, String key, int entityId, int forwardsBefore, float polled) {
        final OptionalDouble atHit = ProbeRecorder.healthAfterLastHurtAfter(entityId, forwardsBefore);
        final float after = atHit.isPresent() ? (float) atHit.getAsDouble() : polled;
        ctx.remember(key + ".after", after);
        ctx.remember(key + ".afterPolled", polled);
        ctx.remember(key + ".tick", ProbeRecorder.tickOfLastHurtAfter(entityId, forwardsBefore)
                .orElse(ctx.server().getTickCount()));
        if (after != polled) {
            ctx.note(String.format("%s: the target had %.2f health as the hit landed and %.2f when polled", key,
                    after, polled));
        }
    }
}
