package com.gmail.nossr50.clientsmoke.probe;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalInt;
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
    /** {forward number, entity id, health, server tick} for each recent return from {@code actuallyHurt}, oldest first. */
    private static final Deque<double[]> HURTS = new ArrayDeque<>();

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

    /**
     * The victim's health as {@code LivingEntity.actuallyHurt} returns: where the hit landed, before any later tick can
     * heal it. Tagged with the damage forward count at that moment, which on every loader already counts the hit's own
     * forward (it fires before {@code actuallyHurt}, see {@link #recordDamage}). {@code HitHealthProbeMixin}, server
     * thread.
     */
    public static synchronized void recordHurt(int entityId, float health, int tick) {
        HURTS.addLast(new double[] {count("allowDamage"), entityId, health, tick});
        while (HURTS.size() > DAMAGE_HISTORY) {
            HURTS.removeFirst();
        }
    }

    /**
     * {@code entityId}'s health where its LAST {@code actuallyHurt} tagged above {@code forwardsBefore} returned (a
     * count read before the strike), or empty when none is kept. The last, not the first: a hit mcMMO adds to in the
     * same handling (a second hurt on the same creature) ends where the last one left it. TODO.md §92 M1: a health
     * polled a tick after the hit read 1 high when the creature healed in between (an allay heals 1 every 10 ticks,
     * {@code AbstractHorse} 1 in 900 a tick), and a correct payment read as one health too many.
     */
    public static synchronized OptionalDouble healthAfterLastHurtAfter(int entityId, int forwardsBefore) {
        final double[] last = lastHurtAfter(entityId, forwardsBefore);
        return last == null ? OptionalDouble.empty() : OptionalDouble.of(last[2]);
    }

    /** The server tick of that same hurt: when the hit landed, not when a scenario got round to reading it. */
    public static synchronized OptionalInt tickOfLastHurtAfter(int entityId, int forwardsBefore) {
        final double[] last = lastHurtAfter(entityId, forwardsBefore);
        return last == null ? OptionalInt.empty() : OptionalInt.of((int) last[3]);
    }

    private static double[] lastHurtAfter(int entityId, int forwardsBefore) {
        double[] last = null;
        for (double[] hurt : HURTS) {
            if (hurt[0] > forwardsBefore && hurt[1] == entityId) {
                last = hurt;
            }
        }
        return last;
    }

    public static int count(String name) {
        final AtomicInteger count = COUNTS.get(name);
        return count == null ? 0 : count.get();
    }
}
