package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.levelThatHolds;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.requireUnthrottledXp;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.scaledXp;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The projectile skills' main XP path (TODO.md §87.C4): Archery for a bow's arrow, Crossbows for a crossbow's, Tridents
 * for a thrown trident, per hit, scored against legacy's {@code processCombatXP} restated in {@link Mobs} on the health
 * the creature actually lost, times the shot's own multiplier (C4-M3) restated here: the range {@code 1 + min(d, 50) x
 * Distance_Multiplier} for a plain arrow from either weapon, and for a bow's the draw's force {@code min(power x
 * ForceMultiplier, 1)} from the draw the server counted. A spectral arrow and a thrown trident are flat (legacy, the
 * owner's ruling, C4-M4). Every scenario asserts an XP payment, so none can pass under the unhooked control.
 */
final class RangedScenarios {

    private static final String SHOT = "shot";
    /** Shots per sweep, each with misses re-shot: minutes, not seconds. */
    private static final int SHOTS_TIMEOUT_TICKS = 20 * 60 * 5;
    /** Ranges from the player's centre to the creature's: point blank, mid, long, and past the 50-block cap. */
    private static final List<Integer> RANGES = List.of(3, 20, 40, 60);
    /** A bow held this long draws in full (vanilla's power reaches 1 at 20 ticks). */
    private static final int FULL_DRAW = 25;
    /**
     * Short draws, each with a force multiplier below 1 at the shipped ForceMultiplier of 2.0. 🔴 The server counts a
     * hold up to 2 ticks either way (measured: 25 held -> 23 to 26 drawn; 3 held -> 2 drawn on neo-26.1.2, and a 2-tick
     * draw is below vanilla's 0.1 power, so the bow never fired). 5 to 9 held stays between 3 drawn (fires) and 11
     * drawn (force 0.935).
     */
    private static final List<Integer> SHORT_DRAWS = List.of(5, 7, 9);
    /** Legacy's range cap, {@code ArcheryManager#distanceXpBonusMultiplier}. */
    private static final double MAX_RANGE = 50.0D;
    /** The range is measured to the struck creature's feet, which a shot leaves within this of where it stood. */
    private static final double RANGE_SLACK = 0.01D;
    private static final Set<PrimarySkillType> NOTHING = EnumSet.noneOf(PrimarySkillType.class);

    /** What multiplies a hit's base XP (C4-M3). */
    private enum Rule { FLAT, RANGE, RANGE_AND_FORCE }

    private RangedScenarios() {
    }

    static List<Scenario> all() {
        return List.of(
                archeryDistance(),
                archeryForce(),
                archerySpectral(),
                crossbowsDistance(),
                tridentsThrown(),
                creativePaysNothing(),
                notASkill(),
                ownPet(),
                hunterRangedKill());
    }

    // --- shared ---------------------------------------------------------------------------------------------------

    /** Server thread, once per scenario: hostile creatures stay, gains are not throttled, nothing can sting back. */
    private static void arena(ScenarioContext ctx) {
        requireUnthrottledXp();
        ctx.server().setDifficulty(Difficulty.NORMAL, true);
        ctx.player().addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 60, 0, false, false));
        // A chestplate, so nothing that strikes the player pays Unarmored.
        ctx.player().setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        Mobs.clearLane(ctx);
    }

    /** Server thread: a fresh natural {@code type} {@code range} blocks down the lane, immune to daylight's fire. */
    private static LivingEntity creature(ScenarioContext ctx, String type, double range) {
        Mobs.clearLane(ctx);
        final LivingEntity living = Mobs.spawnAt(ctx, Mobs.type(type), EntitySpawnReason.NATURAL, range);
        living.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 60, 0, false, false));
        return living;
    }

    private static void requirePve(PrimarySkillType skill) {
        require(McMMOMod.getSkillTools().getPVEEnabled(skill), skill + " is switched off for PVE in config.yml");
    }

    private static Supplier<ItemStack> arrows() {
        return () -> new ItemStack(Items.ARROW, 64);
    }

    private static Supplier<ItemStack> spectralArrows() {
        return () -> new ItemStack(Items.SPECTRAL_ARROW, 64);
    }

    private static Ranged.Launcher fullBow() {
        return Ranged.Launcher.bow("a bow, full draw", FULL_DRAW, arrows());
    }

    /** Legacy's range multiplier for a shot struck {@code distance} blocks from where vanilla created it. */
    private static double range(double distance) {
        return 1.0D + Math.min(Math.max(distance, 0.0D), MAX_RANGE)
                * McMMOMod.getExperienceConfig().getArcheryDistanceMultiplier();
    }

    /** Legacy's bow-force multiplier for a draw the server counted (C4-M3). */
    private static double force(int draw) {
        return Math.min(BowItem.getPowerForTime(draw) * McMMOMod.getAdvancedConfig().getForceMultiplier(), 1.0D);
    }

    /** Server thread, after a shot: the multiplier {@code rule} gives it, as {@code [low, high]}, and how it was got. */
    private static double[] multiplier(ScenarioContext ctx, Rule rule, StringBuilder why) {
        if (rule == Rule.FLAT) {
            why.append("flat");
            return new double[] {1.0D, 1.0D};
        }
        double draw = 1.0D;
        if (rule == Rule.RANGE_AND_FORCE) {
            final int ticks = ctx.recallInt(SHOT + ".draw");
            draw = force(ticks);
            why.append("draw ").append(ticks).append(" ticks -> force ").append(String.format("%.4f", draw))
                    .append(", ");
        }
        final double distance = ctx.recall(SHOT + ".from", Vec3.class).distanceTo(ctx.recall(SHOT + ".at", Vec3.class));
        why.append("range ").append(String.format("%.3f", distance)).append(" -> x")
                .append(String.format("%.4f", range(distance)));
        return new double[] {draw * range(distance - RANGE_SLACK), draw * range(distance + RANGE_SLACK)};
    }

    /** The most a shot can pay {@code skill} on {@code target}: one hit's most, at the longest range. */
    private static float mostOneShotPays(PrimarySkillType skill, LivingEntity target) {
        return Mobs.mostOneHitPays(skill, target) * (float) range(MAX_RANGE);
    }

    /**
     * One scored shot: {@code make} the creature, put {@code skill} where the shot cannot complete a level, every roll
     * OFF, shoot until it strikes, then: {@code skill} gained legacy's figure for the health it lost times
     * {@code rule}'s multiplier, and nothing else moved (Hunter may, when the shot killed). A null {@code skill} means
     * the shot must pay nothing at all.
     */
    private static Step scoredShot(String name, Function<ScenarioContext, LivingEntity> make,
            Ranged.Launcher launcher, @Nullable PrimarySkillType skill, Rule rule) {
        final LivingEntity[] target = new LivingEntity[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        return Step.sequence(name, List.of(
                Step.server("make it and level the skill", ctx -> {
                    target[0] = make.apply(ctx);
                    if (skill != null) {
                        requirePve(skill);
                        levelThatHolds(ctx, skill, mostOneShotPays(skill, target[0]));
                    }
                    Rolls.set(Rolls.Mode.OFF);
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                }),
                Ranged.shot("shoot it", SHOT, ctx -> target[0], launcher),
                Step.server("score the XP", ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    score(ctx, target[0], skill, rule, before);
                    target[0].discard();
                })));
    }

    private static void score(ScenarioContext ctx, LivingEntity target, @Nullable PrimarySkillType skill, Rule rule,
            Map<PrimarySkillType, String> before) {
        final float healthBefore = ctx.recallFloat(SHOT + ".before");
        final float healthAfter = ctx.recallFloat(SHOT + ".after");
        final Set<PrimarySkillType> alsoMay = healthAfter <= 0.0F ? EnumSet.of(PrimarySkillType.HUNTER) : NOTHING;
        final List<String> stray = new ArrayList<>();
        for (String line : ctx.movedSince(before)) {
            final PrimarySkillType which = PrimarySkillType.valueOf(line.substring(0, line.indexOf(' ')));
            if (which != skill && !alsoMay.contains(which)) {
                stray.add(line);
            }
        }
        check(stray.isEmpty(), "the shot (" + healthBefore + " -> " + healthAfter + " health) moved " + stray);
        if (skill == null) {
            return;
        }
        final StringBuilder why = new StringBuilder();
        final double[] multiplier = multiplier(ctx, rule, why);
        final float[] expected = Mobs.legacyHitXp(skill, target, EntitySpawnReason.NATURAL, healthBefore, healthAfter,
                multiplier[0], multiplier[1]);
        final float gained = ctx.xp(skill);
        ctx.note(skill + " " + gained + " (" + why + ")");
        check(gained >= expected[0] - 0.001F && gained <= expected[1] + 0.001F, skill + " gained " + gained + " XP for "
                + healthBefore + " -> " + healthAfter + " health (" + why + "); legacy's formula says "
                + (expected[0] == expected[1] ? expected[0] : expected[0] + " to " + expected[1]) + " ("
                + ctx.recallInt(SHOT + ".forwards") + " damage forwards during the strike)");
    }

    // --- Archery --------------------------------------------------------------------------------------------------

    /**
     * A full draw at a zombie 3, 20, 40 and 60 blocks off: Archery = legacy per hit x the range multiplier (x the draw's
     * force, 1 at a full draw); the 60-block shot pays the 50-block cap.
     */
    static Scenario archeryDistance() {
        return new Scenario("archery.xp.distance", "the unhooked control: a shot nobody hooks pays nothing",
                SHOTS_TIMEOUT_TICKS, List.of(
                Step.server("the arena", RangedScenarios::arena),
                Step.each("range", ctx -> RANGES, r -> r + " blocks", r -> scoredShot(r + " blocks",
                        ctx -> creature(ctx, "zombie", r), fullBow(), PrimarySkillType.ARCHERY,
                        Rule.RANGE_AND_FORCE))));
    }

    /**
     * Short draws and a full one at 3 blocks: Archery x the force of the draw the server counted. The short ones must
     * come out below a full draw's force, or the sweep measured nothing about it.
     */
    static Scenario archeryForce() {
        final List<Integer> draws = new ArrayList<>(SHORT_DRAWS);
        draws.add(FULL_DRAW);
        return new Scenario("archery.xp.force", "the unhooked control: a shot nobody hooks pays nothing",
                SHOTS_TIMEOUT_TICKS, List.of(
                Step.server("the arena", RangedScenarios::arena),
                Step.each("draw", ctx -> draws, d -> d + " ticks held", d -> Step.sequence(d + " ticks", List.of(
                        scoredShot(d + " ticks held", ctx -> creature(ctx, "zombie", 3),
                                Ranged.Launcher.bow("a bow held " + d + " ticks", d, arrows()),
                                PrimarySkillType.ARCHERY, Rule.RANGE_AND_FORCE),
                        Step.server("the draw was the one meant", ctx -> {
                            final double drawn = force(ctx.recallInt(SHOT + ".draw"));
                            require(d >= FULL_DRAW ? drawn == 1.0D : drawn < 1.0D, "a " + d + "-tick hold drew "
                                    + ctx.recallInt(SHOT + ".draw") + " ticks on the server, force " + drawn);
                        }))))));
    }

    /**
     * The owner's ruling (C4-M4, legacy): a spectral arrow is flat. A short draw at 3 blocks and a full one at 40 both
     * pay legacy's per-hit figure x 1; a plain arrow at 40 blocks pays its range, which keeps it red under the control.
     */
    static Scenario archerySpectral() {
        return new Scenario("archery.xp.spectral", "the plain arrow at 40 blocks: the same shot pays its range",
                SHOTS_TIMEOUT_TICKS, List.of(
                Step.server("the arena", RangedScenarios::arena),
                scoredShot("a spectral arrow, short draw, 3 blocks", ctx -> creature(ctx, "zombie", 3),
                        Ranged.Launcher.bow("a bow held 6 ticks, spectral", 6, spectralArrows()),
                        PrimarySkillType.ARCHERY, Rule.FLAT),
                scoredShot("a spectral arrow, full draw, 40 blocks", ctx -> creature(ctx, "zombie", 40),
                        Ranged.Launcher.bow("a bow, full draw, spectral", FULL_DRAW, spectralArrows()),
                        PrimarySkillType.ARCHERY, Rule.FLAT),
                scoredShot("a plain arrow, full draw, 40 blocks", ctx -> creature(ctx, "zombie", 40), fullBow(),
                        PrimarySkillType.ARCHERY, Rule.RANGE_AND_FORCE)));
    }

    // --- Crossbows ------------------------------------------------------------------------------------------------

    /**
     * A loaded crossbow at a zombie 3, 20, 40 and 60 blocks off: Crossbows (not Archery) = legacy per hit x the range
     * multiplier (no draw: a crossbow looses at full power); a spectral bolt at 40 blocks is flat (C4-M4).
     */
    static Scenario crossbowsDistance() {
        return new Scenario("crossbows.xp.distance", "the unhooked control: a shot nobody hooks pays nothing",
                SHOTS_TIMEOUT_TICKS, List.of(
                Step.server("the arena", RangedScenarios::arena),
                Step.each("range", ctx -> RANGES, r -> r + " blocks", r -> scoredShot(r + " blocks",
                        ctx -> creature(ctx, "zombie", r), Ranged.Launcher.crossbow("a crossbow", arrows()),
                        PrimarySkillType.CROSSBOWS, Rule.RANGE)),
                scoredShot("a spectral bolt, 40 blocks", ctx -> creature(ctx, "zombie", 40),
                        Ranged.Launcher.crossbow("a crossbow, spectral", spectralArrows()), PrimarySkillType.CROSSBOWS,
                        Rule.FLAT)));
    }

    // --- Tridents -------------------------------------------------------------------------------------------------

    /** A thrown trident at a zombie 3 and 20 blocks off: Tridents = legacy per hit, flat at both (C4-M4). */
    static Scenario tridentsThrown() {
        return new Scenario("tridents.xp.thrown", "the unhooked control: a throw nobody hooks pays nothing",
                SHOTS_TIMEOUT_TICKS, List.of(
                Step.server("the arena", RangedScenarios::arena),
                Step.each("range", ctx -> List.of(3, 20), r -> r + " blocks", r -> scoredShot(r + " blocks",
                        ctx -> creature(ctx, "zombie", r), Ranged.Launcher.trident("a trident"),
                        PrimarySkillType.TRIDENTS, Rule.FLAT))));
    }

    // --- what pays nothing ----------------------------------------------------------------------------------------

    /** A creative shot pays nothing (§87.A M3); the same player in survival is paid, which keeps it red under the control. */
    static Scenario creativePaysNothing() {
        return new Scenario("ranged.xp.creative", "the same player, switched to survival, is paid",
                SHOTS_TIMEOUT_TICKS, List.of(
                Step.server("the arena; creative", ctx -> {
                    arena(ctx);
                    ctx.player().setGameMode(GameType.CREATIVE);
                }),
                Step.untilClient("the client plays in CREATIVE", c -> c.minecraft().gameMode != null
                        && c.minecraft().gameMode.getPlayerMode() == GameType.CREATIVE, 100, Verdict.Kind.INCONCLUSIVE),
                scoredShot("a zombie, in creative", ctx -> creature(ctx, "zombie", 20), fullBow(), null, Rule.FLAT),
                Step.server("back to survival", ctx -> ctx.player().setGameMode(GameType.SURVIVAL)),
                Step.untilClient("the client plays in SURVIVAL", ScenarioContext::clientInSurvival, 100,
                        Verdict.Kind.INCONCLUSIVE),
                scoredShot("a zombie, in survival", ctx -> creature(ctx, "zombie", 20), fullBow(),
                        PrimarySkillType.ARCHERY, Rule.RANGE_AND_FORCE)));
    }

    /** A firework rocket with one star, which is what makes a crossbow's firework deal damage. */
    private static Supplier<ItemStack> fireworks() {
        return () -> {
            final ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET, 64);
            rocket.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(new FireworkExplosion(
                    FireworkExplosion.Shape.SMALL_BALL, IntList.of(0xFF0000), IntList.of(), false, false))));
            return rocket;
        };
    }

    /**
     * Damage no skill owns pays nothing (legacy dispatches only a player's arrow or trident): a firework fired from a
     * crossbow at a zombie 8 blocks off (past its 5-block blast from the player), and an arrow a dispenser fires (it
     * has no shooter). A plain bow shot then pays, which keeps it red under the control.
     */
    static Scenario notASkill() {
        final LivingEntity[] zombie = new LivingEntity[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final float[] health = new float[1];
        final int[] triggers = new int[1];
        final int[] pulse = new int[1];
        final BlockPos[] dispenser = new BlockPos[1];
        return new Scenario("ranged.xp.not_a_skill", "the plain bow shot: the same zombie, shot by the player, pays",
                SHOTS_TIMEOUT_TICKS, List.of(
                Step.server("the arena", RangedScenarios::arena),
                scoredShot("a crossbow's firework", ctx -> creature(ctx, "zombie", 8),
                        Ranged.Launcher.crossbow("a crossbow, firework", fireworks()), null, Rule.FLAT),
                Step.server("a dispenser with arrows, a zombie in front of it", ctx -> {
                    Mobs.clearLane(ctx);
                    dispenser[0] = ctx.at(2, 0, 4);
                    ctx.place(dispenser[0], Blocks.DISPENSER.defaultBlockState()
                            .setValue(DispenserBlock.FACING, Direction.EAST));
                    require(ctx.level().getBlockEntity(dispenser[0]) instanceof DispenserBlockEntity,
                            "the dispenser has no block entity");
                    ((DispenserBlockEntity) ctx.level().getBlockEntity(dispenser[0])).setItem(0,
                            new ItemStack(Items.ARROW, 64));
                    final LivingEntity living = Mobs.spawn(ctx, Mobs.type("zombie"), EntitySpawnReason.NATURAL);
                    living.snapTo(dispenser[0].getX() + 4.5D, dispenser[0].getY(), dispenser[0].getZ() + 0.5D,
                            90.0F, 0.0F);
                    living.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 60, 0, false,
                            false));
                    zombie[0] = living;
                    health[0] = living.getHealth();
                    Rolls.set(Rolls.Mode.OFF);
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                    triggers[0] = 0;
                    pulse[0] = 0;
                }),
                Step.untilServer("the dispenser's arrow strikes the zombie", ctx -> {
                    final DamageSource last = zombie[0].getLastDamageSource();
                    if (last != null && last.getDirectEntity() instanceof AbstractArrow arrow
                            && arrow.getOwner() == null && zombie[0].getHealth() < health[0]) {
                        return true;
                    }
                    // A pulse every 40 ticks: the redstone block off, then on (a dispenser fires on the rising edge).
                    final int tick = ++pulse[0];
                    if (tick % 40 == 1) {
                        require(triggers[0] < 6, "6 dispenser shots, none struck the zombie");
                        triggers[0]++;
                        ctx.level().setBlockAndUpdate(dispenser[0].above(), Blocks.AIR.defaultBlockState());
                    } else if (tick % 40 == 3) {
                        ctx.level().setBlockAndUpdate(dispenser[0].above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                    }
                    return false;
                }, 20 * 20, Verdict.Kind.INCONCLUSIVE),
                Step.server("the dispenser's arrow paid nothing", ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    check(ctx.movedSince(before).isEmpty(), "an arrow with no shooter moved "
                            + ctx.movedSince(before));
                    zombie[0].discard();
                    ctx.level().setBlockAndUpdate(dispenser[0].above(), Blocks.AIR.defaultBlockState());
                    ctx.level().setBlockAndUpdate(dispenser[0], Blocks.AIR.defaultBlockState());
                }),
                scoredShot("a plain bow shot", ctx -> creature(ctx, "zombie", 8), fullBow(), PrimarySkillType.ARCHERY,
                        Rule.RANGE_AND_FORCE)));
    }

    // --- your own pet (owner ruling, §87.C3 C3-M4) ---------------------------------------------------------------

    /** Server thread: a 100-health wolf 5 blocks off (past interaction reach, so the use key cannot sit it down). */
    private static LivingEntity sturdyWolf(ScenarioContext ctx, boolean tamed) {
        final LivingEntity living = creature(ctx, "wolf", 5);
        require(living instanceof Wolf, "a wolf is not a Wolf here");
        final Wolf wolf = (Wolf) living;
        if (tamed) {
            wolf.tame(ctx.player());
            require(wolf.isOwnedBy(ctx.player()), "the wolf did not take the player as its owner");
        }
        wolf.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100.0D);
        wolf.setHealth(100.0F);
        require(Mobs.legacyBase(wolf) > 0.0D, "experience.yml pays nothing for a wolf");
        return wolf;
    }

    /**
     * An arrow into the player's own wolf pays x Experience_Formula.Player_Tamed (0 as shipped), while it keeps its
     * damage (legacy, C3-M4); into a wild wolf, legacy's figure. Both are scored by the same restated formula.
     */
    static Scenario ownPet() {
        return new Scenario("ranged.xp.own_pet", "the wild wolf: the same shot pays", SHOTS_TIMEOUT_TICKS, List.of(
                Step.server("the arena", RangedScenarios::arena),
                scoredShot("a wild wolf", ctx -> sturdyWolf(ctx, false), fullBow(), PrimarySkillType.ARCHERY,
                        Rule.RANGE_AND_FORCE),
                scoredShot("the player's own wolf", ctx -> sturdyWolf(ctx, true), fullBow(), PrimarySkillType.ARCHERY,
                        Rule.RANGE_AND_FORCE)));
    }

    // --- Hunter ---------------------------------------------------------------------------------------------------

    /**
     * An arrow kills a natural zombie at 1 health (C4-M6: the kill is the shooter's): Hunter gains its tier's price and
     * the zombie's kill count goes up by one; Archery is paid for the 1 health.
     */
    /** The zombie's registry id, Hunter's kill-count key; read when a step runs (the registry is not built earlier). */
    private static String zombieKey() {
        return BuiltInRegistries.ENTITY_TYPE.getKey(Mobs.type("zombie")).toString();
    }

    static Scenario hunterRangedKill() {
        final int[] kills = new int[1];
        final LivingEntity[] victim = new LivingEntity[1];
        return new Scenario("hunter.xp.ranged_kill", "the unhooked control: a kill nobody hooks pays nothing",
                SHOTS_TIMEOUT_TICKS, List.of(
                Step.server("the arena; level Hunter", ctx -> {
                    arena(ctx);
                    requirePve(PrimarySkillType.HUNTER);
                    levelThatHolds(ctx, PrimarySkillType.HUNTER, scaledXp(PrimarySkillType.HUNTER,
                            McMMOMod.getExperienceConfig().getHunterXpForTier(4)) + 1.0F);
                    kills[0] = ctx.profile().getMobKills(zombieKey());
                }),
                scoredShot("kill it", ctx -> {
                    final LivingEntity living = creature(ctx, "zombie", 5);
                    require(living instanceof Mob, "a zombie is not a Mob here");
                    living.setHealth(1.0F);
                    victim[0] = living;
                    return living;
                }, fullBow(), PrimarySkillType.ARCHERY, Rule.RANGE_AND_FORCE),
                Step.server("score Hunter", ctx -> {
                    require(ctx.recallFloat(SHOT + ".after") <= 0.0F, "the arrow did not kill the zombie");
                    final float expected = Mobs.hunterKillXp(victim[0]);
                    final float gained = ctx.xp(PrimarySkillType.HUNTER);
                    check(Math.abs(gained - expected) < 0.001F, "Hunter gained " + gained + " for an arrow kill; its "
                            + "tier " + Mobs.hunterTier(victim[0]) + " pays " + expected);
                    final int after = ctx.profile().getMobKills(zombieKey());
                    check(after == kills[0] + 1, "the zombie's kill count went " + kills[0] + " -> " + after);
                })));
    }
}
