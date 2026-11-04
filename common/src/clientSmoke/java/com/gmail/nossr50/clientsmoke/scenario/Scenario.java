package com.gmail.nossr50.clientsmoke.scenario;

import java.util.List;

/**
 * One in-game feature check (TODO.md §87): its id, what proves its converse, how long it may take, and its steps. The
 * runner resets the player, moves them to the scenario's arena and waits for the client to be in SURVIVAL before the
 * first step.
 *
 * @param id           {@code <skill>.<feature>[.<variant>]}, unique; the result file and the script name it
 * @param converse     what shows the effect is mcMMO's and not the world's: {@code "twin <id>"} for a registered
 *                     scenario whose effect must be absent, else the refusal this scenario checks inside itself. Every
 *                     scenario is also run under the unhooked control (decision 5), where it must FAIL
 * @param timeoutTicks start to verdict; a sweep over every configured block takes minutes
 * @param steps        in order, built fresh for this run
 */
public record Scenario(String id, String converse, int timeoutTicks, List<Step> steps) {

    public static final String TWIN = "twin ";
    /** One action and its checks. */
    public static final int DEFAULT_TIMEOUT_TICKS = 20 * 120;

    public Scenario {
        steps = List.copyOf(steps);
    }

    public Scenario(String id, String converse, List<Step> steps) {
        this(id, converse, DEFAULT_TIMEOUT_TICKS, steps);
    }
}
