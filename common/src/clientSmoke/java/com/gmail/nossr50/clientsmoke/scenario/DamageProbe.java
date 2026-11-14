package com.gmail.nossr50.clientsmoke.scenario;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.entity.LivingEntity;

/**
 * What mcMMO's damage seam did to the last hit on each creature (TODO.md §87.E8): the figure vanilla handed
 * {@code EntityDamageListener#onModifyAppliedDamage} and the figure it returned, recorded by
 * {@code DamageForwardProbeMixin}. An arrow's damage is random (a crit adds a random amount, the spread moves its speed),
 * so a ranged bonus cannot be scored as "the same shot one level below"; it is scored exactly as {@code out} against
 * {@code in}. Keyed by entity id, because the seam re-enters for other creatures (an AoE, Thorny Skin) inside one call.
 * Server thread only. Probe jars only.
 */
public final class DamageProbe {

    /** {@code [in, out]}; {@code out} is NaN until the seam returns (it never does under the unhooked control). */
    private static final Map<Integer, float[]> LAST = new HashMap<>();

    private DamageProbe() {
    }

    /** {@code DamageForwardProbeMixin}, at the seam's HEAD. */
    public static void entered(LivingEntity entity, float amount) {
        LAST.put(entity.getId(), new float[] {amount, Float.NaN});
    }

    /** {@code DamageForwardProbeMixin}, at each of the seam's returns. */
    public static void returned(LivingEntity entity, float result) {
        final float[] record = LAST.get(entity.getId());
        if (record != null) {
            record[1] = result;
        }
    }

    static void reset() {
        LAST.clear();
    }

    /** The last hit on {@code entity}: {@code [in, out]}, or null when the seam never saw one. */
    static float[] last(LivingEntity entity) {
        final float[] record = LAST.get(entity.getId());
        return record == null ? null : record.clone();
    }
}
