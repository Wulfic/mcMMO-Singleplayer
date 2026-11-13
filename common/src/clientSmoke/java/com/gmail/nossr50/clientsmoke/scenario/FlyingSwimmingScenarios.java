package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.clientsmoke.scenario.Travel.Key;
import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.skills.movement.Medium;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Flying's and Swimming's passives (TODO.md §87.E5a): Fleet Footed (air) and Glide on each tick's STEP (owner ruling 22),
 * Fleet Footed (water), Lead Lungs and Solar Wings. Every factor is restated from the loaded advanced.yml (the ramp
 * {@code MaxBonus × min(L / MaxBonusLevel, 1)}) and skillranks.yml (0 below the unlock); nothing is asked of
 * {@code MovementManager}. The world effect is the client's own movement or the server's own counters: the elytra step
 * is read on the client, the swim pace from the positions the client reported, the air and the elytra's wear on the
 * server.
 *
 * <p>Under the unhooked control the step scale ({@code ControlGlideProbeMixin}), every attribute write
 * ({@code ControlAttributeProbeMixin}), the air top-up and the repair ({@code ControlMovementProbeMixin}) are cut: every
 * scenario has a half that must FAIL there.
 */
final class FlyingSwimmingScenarios {

    /** Every step / velocity ratio is exact up to the rounding of a position near 10^3 (measured ≤ 1e-12). */
    private static final double RATIO_TOLERANCE = 1e-6D;
    /** Below these the ratio is noise over a tiny number: the tick is not scored. */
    private static final double MIN_HORIZONTAL = 0.05D;
    private static final double MIN_VERTICAL = 0.01D;
    /** Ticks a glide must score in each axis for its ratio to mean anything. */
    private static final int MIN_SCORED_TICKS = 30;
    private static final int GLIDE_START = 60;
    private static final int GLIDE_STOP = 14;
    private static final int GLIDE_TICKS = 200;
    private static final float GLIDE_PITCH = 20.0F;
    private static final int SWIM_TICKS = 80;
    /** Measured slowest: vanilla's floor walk at efficiency 0 against the shipped 0.5 (TODO.md §87.E5a). */
    private static final double MIN_SWIM_RATIO = 1.4D;
    private static final int LUNG_TICKS = 100;
    private static final int SHAFT_X = 6;
    private static final int SHAFT_Z = 6;
    /** Solar Wings' interval for this scenario: a pace, overridden so a round is 70 ticks, not 350. */
    private static final int SOLAR_INTERVAL = 20;
    private static final int SOLAR_TICKS = 70;
    private static final int SOLAR_START_DAMAGE = 100;
    private static final int TIMEOUT_TICKS = 20 * 60 * 4;

    private FlyingSwimmingScenarios() {
    }

    static List<Scenario> all() {
        return List.of(glideStep(), waterFleetFooted(), leadLungs(), solarWings());
    }

    // --- the restated factors ---------------------------------------------------------------------------------------

    private static AdvancedConfig advanced() {
        return McMMOMod.getAdvancedConfig();
    }

    private static double ramp(double max, int maxLevel, int level) {
        return maxLevel <= 0 ? max : max * Math.min(1.0D, (double) level / maxLevel);
    }

    private static boolean unlocked(SubSkillType subSkill, int level) {
        return level >= Anvils.unlockLevel(subSkill, 1);
    }

    /** Fleet Footed (air): the fraction added to each tick's horizontal step. */
    private static double airForward(int flying) {
        return unlocked(SubSkillType.FLYING_FLEET_FOOTED, flying) ? ramp(advanced().getFleetFootedMaxBonus(Medium.AIR),
                advanced().getFleetFootedMaxBonusLevel(Medium.AIR), flying) : 0.0D;
    }

    /** Glide: the fraction taken off each tick's downward step, capped at 0.9 (advanced.yml: "so you can still land"). */
    private static double glideCut(int flying) {
        final double cap = Math.min(0.9D, Math.max(0.0D, advanced().getGlideMaxDescentReduction()));
        return unlocked(SubSkillType.FLYING_GLIDE, flying) ? ramp(cap, advanced().getGlideMaxBonusLevel(), flying) : 0.0D;
    }

    /** Fleet Footed (water): the addition to {@code water_movement_efficiency}. */
    private static double waterBonus(int swimming) {
        return unlocked(SubSkillType.SWIMMING_FLEET_FOOTED, swimming) ? ramp(advanced().getFleetFootedMaxBonus(
                Medium.WATER), advanced().getFleetFootedMaxBonusLevel(Medium.WATER), swimming) : 0.0D;
    }

    /** Lead Lungs: air ticks restored per submerged tick, capped at 0.95 (vanilla drains 1). */
    private static double lungTopUp(int swimming) {
        final double cap = Math.min(0.95D, Math.max(0.0D, advanced().getLeadLungsMaxAirTopUpPerTick()));
        return unlocked(SubSkillType.SWIMMING_LEAD_LUNGS, swimming)
                ? ramp(cap, advanced().getLeadLungsMaxBonusLevel(), swimming) : 0.0D;
    }

    private static void command(ScenarioContext ctx, String command) {
        ctx.server().getCommands().performPrefixedCommand(ctx.server().createCommandSourceStack(), command);
    }

    // --- Fleet Footed (air) + Glide ---------------------------------------------------------------------------------

    /** One client tick of a glide: how far it moved, and the velocity it carries into the next. */
    private record GlideSample(double stepH, double velocityH, double stepY, double velocityY) {
    }

    private record GlideRecord(List<GlideSample> samples, int stalled) {
    }

    /**
     * Each tick of a glide moves the player by exactly its velocity × (1 + Fleet Footed) across and × (1 − Glide) down,
     * read on the client, where a player's flight is simulated: at Flying 0 by the velocity alone, at 299 Fleet Footed
     * only (Glide unlocks at 300), at 1000 both. The pre-ruling-22 mixin scaled the stored velocity and moved by it, so
     * its every ratio was 1.
     */
    static Scenario glideStep() {
        final List<Step> steps = new ArrayList<>();
        for (int flying : new int[] {0, 299, 1000}) {
            steps.add(glideRound(flying));
        }
        return new Scenario("flying.glide.step", "Flying 0 moves by vanilla's velocity alone", TIMEOUT_TICKS, steps);
    }

    private static Step glideRound(int flying) {
        final String key = "glide." + flying;
        return Step.sequence("glide at Flying " + flying, List.of(
                Step.server("an elytra; Flying " + flying + "; " + GLIDE_START + " blocks up", ctx -> {
                    Rolls.set(Rolls.Mode.OFF);
                    // The glide would pay Flying, and at 0 that pay reaches 1, where Fleet Footed unlocks (smoke 2).
                    TravelXp.freeze(true);
                    Travel.clearRunway(ctx);
                    ctx.setLevel(PrimarySkillType.FLYING, flying);
                    final ServerPlayer player = ctx.player();
                    player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
                    final BlockPos up = ctx.at(0, GLIDE_START, 2);
                    player.connection.teleport(up.getX() + 0.5D, up.getY(), up.getZ() + 0.5D, 0.0F, 0.0F);
                }),
                Step.untilClient("the client is falling", ctx -> ctx.minecraft().player != null
                        && !ctx.minecraft().player.onGround() && ctx.minecraft().player.getDeltaMovement().y < -0.2D,
                        60, Verdict.Kind.INCONCLUSIVE),
                Step.repeat("open the elytra", 3, () -> Step.sequence("press jump", List.of(
                        Travel.hold("jump", 2, Key.JUMP),
                        Travel.letGo(),
                        Step.waitTicks(5))),
                        ctx -> ctx.minecraft().player.isFallFlying(), "the client never started gliding"),
                Step.untilServer("the server glides", ctx -> ctx.player().isFallFlying(), 20,
                        Verdict.Kind.INCONCLUSIVE),
                recordGlide(key),
                Step.server("land", ctx -> {
                    final ServerPlayer player = ctx.player();
                    require(ctx.skillLevel(PrimarySkillType.FLYING) == flying, "Flying levelled from " + flying + " to "
                            + ctx.skillLevel(PrimarySkillType.FLYING) + " during the glide, so its factors moved");
                    player.stopFallFlying();
                    player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                    final BlockPos down = ctx.at(0, 0, 2);
                    player.connection.teleport(down.getX() + 0.5D, down.getY(), down.getZ() + 0.5D, 0.0F, 0.0F);
                }),
                Step.client("score the glide at Flying " + flying, ctx -> scoreGlide(ctx, key, flying)),
                Step.waitTicks(10)));
    }

    /** Client thread, every tick until the glide is low or long enough: the look held, no key down, each step recorded. */
    private static Step recordGlide(String key) {
        return new Step() {
            private final List<GlideSample> samples = new ArrayList<>();
            private boolean wasGliding;
            private int stalled;
            private int ticks;

            @Override
            public boolean tick(ScenarioContext ctx) {
                final Minecraft minecraft = ctx.minecraft();
                final LocalPlayer player = minecraft.player;
                Travel.face(minecraft, GLIDE_PITCH);
                Travel.releaseKeys(minecraft);
                final boolean gliding = player.isFallFlying();
                if (gliding && wasGliding) {
                    final Vec3 velocity = player.getDeltaMovement();
                    final double dx = player.getX() - player.xo;
                    final double dz = player.getZ() - player.zo;
                    final double stepH = Math.sqrt(dx * dx + dz * dz);
                    if (stepH == 0.0D && velocity.horizontalDistance() > MIN_HORIZONTAL) {
                        stalled++; // the client did not tick its movement (an unloaded chunk): no step to score
                    } else {
                        samples.add(new GlideSample(stepH, velocity.horizontalDistance(), player.getY() - player.yo,
                                velocity.y));
                    }
                }
                wasGliding = gliding;
                final boolean done = ++ticks >= GLIDE_TICKS || player.getY() < ctx.origin().getY() + GLIDE_STOP
                        || (!gliding && !samples.isEmpty());
                if (done) {
                    ctx.remember(key, new GlideRecord(List.copyOf(samples), stalled));
                }
                return done;
            }

            @Override
            public String what() {
                return "glide at pitch " + GLIDE_PITCH + ", each tick's step and velocity recorded on the client";
            }
        };
    }

    private static void scoreGlide(ScenarioContext ctx, String key, int flying) {
        final GlideRecord record = ctx.recall(key, GlideRecord.class);
        final double forward = 1.0D + airForward(flying);
        final double down = 1.0D - glideCut(flying);
        int horizontal = 0;
        int vertical = 0;
        double worstH = 0.0D;
        double worstY = 0.0D;
        double fastest = 0.0D;
        for (GlideSample sample : record.samples()) {
            if (sample.velocityH() > MIN_HORIZONTAL) {
                horizontal++;
                worstH = Math.max(worstH, Math.abs(sample.stepH() / sample.velocityH() - forward));
                fastest = Math.max(fastest, sample.velocityH());
            }
            if (Math.abs(sample.velocityY()) > MIN_VERTICAL) {
                vertical++;
                final double expected = sample.velocityY() < 0.0D ? down : 1.0D;
                worstY = Math.max(worstY, Math.abs(sample.stepY() / sample.velocityY() - expected));
            }
        }
        require(record.stalled() == 0, "the client's movement stalled on " + record.stalled() + " gliding ticks");
        require(horizontal >= MIN_SCORED_TICKS && vertical >= MIN_SCORED_TICKS, "Flying " + flying + ": only "
                + horizontal + " horizontal and " + vertical + " vertical ticks to score");
        check(worstH <= RATIO_TOLERANCE, String.format("Flying %d: a tick's horizontal step / velocity was off %.6f by "
                + "%.3g", flying, forward, worstH));
        check(worstY <= RATIO_TOLERANCE, String.format("Flying %d: a tick's downward step / velocity was off %.6f by "
                + "%.3g", flying, down, worstY));
        ctx.note(String.format("Flying %d: %d + %d ticks scored at step = velocity x %.5f across, x %.5f down; fastest "
                + "%.3f b/tick", flying, horizontal, vertical, forward, down, fastest));
    }

    // --- Fleet Footed (water) ---------------------------------------------------------------------------------------

    /**
     * The channel floor walked forward at Swimming 0 and at 1000: {@code water_movement_efficiency} is vanilla's base +
     * the restated bonus in the water, on the server and on the client, and the walk is faster by the measured floor of
     * {@link #MIN_SWIM_RATIO}; out of the water the bonus is gone.
     */
    static Scenario waterFleetFooted() {
        return new Scenario("swimming.fleet_footed", "Swimming 0 swims at vanilla's pace with vanilla's attribute",
                TIMEOUT_TICKS, List.of(
                swimRound(0),
                swimRound(1000),
                Step.server("faster at 1000; out of the water", ctx -> {
                    final double slow = ctx.recall("speed.0", Double.class);
                    final double fast = ctx.recall("speed.1000", Double.class);
                    check(fast >= slow * MIN_SWIM_RATIO, String.format("Swimming 1000 walked the floor at %.4f b/tick, "
                            + "Swimming 0 at %.4f: not %.1fx", fast, slow, MIN_SWIM_RATIO));
                    ctx.note(String.format("channel floor: %.4f b/tick at Swimming 0, %.4f at 1000 (x%.2f)", slow, fast,
                            fast / slow));
                    final BlockPos dry = ctx.at(3, 0, 2);
                    ctx.player().connection.teleport(dry.getX() + 0.5D, dry.getY(), dry.getZ() + 0.5D, 0.0F, 0.0F);
                }),
                Step.waitTicks(10),
                Step.server("on land the water bonus is gone", ctx -> {
                    final ServerPlayer player = ctx.player();
                    require(!player.isInWater(), "the player is still in the water");
                    final double base = player.getAttribute(Attributes.WATER_MOVEMENT_EFFICIENCY).getBaseValue();
                    check(player.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY) == base, "on land, at Swimming "
                            + ctx.skillLevel(PrimarySkillType.SWIMMING) + ", water_movement_efficiency is "
                            + player.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY) + ", not the base " + base);
                })));
    }

    private static Step swimRound(int swimming) {
        return Step.sequence("swim at Swimming " + swimming, List.of(
                Step.server("the channel; Swimming " + swimming, ctx -> {
                    Rolls.set(Rolls.Mode.OFF);
                    TravelXp.freeze(true);
                    Travel.clearRunway(ctx);
                    ctx.setLevel(PrimarySkillType.SWIMMING, swimming);
                    Travel.channel(ctx);
                }),
                Step.untilClient("the client is in the water", ctx -> ctx.minecraft().player != null
                        && ctx.minecraft().player.isInWater(), 60, Verdict.Kind.INCONCLUSIVE),
                Step.client("look along +z", ctx -> Travel.face(ctx.minecraft(), 0.0F)),
                Step.waitTicks(10),
                Step.server("the walk starts", ctx -> {
                    ctx.remember("start." + swimming, ctx.player().position());
                    ctx.remember("tick." + swimming, ctx.server().getTickCount());
                }),
                Travel.hold("forward along the channel floor", SWIM_TICKS, Key.UP),
                Step.server("the attribute and the pace", ctx -> {
                    final ServerPlayer player = ctx.player();
                    require(player.isInWater(), "the player left the water");
                    require(ctx.skillLevel(PrimarySkillType.SWIMMING) == swimming, "Swimming levelled during the walk");
                    final Vec3 start = ctx.recall("start." + swimming, Vec3.class);
                    final int ticks = ctx.server().getTickCount() - ctx.recallInt("tick." + swimming);
                    final double dx = player.getX() - start.x;
                    final double dz = player.getZ() - start.z;
                    ctx.remember("speed." + swimming, Math.sqrt(dx * dx + dz * dz) / ticks);
                    final double base = player.getAttribute(Attributes.WATER_MOVEMENT_EFFICIENCY).getBaseValue();
                    final double expected = Math.min(1.0D, base + waterBonus(swimming));
                    ctx.remember("expected." + swimming, expected);
                    check(Math.abs(player.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY) - expected) < 1e-9,
                            "Swimming " + swimming + ": the server's water_movement_efficiency is "
                                    + player.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY) + ", expected "
                                    + expected);
                }),
                Step.client("the client has the same attribute", ctx -> {
                    final double expected = ctx.recall("expected." + swimming, Double.class);
                    final double client = ctx.minecraft().player.getAttributeValue(
                            Attributes.WATER_MOVEMENT_EFFICIENCY);
                    check(Math.abs(client - expected) < 1e-9, "Swimming " + swimming + ": the client's "
                            + "water_movement_efficiency is " + client + ", the server's " + expected);
                }),
                Travel.letGo(),
                Step.waitTicks(10)));
    }

    // --- Lead Lungs -------------------------------------------------------------------------------------------------

    /**
     * Held under water in a capped shaft for {@link #LUNG_TICKS} server ticks at Swimming 299, 300 and 1000: vanilla
     * drains one air a tick, and Lead Lungs gives back {@code ⌊carried fraction + n × p⌋}, so the air restored is within
     * one of {@code n × p} (p restated; 0 below the unlock at 300).
     */
    static Scenario leadLungs() {
        return new Scenario("swimming.lead_lungs", "Swimming 299 (below the unlock) drains a full air a tick",
                TIMEOUT_TICKS, List.of(
                Step.server("a shaft of water three deep under a stone cap; the player at its floor", ctx -> {
                    Rolls.set(Rolls.Mode.OFF);
                    for (int y = -3; y <= -1; y++) {
                        final BlockPos water = ctx.at(SHAFT_X, y, SHAFT_Z);
                        ctx.place(water, Blocks.WATER.defaultBlockState());
                        for (Direction side : Direction.Plane.HORIZONTAL) {
                            ctx.place(water.relative(side), Blocks.STONE.defaultBlockState());
                        }
                    }
                    ctx.place(ctx.at(SHAFT_X, 0, SHAFT_Z), Blocks.STONE.defaultBlockState());
                    final BlockPos floor = ctx.at(SHAFT_X, -3, SHAFT_Z);
                    ctx.player().connection.teleport(floor.getX() + 0.5D, floor.getY(), floor.getZ() + 0.5D, 0.0F,
                            0.0F);
                }),
                Step.untilServer("the player's eyes are under water", ctx -> ctx.player().isUnderWater(), 60,
                        Verdict.Kind.INCONCLUSIVE),
                Step.waitTicks(5),
                lungRound(299),
                lungRound(300),
                lungRound(1000),
                Step.server("out of the shaft", ctx -> {
                    final BlockPos out = ctx.at(0, 0, 0);
                    ctx.player().connection.teleport(out.getX() + 0.5D, out.getY(), out.getZ() + 0.5D, 0.0F, 0.0F);
                    ctx.player().setAirSupply(ctx.player().getMaxAirSupply());
                })));
    }

    private static Step lungRound(int swimming) {
        return Step.sequence("held under at Swimming " + swimming, List.of(
                Step.server("Swimming " + swimming + "; full air", ctx -> {
                    ctx.setLevel(PrimarySkillType.SWIMMING, swimming);
                    ctx.player().setAirSupply(ctx.player().getMaxAirSupply());
                    ctx.remember("lungs.tick", ctx.server().getTickCount());
                    ctx.remember("lungs.air", ctx.player().getAirSupply());
                }),
                Step.untilServer(LUNG_TICKS + " server ticks under water", ctx -> ctx.server().getTickCount()
                        >= ctx.recallInt("lungs.tick") + LUNG_TICKS, LUNG_TICKS * 2, Verdict.Kind.INCONCLUSIVE),
                Step.server("the air restored at Swimming " + swimming, ctx -> {
                    final ServerPlayer player = ctx.player();
                    require(player.isUnderWater(), "the player's eyes left the water");
                    final int ticks = ctx.server().getTickCount() - ctx.recallInt("lungs.tick");
                    final int drained = ctx.recallInt("lungs.air") - player.getAirSupply();
                    final int restored = ticks - drained;
                    final double expected = ticks * lungTopUp(swimming);
                    check(Math.abs(restored - expected) < 1.0D + 1e-6, String.format("Swimming %d: %d ticks under water "
                            + "drained %d air, so %d were restored; expected %.3f (+- 1, the carried fraction)",
                            swimming, ticks, drained, restored, expected));
                    ctx.note(String.format("Swimming %d: %d ticks, %d air restored (restated %.3f)", swimming, ticks,
                            restored, expected));
                })));
    }

    // --- Solar Wings ------------------------------------------------------------------------------------------------

    /** One round; its Flying level is read when it runs (the registry is built before mcMMO loads its configs). */
    private record SolarRound(String name, boolean belowUnlock, boolean night, boolean airborne) {

        int flying() {
            final int unlock = Anvils.unlockLevel(SubSkillType.FLYING_SOLAR_WINGS, 1);
            return belowUnlock ? unlock - 1 : unlock;
        }
    }

    /**
     * A worn elytra at damage {@value #SOLAR_START_DAMAGE} for {@value #SOLAR_TICKS} server ticks, the interval at
     * {@value #SOLAR_INTERVAL}: in daylight at Flying 1000 it is repaired once per interval, by {@code RepairPerInterval
     * × GroundedMultiplier} on the ground and {@code RepairPerInterval} in the air; at Flying 999 (below the unlock) and
     * at night, never.
     */
    static Scenario solarWings() {
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("Solar Wings every " + SOLAR_INTERVAL + " ticks; clear weather", ctx -> {
            Rolls.set(Rolls.Mode.OFF);
            ConfigOverrides.setAdvanced("Skills.Flying.SolarWings.IntervalTicks", SOLAR_INTERVAL,
                    () -> advanced().getSolarWingsIntervalTicks() == SOLAR_INTERVAL);
            command(ctx, "weather clear");
        }));
        for (SolarRound round : List.of(new SolarRound("on the ground", false, false, false),
                new SolarRound("in the air", false, false, true),
                new SolarRound("one level below the unlock", true, false, false),
                new SolarRound("at night", false, true, false))) {
            steps.add(solarRound(round));
        }
        steps.add(Step.server("day again, on foot", ctx -> {
            command(ctx, "time set 6000");
            final ServerPlayer player = ctx.player();
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        }));
        return new Scenario("flying.solar_wings", "one level below the unlock and at night: no repair", TIMEOUT_TICKS,
                steps);
    }

    private static Step solarRound(SolarRound round) {
        final String what = round.name() + (round.belowUnlock() ? "" : " at the unlock");
        return Step.sequence(what, List.of(
                Step.server(what + ": elytra off, the time, the flight", ctx -> {
                    final ServerPlayer player = ctx.player();
                    player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                    ctx.setLevel(PrimarySkillType.FLYING, round.flying());
                    command(ctx, round.night() ? "time set 18000" : "time set 6000");
                    player.getAbilities().mayfly = round.airborne();
                    player.getAbilities().flying = round.airborne();
                    player.onUpdateAbilities();
                    final BlockPos at = ctx.at(0, round.airborne() ? 3 : 0, 2);
                    player.connection.teleport(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, 0.0F, 0.0F);
                }),
                Step.waitTicks(10),
                Step.server(what + ": a worn elytra on", ctx -> {
                    final ServerPlayer player = ctx.player();
                    require(ctx.level().isBrightOutside() != round.night(), "the sky is " + (ctx.level()
                            .isBrightOutside() ? "bright" : "dark") + " after the time command");
                    require(ctx.level().canSeeSkyFromBelowWater(player.blockPosition()), "no open sky over the player");
                    require(player.onGround() != round.airborne(), "the player is " + (player.onGround() ? "on the "
                            + "ground" : "in the air"));
                    final ItemStack elytra = new ItemStack(Items.ELYTRA);
                    elytra.setDamageValue(SOLAR_START_DAMAGE);
                    player.setItemSlot(EquipmentSlot.CHEST, elytra);
                    ctx.remember("solar.tick", ctx.server().getTickCount());
                }),
                Step.untilServer(SOLAR_TICKS + " server ticks", ctx -> ctx.server().getTickCount()
                        >= ctx.recallInt("solar.tick") + SOLAR_TICKS, SOLAR_TICKS * 2, Verdict.Kind.INCONCLUSIVE),
                Step.server(what + ": the repair", ctx -> {
                    final ServerPlayer player = ctx.player();
                    require(player.onGround() != round.airborne(), "the player " + (round.airborne() ? "landed" : "left "
                            + "the ground"));
                    final int ticks = ctx.server().getTickCount() - ctx.recallInt("solar.tick");
                    final int repaired = SOLAR_START_DAMAGE - player.getItemBySlot(EquipmentSlot.CHEST).getDamageValue();
                    final boolean repairs = !round.night() && unlocked(SubSkillType.FLYING_SOLAR_WINGS, round.flying());
                    final int each = Math.max(0, advanced().getSolarWingsRepairPerInterval())
                            * (round.airborne() ? 1 : Math.max(1, advanced().getSolarWingsGroundedMultiplier()));
                    final int expected = repairs ? (ticks / SOLAR_INTERVAL) * each : 0;
                    check(repaired == expected, what + ": " + ticks + " ticks repaired " + repaired + ", expected "
                            + expected);
                    ctx.note(what + " (Flying " + round.flying() + "): " + ticks + " ticks, repaired " + repaired);
                })));
    }
}
