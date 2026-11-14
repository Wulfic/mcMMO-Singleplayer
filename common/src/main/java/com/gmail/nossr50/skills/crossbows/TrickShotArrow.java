package com.gmail.nossr50.skills.crossbows;

/**
 * An arrow that counts its Trick Shot ricochets (TODO.md §87.E8). Implemented on every {@code AbstractArrow} by
 * {@code AbstractArrowTrickShotMixin}, which keeps the count in a field of the arrow itself, so the count lives and
 * dies with the arrow and is never saved: upstream's count was Bukkit metadata, which is not saved either.
 */
public interface TrickShotArrow {

    /** How many times this arrow has ricocheted so far; {@code 0} for an arrow that never has. */
    int mcmmo$trickShotBounces();
}
