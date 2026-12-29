package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.configuredChance;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/**
 * The E7b sub-skills (TODO.md §87.E7b): Maces' Crush and Cripple, Spears' Spear Mastery and Momentum, Parkour's Smash,
 * Stealth's Assassin and Unarmored's Thorny Skin. Every number is read from the loaded advanced.yml / skillranks.yml (or
 * from the code where the code hard-wires it), and every damage figure is measured against <b>the same hit one level
 * below the unlock</b>, never a restated vanilla number. Creatures are sturdy NoAI husks (no armour, nothing worn, 100
 * health, fire resistance; husks, because a sun-sensitive mob's worn gear and health move in daylight, E7a-2). Swings
 * are the client's attack packet (a spear's STAB) at a full charge; a husk striking the player is its own melee
 * ({@code Mob#doHurtTarget}). Under the unhooked control the damage seam is cut ({@code ControlDamageProbeMixin}) and
 * the {@code allowDamage} forward is unhooked, so every scenario has a half that FAILS.
 */
final class MacesSpearsPassiveScenarios {

    private static final double TOLERANCE = 1e-3D;
    private static final float STURDY_HEALTH = 100.0F;
    /** The player's hurt frames (vanilla 20 ticks) waited out before the next strike on them, with slack. */
    private static final int PLAYER_IFRAME_TICKS = 25;
    /**
     * Momentum's Speed: III (amplifier 2) for 2 seconds per rank (TODO.md §87.E7b, the wiki's Skills page). Literals,
     * never {@code SpearsManager}'s own methods: the harness runs in the same JVM as the jar under test, so an
     * expectation read from that code moves with any change to it (T2's mutation (e) passed that way).
     */
    private static final int MOMENTUM_AMPLIFIER = 2;
    private static final int MOMENTUM_TICKS_PER_RANK = 40;
    private static final int TIMEOUT_TICKS = 20 * 60 * 4;
    private static final String HIT = CombatScenarios.HIT;

    private MacesSpearsPassiveScenarios() {
    }

    static List<Scenario> all() {
        return List.of(crush(), cripple(), spearMastery(), momentum(), smash(), assassin(), thornySkin());
    }

    private static AdvancedConfig advanced() {
        return McMMOMod.getAdvancedConfig();
    }

    /** A rank's unlock, read when the round runs (the registry is built before a config loads: E5a smoke 1). */
    private static int unlock(SubSkillType subSkill, int rank) {
        return Anvils.unlockLevel(subSkill, rank);
    }

    /** Server thread: hostile creatures stay, gains unthrottled, every roll OFF, Limit Break off, no regeneration. */
    private static void arena(ScenarioContext ctx, PrimarySkillType skill) {
        CombatScenarios.arena(ctx);
        ctx.server().getGameRules().set(GameRules.NATURAL_HEALTH_REGENERATION, false, ctx.server());
        CombatScenarios.requirePve(skill);
        require(!advanced().canApplyLimitBreakPVE(), "advanced.yml applies Limit Break to mobs: its flat bonus would "
                + "land on every hit measured here");
        Rolls.set(Rolls.Mode.OFF);
    }

    /** Server thread: the arena emptied, a natural husk at melee reach, no AI, 100 health, nothing worn. */
    private static LivingEntity sturdy(ScenarioContext ctx) {
        Mobs.clear(ctx);
        final LivingEntity living = Mobs.spawn(ctx, Mobs.type("husk"), EntitySpawnReason.NATURAL);
        if (living instanceof Mob mob) {
            mob.setNoAi(true);
            mob.setPersistenceRequired();
        }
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

    // --- one swing ----------------------------------------------------------------------------------------------

    /** What one swing is: the level, the weapon, the draws, the husk, the player, sneaking, and who else may be paid. */
    private record Swing(PrimarySkillType skill, ToIntFunction<ScenarioContext> level, Supplier<ItemStack> held,
            Consumer<ScenarioContext> pin, Consumer<LivingEntity> husk, Consumer<ScenarioContext> player,
            boolean sneaking, Set<PrimarySkillType> alsoPaid) {
    }

    private static final Consumer<LivingEntity> PLAIN_HUSK = living -> {
    };
    private static final Consumer<ScenarioContext> PLAIN_PLAYER = ctx -> {
    };

    private static Swing swingOf(PrimarySkillType skill, ToIntFunction<ScenarioContext> level, Supplier<ItemStack> held,
            Consumer<ScenarioContext> pin) {
        return new Swing(skill, level, held, pin, PLAIN_HUSK, PLAIN_PLAYER, false, EnumSet.noneOf(PrimarySkillType.class));
    }

    /**
     * A fresh sturdy husk, the swing's level, weapon, husk and player set-up, its draws pinned; one swing at a full
     * charge (held sneaking when the swing says so). Then: the skill did not level and was paid, no skill moved but it
     * and {@code alsoPaid}, the swing was at a full charge. Remembers {@code key.lost}, {@code key.v} (the husk's
     * velocity in the poll that read the hit), {@code key.draws}, {@code key.target} and {@code key.tick} (the server tick
     * the hit landed).
     */
    private static Step swing(String what, String key, Swing swing) {
        final LivingEntity[] target = new LivingEntity[1];
        final int[] at = new int[1];
        final int[] draws = new int[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final float[] xp = new float[1];
        final Step attack = Actions.attack(what + ": swing", HIT, ctx -> target[0]);
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server(what + ": a husk, the level, the weapon", ctx -> {
            target[0] = sturdy(ctx);
            swing.husk().accept(target[0]);
            at[0] = swing.level().applyAsInt(ctx);
            ctx.setLevel(swing.skill(), at[0]);
            ctx.holdInMainHand(swing.held().get());
            ctx.player().removeEffect(MobEffects.SPEED);
            swing.player().accept(ctx);
            before.clear();
            before.putAll(ctx.skillSnapshot());
            xp[0] = ctx.xp(swing.skill());
            draws[0] = Rolls.forcedDraws();
            swing.pin().accept(ctx);
        }));
        steps.add(swing.sneaking() ? Abilities.withShift(what + ": sneaking", attack) : attack);
        steps.add(Step.server(what + ": scored", ctx -> {
            ctx.remember(key + ".draws", Rolls.forcedDraws() - draws[0]);
            Rolls.set(Rolls.Mode.OFF);
            final float lost = ctx.recallFloat(HIT + ".before") - ctx.recallFloat(HIT + ".after");
            ctx.remember(key + ".lost", lost);
            ctx.remember(key + ".v", ctx.recall(HIT + ".v", Vec3.class));
            ctx.remember(key + ".target", target[0]);
            ctx.remember(key + ".tick", ctx.recallInt(HIT + ".tick"));
            require(ctx.mmo().getAttackStrength() >= 0.999F, key + ": the swing was not at a full charge ("
                    + ctx.mmo().getAttackStrength() + ")");
            require(ctx.skillLevel(swing.skill()) == at[0], key + ": " + swing.skill() + " levelled on the hit");
            check(ctx.xp(swing.skill()) > xp[0], key + ": the hit paid no " + swing.skill() + " XP");
            final List<String> moved = new ArrayList<>(ctx.movedSince(before));
            moved.removeIf(line -> line.startsWith(swing.skill() + " ")
                    || swing.alsoPaid().stream().anyMatch(paid -> line.startsWith(paid + " ")));
            check(moved.isEmpty(), key + ": skills that must not move did: " + moved);
            ctx.note(String.format("%s: %s %d, the hit took %.4f, %d draws, v %s", key, swing.skill(), at[0], lost,
                    ctx.recallInt(key + ".draws"), ctx.recall(key + ".v", Vec3.class)));
        }));
        if (swing.sneaking()) {
            steps.add(Abilities.letGoOfShift());
        }
        return Step.sequence(what, steps);
    }

    private static float lost(ScenarioContext ctx, String key) {
        return ctx.recallFloat(key + ".lost");
    }

    private static int draws(ScenarioContext ctx, String key) {
        return ctx.recallInt(key + ".draws");
    }

    private static LivingEntity target(ScenarioContext ctx, String key) {
        return ctx.recall(key + ".target", LivingEntity.class);
    }

    /** Server thread: {@code key.lost} is {@code below.lost} plus {@code bonus}. */
    private static void scoreBonus(ScenarioContext ctx, String below, String key, double bonus, String name) {
        final float base = lost(ctx, below);
        final float with = lost(ctx, key);
        require(base > 0.0F, below + ": the hit one level below took nothing");
        check(Math.abs(with - (base + bonus)) <= TOLERANCE, String.format("%s: %.4f one level below, %.4f at it; "
                + "expected +%s = %.4f", name, base, with, bonus, base + bonus));
        ctx.note(String.format("%s: %.4f -> %.4f (+%s)", name, base, with, bonus));
    }

    /** Server thread: {@code key.lost} is {@code base.lost} times {@code factor}. */
    private static void scoreFactor(ScenarioContext ctx, String base, String key, double factor, String name) {
        final float plain = lost(ctx, base);
        final float with = lost(ctx, key);
        require(plain > 0.0F, base + ": the plain hit took nothing");
        check(Math.abs(with - plain * factor) <= TOLERANCE, String.format("%s: %.4f plain, %.4f here; expected x%s "
                + "= %.4f", name, plain, with, factor, plain * factor));
        ctx.note(String.format("%s: %.4f -> %.4f (x%s)", name, plain, with, factor));
    }

    private static void scoreDraws(ScenarioContext ctx, String key, int expected) {
        check(draws(ctx, key) == expected, key + ": the swing drew " + draws(ctx, key) + " rolls, not " + expected);
    }

    private static double horizontal(Vec3 v) {
        return Math.sqrt(v.x * v.x + v.z * v.z);
    }

    // --- Maces: Crush ---------------------------------------------------------------------------------------------

    /** Crush at {@code rank}: {@code 0.5 + rank} ({@code MacesManager#getCrushDamage}, no config key). */
    private static double crushAt(int rank) {
        return 0.5D + rank;
    }

    private static Supplier<ItemStack> mace() {
        return () -> new ItemStack(Items.MACE);
    }

    /** A mace one level below Crush, then at ranks 1, 2 and 4: + Crush(rank). Rolls OFF, so Cripple never fires. */
    static Scenario crush() {
        final Consumer<ScenarioContext> off = ctx -> Rolls.set(Rolls.Mode.OFF);
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena", ctx -> arena(ctx, PrimarySkillType.MACES)));
        steps.add(swing("one level below Crush", "crush.below", swingOf(PrimarySkillType.MACES,
                ctx -> unlock(SubSkillType.MACES_CRUSH, 1) - 1, mace(), off)));
        for (int rank : new int[] {1, 2, 4}) {
            steps.add(swing("Crush rank " + rank, "crush.rank" + rank, swingOf(PrimarySkillType.MACES,
                    ctx -> unlock(SubSkillType.MACES_CRUSH, rank), mace(), off)));
        }
        steps.add(Step.server("score", ctx -> {
            for (int rank : new int[] {1, 2, 4}) {
                scoreBonus(ctx, "crush.below", "crush.rank" + rank, crushAt(rank), "Crush rank " + rank);
            }
            Mobs.clear(ctx);
        }));
        return new Scenario("maces.crush", "under the control the mace hit takes the same at every level", TIMEOUT_TICKS,
                steps);
    }

    // --- Maces: Cripple -------------------------------------------------------------------------------------------

    private static double crippleP(int rank) {
        return advanced().getCrippleChanceToApplyOnHit(rank) / 100.0D;
    }

    /** {@code key}'s husk's Slowness as {@link #crippleSwing} copied it right after the hit; null: none. */
    private static MobEffectInstance slowness(ScenarioContext ctx, String key) {
        return ctx.recall(key + ".crippled", Boolean.class) ? ctx.recall(key + ".slowness", MobEffectInstance.class)
                : null;
    }

    /**
     * The swing, then a copy of the husk's Slowness ({@code key.slowness}, flag {@code key.crippled}), taken at once:
     * Cripple's Slowness lasts {@code Duration_Ticks} (30), so a read at the scenario's end finds it long gone (T1 smoke,
     * fabric 26.3).
     */
    private static Step crippleSwing(String what, String key, Swing swing) {
        return Step.sequence(what, List.of(
                swing(what, key, swing),
                Step.server(what + ": the husk's Slowness", ctx -> {
                    ctx.remember(key + ".elapsed", ctx.server().getTickCount() - ctx.recallInt(key + ".tick"));
                    final MobEffectInstance effect = target(ctx, key).getEffect(MobEffects.SLOWNESS);
                    ctx.remember(key + ".crippled", effect != null);
                    if (effect != null) {
                        ctx.remember(key + ".slowness", new MobEffectInstance(effect));
                    }
                })));
    }

    /** Server thread: {@code key}'s husk was slowed by Cripple's own effect, as copied right after the hit. */
    private static void scoreCrippled(ScenarioContext ctx, String key) {
        final int length = advanced().getCrippleDurationTicks();
        ServerTicks.requireInTime(key + ": Slowness", length, ctx.recallInt(key + ".elapsed"));
        final MobEffectInstance effect = slowness(ctx, key);
        check(effect != null, key + ": the won draw left the husk unslowed");
        check(effect.getAmplifier() == advanced().getCrippleSlownessLevel(), key + ": Slowness amplifier "
                + effect.getAmplifier() + ", advanced.yml's Slowness_Level is " + advanced().getCrippleSlownessLevel());
        ServerTicks.checkLeft(key + ": Slowness", effect.getDuration(), length, ctx.recallInt(key + ".elapsed"));
        ctx.note(String.format("%s: Slowness %d for %d ticks", key, effect.getAmplifier(), effect.getDuration()));
    }

    /**
     * Maces one level below Cripple, rolls ON: no Slowness, no draw. At rank 1: a draw below p slows the husk with
     * advanced.yml's amplifier and length (1 draw); above p: nothing (1 draw). A husk already slowed: no draw, its own
     * Slowness kept. A husk the hit kills: no draw. Rank 4: its own chance.
     */
    static Scenario cripple() {
        final ToIntFunction<ScenarioContext> at = ctx -> unlock(SubSkillType.MACES_CRIPPLE, 1);
        final Consumer<LivingEntity> slowed = living -> living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,
                20 * 60, 0));
        final Consumer<LivingEntity> weak = living -> living.setHealth(1.0F);
        final Consumer<ScenarioContext> won = ctx -> Rolls.force(crippleP(1) - Rolls.BOUNDARY);
        final Set<PrimarySkillType> hunter = EnumSet.of(PrimarySkillType.HUNTER);
        final Set<PrimarySkillType> none = EnumSet.noneOf(PrimarySkillType.class);
        return new Scenario("maces.cripple", "under the control no mace hit slows the husk", TIMEOUT_TICKS, List.of(
                Step.server("the arena", ctx -> arena(ctx, PrimarySkillType.MACES)),
                crippleSwing("one level below, rolls ON", "cripple.below", swingOf(PrimarySkillType.MACES,
                        ctx -> unlock(SubSkillType.MACES_CRIPPLE, 1) - 1, mace(), ctx -> Rolls.set(Rolls.Mode.ON))),
                crippleSwing("rank 1, a draw below p", "cripple.won", swingOf(PrimarySkillType.MACES, at, mace(), won)),
                crippleSwing("rank 1, a draw above p", "cripple.lost", swingOf(PrimarySkillType.MACES, at, mace(),
                        ctx -> Rolls.force(crippleP(1) + Rolls.BOUNDARY))),
                crippleSwing("rank 1, a husk already slowed, draws won", "cripple.slowed",
                        new Swing(PrimarySkillType.MACES, at, mace(), won, slowed, PLAIN_PLAYER, false, none)),
                crippleSwing("rank 1, a hit that kills, draws won", "cripple.lethal",
                        new Swing(PrimarySkillType.MACES, at, mace(), won, weak, PLAIN_PLAYER, false, hunter)),
                crippleSwing("rank 4, a draw below its p", "cripple.rank4", swingOf(PrimarySkillType.MACES,
                        ctx -> unlock(SubSkillType.MACES_CRIPPLE, 4), mace(),
                        ctx -> Rolls.force(crippleP(4) - Rolls.BOUNDARY))),
                Step.server("score", ctx -> {
                    check(slowness(ctx, "cripple.below") == null, "one level below Cripple the husk was slowed");
                    scoreDraws(ctx, "cripple.below", 0);
                    scoreCrippled(ctx, "cripple.won");
                    scoreDraws(ctx, "cripple.won", 1);
                    check(slowness(ctx, "cripple.lost") == null, "a lost Cripple draw slowed the husk");
                    scoreDraws(ctx, "cripple.lost", 1);
                    final MobEffectInstance kept = slowness(ctx, "cripple.slowed");
                    check(kept != null && kept.getAmplifier() == 0, "an already slowed husk's Slowness was replaced: "
                            + kept);
                    scoreDraws(ctx, "cripple.slowed", 0);
                    check(!target(ctx, "cripple.lethal").isAlive(), "the mace hit on a 1-health husk did not kill it");
                    scoreDraws(ctx, "cripple.lethal", 0);
                    scoreCrippled(ctx, "cripple.rank4");
                    scoreDraws(ctx, "cripple.rank4", 1);
                    Mobs.clear(ctx);
                })));
    }

    // --- Spears: Spear Mastery ------------------------------------------------------------------------------------

    private static Supplier<ItemStack> spear() {
        return () -> new ItemStack(Items.IRON_SPEAR);
    }

    /** A spear one level below Spear Mastery, then at ranks 1 and 8: + rank × Rank_Damage_Multiplier. Rolls OFF. */
    static Scenario spearMastery() {
        final Consumer<ScenarioContext> off = ctx -> Rolls.set(Rolls.Mode.OFF);
        return new Scenario("spears.spear_mastery", "under the control the spear hit takes the same at every level",
                TIMEOUT_TICKS, List.of(
                        Step.server("the arena", ctx -> arena(ctx, PrimarySkillType.SPEARS)),
                        swing("one level below Spear Mastery", "mastery.below", swingOf(PrimarySkillType.SPEARS,
                                ctx -> unlock(SubSkillType.SPEARS_SPEAR_MASTERY, 1) - 1, spear(), off)),
                        swing("Spear Mastery rank 1", "mastery.rank1", swingOf(PrimarySkillType.SPEARS,
                                ctx -> unlock(SubSkillType.SPEARS_SPEAR_MASTERY, 1), spear(), off)),
                        swing("Spear Mastery rank 8", "mastery.rank8", swingOf(PrimarySkillType.SPEARS,
                                ctx -> unlock(SubSkillType.SPEARS_SPEAR_MASTERY, 8), spear(), off)),
                        Step.server("score", ctx -> {
                            final double perRank = advanced().getSpearMasteryRankDamageMultiplier();
                            scoreBonus(ctx, "mastery.below", "mastery.rank1", perRank, "Spear Mastery rank 1");
                            scoreBonus(ctx, "mastery.below", "mastery.rank8", 8 * perRank, "Spear Mastery rank 8");
                            Mobs.clear(ctx);
                        })));
    }

    // --- Spears: Momentum -----------------------------------------------------------------------------------------

    private static double momentumP(int rank) {
        return advanced().getMomentumChanceToApplyOnHit(rank) / 100.0D;
    }

    /** Server thread: the player has Momentum's Speed for {@code rank}'s length, read right after the hit. */
    private static void scoreSped(ScenarioContext ctx, String key, int rank) {
        final int length = MOMENTUM_TICKS_PER_RANK * rank;
        ServerTicks.requireInTime(key + ": Speed", length, ctx.recallInt(key + ".elapsed"));
        check(ctx.recall(key + ".sped", Boolean.class), key + ": the won draw gave the player no Speed");
        final MobEffectInstance speed = ctx.recall(key + ".speed", MobEffectInstance.class);
        check(speed.getAmplifier() == MOMENTUM_AMPLIFIER, key + ": Speed amplifier "
                + speed.getAmplifier() + ", not " + MOMENTUM_AMPLIFIER);
        ServerTicks.checkLeft(key + ": rank " + rank + "'s Speed", speed.getDuration(), length,
                ctx.recallInt(key + ".elapsed"));
        ctx.note(String.format("%s: Speed %d for %d ticks", key, speed.getAmplifier(), speed.getDuration()));
    }

    /** The swing, then whether the player has Speed ({@code key.sped}) and, if so, a copy of it ({@code key.speed}). */
    private static Step momentumSwing(String what, String key, ToIntFunction<ScenarioContext> level,
            Consumer<ScenarioContext> pin) {
        return Step.sequence(what, List.of(
                swing(what, key, swingOf(PrimarySkillType.SPEARS, level, spear(), pin)),
                Step.server(what + ": the player's Speed", ctx -> {
                    ctx.remember(key + ".elapsed", ctx.server().getTickCount() - ctx.recallInt(key + ".tick"));
                    final MobEffectInstance speed = ctx.player().getEffect(MobEffects.SPEED);
                    ctx.remember(key + ".sped", speed != null);
                    if (speed != null) {
                        ctx.remember(key + ".speed", new MobEffectInstance(speed));
                    }
                    ctx.player().removeEffect(MobEffects.SPEED);
                })));
    }

    /**
     * Spears 0, rolls ON: no Speed, no draw. Momentum rank 1: a draw below p gives the player Speed (amplifier
     * {@code getMomentumStrength}) for rank 1's length, 1 draw; above p: none, 1 draw. Rank 10: rank 10's length.
     */
    static Scenario momentum() {
        final ToIntFunction<ScenarioContext> rank1 = ctx -> unlock(SubSkillType.SPEARS_MOMENTUM, 1);
        return new Scenario("spears.momentum", "under the control no spear hit gives the player Speed", TIMEOUT_TICKS,
                List.of(
                        Step.server("the arena", ctx -> arena(ctx, PrimarySkillType.SPEARS)),
                        momentumSwing("one level below, rolls ON", "momentum.below", ctx -> unlock(
                                SubSkillType.SPEARS_MOMENTUM, 1) - 1, ctx -> Rolls.set(Rolls.Mode.ON)),
                        momentumSwing("rank 1, a draw below p", "momentum.won", rank1,
                                ctx -> Rolls.force(momentumP(1) - Rolls.BOUNDARY)),
                        momentumSwing("rank 1, a draw above p", "momentum.lost", rank1,
                                ctx -> Rolls.force(momentumP(1) + Rolls.BOUNDARY)),
                        momentumSwing("rank 10, a draw below its p", "momentum.rank10",
                                ctx -> unlock(SubSkillType.SPEARS_MOMENTUM, 10),
                                ctx -> Rolls.force(momentumP(10) - Rolls.BOUNDARY)),
                        Step.server("score", ctx -> {
                            check(!ctx.recall("momentum.below.sped", Boolean.class),
                                    "one level below Momentum the player got Speed");
                            scoreDraws(ctx, "momentum.below", 0);
                            scoreSped(ctx, "momentum.won", 1);
                            scoreDraws(ctx, "momentum.won", 1);
                            check(!ctx.recall("momentum.lost.sped", Boolean.class),
                                    "a lost Momentum draw gave the player Speed");
                            scoreDraws(ctx, "momentum.lost", 1);
                            scoreSped(ctx, "momentum.rank10", 10);
                            Mobs.clear(ctx);
                        })));
    }

    // --- Parkour: Smash -------------------------------------------------------------------------------------------

    private static final Consumer<ScenarioContext> SPRINTING = ctx -> ctx.player().setSprinting(true);

    private static Supplier<ItemStack> sword() {
        return () -> new ItemStack(Items.NETHERITE_SWORD);
    }

    /** Swords 0 with a netherite sword (no Swords bonus), Parkour at {@code level}, the player sprinting or not. */
    private static Step smashSwing(String what, String key, ToIntFunction<ScenarioContext> level, boolean sprinting,
            Consumer<ScenarioContext> pin) {
        final Set<PrimarySkillType> swords = EnumSet.of(PrimarySkillType.SWORDS);
        return Step.sequence(what, List.of(
                Step.server(what + ": Parkour", ctx -> ctx.setLevel(PrimarySkillType.PARKOUR, level.applyAsInt(ctx))),
                swing(what, key, new Swing(PrimarySkillType.SWORDS, ctx -> 0, sword(), pin, PLAIN_HUSK,
                        sprinting ? SPRINTING : ctx -> ctx.player().setSprinting(false), false, swords))));
    }

    private static double smashP() {
        return configuredChance(SubSkillType.PARKOUR_SMASH, unlock(SubSkillType.PARKOUR_SMASH, 1));
    }

    /**
     * A sprinting sword hit one level below Smash, rolls ON: no bonus, no draw. At the unlock, sprinting: a draw above p
     * takes the plain hit (1 draw); below p takes BonusDamage more and throws the husk farther (1 draw). Not sprinting,
     * draws won: the plain hit, no draw.
     */
    static Scenario smash() {
        final ToIntFunction<ScenarioContext> at = ctx -> unlock(SubSkillType.PARKOUR_SMASH, 1);
        return new Scenario("parkour.smash", "under the control a sprinting hit takes the same, won roll or not",
                TIMEOUT_TICKS, List.of(
                        Step.server("the arena", ctx -> arena(ctx, PrimarySkillType.SWORDS)),
                        smashSwing("one level below, sprinting, rolls ON", "smash.below",
                                ctx -> unlock(SubSkillType.PARKOUR_SMASH, 1) - 1, true,
                                ctx -> Rolls.set(Rolls.Mode.ON)),
                        smashSwing("at the unlock, sprinting, a draw above p", "smash.lost", at, true,
                                ctx -> Rolls.force(smashP() + Rolls.BOUNDARY)),
                        smashSwing("at the unlock, sprinting, a draw below p", "smash.won", at, true,
                                ctx -> Rolls.force(smashP() - Rolls.BOUNDARY)),
                        smashSwing("at the unlock, walking, draws won", "smash.walking", at, false,
                                ctx -> Rolls.force(smashP() - Rolls.BOUNDARY)),
                        Step.server("score", ctx -> {
                            scoreDraws(ctx, "smash.below", 0);
                            scoreBonus(ctx, "smash.below", "smash.lost", 0.0D, "a lost Smash");
                            scoreDraws(ctx, "smash.lost", 1);
                            scoreBonus(ctx, "smash.lost", "smash.won", advanced().getSmashBonusDamage(), "a won Smash");
                            scoreDraws(ctx, "smash.won", 1);
                            final double gain = horizontal(ctx.recall("smash.won.v", Vec3.class))
                                    - horizontal(ctx.recall("smash.lost.v", Vec3.class));
                            check(gain > 0.05D, String.format("a won Smash threw the husk no farther: horizontal "
                                    + "speed %.4f won vs %.4f lost", horizontal(ctx.recall("smash.won.v", Vec3.class)),
                                    horizontal(ctx.recall("smash.lost.v", Vec3.class))));
                            ctx.note(String.format("Smash's knockback: +%.4f horizontal over the lost roll (Knockback"
                                    + "Strength %s)", gain, advanced().getSmashKnockbackStrength()));
                            scoreBonus(ctx, "smash.lost", "smash.walking", 0.0D, "a walking hit");
                            scoreDraws(ctx, "smash.walking", 0);
                            Mobs.clear(ctx);
                        })));
    }

    // --- Stealth: Assassin ----------------------------------------------------------------------------------------

    /** advanced.yml's backstab factor at Stealth {@code level}: {@code 1 + MaxDamageBonus × level / MaxBonusLevel}. */
    private static double assassinAt(int level) {
        final int max = advanced().getAssassinMaxBonusLevel();
        return 1.0D + Math.max(0.0D, advanced().getAssassinMaxDamageBonus()) * Math.min(1.0D, (double) level / max);
    }

    /** Swords 0 with a netherite sword, Stealth at {@code level}; sneaking or upright; {@code player} runs last. */
    private static Step backstab(String what, String key, ToIntFunction<ScenarioContext> level, boolean sneaking,
            Consumer<ScenarioContext> player) {
        final Set<PrimarySkillType> paid = EnumSet.of(PrimarySkillType.SWORDS, PrimarySkillType.STEALTH);
        return Step.sequence(what, List.of(
                Step.server(what + ": Stealth", ctx -> ctx.setLevel(PrimarySkillType.STEALTH, level.applyAsInt(ctx))),
                swing(what, key, new Swing(PrimarySkillType.SWORDS, ctx -> 0, sword(),
                        ctx -> Rolls.set(Rolls.Mode.OFF), PLAIN_HUSK, player, sneaking, paid))));
    }

    /**
     * The player has not been hurt for longer than the window: sneaking one level below Assassin takes the plain hit;
     * at the unlock and at MaxBonusLevel, advanced.yml's factor times it; upright at MaxBonusLevel, the plain hit; and
     * sneaking at MaxBonusLevel right after taking damage, the plain hit.
     */
    static Scenario assassin() {
        final ToIntFunction<ScenarioContext> top = ctx -> advanced().getAssassinMaxBonusLevel();
        final Consumer<ScenarioContext> hurt = ctx -> ctx.player().hurtServer(ctx.level(),
                ctx.level().damageSources().generic(), 1.0F);
        return new Scenario("stealth.assassin", "under the control a sneaking hit takes the same as an upright one",
                TIMEOUT_TICKS, List.of(
                        Step.server("the arena", ctx -> arena(ctx, PrimarySkillType.STEALTH)),
                        Step.waitTicks(PLAYER_IFRAME_TICKS),
                        Step.server("past the window", ctx -> require(advanced().getAssassinNoDamageWindowTicks()
                                < 20 * 10, "NoDamageWindowTicks is longer than this scenario waits")),
                        Step.waitTicks(20 * 10),
                        backstab("sneaking, one level below Assassin", "assassin.below",
                                ctx -> unlock(SubSkillType.STEALTH_ASSASSIN, 1) - 1, true, PLAIN_PLAYER),
                        backstab("sneaking, at the unlock", "assassin.unlock",
                                ctx -> unlock(SubSkillType.STEALTH_ASSASSIN, 1), true, PLAIN_PLAYER),
                        backstab("sneaking, at MaxBonusLevel", "assassin.top", top, true, PLAIN_PLAYER),
                        backstab("upright, at MaxBonusLevel", "assassin.upright", top, false, PLAIN_PLAYER),
                        backstab("sneaking at MaxBonusLevel, just hurt", "assassin.hurt", top, true, hurt),
                        Step.server("score", ctx -> {
                            scoreFactor(ctx, "assassin.below", "assassin.unlock",
                                    assassinAt(unlock(SubSkillType.STEALTH_ASSASSIN, 1)), "Assassin at its unlock");
                            scoreFactor(ctx, "assassin.below", "assassin.top",
                                    assassinAt(advanced().getAssassinMaxBonusLevel()), "Assassin at MaxBonusLevel");
                            scoreFactor(ctx, "assassin.below", "assassin.upright", 1.0D, "an upright hit");
                            scoreFactor(ctx, "assassin.below", "assassin.hurt", 1.0D, "a backstab right after a hit");
                            Mobs.clear(ctx);
                        })));
    }

    // --- Unarmored: Thorny Skin -----------------------------------------------------------------------------------

    /** advanced.yml's sting at Unarmored {@code level}: {@code MaxReflectDamage × level / MaxBonusLevel}. */
    private static double thornsAt(int level) {
        final int max = advanced().getThornySkinMaxBonusLevel();
        return Math.max(0.0D, advanced().getThornySkinMaxReflectDamage()) * Math.min(1.0D, (double) level / max);
    }

    /**
     * A sturdy husk strikes the player (Unarmored at {@code level}, an empty hand, {@code dress} on the player);
     * remembers {@code key.husk} (what the husk lost) and {@code key.player}.
     */
    private static Step struck(String what, String key, ToIntFunction<ScenarioContext> level,
            Consumer<ScenarioContext> dress) {
        return Step.sequence(what, List.of(
                Step.waitTicks(PLAYER_IFRAME_TICKS),
                Step.server(what, ctx -> {
                    final LivingEntity husk = sturdy(ctx);
                    require(husk instanceof Mob, "a husk is not a Mob here");
                    final int at = level.applyAsInt(ctx);
                    ctx.setLevel(PrimarySkillType.UNARMORED, at);
                    ctx.holdInMainHand(ItemStack.EMPTY);
                    for (EquipmentSlot slot : EquipmentSlot.VALUES) {
                        if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                            ctx.player().setItemSlot(slot, ItemStack.EMPTY);
                        }
                    }
                    dress.accept(ctx);
                    ctx.player().setHealth(ctx.player().getMaxHealth());
                    final Map<PrimarySkillType, String> before = ctx.skillSnapshot();
                    require(((Mob) husk).doHurtTarget(ctx.level(), ctx.player()), key + ": the husk's strike did not "
                            + "land");
                    ctx.remember(key + ".player", ctx.player().getMaxHealth() - ctx.player().getHealth());
                    ctx.remember(key + ".husk", STURDY_HEALTH - husk.getHealth());
                    final List<String> moved = new ArrayList<>(ctx.movedSince(before));
                    moved.removeIf(line -> line.startsWith(PrimarySkillType.UNARMORED + " "));
                    check(moved.isEmpty(), key + ": skills that must not move did: " + moved);
                    ctx.note(String.format("%s: Unarmored %d, the player lost %.4f, the husk %.4f", key, at,
                            ctx.recallFloat(key + ".player"), ctx.recallFloat(key + ".husk")));
                    for (EquipmentSlot slot : EquipmentSlot.VALUES) {
                        if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                            ctx.player().setItemSlot(slot, ItemStack.EMPTY);
                        }
                    }
                })));
    }

    /**
     * Bare, one level below Thorny Skin: the husk loses nothing. At the unlock: it loses advanced.yml's sting at that
     * level; at MaxBonusLevel, MaxReflectDamage. Wearing a leather helmet at MaxBonusLevel: nothing.
     */
    static Scenario thornySkin() {
        final Consumer<ScenarioContext> bare = ctx -> {
        };
        final ToIntFunction<ScenarioContext> top = ctx -> advanced().getThornySkinMaxBonusLevel();
        return new Scenario("unarmored.thorny_skin", "under the control no husk is stung", TIMEOUT_TICKS, List.of(
                Step.server("the arena", ctx -> arena(ctx, PrimarySkillType.UNARMORED)),
                struck("bare, one level below", "thorns.below", ctx -> unlock(SubSkillType.UNARMORED_THORNY_SKIN, 1) - 1,
                        bare),
                struck("bare, at the unlock", "thorns.unlock", ctx -> unlock(SubSkillType.UNARMORED_THORNY_SKIN, 1),
                        bare),
                struck("bare, at MaxBonusLevel", "thorns.top", top, bare),
                struck("a leather helmet, at MaxBonusLevel", "thorns.helmet", top,
                        ctx -> ctx.player().setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET))),
                Step.server("score", ctx -> {
                    for (String key : List.of("thorns.below", "thorns.unlock", "thorns.top", "thorns.helmet")) {
                        require(ctx.recallFloat(key + ".player") > 0.0F, key + ": the strike took nothing from the "
                                + "player");
                    }
                    check(ctx.recallFloat("thorns.below.husk") == 0.0F, "one level below Thorny Skin the husk lost "
                            + ctx.recallFloat("thorns.below.husk"));
                    final double atUnlock = thornsAt(unlock(SubSkillType.UNARMORED_THORNY_SKIN, 1));
                    check(Math.abs(ctx.recallFloat("thorns.unlock.husk") - atUnlock) <= TOLERANCE, String.format(
                            "at Thorny Skin's unlock the husk lost %.4f, expected %.4f",
                            ctx.recallFloat("thorns.unlock.husk"), atUnlock));
                    final double atTop = thornsAt(advanced().getThornySkinMaxBonusLevel());
                    check(Math.abs(ctx.recallFloat("thorns.top.husk") - atTop) <= TOLERANCE, String.format(
                            "at MaxBonusLevel the husk lost %.4f, expected %.4f", ctx.recallFloat("thorns.top.husk"),
                            atTop));
                    check(ctx.recallFloat("thorns.helmet.husk") == 0.0F, "a player in a leather helmet stung the husk "
                            + "for " + ctx.recallFloat("thorns.helmet.husk"));
                    Mobs.clear(ctx);
                })));
    }
}
