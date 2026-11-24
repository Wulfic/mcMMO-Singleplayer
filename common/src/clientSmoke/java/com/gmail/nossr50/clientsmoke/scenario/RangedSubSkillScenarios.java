package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.configuredChance;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.clientsmoke.scenario.mixin.PlayerProfileProbeAccessor;
import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.clientsmoke.ExpectedLocale;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.text.TextUtils;
import com.gmail.nossr50.skills.crossbows.TrickShotArrow;
import com.gmail.nossr50.skills.hunter.HunterManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.SpectralArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The E8 sub-skills (TODO.md §87.E8): Archery's Skill Shot and Arrow Retrieval, Crossbows' Powered Shot and Trick Shot,
 * Tridents' Impale, Hunter's Mob Mastery, Trophy Hunter and Quarry Sense. Every number is read from the loaded
 * advanced.yml / skillranks.yml, or from the code where the code hard-wires it.
 *
 * <p>A damage bonus is scored from mcMMO's own damage seam ({@link DamageProbe}): the figure vanilla handed it and the
 * figure it returned, because an arrow's damage is random (a crit, the spread) and "the same shot one level below"
 * would not repeat. Shots at a creature are the client's own ({@link Ranged#shot}). Trick Shot's are not: its bolts are
 * made on the server with a fixed velocity, because the ricochet reads only the arrow's weapon and owner, and a hand
 * aimed shot cannot place a glancing hit on the floor. Creatures are sturdy NoAI husks (100 health, armour 0, nothing
 * worn, fire resistance), or a half-heart creature where the kill is the point.
 *
 * <p>Under the unhooked control the damage seam returns early (no {@code out} recorded), the death and attack forwards
 * are unhooked, and {@code ControlTrickShotProbeMixin} / {@code ControlTrophyHunterProbeMixin} cut the two main-jar
 * mixins, so every scenario has a half that cannot pass.
 */
final class RangedSubSkillScenarios {

    private static final double TOLERANCE = 1e-3D;
    private static final float STURDY_HEALTH = 100.0F;
    private static final int RANGE = 10;
    private static final int FULL_DRAW = 25;
    private static final int TIMEOUT_TICKS = 20 * 60 * 4;
    /** Trick Shot's relaunch speed, blocks a tick (ruling 35). */
    private static final double RICOCHET_SPEED = 1.0D;
    private static final int DROP_SETTLE_TICKS = 2;
    private static final int SETTLE_TICKS = 10;
    private static final int CHAT_TICKS = 40;
    private static final String SHOT = "e8.shot";
    private static final String HIT = "e8.hit";
    private static final String HUSK = "minecraft:husk";

    private RangedSubSkillScenarios() {
    }

    static List<Scenario> all() {
        return List.of(skillShot(), arrowRetrieval(), poweredShot(), trickShot(), impale(), mobMastery(),
                trophyHunter(), quarrySense());
    }

    private static AdvancedConfig advanced() {
        return McMMOMod.getAdvancedConfig();
    }

    private static int unlock(SubSkillType subSkill, int rank) {
        return Anvils.unlockLevel(subSkill, rank);
    }

    // --- shared ---------------------------------------------------------------------------------------------------

    /**
     * Server thread, once per scenario: hostile creatures stay, gains unthrottled, Limit Break off, every roll OFF, no
     * regeneration, a chestplate (nothing pays Unarmored), the lane empty, and no husk mastery left by a Mob Mastery
     * run that stopped before it put the counter back.
     */
    static void arena(ScenarioContext ctx, PrimarySkillType skill) {
        BlockSweeps.requireUnthrottledXp();
        ctx.server().setDifficulty(Difficulty.NORMAL, true);
        ctx.server().getGameRules().set(GameRules.NATURAL_HEALTH_REGENERATION, false, ctx.server());
        ctx.player().addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 60, 0, false, false));
        ctx.player().setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        CombatScenarios.requirePve(skill);
        require(!advanced().canApplyLimitBreakPVE(), "advanced.yml applies Limit Break to mobs: its flat bonus would "
                + "land on every hit measured here");
        final Map<String, Integer> kills = mobKills(ctx);
        if (kills.getOrDefault(HUSK, 0) >= HunterManager.MASTERY_THRESHOLDS[0]) {
            kills.put(HUSK, HunterManager.MASTERY_THRESHOLDS[0] - 1);
            ctx.note("a husk mastery counter left at or above the first threshold was put back below it");
        }
        Rolls.set(Rolls.Mode.OFF);
        Mobs.clearLane(ctx);
        DamageProbe.reset();
    }

    private static Map<String, Integer> mobKills(ScenarioContext ctx) {
        return ((PlayerProfileProbeAccessor) (Object) ctx.profile()).mcmmoScenario$mobKills();
    }

    /** Server thread: a natural NoAI husk {@code range} blocks down the lane (negative: at melee reach), sturdy. */
    private static LivingEntity sturdy(ScenarioContext ctx, double range) {
        Mobs.clearLane(ctx);
        final LivingEntity living = Mobs.spawnAt(ctx, Mobs.type("husk"), EntitySpawnReason.NATURAL, range);
        living.getAttribute(Attributes.MAX_HEALTH).setBaseValue(STURDY_HEALTH);
        living.setHealth(STURDY_HEALTH);
        living.getAttribute(Attributes.ARMOR).setBaseValue(0.0D);
        living.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 60, 0, false, false));
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.MAINHAND) {
                living.setItemSlot(slot, ItemStack.EMPTY);
            }
        }
        return living;
    }

    static Supplier<ItemStack> arrows() {
        return () -> new ItemStack(Items.ARROW, 64);
    }

    static Ranged.Launcher bow() {
        return Ranged.Launcher.bow("a bow, full draw", FULL_DRAW, arrows());
    }

    /**
     * Server thread: the seam's last record for {@code target}: {@code key.in} and {@code key.out}. Every caller has
     * already seen the hit land through the loader's damage forward, so no record, or no {@code out} (the seam
     * returned early, as under the control), is a FAIL: mcMMO did not process a hit that landed. Until TODO.md §94 M2
     * it was INCONCLUSIVE, so no seam scenario could fail under {@code --control}, and the control passes only when
     * every scenario fails.
     */
    private static void readSeam(ScenarioContext ctx, String key, LivingEntity target) {
        final float[] last = DamageProbe.last(target);
        check(last != null, key + ": mcMMO's damage seam never saw a hit that landed");
        check(!Float.isNaN(last[1]), key + ": mcMMO's damage seam saw the hit (" + last[0] + ") and returned no "
                + "figure");
        ctx.remember(key + ".in", last[0]);
        ctx.remember(key + ".out", last[1]);
        ctx.note(String.format("%s: the seam took %.4f, returned %.4f", key, last[0], last[1]));
    }

    /** Server thread: {@code key.out} is {@code expected.apply(key.in)}. */
    static void scoreSeam(ScenarioContext ctx, String key, Function<Double, Double> expected, String name) {
        final double in = ctx.recallFloat(key + ".in");
        final double out = ctx.recallFloat(key + ".out");
        final double want = expected.apply(in);
        check(Math.abs(out - want) <= TOLERANCE, String.format("%s: the hit came in at %.4f and left at %.4f; "
                + "expected %.4f", name, in, out, want));
    }

    /**
     * A fresh sturdy husk {@link #RANGE} blocks down the lane, {@code skill} at {@code level}, {@code setup} run, every
     * roll OFF; shot until struck; then the seam's figures under {@code key}.
     */
    static Step shotRound(String what, String key, PrimarySkillType skill, ToIntFunction<ScenarioContext> level,
            Ranged.Launcher launcher, Consumer<ScenarioContext> setup) {
        final LivingEntity[] target = new LivingEntity[1];
        return Step.sequence(what, List.of(
                Step.server(what + ": a husk down the lane, the level", ctx -> {
                    target[0] = sturdy(ctx, RANGE);
                    ctx.setLevel(skill, level.applyAsInt(ctx));
                    Rolls.set(Rolls.Mode.OFF);
                    setup.accept(ctx);
                    DamageProbe.reset();
                }),
                Ranged.shot(what + ": the shot", SHOT, ctx -> target[0], launcher),
                Step.server(what + ": the seam", ctx -> readSeam(ctx, key, target[0]))));
    }

    static final Consumer<ScenarioContext> NOTHING = ctx -> {
    };

    /** A fresh sturdy husk at melee reach, {@code held} in hand, {@code setup} run; one full-charge swing. */
    static Step meleeRound(String what, String key, Supplier<ItemStack> held,
            Consumer<ScenarioContext> setup) {
        final LivingEntity[] target = new LivingEntity[1];
        return Step.sequence(what, List.of(
                Step.server(what + ": a husk at reach", ctx -> {
                    target[0] = sturdy(ctx, -1.0D);
                    ctx.holdInMainHand(held.get());
                    Rolls.set(Rolls.Mode.OFF);
                    setup.accept(ctx);
                    DamageProbe.reset();
                }),
                Actions.attack(what + ": swing", HIT, ctx -> target[0]),
                Step.server(what + ": the seam", ctx -> {
                    require(ctx.mmo().getAttackStrength() >= 0.999F, key + ": the swing was not at a full charge ("
                            + ctx.mmo().getAttackStrength() + ")");
                    ctx.remember(key + ".charge", ctx.mmo().getAttackStrength());
                    readSeam(ctx, key, target[0]);
                })));
    }

    // --- Archery: Skill Shot / Crossbows: Powered Shot -------------------------------------------------------------

    /** {@code min(in × (1 + rank × perRank / 100), in + cap)}: Skill Shot's and Powered Shot's shared shape. */
    static double percentBonus(double in, int rank, double perRank, double cap) {
        return Math.min(in + in * rank * perRank / 100.0D, in + cap);
    }

    private static Scenario percentLadder(String id, PrimarySkillType skill, SubSkillType subSkill,
            Ranged.Launcher launcher, Supplier<Double> perRank, Supplier<Double> cap) {
        final String name = id.substring(id.indexOf('.') + 1);
        return new Scenario(id, "under the control no shot leaves the seam with a figure", TIMEOUT_TICKS, List.of(
                Step.server("the arena", ctx -> arena(ctx, skill)),
                shotRound("one level below rank 1", name + ".below", skill, ctx -> unlock(subSkill, 1) - 1, launcher,
                        NOTHING),
                shotRound("rank 1", name + ".rank1", skill, ctx -> unlock(subSkill, 1), launcher, NOTHING),
                shotRound("rank 20", name + ".rank20", skill, ctx -> unlock(subSkill, 20), launcher, NOTHING),
                Step.server("score", ctx -> {
                    scoreSeam(ctx, name + ".below", in -> in, "one level below rank 1");
                    scoreSeam(ctx, name + ".rank1", in -> percentBonus(in, 1, perRank.get(), cap.get()), "rank 1");
                    scoreSeam(ctx, name + ".rank20", in -> percentBonus(in, 20, perRank.get(), cap.get()), "rank 20");
                    Mobs.clearLane(ctx);
                })));
    }

    /** A bow one level below Skill Shot, then at ranks 1 and 20: {@code min(in × (1 + 10 % × rank), in + 9)}. */
    static Scenario skillShot() {
        return percentLadder("archery.skill_shot", PrimarySkillType.ARCHERY, SubSkillType.ARCHERY_SKILL_SHOT, bow(),
                () -> advanced().getSkillShotRankDamageMultiplier(), () -> advanced().getSkillShotDamageMax());
    }

    /** As Skill Shot, with a crossbow and Powered Shot's ladder; the cap is Archery's key, as upstream reads it. */
    static Scenario poweredShot() {
        return percentLadder("crossbows.powered_shot", PrimarySkillType.CROSSBOWS, SubSkillType.CROSSBOWS_POWERED_SHOT,
                Ranged.Launcher.crossbow("a crossbow", arrows()),
                () -> advanced().getPoweredShotRankDamageMultiplier(), () -> advanced().getPoweredShotDamageMax());
    }

    // --- Archery: Arrow Retrieval ---------------------------------------------------------------------------------

    /** Server thread: how many {@code item} lie on the ground within {@code radius} of {@code pos} (never inventory). */
    private static int dropped(ScenarioContext ctx, Item item, BlockPos pos, double radius) {
        int count = 0;
        for (ItemEntity entity : ctx.level().getEntitiesOfClass(ItemEntity.class,
                new AABB(Vec3.atCenterOf(pos), Vec3.atCenterOf(pos)).inflate(radius))) {
            if (entity.getItem().is(item)) {
                count += entity.getItem().getCount();
            }
        }
        return count;
    }

    private static double retrievalP(int level) {
        return configuredChance(SubSkillType.ARCHERY_ARROW_RETRIEVAL, level);
    }

    /**
     * Archery at {@code level}, {@code pin} on the draws; a husk shot until struck, then killed (its arrows are owed on
     * any death); {@code key.arrows} is the arrows on the ground where it died, {@code key.draws} the draws made.
     */
    private static Step retrievalRound(String what, String key, ToIntFunction<ScenarioContext> level,
            Consumer<ScenarioContext> pin) {
        final LivingEntity[] target = new LivingEntity[1];
        final int[] draws = new int[1];
        final BlockPos[] where = new BlockPos[1];
        return Step.sequence(what, List.of(
                Step.server(what + ": a husk down the lane, the level, the draws", ctx -> {
                    target[0] = sturdy(ctx, RANGE);
                    ctx.setLevel(PrimarySkillType.ARCHERY, level.applyAsInt(ctx));
                    draws[0] = Rolls.forcedDraws();
                    pin.accept(ctx);
                }),
                Ranged.shot(what + ": the shot", SHOT, ctx -> target[0], bow()),
                Step.server(what + ": the husk dies", ctx -> {
                    ctx.remember(key + ".draws", Rolls.forcedDraws() - draws[0]);
                    Rolls.set(Rolls.Mode.OFF);
                    require(dropped(ctx, Items.ARROW, target[0].blockPosition(), 4.0D) == 0, key + ": arrows lay "
                            + "by the husk before it died");
                    where[0] = target[0].blockPosition();
                    target[0].kill(ctx.level());
                    require(!target[0].isAlive(), key + ": the husk did not die");
                }),
                Step.waitTicks(DROP_SETTLE_TICKS),
                Step.server(what + ": the arrows", ctx -> {
                    ctx.remember(key + ".arrows", dropped(ctx, Items.ARROW, where[0], 4.0D));
                    ctx.note(String.format("%s: Archery %d, %d draws, %d arrows back", key,
                            ctx.skillLevel(PrimarySkillType.ARCHERY), ctx.recallInt(key + ".draws"),
                            ctx.recallInt(key + ".arrows")));
                    Mobs.clearLane(ctx);
                })));
    }

    /**
     * Archery 0, rolls ON: no arrow back. Archery at rank 1's unlock: a draw below p gives the arrow back when the husk
     * dies; above p, nothing. The draw is made when the arrow is loosed (a missed shot draws again), so at least one.
     */
    static Scenario arrowRetrieval() {
        final ToIntFunction<ScenarioContext> at = ctx -> unlock(SubSkillType.ARCHERY_ARROW_RETRIEVAL, 1);
        return new Scenario("archery.arrow_retrieval", "under the control no arrow comes back on a death",
                TIMEOUT_TICKS, List.of(
                        Step.server("the arena", ctx -> arena(ctx, PrimarySkillType.ARCHERY)),
                        retrievalRound("Archery 0, rolls ON", "retrieval.zero", ctx -> 0,
                                ctx -> Rolls.set(Rolls.Mode.ON)),
                        retrievalRound("at the unlock, a draw below p", "retrieval.won", at,
                                ctx -> Rolls.force(retrievalP(at.applyAsInt(ctx)) - Rolls.BOUNDARY)),
                        retrievalRound("at the unlock, a draw above p", "retrieval.lost", at,
                                ctx -> Rolls.force(retrievalP(at.applyAsInt(ctx)) + Rolls.BOUNDARY)),
                        Step.server("score", ctx -> {
                            check(ctx.recallInt("retrieval.zero.arrows") == 0, "at Archery 0 an arrow came back");
                            check(ctx.recallInt("retrieval.won.arrows") == 1, "a won Arrow Retrieval draw gave back "
                                    + ctx.recallInt("retrieval.won.arrows") + " arrows, not 1");
                            check(ctx.recallInt("retrieval.lost.arrows") == 0, "a lost Arrow Retrieval draw gave back "
                                    + ctx.recallInt("retrieval.lost.arrows") + " arrows");
                            for (String key : List.of("retrieval.won", "retrieval.lost")) {
                                check(ctx.recallInt(key + ".draws") >= 1, key + ": the shot drew no roll");
                            }
                        })));
    }

    // --- Crossbows: Trick Shot ------------------------------------------------------------------------------------

    private enum Bolt { CROSSBOW, BOW, SPECTRAL }

    /** The bolt starts this far down the lane and this high over the floor, flying at a crossbow's launch speed. */
    private static final double BOLT_X = 3.0D;
    private static final double BOLT_HEIGHT = 2.5D;
    private static final double BOLT_SPEED = 3.15D;
    private static final double GLANCING = 30.0D;
    private static final double STEEP = 70.0D;
    private static final int FLOOR_FROM = 2;
    private static final int FLOOR_TO = 75;
    private static final int FLIGHT_TICKS = 300;

    /** Server thread: a stone floor under the lane, five wide, and nothing standing on it to the flight's height. */
    private static void floor(ScenarioContext ctx) {
        for (int dx = FLOOR_FROM; dx <= FLOOR_TO; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                ctx.place(ctx.at(dx, -1, dz), Blocks.STONE.defaultBlockState());
                for (int dy = 0; dy <= 6; dy++) {
                    require(ctx.level().getBlockState(ctx.at(dx, dy, dz)).isAir(), "the lane is not open at "
                            + ctx.at(dx, dy, dz));
                }
            }
        }
    }

    private static AbstractArrow loose(ScenarioContext ctx, Bolt bolt, double downDegrees) {
        final ItemStack weapon = new ItemStack(bolt == Bolt.BOW ? Items.BOW : Items.CROSSBOW);
        final AbstractArrow arrow = bolt == Bolt.SPECTRAL
                ? new SpectralArrow(ctx.level(), ctx.player(), new ItemStack(Items.SPECTRAL_ARROW), weapon)
                : new Arrow(ctx.level(), ctx.player(), new ItemStack(Items.ARROW), weapon);
        final Vec3 from = Vec3.atBottomCenterOf(ctx.origin()).add(BOLT_X, BOLT_HEIGHT, 0.0D);
        arrow.setPos(from.x, from.y, from.z);
        final double radians = Math.toRadians(downDegrees);
        arrow.setDeltaMovement(BOLT_SPEED * Math.cos(radians), -BOLT_SPEED * Math.sin(radians), 0.0D);
        arrow.setCritArrow(true);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        require(ctx.level().addFreshEntity(arrow), "the world refused the bolt");
        return arrow;
    }

    /**
     * Crossbows at {@code level}; one {@code bolt} loosed {@code downDegrees} below level onto the floor; polled until it
     * rests. Remembers {@code key.bounces}, and from the first poll after its first ricochet {@code key.speed},
     * {@code key.vy}, {@code key.crit}, {@code key.crossbow}.
     */
    private static Step bounceRound(String what, String key, ToIntFunction<ScenarioContext> level, Bolt bolt,
            double downDegrees) {
        final AbstractArrow[] arrow = new AbstractArrow[1];
        final Vec3[] last = new Vec3[1];
        final long[] lastTick = {Long.MIN_VALUE};
        final int[] polls = new int[1];
        final String[] seen = {"never polled"};
        return Step.sequence(what, List.of(
                Step.server(what + ": the level, the bolt", ctx -> {
                    Mobs.clearLane(ctx);
                    ctx.setLevel(PrimarySkillType.CROSSBOWS, level.applyAsInt(ctx));
                    ctx.remember(key + ".bounced", false);
                    last[0] = null;
                    lastTick[0] = Long.MIN_VALUE;
                    polls[0] = 0;
                    arrow[0] = loose(ctx, bolt, downDegrees);
                }),
                Step.untilServer(what + ": the bolt comes to rest", ctx -> {
                    final AbstractArrow a = arrow[0];
                    polls[0]++;
                    require(!a.isRemoved(), key + ": the bolt was removed in flight");
                    final int bounces = ((TrickShotArrow) a).mcmmo$trickShotBounces();
                    if (bounces >= 1 && !ctx.recall(key + ".bounced", Boolean.class)) {
                        ctx.remember(key + ".bounced", true);
                        ctx.remember(key + ".speed", a.getDeltaMovement().length());
                        ctx.remember(key + ".vy", a.getDeltaMovement().y);
                        ctx.remember(key + ".crit", a.isCritArrow());
                        final ItemStack weapon = a.getWeaponItem();
                        ctx.remember(key + ".crossbow", weapon != null && weapon.is(Items.CROSSBOW));
                    }
                    final Vec3 now = a.position();
                    seen[0] = String.format("%d bounces, at (%.2f, %.2f, %.2f), v %s", bounces, now.x, now.y, now.z,
                            a.getDeltaMovement());
                    final long tick = ctx.level().getGameTime();
                    boolean stopped = false;
                    if (tick != lastTick[0]) {
                        stopped = last[0] != null && tick > lastTick[0] && now.distanceToSqr(last[0]) < 1.0E-6D;
                        last[0] = now;
                        lastTick[0] = tick;
                    }
                    if (!stopped) {
                        return false;
                    }
                    ctx.remember(key + ".bounces", bounces);
                    ctx.note(what + ": rests after " + seen[0]);
                    a.discard();
                    return true;
                }, FLIGHT_TICKS, Verdict.Kind.INCONCLUSIVE, () -> seen[0])));
    }

    private static void scoreBounces(ScenarioContext ctx, String key, int expected, String name) {
        check(ctx.recallInt(key + ".bounces") == expected, name + ": the bolt ricocheted " + ctx.recallInt(key
                + ".bounces") + " times, not " + expected);
    }

    /**
     * A stone floor down the lane; a crossbow bolt loosed at it 30 degrees below level (60 off head-on: glancing) and
     * 70 below (20 off head-on: steep). Crossbows one level below Trick Shot: it sticks. Rank 1: one ricochet, up, at
     * the relaunch speed, crit and crossbow kept, then it sticks; steep, it sticks. Rank 3: three ricochets. Rank 3, a
     * bow's arrow and a crossbow's spectral arrow: both stick.
     */
    static Scenario trickShot() {
        final ToIntFunction<ScenarioContext> rank1 = ctx -> unlock(SubSkillType.CROSSBOWS_TRICK_SHOT, 1);
        final ToIntFunction<ScenarioContext> rank3 = ctx -> unlock(SubSkillType.CROSSBOWS_TRICK_SHOT, 3);
        return new Scenario("crossbows.trick_shot", "under the control every bolt sticks where it lands", TIMEOUT_TICKS,
                List.of(
                        Step.server("the arena and the floor", ctx -> {
                            arena(ctx, PrimarySkillType.CROSSBOWS);
                            floor(ctx);
                        }),
                        bounceRound("one level below, glancing", "trick.below", ctx -> rank1.applyAsInt(ctx) - 1,
                                Bolt.CROSSBOW, GLANCING),
                        bounceRound("rank 1, glancing", "trick.rank1", rank1, Bolt.CROSSBOW, GLANCING),
                        bounceRound("rank 1, steep", "trick.steep", rank1, Bolt.CROSSBOW, STEEP),
                        bounceRound("rank 3, glancing", "trick.rank3", rank3, Bolt.CROSSBOW, GLANCING),
                        bounceRound("rank 3, a bow's arrow", "trick.bow", rank3, Bolt.BOW, GLANCING),
                        bounceRound("rank 3, a spectral bolt", "trick.spectral", rank3, Bolt.SPECTRAL, GLANCING),
                        Step.server("score", ctx -> {
                            scoreBounces(ctx, "trick.below", 0, "one level below Trick Shot");
                            scoreBounces(ctx, "trick.rank1", 1, "rank 1, glancing");
                            final double speed = ctx.recall("trick.rank1.speed", Double.class);
                            // The first poll after the relaunch reads it after that tick's drag and gravity.
                            // Ruling 35's 1.0, a literal: never the code under test's own constant.
                            check(speed >= 0.85D * RICOCHET_SPEED && speed <= 1.05D * RICOCHET_SPEED,
                                    String.format("the ricochet flew at %.4f a tick, ruling 35 says %s", speed,
                                            RICOCHET_SPEED));
                            check(ctx.recall("trick.rank1.vy", Double.class) > 0.0D, "the ricochet off the floor "
                                    + "did not rise: vy " + ctx.recall("trick.rank1.vy", Double.class));
                            check(ctx.recall("trick.rank1.crit", Boolean.class), "the ricochet lost its crit");
                            check(ctx.recall("trick.rank1.crossbow", Boolean.class), "the ricochet's weapon is no "
                                    + "longer the crossbow");
                            scoreBounces(ctx, "trick.steep", 0, "rank 1, steep");
                            scoreBounces(ctx, "trick.rank3", 3, "rank 3, glancing");
                            scoreBounces(ctx, "trick.bow", 0, "a bow's arrow");
                            scoreBounces(ctx, "trick.spectral", 0, "a spectral bolt");
                            Mobs.clearLane(ctx);
                        })));
    }

    // --- Tridents: Impale -----------------------------------------------------------------------------------------

    /** {@code TridentsManager#impaleDamageBonus}: rank 1 is +1, rank r above it {@code 1 + 0.5r}. */
    static double impaleAt(int rank) {
        return rank <= 0 ? 0.0D : rank == 1 ? 1.0D : 1.0D + rank * 0.5D;
    }

    static Supplier<ItemStack> trident() {
        return () -> new ItemStack(Items.TRIDENT);
    }

    /**
     * A thrown trident one level below Impale, then at ranks 1, 2 and 10: in + Impale(rank). A full-charge trident
     * swing one level below and at rank 10: in + Impale(10) × the charge.
     */
    static Scenario impale() {
        final Ranged.Launcher thrown = Ranged.Launcher.trident("a trident");
        final PrimarySkillType tridents = PrimarySkillType.TRIDENTS;
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena", ctx -> arena(ctx, tridents)));
        steps.add(shotRound("thrown, one level below", "impale.below", tridents,
                ctx -> unlock(SubSkillType.TRIDENTS_IMPALE, 1) - 1, thrown, NOTHING));
        for (int rank : new int[] {1, 2, 10}) {
            steps.add(shotRound("thrown, rank " + rank, "impale.rank" + rank, tridents,
                    ctx -> unlock(SubSkillType.TRIDENTS_IMPALE, rank), thrown, NOTHING));
        }
        steps.add(meleeRound("a swing, one level below", "impale.melee.below", trident(),
                ctx -> ctx.setLevel(tridents, unlock(SubSkillType.TRIDENTS_IMPALE, 1) - 1)));
        steps.add(meleeRound("a swing, rank 10", "impale.melee.rank10", trident(),
                ctx -> ctx.setLevel(tridents, unlock(SubSkillType.TRIDENTS_IMPALE, 10))));
        steps.add(Step.server("score", ctx -> {
            scoreSeam(ctx, "impale.below", in -> in, "thrown, one level below Impale");
            for (int rank : new int[] {1, 2, 10}) {
                scoreSeam(ctx, "impale.rank" + rank, in -> in + impaleAt(rank), "thrown, Impale rank " + rank);
            }
            scoreSeam(ctx, "impale.melee.below", in -> in, "a swing one level below Impale");
            final double charge = ctx.recallFloat("impale.melee.rank10.charge");
            scoreSeam(ctx, "impale.melee.rank10", in -> in + impaleAt(10) * charge,
                    "a swing at Impale rank 10");
            Mobs.clearLane(ctx);
        }));
        return new Scenario("tridents.impale", "under the control no trident hit leaves the seam with a figure",
                TIMEOUT_TICKS, steps);
    }

    // --- Hunter: Mob Mastery --------------------------------------------------------------------------------------

    /** Server thread: this player's husk kills set to {@code kills}; Unarmed 0, so a bare fist adds nothing else. */
    private static Consumer<ScenarioContext> huskKills(int kills) {
        return ctx -> {
            mobKills(ctx).put(HUSK, kills);
            require(ctx.mmo().getHunterManager().getKills(HUSK) == kills, "the husk counter did not take " + kills);
            ctx.setLevel(PrimarySkillType.UNARMED, 0);
            ctx.setLevel(PrimarySkillType.ARCHERY, 0);
        };
    }

    /**
     * Husk kills one below the first threshold, then at each threshold: a bare full-charge fist leaves the seam with
     * in + 0 / +1 / +2 / +3 (× the charge). A full-draw arrow at the top tier: in + 3 × Ranged_Damage_Multiplier
     * (Archery 0: no Skill Shot). The counter is put back as it was.
     */
    static Scenario mobMastery() {
        // Literals (TODO.md §87.E8; the bonuses are the 2026-07-30 ruling's halved +1 / +2 / +3), never HunterManager's
        // arrays: the harness shares the JVM with the jar under test, so an expectation read from them moves with any
        // change to them (T2's mutation (g) passed that way).
        final int[] thresholds = {500, 2_500, 10_000};
        final double[] bonus = {1.0, 2.0, 3.0};
        final Supplier<ItemStack> fist = () -> ItemStack.EMPTY;
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena, the husk counter kept", ctx -> {
            arena(ctx, PrimarySkillType.HUNTER);
            ctx.remember("mastery.kept", ctx.mmo().getHunterManager().getKills(HUSK));
        }));
        steps.add(meleeRound("one kill below mastery 1", "mastery.below", fist, huskKills(thresholds[0] - 1)));
        for (int tier = 1; tier <= thresholds.length; tier++) {
            steps.add(meleeRound("mastery " + tier, "mastery.tier" + tier, fist, huskKills(thresholds[tier - 1])));
        }
        steps.add(shotRound("an arrow at mastery " + thresholds.length, "mastery.ranged", PrimarySkillType.ARCHERY,
                ctx -> 0, bow(), huskKills(thresholds[thresholds.length - 1])));
        steps.add(Step.server("score, the counter put back", ctx -> {
            mobKills(ctx).put(HUSK, ctx.recallInt("mastery.kept"));
            scoreSeam(ctx, "mastery.below", in -> in, "one kill below mastery 1");
            for (int tier = 1; tier <= thresholds.length; tier++) {
                final double add = bonus[tier - 1] * ctx.recallFloat("mastery.tier" + tier + ".charge");
                scoreSeam(ctx, "mastery.tier" + tier, in -> in + add, "a fist at mastery " + tier);
            }
            final double ranged = Math.max(0.0D, advanced().getHunterMasteryRangedDamageMultiplier());
            scoreSeam(ctx, "mastery.ranged", in -> in + bonus[bonus.length - 1] * ranged,
                    "an arrow at mastery " + thresholds.length);
            Mobs.clearLane(ctx);
        }));
        return new Scenario("hunter.mob_mastery", "under the control no hit leaves the seam with a figure",
                TIMEOUT_TICKS, steps);
    }

    // --- Hunter: Trophy Hunter ------------------------------------------------------------------------------------

    private static double trophyP(int level) {
        return configuredChance(SubSkillType.HUNTER_TROPHY_HUNTER, level);
    }

    /**
     * A natural {@code type} at melee reach with half a heart and nothing worn, Hunter at {@code level}, {@code pin} on the draws; a bare
     * fist kills it. {@code key.loot} is how many {@code loot} lie where it died, {@code key.draws} the draws made.
     */
    private static Step trophyRound(String what, String key, String type, Item loot,
            ToIntFunction<ScenarioContext> level, int tier, Consumer<ScenarioContext> pin) {
        final LivingEntity[] victim = new LivingEntity[1];
        final int[] draws = new int[1];
        final BlockPos[] where = new BlockPos[1];
        return Step.sequence(what, List.of(
                Step.server(what + ": the creature, the level, the draws", ctx -> {
                    Mobs.clearLane(ctx);
                    final EntityType<?> kind = Mobs.type(type);
                    victim[0] = Mobs.spawn(ctx, kind, EntitySpawnReason.NATURAL);
                    victim[0].addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 60, 0, false,
                            false));
                    // Half a heart, nothing worn: a zombie's own armour 2 takes a fist's 1 to 0.94, and a NATURAL spawn
                    // may roll worn armour, so 1 health could survive the blow (T1 smoke, fabric 26.3).
                    for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                            EquipmentSlot.FEET)) {
                        victim[0].setItemSlot(slot, ItemStack.EMPTY);
                    }
                    victim[0].setHealth(0.5F);
                    require(Mobs.hunterTier(victim[0]) == tier, key + ": a " + type + " is Hunter tier "
                            + Mobs.hunterTier(victim[0]) + " here, not " + tier);
                    ctx.setLevel(PrimarySkillType.HUNTER, level.applyAsInt(ctx));
                    ctx.setLevel(PrimarySkillType.UNARMED, 0);
                    ctx.holdInMainHand(ItemStack.EMPTY);
                    where[0] = victim[0].blockPosition();
                    draws[0] = Rolls.forcedDraws();
                    pin.accept(ctx);
                }),
                Actions.attack(what + ": the killing blow", HIT, ctx -> victim[0]),
                Step.server(what + ": dead", ctx -> {
                    ctx.remember(key + ".draws", Rolls.forcedDraws() - draws[0]);
                    Rolls.set(Rolls.Mode.OFF);
                    require(!victim[0].isAlive(), key + ": the half-heart " + type + " survived the fist");
                }),
                Step.waitTicks(DROP_SETTLE_TICKS),
                Step.server(what + ": the loot", ctx -> {
                    ctx.remember(key + ".loot", dropped(ctx, loot, where[0], 4.0D));
                    ctx.note(String.format("%s: Hunter %d, %d draws, %d %s", key,
                            ctx.skillLevel(PrimarySkillType.HUNTER), ctx.recallInt(key + ".draws"),
                            ctx.recallInt(key + ".loot"), BuiltInRegistries.ITEM.getKey(loot).getPath()));
                    Mobs.clearLane(ctx);
                })));
    }

    /**
     * A chicken drops exactly one raw chicken per roll of its loot table (feathers vary; they are not counted). Hunter
     * one level below Trophy Hunter, rolls ON: 1, no draw. At rank 1: a draw below p rolls the table again (2, 1 draw);
     * above p, 1 (1 draw). A zombie (tier 2) at rank 1, rolls ON: no draw, because rank 1 reaches tier 1 only.
     */
    static Scenario trophyHunter() {
        final ToIntFunction<ScenarioContext> rank1 = ctx -> unlock(SubSkillType.HUNTER_TROPHY_HUNTER, 1);
        return new Scenario("hunter.trophy_hunter", "under the control no kill rolls its loot twice", TIMEOUT_TICKS,
                List.of(
                        Step.server("the arena", ctx -> arena(ctx, PrimarySkillType.HUNTER)),
                        trophyRound("one level below, rolls ON", "trophy.below", "chicken", Items.CHICKEN,
                                ctx -> rank1.applyAsInt(ctx) - 1, 1, ctx -> Rolls.set(Rolls.Mode.ON)),
                        trophyRound("rank 1, a draw below p", "trophy.won", "chicken", Items.CHICKEN, rank1, 1,
                                ctx -> Rolls.force(trophyP(rank1.applyAsInt(ctx)) - Rolls.BOUNDARY)),
                        trophyRound("rank 1, a draw above p", "trophy.lost", "chicken", Items.CHICKEN, rank1, 1,
                                ctx -> Rolls.force(trophyP(rank1.applyAsInt(ctx)) + Rolls.BOUNDARY)),
                        trophyRound("rank 1, a zombie, rolls ON", "trophy.zombie", "zombie", Items.ROTTEN_FLESH,
                                rank1, 2, ctx -> Rolls.set(Rolls.Mode.ON)),
                        Step.server("score", ctx -> {
                            check(ctx.recallInt("trophy.below.loot") == 1, "one level below Trophy Hunter the chicken "
                                    + "dropped " + ctx.recallInt("trophy.below.loot") + " raw chicken");
                            check(ctx.recallInt("trophy.below.draws") == 0, "one level below Trophy Hunter the kill "
                                    + "drew " + ctx.recallInt("trophy.below.draws"));
                            check(ctx.recallInt("trophy.won.loot") == 2, "a won Trophy Hunter draw dropped "
                                    + ctx.recallInt("trophy.won.loot") + " raw chicken, not 2");
                            check(ctx.recallInt("trophy.won.draws") == 1, "the won kill drew "
                                    + ctx.recallInt("trophy.won.draws") + ", not 1");
                            check(ctx.recallInt("trophy.lost.loot") == 1, "a lost Trophy Hunter draw dropped "
                                    + ctx.recallInt("trophy.lost.loot") + " raw chicken, not 1");
                            check(ctx.recallInt("trophy.lost.draws") == 1, "the lost kill drew "
                                    + ctx.recallInt("trophy.lost.draws") + ", not 1");
                            check(ctx.recallInt("trophy.zombie.draws") == 0, "rank 1 drew "
                                    + ctx.recallInt("trophy.zombie.draws") + " on a tier-2 zombie");
                        })));
    }

    // --- Hunter: Quarry Sense -------------------------------------------------------------------------------------

    /** The locale's message, as the client shows it: colour codes gone, in the player's language. */
    private static String plain(String key, Object... args) {
        return TextUtils.toText(LocaleLoader.getString(ExpectedLocale.current(), key, args)).getString();
    }

    private static LivingEntity quarry(ScenarioContext ctx) {
        return ctx.recall("quarry.husk", LivingEntity.class);
    }

    /**
     * A full-charge left-click on the husk with a bone (a cancelled blow never reaches the hit forward's damage, so
     * this waits for the forward or for hurt frames, then settles), as Beast Lore's scenario does.
     */
    private static Step strike(String what, String key) {
        final int[] charged = new int[1];
        final int[] damages = new int[1];
        return Step.sequence(what, List.of(
                Step.untilServer(what + ": a full charge, the husk out of its hurt frames", ctx -> {
                    final LivingEntity husk = quarry(ctx);
                    ctx.remember(key + ".before", husk.getHealth());
                    final boolean ready = ctx.player().getAttackStrengthScale(0.5F) >= 1.0F && husk.hurtTime == 0;
                    charged[0] = ready ? charged[0] + 1 : 0;
                    return charged[0] >= 3;
                }, 100, Verdict.Kind.INCONCLUSIVE),
                TamingSummonScenarios.markChat(key + ".chat"),
                Step.client(what + ": swing", ctx -> {
                    damages[0] = ctx.forwards("allowDamage");
                    ctx.minecraft().getConnection().send(
                            new net.minecraft.network.protocol.game.ServerboundAttackPacket(quarry(ctx).getId()));
                }),
                Step.untilServer(what + ": the swing reached the server", ctx -> ctx.forwards("allowDamage")
                        > damages[0] || quarry(ctx).hurtTime > 0, 100, Verdict.Kind.INCONCLUSIVE),
                Step.waitTicks(SETTLE_TICKS),
                Step.server(what + ": the husk", ctx -> ctx.remember(key + ".hurt", quarry(ctx).hurtTime > 0
                        || quarry(ctx).getHealth() < ctx.recallFloat(key + ".before")))));
    }

    /** Client: whether a Quarry Sense readout for the husk, with its kill count, arrived after {@code key}'s mark. */
    private static boolean readout(ScenarioContext ctx, String key) {
        final String header = ctx.recall("quarry.header", String.class);
        for (String line : TamingSummonScenarios.chatSince(ctx, key + ".chat")) {
            if (line.contains(header)) {
                check(line.contains(ctx.recall("quarry.slain", String.class)), key + ": the readout \""
                        + line.replace('\n', '|') + "\" lacks \"" + ctx.recall("quarry.slain", String.class) + "\"");
                ctx.note(key + ": \"" + line.replace('\n', '|') + "\"");
                return true;
            }
        }
        return false;
    }

    /**
     * A bone in hand. Hunter 0 (below the unlock), sneaking: the blow lands, no readout. At the unlock, sneaking: the
     * blow is cancelled and the readout names the husk and how many the player has slain. At the unlock, upright: the
     * blow lands, no readout.
     */
    static Scenario quarrySense() {
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena, a husk, a bone", ctx -> {
            arena(ctx, PrimarySkillType.HUNTER);
            final LivingEntity husk = sturdy(ctx, -1.0D);
            ctx.remember("quarry.husk", husk);
            ctx.holdInMainHand(new ItemStack(Items.BONE));
            ctx.remember("quarry.header", plain("Hunter.SubSkill.QuarrySense.Lore",
                    husk.getType().getDescription().getString()));
            ctx.remember("quarry.slain", plain("Hunter.SubSkill.QuarrySense.Lore.Slain",
                    ctx.mmo().getHunterManager().getKills(HUSK)));
            ctx.setLevel(PrimarySkillType.HUNTER, unlock(SubSkillType.HUNTER_QUARRY_SENSE, 1) - 1);
        }));
        steps.add(Step.untilClient("the client holds the bone", ctx -> ctx.minecraft().player != null
                && ctx.minecraft().player.getMainHandItem().is(Items.BONE), 40, Verdict.Kind.INCONCLUSIVE));
        steps.add(Abilities.withShift("locked, sneaking", strike("locked, sneaking", "quarry.locked")));
        steps.add(Step.client("locked, sneaking: no readout", ctx -> check(!readout(ctx, "quarry.locked"),
                "below Quarry Sense's unlock a readout arrived")));
        steps.add(Abilities.letGoOfShift());
        steps.add(Step.server("Quarry Sense's unlock", ctx -> ctx.setLevel(PrimarySkillType.HUNTER,
                unlock(SubSkillType.HUNTER_QUARRY_SENSE, 1))));
        steps.add(Abilities.withShift("unlocked, sneaking", strike("unlocked, sneaking", "quarry.read")));
        steps.add(Step.untilClient("unlocked, sneaking: the readout", ctx -> readout(ctx, "quarry.read"), CHAT_TICKS,
                Verdict.Kind.FAIL));
        steps.add(Abilities.letGoOfShift());
        steps.add(strike("unlocked, upright", "quarry.upright"));
        steps.add(Step.client("score", ctx -> {
            check(ctx.recall("quarry.locked.hurt", Boolean.class), "below Quarry Sense's unlock the blow was cancelled");
            check(!ctx.recall("quarry.read.hurt", Boolean.class), "Quarry Sense did not cancel the sneaking blow");
            check(ctx.recall("quarry.upright.hurt", Boolean.class), "an upright bone blow was cancelled");
            check(!readout(ctx, "quarry.upright"), "an upright bone blow read the hunt log");
        }));
        steps.add(Step.server("clear", Mobs::clearLane));
        return new Scenario("hunter.quarry_sense", "under the control the blow lands and nothing is read",
                TIMEOUT_TICKS, steps);
    }
}
