package com.gmail.nossr50.clientsmoke.scenario;

/**
 * Travel XP held at zero for a scenario that scores a level-scaled movement perk (TODO.md §87.E5a). A glide or a swim
 * pays its own skill, and at Flying or Swimming 0 that pay reached level 1, which unlocks Fleet Footed mid-round (smoke
 * 2): the factor being scored moved under the scenario. {@code ControlMovementProbeMixin} honours this switch exactly as
 * it honours the control; the reset turns it off before every scenario.
 */
public final class TravelXp {

    private static volatile boolean frozen;

    private TravelXp() {
    }

    /** Whether travel pays nothing right now. Read on the server thread by the probe mixin. */
    public static boolean frozen() {
        return frozen;
    }

    static void freeze(boolean freeze) {
        frozen = freeze;
    }
}
