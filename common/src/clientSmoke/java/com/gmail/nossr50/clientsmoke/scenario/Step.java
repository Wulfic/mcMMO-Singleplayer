package com.gmail.nossr50.clientsmoke.scenario;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

/**
 * One step of a scenario, ticked on the client thread until it is done. A step that acts on the world posts its work
 * to the integrated server's thread and finishes once that ran, so a scenario reads mcMMO's state where mcMMO writes
 * it (TODO.md §87.A M4). Steps hold their own progress: a scenario is built fresh for each run.
 */
public interface Step {

    /** Client thread, once per tick until it returns true. Throws to end the scenario with a verdict. */
    boolean tick(ScenarioContext ctx);

    /** What this step does, for the verdict line when it is the one that ended the scenario. */
    String what();

    /** Run {@code action} once on the server thread. */
    static Step server(String what, Consumer<ScenarioContext> action) {
        return new ServerStep(what, ctx -> {
            action.accept(ctx);
            return true;
        }, 1, Verdict.Kind.FAIL, () -> "");
    }

    /**
     * Poll {@code condition} on the server thread once per tick until it holds; after {@code timeoutTicks} the
     * scenario ends as {@code onTimeout}.
     */
    static Step untilServer(String what, Predicate<ScenarioContext> condition, int timeoutTicks,
            Verdict.Kind onTimeout) {
        return new ServerStep(what, condition, timeoutTicks, onTimeout, () -> "");
    }

    /** As above, with {@code detail} (what the condition last saw) added to the timeout's message. */
    static Step untilServer(String what, Predicate<ScenarioContext> condition, int timeoutTicks,
            Verdict.Kind onTimeout, Supplier<String> detail) {
        return new ServerStep(what, condition, timeoutTicks, onTimeout, detail);
    }

    /**
     * As {@link #untilServer}, but {@code condition} runs at the end of every server tick ({@link ServerTicks}) and
     * {@code timeoutTicks} counts server ticks: for a condition that must see each tick, or the very tick it turned.
     */
    static Step everyServerTick(String what, Predicate<ScenarioContext> condition, int timeoutTicks,
            Verdict.Kind onTimeout, Supplier<String> detail) {
        return new Step() {
            private boolean added;
            private int ticks;
            private volatile boolean satisfied;
            private volatile RuntimeException thrown;

            @Override
            public boolean tick(ScenarioContext ctx) {
                if (!added) {
                    added = true;
                    ServerTicks.add(tick -> sample(ctx));
                }
                if (thrown != null) {
                    throw thrown;
                }
                return satisfied;
            }

            private boolean sample(ScenarioContext ctx) {
                try {
                    if (condition.test(ctx)) {
                        satisfied = true;
                        return true;
                    }
                } catch (Verdict.Failed | Verdict.Inconclusive | Verdict.Skip e) {
                    thrown = e;
                    return true;
                } catch (RuntimeException e) {
                    ScenarioRunner.LOGGER.error("mcMMO scenarios: '{}' threw on the server thread", what, e);
                    thrown = new Verdict.Failed(what + " threw " + e);
                    return true;
                }
                if (++ticks >= timeoutTicks) {
                    final String seen = detail.get();
                    thrown = Verdict.of(onTimeout, what + ": not within " + timeoutTicks + " server ticks"
                            + (seen.isEmpty() ? "" : " (" + seen + ")"));
                    return true;
                }
                return false;
            }

            @Override
            public String what() {
                return what;
            }
        };
    }

    /** Run {@code action} once on the client thread (sending a packet, as the player's input does). */
    static Step client(String what, Consumer<ScenarioContext> action) {
        return new Step() {
            @Override
            public boolean tick(ScenarioContext ctx) {
                action.accept(ctx);
                return true;
            }

            @Override
            public String what() {
                return what;
            }
        };
    }

    /** Poll {@code condition} on the client thread; after {@code timeoutTicks} the scenario ends as {@code onTimeout}. */
    static Step untilClient(String what, Predicate<ScenarioContext> condition, int timeoutTicks,
            Verdict.Kind onTimeout) {
        return new Step() {
            private int ticks;

            @Override
            public boolean tick(ScenarioContext ctx) {
                if (condition.test(ctx)) {
                    return true;
                }
                if (++ticks > timeoutTicks) {
                    throw Verdict.of(onTimeout, what + ": not within " + timeoutTicks + " ticks");
                }
                return false;
            }

            @Override
            public String what() {
                return what;
            }
        };
    }

    /** Let {@code ticks} client ticks pass, read when the step starts (a value an earlier step remembered). */
    static Step waitTicks(String what, ToIntFunction<ScenarioContext> ticks) {
        return new Step() {
            private int left = -1;

            @Override
            public boolean tick(ScenarioContext ctx) {
                if (left < 0) {
                    left = Math.max(0, ticks.applyAsInt(ctx));
                }
                return left-- <= 0;
            }

            @Override
            public String what() {
                return what;
            }
        };
    }

    static Step waitTicks(int ticks) {
        return waitTicks("wait " + ticks + " ticks", ctx -> ticks);
    }

    /**
     * After a teleport to the arena origin: the client stands there AND the server has the client's confirmation of the
     * teleport (TODO.md §92 M1), each within {@code timeoutTicks}, else INCONCLUSIVE. The position alone held at once
     * when the teleport was to where the player already stood, and the late packet then reset an aim made after it.
     */
    static Step atArena(String what) {
        return atArena(what, 100);
    }

    static Step atArena(String what, int timeoutTicks) {
        return sequence(what, List.of(
                untilClient(what, ScenarioContext::clientAtOrigin, timeoutTicks, Verdict.Kind.INCONCLUSIVE),
                untilServer("the server has the client's teleport confirmation", ScenarioContext::teleportConfirmed,
                        timeoutTicks, Verdict.Kind.INCONCLUSIVE)));
    }

    /**
     * The player's next hit lands whole, within {@code timeoutTicks}, else INCONCLUSIVE: no hurt frames AND the damage
     * cooldown at or below 10, the bound vanilla's hurt path tests (above it a hit deals only {@code damage - lastHurt}).
     * {@code hurtTime == 0} alone is not enough (TODO.md §94 M2): a ServerPlayer counts {@code hurtTime} down in the
     * entity tick its client's movement drives and the cooldown in {@code ServerPlayer.tick}, so the two drift apart,
     * and a 3-damage zombie strike on Forge 66.1.9 landed as 2 with {@code hurtTime} already 0.
     */
    static Step outOfHurtFrames(int timeoutTicks) {
        return untilServer("the player out of their hurt frames",
                ctx -> ctx.player().hurtTime == 0 && damageCooldown(ctx.player()) <= 10, timeoutTicks,
                Verdict.Kind.INCONCLUSIVE);
    }

    /** The field vanilla's hurt path compares with 10: {@code invulnerableTime} until 26.3 renamed it. */
    private static int damageCooldown(net.minecraft.world.entity.LivingEntity living) {
        //? if >=26.3 {
        return living.damageCooldownTime;
        //?} else {
        /*return living.invulnerableTime;
        *///?}
    }

    /** The steps in order, as one. */
    static Step sequence(String what, List<Step> steps) {
        return new Step() {
            private int index;

            @Override
            public boolean tick(ScenarioContext ctx) {
                while (index < steps.size() && steps.get(index).tick(ctx)) {
                    index++;
                }
                return index >= steps.size();
            }

            @Override
            public String what() {
                return index < steps.size() ? what + " / " + steps.get(index).what() : what;
            }
        };
    }

    /** {@code body} only if {@code condition} holds when this step starts (client thread); otherwise nothing. */
    static Step when(String what, Predicate<ScenarioContext> condition, Step body) {
        return new Step() {
            private Boolean run;

            @Override
            public boolean tick(ScenarioContext ctx) {
                if (run == null) {
                    run = condition.test(ctx);
                }
                return !run || body.tick(ctx);
            }

            @Override
            public String what() {
                return what + " / " + body.what();
            }
        };
    }

    /**
     * A fresh {@code round} at a time until {@code done} holds after one (read on the client thread, so it reads what a
     * round's server step remembered), at most {@code max} rounds; then INCONCLUSIVE with {@code exhausted}: the thing
     * the rounds were waiting for (vanilla's 1-in-3 taming roll, say) never happened, so nothing was measured. The
     * number of rounds run is remembered under {@code what + ".rounds"}.
     */
    static Step repeat(String what, int max, Supplier<Step> round, Predicate<ScenarioContext> done, String exhausted) {
        return new Step() {
            private int rounds;
            private Step current;

            @Override
            public boolean tick(ScenarioContext ctx) {
                if (current == null) {
                    Verdict.require(rounds < max, exhausted + " in " + max + " rounds");
                    current = round.get();
                    rounds++;
                }
                if (!current.tick(ctx)) {
                    return false;
                }
                current = null;
                ctx.remember(what + ".rounds", rounds);
                return done.test(ctx);
            }

            @Override
            public String what() {
                return what + " (round " + rounds + " of at most " + max + ")"
                        + (current == null ? "" : " / " + current.what());
            }
        };
    }

    /**
     * One {@code body} per item, in order, every item checked whatever the ones before it did (§87.B revised, point 2):
     * a FAIL is collected and the sweep goes on, so the verdict names every failing item, not the first. A
     * {@link Verdict.Skip} is listed in the PASS line ({@link ScenarioContext#note}); an INCONCLUSIVE item makes the
     * whole scenario INCONCLUSIVE once the rest ran. A sweep over zero testable items is INCONCLUSIVE, never a pass.
     *
     * @param items read once, when the sweep starts
     */
    static <T> Step each(String what, Function<ScenarioContext, List<T>> items, Function<T, String> name,
            Function<T, Step> body) {
        return new Step() {
            private List<T> list;
            private int index;
            private Step current;
            private final List<String> failed = new ArrayList<>();
            private final List<String> inconclusive = new ArrayList<>();
            private final List<String> skipped = new ArrayList<>();

            @Override
            public boolean tick(ScenarioContext ctx) {
                if (list == null) {
                    list = List.copyOf(items.apply(ctx));
                }
                while (index < list.size()) {
                    final T item = list.get(index);
                    if (current == null) {
                        current = body.apply(item);
                    }
                    try {
                        if (!current.tick(ctx)) {
                            return false;
                        }
                    } catch (Verdict.Failed e) {
                        failed.add(name.apply(item) + " (" + current.what() + "): " + e.getMessage());
                    } catch (Verdict.Skip e) {
                        skipped.add(name.apply(item) + ": " + e.getMessage());
                    } catch (Verdict.Inconclusive e) {
                        inconclusive.add(name.apply(item) + " (" + current.what() + "): " + e.getMessage());
                    }
                    current = null;
                    index++;
                }
                final int tested = list.size() - skipped.size();
                ctx.note(what + ": " + tested + " of " + list.size() + " tested" + (skipped.isEmpty() ? ""
                        : ", skipped " + String.join("; ", skipped)));
                if (!failed.isEmpty()) {
                    throw new Verdict.Failed(failed.size() + " of " + tested + " failed: " + String.join(" | ", failed));
                }
                if (!inconclusive.isEmpty()) {
                    throw new Verdict.Inconclusive(inconclusive.size() + " of " + tested + " not shown to happen: "
                            + String.join(" | ", inconclusive));
                }
                Verdict.require(tested > 0, what + ": no item could be tested (" + list.size() + " listed)");
                return true;
            }

            @Override
            public String what() {
                return current != null && list != null && index < list.size()
                        ? what + " [" + name.apply(list.get(index)) + "] / " + current.what() : what;
            }
        };
    }

    /** Server-thread work, posted once per poll; its outcome is read back on the client thread. */
    final class ServerStep implements Step {
        private final String what;
        private final Predicate<ScenarioContext> condition;
        private final int timeoutTicks;
        private final Verdict.Kind onTimeout;
        private final Supplier<String> detail;
        private int ticks;
        private volatile boolean posted;
        private volatile boolean ran;
        private volatile boolean satisfied;
        private volatile RuntimeException thrown;

        private ServerStep(String what, Predicate<ScenarioContext> condition, int timeoutTicks,
                Verdict.Kind onTimeout, Supplier<String> detail) {
            this.what = what;
            this.condition = condition;
            this.timeoutTicks = timeoutTicks;
            this.onTimeout = onTimeout;
            this.detail = detail;
        }

        @Override
        public boolean tick(ScenarioContext ctx) {
            if (posted && !ran) {
                // Still queued on the server: the scenario's own timeout covers a server that stalls.
                return false;
            }
            if (ran) {
                if (thrown != null) {
                    throw thrown;
                }
                if (satisfied) {
                    return true;
                }
                if (++ticks >= timeoutTicks) {
                    final String seen = detail.get();
                    throw Verdict.of(onTimeout, what + ": not within " + timeoutTicks + " ticks"
                            + (seen.isEmpty() ? "" : " (" + seen + ")"));
                }
            }
            ran = false;
            posted = true;
            ctx.server().execute(() -> {
                try {
                    satisfied = condition.test(ctx);
                } catch (Verdict.Failed | Verdict.Inconclusive | Verdict.Skip e) {
                    thrown = e;
                } catch (RuntimeException e) {
                    // mcMMO (or the harness) threw on the server thread: that is a failure, with its cause.
                    ScenarioRunner.LOGGER.error("mcMMO scenarios: '{}' threw on the server thread", what, e);
                    thrown = new Verdict.Failed(what + " threw " + e);
                } finally {
                    ran = true;
                }
            });
            return false;
        }

        @Override
        public String what() {
            return what;
        }
    }
}
