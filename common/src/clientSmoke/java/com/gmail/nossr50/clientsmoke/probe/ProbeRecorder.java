package com.gmail.nossr50.clientsmoke.probe;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * How many times each forward and each common handler has run in this JVM. The probe's steps read a count
 * before and after they act, so a step passes only on what IT caused.
 */
public final class ProbeRecorder {

    private static final Map<String, AtomicInteger> COUNTS = new ConcurrentHashMap<>();
    /** How many damage forwards {@link #recordDamage} keeps; a scenario reads its hit's within a few ticks. */
    static final int DAMAGE_HISTORY = 256;
    /** {forward number, entity id, health} for each recent damage forward, oldest first. */
    private static final Deque<double[]> DAMAGES = new ArrayDeque<>();

    private ProbeRecorder() {
    }

    public static void record(String name) {
        COUNTS.computeIfAbsent(name, key -> new AtomicInteger()).incrementAndGet();
    }

    /**
     * The victim's health as its damage forward reached mcMMO: before the hit, on every loader (Fabric API's
     * {@code ALLOW_DAMAGE}, NeoForge's incoming-damage event and Forge's mixin all fire before {@code isSleeping()}
     * in {@code hurtServer}, ahead of {@code actuallyHurt}). Call right after {@code record("allowDamage")}.
     */
    public static synchronized void recordDamage(int entityId, float health) {
        DAMAGES.addLast(new double[] {count("allowDamage"), entityId, health});
        while (DAMAGES.size() > DAMAGE_HISTORY) {
            DAMAGES.removeFirst();
        }
    }

    /**
     * {@code entityId}'s health at its first damage forward numbered above {@code forwardsBefore} (a count read before
     * the strike), or empty when none is kept. TODO.md §87 T2: a scenario's health read before a swing went stale when
     * a horse healed 1 in the ticks before the hit landed ({@code AbstractHorse.aiStep}, 1 in 900 a tick).
     */
    public static synchronized OptionalDouble healthAtFirstDamageAfter(int entityId, int forwardsBefore) {
        for (double[] damage : DAMAGES) {
            if (damage[0] > forwardsBefore && damage[1] == entityId) {
                return OptionalDouble.of(damage[2]);
            }
        }
        return OptionalDouble.empty();
    }

    public static int count(String name) {
        final AtomicInteger count = COUNTS.get(name);
        return count == null ? 0 : count.get();
    }
}
