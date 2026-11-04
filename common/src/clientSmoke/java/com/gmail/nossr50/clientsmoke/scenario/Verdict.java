package com.gmail.nossr50.clientsmoke.scenario;

/**
 * A scenario's outcome, and the two ways a step ends one early (TODO.md §87.A decision 3).
 *
 * <ul>
 *   <li>{@link Kind#FAIL}: mcMMO heard the action and did the wrong thing, or nothing.</li>
 *   <li>{@link Kind#INCONCLUSIVE}: the action was never shown to happen (the forward never reached mcMMO, the block
 *       never broke, the config makes the case unreachable). Never a pass: the scenario proved nothing.</li>
 * </ul>
 */
public final class Verdict {

    public enum Kind { PASS, FAIL, INCONCLUSIVE }

    /** mcMMO heard the action and the effect is wrong. */
    public static final class Failed extends RuntimeException {
        Failed(String why) {
            super(why, null, false, false);
        }
    }

    /** The action under test was not shown to happen, so nothing about mcMMO was measured. */
    public static final class Inconclusive extends RuntimeException {
        Inconclusive(String why) {
            super(why, null, false, false);
        }
    }

    /**
     * One item of a sweep ({@link Step#each}) that cannot be tested in this world, for a reason the item states (a
     * block that cannot stand alone). It never fails or passes the scenario: the PASS line lists every one.
     */
    public static final class Skip extends RuntimeException {
        Skip(String why) {
            super(why, null, false, false);
        }
    }

    private Verdict() {
    }

    /** A sweep item that cannot be tested here: skipped, and listed in the scenario's PASS line. */
    public static void testableOnlyIf(boolean condition, String why) {
        if (!condition) {
            throw new Skip(why);
        }
    }

    /** An assertion about mcMMO's effect: FAIL when it does not hold. */
    public static void check(boolean condition, String why) {
        if (!condition) {
            throw new Failed(why);
        }
    }

    /** A precondition of the measurement: INCONCLUSIVE when it does not hold. */
    public static void require(boolean condition, String why) {
        if (!condition) {
            throw new Inconclusive(why);
        }
    }

    static RuntimeException of(Kind kind, String why) {
        return kind == Kind.FAIL ? new Failed(why) : new Inconclusive(why);
    }
}
