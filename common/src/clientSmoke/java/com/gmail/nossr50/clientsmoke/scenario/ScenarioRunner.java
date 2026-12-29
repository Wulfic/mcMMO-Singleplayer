package com.gmail.nossr50.clientsmoke.scenario;

import com.gmail.nossr50.clientsmoke.ClientDriver;
import com.gmail.nossr50.clientsmoke.probe.RecordingLoaderEvents;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.util.player.UserManager;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.ToIntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.slf4j.Logger;

/**
 * <b>Ship gate 15</b> (TODO.md §87): the real game client creates a new SURVIVAL flat world, joins it, and runs every
 * {@link ScenarioRegistry} scenario against the joined player, each action a real packet from this client. Active
 * only with {@code -Dmcmmo.scenarios=<result file>}; the loader's probe adapter feeds it ticks and screens, as it does
 * gate 14's {@code ClientSmoke}.
 *
 * <p>The result file (decision 7), written before the client leaves the world so a hang on quit loses nothing:
 * <pre>
 * SCENARIOS registered=&lt;n&gt; control=&lt;off|unhooked&gt;[ only=&lt;prefixes&gt; selected=&lt;n&gt;]
 * PASS|FAIL|INCONCLUSIVE &lt;id&gt; &lt;ms&gt; &lt;why&gt;      (one per scenario that ran, in order)
 * SUMMARY ran=&lt;n&gt; pass=&lt;n&gt; fail=&lt;n&gt; inconclusive=&lt;n&gt;
 * </pre>
 * or {@code ABORT <stage>: <why>} when the run never reached its scenarios. {@code scripts/client-world-check.sh
 * --scenarios} passes only a SUMMARY whose ran equals {@link ScenarioRegistry#EXPECTED_COUNT} with every line PASS;
 * {@code --control} only one where every line is FAIL and {@code control=unhooked} (the recorder really was built in
 * control mode in this JVM, not merely asked to be).
 */
public final class ScenarioRunner implements ClientDriver {

    public static final String PROPERTY = "mcmmo.scenarios";
    /**
     * Comma-separated id prefixes ({@code combat.,hunter.}): run only the scenarios whose id starts with one (owner,
     * session 71: a stop's grid runs that stop's skills). The header then names the filter and how many it
     * selected, and {@code client-world-check.sh --only} calls the run PARTIAL: never a release proof.
     */
    public static final String ONLY_PROPERTY = "mcmmo.scenarios.only";
    static final Logger LOGGER = McMMOMod.LOGGER;

    /** World creation is the slow stage. */
    private static final int STAGE_TIMEOUT_TICKS = 20 * 180;
    private static final int PROFILE_TIMEOUT_TICKS = 600;
    /** How long the client may take to apply an arena teleport. */
    private static final int TELEPORT_TIMEOUT_TICKS = 100;
    /** Between arenas, so no scenario's blocks or drops are within another's reach or count radius. */
    private static final int ARENA_SPACING = 16;

    private enum Stage { MENU, WORLD, PROFILE, PREPARE, RUN, LEAVE, DONE }

    private final Path result;
    private final ToIntFunction<String> forwardCount;
    private Stage stage = Stage.MENU;
    private int ticksInStage;
    private Screen shown;

    private UUID playerId;
    private volatile boolean profileReady;
    private volatile boolean prepared;
    private volatile BlockPos base;

    private final int registered = ScenarioRegistry.all().size();
    private final String only = System.getProperty(ONLY_PROPERTY, "").trim();
    private final List<Scenario> scenarios = select(ScenarioRegistry.all(), only);
    private final List<String> lines = new ArrayList<>();
    private final Map<Verdict.Kind, Integer> totals = new EnumMap<>(Verdict.Kind.class);
    private int index;
    private Step current;
    private ScenarioContext context;
    private int scenarioTicks;
    private long scenarioStart;

    private ScenarioRunner(Path result, ToIntFunction<String> forwardCount) {
        this.result = result;
        this.forwardCount = forwardCount;
    }

    /**
     * The scenarios a run executes: all of them, or those whose id starts with one of {@code only}'s prefixes, in
     * registry order. A prefix that selects nothing is a typo, and the run refuses it rather than running less.
     */
    static List<Scenario> select(List<Scenario> all, String only) {
        if (only.isEmpty()) {
            return all;
        }
        final List<String> prefixes = List.of(only.split(","));
        for (String prefix : prefixes) {
            if (prefix.isBlank() || all.stream().noneMatch(scenario -> scenario.id().startsWith(prefix))) {
                throw new IllegalArgumentException(ONLY_PROPERTY + " prefix '" + prefix + "' selects no registered "
                        + "scenario");
            }
        }
        return all.stream().filter(scenario -> prefixes.stream().anyMatch(scenario.id()::startsWith)).toList();
    }

    public static Optional<ScenarioRunner> fromSystemProperty(ToIntFunction<String> forwardCount) {
        final String path = System.getProperty(PROPERTY);
        if (path == null || path.isBlank()) {
            return Optional.empty();
        }
        LOGGER.info("mcMMO scenarios: {} registered, result goes to {}{}", ScenarioRegistry.EXPECTED_COUNT, path,
                RecordingLoaderEvents.controlRequested() ? " (UNHOOKED CONTROL: every scenario must FAIL)" : "");
        try {
            return Optional.of(new ScenarioRunner(Path.of(path), forwardCount));
        } catch (IllegalArgumentException e) {
            // A filter that selects nothing: the result file says so, and the script fails the run on its ABORT.
            LOGGER.error("mcMMO scenarios: {}", e.getMessage());
            try {
                Files.writeString(Path.of(path), "ABORT MENU: " + e.getMessage() + "\n", StandardCharsets.UTF_8);
            } catch (IOException io) {
                LOGGER.error("mcMMO scenarios: could not write the result to {}", path, io);
            }
            return Optional.empty();
        }
    }

    @Override
    public void onScreenOpened(Screen screen) {
        shown = screen;
    }

    @Override
    public void onScreenClosed(Screen screen) {
        if (shown == screen) {
            shown = null;
        }
    }

    @Override
    public void tick(Minecraft minecraft) {
        if (stage == Stage.DONE) {
            return;
        }
        // 🔴 A paused singleplayer game stops its server's ticks, and every break with them (measured, §87.C1: the
        // window lost focus as the scenarios began, "Saving and pausing game...", and Mining's sweep ran 4x slow, then
        // past its timeout). The game pauses itself when its window loses focus, and another program on this machine
        // can take the focus at any time. So it never pauses on lost focus, and a pause screen that opens anyway is
        // closed the way Esc closes it (its own onClose), logged, and the tick skipped: scenario timeouts count only
        // ticks the world ran.
        if (minecraft.options.pauseOnLostFocus) {
            minecraft.options.pauseOnLostFocus = false;
            LOGGER.info("mcMMO scenarios: pause on lost focus switched off for this run");
        }
        if (stage == Stage.RUN && minecraft.isPaused()) {
            LOGGER.warn("mcMMO scenarios: the game paused during {} (screen {}); unpausing",
                    index < scenarios.size() ? scenarios.get(index).id() : "the result",
                    shown == null ? "none" : shown.getClass().getName());
            if (shown != null) {
                shown.onClose();
            }
            return;
        }
        try {
            if (stage != Stage.RUN) {
                final int limit = stage == Stage.PROFILE ? PROFILE_TIMEOUT_TICKS : STAGE_TIMEOUT_TICKS;
                if (++ticksInStage > limit && stage == Stage.LEAVE) {
                    // The result is already on disk; a client that will not leave is the script's timeout to kill.
                    LOGGER.warn("mcMMO scenarios: the client did not reach the title screen within {} ticks", limit);
                    finish(minecraft);
                    return;
                }
                if (ticksInStage > limit) {
                    abort(minecraft, "timed out after " + limit + " ticks (screen "
                            + (shown == null ? "none" : shown.getClass().getName()) + ")");
                    return;
                }
            }
            switch (stage) {
                case MENU -> {
                    if (minecraft.isGameLoadFinished() && shown != null) {
                        minecraft.options.menuBackgroundBlurriness().set(0);
                        createWorld(minecraft, shown);
                        next(Stage.WORLD);
                    }
                }
                case WORLD -> {
                    if (minecraft.level != null && minecraft.player != null && minecraft.getSingleplayerServer() != null
                            && shown == null) {
                        playerId = minecraft.player.getUUID();
                        next(Stage.PROFILE);
                    }
                }
                case PROFILE -> {
                    final IntegratedServer server = server(minecraft);
                    if (profileReady) {
                        server.execute(() -> prepare(server));
                        next(Stage.PREPARE);
                    } else {
                        server.execute(() -> profileReady = UserManager.getPlayer(playerId) != null
                                && server.getPlayerList().getPlayer(playerId) != null);
                    }
                }
                case PREPARE -> {
                    if (prepared) {
                        lines.add("SCENARIOS registered=" + registered + " control="
                                + (RecordingLoaderEvents.controlActive() ? "unhooked" : "off")
                                + (only.isEmpty() ? "" : " only=" + only + " selected=" + scenarios.size()));
                        next(Stage.RUN);
                    }
                }
                case RUN -> runScenarios(minecraft);
                case LEAVE -> {
                    if (minecraft.getSingleplayerServer() == null && minecraft.level == null
                            && shown instanceof TitleScreen) {
                        finish(minecraft);
                    }
                }
                case DONE -> {
                }
            }
        } catch (RuntimeException e) {
            LOGGER.error("mcMMO scenarios: the runner failed in {}", stage, e);
            abort(minecraft, e.toString());
        }
    }

    /** Server thread, once: the world the scenarios assume (decision 6). */
    private void prepare(IntegratedServer server) {
        final ServerLevel level = server.overworld();
        final GameRules rules = server.getGameRules();
        rules.set(GameRules.ADVANCE_TIME, false, server);
        rules.set(GameRules.ADVANCE_WEATHER, false, server);
        rules.set(GameRules.SPAWN_MOBS, false, server);
        rules.set(GameRules.SPAWN_MONSTERS, false, server);
        // No random ticks: a crop that grows, farmland that dries or a chorus flower that spreads between a scenario
        // standing a plant and breaking it would change what the break pays (§87.C2, crops by age).
        rules.set(GameRules.RANDOM_TICK_SPEED, 0, server);
        final ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        final BlockPos at = player.blockPosition();
        base = new BlockPos(at.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()), at.getZ());
        LOGGER.info("mcMMO scenarios: world prepared; arenas start at {}", base);
        prepared = true;
    }

    /**
     * A slow client on purpose (TODO.md §104 M5): {@code -Dmcmmo.scenarios.lagMs=<n>} sleeps the client thread this long
     * every scenario tick, while the server keeps its pace. Off unless set. A reading that goes wrong under it depends
     * on how fast the PC is, not on mcMMO.
     */
    private static final long LAG_MS = Long.getLong("mcmmo.scenarios.lagMs", 0L);

    private static void lag() {
        if (LAG_MS <= 0L) {
            return;
        }
        try {
            Thread.sleep(LAG_MS);
        } catch (InterruptedException e) {
            LOGGER.warn("mcMMO scenarios: the lag was interrupted", e);
            Thread.currentThread().interrupt();
        }
    }

    private void runScenarios(Minecraft minecraft) {
        lag();
        if (current == null) {
            if (index >= scenarios.size()) {
                writeResult(minecraft, true);
                return;
            }
            startScenario(minecraft, scenarios.get(index));
        }
        final Scenario scenario = scenarios.get(index);
        if (++scenarioTicks > scenario.timeoutTicks()) {
            verdict(scenario, Verdict.Kind.INCONCLUSIVE, "timed out after " + scenario.timeoutTicks() + " ticks in '"
                    + current.what() + "'");
            return;
        }
        try {
            if (current.tick(context)) {
                verdict(scenario, Verdict.Kind.PASS, "every check held");
            }
        } catch (Verdict.Failed e) {
            verdict(scenario, Verdict.Kind.FAIL, current.what() + ": " + e.getMessage());
        } catch (Verdict.Inconclusive e) {
            verdict(scenario, Verdict.Kind.INCONCLUSIVE, current.what() + ": " + e.getMessage());
        } catch (Verdict.Skip e) {
            // A skip belongs inside a sweep (Step.each); one that reaches here skipped the whole scenario.
            verdict(scenario, Verdict.Kind.INCONCLUSIVE, current.what() + ": skipped outside a sweep: " + e.getMessage());
        } catch (RuntimeException e) {
            LOGGER.error("mcMMO scenarios: {} threw in '{}'", scenario.id(), current.what(), e);
            verdict(scenario, Verdict.Kind.FAIL, current.what() + " threw " + e);
        }
    }

    private void startScenario(Minecraft minecraft, Scenario scenario) {
        // A held use key never outlives the scenario that pressed it (Ranged, §87.C4): a drawn bow would loose itself.
        minecraft.options.keyUse.setDown(false);
        // Nor a movement key, nor the travel record (§87.C7): a held sprint would carry into the next arena.
        Travel.releaseKeys(minecraft);
        Travel.stop();
        ServerTicks.reset();
        Lightning.reset();
        final BlockPos origin = base.offset(ARENA_SPACING * (index + 1), 0, 0);
        context = new ScenarioContext(minecraft, server(minecraft), playerId, origin, forwardCount);
        final List<Step> steps = new ArrayList<>();
        // A scenario that ended early never reached its settle: its ability and lower tasks run out first (§87.D1).
        steps.add(Abilities.quiet());
        steps.add(Step.server("reset the player and move them to the arena", ScenarioContext::reset));
        steps.add(Step.atArena("the client applies the arena teleport", TELEPORT_TIMEOUT_TICKS));
        steps.add(Step.untilClient("the client plays in SURVIVAL", ScenarioContext::clientInSurvival,
                TELEPORT_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE));
        // The server only accepts a use-on once the client has confirmed the teleport, a tick after it applied it.
        steps.add(Step.waitTicks(3));
        steps.addAll(scenario.steps());
        current = Step.sequence(scenario.id(), steps);
        scenarioTicks = 0;
        scenarioStart = System.nanoTime();
        LOGGER.info("mcMMO scenarios: {} ({} of {}) at {}", scenario.id(), index + 1, scenarios.size(), origin);
    }

    private void verdict(Scenario scenario, Verdict.Kind kind, String why) {
        // A forced roll, or a held use key, never outlives its scenario, whatever ended it.
        Rolls.set(Rolls.Mode.NATURAL);
        if (context != null) {
            context.minecraft().options.keyUse.setDown(false);
            Travel.releaseKeys(context.minecraft());
        }
        Travel.stop();
        ServerTicks.reset();
        final long ms = (System.nanoTime() - scenarioStart) / 1_000_000L;
        final String line = line(kind, scenario.id(), ms, why, context == null ? List.of() : context.notes());
        lines.add(line);
        totals.merge(kind, 1, Integer::sum);
        LOGGER.info("mcMMO scenarios: {}", line);
        current = null;
        index++;
    }

    /**
     * One verdict line: the kind, the scenario, its time, why, then every note the scenario left, whatever the kind.
     * 🔴 Until §96 the notes went on a PASS line only, so a FAIL or INCONCLUSIVE (the lines that need them most) never
     * said what the scenario saw: three INCONCLUSIVE {@code fishing.ice_fishing} runs left no record of their hooks.
     */
    static String line(Verdict.Kind kind, String id, long ms, String why, List<String> notes) {
        final String all = notes.isEmpty() ? why : why + "; " + String.join("; ", notes);
        return kind + " " + id + " " + ms + " " + all.replaceAll("[\\r\\n]+", " ");
    }

    private void writeResult(Minecraft minecraft, boolean leave) {
        lines.add("SUMMARY ran=" + index + " pass=" + totals.getOrDefault(Verdict.Kind.PASS, 0) + " fail="
                + totals.getOrDefault(Verdict.Kind.FAIL, 0) + " inconclusive="
                + totals.getOrDefault(Verdict.Kind.INCONCLUSIVE, 0));
        write();
        if (leave) {
            minecraft.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE);
            next(Stage.LEAVE);
        }
    }

    private void abort(Minecraft minecraft, String why) {
        lines.add("ABORT " + stage + ": " + why.replaceAll("[\\r\\n]+", " "));
        write();
        finish(minecraft);
    }

    private void write() {
        final String text = String.join("\n", lines) + "\n";
        LOGGER.info("mcMMO scenarios: result\n{}", text);
        try {
            Files.writeString(result, text, StandardCharsets.UTF_8);
        } catch (IOException e) {
            // Without the file the harness fails anyway; say why.
            LOGGER.error("mcMMO scenarios: could not write the result to {}", result, e);
        }
    }

    private void finish(Minecraft minecraft) {
        stage = Stage.DONE;
        minecraft.stop();
    }

    private void next(Stage nextStage) {
        LOGGER.info("mcMMO scenarios: {} done after {} ticks, now {}", stage, ticksInStage, nextStage);
        stage = nextStage;
        ticksInStage = 0;
    }

    private static IntegratedServer server(Minecraft minecraft) {
        final IntegratedServer server = minecraft.getSingleplayerServer();
        if (server == null) {
            throw new IllegalStateException("the world's server went away");
        }
        return server;
    }

    private static void createWorld(Minecraft minecraft, Screen parent) {
        // A fresh name each run: the game dir outlives a run. SURVIVAL, or every XP gain is refused (§87.A M3);
        // NORMAL, so a later combat scenario's zombie is not removed by peaceful.
        final String name = "mcmmo-scenarios-" + System.currentTimeMillis();
        final LevelSettings settings = new LevelSettings(name, GameType.SURVIVAL,
                new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), false,
                WorldDataConfiguration.DEFAULT);
        minecraft.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(0L, false, false),
                registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)
                        .value().createWorldDimensions(), parent);
    }
}
