package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.levelThatHolds;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.requireUnthrottledXp;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.scaledXp;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.clientsmoke.scenario.Travel.Key;
import com.gmail.nossr50.clientsmoke.scenario.Travel.Tally;
import com.gmail.nossr50.clientsmoke.scenario.mixin.MovementManagerProbeAccessor;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.skills.movement.Medium;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/**
 * Parkour, Swimming, Flying and Stealth (TODO.md §87.C7): travel paid per second of qualifying movement, clamped at the
 * medium's reference speed, restated per tick from the server's own samples ({@link Travel}); Parkour's fall XP. Every
 * movement is the client's own keys. Every scenario asserts a payment, so none can pass under the unhooked control
 * ({@code ControlMovementProbeMixin}, {@code ControlStealthProbeMixin}; fall XP rides allowDamage, which it cuts).
 */
final class MovementScenarios {

    /** Ticks a payment or a crouch takes to settle after the keys go up. */
    private static final int SETTLE_TICKS = 20;
    /** Blocks the fall scenario drops the player: 7 damage, survivable from full health. */
    private static final int FALL_HEIGHT = 10;
    /** The damage a {@link #FALL_HEIGHT} fall deals: vanilla's 3 safe blocks off the top. */
    private static final double FALL_DAMAGE = FALL_HEIGHT - 3;
    /** Above this many ticks of waiting for a landing, the fall never happened. */
    private static final int LANDING_TIMEOUT_TICKS = 100;

    private MovementScenarios() {
    }

    static List<Scenario> all() {
        return List.of(sprint(), walk(), clamp(), creative(), fall(), swim(), swimCrouched(), glide(), sneak(),
                sneakWithoutInput());
    }

    /** Server thread: unthrottled XP, rolls OFF, an empty runway, {@code skill} at a level that holds {@code gain}. */
    private static void arena(ScenarioContext ctx, PrimarySkillType skill, float gain) {
        requireUnthrottledXp();
        Rolls.set(Rolls.Mode.OFF);
        Travel.clearRunway(ctx);
        levelThatHolds(ctx, skill, scaledXp(skill, gain));
        Travel.track(ctx);
    }

    private static Step settle() {
        return Step.sequence("settle", List.of(Travel.letGo(), Step.waitTicks(SETTLE_TICKS)));
    }

    private static Step faceTheRunway() {
        return Step.sequence("face the runway", List.of(
                Step.client("look along +z", ctx -> Travel.face(ctx.minecraft(), 0.0F)),
                Step.waitTicks(5)));
    }

    private static String speed(Tally tally, Medium medium) {
        return tally.speed(tally.mediumMotion().get(medium)) + " (" + medium.configName() + " reference "
                + McMMOMod.getExperienceConfig().getMovementReferenceSpeed(medium) + " b/s)";
    }

    /** The speed attributes now (Fleet Footed and Padfoot add to them), so a fast step can be told from a slow server. */
    private static String attributes(ScenarioContext ctx) {
        final ServerPlayer player = ctx.player();
        return String.format("movement_speed %.4f, sneaking_speed %.4f at %s %d / %s %d",
                player.getAttributeValue(Attributes.MOVEMENT_SPEED), player.getAttributeValue(Attributes.SNEAKING_SPEED),
                PrimarySkillType.PARKOUR, ctx.skillLevel(PrimarySkillType.PARKOUR), PrimarySkillType.STEALTH,
                ctx.skillLevel(PrimarySkillType.STEALTH));
    }

    /** What the clamp took off a window: mutation (b)'s prediction is made from these numbers. */
    private static String clampNote(Tally tally, Medium medium) {
        return "clamped " + String.format("%.1f", tally.travel().get(medium)) + " of "
                + String.format("%.1f", tally.unclamped().get(medium)) + " raw XP";
    }

    // --- Parkour ----------------------------------------------------------------------------------------------------

    /** Sprinting on the ground pays Parkour at the restated rate (ruling 9: the measured speed is noted). */
    static Scenario sprint() {
        return new Scenario("parkour.xp.sprint", "twin parkour.xp.walk", List.of(
                Step.server("the runway", ctx -> arena(ctx, PrimarySkillType.PARKOUR, 200)),
                faceTheRunway(),
                Travel.begin("sprint"),
                Travel.hold("sprint along the runway", 120, Key.UP, Key.SPRINT),
                settle(),
                Step.server("Parkour paid the restated rate", ctx -> {
                    final Tally tally = Travel.checkPaid(ctx, "sprint", PrimarySkillType.PARKOUR, 20, "sprinting");
                    ctx.note("sprint: " + speed(tally, Medium.LAND) + ", " + clampNote(tally, Medium.LAND) + ", "
                            + attributes(ctx));
                })));
    }

    /** Walking is no medium: it pays nothing. The same runway sprinted pays (the positive half). */
    static Scenario walk() {
        return new Scenario("parkour.xp.walk", "twin parkour.xp.sprint", List.of(
                Step.server("the runway", ctx -> arena(ctx, PrimarySkillType.PARKOUR, 200)),
                faceTheRunway(),
                Travel.begin("walk"),
                Travel.hold("walk along the runway", 80, Key.UP),
                settle(),
                Step.server("walking paid nothing", ctx -> {
                    final Tally tally = Travel.checkNothingPaid(ctx, "walk");
                    require(tally.mediumMotion().get(Medium.LAND)[1] == 0, "the client sprinted while walking");
                    require(tally.walked()[0] >= 3.0D, "the player walked only " + String.format("%.2f",
                            tally.walked()[0]) + " blocks");
                    ctx.note("walk: " + tally.speed(tally.walked()) + ", " + attributes(ctx));
                }),
                Travel.begin("sprint"),
                Travel.hold("sprint the same runway", 100, Key.UP, Key.SPRINT),
                settle(),
                Step.server("the sprint paid Parkour", ctx -> Travel.checkPaid(ctx, "sprint",
                        PrimarySkillType.PARKOUR, 15, "sprinting after the walk"))));
    }

    /**
     * Faster than the reference speed pays no more (the clamp, C7-M2): a sprint under Speed II covers ~40% more ground
     * a tick, so the unclamped sum is far above the clamped one, and Parkour must be paid the clamped one.
     */
    static Scenario clamp() {
        return new Scenario("parkour.xp.clamp", "the unclamped sum, which a missing clamp would pay, is ruled out",
                List.of(
                Step.server("the runway; Speed II", ctx -> {
                    arena(ctx, PrimarySkillType.PARKOUR, 300);
                    ctx.player().addEffect(new MobEffectInstance(MobEffects.SPEED, 20 * 60, 1));
                }),
                faceTheRunway(),
                Travel.begin("fast"),
                Travel.hold("sprint under Speed II", 100, Key.UP, Key.SPRINT),
                settle(),
                Step.server("Parkour paid the clamped sum", ctx -> {
                    final Tally tally = Travel.tally(ctx, "fast");
                    final double clamped = tally.travel().get(Medium.LAND);
                    final double unclamped = tally.unclamped().get(Medium.LAND);
                    require(unclamped - clamped >= 3.0D, "the clamp was never reached: unclamped "
                            + String.format("%.2f", unclamped) + " vs clamped " + String.format("%.2f", clamped));
                    Travel.checkPaid(ctx, "fast", PrimarySkillType.PARKOUR, 15, "sprinting under Speed II");
                    ctx.note("Speed II sprint: " + speed(tally, Medium.LAND) + ", " + clampNote(tally, Medium.LAND));
                })));
    }

    /** A creative sprint pays nothing (§87.A M3); the same player in survival is paid. */
    static Scenario creative() {
        return new Scenario("parkour.xp.creative", "the same player, switched to survival, is paid", List.of(
                Step.server("the runway; creative", ctx -> {
                    arena(ctx, PrimarySkillType.PARKOUR, 200);
                    ctx.player().setGameMode(GameType.CREATIVE);
                }),
                Step.untilClient("the client plays in CREATIVE", c -> c.minecraft().gameMode != null
                        && c.minecraft().gameMode.getPlayerMode() == GameType.CREATIVE, 100, Verdict.Kind.INCONCLUSIVE),
                faceTheRunway(),
                Travel.begin("creative"),
                Travel.hold("sprint in creative", 60, Key.UP, Key.SPRINT),
                settle(),
                Step.server("the creative sprint paid nothing", ctx -> {
                    final Tally tally = Travel.checkNothingPaid(ctx, "creative");
                    require(tally.creativeSprint()[0] >= 5.0D, "the creative player sprinted only "
                            + String.format("%.2f", tally.creativeSprint()[0]) + " blocks");
                    ctx.player().setGameMode(GameType.SURVIVAL);
                }),
                Step.untilClient("the client plays in SURVIVAL", ScenarioContext::clientInSurvival, 100,
                        Verdict.Kind.INCONCLUSIVE),
                Travel.begin("survival"),
                Travel.hold("sprint in survival", 80, Key.UP, Key.SPRINT),
                settle(),
                Step.server("the survival sprint paid Parkour", ctx -> Travel.checkPaid(ctx, "survival",
                        PrimarySkillType.PARKOUR, 10, "sprinting in survival"))));
    }

    /**
     * A survived fall pays Parkour {@code int(min(20, damage) x Fall)} when it does not roll (C7-M3; rolls OFF at a
     * level where Roll's chance is below 1, so it cannot roll). The same landing block again pays nothing (the fall
     * history); after the Roll-XP cooldown a fresh block pays again.
     */
    static Scenario fall() {
        return new Scenario("parkour.fall.xp", "the same landing block again pays nothing; a fresh one pays",
                List.of(
                Step.server("the arena; the Roll-XP cooldown clear", ctx -> {
                    requireUnthrottledXp();
                    Rolls.set(Rolls.Mode.OFF);
                    Travel.clearRunway(ctx);
                    require(McMMOMod.getExperienceConfig().isMovementExploitingPrevented(), "ExploitFix.Movement is "
                            + "off, so a repeated landing pays (the history half cannot be tested)");
                    final MovementManagerProbeAccessor manager =
                            (MovementManagerProbeAccessor) ctx.mmo().getMovementManager();
                    manager.mcmmoScenario$setRollXpCooldown(0L);
                    manager.mcmmoScenario$setRollXpIntervalLengthen(10_000L);
                }),
                dropOnto("first", 3, true),
                // Each repeat waits out the Roll-XP cooldown first, so the history alone is what refuses the same
                // block (within the cooldown the cooldown would refuse it too, and hide a missing history check).
                cooldownPasses("first"),
                dropOnto("again", 3, false),
                cooldownPasses("again"),
                dropOnto("fresh", 6, true)));
    }

    /** The Roll-XP cooldown (3 s from a paid landing, unchanged by a refused one) is over since {@code key}'s landing. */
    private static Step cooldownPasses(String key) {
        return Step.untilServer("the Roll-XP cooldown passes after fall " + key, ctx -> System.currentTimeMillis()
                >= ctx.recall(key + ".landedAt", Long.class) + 3_500L, 20 * 10, Verdict.Kind.INCONCLUSIVE);
    }

    /** {@code damage} of fall damage's Parkour XP, before multipliers: legacy's math restated (C7-M3). */
    private static float fallXp(double damage) {
        return (int) (Math.min(20.0D, damage) * McMMOMod.getExperienceConfig().getFallXPModifier());
    }

    /** One fall from {@link #FALL_HEIGHT} onto the ground at {@code at(0, 0, z)}: paid its XP, or nothing. */
    private static Step dropOnto(String key, int z, boolean pays) {
        return Step.sequence("fall " + key, List.of(
                Step.server("full health; up " + FALL_HEIGHT + " blocks over z " + z, ctx -> {
                    final ServerPlayer player = ctx.player();
                    player.setHealth(player.getMaxHealth());
                    // Every scenario runs in PEACEFUL, where vanilla heals 1 HP every 20 ticks whatever the food: a
                    // heal between the landing and the read made 7 damage read as 6 on 12 of 21 cells (commit-2 run 1).
                    // Peaceful and food regeneration both obey this rule; the next scenario's reset turns it back on.
                    ctx.server().getGameRules().set(GameRules.NATURAL_HEALTH_REGENERATION, false, ctx.server());
                    // Re-levelled per fall to hold just this one, so the level stays low enough that Roll's chance is
                    // below 1 and the forced-off draw cannot roll.
                    levelThatHolds(ctx, PrimarySkillType.PARKOUR, scaledXp(PrimarySkillType.PARKOUR,
                            fallXp(FALL_HEIGHT)));
                    final int level = ctx.skillLevel(PrimarySkillType.PARKOUR);
                    require(BlockSweeps.configuredChance(SubSkillType.PARKOUR_ROLL, level) < 1.0D, "Roll is certain "
                            + "at Parkour " + level + ", so the forced-off draw rolls every fall");
                    ctx.remember(key + ".before", Travel.Snapshot.of(ctx));
                    ctx.remember(key + ".allowDamage", ctx.forwards("allowDamage"));
                    final BlockPos above = ctx.at(0, FALL_HEIGHT, z);
                    player.connection.teleport(above.getX() + 0.5D, above.getY(), above.getZ() + 0.5D, 0.0F, 0.0F);
                }),
                Step.untilServer("the player lands and is hurt", ctx -> ctx.player().getHealth()
                        < ctx.player().getMaxHealth(), LANDING_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE,
                        () -> "health " + "unchanged"),
                Step.waitTicks(2),
                Step.server(pays ? "Parkour paid the fall" : "Parkour paid nothing", ctx -> {
                    final ServerPlayer player = ctx.player();
                    require(ctx.forwards("allowDamage") > ctx.recallInt(key + ".allowDamage"), "the fall damage "
                            + "never reached the allowDamage forward");
                    final double lost = player.getMaxHealth() - player.getHealth();
                    require(lost == FALL_DAMAGE, "the fall took " + lost + " health, not the " + FALL_DAMAGE
                            + " a " + FALL_HEIGHT + "-block fall deals, so the health read is not the damage");
                    final Travel.Snapshot before = ctx.recall(key + ".before", Travel.Snapshot.class);
                    final float gained = ctx.xp(PrimarySkillType.PARKOUR) - before.xp().get(PrimarySkillType.PARKOUR);
                    final float expected = pays ? scaledXp(PrimarySkillType.PARKOUR, fallXp(lost)) : 0.0F;
                    require(before.levels().get(PrimarySkillType.PARKOUR) == ctx.skillLevel(PrimarySkillType.PARKOUR),
                            "Parkour levelled up on the fall");
                    check(Kitchens.paidExactly(gained, expected), "fall " + key + ": " + String.format("%.1f", lost)
                            + " damage paid " + gained + " Parkour XP, expected " + expected);
                    final List<String> moved = new ArrayList<>();
                    for (String line : ctx.movedSince(before.skills())) {
                        if (!line.startsWith(PrimarySkillType.PARKOUR + " ")) {
                            moved.add(line);
                        }
                    }
                    check(moved.isEmpty(), "fall " + key + ": skills that must not move did: " + moved);
                    ctx.remember(key + ".landedAt", System.currentTimeMillis());
                    player.setHealth(player.getMaxHealth());
                })));
    }

    // --- Swimming ---------------------------------------------------------------------------------------------------

    private static Step intoTheChannel(PrimarySkillType skill, float gain) {
        return Step.sequence("into the channel", List.of(
                Step.server("a channel two blocks deep", ctx -> {
                    arena(ctx, skill, gain);
                    Travel.channel(ctx);
                }),
                Step.untilClient("the client is in the water", ctx -> ctx.minecraft().player != null
                        && ctx.minecraft().player.isInWater(), 60, Verdict.Kind.INCONCLUSIVE),
                faceTheRunway(),
                Step.waitTicks(10)));
    }

    /** Moving in water pays Swimming: along the floor, then sprint-swimming (faster than Water's reference). */
    static Scenario swim() {
        return new Scenario("swimming.xp.swim", "twin swimming.xp.crouched", List.of(
                intoTheChannel(PrimarySkillType.SWIMMING, 400),
                // Two windows, so each pace has its own measured speed (ruling 9): along the floor, then sprint-swimming.
                Travel.begin("floor"),
                Travel.hold("forward along the channel floor", 100, Key.UP),
                settle(),
                Step.server("the floor walk paid Swimming", ctx -> {
                    final Tally tally = Travel.checkPaid(ctx, "floor", PrimarySkillType.SWIMMING, 10, "walking the "
                            + "channel floor");
                    ctx.note("channel floor: " + speed(tally, Medium.WATER) + ", " + clampNote(tally, Medium.WATER));
                }),
                Travel.begin("sprint"),
                Travel.hold("sprint-swim along the channel", 100, Key.UP, Key.SPRINT),
                settle(),
                Step.server("the sprint-swim paid Swimming", ctx -> {
                    final Tally tally = Travel.checkPaid(ctx, "sprint", PrimarySkillType.SWIMMING, 10, "sprint-swimming");
                    ctx.note("sprint-swim: " + speed(tally, Medium.WATER) + ", " + clampNote(tally, Medium.WATER));
                })));
    }

    /** Crouched in water is neither Swimming (crouching pays no medium) nor Stealth (not on land); upright pays. */
    static Scenario swimCrouched() {
        return new Scenario("swimming.xp.crouched", "twin swimming.xp.swim", List.of(
                intoTheChannel(PrimarySkillType.SWIMMING, 400),
                Travel.hold("crouch", 10, Key.SHIFT),
                Travel.begin("crouched"),
                Travel.hold("crouched, forward along the channel", 100, Key.UP, Key.SHIFT),
                // Still crouched while the drift dies: an upright drifting tick IS Swimming travel (smoke 2, §87.C7).
                Travel.hold("crouched, at rest", SETTLE_TICKS, Key.SHIFT),
                Step.server("crouched in water paid nothing", ctx -> {
                    final Tally tally = Travel.checkNothingPaid(ctx, "crouched");
                    require(tally.crouchedWater()[0] >= 1.5D, "the crouched player moved only "
                            + String.format("%.2f", tally.crouchedWater()[0]) + " blocks in the water");
                    ctx.note("crouched in water: " + tally.speed(tally.crouchedWater()));
                }),
                Travel.begin("upright"),
                Travel.hold("upright, forward along the channel", 100, Key.UP),
                settle(),
                Step.server("upright paid Swimming", ctx -> Travel.checkPaid(ctx, "upright",
                        PrimarySkillType.SWIMMING, 5, "swimming upright"))));
    }

    // --- Flying -----------------------------------------------------------------------------------------------------

    /** How high over the runway a glide starts, and the height the measurement stops at (before any landing). */
    private static final int GLIDE_START = 60;
    private static final int GLIDE_STOP = 14;

    /**
     * Gliding pays Flying (AIR outranks every medium). The glide is started by a real jump press in mid-air (the client
     * sends START_FALL_FLYING), and measured from the moment the server glides until 14 blocks up, so no landing (and
     * no fall XP) is inside the window.
     */
    static Scenario glide() {
        return new Scenario("flying.xp.glide", "the unhooked control: the same glide pays nothing", List.of(
                Step.server("an elytra; " + GLIDE_START + " blocks up over the runway", ctx -> {
                    arena(ctx, PrimarySkillType.FLYING, 200);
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
                Travel.begin("glide"),
                Travel.hold("glide along +z, nose down", 160, 20.0F,
                        ctx -> ctx.minecraft().player.getY() < ctx.origin().getY() + GLIDE_STOP),
                Step.server("Flying paid the restated rate", ctx -> {
                    final Tally tally = Travel.checkPaid(ctx, "glide", PrimarySkillType.FLYING, 3, "gliding");
                    require(tally.mediumMotion().get(Medium.AIR)[1] >= 30, "glided only "
                            + (int) tally.mediumMotion().get(Medium.AIR)[1] + " ticks");
                    ctx.note("glide: " + speed(tally, Medium.AIR) + ", " + clampNote(tally, Medium.AIR));
                    final ServerPlayer player = ctx.player();
                    player.stopFallFlying();
                    player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                    final BlockPos down = ctx.at(0, 0, 2);
                    player.connection.teleport(down.getX() + 0.5D, down.getY(), down.getZ() + 0.5D, 0.0F, 0.0F);
                })));
    }

    // --- Stealth ----------------------------------------------------------------------------------------------------

    /** Sneaking forward on the ground pays Stealth at the restated rate; Parkour does not move. */
    static Scenario sneak() {
        return new Scenario("stealth.xp.sneak", "twin stealth.xp.no_input", List.of(
                Step.server("the runway", ctx -> arena(ctx, PrimarySkillType.STEALTH, 800)),
                faceTheRunway(),
                Travel.hold("crouch", 10, Key.SHIFT),
                Travel.begin("sneak"),
                Travel.hold("sneak along the runway", 120, Key.UP, Key.SHIFT),
                settle(),
                Step.server("Stealth paid the restated rate", ctx -> {
                    final Tally tally = Travel.checkPaid(ctx, "sneak", PrimarySkillType.STEALTH, 20, "sneaking");
                    ctx.note("sneak: " + tally.speed(tally.stealthMotion()) + " (reference "
                            + McMMOMod.getExperienceConfig().getSneakReferenceSpeed() + " b/s), clamped "
                            + String.format("%.1f", tally.stealth()) + " of "
                            + String.format("%.1f", tally.stealthUnclamped()) + " raw XP, " + attributes(ctx));
                })));
    }

    /**
     * Moved while crouched with no movement key held pays nothing (the anti-AFK gate, C7-M1): the server shoves the
     * crouched player along the ground three times. Then shift + forward pays.
     */
    static Scenario sneakWithoutInput() {
        final List<Step> steps = new ArrayList<>(List.of(
                Step.server("the runway", ctx -> {
                    require(McMMOMod.getExperienceConfig().isSneakInputRequired(), "ExploitFix.Stealth."
                            + "Require_Movement_Input is off, so crouched travel with no key pays by design");
                    arena(ctx, PrimarySkillType.STEALTH, 800);
                }),
                faceTheRunway(),
                Travel.hold("crouch", 10, Key.SHIFT),
                Travel.begin("shoved")));
        for (int shove = 1; shove <= 3; shove++) {
            steps.add(Step.server("shove " + shove, ctx -> ctx.player().connection.send(
                    new ClientboundSetEntityMotionPacket(ctx.player().getId(), new Vec3(0.0D, 0.0D, 0.6D)))));
            steps.add(Travel.hold("crouched, no movement key", 15, Key.SHIFT));
        }
        steps.addAll(List.of(
                Travel.hold("crouched, at rest", SETTLE_TICKS, Key.SHIFT),
                Step.server("the shoves paid nothing", ctx -> {
                    final Tally tally = Travel.checkNothingPaid(ctx, "shoved");
                    require(tally.crouchedNoKey()[0] >= 1.0D, "the shoves moved the crouched player only "
                            + String.format("%.2f", tally.crouchedNoKey()[0]) + " blocks on the ground");
                    ctx.note("shoved while crouched: " + String.format("%.2f", tally.crouchedNoKey()[0]) + " blocks");
                }),
                Travel.begin("sneak"),
                Travel.hold("sneak along the runway", 100, Key.UP, Key.SHIFT),
                settle(),
                Step.server("shift + forward paid Stealth", ctx -> Travel.checkPaid(ctx, "sneak",
                        PrimarySkillType.STEALTH, 15, "sneaking after the shoves"))));
        return new Scenario("stealth.xp.no_input", "twin stealth.xp.sneak", steps);
    }
}
