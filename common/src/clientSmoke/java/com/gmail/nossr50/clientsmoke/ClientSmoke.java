package com.gmail.nossr50.clientsmoke;

import com.gmail.nossr50.database.ProfileStore;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.util.player.UserManager;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import java.util.function.ToIntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * <b>Ship gate 14 on a loader with no client game-test API</b> (NeoForge now, Forge in 85.H; TODO.md 85.G M14).
 * The real game client creates a NEW singleplayer world with mcMMO loaded, joins it, and mcMMO is running in it,
 * which is what Fabric's {@code WorldLoadClientGameTest} asserts, and every one of mcMMO's advancements loaded into
 * that world's server (TODO.md 85.H M23). Then it leaves the world through the pause menu's
 * own "Save and Quit" call, and the disconnect forward ran and the player's data reached the disk.
 *
 * <p>Active only with {@code -Dmcmmo.clientSmoke=<result file>}; the loader's adapter calls {@link #tick} at the end
 * of every client tick and reports screens through {@link #onScreenOpened} / {@link #onScreenClosed}, because the
 * field that holds the current screen moved after 26.1.2 (../CTCL measured it). It names no loader: the forward
 * counts come in as a function from the adapter, which reads the probe's recorder.
 *
 * <p>The result file gets {@code PASS: ...} or {@code FAIL: <step>: <why>}, then the client quits.
 * {@code scripts/client-world-check.sh} fails on anything but a fresh PASS, so a crash or a hang fails too.
 *
 * <p>⚠️ Stated rather than hidden: the Mining level read back from disk proves the data survived leaving the world,
 * by either save path (mcMMO saves on quit AND on server stop). The disconnect FORWARD is proven by its count, on
 * the runs where vanilla logged the player out at all (see the TITLE step).
 */
public final class ClientSmoke {

    public static final String PROPERTY = "mcmmo.clientSmoke";

    /** Per step. World creation is the slow one. */
    private static final int STEP_TIMEOUT_TICKS = 20 * 180;
    /** How long the joined player may take to get an mcMMO profile, as Fabric's gate 14. */
    private static final int PROFILE_TIMEOUT_TICKS = 600;
    /** Added to Mining in the world; read back from disk after leaving it. */
    private static final int LEVELS_ADDED = 7;
    /** The resource directory advancements load from, and the root every mcMMO milestone hangs off. */
    private static final String ADVANCEMENT_DIR = "advancement";
    private static final Identifier MILESTONE_ROOT = Identifier.fromNamespaceAndPath(McMMOMod.MOD_ID, "milestone/root");

    private enum Step { MENU, WORLD, SESSION, PROFILE, LEAVE, TITLE, DONE }

    private final Path result;
    private final ToIntFunction<String> forwardCount;
    private Step step = Step.MENU;
    private int ticksInStep;
    /** The screen the client shows, from the loader's screen events. Client thread only. */
    private Screen shown;

    private int joinsBefore;
    private int disconnectsBefore;
    private UUID player;
    private String playerName;

    // Written on the server thread, read on the client thread.
    private volatile String sessionProblem;
    private volatile boolean sessionChecked;
    private volatile ProfileStore store;
    private volatile ServerPlayer serverPlayer;
    private volatile int expectedMining = -1;
    private volatile int advancementsLoaded;

    private ClientSmoke(Path result, ToIntFunction<String> forwardCount) {
        this.result = result;
        this.forwardCount = forwardCount;
    }

    /**
     * The smoke test, when the harness asked for it.
     *
     * @param forwardCount how many times a named forward has reached mcMMO in this JVM ({@code playerJoin},
     *                     {@code playerDisconnect})
     */
    public static Optional<ClientSmoke> fromSystemProperty(ToIntFunction<String> forwardCount) {
        final String path = System.getProperty(PROPERTY);
        if (path == null || path.isBlank()) {
            return Optional.empty();
        }
        McMMOMod.LOGGER.info("mcMMO client smoke: result goes to {}", path);
        return Optional.of(new ClientSmoke(Path.of(path), forwardCount));
    }

    /** Client thread: a screen finished its init. */
    public void onScreenOpened(Screen screen) {
        shown = screen;
    }

    /** Client thread: a screen was closed or replaced. */
    public void onScreenClosed(Screen screen) {
        if (shown == screen) {
            shown = null;
        }
    }

    /** Client thread, once per tick. */
    public void tick(Minecraft minecraft) {
        if (step == Step.DONE) {
            return;
        }
        try {
            final int limit = step == Step.PROFILE ? PROFILE_TIMEOUT_TICKS : STEP_TIMEOUT_TICKS;
            if (++ticksInStep > limit) {
                fail(minecraft, "timed out after " + limit + " ticks" + detail(minecraft));
                return;
            }
            switch (step) {
                case MENU -> {
                    // The first screen after loading: the title screen, or the accessibility onboarding of a fresh
                    // game dir. isGameLoadFinished, not the loading overlay, whose API changed after 26.1.2.
                    if (minecraft.isGameLoadFinished() && shown != null) {
                        minecraft.options.menuBackgroundBlurriness().set(0);
                        joinsBefore = forwardCount.applyAsInt("playerJoin");
                        createWorld(minecraft, shown);
                        next(Step.WORLD);
                    }
                }
                case WORLD -> {
                    final IntegratedServer server = minecraft.getSingleplayerServer();
                    if (minecraft.level != null && minecraft.player != null && server != null && shown == null) {
                        player = minecraft.player.getUUID();
                        playerName = minecraft.player.getName().getString();
                        server.execute(() -> checkSession(server));
                        next(Step.SESSION);
                    }
                }
                case SESSION -> {
                    if (sessionChecked) {
                        check(sessionProblem == null, sessionProblem);
                        next(Step.PROFILE);
                    }
                }
                case PROFILE -> {
                    final IntegratedServer server = minecraft.getSingleplayerServer();
                    check(server != null, "the world's server went away before the player had a profile");
                    if (expectedMining >= 0) {
                        check(forwardCount.applyAsInt("playerJoin") > joinsBefore,
                                "the player has a profile, but the join forward never reached mcMMO");
                        disconnectsBefore = forwardCount.applyAsInt("playerDisconnect");
                        // The pause menu's "Save and Quit to Title" (PauseScreen), the way a player leaves.
                        minecraft.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE);
                        next(Step.LEAVE);
                    } else {
                        server.execute(() -> addLevelsIfTracked(server));
                    }
                }
                case LEAVE -> {
                    if (minecraft.getSingleplayerServer() == null && minecraft.level == null) {
                        next(Step.TITLE);
                    }
                }
                case TITLE -> {
                    // 🔴 Vanilla does not always log the player out on a singleplayer quit (measured: 1 run in 13,
                    // TODO.md 85.G M14). The client closes its end and halts the server at once, and
                    // Connection.handleDisconnection does nothing while the channel is still open. hasDisconnected()
                    // is set by the line right before PlayerList.remove, which fires the loader's logout event, so
                    // it says exactly whether there was a logout for mcMMO to hear (owner ruling: a biconditional).
                    final boolean vanillaLoggedOut = serverPlayer.hasDisconnected();
                    final int disconnects = forwardCount.applyAsInt("playerDisconnect");
                    check(!vanillaLoggedOut || disconnects > disconnectsBefore,
                            "vanilla logged the player out, but the disconnect forward never reached mcMMO "
                                    + "(playerDisconnect " + disconnectsBefore + " -> " + disconnects + ")");
                    check(UserManager.getPlayer(player) == null,
                            "mcMMO still tracks the player after they left the world");
                    final int saved = store.loadProfile(player, playerName, 0).getSkillLevel(PrimarySkillType.MINING);
                    check(saved == expectedMining, "Mining was " + expectedMining + " in the world and "
                            + saved + " on disk after leaving it, so the profile was not saved");
                    finish(minecraft, "PASS: a new world was created and joined, mcMMO's session was its server, "
                            + "all " + advancementsLoaded + " of mcMMO's advancements loaded, "
                            + "the player had a profile; " + (vanillaLoggedOut
                            ? "leaving it ran the disconnect forward and saved Mining " + saved + " to disk"
                            : "vanilla skipped the logout on this quit (its shutdown race), so the disconnect forward "
                                    + "is unproven on this run, and the server-stop save put Mining " + saved
                                    + " on disk"));
                }
                case DONE -> {
                }
            }
        } catch (RuntimeException | AssertionError e) {
            McMMOMod.LOGGER.error("mcMMO client smoke failed in {}", step, e);
            fail(minecraft, e.toString());
        }
    }

    /** Server thread: the session mcMMO opened must be THIS world's, with a profile store bound. */
    private void checkSession(IntegratedServer server) {
        if (McMMOMod.getServer() != server) {
            sessionProblem = "mcMMO's server session is not the server of the world that was just created";
        } else if (McMMOMod.getProfileStore() == null) {
            sessionProblem = "mcMMO bound no profile store for the new world, so no player's skills would load";
        } else {
            sessionProblem = dataPackProblem(server);
            store = McMMOMod.getProfileStore();
        }
        sessionChecked = true;
    }

    /**
     * Server thread: null when mcMMO's data pack loaded whole (TODO.md 85.H M23 ruling 2). A loader that skips the
     * pack loses the root; one advancement refused at parse (the #20 shape, when it isn't fatal) loses the count.
     */
    private String dataPackProblem(IntegratedServer server) {
        final int listed = server.getResourceManager().listResources(ADVANCEMENT_DIR,
                id -> id.getNamespace().equals(McMMOMod.MOD_ID) && id.getPath().endsWith(".json")).size();
        final long loaded = server.getAdvancements().getAllAdvancements().stream()
                .filter(holder -> holder.id().getNamespace().equals(McMMOMod.MOD_ID)).count();
        if (server.getAdvancements().get(MILESTONE_ROOT) == null) {
            return "mcMMO's data pack did not load: no " + MILESTONE_ROOT + " (" + listed + " mcmmo advancement files "
                    + "listed, " + loaded + " loaded)";
        }
        if (listed == 0 || loaded != listed) {
            return "mcMMO's data pack loaded " + loaded + " of the " + listed + " mcmmo advancement files the server "
                    + "lists, so some were refused";
        }
        advancementsLoaded = listed;
        return null;
    }

    /** Server thread: once the player is tracked, add Mining levels that only a save can put on disk. */
    private void addLevelsIfTracked(IntegratedServer server) {
        final McMMOPlayer mmoPlayer = UserManager.getPlayer(player);
        if (mmoPlayer == null || expectedMining >= 0) {
            return;
        }
        // Kept to read hasDisconnected() after the quit. Not there yet: try again next tick (PROFILE's timeout reports it).
        final ServerPlayer vanilla = server.getPlayerList().getPlayer(player);
        if (vanilla == null) {
            return;
        }
        serverPlayer = vanilla;
        mmoPlayer.getProfile().addLevels(PrimarySkillType.MINING, LEVELS_ADDED);
        expectedMining = mmoPlayer.getProfile().getSkillLevel(PrimarySkillType.MINING);
        McMMOMod.LOGGER.info("mcMMO client smoke: {} has a profile; Mining is now {}", playerName, expectedMining);
    }

    private static void createWorld(Minecraft minecraft, Screen parent) {
        // A fresh name each run: the game dir outlives a run, and an existing world would carry its old profile.
        final String name = "mcmmo-client-smoke-" + System.currentTimeMillis();
        final LevelSettings settings = new LevelSettings(name, GameType.CREATIVE,
                LevelSettings.DifficultySettings.DEFAULT, false, WorldDataConfiguration.DEFAULT);
        // The flat preset from the registry: the static helper for it is gone after 26.1.2.
        minecraft.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(0L, false, false),
                registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)
                        .value().createWorldDimensions(), parent);
    }

    private void next(Step nextStep) {
        McMMOMod.LOGGER.info("mcMMO client smoke: {} done after {} ticks, now {}", step, ticksInStep, nextStep);
        step = nextStep;
        ticksInStep = 0;
    }

    private static void check(boolean condition, String failure) {
        if (!condition) {
            throw new AssertionError(failure);
        }
    }

    private String detail(Minecraft minecraft) {
        return " (screen " + (shown == null ? "none" : shown.getClass().getName())
                + ", level " + (minecraft.level != null) + ", server " + (minecraft.getSingleplayerServer() != null)
                + ", joins " + forwardCount.applyAsInt("playerJoin") + ")";
    }

    private void fail(Minecraft minecraft, String why) {
        finish(minecraft, "FAIL: " + step + ": " + why);
    }

    private void finish(Minecraft minecraft, String outcome) {
        step = Step.DONE;
        McMMOMod.LOGGER.info("mcMMO client smoke: {}", outcome);
        try {
            Files.writeString(result, outcome + "\n", StandardCharsets.UTF_8);
        } catch (IOException e) {
            // Without the file the harness fails anyway; say why.
            McMMOMod.LOGGER.error("mcMMO client smoke: could not write the result to {}", result, e);
        }
        minecraft.stop();
    }
}
