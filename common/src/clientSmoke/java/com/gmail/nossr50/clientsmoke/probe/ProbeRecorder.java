package com.gmail.nossr50.clientsmoke.probe;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * How many times each forward and each common handler has run in this JVM. The probe's steps read a count
 * before and after they act, so a step passes only on what IT caused.
 */
public final class ProbeRecorder {

    private static final Map<String, AtomicInteger> COUNTS = new ConcurrentHashMap<>();

    private ProbeRecorder() {
    }

    public static void record(String name) {
        COUNTS.computeIfAbsent(name, key -> new AtomicInteger()).incrementAndGet();
    }

    public static int count(String name) {
        final AtomicInteger count = COUNTS.get(name);
        return count == null ? 0 : count.get();
    }
}
