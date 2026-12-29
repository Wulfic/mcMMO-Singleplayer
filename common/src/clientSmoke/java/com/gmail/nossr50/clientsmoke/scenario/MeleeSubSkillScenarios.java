package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.configuredChance;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.datatypes.skills.SuperAbilityType;
import com.gmail.nossr50.datatypes.skills.ToolType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.CombatUtils;
import com.gmail.nossr50.platform.MetadataStore;
import com.gmail.nossr50.runnables.skills.RuptureTask;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.SpectralArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/**
 * The Swords and Unarmed sub-skills (TODO.md §87.E7a-1): Stab, Rupture (with its explosion, owner ruling 27) and
 * Counter Attack; Steel Arm Style, Arrow Deflect and Block Cracker. Every number is read from the loaded advanced.yml /
 * skillranks.yml / config.yml, and every damage bonus is measured as the difference to <b>the same hit one level below
 * the unlock</b>, never as a restated vanilla number. Creatures are sturdy NoAI zombies (no armour, 100 health, fire
 * resistance), so a sword or a fist lands the attack's own damage. Swings are the client's attack packet at a full
 * charge ({@link Actions#attack}); a zombie striking the player is its own melee ({@code Mob#doHurtTarget}). Under the
 * unhooked control the damage seam is cut ({@code ControlDamageProbeMixin}), the {@code allowDamage} and
 * {@code attackBlock} forwards are unhooked: every scenario has a half that FAILS.
 */
final class MeleeSubSkillScenarios {

    private static final double TOLERANCE = 1e-3D;
    private static final float STURDY_HEALTH = 100.0F;
    /** The player's hurt frames (vanilla 20 ticks) waited out before the next strike or arrow, with slack. */
    private static final int PLAYER_IFRAME_TICKS = 25;
    /** Rupture's damage interval ({@link RuptureTask#DAMAGE_TICK_INTERVAL}), restated: advanced.yml says twice a second. */
    private static final int BLEED_INTERVAL = 10;
    /**
     * Server ticks into the bleed the second swing is prepared, well before its end: timed on the client it came after the
     * bleed was over on a slow PC (TODO.md §104 M5).
     */
    private static final int RESTART_AFTER = 40;
    /** How far past the first hit's end a restarted bleed is read, still bleeding and not exploded. */
    private static final int BEFORE_END = 5;
    /** How long past a bleed's length a wait on it goes on. */
    private static final int END_SLACK = 10;
    private static final int ARROW_TIMEOUT_TICKS = 40;
    private static final int TIMEOUT_TICKS = 20 * 60 * 4;
    private static final String HIT = CombatScenarios.HIT;

    private MeleeSubSkillScenarios() {
    }

    static List<Scenario> all() {
        return List.of(stab(), rupture(), counterAttack(), steelArmStyle(), arrowDeflect(), blockCracker());
    }

    private static AdvancedConfig advanced() {
        return McMMOMod.getAdvancedConfig();
    }

    /** A rank's unlock, read when the round runs (the registry is built before a config loads: E5a smoke 1). */
    private static int unlock(SubSkillType subSkill, int rank) {
        return Anvils.unlockLevel(subSkill, rank);
    }

    /**
     * Server thread: hostile creatures stay, gains are not throttled, every roll OFF, Limit Break off for mobs, and no
     * natural regeneration (a full-food player heals 1 every 10 ticks, inside the read of a hit on them; the reset puts
     * it back).
     */
    private static void arena(ScenarioContext ctx, PrimarySkillType skill) {
        CombatScenarios.arena(ctx);
        ctx.server().getGameRules().set(GameRules.NATURAL_HEALTH_REGENERATION, false, ctx.server());
        CombatScenarios.requirePve(skill);
        require(!advanced().canApplyLimitBreakPVE(), "advanced.yml applies Limit Break to mobs: its flat bonus would "
                + "land on every hit measured here");
        Rolls.set(Rolls.Mode.OFF);
    }

    /** Server thread: the arena emptied, a natural zombie at melee reach with no AI, no armour, 100 health. */
    private static LivingEntity sturdy(ScenarioContext ctx) {
        Mobs.clear(ctx);
        final LivingEntity living = Mobs.spawn(ctx, Mobs.type("zombie"), EntitySpawnReason.NATURAL);
        if (living instanceof Mob mob) {
            mob.setNoAi(true);
            mob.setPersistenceRequired();
        }
        living.getAttribute(Attributes.MAX_HEALTH).setBaseValue(STURDY_HEALTH);
        living.setHealth(STURDY_HEALTH);
        living.getAttribute(Attributes.ARMOR).setBaseValue(0.0D);
        living.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 60, 0, false, false));
        return living;
    }

    // --- one swing ----------------------------------------------------------------------------------------------

    /**
     * A fresh sturdy zombie ({@code prepare} may change it), {@code skill} at {@code level}, {@code held} in hand,
     * {@code pin} pins the swing's rolls; one swing at a full charge. Then: {@code skill} did not level and was paid, no
     * other skill moved, the swing was at a full charge. Remembers {@code key.lost} (what the hit took), {@code
     * key.target}, {@code key.tick} (the server tick the hit landed) and {@code key.after} (the health right after).
     */
    private static Step swing(String what, String key, PrimarySkillType skill, ToIntFunction<ScenarioContext> level,
            Supplier<ItemStack> held, Consumer<LivingEntity> prepare, Consumer<ScenarioContext> pin) {
        final LivingEntity[] target = new LivingEntity[1];
        final int[] at = new int[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final float[] xp = new float[1];
        return Step.sequence(what, List.of(
                Step.server(what + ": a zombie, the level, the weapon", ctx -> {
                    target[0] = sturdy(ctx);
                    prepare.accept(target[0]);
                    at[0] = level.applyAsInt(ctx);
                    ctx.setLevel(skill, at[0]);
                    ctx.holdInMainHand(held.get());
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                    xp[0] = ctx.xp(skill);
                    pin.accept(ctx);
                }),
                Actions.attack(what + ": swing", HIT, ctx -> target[0]),
                Step.server(what + ": scored", ctx -> {
                    Rolls.set(Rolls.Mode.OFF);
                    final float lost = ctx.recallFloat(HIT + ".before") - ctx.recallFloat(HIT + ".after");
                    ctx.remember(key + ".lost", lost);
                    ctx.remember(key + ".after", ctx.recallFloat(HIT + ".after"));
                    ctx.remember(key + ".target", target[0]);
                    ctx.remember(key + ".tick", ctx.recallInt(HIT + ".tick"));
                    require(ctx.mmo().getAttackStrength() >= 0.999F, key + ": the swing was not at a full charge ("
                            + ctx.mmo().getAttackStrength() + ")");
                    require(ctx.skillLevel(skill) == at[0], key + ": " + skill + " levelled on the hit");
                    check(ctx.xp(skill) > xp[0], key + ": the hit paid no " + skill + " XP");
                    final List<String> moved = new ArrayList<>(ctx.movedSince(before));
                    moved.removeIf(line -> line.startsWith(skill + " "));
                    check(moved.isEmpty(), key + ": skills that must not move did: " + moved);
                    ctx.note(String.format("%s: %s %d, the hit took %.4f", key, skill, at[0], lost));
                })));
    }

    private static float lost(ScenarioContext ctx, String key) {
        return ctx.recallFloat(key + ".lost");
    }

    /** Server thread: {@code key.lost} is {@code below.lost} plus {@code bonus}. */
    private static void scoreBonus(ScenarioContext ctx, String below, String key, double bonus, String name) {
        final float base = lost(ctx, below);
        final float with = lost(ctx, key);
        require(base > 0.0F, below + ": the hit one level below took nothing");
        check(Math.abs(with - (base + bonus)) <= TOLERANCE, String.format("%s: %.4f below the unlock, %.4f at it; "
                + "expected +%s = %.4f", name, base, with, bonus, base + bonus));
        ctx.note(String.format("%s: %.4f -> %.4f (+%s)", name, base, with, bonus));
    }

    // --- Stab -----------------------------------------------------------------------------------------------------

    /** advanced.yml's Stab at {@code rank}: {@code Base_Damage + rank × Per_Rank_Multiplier}. */
    private static double stabAt(int rank) {
        return advanced().getStabBaseDamage() + rank * advanced().getStabPerRankMultiplier();
    }

    /** A netherite sword one level below Stab, at rank 1 and at rank 2: + Stab(1), + Stab(2). */
    static Scenario stab() {
        final Supplier<ItemStack> sword = () -> new ItemStack(Items.NETHERITE_SWORD);
        final Consumer<LivingEntity> plain = living -> {
        };
        final Consumer<ScenarioContext> off = ctx -> Rolls.set(Rolls.Mode.OFF);
        return new Scenario("swords.stab", "under the control the sword hit takes the same at every level",
                TIMEOUT_TICKS, List.of(
                        Step.server("the arena", ctx -> arena(ctx, PrimarySkillType.SWORDS)),
                        swing("one level below Stab", "stab.below", PrimarySkillType.SWORDS,
                                ctx -> unlock(SubSkillType.SWORDS_STAB, 1) - 1, sword, plain, off),
                        swing("Stab rank 1", "stab.rank1", PrimarySkillType.SWORDS,
                                ctx -> unlock(SubSkillType.SWORDS_STAB, 1), sword, plain, off),
                        swing("Stab rank 2", "stab.rank2", PrimarySkillType.SWORDS,
                                ctx -> unlock(SubSkillType.SWORDS_STAB, 2), sword, plain, off),
                        Step.server("score", ctx -> {
                            scoreBonus(ctx, "stab.below", "stab.rank1", stabAt(1), "Stab rank 1");
                            scoreBonus(ctx, "stab.below", "stab.rank2", stabAt(2), "Stab rank 2");
                            Mobs.clear(ctx);
                        })));
    }

    // --- Rupture --------------------------------------------------------------------------------------------------

    private static double rupturePAt(int rank) {
        return advanced().getRuptureChanceToApplyOnHit(rank) / 100.0D;
    }

    private static double tickAt(int rank) {
        return advanced().getRuptureTickDamage(false, rank);
    }

    private static double explosionAt(int rank) {
        return advanced().getRuptureExplosionDamage(false, rank);
    }

    /** A bleed's length in ticks: advanced.yml's seconds, capped at {@link RuptureTask#MAX_RUPTURE_TICKS}. */
    private static int bleedTicks() {
        return Math.min(advanced().getRuptureDurationSeconds(false) * 20, RuptureTask.MAX_RUPTURE_TICKS);
    }

    private static boolean bleeding(LivingEntity living) {
        return MetadataStore.get(living, RuptureTask.RUPTURE_KEY) != null;
    }

    private static LivingEntity target(ScenarioContext ctx, String key) {
        return ctx.recall(key + ".target", LivingEntity.class);
    }

    /** A sword hit at Swords {@code level}, every roll drawing {@code draw}. */
    private static Step ruptureHit(String what, String key, ToIntFunction<ScenarioContext> level,
            Function<ScenarioContext, Double> draw, Consumer<LivingEntity> prepare) {
        return swing(what, key, PrimarySkillType.SWORDS, level, () -> new ItemStack(Items.NETHERITE_SWORD), prepare,
                ctx -> Rolls.force(draw.apply(ctx)));
    }

    /**
     * Read on every server tick until {@code key}'s zombie no longer bleeds: remembers {@code key.endTick}, {@code
     * key.drop} (what it lost in that last tick: the bleed's final tick and the explosion), {@code key.end} (its health then) and the
     * skill snapshot taken right after the hit is compared: neither the bleed nor the explosion pays anything. FAIL when
     * it still bleeds past the bleed's length and {@link #END_SLACK}, or when the bleed's length, from the server tick
     * {@code fromKey}'s hit landed, is not {@link #bleedTicks}.
     */
    private static Step bleedEnds(String what, String key, String fromKey) {
        final float[] previous = new float[1];
        final float[] most = new float[1];
        final float[] lowest = new float[1];
        final boolean[] diedBleeding = new boolean[1];
        final List<String> trail = new ArrayList<>();
        final Map<PrimarySkillType, String> after = new EnumMap<>(PrimarySkillType.class);
        return Step.sequence(what, List.of(
                Step.server(what + ": the skills now", ctx -> {
                    after.clear();
                    after.putAll(ctx.skillSnapshot());
                    previous[0] = target(ctx, key).getHealth();
                    most[0] = 0.0F;
                    lowest[0] = previous[0];
                    diedBleeding[0] = false;
                    trail.clear();
                }),
                Step.everyServerTick(what, ctx -> {
                    final LivingEntity living = target(ctx, key);
                    trail.add(ctx.server().getTickCount() + ":" + living.getHealth() + (bleeding(living) ? "b" : ""));
                    if (trail.size() > 6) {
                        trail.remove(0);
                    }
                    if (bleeding(living)) {
                        previous[0] = living.getHealth();
                        most[0] = Math.max(most[0], ctx.recallFloat(key + ".after") - living.getHealth());
                        lowest[0] = Math.min(lowest[0], living.getHealth());
                        diedBleeding[0] |= !living.isAlive();
                        return false;
                    }
                    ctx.remember(key + ".most", most[0]);
                    ctx.remember(key + ".lowest", lowest[0]);
                    ctx.remember(key + ".diedBleeding", diedBleeding[0]);
                    ctx.remember(key + ".trail", "the last polls (tick:health, b = bleeding) " + trail);
                    ctx.remember(key + ".endTick", ctx.server().getTickCount());
                    ctx.remember(key + ".drop", previous[0] - living.getHealth());
                    ctx.remember(key + ".end", living.getHealth());
                    final List<String> moved = new ArrayList<>(ctx.movedSince(after));
                    moved.removeIf(line -> line.startsWith(PrimarySkillType.HUNTER + " ") && !living.isAlive());
                    check(moved.isEmpty(), key + ": the bleed or its explosion paid " + moved);
                    final int ticks = ctx.server().getTickCount() - ctx.recallInt(fromKey + ".tick");
                    check(Math.abs(ticks - bleedTicks()) <= ServerTicks.SLACK_TICKS, key + ": the bleed ended "
                            + ticks + " ticks after the hit that started it, not " + bleedTicks());
                    return true;
                }, RuptureTask.MAX_RUPTURE_TICKS + 3 * END_SLACK, Verdict.Kind.FAIL, () -> key + " still bleeds")));
    }

    /** Server thread: {@code key} ended with one drop of the rank's last tick plus {@code blast}, and lost {@code total}. */
    private static void scoreBleed(ScenarioContext ctx, String key, int rank, double blast, double total) {
        final float drop = ctx.recallFloat(key + ".drop");
        // While it bleeds, only ticks: at most every tick but the last (the last lands with the explosion).
        final double ticksOnly = (bleedTicks() / BLEED_INTERVAL - 1) * tickAt(rank);
        check(ctx.recallFloat(key + ".most") <= ticksOnly + TOLERANCE, String.format("%s: while it still bled the "
                + "zombie had lost %.4f since the hit, more than its ticks' %.4f: the explosion came early", key,
                ctx.recallFloat(key + ".most"), ticksOnly));
        final float lostSinceHit = ctx.recallFloat(key + ".after") - ctx.recallFloat(key + ".end");
        check(Math.abs(drop - (tickAt(rank) + blast)) <= TOLERANCE, String.format("%s: the bleed's last tick took %.4f, "
                + "expected its tick %s and the explosion %.4f; %s", key, drop, tickAt(rank), blast,
                ctx.recall(key + ".trail", String.class)));
        check(Math.abs(lostSinceHit - total) <= TOLERANCE, String.format("%s: the bleed took %.4f in all after the hit, "
                + "expected %.4f", key, lostSinceHit, total));
        ctx.note(String.format("%s: last tick %.4f, in all %.4f, ended %d ticks after the hit", key, drop, lostSinceHit,
                ctx.recallInt(key + ".endTick") - ctx.recallInt(key + ".tick")));
    }

    /**
     * Swords 0 with every roll ON: no bleed. Rank 1, a draw above p: no bleed, and nothing lost {@link #bleedTicks} +
     * {@link #END_SLACK} later. A draw below p: it bleeds, has not exploded while it still bleeds (read every tick), then
     * its last tick takes the tick plus the explosion: 10 ticks and Explosion_Damage in all, nothing paid. A second hit
     * {@link #RESTART_AFTER} ticks in restarts it: no explosion at the first one's end. Rank 4: its own tick and explosion. An armoured
     * zombie's explosion = what {@code CombatUtils.safeDealDamage} of Explosion_Damage takes from an identical one. A
     * zombie left with 4 health: alive on 0.01 through the ticks, killed by the explosion.
     */
    static Scenario rupture() {
        final Consumer<LivingEntity> plain = living -> {
        };
        final double armour = 10.0D;
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena", ctx -> arena(ctx, PrimarySkillType.SWORDS)));
        // (0) locked
        steps.add(ruptureHit("(0) Swords 0, rolls ON", "rup.locked", ctx -> unlock(SubSkillType.SWORDS_RUPTURE, 1) - 1,
                ctx -> Rolls.Mode.ON.draw(), plain));
        steps.add(Step.server("(0) no bleed", ctx -> check(!bleeding(target(ctx, "rup.locked")), "(0) a locked "
                + "Rupture started a bleed")));
        // (1) lost roll
        steps.add(ruptureHit("(1) rank 1, a draw above p", "rup.lost", ctx -> unlock(SubSkillType.SWORDS_RUPTURE, 1),
                ctx -> rupturePAt(1) + Rolls.BOUNDARY, plain));
        steps.add(Step.server("(1) no bleed", ctx -> check(!bleeding(target(ctx, "rup.lost")), "(1) a lost roll started "
                + "a bleed")));
        steps.add(Step.waitTicks("(1) a bleed's length", ctx -> bleedTicks() + END_SLACK));
        steps.add(Step.server("(1) nothing lost since the hit", ctx -> check(target(ctx, "rup.lost").getHealth()
                == ctx.recallFloat("rup.lost.after"), "(1) with no bleed the zombie lost " + (ctx.recallFloat(
                "rup.lost.after") - target(ctx, "rup.lost").getHealth()) + " after the hit")));
        // (2) a whole bleed at rank 1
        steps.add(ruptureHit("(2) rank 1, a draw below p", "rup.full", ctx -> unlock(SubSkillType.SWORDS_RUPTURE, 1),
                ctx -> rupturePAt(1) - Rolls.BOUNDARY, plain));
        steps.add(Step.server("(2) it bleeds", ctx -> check(bleeding(target(ctx, "rup.full")), "(2) a won roll "
                + "started no bleed")));
        steps.add(bleedEnds("(2) the bleed ends", "rup.full", "rup.full"));
        steps.add(Step.server("(2) score", ctx -> scoreBleed(ctx, "rup.full", 1, explosionAt(1),
                bleedTicks() / BLEED_INTERVAL * tickAt(1) + explosionAt(1))));
        // (3) a restart
        steps.add(ruptureHit("(3) rank 1, a draw below p", "rup.first", ctx -> unlock(SubSkillType.SWORDS_RUPTURE, 1),
                ctx -> rupturePAt(1) - Rolls.BOUNDARY, plain));
        steps.add(Step.untilServer("(3) into the bleed", ctx -> ctx.server().getTickCount()
                >= ctx.recallInt("rup.first.tick") + RESTART_AFTER, RuptureTask.MAX_RUPTURE_TICKS, Verdict.Kind.INCONCLUSIVE));
        steps.add(Actions.attack("(3) a second hit on the bleeding zombie", "rup.second", ctx -> target(ctx,
                "rup.first")));
        steps.add(Step.server("(3) after the second hit", ctx -> {
            Rolls.set(Rolls.Mode.OFF);
            ctx.remember("rup.first.after", target(ctx, "rup.first").getHealth());
            require(bleeding(target(ctx, "rup.first")), "(3) the zombie stopped bleeding at the second hit");
        }));
        steps.add(Step.untilServer("(3) past the first hit's end", ctx -> ctx.server().getTickCount()
                >= ctx.recallInt("rup.first.tick") + bleedTicks() + BEFORE_END, RuptureTask.MAX_RUPTURE_TICKS + END_SLACK,
                Verdict.Kind.FAIL));
        steps.add(Step.server("(3) restarted: still bleeding, not exploded", ctx -> {
            final float since = ctx.recallFloat("rup.first.after") - target(ctx, "rup.first").getHealth();
            check(bleeding(target(ctx, "rup.first")) && since < explosionAt(1) * 0.5D, "(3) at the first hit's end the "
                    + "restarted bleed had taken " + since + " since the second hit (bleeding: "
                    + bleeding(target(ctx, "rup.first")) + ")");
        }));
        steps.add(bleedEnds("(3) the restarted bleed ends", "rup.first", "rup.second"));
        steps.add(Step.server("(3) score", ctx -> {
            final float drop = ctx.recallFloat("rup.first.drop");
            check(Math.abs(drop - (tickAt(1) + explosionAt(1))) <= TOLERANCE, "(3) the restarted bleed's last tick "
                    + "took " + drop + ", not its tick and the explosion");
        }));
        // (4) rank 4
        steps.add(ruptureHit("(4) rank 4, a draw below p", "rup.rank4", ctx -> unlock(SubSkillType.SWORDS_RUPTURE, 4),
                ctx -> rupturePAt(4) - Rolls.BOUNDARY, plain));
        steps.add(Step.server("(4) it bleeds", ctx -> check(bleeding(target(ctx, "rup.rank4")), "(4) a won roll "
                + "started no bleed")));
        steps.add(bleedEnds("(4) the bleed ends", "rup.rank4", "rup.rank4"));
        steps.add(Step.server("(4) score", ctx -> scoreBleed(ctx, "rup.rank4", 4, explosionAt(4),
                bleedTicks() / BLEED_INTERVAL * tickAt(4) + explosionAt(4))));
        // (5) armour
        steps.add(ruptureHit("(5) an armoured zombie, rank 1, a draw below p", "rup.armour",
                ctx -> unlock(SubSkillType.SWORDS_RUPTURE, 1), ctx -> rupturePAt(1) - Rolls.BOUNDARY,
                living -> living.getAttribute(Attributes.ARMOR).setBaseValue(armour)));
        steps.add(Step.server("(5) it bleeds", ctx -> check(bleeding(target(ctx, "rup.armour")), "(5) a won roll "
                + "started no bleed")));
        steps.add(bleedEnds("(5) the bleed ends", "rup.armour", "rup.armour"));
        steps.add(Step.server("(5) its explosion = the same hit on an identical zombie", ctx -> {
            final LivingEntity twin = Mobs.spawnAt(ctx, Mobs.type("zombie"), EntitySpawnReason.NATURAL, 6.0D);
            twin.getAttribute(Attributes.MAX_HEALTH).setBaseValue(STURDY_HEALTH);
            twin.setHealth(STURDY_HEALTH);
            twin.getAttribute(Attributes.ARMOR).setBaseValue(armour);
            twin.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 60, 0, false, false));
            CombatUtils.safeDealDamage(twin, explosionAt(1), ctx.player());
            final float twinLost = STURDY_HEALTH - twin.getHealth();
            require(twinLost > 0.0F, "(5) the twin took nothing from " + explosionAt(1));
            check(twinLost < explosionAt(1) - TOLERANCE, "(5) " + armour + " armour took nothing off "
                    + explosionAt(1) + " (" + twinLost + ")");
            scoreBleed(ctx, "rup.armour", 1, twinLost, bleedTicks() / BLEED_INTERVAL * tickAt(1) + twinLost);
        }));
        // (6) the explosion kills, the ticks never do
        steps.add(ruptureHit("(6) rank 1, a draw below p", "rup.lethal", ctx -> unlock(SubSkillType.SWORDS_RUPTURE, 1),
                ctx -> rupturePAt(1) - Rolls.BOUNDARY, plain));
        steps.add(Step.server("(6) left with 4 health", ctx -> {
            check(bleeding(target(ctx, "rup.lethal")), "(6) a won roll started no bleed");
            target(ctx, "rup.lethal").setHealth(4.0F);
            ctx.remember("rup.lethal.after", 4.0F);
        }));
        steps.add(bleedEnds("(6) the bleed ends", "rup.lethal", "rup.lethal"));
        steps.add(Step.server("(6) alive on a sliver through the ticks, then killed by the explosion", ctx -> {
            final float lowest = ctx.recallFloat("rup.lethal.lowest");
            check(!ctx.recall("rup.lethal.diedBleeding", Boolean.class) && lowest > 0.0F
                    && lowest <= 0.01F + TOLERANCE, "(6) while it bled the zombie went down to " + lowest + " (died "
                    + "while bleeding: " + ctx.recall("rup.lethal.diedBleeding", Boolean.class) + "), not 0.01");
            check(target(ctx, "rup.lethal").isDeadOrDying(), "(6) the explosion left the zombie alive on "
                    + target(ctx, "rup.lethal").getHealth());
            Mobs.clear(ctx);
        }));
        return new Scenario("swords.rupture", "under the control no hit starts a bleed", TIMEOUT_TICKS, steps);
    }

    // --- Counter Attack -------------------------------------------------------------------------------------------

    /**
     * After the player's hurt frames: a fresh sturdy zombie at melee reach strikes the player (its own melee), Swords at
     * {@code level}, {@code held} in hand, rolls pinned by {@code pin}. Remembers {@code key.player} (what the player
     * lost), {@code key.zombie} (what the zombie lost) and {@code key.draws}. Swords never moves; only Unarmored may (a
     * hit with no armour on).
     */
    private static Step struck(String what, String key, ToIntFunction<ScenarioContext> level, Supplier<ItemStack> held,
            Consumer<ScenarioContext> pin) {
        return Step.sequence(what, List.of(
                Step.waitTicks(PLAYER_IFRAME_TICKS),
                Step.server(what, ctx -> {
                    final LivingEntity zombie = sturdy(ctx);
                    require(zombie instanceof Mob, "a zombie is not a Mob here");
                    final int at = level.applyAsInt(ctx);
                    ctx.setLevel(PrimarySkillType.SWORDS, at);
                    ctx.holdInMainHand(held.get());
                    ctx.player().setHealth(ctx.player().getMaxHealth());
                    final Map<PrimarySkillType, String> before = ctx.skillSnapshot();
                    final float swords = ctx.xp(PrimarySkillType.SWORDS);
                    final int draws = Rolls.forcedDraws();
                    pin.accept(ctx);
                    require(((Mob) zombie).doHurtTarget(ctx.level(), ctx.player()), key + ": the zombie's strike did "
                            + "not land");
                    ctx.remember(key + ".draws", Rolls.forcedDraws() - draws);
                    Rolls.set(Rolls.Mode.OFF);
                    ctx.remember(key + ".player", ctx.player().getMaxHealth() - ctx.player().getHealth());
                    ctx.remember(key + ".zombie", STURDY_HEALTH - zombie.getHealth());
                    check(ctx.xp(PrimarySkillType.SWORDS) == swords, key + ": the counter paid Swords XP");
                    final List<String> moved = new ArrayList<>(ctx.movedSince(before));
                    moved.removeIf(line -> line.startsWith(PrimarySkillType.UNARMORED + " "));
                    check(moved.isEmpty(), key + ": skills that must not move did: " + moved);
                    ctx.note(String.format("%s: Swords %d, the player lost %.4f, the zombie %.4f, %d draws", key, at,
                            ctx.recallFloat(key + ".player"), ctx.recallFloat(key + ".zombie"),
                            ctx.recallInt(key + ".draws")));
                })));
    }

    private static double counterP(ScenarioContext ctx) {
        return configuredChance(SubSkillType.SWORDS_COUNTER_ATTACK, unlock(SubSkillType.SWORDS_COUNTER_ATTACK, 1));
    }

    /**
     * One level below Counter Attack with rolls ON: nothing back, no draw. At its unlock with a sword: a draw below p
     * sends back 1 / DamageModifier of what the player lost, a draw above sends nothing. With an empty hand: no draw,
     * nothing back. The counter never pays Swords XP.
     */
    static Scenario counterAttack() {
        final Supplier<ItemStack> sword = () -> new ItemStack(Items.NETHERITE_SWORD);
        final ToIntFunction<ScenarioContext> below = ctx -> unlock(SubSkillType.SWORDS_COUNTER_ATTACK, 1) - 1;
        final ToIntFunction<ScenarioContext> at = ctx -> unlock(SubSkillType.SWORDS_COUNTER_ATTACK, 1);
        return new Scenario("swords.counter_attack", "under the control no strike is countered", TIMEOUT_TICKS, List.of(
                Step.server("the arena", ctx -> arena(ctx, PrimarySkillType.SWORDS)),
                struck("one level below, rolls ON", "counter.below", below, sword, ctx -> Rolls.set(Rolls.Mode.ON)),
                struck("at the unlock, a draw below p", "counter.won", at, sword,
                        ctx -> Rolls.force(counterP(ctx) - Rolls.BOUNDARY)),
                struck("at the unlock, a draw above p", "counter.lost", at, sword,
                        ctx -> Rolls.force(counterP(ctx) + Rolls.BOUNDARY)),
                struck("at the unlock, an empty hand, rolls ON", "counter.empty", at, () -> ItemStack.EMPTY,
                        ctx -> Rolls.set(Rolls.Mode.ON)),
                Step.server("score", ctx -> {
                    for (String key : List.of("counter.below", "counter.won", "counter.lost", "counter.empty")) {
                        require(ctx.recallFloat(key + ".player") > 0.0F, key + ": the strike took nothing from the "
                                + "player");
                    }
                    check(ctx.recallFloat("counter.below.zombie") == 0.0F && ctx.recallInt("counter.below.draws") == 0,
                            "one level below Counter Attack the zombie lost " + ctx.recallFloat("counter.below.zombie")
                                    + " (" + ctx.recallInt("counter.below.draws") + " draws)");
                    final double expected = ctx.recallFloat("counter.won.player") / advanced().getCounterModifier();
                    check(ctx.recallInt("counter.won.draws") == 1 && Math.abs(ctx.recallFloat("counter.won.zombie")
                            - expected) <= TOLERANCE, "a won Counter Attack took " + ctx.recallFloat(
                            "counter.won.zombie") + " from the zombie, expected " + expected + " (1/"
                            + advanced().getCounterModifier() + " of " + ctx.recallFloat("counter.won.player") + "), "
                            + ctx.recallInt("counter.won.draws") + " draws");
                    check(ctx.recallFloat("counter.lost.zombie") == 0.0F && ctx.recallInt("counter.lost.draws") == 1,
                            "a lost Counter Attack took " + ctx.recallFloat("counter.lost.zombie") + " ("
                                    + ctx.recallInt("counter.lost.draws") + " draws)");
                    check(ctx.recallFloat("counter.empty.zombie") == 0.0F && ctx.recallInt("counter.empty.draws") == 0,
                            "an empty hand countered for " + ctx.recallFloat("counter.empty.zombie") + " ("
                                    + ctx.recallInt("counter.empty.draws") + " draws)");
                    Mobs.clear(ctx);
                })));
    }

    // --- Steel Arm Style ------------------------------------------------------------------------------------------

    /**
     * The Steel Arm Style bonus at {@code rank}, restated: {@code 0.5 + rank / 2}, and {@code 1 + rank - 18} more from
     * rank 18 (legacy's formula, the shipped {@code Override} table's values; the override itself ships off).
     */
    private static double steelArmAt(int rank) {
        require(!advanced().isSteelArmDamageCustom(), "advanced.yml switches the Steel Arm Style override on");
        return 0.5D + rank / 2.0D + (rank >= 18 ? 1 + rank - 18 : 0);
    }

    /** Bare fists at Unarmed 0, at rank 1 and at the last rank: + Steel Arm Style(1), + (last). */
    static Scenario steelArmStyle() {
        final Supplier<ItemStack> fist = () -> ItemStack.EMPTY;
        final Consumer<LivingEntity> plain = living -> {
        };
        final Consumer<ScenarioContext> off = ctx -> Rolls.set(Rolls.Mode.OFF);
        final SubSkillType arm = SubSkillType.UNARMED_STEEL_ARM_STYLE;
        return new Scenario("unarmed.steel_arm_style", "under the control a punch takes the same at every level",
                TIMEOUT_TICKS, List.of(
                        Step.server("the arena", ctx -> arena(ctx, PrimarySkillType.UNARMED)),
                        swing("one level below", "arm.below", PrimarySkillType.UNARMED, ctx -> unlock(arm, 1) - 1,
                                fist, plain, off),
                        swing("rank 1", "arm.rank1", PrimarySkillType.UNARMED, ctx -> unlock(arm, 1), fist, plain, off),
                        swing("the last rank", "arm.last", PrimarySkillType.UNARMED,
                                ctx -> unlock(arm, arm.getNumRanks()), fist, plain, off),
                        Step.server("score", ctx -> {
                            scoreBonus(ctx, "arm.below", "arm.rank1", steelArmAt(1), "Steel Arm Style rank 1");
                            scoreBonus(ctx, "arm.below", "arm.last", steelArmAt(arm.getNumRanks()),
                                    "Steel Arm Style rank " + arm.getNumRanks());
                            Mobs.clear(ctx);
                        })));
    }

    // --- Arrow Deflect --------------------------------------------------------------------------------------------

    /**
     * After the player's hurt frames: Unarmed at {@code level}, {@code held} in hand, rolls pinned by {@code pin}; an
     * arrow nobody shot (a spectral one when {@code spectral}), 2.5 blocks in front of the player at chest height,
     * launched at them at 2.0 with no spread. Polled until it lands (the player hurt), is gone, or flies back
     * (deflected). Remembers {@code key.lost} and {@code key.draws}.
     */
    private static Step arrowAt(String what, String key, ToIntFunction<ScenarioContext> level, Supplier<ItemStack> held,
            boolean spectral, Consumer<ScenarioContext> pin) {
        final AbstractArrow[] arrow = new AbstractArrow[1];
        final int[] draws = new int[1];
        return Step.sequence(what, List.of(
                Step.waitTicks(PLAYER_IFRAME_TICKS),
                Step.server(what, ctx -> {
                    Mobs.clear(ctx);
                    ctx.setLevel(PrimarySkillType.UNARMED, level.applyAsInt(ctx));
                    ctx.holdInMainHand(held.get());
                    ctx.player().setHealth(ctx.player().getMaxHealth());
                    draws[0] = Rolls.forcedDraws();
                    pin.accept(ctx);
                    final Vec3 from = ctx.player().position().add(2.5D, ctx.player().getBbHeight() / 2.0D, 0.0D);
                    arrow[0] = spectral
                            ? new SpectralArrow(ctx.level(), from.x, from.y, from.z, new ItemStack(Items.SPECTRAL_ARROW),
                                    null)
                            : new Arrow(ctx.level(), from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
                    arrow[0].shoot(-1.0D, 0.0D, 0.0D, 2.0F, 0.0F);
                    require(ctx.level().addFreshEntity(arrow[0]), "the world refused the arrow");
                }),
                Step.untilServer(what + ": the arrow arrives", ctx -> ctx.player().getHealth() < ctx.player()
                        .getMaxHealth() || arrow[0].isRemoved() || arrow[0].getDeltaMovement().x > 0.0D,
                        ARROW_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE, () -> "the arrow at " + arrow[0].position()
                                + ", moving " + arrow[0].getDeltaMovement()),
                Step.waitTicks(5),
                Step.server(what + ": read", ctx -> {
                    ctx.remember(key + ".draws", Rolls.forcedDraws() - draws[0]);
                    Rolls.set(Rolls.Mode.OFF);
                    ctx.remember(key + ".lost", ctx.player().getMaxHealth() - ctx.player().getHealth());
                    if (!arrow[0].isRemoved()) {
                        arrow[0].discard();
                    }
                    ctx.note(String.format("%s: the player lost %.4f, %d draws", key, ctx.recallFloat(key + ".lost"),
                            ctx.recallInt(key + ".draws")));
                })));
    }

    private static double deflectP(ScenarioContext ctx) {
        return configuredChance(SubSkillType.UNARMED_ARROW_DEFLECT, unlock(SubSkillType.UNARMED_ARROW_DEFLECT, 1));
    }

    /**
     * Bare-handed, one level below Arrow Deflect with rolls ON: the arrow lands, no draw. At its unlock, a draw below p:
     * no damage; above: the same hit as below. A sword in hand: no draw, the hit lands. A spectral arrow: no draw, it
     * lands.
     */
    static Scenario arrowDeflect() {
        final ToIntFunction<ScenarioContext> below = ctx -> unlock(SubSkillType.UNARMED_ARROW_DEFLECT, 1) - 1;
        final ToIntFunction<ScenarioContext> at = ctx -> unlock(SubSkillType.UNARMED_ARROW_DEFLECT, 1);
        final Supplier<ItemStack> bare = () -> ItemStack.EMPTY;
        final Consumer<ScenarioContext> won = ctx -> Rolls.force(deflectP(ctx) - Rolls.BOUNDARY);
        return new Scenario("unarmed.arrow_deflect", "under the control every arrow lands", TIMEOUT_TICKS, List.of(
                Step.server("the arena", ctx -> arena(ctx, PrimarySkillType.UNARMED)),
                arrowAt("one level below, rolls ON", "deflect.below", below, bare, false,
                        ctx -> Rolls.set(Rolls.Mode.ON)),
                arrowAt("at the unlock, a draw below p", "deflect.won", at, bare, false, won),
                arrowAt("at the unlock, a draw above p", "deflect.lost", at, bare, false,
                        ctx -> Rolls.force(deflectP(ctx) + Rolls.BOUNDARY)),
                arrowAt("at the unlock, a sword in hand", "deflect.sword", at, () -> new ItemStack(Items.IRON_SWORD),
                        false, won),
                arrowAt("at the unlock, a spectral arrow", "deflect.spectral", at, bare, true, won),
                Step.server("score", ctx -> {
                    final float hit = ctx.recallFloat("deflect.below.lost");
                    require(hit > 0.0F, "one level below Arrow Deflect the arrow took nothing");
                    check(ctx.recallInt("deflect.below.draws") == 0, "one level below Arrow Deflect the arrow drew "
                            + ctx.recallInt("deflect.below.draws") + " rolls");
                    check(ctx.recallFloat("deflect.won.lost") == 0.0F && ctx.recallInt("deflect.won.draws") == 1,
                            "a won Arrow Deflect still took " + ctx.recallFloat("deflect.won.lost") + " ("
                                    + ctx.recallInt("deflect.won.draws") + " draws)");
                    check(Math.abs(ctx.recallFloat("deflect.lost.lost") - hit) <= TOLERANCE
                            && ctx.recallInt("deflect.lost.draws") == 1, "a lost Arrow Deflect took "
                            + ctx.recallFloat("deflect.lost.lost") + ", not the plain hit " + hit + " ("
                            + ctx.recallInt("deflect.lost.draws") + " draws)");
                    check(Math.abs(ctx.recallFloat("deflect.sword.lost") - hit) <= TOLERANCE
                            && ctx.recallInt("deflect.sword.draws") == 0, "a sword in hand: the arrow took "
                            + ctx.recallFloat("deflect.sword.lost") + ", not " + hit + " ("
                            + ctx.recallInt("deflect.sword.draws") + " draws)");
                    check(ctx.recallFloat("deflect.spectral.lost") > 0.0F && ctx.recallInt("deflect.spectral.draws")
                            == 0, "a spectral arrow took " + ctx.recallFloat("deflect.spectral.lost") + " ("
                            + ctx.recallInt("deflect.spectral.draws") + " draws): only a plain arrow is deflected");
                })));
    }

    // --- Block Cracker --------------------------------------------------------------------------------------------

    /** The six conversions, restated (E7a-M7): intact brick or tile block → its cracked block. */
    private static final Block[][] CRACKS = {
            {Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS},
            {Blocks.INFESTED_STONE_BRICKS, Blocks.INFESTED_CRACKED_STONE_BRICKS},
            {Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS},
            {Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES},
            {Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS},
            {Blocks.NETHER_BRICKS, Blocks.CRACKED_NETHER_BRICKS}};

    /** The block a ready right-clicks: stone, beside where the struck block stands. */
    private static BlockPos readyAt(ScenarioContext ctx) {
        return ctx.at(2, 0, 2);
    }

    /** Place {@code block} where the strikes land, strike it once bare-handed, and read what stands there. */
    private static Step crack(String what, Block block, Block expected, boolean berserk) {
        return Step.sequence(what, List.of(
                Step.server(what + ": place", ctx -> ctx.place(BlockSweeps.first(ctx), block.defaultBlockState())),
                Actions.strike(what + ": strike", BlockSweeps::first, BlockSweeps.FACE),
                Step.waitTicks(2),
                Step.server(what + ": read", ctx -> {
                    check(ctx.mmo().getAbilityMode(SuperAbilityType.BERSERK) == berserk, what + ": Berserk is "
                            + (berserk ? "off" : "on"));
                    final Block now = ctx.level().getBlockState(BlockSweeps.first(ctx)).getBlock();
                    check(now == expected, what + ": one strike left " + BlockSweeps.name(now) + ", expected "
                            + BlockSweeps.name(expected));
                })));
    }

    /** Readied fists on stone: the next strike turns Berserk on. */
    private static Step ready(String what) {
        return Abilities.readies(what, MeleeSubSkillScenarios::readyAt, BlockSweeps.FACE, ToolType.FISTS);
    }

    /**
     * One level below Block Cracker, under Berserk: stone bricks stay. At its unlock, under Berserk: every one of the six
     * cracks on one strike, and stone stays. At the unlock with Berserk off: stone bricks stay. With
     * {@code Allow_Block_Cracker} false, under Berserk: they stay.
     */
    static Scenario blockCracker() {
        final SubSkillType cracker = SubSkillType.UNARMED_BLOCK_CRACKER;
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("set up: stone to ready on, empty hands, one level below", ctx -> {
            Rolls.set(Rolls.Mode.OFF);
            ctx.place(readyAt(ctx), Blocks.STONE.defaultBlockState());
            ctx.holdInMainHand(ItemStack.EMPTY);
            require(McMMOMod.getGeneralConfig().isBlockCrackerAllowed(), "config.yml ships Block Cracker off");
            ctx.setLevel(PrimarySkillType.UNARMED, unlock(cracker, 1) - 1);
        }));
        steps.add(ready("(1) ready below the unlock"));
        steps.add(crack("(1) stone bricks below the unlock", Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, true));
        steps.add(Abilities.ends(SuperAbilityType.BERSERK));
        steps.add(Abilities.cooldownPassed(SuperAbilityType.BERSERK));
        steps.add(Abilities.settle());
        steps.add(Step.server("(2) at the unlock", ctx -> ctx.setLevel(PrimarySkillType.UNARMED, unlock(cracker, 1))));
        steps.add(ready("(2) ready at the unlock"));
        for (Block[] pair : CRACKS) {
            steps.add(crack("(2) " + BlockSweeps.name(pair[0]), pair[0], pair[1], true));
        }
        steps.add(crack("(2) stone", Blocks.STONE, Blocks.STONE, true));
        steps.add(Abilities.ends(SuperAbilityType.BERSERK));
        steps.add(crack("(3) stone bricks, Berserk off", Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, false));
        steps.add(Abilities.cooldownPassed(SuperAbilityType.BERSERK));
        steps.add(Abilities.settle());
        steps.add(Step.server("(4) Allow_Block_Cracker false", ctx -> ConfigOverrides.setGeneral(
                "Skills.Unarmed.Block_Cracker.Allow_Block_Cracker", false,
                () -> !McMMOMod.getGeneralConfig().isBlockCrackerAllowed())));
        steps.add(ready("(4) ready, switched off"));
        steps.add(crack("(4) stone bricks, switched off", Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, true));
        steps.add(Abilities.ends(SuperAbilityType.BERSERK));
        steps.add(Step.server("(4) back on", ctx -> ConfigOverrides.restoreAll()));
        steps.add(Abilities.settle());
        return new Scenario("unarmed.block_cracker", "under the control no strike turns Berserk on", TIMEOUT_TICKS,
                steps);
    }
}
