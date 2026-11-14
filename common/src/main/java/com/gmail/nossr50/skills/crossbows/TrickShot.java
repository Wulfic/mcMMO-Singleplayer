package com.gmail.nossr50.skills.crossbows;

/**
 * Trick Shot's geometry, Minecraft-free (TODO.md §87.E8): upstream's ricochet ({@code CrossbowsManager
 * #spawnReflectedArrow}) as plain arithmetic, so it is unit-tested without a world. The mixin that applies it is
 * {@code AbstractArrowTrickShotMixin}; the gate that decides whether it applies is
 * {@link CrossbowsManager#canTrickShot}.
 *
 * <p>Upstream's Bukkit {@code Vector} calls mutate in place ({@code normal.multiply(...)} rewrites {@code normal}, and
 * {@code subtract} rewrites the velocity), so its angle check reads the <em>reflected</em> velocity against
 * {@code -2(v.n)n}. Worked through, that is the same number as the angle between the <em>incoming</em> velocity and the
 * face's inward normal, which is what {@link #incidenceAngle} measures, written so it can be read.
 */
public final class TrickShot {

    /**
     * Upstream relaunches the reflected arrow with {@code World#spawnArrow(origin, direction, 1, 1)}: one block a
     * tick, spread 1 (owner ruling 35). A crossbow looses its bolt at 3.15, so a ricochet strikes for about a third of
     * a direct hit before Powered Shot.
     */
    public static final float RELAUNCH_SPEED = 1.0F;
    public static final float RELAUNCH_SPREAD = 1.0F;

    /**
     * The first bounce wants a glancing hit: the arrow's travel must be at least 45 degrees off the face's inward
     * normal. A hit nearer head-on than that sticks, as an arrow does. Later bounces are not checked (upstream).
     */
    public static final double MIN_FIRST_ANGLE = Math.PI / 4.0D;

    private TrickShot() {
    }

    /**
     * The angle, in radians, between the arrow's travel {@code v} and the inward normal {@code -n} of the face it hit
     * (Bukkit's {@code Vector#angle}: the clamped arc cosine). {@code 0} is head-on, near {@code pi/2} a graze.
     *
     * @return the angle, or NaN when either vector has no length (nothing to measure, so never a bounce)
     */
    public static double incidenceAngle(double vx, double vy, double vz, double nx, double ny, double nz) {
        final double lengths = Math.sqrt(vx * vx + vy * vy + vz * vz) * Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (lengths == 0.0D) {
            return Double.NaN;
        }
        final double cos = -(vx * nx + vy * ny + vz * nz) / lengths;
        return Math.acos(Math.max(-1.0D, Math.min(1.0D, cos)));
    }

    /**
     * {@code v} reflected off the face with unit normal {@code n}: {@code v - 2(v.n)n}. The speed is kept; the relaunch
     * sets its own ({@link #RELAUNCH_SPEED}).
     *
     * @throws IllegalArgumentException when {@code n} has no length (a hit with no face cannot be reflected)
     */
    public static double[] reflect(double vx, double vy, double vz, double nx, double ny, double nz) {
        if (nx == 0.0D && ny == 0.0D && nz == 0.0D) {
            throw new IllegalArgumentException("a ricochet needs the face's normal; got (0, 0, 0)");
        }
        final double twiceDot = 2.0D * (vx * nx + vy * ny + vz * nz);
        return new double[] {vx - twiceDot * nx, vy - twiceDot * ny, vz - twiceDot * nz};
    }
}
