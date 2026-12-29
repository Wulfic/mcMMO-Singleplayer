package com.gmail.nossr50.clientsmoke.scenario;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;

/**
 * Every lightning bolt the level accepted since the last {@link #reset} (TODO.md §104 M5). A Tempest bolt lives 20 server
 * ticks, and a slow client looked for it after that: {@code tridents.tempest} then said 0 bolts for one that had stood.
 * Fed by {@code LightningProbeMixin}, server thread. Probe jars only.
 */
public final class Lightning {

    /** {@code bolt}, where it stood as the level accepted it, and on which server tick. */
    record Called(LightningBolt bolt, Vec3 at, int tick) {

        @Override
        public String toString() {
            return "a bolt at " + at + " on tick " + tick;
        }
    }

    private static final List<Called> CALLED = new CopyOnWriteArrayList<>();

    private Lightning() {
    }

    public static void accepted(LightningBolt bolt, int tick) {
        CALLED.add(new Called(bolt, bolt.position(), tick));
    }

    static void reset() {
        CALLED.clear();
    }

    static List<Called> called() {
        return List.copyOf(CALLED);
    }
}
