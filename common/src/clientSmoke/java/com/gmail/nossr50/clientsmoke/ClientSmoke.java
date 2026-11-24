package com.gmail.nossr50.clientsmoke;

import com.gmail.nossr50.config.settings.McMMOSettingsSpec;
import com.gmail.nossr50.database.ProfileStore;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.mc.client.settings.ConfigSetting;
import com.gmail.nossr50.util.player.UserManager;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.commands.CommandSource;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.jetbrains.annotations.Nullable;

/**
 * <b>Ship gate 14 on a real client install</b> (NeoForge and Forge, and Fabric / Quilt beside the built jar; TODO.md
 * 85.G M14, 85.F F.3b, 85.H M23). The real game client creates a NEW singleplayer world with mcMMO loaded, joins it,
 * and mcMMO is running in it, which is what Fabric's {@code WorldLoadClientGameTest} asserts, and every one of mcMMO's
 * advancements loaded into that world's server (85.H M23). Then it leaves the world through the pause menu's own
 * "Save and Quit" call, and the disconnect forward ran and the player's data reached the disk.
 *
 * <p><b>settings.toml, both polarities, in one launch</b> (TODO.md 85.R-am, ruling 18). Before any world the spec must
 * be loaded and {@code skills.mining_enabled} on. In world 1 the joined player's bare {@code /mcstats} lists every
 * child skill (TODO.md 88.B), {@code /acrobatics} says where that retired skill went, their {@code /mcstats mining}
 * renders Mining's screen, and {@code /mining} answers exactly the same lines in both worlds (TODO.md 88.A), as
 * {@code /mining double-drops} does {@code /mcstats mining double-drops}: in world 1 Double Drops' page with its
 * current value, while {@code /mining roll} is refused (TODO.md 88.D). Back at the title screen the smoke switches
 * Mining off through the spec and saves, which is what
 * the settings screen does, then creates a SECOND new world, where the same command answers "Mining is disabled.".
 * Whatever the outcome, the switch it turned off is turned back on and saved before the client quits. A loader
 * adapter may also hand in a {@link ScreenCheck}, run on the title screen before world 1 (Fabric / Quilt: mcMMO's
 * registered FCAP screen, ruling 19).
 *
 * <p>Active only with {@code -Dmcmmo.clientSmoke=<result file>}; the loader's adapter calls {@link #tick} at the end
 * of every client tick and reports screens through {@link #onScreenOpened} / {@link #onScreenClosed}, because the
 * field that holds the current screen moved after 26.1.2 (../CTCL measured it). It names no loader: the forward
 * counts come in as a function from the adapter, which reads the probe's recorder.
 *
 * <p>The result file gets {@code PASS: ...} or {@code FAIL: <step>: <why>}, then the client quits.
 * {@code scripts/client-world-check.sh} fails on anything but a fresh PASS, so a crash or a hang fails too.
 *
 * <p>⚠️ Stated rather than hidden: the Mining level read back from disk proves the data survived leaving world 1,
 * by either save path (mcMMO saves on quit AND on server stop). The disconnect FORWARD is proven by its count, on
 * the runs where vanilla logged the player out at all (see the TITLE step). World 2 does not repeat the Mining
 * read-back: world 1 proves it, and a disabled skill is the thing world 2 is there to show.
 */
public final class ClientSmoke implements ClientDriver {

    public static final String PROPERTY = "mcmmo.clientSmoke";

    /**
     * A loader's own check, run on the client thread on the title screen before any world. It may open screens; it
     * must leave the client on {@code title} again. Returns null when it holds, else why it does not.
     */
    @FunctionalInterface
    public interface ScreenCheck {
        @Nullable String check(Minecraft minecraft, Screen title, Supplier<Screen> shown);

        /**
         * The settings screen this loader's registered factory builds over {@code parent}, for the screenshots taken
         * after {@link #check} (TODO.md §92 M2); null when this loader has none to picture.
         */
        default @Nullable Screen settingsScreen(Minecraft minecraft, Screen parent) {
            return null;
        }
    }

    /** Per step. World creation is the slow one. */
    private static final int STEP_TIMEOUT_TICKS = 20 * 180;
    /** How long the joined player may take to get an mcMMO profile, as Fabric's gate 14. */
    private static final int PROFILE_TIMEOUT_TICKS = 600;
    /** Added to Mining in world 1; read back from disk after leaving it. */
    private static final int LEVELS_ADDED = 7;
    /** The resource directory advancements load from, and the root every mcMMO milestone hangs off. */
    private static final String ADVANCEMENT_DIR = "advancement";
    private static final Identifier MILESTONE_ROOT = Identifier.fromNamespaceAndPath(McMMOMod.MOD_ID, "milestone/root");
    /** The settings.toml row world 2 turns off: Mining's master switch. */
    private static final String MINING_SWITCH = "mining_enabled";
    private static final String STATS_COMMAND = "mcstats mining";
    /** The bare list, run in world 1 only: it must name every child skill (TODO.md 88.B). */
    private static final String LIST_COMMAND = "mcstats";
    /** The per-skill command (TODO.md 88.A), run in both worlds: its lines must equal {@link #STATS_COMMAND}'s. */
    private static final String SKILL_COMMAND = "mining";
    /** The server plugin's name for a skill this port retired, run in world 1: it must say where the perks went. */
    private static final String RETIRED_COMMAND = "acrobatics";
    /** One sub-skill's page in both spellings (TODO.md 88.D), run in both worlds: their lines must be identical. */
    private static final String SUB_SKILL_COMMAND = "mining double-drops";
    private static final String SUB_SKILL_STATS_COMMAND = "mcstats mining double-drops";
    /** A sub-skill Mining does not have (it is Parkour's), run in world 1: refused, naming Mining's real ones. */
    private static final String FOREIGN_SUB_SKILL_COMMAND = "mining roll";
    /** After the skill's LOCALIZED name, which is the locale's spelling ("MINING" in en_US, measured), not the enum's. */
    private static final String DISABLED_SUFFIX = " is disabled.";

    private enum Step { MENU, SHOTS, WORLD, SESSION, PROFILE, STATS, LEAVE, TITLE, FLIP, DONE }

    private final Path result;
    private final ToIntFunction<String> forwardCount;
    private final @Nullable ScreenCheck screenCheck;
    private Step step = Step.MENU;
    private int ticksInStep;
    /** 1, then 2 once Mining has been switched off. */
    private int round = 1;
    /** The screen the client shows, from the loader's screen events. Client thread only. */
    private Screen shown;

    private int joinsBefore;
    private int disconnectsBefore;
    private UUID player;
    private String playerName;
    private ConfigSetting miningSwitch;
    /** This run turned Mining off, so finish() must turn it back on. */
    private boolean flipped;
    private boolean statsRequested;
    /** The settings screens pictured on the title screen before world 1 (§92 M2); null on a loader with none. */
    private SettingsScreenshots shots;

    // Written on the server thread, read on the client thread.
    private volatile String sessionProblem;
    private volatile boolean sessionChecked;
    private volatile ProfileStore store;
    private volatile ServerPlayer serverPlayer;
    private volatile int expectedMining = -1;
    private volatile int advancementsLoaded;
    private volatile List<String> statsOutput;
    private volatile List<String> listOutput;
    private volatile List<String> skillCommandOutput;
    private volatile List<String> retiredOutput;
    private volatile List<String> subSkillOutput;
    private volatile List<String> subSkillStatsOutput;
    private volatile List<String> foreignSubSkillOutput;

    private ClientSmoke(Path result, ToIntFunction<String> forwardCount, @Nullable ScreenCheck screenCheck) {
        this.result = result;
        this.forwardCount = forwardCount;
        this.screenCheck = screenCheck;
    }

    /**
     * The smoke test, when the harness asked for it, with no loader screen check.
     *
     * @param forwardCount how many times a named forward has reached mcMMO in this JVM ({@code playerJoin},
     *                     {@code playerDisconnect})
     */
    public static Optional<ClientSmoke> fromSystemProperty(ToIntFunction<String> forwardCount) {
        return fromSystemProperty(forwardCount, null);
    }

    /** As {@link #fromSystemProperty(ToIntFunction)}, plus a loader's own check on the title screen. */
    public static Optional<ClientSmoke> fromSystemProperty(ToIntFunction<String> forwardCount,
            @Nullable ScreenCheck screenCheck) {
        final String path = System.getProperty(PROPERTY);
        if (path == null || path.isBlank()) {
            return Optional.empty();
        }
        McMMOMod.LOGGER.info("mcMMO client smoke: result goes to {}{}", path,
                screenCheck == null ? "" : " (with the loader's screen check)");
        return Optional.of(new ClientSmoke(Path.of(path), forwardCount, screenCheck));
    }

    /** Client thread: a screen finished its init. */
    @Override
    public void onScreenOpened(Screen screen) {
        shown = screen;
    }

    /** Client thread: a screen was closed or replaced. */
    @Override
    public void onScreenClosed(Screen screen) {
        if (shown == screen) {
            shown = null;
        }
    }

    /** Client thread, once per tick. */
    @Override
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
                        checkSettingsBeforeAnyWorld();
                        if (screenCheck != null) {
                            final Screen title = shown;
                            final String problem = screenCheck.check(minecraft, title, () -> shown);
                            check(problem == null, "the loader's screen check: " + problem);
                            check(shown == title, "the loader's screen check left the client on "
                                    + (shown == null ? "no screen" : shown.getClass().getName()));
                            final Screen settings = screenCheck.settingsScreen(minecraft, title);
                            if (settings != null) {
                                shots = new SettingsScreenshots(title, settings);
                                next(Step.SHOTS);
                                return;
                            }
                        }
                        startWorld(minecraft);
                    }
                }
                case SHOTS -> {
                    shots.tick(minecraft);
                    if (shots.done()) {
                        check(shots.problem() == null, "the settings screenshots: " + shots.problem());
                        McMMOMod.LOGGER.info("mcMMO client smoke: settings screenshots saved: {}", shots.taken());
                        startWorld(minecraft);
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
                    if (serverPlayer != null) {
                        check(forwardCount.applyAsInt("playerJoin") > joinsBefore,
                                "the player has a profile, but the join forward never reached mcMMO");
                        next(Step.STATS);
                    } else {
                        server.execute(() -> trackIfReady(server));
                    }
                }
                case STATS -> {
                    final IntegratedServer server = minecraft.getSingleplayerServer();
                    check(server != null, "the world's server went away before /" + STATS_COMMAND + " ran");
                    if (!statsRequested) {
                        statsRequested = true;
                        server.execute(() -> runStats(server));
                    } else if (statsOutput != null) {
                        checkStats(statsOutput);
                        disconnectsBefore = forwardCount.applyAsInt("playerDisconnect");
                        // The pause menu's "Save and Quit to Title" (PauseScreen), the way a player leaves.
                        minecraft.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE);
                        next(Step.LEAVE);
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
                            "mcMMO still tracks the player after they left world " + round);
                    if (round == 2) {
                        finish(minecraft, "PASS: two new worlds were created and joined, mcMMO's session was each "
                                + "one's server, all " + advancementsLoaded + " of mcMMO's advancements loaded, the "
                                + "player had a profile; /" + LIST_COMMAND + " listed every child skill; /" + RETIRED_COMMAND
                                + " named where its perks went; /" + SUB_SKILL_COMMAND + " answered exactly as /"
                                + SUB_SKILL_STATS_COMMAND + " (the page with its value, then the disabled answer); /"
                                + SKILL_COMMAND + " answered exactly as /"
                                + STATS_COMMAND + ", which rendered Mining with "
                                + "skills.mining_enabled on and answered that it is disabled, naming that key, once "
                                + "the smoke switched it off in settings.toml; " + (screenCheck == null
                                ? "no loader screen check on this loader" : "the loader's screen check held")
                                + "; " + (shots == null ? "no settings screenshots on this loader"
                                : "settings screenshots " + shots.taken())
                                + "; " + (vanillaLoggedOut
                                ? "leaving world 2 ran the disconnect forward"
                                : "vanilla skipped the logout on world 2's quit (its shutdown race)"));
                        return;
                    }
                    final int saved = store.loadProfile(player, playerName, 0).getSkillLevel(PrimarySkillType.MINING);
                    check(saved == expectedMining, "Mining was " + expectedMining + " in world 1 and "
                            + saved + " on disk after leaving it, so the profile was not saved");
                    McMMOMod.LOGGER.info("mcMMO client smoke: world 1 left; {}, Mining {} on disk", vanillaLoggedOut
                            ? "the disconnect forward ran" : "vanilla skipped the logout (its shutdown race)", saved);
                    next(Step.FLIP);
                }
                case FLIP -> {
                    // The title screen itself: a quit can pass through a "Saving world" screen first.
                    if (shown instanceof TitleScreen) {
                        switchMiningOff(minecraft);
                        round = 2;
                        startWorld(minecraft);
                    }
                }
                case DONE -> {
                }
            }
        } catch (RuntimeException | AssertionError e) {
            McMMOMod.LOGGER.error("mcMMO client smoke failed in {} (world {})", step, round, e);
            fail(minecraft, e.toString());
        }
    }

    /** Before any world: the loader loaded settings.toml, and the switch this smoke turns off is on. */
    private void checkSettingsBeforeAnyWorld() {
        final McMMOSettingsSpec settings = McMMOSettingsSpec.get();
        check(settings.spec().isLoaded(), "config/" + McMMOSettingsSpec.FILE_NAME + " is not loaded at the title "
                + "screen, so no loader registered mcMMO's settings");
        miningSwitch = settings.catalogue().stream().filter(row -> row.id().equals(MINING_SWITCH)).findFirst()
                .orElseThrow(() -> new AssertionError("the settings catalogue has no " + MINING_SWITCH + " row"));
        check(Boolean.TRUE.equals(settings.value(miningSwitch)), "skills." + MINING_SWITCH + " is already false in "
                + "config/" + McMMOSettingsSpec.FILE_NAME + " (an earlier run that stopped mid-way leaves it so): set it "
                + "back to true; this run changes nothing it did not set");
    }

    /** Title screen, between the worlds: what the settings screen does on Done. Read back from disk. */
    private void switchMiningOff(Minecraft minecraft) {
        final McMMOSettingsSpec settings = McMMOSettingsSpec.get();
        settings.set(miningSwitch, false);
        settings.spec().save();
        flipped = true;
        final Path toml = minecraft.gameDirectory.toPath().resolve("config").resolve(McMMOSettingsSpec.FILE_NAME);
        final String text;
        try {
            text = Files.readString(toml, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("could not read " + toml + " back after saving it: " + e);
        }
        check(text.matches("(?s).*\\b" + MINING_SWITCH + "\\s*=\\s*false\\b.*"),
                toml + " does not say " + MINING_SWITCH + " = false after the save");
        McMMOMod.LOGGER.info("mcMMO client smoke: skills.{} switched off in {}; creating world 2", MINING_SWITCH, toml);
    }

    private void startWorld(Minecraft minecraft) {
        sessionChecked = false;
        sessionProblem = null;
        store = null;
        serverPlayer = null;
        statsRequested = false;
        statsOutput = null;
        skillCommandOutput = null;
        retiredOutput = null;
        subSkillOutput = null;
        subSkillStatsOutput = null;
        foreignSubSkillOutput = null;
        joinsBefore = forwardCount.applyAsInt("playerJoin");
        createWorld(minecraft, shown);
        next(Step.WORLD);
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

    /**
     * Server thread: once the player is tracked, keep the vanilla player (for hasDisconnected() after the quit) and,
     * in world 1, add Mining levels that only a save can put on disk.
     */
    private void trackIfReady(IntegratedServer server) {
        final McMMOPlayer mmoPlayer = UserManager.getPlayer(player);
        if (mmoPlayer == null || serverPlayer != null) {
            return;
        }
        // Not there yet: try again next tick (PROFILE's timeout reports it).
        final ServerPlayer vanilla = server.getPlayerList().getPlayer(player);
        if (vanilla == null) {
            return;
        }
        if (round == 1) {
            mmoPlayer.getProfile().addLevels(PrimarySkillType.MINING, LEVELS_ADDED);
            expectedMining = mmoPlayer.getProfile().getSkillLevel(PrimarySkillType.MINING);
        }
        McMMOMod.LOGGER.info("mcMMO client smoke: {} has a profile in world {}; Mining is {}", playerName, round,
                mmoPlayer.getProfile().getSkillLevel(PrimarySkillType.MINING));
        serverPlayer = vanilla;
    }

    /**
     * Server thread: in world 1 the bare {@code /mcstats} list and {@code /acrobatics} first, then {@code /mining} and
     * {@code /mcstats mining}. {@link #statsOutput} is written last because the client thread reads it as the signal
     * that all of them have run.
     */
    private void runStats(IntegratedServer server) {
        if (round == 1) {
            listOutput = perform(server, LIST_COMMAND);
            retiredOutput = perform(server, RETIRED_COMMAND);
            foreignSubSkillOutput = perform(server, FOREIGN_SUB_SKILL_COMMAND);
        }
        subSkillOutput = perform(server, SUB_SKILL_COMMAND);
        subSkillStatsOutput = perform(server, SUB_SKILL_STATS_COMMAND);
        skillCommandOutput = perform(server, SKILL_COMMAND);
        statsOutput = perform(server, STATS_COMMAND);
    }

    /**
     * Server thread: {@code command} dispatched the way the player typing it is, through the server's command
     * dispatcher on the player's own command stack, with its output recorded instead of sent to chat.
     */
    private List<String> perform(IntegratedServer server, String command) {
        final List<String> lines = new ArrayList<>();
        final CommandSource recorder = new CommandSource() {
            @Override
            public void sendSystemMessage(Component message) {
                lines.add(message.getString());
            }

            @Override
            public boolean acceptsSuccess() {
                return true;
            }

            @Override
            public boolean acceptsFailure() {
                return true;
            }

            @Override
            public boolean shouldInformAdmins() {
                return false;
            }
        };
        server.getCommands().performPrefixedCommand(serverPlayer.createCommandSourceStack().withSource(recorder), command);
        McMMOMod.LOGGER.info("mcMMO client smoke: /{} in world {} answered {} line(s): {}", command, round,
                lines.size(), lines);
        return List.copyOf(lines);
    }

    /**
     * TODO.md 88.B: the bare list names every child skill, with its level and parents and no XP figure. The list once
     * looped the non-child skills only, so Salvage and Smelting were missing while {@code /mcstats salvage} worked.
     */
    private void checkList(List<String> lines) {
        final List<PrimarySkillType> children = McMMOMod.getSkillTools().getChildSkills();
        check(!children.isEmpty(), "there are no child skills, so /" + LIST_COMMAND + " proves nothing about them");
        for (PrimarySkillType child : children) {
            final String name = McMMOMod.getSkillTools().getLocalizedSkillName(ExpectedLocale.current(), child);
            check(lines.stream().anyMatch(line -> line.startsWith(name + ": Lv.") && line.contains("(child of ")
                            && !line.contains(" XP)")),
                    "/" + LIST_COMMAND + " does not list the child skill " + name + " (TODO.md 88.B): " + lines);
        }
    }

    /**
     * TODO.md 88.D, world 1: Double Drops' page names the sub-skill and Mining and carries its current value (the
     * player's Mining is above its unlock level, 1). A sub-skill of another skill is refused and Mining's are named.
     */
    private void checkSubSkillPage(String miningName) {
        final SubSkillType doubleDrops = SubSkillType.MINING_DOUBLE_DROPS;
        check(!subSkillOutput.isEmpty() && subSkillOutput.get(0).contains(doubleDrops.getLocaleName(ExpectedLocale.current()))
                        && subSkillOutput.get(0).contains("(" + miningName + ")"),
                "/" + SUB_SKILL_COMMAND + " did not render Double Drops' page (TODO.md 88.D): " + subSkillOutput);
        final String value = doubleDrops.getLocaleStatDescription(ExpectedLocale.current());
        check(subSkillOutput.stream().anyMatch(line -> line.contains(value)),
                "/" + SUB_SKILL_COMMAND + " has no '" + value + "' line, so the page lost its current value: "
                        + subSkillOutput);
        check(foreignSubSkillOutput.size() == 1 && foreignSubSkillOutput.get(0).contains("has no sub-skill called roll")
                        && foreignSubSkillOutput.get(0).contains("double-drops"),
                "/" + FOREIGN_SUB_SKILL_COMMAND + " was not refused with Mining's sub-skills named: "
                        + foreignSubSkillOutput);
    }

    private void checkStats(List<String> lines) {
        // TODO.md 88.A: /mining is /mcstats mining with the token fixed, in both worlds (world 2: the disabled answer).
        check(lines.equals(skillCommandOutput), "/" + SKILL_COMMAND + " did not answer what /" + STATS_COMMAND
                + " did (TODO.md 88.A): " + skillCommandOutput + " vs " + lines);
        // TODO.md 88.D: the sub-skill page in its two spellings, from one builder, in both worlds.
        check(subSkillOutput.equals(subSkillStatsOutput), "/" + SUB_SKILL_COMMAND + " did not answer what /"
                + SUB_SKILL_STATS_COMMAND + " did (TODO.md 88.D): " + subSkillOutput + " vs " + subSkillStatsOutput);
        final String name = McMMOMod.getSkillTools().getLocalizedSkillName(ExpectedLocale.current(), PrimarySkillType.MINING);
        final String disabledLine = name + DISABLED_SUFFIX;
        final boolean disabled = lines.stream().anyMatch(line -> line.startsWith(disabledLine));
        if (round == 1) {
            check(!disabled, "/" + STATS_COMMAND + " says '" + disabledLine + "' with skills." + MINING_SWITCH
                    + " on: " + lines);
            // The screen's header names the skill; a refusal ("has not loaded yet", "Unknown skill") does not.
            check(lines.size() > 1 && lines.get(0).contains(name), "/" + STATS_COMMAND + " did not render "
                    + name + "'s screen: " + lines);
            checkList(listOutput);
            check(retiredOutput.size() == 1 && retiredOutput.get(0).startsWith("Acrobatics is not a skill")
                            && retiredOutput.get(0).contains("Parkour"),
                    "/" + RETIRED_COMMAND + " did not say where the retired skill went (TODO.md 88.A): " + retiredOutput);
            checkSubSkillPage(name);
        } else {
            // TODO.md 88.D: a page never shows under a skill that is off; it answers as the skill screen does.
            check(subSkillOutput.equals(lines), "/" + SUB_SKILL_COMMAND + " did not give /" + STATS_COMMAND
                    + "'s disabled answer word for word (TODO.md 88.D): " + subSkillOutput + " vs " + lines);
            check(disabled, "skills." + MINING_SWITCH + " is false in settings.toml, but /" + STATS_COMMAND
                    + " did not answer '" + disabledLine + "': " + lines);
            check(lines.get(0).contains("'skills." + MINING_SWITCH + "' in config/" + McMMOSettingsSpec.FILE_NAME),
                    "the disabled line does not say where to switch it back on (ruling 22): " + lines.get(0));
        }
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
        McMMOMod.LOGGER.info("mcMMO client smoke: {} done after {} ticks (world {}), now {}", step, ticksInStep, round,
                nextStep);
        step = nextStep;
        ticksInStep = 0;
    }

    private static void check(boolean condition, String failure) {
        if (!condition) {
            throw new AssertionError(failure);
        }
    }

    private String detail(Minecraft minecraft) {
        return " (world " + round + ", screen " + (shown == null ? "none" : shown.getClass().getName())
                + ", level " + (minecraft.level != null) + ", server " + (minecraft.getSingleplayerServer() != null)
                + ", joins " + forwardCount.applyAsInt("playerJoin") + ")";
    }

    private void fail(Minecraft minecraft, String why) {
        finish(minecraft, "FAIL: " + step + " (world " + round + "): " + why);
    }

    private void finish(Minecraft minecraft, String outcome) {
        step = Step.DONE;
        String written = outcome;
        if (flipped) {
            // The switch goes back on, PASS or FAIL: the game dir outlives the run, and the next one checks it is on.
            try {
                McMMOSettingsSpec.get().set(miningSwitch, true);
                McMMOSettingsSpec.get().spec().save();
                McMMOMod.LOGGER.info("mcMMO client smoke: skills.{} switched back on", MINING_SWITCH);
            } catch (RuntimeException e) {
                McMMOMod.LOGGER.error("mcMMO client smoke: could not switch skills.{} back on", MINING_SWITCH, e);
                written = "FAIL: could not switch skills." + MINING_SWITCH + " back on (" + e + "); the run was: "
                        + outcome;
            }
        }
        McMMOMod.LOGGER.info("mcMMO client smoke: {}", written);
        try {
            Files.writeString(result, written + "\n", StandardCharsets.UTF_8);
        } catch (IOException e) {
            // Without the file the harness fails anyway; say why.
            McMMOMod.LOGGER.error("mcMMO client smoke: could not write the result to {}", result, e);
        }
        minecraft.stop();
    }
}
