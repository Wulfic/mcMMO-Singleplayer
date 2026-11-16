package com.gmail.nossr50.skills.spears;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.jetbrains.annotations.NotNull;

/**
 * Skewer's line (TODO.md 88.E E.5), MC-free so every rule is unit-tested.
 *
 * <p>A spear's jab and its charge each strike every mob along the attacker's look inside the spear's reach (vanilla's
 * {@code PiercingWeapon#attack} / {@code KineticWeapon#damageEntities}). Skewer carries that line on: it starts at the
 * far side, along the look, of the <b>farthest</b> mob the attack struck and runs {@code range} blocks further. A mob is
 * in it when its box, grown by the spear's own hitbox margin, meets that segment. Skewer takes the eligible ones the
 * attack did not already strike, nearest first, at most {@code max}.
 */
public final class SkewerLine {

    private SkewerLine() {
    }

    /** A point or a direction. */
    public record Vec(double x, double y, double z) {
        double dot(Vec other) {
            return x * other.x + y * other.y + z * other.z;
        }

        Vec plus(Vec other, double times) {
            return new Vec(x + other.x * times, y + other.y * times, z + other.z * times);
        }

        public Vec unit() {
            final double length = Math.sqrt(dot(this));
            return new Vec(x / length, y / length, z / length);
        }
    }

    /** An axis-aligned box, as a mob's bounding box. */
    public record Box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        Box grow(double margin) {
            return new Box(minX - margin, minY - margin, minZ - margin, maxX + margin, maxY + margin, maxZ + margin);
        }

        /** How far along {@code look} (a unit vector) from {@code eye} this box's farthest corner lies. */
        public double farAlong(Vec eye, Vec look) {
            final double x = (look.x() >= 0 ? maxX : minX) - eye.x();
            final double y = (look.y() >= 0 ? maxY : minY) - eye.y();
            final double z = (look.z() >= 0 ? maxZ : minZ) - eye.z();
            return x * look.x() + y * look.y() + z * look.z();
        }

        /**
         * Where along the segment {@code from} → {@code to} (0 at {@code from}, 1 at {@code to}) it first meets this
         * box, or a negative number when it misses it (the slab method; a segment starting inside answers 0).
         */
        double meets(Vec from, Vec to) {
            double enter = 0.0D;
            double exit = 1.0D;
            final double[] start = {from.x(), from.y(), from.z()};
            final double[] step = {to.x() - from.x(), to.y() - from.y(), to.z() - from.z()};
            final double[] low = {minX, minY, minZ};
            final double[] high = {maxX, maxY, maxZ};
            for (int axis = 0; axis < 3; axis++) {
                if (Math.abs(step[axis]) < 1.0E-12D) {
                    if (start[axis] < low[axis] || start[axis] > high[axis]) {
                        return -1.0D;
                    }
                    continue;
                }
                double near = (low[axis] - start[axis]) / step[axis];
                double far = (high[axis] - start[axis]) / step[axis];
                if (near > far) {
                    final double swap = near;
                    near = far;
                    far = swap;
                }
                enter = Math.max(enter, near);
                exit = Math.min(exit, far);
                if (enter > exit) {
                    return -1.0D;
                }
            }
            return enter;
        }
    }

    /**
     * A creature near the line: what to hand back if it is picked, its entity id (to tell a mob the attack already
     * struck), its box, and whether Skewer may strike it at all (a live hostile mob that is not a player or a pet).
     */
    public record Candidate<T>(T handle, int id, Box box, boolean eligible) {
    }

    /** The segment Skewer strikes along: from {@code from} to {@code to}. */
    public record Segment(Vec from, Vec to) {
    }

    /**
     * The segment for an attack that struck {@code struck} (each mob's box at the hit), or {@code null} when it struck
     * nothing: from the far side of the farthest one, along {@code look}, {@code range} blocks on.
     */
    public static Segment segment(@NotNull Vec eye, @NotNull Vec look, @NotNull Collection<Box> struck, double range) {
        if (struck.isEmpty()) {
            return null;
        }
        final Vec unit = look.unit();
        double farthest = Double.NEGATIVE_INFINITY;
        for (Box box : struck) {
            farthest = Math.max(farthest, box.farAlong(eye, unit));
        }
        final Vec from = eye.plus(unit, farthest);
        return new Segment(from, from.plus(unit, range));
    }

    /**
     * The mobs Skewer strikes: of {@code near}, those whose box grown by {@code margin} meets {@code segment}, that
     * are {@link Candidate#eligible} and whose id is not in {@code struckIds}, nearest first along the line, at most
     * {@code max}. An ineligible or already-struck mob is skipped and does not use up a place.
     */
    public static <T> List<T> pick(@NotNull Segment segment, @NotNull Collection<Candidate<T>> near,
            @NotNull Set<Integer> struckIds, double margin, int max) {
        record Hit<T>(T handle, double at) {
        }
        final List<Hit<T>> hits = new ArrayList<>();
        for (Candidate<T> candidate : near) {
            if (!candidate.eligible() || struckIds.contains(candidate.id())) {
                continue;
            }
            final double at = candidate.box().grow(margin).meets(segment.from(), segment.to());
            if (at >= 0.0D) {
                hits.add(new Hit<>(candidate.handle(), at));
            }
        }
        hits.sort(Comparator.comparingDouble(Hit::at));
        final List<T> picked = new ArrayList<>();
        for (int i = 0; i < hits.size() && i < max; i++) {
            picked.add(hits.get(i).handle());
        }
        return picked;
    }
}
