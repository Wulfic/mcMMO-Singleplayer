package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.configuredChance;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Taming's eight pet-damage sub-skills (TODO.md §87.E6a): Gore, Sharpened Claws, Fast Food Service and Pummel on the
 * wolf's bite; Thick Fur, Shock Proof, Holy Hound and Environmentally Aware on what hurts the wolf. Every factor is read
 * from the loaded advanced.yml / skillranks.yml and measured as the ratio to <b>the same hit one level below the
 * unlock</b> (E6-M6), never as a restated vanilla number: armour, difficulty and vanilla's own damage path cancel out,
 * and only mcMMO's factor is left.
 *
 * <p>The wolf is the player's: {@code setTame(true, true)} plus the owner, never {@code tame(player)}, which pays tame
 * XP (E6-M4). A bite is the wolf's own melee ({@code Mob#doHurtTarget}, what its attack goal calls) on a fresh NoAI
 * zombie; a hit on the wolf is a NoAI zombie's {@code doHurtTarget}, an arrow, an explosion, a potion effect, a fall or
 * a block. Under the unhooked control every arm is gone ({@code ControlDamageProbeMixin} cuts the damage seam; the
 * {@code allowDamage} forward that cancels a fall is unhooked by the recorder): every scenario has a half that FAILS.
 */
final class TamingCombatScenarios {

    private static final double HEALTH_TOLERANCE = 1e-4D;
    /** Where a bite's target and the biting wolf stand, along +x from the player. */
    private static final double TARGET_RANGE = 2.6D;
    private static final double BITER_RANGE = 1.2D;
    /** Where a wolf that is hurt stands, along +x: past melee reach of nothing, inside the arena. */
    private static final int WOLF_RANGE = 4;
    /** The explosion: this far past the wolf along +x, this power; the player is out of its reach. */
    private static final double BLAST_OFFSET = 1.5D;
    private static final float BLAST_POWER = 2.0F;
    private static final int FALL_HEIGHT = 10;
    /** Environmentally Aware's teleport: the wolf ends within this of the player, from WOLF_RANGE away. */
    private static final double TELEPORTED_WITHIN = 1.0D;
    private static final int HIT_TIMEOUT_TICKS = 100;
    /** How long a wolf whose fire Thick Fur put out is watched for another burn tick (vanilla burns every 20). */
    private static final int BURN_WATCH_TICKS = 45;
    private static final int TIMEOUT_TICKS = 20 * 60 * 4;

    private TamingCombatScenarios() {
    }

    static List<Scenario> all() {
        return List.of(gore(), sharpenedClaws(), fastFoodService(), pummel(), thickFur(), shockProof(), holyHound(),
                environmentallyAware());
    }

    private static AdvancedConfig advanced() {
        return McMMOMod.getAdvancedConfig();
    }

    /** A rank-1 unlock, read when the round runs (the registry is built before a config loads: E5a smoke 1). */
    private static int unlock(SubSkillType subSkill) {
        return Anvils.unlockLevel(subSkill, 1);
    }

    private static double gorePercentAt(int taming) {
        return configuredChance(SubSkillType.TAMING_GORE, taming);
    }

    // --- the wolf ---------------------------------------------------------------------------------------------------

    /**
     * Server thread: one of the player's wolves, {@code range} blocks along +x, sitting, at full health. Tamed with
     * {@code setTame(true, true)} + the owner (tame(player) pays tame XP, E6-M4). {@code ai}: a wolf that must fall or
     * step on a block keeps its AI (vanilla moves only a mob with one); a biting wolf has none, so it bites only when
     * told to.
     */
    private static Wolf wolf(ScenarioContext ctx, double range, boolean ai) {
        final LivingEntity living = Mobs.spawnAt(ctx, Mobs.type("wolf"), EntitySpawnReason.NATURAL, range);
        require(living instanceof Wolf, "a wolf is not a Wolf here");
        final Wolf wolf = (Wolf) living;
        wolf.setTame(true, true);
        wolf.setOwner(ctx.player());
        require(wolf.isOwnedBy(ctx.player()), "the wolf is not the player's");
        wolf.setNoAi(!ai);
        wolf.setOrderedToSit(true);
        wolf.setInSittingPose(true);
        wolf.setHealth(wolf.getMaxHealth());
        return wolf;
    }

    private static Mob zombie(ScenarioContext ctx, double range) {
        final LivingEntity living = Mobs.spawnAt(ctx, Mobs.type("zombie"), EntitySpawnReason.NATURAL, range);
        living.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 60, 0, false, false));
        require(living instanceof Mob, "a zombie is not a Mob here");
        return (Mob) living;
    }

    private static void arena(ScenarioContext ctx) {
        CombatScenarios.arena(ctx);
        Rolls.set(Rolls.Mode.OFF);
    }

    // --- the bite ---------------------------------------------------------------------------------------------------

    /** One bite's readings. {@code speedX}: the target's velocity along +x (the wolf's look) right after the bite. */
    private record Bite(int taming, float lost, float wolfBefore, float wolfAfter, double speedX, double speedSide,
            int draws) {
    }

    /**
     * A fresh zombie and a fresh wolf facing it along +x, Taming at {@code taming}, the wolf at {@code wolfShare} of
     * its max health; {@code pin} pins the bite's rolls ({@code draws} of them: Fast Food Service and Pummel from their
     * unlock, Gore from its, in that order, E6-M5); the wolf bites. Scored on the spot: Taming did not level, it was
     * paid, nothing else moved, and exactly {@code draws} rolls were drawn. Remembered under {@code key}.
     */
    private static Step bite(String what, String key, ToIntFunction<ScenarioContext> taming, float wolfShare,
            int draws, Consumer<ScenarioContext> pin) {
        return Step.server(what, ctx -> {
            Mobs.clear(ctx);
            final Mob target = zombie(ctx, TARGET_RANGE);
            final Wolf biter = wolf(ctx, BITER_RANGE, false);
            biter.setYRot(-90.0F);
            biter.setYHeadRot(-90.0F);
            biter.setXRot(0.0F);
            final int level = taming.applyAsInt(ctx);
            ctx.setLevel(PrimarySkillType.TAMING, level);
            biter.setHealth(biter.getMaxHealth() * wolfShare);
            final Map<PrimarySkillType, String> before = ctx.skillSnapshot();
            final float xp = ctx.xp(PrimarySkillType.TAMING);
            final float wolfBefore = biter.getHealth();
            final float health = target.getHealth();
            final int drawsBefore = Rolls.forcedDraws();
            pin.accept(ctx);
            require(biter.doHurtTarget(ctx.level(), target), "the wolf's bite did not land");
            final int drawn = Rolls.forcedDraws() - drawsBefore;
            Rolls.set(Rolls.Mode.OFF);
            final Vec3 velocity = target.getDeltaMovement();
            final Bite bite = new Bite(level, health - target.getHealth(), wolfBefore, biter.getHealth(), velocity.x,
                    Math.abs(velocity.z), drawn);
            ctx.remember(key, bite);
            ctx.remember(key + ".max", biter.getMaxHealth());
            require(ctx.skillLevel(PrimarySkillType.TAMING) == level, key + ": Taming levelled on the bite");
            check(drawn == draws, key + ": the bite drew " + drawn + " rolls, expected " + draws + " (Fast Food "
                    + "Service, Pummel, Gore from their unlocks)");
            check(ctx.xp(PrimarySkillType.TAMING) > xp, key + ": the bite paid no Taming XP (the wolf's assist)");
            final List<String> moved = new ArrayList<>(ctx.movedSince(before));
            moved.removeIf(line -> line.startsWith(PrimarySkillType.TAMING + " "));
            check(moved.isEmpty(), key + ": skills that must not move did: " + moved);
            ctx.note(String.format("%s: Taming %d, the bite took %.4f, the wolf %.2f -> %.2f, target v.x %.4f",
                    key, level, bite.lost(), wolfBefore, bite.wolfAfter(), velocity.x));
        });
    }

    private static Bite bite(ScenarioContext ctx, String key) {
        return ctx.recall(key, Bite.class);
    }

    private static void pinSequence(double... draws) {
        Rolls.sequence(Rolls.Mode.OFF.draw(), draws);
    }

    private static final double WIN = Rolls.Mode.ON.draw();
    private static final double LOSE = Rolls.Mode.OFF.draw();

    /**
     * Gore's chance p at its unlock, restated from advanced.yml (ruling 25): one level below, nothing is drawn and the
     * bite takes b; at the unlock a draw at p + ε takes b, at p − ε it takes b × Modifier.
     */
    static Scenario gore() {
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena", TamingCombatScenarios::arena));
        steps.add(bite("one level below Gore", "gore.below", ctx -> unlock(SubSkillType.TAMING_GORE) - 1, 1.0F, 0,
                ctx -> Rolls.set(Rolls.Mode.OFF)));
        steps.add(bite("Gore's unlock, a draw above p", "gore.lost", ctx -> unlock(SubSkillType.TAMING_GORE), 1.0F, 1,
                ctx -> Rolls.force(gorePercentAt(unlock(SubSkillType.TAMING_GORE)) + Rolls.BOUNDARY)));
        steps.add(bite("Gore's unlock, a draw below p", "gore.won", ctx -> unlock(SubSkillType.TAMING_GORE), 1.0F, 1,
                ctx -> Rolls.force(gorePercentAt(unlock(SubSkillType.TAMING_GORE)) - Rolls.BOUNDARY)));
        steps.add(Step.server("score", ctx -> {
            final float base = bite(ctx, "gore.below").lost();
            final double p = gorePercentAt(unlock(SubSkillType.TAMING_GORE));
            require(p > 0.0D && p < 1.0D, "Gore's chance at its unlock is " + p + ": no draw can tell won from lost");
            check(Math.abs(bite(ctx, "gore.lost").lost() - base) < HEALTH_TOLERANCE, "a lost Gore roll took "
                    + bite(ctx, "gore.lost").lost() + ", the plain bite " + base);
            final double gored = base * advanced().getGoreModifier();
            check(Math.abs(bite(ctx, "gore.won").lost() - gored) < HEALTH_TOLERANCE, "a won Gore roll took "
                    + bite(ctx, "gore.won").lost() + ", expected " + gored + " (the bite x Modifier)");
            ctx.note(String.format("Gore at %d: p = %.4f, the bite %.4f gored to %.4f", unlock(SubSkillType.TAMING_GORE),
                    p, base, bite(ctx, "gore.won").lost()));
        }));
        return new Scenario("taming.gore", "under the control a won roll takes the plain bite", TIMEOUT_TICKS, steps);
    }

    /** Gore forced on: one level below Sharpened Claws the bite takes b × Modifier; at its unlock + Bonus. */
    static Scenario sharpenedClaws() {
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena", TamingCombatScenarios::arena));
        steps.add(bite("the plain bite, below Gore", "claws.base", ctx -> unlock(SubSkillType.TAMING_GORE) - 1, 1.0F, 0,
                ctx -> Rolls.set(Rolls.Mode.OFF)));
        steps.add(bite("one level below Sharpened Claws, gored", "claws.below",
                ctx -> unlock(SubSkillType.TAMING_SHARPENED_CLAWS) - 1, 1.0F, 3, ctx -> pinSequence(LOSE, LOSE, WIN)));
        steps.add(bite("Sharpened Claws' unlock, gored", "claws.at", ctx -> unlock(SubSkillType.TAMING_SHARPENED_CLAWS),
                1.0F, 3, ctx -> pinSequence(LOSE, LOSE, WIN)));
        steps.add(Step.server("score", ctx -> {
            final double gored = bite(ctx, "claws.base").lost() * advanced().getGoreModifier();
            check(Math.abs(bite(ctx, "claws.below").lost() - gored) < HEALTH_TOLERANCE, "one level below Sharpened "
                    + "Claws the gored bite took " + bite(ctx, "claws.below").lost() + ", expected " + gored);
            final double clawed = gored + advanced().getSharpenedClawsBonus();
            check(Math.abs(bite(ctx, "claws.at").lost() - clawed) < HEALTH_TOLERANCE, "at Sharpened Claws' unlock the "
                    + "gored bite took " + bite(ctx, "claws.at").lost() + ", expected " + clawed + " (+ Bonus)");
        }));
        return new Scenario("taming.sharpened_claws", "under the control no bite gains Gore or the Bonus",
                TIMEOUT_TICKS, steps);
    }

    /**
     * A half-health wolf bites, Gore lost: one level below Fast Food Service it is not healed; at the unlock a won
     * draw heals it by the damage the bite dealt before any bonus, i.e. a plain bite one level below Gore, and a lost
     * draw leaves it. (Compared with that plain bite, never with the round's own loss, so a Gore defect fails
     * {@code taming.gore} alone.)
     */
    static Scenario fastFoodService() {
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena", TamingCombatScenarios::arena));
        steps.add(bite("the plain bite, below Gore", "food.base", ctx -> unlock(SubSkillType.TAMING_GORE) - 1, 0.5F, 0,
                ctx -> Rolls.set(Rolls.Mode.OFF)));
        steps.add(bite("one level below Fast Food Service", "food.below",
                ctx -> unlock(SubSkillType.TAMING_FAST_FOOD_SERVICE) - 1, 0.5F, 1, ctx -> Rolls.set(Rolls.Mode.OFF)));
        steps.add(bite("the unlock, the draw lost", "food.lost", ctx -> unlock(SubSkillType.TAMING_FAST_FOOD_SERVICE),
                0.5F, 3, ctx -> pinSequence(LOSE, LOSE, LOSE)));
        steps.add(bite("the unlock, the draw won", "food.won", ctx -> unlock(SubSkillType.TAMING_FAST_FOOD_SERVICE),
                0.5F, 3, ctx -> pinSequence(WIN, LOSE, LOSE)));
        steps.add(Step.server("score", ctx -> {
            for (String key : List.of("food.below", "food.lost")) {
                final Bite bite = bite(ctx, key);
                check(Math.abs(bite.wolfAfter() - bite.wolfBefore()) < HEALTH_TOLERANCE, key + ": the wolf went "
                        + bite.wolfBefore() + " -> " + bite.wolfAfter() + " with no heal due");
            }
            final Bite won = bite(ctx, "food.won");
            final float plain = bite(ctx, "food.base").lost();
            final float healed = Math.min(won.wolfBefore() + plain, ctx.recallFloat("food.won.max"));
            check(Math.abs(won.wolfAfter() - healed) < HEALTH_TOLERANCE, "a won Fast Food Service took the wolf "
                    + won.wolfBefore() + " -> " + won.wolfAfter() + ", expected + the plain bite's " + plain);
        }));
        return new Scenario("taming.fast_food_service", "under the control a won draw heals nothing", TIMEOUT_TICKS,
                steps);
    }

    /**
     * One level below Pummel, and at its unlock with the draw lost, the target is knocked back by vanilla alone (v0
     * along +x, the wolf's look); with the draw won Pummel sets its velocity to the look × 1.5 first, and vanilla's
     * knockback then halves what it finds, so the target leaves 0.75 faster, still along the look (measured, smoke 1:
     * 0.4000 -> 1.1500).
     */
    static Scenario pummel() {
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena", TamingCombatScenarios::arena));
        steps.add(bite("one level below Pummel", "pummel.below", ctx -> unlock(SubSkillType.TAMING_PUMMEL) - 1, 1.0F, 1,
                ctx -> Rolls.set(Rolls.Mode.OFF)));
        steps.add(bite("the unlock, the draw lost", "pummel.lost", ctx -> unlock(SubSkillType.TAMING_PUMMEL), 1.0F, 3,
                ctx -> pinSequence(LOSE, LOSE, LOSE)));
        steps.add(bite("the unlock, the draw won", "pummel.won", ctx -> unlock(SubSkillType.TAMING_PUMMEL), 1.0F, 3,
                ctx -> pinSequence(LOSE, WIN, LOSE)));
        steps.add(Step.server("score", ctx -> {
            final double v0 = bite(ctx, "pummel.below").speedX();
            check(Math.abs(bite(ctx, "pummel.lost").speedX() - v0) < 1e-6D, "a lost Pummel left the target at "
                    + bite(ctx, "pummel.lost").speedX() + ", vanilla's knockback alone " + v0);
            final Bite won = bite(ctx, "pummel.won");
            check(Math.abs(won.speedX() - v0 - PUMMEL_GAIN) < 1e-4D, String.format("a won Pummel left the target at "
                    + "%.4f along the wolf's look, vanilla alone %.4f: expected %.2f more", won.speedX(), v0,
                    PUMMEL_GAIN));
            check(won.speedSide() < 1e-3D, "a won Pummel threw the target sideways (" + won.speedSide() + ")");
            ctx.note(String.format("Pummel: v.x %.4f lost, %.4f won", v0, won.speedX()));
        }));
        return new Scenario("taming.pummel", "under the control a won draw knocks back as vanilla", TIMEOUT_TICKS,
                steps);
    }

    /**
     * Pummel's 1.5 (legacy's hardcoded knockback, {@code TamingManager#PUMMEL_KNOCKBACK}), halved by vanilla's
     * knockback, which keeps half the velocity it finds. Measured on fabric 26.3 (smoke 1), exact to 1e-4.
     */
    private static final double PUMMEL_GAIN = 1.5D / 2.0D;

    // --- what hurts the wolf ----------------------------------------------------------------------------------------

    /** The hit {@code hurt} deals the player's wolf: what it took, and whether it was still burning after. */
    private record Taken(float lost, boolean burning, DamageSource source, Vec3 at) {
    }

    /**
     * Server thread, then polled: a fresh wolf (AI on, sitting) at {@code range}, Taming at {@code taming}; {@code
     * hurt} sets up what hurts it; the poll ends at the first tick its health has dropped, or its last damage source
     * is set (Environmentally Aware's FALL arm cancels the hit outright), or {@code landed} holds. INCONCLUSIVE when
     * nothing ever reached it. Remembered under {@code key}.
     */
    private static Step hurtWolf(String what, String key, ToIntFunction<ScenarioContext> taming, float share,
            BiConsumer<ScenarioContext, Wolf> hurt, Predicate<Wolf> landed) {
        final Wolf[] wolf = new Wolf[1];
        final float[] start = new float[1];
        return Step.sequence(what, List.of(
                Step.server("a wolf; Taming", ctx -> {
                    Mobs.clear(ctx);
                    wolf[0] = wolf(ctx, WOLF_RANGE, true);
                    final int level = taming.applyAsInt(ctx);
                    ctx.setLevel(PrimarySkillType.TAMING, level);
                    ctx.remember(key + ".level", level);
                    wolf[0].setHealth(wolf[0].getMaxHealth() * share);
                    start[0] = wolf[0].getHealth();
                    hurt.accept(ctx, wolf[0]);
                }),
                Step.untilServer("the hit reaches the wolf", ctx -> {
                    final Wolf w = wolf[0];
                    final boolean hit = w.getHealth() < start[0] - HEALTH_TOLERANCE
                            || w.getLastDamageSource() != null || landed.test(w);
                    if (hit) {
                        ctx.remember(key, new Taken(start[0] - w.getHealth(), w.isOnFire(), w.getLastDamageSource(),
                                w.position()));
                        ctx.remember(key + ".wolf", w);
                    }
                    return hit;
                }, HIT_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE, () -> "health " + wolf[0].getHealth() + " of "
                        + start[0] + ", last damage " + wolf[0].getLastDamageSource())));
    }

    private static Taken taken(ScenarioContext ctx, String key) {
        return ctx.recall(key, Taken.class);
    }

    /** Server thread: {@code key.at} took 1 / {@code divisor} of what {@code key.below} took. */
    private static void scoreShare(ScenarioContext ctx, String key, double divisor, String name) {
        final float below = taken(ctx, key + ".below").lost();
        final float at = taken(ctx, key + ".at").lost();
        require(below > HEALTH_TOLERANCE, key + ": the hit one level below took nothing");
        check(Math.abs(at - below / divisor) < HEALTH_TOLERANCE, String.format("%s: %.4f below the unlock, %.4f at "
                + "it; expected 1/%s of it, %.4f", name, below, at, divisor, below / divisor));
        ctx.note(String.format("%s: %.4f -> %.4f", name, below, at));
    }

    /**
     * A zombie's strike and an arrow from a fixed launch, one level below Thick Fur and at its unlock: 1 / Modifier.
     * Then a burning wolf: below the unlock it still burns after its first burn tick; at it the fire is out at once,
     * and no second burn tick lands.
     */
    static Scenario thickFur() {
        final ToIntFunction<ScenarioContext> below = ctx -> unlock(SubSkillType.TAMING_THICK_FUR) - 1;
        final ToIntFunction<ScenarioContext> at = ctx -> unlock(SubSkillType.TAMING_THICK_FUR);
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena", TamingCombatScenarios::arena));
        final String[] keys = {"fur.strike", "fur.arrow"};
        for (String key : keys) {
            final boolean arrow = key.endsWith("arrow");
            for (boolean unlocked : new boolean[] {false, true}) {
                steps.add(hurtWolf((arrow ? "an arrow" : "a zombie's strike") + (unlocked ? " at" : " below")
                        + " Thick Fur", key + (unlocked ? ".at" : ".below"), unlocked ? at : below, 1.0F,
                        arrow ? TamingCombatScenarios::shootArrow : TamingCombatScenarios::strikeWolf, w -> false));
            }
            final String name = "Thick Fur on " + (arrow ? "an arrow" : "a strike");
            steps.add(Step.server("score " + name, ctx -> scoreShare(ctx, key, advanced().getThickFurModifier(),
                    name)));
        }
        for (boolean unlocked : new boolean[] {false, true}) {
            final String key = "fur.fire" + (unlocked ? ".at" : ".below");
            steps.add(hurtWolf("a burning wolf" + (unlocked ? " at" : " below") + " Thick Fur", key,
                    unlocked ? at : below, 1.0F, (ctx, w) -> w.setRemainingFireTicks(100), w -> false));
            steps.add(Step.waitTicks(BURN_WATCH_TICKS));
            steps.add(Step.server("score the fire" + (unlocked ? " at" : " below"), ctx -> {
                final Taken first = taken(ctx, key);
                final Wolf w = ctx.recall(key + ".wolf", Wolf.class);
                require(first.source() != null && first.source().is(DamageTypes.ON_FIRE), key + ": the first hit was "
                        + first.source() + ", not a burn");
                final float after = w.getMaxHealth() - w.getHealth();
                if (unlocked) {
                    check(!first.burning(), key + ": the wolf still burned after its first burn tick");
                    check(Math.abs(after - first.lost()) < HEALTH_TOLERANCE, key + ": the wolf took " + after
                            + " in all, more than its first burn tick's " + first.lost());
                } else {
                    check(first.burning() && after > first.lost() + HEALTH_TOLERANCE, key + ": below Thick Fur the "
                            + "wolf stopped burning (burning " + first.burning() + ", took " + after + ")");
                }
            }));
        }
        return new Scenario("taming.thick_fur", "under the control the wolf takes the whole hit and keeps burning",
                TIMEOUT_TICKS, steps);
    }

    /** A NoAI zombie beside the wolf strikes it with its own melee ({@code Mob#doHurtTarget}). */
    private static void strikeWolf(ScenarioContext ctx, Wolf wolf) {
        final Mob zombie = zombie(ctx, WOLF_RANGE + 1.2D);
        require(zombie.doHurtTarget(ctx.level(), wolf), "the zombie's strike did not land");
    }

    /** An arrow nobody shot, 2.5 blocks short of the wolf, launched at it along +x at 2.0 with no spread. */
    private static void shootArrow(ScenarioContext ctx, Wolf wolf) {
        final Level level = wolf.level();
        final Vec3 from = wolf.position().add(-2.5D, wolf.getBbHeight() / 2.0D, 0.0D);
        final Arrow arrow = new Arrow(level, from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
        arrow.shoot(1.0D, 0.0D, 0.0D, 2.0F, 0.0F);
        require(level.addFreshEntity(arrow), "the world refused the arrow");
    }

    /** One explosion at a fixed offset past the wolf, no block broken: 1 / Modifier at the unlock. */
    static Scenario shockProof() {
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena", TamingCombatScenarios::arena));
        for (boolean unlocked : new boolean[] {false, true}) {
            steps.add(hurtWolf("an explosion" + (unlocked ? " at" : " below") + " Shock Proof",
                    "shock" + (unlocked ? ".at" : ".below"), unlocked ? ctx -> unlock(SubSkillType.TAMING_SHOCK_PROOF)
                            : ctx -> unlock(SubSkillType.TAMING_SHOCK_PROOF) - 1, 1.0F,
                    (ctx, w) -> w.level().explode(null, w.getX() + BLAST_OFFSET, w.getY(), w.getZ(), BLAST_POWER,
                            Level.ExplosionInteraction.NONE), w -> false));
        }
        steps.add(Step.server("score Shock Proof", ctx -> {
            require(taken(ctx, "shock.at").source() != null && taken(ctx, "shock.at").source().is(
                    net.minecraft.tags.DamageTypeTags.IS_EXPLOSION), "the hit was not an explosion");
            scoreShare(ctx, "shock", advanced().getShockProofModifier(), "Shock Proof");
            check(ctx.player().getHealth() == ctx.player().getMaxHealth(), "the explosion reached the player");
        }));
        return new Scenario("taming.shock_proof", "under the control the explosion's whole hit lands", TIMEOUT_TICKS,
                steps);
    }

    /**
     * Poison II and Wither II on the player's wolf, first hit each: one level below Holy Hound (ruling 24: its own
     * rank) a half-health wolf loses the hit; at the unlock it loses nothing (healed back, then hit); at full health
     * it still loses the hit (the heal is clamped at max health).
     */
    static Scenario holyHound() {
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena", TamingCombatScenarios::arena));
        final List<Effect> effects = List.of(new Effect("poison", MobEffects.POISON,
                TamingCombatScenarios::isPoisonHit), new Effect("wither", MobEffects.WITHER,
                source -> source.is(DamageTypes.WITHER)));
        for (Effect effect : effects) {
            for (String round : List.of("below", "at", "full")) {
                final String key = "hound." + effect.name() + "." + round;
                steps.add(hurtWolf(effect.name() + ", " + round, key, round.equals("below")
                        ? ctx -> unlock(SubSkillType.TAMING_HOLY_HOUND) - 1
                        : ctx -> unlock(SubSkillType.TAMING_HOLY_HOUND), round.equals("full") ? 1.0F : 0.5F,
                        (ctx, w) -> w.addEffect(new MobEffectInstance(effect.effect(), 200, 1)), w -> false));
            }
            steps.add(Step.server("score " + effect.name(), ctx -> {
                for (String round : List.of("below", "at", "full")) {
                    final Taken hit = taken(ctx, "hound." + effect.name() + "." + round);
                    require(hit.source() != null && effect.type().test(hit.source()), effect.name() + " " + round
                            + ": the first hit was " + hit.source() + " (" + hit.source().typeHolder().getRegisteredName()
                            + ")");
                }
                final float below = taken(ctx, "hound." + effect.name() + ".below").lost();
                check(below > HEALTH_TOLERANCE, effect.name() + ": one level below Holy Hound the hit took nothing");
                check(Math.abs(taken(ctx, "hound." + effect.name() + ".at").lost()) < HEALTH_TOLERANCE, effect.name()
                        + ": at Holy Hound's unlock a hurt wolf lost " + taken(ctx, "hound." + effect.name()
                        + ".at").lost());
                check(Math.abs(taken(ctx, "hound." + effect.name() + ".full").lost() - below) < HEALTH_TOLERANCE,
                        effect.name() + ": a full-health wolf lost " + taken(ctx, "hound." + effect.name()
                                + ".full").lost() + ", expected the whole " + below);
                ctx.note(String.format("%s: %.2f below, %.2f at, %.2f at full health", effect.name(), below,
                        taken(ctx, "hound." + effect.name() + ".at").lost(), taken(ctx, "hound." + effect.name()
                                + ".full").lost()));
            }));
        }
        return new Scenario("taming.holy_hound", "under the control a hurt wolf at the unlock loses the hit",
                TIMEOUT_TICKS, steps);
    }

    private record Effect(String name, Holder<MobEffect> effect, Predicate<DamageSource> type) {
    }

    /**
     * The Poison effect's hit, restated here by damage-type id, never asked of mcMMO: vanilla deals it as
     * {@code minecraft:magic}; NeoForge's patched {@code PoisonMobEffect} as {@code neoforge:poison} (gate 15 measured
     * it on NeoForge 26.3, TODO.md §87.E6a).
     */
    private static boolean isPoisonHit(DamageSource source) {
        return source.is(DamageTypes.MAGIC) || source.typeHolder().unwrapKey()
                .map(key -> key.identifier().getPath().equals("poison")).orElse(false);
    }

    /**
     * A 10-block fall: one level below Environmentally Aware the wolf takes it; at the unlock nothing lands at all.
     * On magma and on a lit campfire: below, the wolf is still on the block after its first hit; at the unlock it
     * stands at the player after it, and that hit still landed.
     */
    static Scenario environmentallyAware() {
        final ToIntFunction<ScenarioContext> below = ctx -> unlock(SubSkillType.TAMING_ENVIRONMENTALLY_AWARE) - 1;
        final ToIntFunction<ScenarioContext> at = ctx -> unlock(SubSkillType.TAMING_ENVIRONMENTALLY_AWARE);
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena", TamingCombatScenarios::arena));
        final boolean[] airborne = new boolean[1];
        for (boolean unlocked : new boolean[] {false, true}) {
            final String key = "aware.fall" + (unlocked ? ".at" : ".below");
            steps.add(hurtWolf("a fall" + (unlocked ? " at" : " below") + " the unlock", key, unlocked ? at : below,
                    1.0F, (ctx, w) -> {
                        airborne[0] = false;
                        w.snapTo(w.getX(), w.getY() + FALL_HEIGHT, w.getZ(), w.getYRot(), 0.0F);
                    }, w -> {
                        airborne[0] |= !w.onGround();
                        return airborne[0] && w.onGround();
                    }));
            steps.add(Step.waitTicks(3));
        }
        steps.add(Step.server("score the falls", ctx -> {
            final Wolf fell = ctx.recall("aware.fall.at.wolf", Wolf.class);
            check(taken(ctx, "aware.fall.below").lost() > HEALTH_TOLERANCE, "one level below Environmentally Aware "
                    + "the 10-block fall took nothing");
            check(fell.getHealth() == fell.getMaxHealth() && fell.getLastDamageSource() == null, "at Environmentally "
                    + "Aware's unlock the fall reached the wolf (health " + fell.getHealth() + ", last damage "
                    + fell.getLastDamageSource() + ")");
            ctx.note(String.format("a %d-block fall: %.2f below the unlock, none at it", FALL_HEIGHT,
                    taken(ctx, "aware.fall.below").lost()));
        }));
        for (String block : List.of("magma", "campfire")) {
            for (boolean unlocked : new boolean[] {false, true}) {
                final String key = "aware." + block + (unlocked ? ".at" : ".below");
                steps.add(Step.server("the " + block, ctx -> {
                    if (block.equals("magma") && !unlocked) {
                        ctx.remember("aware.floor", ctx.level().getBlockState(blockUnder(ctx, "magma")));
                    }
                    if (block.equals("campfire")) {
                        // The magma out of the floor again, so the wolf on the campfire is hurt by the campfire alone.
                        ctx.place(blockUnder(ctx, "magma"), ctx.recall("aware.floor", BlockState.class));
                    }
                    ctx.place(blockUnder(ctx, block), state(block));
                }));
                steps.add(hurtWolf("on " + block + (unlocked ? " at" : " below") + " the unlock", key,
                        unlocked ? at : below, 1.0F, (ctx, w) -> { }, w -> false));
                steps.add(Step.server("score " + block + (unlocked ? " at" : " below"), ctx -> {
                    final Taken hit = taken(ctx, key);
                    require(hit.lost() > HEALTH_TOLERANCE, key + ": the first hit took nothing");
                    final Vec3 player = ctx.player().position();
                    final double fromPlayer = hit.at().distanceTo(player);
                    if (unlocked) {
                        // Teleported onto the player's position, inside the player's hitbox: vanilla's entity push can
                        // part the two before the next poll (0.20 measured once on forge-26.1.1, 0.00 elsewhere). The
                        // wolf started WOLF_RANGE away, so "within a block of the player" is the teleport.
                        check(fromPlayer < TELEPORTED_WITHIN, String.format("%s: after its first hit the wolf is %.2f "
                                + "from the player, not teleported to them", key, fromPlayer));
                    } else {
                        check(fromPlayer > WOLF_RANGE - 1.0D, String.format("%s: below the unlock the wolf moved to "
                                + "%.2f from the player", key, fromPlayer));
                    }
                    ctx.note(String.format("%s: took %.2f (%s), %.2f from the player", key, hit.lost(),
                            hit.source() == null ? "?" : hit.source().getMsgId(), fromPlayer));
                }));
            }
        }
        return new Scenario("taming.environmentally_aware", "under the control the fall lands and no wolf is "
                + "teleported", TIMEOUT_TICKS, steps);
    }

    /** Magma replaces the floor under the wolf's spot; a campfire stands in the wolf's own cell. */
    private static BlockPos blockUnder(ScenarioContext ctx, String block) {
        return block.equals("magma") ? ctx.at(WOLF_RANGE, -1, 0) : ctx.at(WOLF_RANGE, 0, 0);
    }

    private static BlockState state(String block) {
        return block.equals("magma") ? Blocks.MAGMA_BLOCK.defaultBlockState()
                : Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true);
    }
}
