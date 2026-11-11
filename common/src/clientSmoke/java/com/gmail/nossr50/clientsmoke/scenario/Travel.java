package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.skills.movement.Medium;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The movement skills' measuring tape (TODO.md §87.C7, call 2). {@code TravelRecordProbeMixin} samples the tracked
 * player at the end of every server tick, the phase every loader's end-tick forward (and so mcMMO's movement tracker)
 * runs in, with no packet handled between: the positions are the ones mcMMO sees. What a window of ticks should pay is
 * then restated HERE from the design (experience.yml's comments and C7-M1/M2), never by calling mcMMO, so a scenario
 * never grades mcMMO with mcMMO's own arithmetic.
 *
 * <p>Every action is the client's own input (call 3): keys held through {@link KeyMapping}, re-asserted every tick
 * (C4's lesson: the client reads its keys at the start of a tick), and the client's look set on every held tick.
 */
public final class Travel {

    /** One server tick of the tracked player, read where mcMMO reads it. */
    record Sample(int tick, long nanos, Vec3 pos, boolean sprinting, boolean inWater, boolean fallFlying, boolean shift,
            boolean onGround, boolean passenger, boolean moveKey, boolean creative) {
    }

    /** What a window of samples should pay, restated, plus what it shows the player did. */
    record Tally(Map<Medium, Double> travel, Map<Medium, Double> unclamped, double stealth, double stealthUnclamped,
            Map<Medium, double[]> mediumMotion, double[] stealthMotion, double[] crouchedNoKey, double[] crouchedWater,
            double[] creativeSprint, double[] walked, int ticks, double tps) {

        /** The raw (pre-multiplier) XP the window restates for {@code skill}. */
        double raw(PrimarySkillType skill) {
            if (skill == PrimarySkillType.STEALTH) {
                return stealth;
            }
            for (Medium medium : Medium.values()) {
                if (medium.primarySkill() == skill) {
                    return travel.get(medium);
                }
            }
            return 0.0D;
        }

        /**
         * The speed over the ticks that moved {@code motion} ({@code [blocks, ticks]}): per server tick (x 20, what the
         * clamp compares with the reference) and in blocks per real second at the window's measured tick rate. They
         * differ when the integrated server runs below 20 TPS: the client still moves 20 times a second, so each server
         * tick sees a longer step (ruling 9 asks for the real speed).
         */
        String speed(double[] motion) {
            return motion[1] == 0 ? "n/a" : String.format("%.2f b/s per tick x 20 = %.2f b/s real at %.1f TPS, "
                    + "over %.0f ticks", motion[0] / motion[1] * 20.0D, motion[0] / motion[1] * tps, tps, motion[1]);
        }
    }

    /** Below this a tick is standing still; above the other it is a teleport (C7-M1, restated). */
    static final double MIN_DELTA = 1.0E-4D;
    static final double TELEPORT_DELTA = 10.0D;
    private static final int MAX_SAMPLES = 20 * 60 * 5;

    private static volatile UUID tracked;
    private static final List<Sample> SAMPLES = new ArrayList<>();

    private Travel() {
    }

    // --- the record (server thread) ---------------------------------------------------------------------------------

    /** Called by {@code TravelRecordProbeMixin} at the end of every server tick. */
    public static void record(MinecraftServer server) {
        final UUID id = tracked;
        if (id == null) {
            return;
        }
        final ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player == null) {
            return;
        }
        final Input input = player.getLastClientInput();
        final Sample sample = new Sample(server.getTickCount(), System.nanoTime(), player.position(), player.isSprinting(),
                player.isInWater(), player.isFallFlying(), player.isShiftKeyDown(), player.onGround(),
                player.isPassenger(), input.forward() || input.backward() || input.left() || input.right(),
                player.gameMode.getGameModeForPlayer() == GameType.CREATIVE);
        synchronized (SAMPLES) {
            if (SAMPLES.size() >= MAX_SAMPLES) {
                SAMPLES.remove(0);
            }
            SAMPLES.add(sample);
        }
    }

    /** Server thread: record the scenario's player from the next tick on, from an empty record. */
    static void track(ScenarioContext ctx) {
        synchronized (SAMPLES) {
            SAMPLES.clear();
        }
        tracked = ctx.player().getUUID();
    }

    /** Any thread: stop recording (every scenario's start and verdict). */
    static void stop() {
        tracked = null;
        synchronized (SAMPLES) {
            SAMPLES.clear();
        }
    }

    private static List<Sample> samples() {
        synchronized (SAMPLES) {
            return List.copyOf(SAMPLES);
        }
    }

    // --- the client's input (client thread) -------------------------------------------------------------------------

    enum Key {
        UP, SPRINT, SHIFT, JUMP, USE;

        KeyMapping of(Options options) {
            return switch (this) {
                case UP -> options.keyUp;
                case SPRINT -> options.keySprint;
                case SHIFT -> options.keyShift;
                case JUMP -> options.keyJump;
                case USE -> options.keyUse;
            };
        }
    }

    /** Client thread: every key this class presses, up (the runner calls it at every scenario's start and verdict). */
    static void releaseKeys(Minecraft minecraft) {
        for (Key key : Key.values()) {
            key.of(minecraft.options).setDown(false);
        }
    }

    /** Client thread: the client player looking along +z (yaw 0, the runway), at {@code pitch} (positive is down). */
    static void face(Minecraft minecraft, float pitch) {
        final var player = minecraft.player;
        player.setYRot(0.0F);
        player.setXRot(pitch);
        player.yRotO = player.getYRot();
        player.xRotO = player.getXRot();
    }

    /**
     * Client thread: {@code keys} held (and every other key of {@link Key} up), the look along +z at {@code pitch},
     * re-asserted every tick, for {@code ticks} ticks or until {@code until} holds on the client, whichever is first.
     * Toggle-sprint and toggle-crouch are switched off first, so a held key means held.
     */
    static Step hold(String what, int ticks, float pitch, Predicate<ScenarioContext> until, Key... keys) {
        return new Step() {
            private int left = -1;

            @Override
            public boolean tick(ScenarioContext ctx) {
                final Minecraft minecraft = ctx.minecraft();
                if (left < 0) {
                    left = Math.max(1, ticks);
                    minecraft.options.toggleSprint().set(false);
                    minecraft.options.toggleCrouch().set(false);
                }
                face(minecraft, pitch);
                for (Key key : Key.values()) {
                    boolean down = false;
                    for (Key held : keys) {
                        down |= held == key;
                    }
                    key.of(minecraft.options).setDown(down);
                }
                return left-- <= 0 || until.test(ctx);
            }

            @Override
            public String what() {
                return what;
            }
        };
    }

    static Step hold(String what, int ticks, Key... keys) {
        return hold(what, ticks, 0.0F, ctx -> false, keys);
    }

    static Step letGo() {
        return Step.client("let go of every key", ctx -> releaseKeys(ctx.minecraft()));
    }

    // --- the arena (server thread) ----------------------------------------------------------------------------------

    /** The runway's length along +z, from the arena's origin: a 6 s sprint covers ~34 blocks. */
    static final int RUNWAY = 100;

    /** Server thread: nothing but the player on the runway (a wandering animal would block it) and air above it. */
    static void clearRunway(ScenarioContext ctx) {
        final BlockPos origin = ctx.origin();
        final AABB box = new AABB(origin.getX() - 3, origin.getY() - 3, origin.getZ() - 2, origin.getX() + 4,
                origin.getY() + 70, origin.getZ() + RUNWAY + 2);
        for (Entity entity : ctx.level().getEntities((Entity) null, box, e -> !(e instanceof ServerPlayer))) {
            entity.discard();
        }
    }

    /**
     * Server thread: a channel two blocks deep, three wide, {@code RUNWAY} long, cut into the ground along +z (C7-M5:
     * the superflat ground is three blocks over bedrock), and the player standing on its floor at its start.
     */
    static void channel(ScenarioContext ctx) {
        for (int z = 1; z <= RUNWAY; z++) {
            for (int x = -1; x <= 1; x++) {
                for (int y = -2; y <= -1; y++) {
                    ctx.place(ctx.at(x, y, z), net.minecraft.world.level.block.Blocks.WATER.defaultBlockState());
                }
            }
        }
        final BlockPos start = ctx.at(0, -2, 2);
        ctx.player().connection.teleport(start.getX() + 0.5D, start.getY(), start.getZ() + 0.5D, 0.0F, 0.0F);
    }

    // --- a window and its score -------------------------------------------------------------------------------------

    /**
     * Server thread, one task: the window starts at the last recorded tick, and every skill's level and XP is
     * snapshotted at that same moment, so the XP paid and the ticks restated cover the same ticks.
     */
    static Step begin(String key) {
        return Step.server("start measuring " + key, ctx -> {
            final List<Sample> now = samples();
            require(!now.isEmpty(), "no server tick was recorded (TravelRecordProbeMixin never ran)");
            // The tick number, not the index, places the window: the record is trimmed from the front at its cap.
            ctx.remember(key + ".firstTick", now.get(now.size() - 1).tick());
            ctx.remember(key + ".before", Snapshot.of(ctx));
            ctx.remember(key + ".endServerTick", ctx.forwards("endServerTick"));
        });
    }

    /** Every skill's level and raw XP at a window's start. */
    record Snapshot(Map<PrimarySkillType, String> skills, Map<PrimarySkillType, Integer> levels,
            Map<PrimarySkillType, Float> xp) {

        static Snapshot of(ScenarioContext ctx) {
            final Map<PrimarySkillType, Integer> levels = new EnumMap<>(PrimarySkillType.class);
            final Map<PrimarySkillType, Float> xp = new EnumMap<>(PrimarySkillType.class);
            for (PrimarySkillType skill : com.gmail.nossr50.util.skills.SkillTools.NON_CHILD_SKILLS) {
                levels.put(skill, ctx.skillLevel(skill));
                xp.put(skill, ctx.xp(skill));
            }
            return new Snapshot(ctx.skillSnapshot(), levels, xp);
        }
    }

    /** Server thread: the window from {@link #begin} to the last recorded tick, restated. */
    static Tally tally(ScenarioContext ctx, String key) {
        final int firstTick = ctx.recallInt(key + ".firstTick");
        final List<Sample> all = samples();
        int start = -1;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).tick() == firstTick) {
                start = i;
            }
        }
        require(start >= 0, "the window's first tick " + firstTick + " is no longer in the record");
        return tally(all.subList(start, all.size()));
    }

    /** The restatement (C7-M1 / M2), over consecutive samples; the first sample is the baseline. */
    static Tally tally(List<Sample> window) {
        final ExperienceConfig experience = McMMOMod.getExperienceConfig();
        final Map<Medium, Double> travel = new EnumMap<>(Medium.class);
        final Map<Medium, Double> unclamped = new EnumMap<>(Medium.class);
        final Map<Medium, double[]> motion = new EnumMap<>(Medium.class);
        for (Medium medium : Medium.values()) {
            travel.put(medium, 0.0D);
            unclamped.put(medium, 0.0D);
            motion.put(medium, new double[2]);
        }
        final double sneakBaseline = experience.getSneakBaselineXpPerSecond();
        final double sneakRef = experience.getSneakReferenceSpeed();
        final boolean inputRequired = experience.isSneakInputRequired();
        double stealth = 0;
        double stealthUnclamped = 0;
        final double[] stealthMotion = new double[2];
        final double[] crouchedNoKey = new double[2];
        final double[] crouchedWater = new double[2];
        final double[] creativeSprint = new double[2];
        final double[] walked = new double[2];
        for (int i = 1; i < window.size(); i++) {
            final Sample previous = window.get(i - 1);
            final Sample s = window.get(i);
            require(s.tick() == previous.tick() + 1, "the record skips from tick " + previous.tick() + " to "
                    + s.tick());
            final double dx = s.pos().x - previous.pos().x;
            final double dz = s.pos().z - previous.pos().z;
            final double d = Math.sqrt(dx * dx + dz * dz);
            final boolean travelled = d >= MIN_DELTA && d <= TELEPORT_DELTA;
            if (!travelled) {
                continue;
            }
            if (s.creative()) {
                // mcMMO refuses every XP gain in creative (§87.A M3): whatever the tick is worth is lost.
                if (s.sprinting() && !s.shift()) {
                    add(creativeSprint, d);
                }
                continue;
            }
            if (s.shift()) {
                if (s.inWater()) {
                    add(crouchedWater, d);
                }
                final boolean onFoot = s.onGround() && !s.inWater() && !s.fallFlying() && !s.passenger();
                if (onFoot && !s.moveKey()) {
                    add(crouchedNoKey, d);
                }
                if (onFoot && (s.moveKey() || !inputRequired)) {
                    stealth += sneakBaseline * Math.min(d, sneakRef / 20.0D) / sneakRef;
                    stealthUnclamped += sneakBaseline * d / sneakRef;
                    add(stealthMotion, d);
                }
                continue;
            }
            if (s.passenger()) {
                continue;
            }
            final Medium medium = s.fallFlying() ? Medium.AIR : s.inWater() ? Medium.WATER : s.sprinting()
                    ? Medium.LAND : null;
            if (medium == null) {
                add(walked, d);
                continue;
            }
            final double ref = experience.getMovementReferenceSpeed(medium);
            final double rate = experience.getMovementBaselineXpPerSecond()
                    * experience.getMovementMediumMultiplier(medium);
            travel.merge(medium, rate * Math.min(d, ref / 20.0D) / ref, Double::sum);
            unclamped.merge(medium, rate * d / ref, Double::sum);
            add(motion.get(medium), d);
        }
        final double seconds = window.size() < 2 ? 0.0D
                : (window.get(window.size() - 1).nanos() - window.get(0).nanos()) / 1.0e9D;
        final double tps = seconds <= 0.0D ? 0.0D : (window.size() - 1) / seconds;
        return new Tally(travel, unclamped, stealth, stealthUnclamped, motion, stealthMotion, crouchedNoKey,
                crouchedWater, creativeSprint, walked, window.size() - 1, tps);
    }

    private static void add(double[] motion, double d) {
        motion[0] += d;
        motion[1]++;
    }

    /**
     * Server thread: {@code skill} was paid what the window restates, within the carried remainder (C7-M2: the paid
     * whole XP is within 1 of the restated sum, before multipliers), and nothing else moved. The restated sum must be at
     * least {@code minimum}, or the window did not travel enough to judge (INCONCLUSIVE); under the control it is, and
     * nothing is paid: FAIL. The end-tick forward must have run through the window.
     */
    static Tally checkPaid(ScenarioContext ctx, String key, PrimarySkillType skill, double minimum, String did) {
        final Tally tally = tally(ctx, key);
        require(ctx.forwards("endServerTick") > ctx.recallInt(key + ".endServerTick"), "the endServerTick forward "
                + "never ran during " + key);
        final double expected = tally.raw(skill);
        require(expected >= minimum, key + ": the window restates only " + String.format("%.2f", expected) + " "
                + skill + " XP (" + did + "), below the " + minimum + " it needs to judge a rate");
        final double paid = paidRaw(ctx, key, skill);
        check(paid > expected - 1.0D - 1e-6 && paid < expected + 1.0D + 1e-6, key + ": " + skill + " paid "
                + String.format("%.3f", paid) + " raw XP, the window restates " + String.format("%.3f", expected)
                + " (within 1; " + did + ")");
        nothingElseMoved(ctx, key, skill);
        return tally;
    }

    /** Server thread: no skill moved at all over the window. */
    static Tally checkNothingPaid(ScenarioContext ctx, String key) {
        final Tally tally = tally(ctx, key);
        require(ctx.forwards("endServerTick") > ctx.recallInt(key + ".endServerTick"), "the endServerTick forward "
                + "never ran during " + key);
        nothingElseMoved(ctx, key, null);
        return tally;
    }

    /** {@code skill}'s XP gained over the window, divided back to raw by its own and the global multipliers. */
    static double paidRaw(ScenarioContext ctx, String key, PrimarySkillType skill) {
        final Snapshot before = ctx.recall(key + ".before", Snapshot.class);
        require(before.levels().get(skill) == ctx.skillLevel(skill), key + ": " + skill + " levelled up during the "
                + "window (" + before.levels().get(skill) + " -> " + ctx.skillLevel(skill) + "); the level that holds "
                + "the gain is wrong");
        final float factor = BlockSweeps.scaledXp(skill, 1.0D);
        require(factor > 0, skill + "'s XP multiplier is 0 in experience.yml");
        return (ctx.xp(skill) - before.xp().get(skill)) / factor;
    }

    private static void nothingElseMoved(ScenarioContext ctx, String key, PrimarySkillType except) {
        final Snapshot before = ctx.recall(key + ".before", Snapshot.class);
        final List<String> moved = new ArrayList<>();
        for (String line : ctx.movedSince(before.skills())) {
            if (except == null || !line.startsWith(except + " ")) {
                moved.add(line);
            }
        }
        check(moved.isEmpty(), key + ": skills that must not move did: " + moved);
    }
}
