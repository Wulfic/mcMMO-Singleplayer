package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.levelThatHolds;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.requireUnthrottledXp;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.scaledXp;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SuperAbilityType;
import com.gmail.nossr50.datatypes.skills.ToolType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.mc.mixin.ThrownTridentLoyaltyAccessor;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.phys.AABB;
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
                hunterRangedKill(),
                explosiveShot(),
                superShotgun(),
                tempest());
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

    // --- Explosive Shot (TODO.md 88.E E.2) ----------------------------------------------------------------------------

    private static final SuperAbilityType EXPLOSIVE_SHOT = SuperAbilityType.EXPLOSIVE_SHOT;
    private static final float STURDY_HEALTH = 100.0F;
    /** How far down the lane the struck wolf stands. */
    private static final double BLAST_RANGE = 8.0D;
    /** Air between the struck wolf's box and each creature beside it. */
    private static final double BESIDE_GAP = 1.0D;
    /** The blocks around the struck wolf checked unchanged: past the blast's reach (2 x Power, 4 as shipped). */
    private static final int BLOCK_CHECK_RADIUS = 5;

    /**
     * The blast's arena. The player's own wolf on the lane takes the arrow: the harness knows a strike by the target's
     * last damage being the arrow, so the struck creature must never be in the blast, and a pet is spared by its own
     * rule (never the shooter's pet), separate from the hostile-only one. A cow struck there would also be blasted the
     * moment the hostile rule broke, and the harness would read that as a miss rather than name the defect. Beside it:
     * two zombies (in the blast), a cow (inside its reach, never hurt: the hostile rule), and a zombie past its reach.
     */
    private record Blast(LivingEntity struck, List<LivingEntity> zombies, LivingEntity farZombie, LivingEntity cow,
            Map<BlockPos, BlockState> blocks) {

        List<LivingEntity> spared() {
            return List.of(farZombie, cow);
        }

        List<LivingEntity> all() {
            final List<LivingEntity> all = new ArrayList<>(zombies);
            all.addAll(spared());
            return all;
        }
    }

    /** Server thread: 100 health and fire resistance (the lane already took its AI). */
    private static LivingEntity sturdy(LivingEntity living) {
        require(living.getAttribute(Attributes.MAX_HEALTH) != null, Mobs.name(living.getType()) + " has no health");
        living.getAttribute(Attributes.MAX_HEALTH).setBaseValue(STURDY_HEALTH);
        living.setHealth(STURDY_HEALTH);
        living.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 60, 0, false, false));
        return living;
    }

    /** Server thread: a natural {@code type} beside {@code struck}, {@code dx} / {@code dz} times the boxes apart. */
    private static LivingEntity beside(ScenarioContext ctx, LivingEntity struck, String type, double dx, double dz,
            double gap) {
        final LivingEntity living = sturdy(Mobs.spawnAt(ctx, Mobs.type(type), EntitySpawnReason.NATURAL, BLAST_RANGE));
        final double apart = struck.getBbWidth() / 2.0D + gap + living.getBbWidth() / 2.0D;
        living.snapTo(struck.getX() + dx * apart, struck.getY(), struck.getZ() + dz * apart, 90.0F, 0.0F);
        return living;
    }

    /** Server thread: the lane cleared and {@link Blast}'s creatures placed, the wolf tamed, the blocks recorded. */
    private static Blast blastArena(ScenarioContext ctx) {
        Mobs.clearLane(ctx);
        final LivingEntity wolfLiving = Mobs.spawnAt(ctx, Mobs.type("wolf"), EntitySpawnReason.NATURAL, BLAST_RANGE);
        require(wolfLiving instanceof Wolf, "a wolf is not a Wolf here");
        final Wolf wolf = (Wolf) wolfLiving;
        wolf.tame(ctx.player());
        require(wolf.isOwnedBy(ctx.player()), "the wolf did not take the player as its owner");
        final LivingEntity struck = sturdy(wolf); // after taming: taming sets a wolf's health.
        final List<LivingEntity> zombies = List.of(beside(ctx, struck, "zombie", 0.0D, 1.0D, BESIDE_GAP),
                beside(ctx, struck, "zombie", 0.0D, -1.0D, BESIDE_GAP));
        final double reach = 2.0D * McMMOMod.getAdvancedConfig().getExplosiveShotPower();
        final LivingEntity far = beside(ctx, struck, "zombie", 0.0D, 1.0D, reach + 2.0D);
        final LivingEntity cow = beside(ctx, struck, "cow", 1.0D, 0.0D, BESIDE_GAP);
        require(Math.abs(far.getZ() - struck.getZ()) - far.getBbWidth() / 2.0D > reach + 1.0D, "the far zombie is "
                + "inside the blast's reach of " + reach);
        final Map<BlockPos, BlockState> blocks = new HashMap<>();
        final BlockPos centre = struck.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-BLOCK_CHECK_RADIUS, -BLOCK_CHECK_RADIUS,
                -BLOCK_CHECK_RADIUS), centre.offset(BLOCK_CHECK_RADIUS, BLOCK_CHECK_RADIUS, BLOCK_CHECK_RADIUS))) {
            blocks.put(pos.immutable(), ctx.level().getBlockState(pos));
        }
        return new Blast(struck, zombies, far, cow, blocks);
    }

    private static List<Float> lost(List<LivingEntity> creatures) {
        final List<Float> lost = new ArrayList<>();
        for (LivingEntity creature : creatures) {
            lost.add(STURDY_HEALTH - creature.getHealth());
        }
        return lost;
    }

    /**
     * Server thread, after a shot: Archery gained legacy's per-hit figure for the struck wolf (x Player_Tamed, as any
     * shot into your own pet) and for each of {@code
     * blasted}, each times the shot's draw force and its own range from where the arrow was made; nothing else moved;
     * the player lost no health. A blasted creature is read where it stands now: it has no AI, and the blast pushes it
     * after the hurt that paid, so the range is measured to where it was paid from to within the push.
     */
    private static void scoreBlast(ScenarioContext ctx, String what, Blast blast, List<LivingEntity> blasted,
            Map<LivingEntity, Vec3> placed, Map<PrimarySkillType, String> before, float playerHealth) {
        final List<String> stray = new ArrayList<>();
        for (String line : ctx.movedSince(before)) {
            if (PrimarySkillType.valueOf(line.substring(0, line.indexOf(' '))) != PrimarySkillType.ARCHERY) {
                stray.add(line);
            }
        }
        check(stray.isEmpty(), what + ": the shot moved " + stray);
        final double draw = force(ctx.recallInt(SHOT + ".draw"));
        final Vec3 from = ctx.recall(SHOT + ".from", Vec3.class);
        final List<LivingEntity> paid = new ArrayList<>();
        paid.add(blast.struck());
        paid.addAll(blasted);
        float low = 0.0F;
        float high = 0.0F;
        final StringBuilder why = new StringBuilder("draw force " + String.format("%.4f", draw));
        for (LivingEntity one : paid) {
            final boolean struck = one == blast.struck();
            final Vec3 at = struck ? ctx.recall(SHOT + ".at", Vec3.class) : placed.get(one);
            final double distance = from.distanceTo(at);
            final float healthBefore = struck ? ctx.recallFloat(SHOT + ".before") : STURDY_HEALTH;
            final float healthAfter = struck ? ctx.recallFloat(SHOT + ".after") : one.getHealth();
            final float[] xp = Mobs.legacyHitXp(PrimarySkillType.ARCHERY, one, EntitySpawnReason.NATURAL,
                    healthBefore, healthAfter, draw * range(distance - RANGE_SLACK), draw * range(distance + RANGE_SLACK));
            low += xp[0];
            high += xp[1];
            why.append("; ").append(Mobs.name(one.getType())).append(' ').append(healthBefore).append(" -> ")
                    .append(healthAfter).append(" at ").append(String.format("%.2f", distance));
        }
        final float gained = ctx.xp(PrimarySkillType.ARCHERY);
        ctx.note(what + ": Archery " + gained + " (" + why + ")");
        check(gained >= low - 0.001F && gained <= high + 0.001F, what + ": Archery gained " + gained + " XP; legacy's "
                + "per-hit figure for the " + paid.size() + " creature(s) paid says " + low + " to " + high + " (" + why
                + ")");
        check(ctx.player().getHealth() == playerHealth, what + ": the player went from " + playerHealth + " to "
                + ctx.player().getHealth() + " health");
    }

    /** Server: no XP into the level, the skills, the player's health and where the creatures stand, before the shot. */
    private static Step blastSnapshot(String what, Blast[] blast, Map<LivingEntity, Vec3> placed,
            Map<PrimarySkillType, String> before, float[] health) {
        return Step.server(what + ": no XP into the level, the skills, the player's health, the creatures", ctx -> {
            ctx.setLevel(PrimarySkillType.ARCHERY, ctx.skillLevel(PrimarySkillType.ARCHERY));
            before.clear();
            before.putAll(ctx.skillSnapshot());
            health[0] = ctx.player().getHealth();
            placed.clear();
            for (LivingEntity creature : blast[0].all()) {
                placed.put(creature, creature.position());
            }
        });
    }

    /**
     * 88.E E.2, as approved (owner, session 110: the blast hurts hostile mobs only). A bow at Explosive Shot's unlock,
     * rolls OFF. (1) A plain full draw at the player's own wolf: nothing readied, nothing on, nobody else loses health,
     * Archery paid for the wolf only. (2) The same shot while sneaking: the draw readies the bow, the shot turns
     * Explosive Shot on and its arrow explodes on the wolf: both zombies beside it lose health; the far zombie and the
     * cow lose nothing; the wolf's last damage is still the arrow; no block within {@link #BLOCK_CHECK_RADIUS} changed;
     * Archery is paid for the wolf and each zombie. Not covered here, stated in TODO.md: the push, a blast that breaks
     * blocks (Breaks_Blocks ships false), an arrow landing in a block.
     */
    static Scenario explosiveShot() {
        final Blast[] blast = new Blast[1];
        final Map<LivingEntity, Vec3> placed = new HashMap<>();
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final float[] health = new float[1];
        return new Scenario("archery.explosive_shot", "the unhooked control: a shot nobody hooks pays nothing",
                SHOTS_TIMEOUT_TICKS, List.of(
                Step.server("set up: the arena, the level", ctx -> {
                    arena(ctx);
                    requirePve(PrimarySkillType.ARCHERY);
                    ctx.mmo().resetAbilityMode();
                    for (ToolType tool : ToolType.values()) {
                        ctx.mmo().setToolPreparationMode(tool, false);
                    }
                    ctx.mmo().resetCooldowns();
                    Rolls.set(Rolls.Mode.OFF);
                    blast[0] = blastArena(ctx);
                    // The wolf and both zombies pay: hold that many of the most one shot pays without a level-up.
                    Abilities.levelHolding(ctx, PrimarySkillType.ARCHERY, Abilities.unlock(EXPLOSIVE_SHOT),
                            mostOneShotPays(PrimarySkillType.ARCHERY, blast[0].struck())
                                    + 2.0F * mostOneShotPays(PrimarySkillType.ARCHERY, blast[0].zombies().get(0)));
                }),
                blastSnapshot("(1)", blast, placed, before, health),
                Ranged.shot("(1) a plain draw: shoot the wolf", SHOT, ctx -> blast[0].struck(), fullBow()),
                Step.server("(1) nothing readied, nothing on, nobody else hurt, the wolf paid", ctx -> {
                    check(!ctx.mmo().getToolPreparationMode(ToolType.BOW), "(1) a plain draw readied the bow");
                    check(!ctx.mmo().getAbilityMode(EXPLOSIVE_SHOT), "(1) a plain shot turned Explosive Shot on");
                    check(lost(blast[0].all()).stream().allMatch(l -> l == 0.0F), "(1) creatures beside the wolf lost "
                            + lost(blast[0].all()));
                    scoreBlast(ctx, "(1)", blast[0], List.of(), placed, before, health[0]);
                    blast[0] = blastArena(ctx);
                }),
                blastSnapshot("(2)", blast, placed, before, health),
                Abilities.withShift("(2) sneaking", Ranged.shot("(2) a sneaking draw: shoot the wolf", SHOT,
                        ctx -> blast[0].struck(), fullBow())),
                Abilities.letGoOfShift(),
                Step.server("(2) on; the zombies beside lost health; the rest untouched; Archery paid", ctx -> {
                    check(ctx.mmo().getAbilityMode(EXPLOSIVE_SHOT), "(2) the sneaking shot did not turn Explosive Shot "
                            + "on");
                    final DamageSource last = blast[0].struck().getLastDamageSource();
                    check(last != null && last.getDirectEntity() instanceof AbstractArrow, "(2) the wolf's last damage "
                            + "was " + (last == null ? "nothing" : last.getMsgId()) + ", not the arrow: the blast hit it");
                    final List<Float> zombies = lost(blast[0].zombies());
                    check(zombies.stream().allMatch(l -> l > 0.0F), "(2) the zombies beside the wolf lost " + zombies);
                    check(lost(blast[0].spared()).stream().allMatch(l -> l == 0.0F), "(2) the far zombie and the cow "
                            + "lost " + lost(blast[0].spared()));
                    final List<String> changed = new ArrayList<>();
                    for (Map.Entry<BlockPos, BlockState> block : blast[0].blocks().entrySet()) {
                        if (ctx.level().getBlockState(block.getKey()) != block.getValue()) {
                            changed.add(block.getKey().toShortString());
                        }
                    }
                    check(changed.isEmpty(), "(2) the blast changed " + changed.size() + " block(s): " + changed);
                    scoreBlast(ctx, "(2)", blast[0], blast[0].zombies(), placed, before, health[0]);
                    ctx.note("(2) zombies lost " + zombies);
                    Mobs.clearLane(ctx);
                }),
                Abilities.ends(EXPLOSIVE_SHOT),
                Abilities.settle()));
    }

    // --- Super Shotgun (TODO.md 88.E E.3) -----------------------------------------------------------------------------

    private static final SuperAbilityType SUPER_SHOTGUN = SuperAbilityType.SUPER_SHOTGUN;
    /** How far from the player the fan's zombies stand, each on the same arc so each extra flies the same range. */
    private static final double FAN_RANGE = 10.0D;
    /** Ticks after the struck zombie is hit for the extras, which fly the same range, to land. */
    private static final int FAN_LAND_TICKS = 20;
    /** The volley is fired level: its arrows land on the arena floor about 25 blocks out. */
    private static final float VOLLEY_PITCH = 0.0F;
    /** How far a landed arrow's bearing may sit from its planned one: vanilla's spread is under 1 degree a shot. */
    private static final double BEARING_SLACK = 2.5D;

    /**
     * Server thread: the lane cleared and five sturdy zombies on an arc {@link #FAN_RANGE} from the player, at 0 (the
     * one struck, on the lane), +-1 and +-2 steps of Super Shotgun's spread off it: where the four shipped extras fly.
     */
    private static List<LivingEntity> fanArena(ScenarioContext ctx) {
        require(McMMOMod.getAdvancedConfig().getSuperShotgunExtraBolts() == 4, "the fan is laid out for 4 extra bolts, "
                + "not " + McMMOMod.getAdvancedConfig().getSuperShotgunExtraBolts());
        Mobs.clearLane(ctx);
        final double step = McMMOMod.getAdvancedConfig().getSuperShotgunSpreadDegrees();
        final List<LivingEntity> zombies = new ArrayList<>();
        for (double bearing : new double[] {0.0D, step, -step, 2.0D * step, -2.0D * step}) {
            final LivingEntity zombie = sturdy(Mobs.spawnAt(ctx, Mobs.type("zombie"), EntitySpawnReason.NATURAL,
                    FAN_RANGE));
            final double radians = Math.toRadians(bearing);
            zombie.snapTo(ctx.player().getX() + FAN_RANGE * Math.cos(radians), zombie.getY(),
                    ctx.player().getZ() + FAN_RANGE * Math.sin(radians), 90.0F, 0.0F);
            zombies.add(zombie);
        }
        return zombies;
    }

    /**
     * Server thread, after a crossbow shot: Crossbows gained legacy's per-hit figure for each of {@code paid} (100 health
     * down to what it has now), each times its own range from where the shot was made; nothing else moved.
     */
    private static void scoreFan(ScenarioContext ctx, String what, List<LivingEntity> paid,
            Map<PrimarySkillType, String> before) {
        final List<String> stray = new ArrayList<>();
        for (String line : ctx.movedSince(before)) {
            if (PrimarySkillType.valueOf(line.substring(0, line.indexOf(' '))) != PrimarySkillType.CROSSBOWS) {
                stray.add(line);
            }
        }
        check(stray.isEmpty(), what + ": the shot moved " + stray);
        final Vec3 from = ctx.recall(SHOT + ".from", Vec3.class);
        float low = 0.0F;
        float high = 0.0F;
        final StringBuilder why = new StringBuilder();
        for (LivingEntity one : paid) {
            final double distance = from.distanceTo(one.position());
            final float[] xp = Mobs.legacyHitXp(PrimarySkillType.CROSSBOWS, one, EntitySpawnReason.NATURAL,
                    STURDY_HEALTH, one.getHealth(), range(distance - RANGE_SLACK), range(distance + RANGE_SLACK));
            low += xp[0];
            high += xp[1];
            why.append(why.isEmpty() ? "" : "; ").append(STURDY_HEALTH).append(" -> ").append(one.getHealth())
                    .append(" at ").append(String.format("%.2f", distance));
        }
        final float gained = ctx.xp(PrimarySkillType.CROSSBOWS);
        ctx.note(what + ": Crossbows " + gained + " (" + why + ")");
        check(gained >= low - 0.001F && gained <= high + 0.001F, what + ": Crossbows gained " + gained + " XP; legacy's "
                + "per-hit figure for the " + paid.size() + " zombie(s) struck says " + low + " to " + high + " (" + why
                + ")");
    }

    /** Server: no XP into the level and the skills, before a shot. */
    private static Step fanSnapshot(String what, Map<PrimarySkillType, String> before) {
        return Step.server(what + ": no XP into the level, the skills", ctx -> {
            ctx.setLevel(PrimarySkillType.CROSSBOWS, ctx.skillLevel(PrimarySkillType.CROSSBOWS));
            before.clear();
            before.putAll(ctx.skillSnapshot());
        });
    }

    /**
     * The horizontal bearing, in degrees off the lane, of a shot turned {@code angle} degrees about the up vector of a
     * player looking {@code pitch} degrees below level (vanilla's {@code CrossbowItem#shootProjectile}).
     */
    private static double bearing(double angle, double pitch) {
        final double a = Math.toRadians(angle);
        return Math.toDegrees(Math.atan2(Math.sin(a), Math.cos(a) * Math.cos(Math.toRadians(pitch))));
    }

    /**
     * 88.E E.3, as approved (owner, session 111: a loaded rocket is copied too; not exercised here, stated in TODO.md).
     * A crossbow at Super Shotgun's unlock, rolls OFF, five sturdy zombies on an arc 10 blocks out at 0 and +-1, +-2
     * steps. (1) A plain load and shot at the 0 one: nothing readied, nothing on, only it loses health, Crossbows paid for
     * it alone. (2) The same while sneaking: the load readies the crossbow, the shot turns Super Shotgun on; all five lose
     * health; Crossbows paid for each at its own range; the off hand lost one arrow. (3) Once it has ended and cooled
     * down, a Multishot crossbow fired level, sneaking: seven arrows land, at 0 and +-1, +-2, +-3 steps; exactly one
     * can be picked up; the off hand lost one arrow; the crossbow lost 3 durability (Multishot's own three).
     */
    static Scenario superShotgun() {
        final List<LivingEntity> fan = new ArrayList<>();
        final List<AbstractArrow> volley = new ArrayList<>();
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final Ranged.Launcher crossbow = Ranged.Launcher.crossbow("a crossbow", arrows());
        return new Scenario("crossbows.super_shotgun", "the unhooked control: a shot nobody hooks pays nothing",
                SHOTS_TIMEOUT_TICKS, List.of(
                Step.server("set up: the arena, the level", ctx -> {
                    arena(ctx);
                    requirePve(PrimarySkillType.CROSSBOWS);
                    ctx.mmo().resetAbilityMode();
                    for (ToolType tool : ToolType.values()) {
                        ctx.mmo().setToolPreparationMode(tool, false);
                    }
                    ctx.mmo().resetCooldowns();
                    Rolls.set(Rolls.Mode.OFF);
                    fan.clear();
                    fan.addAll(fanArena(ctx));
                    // Five zombies pay at most: hold that many of the most one shot pays without a level-up.
                    Abilities.levelHolding(ctx, PrimarySkillType.CROSSBOWS, Abilities.unlock(SUPER_SHOTGUN),
                            5.0F * mostOneShotPays(PrimarySkillType.CROSSBOWS, fan.get(0)));
                }),
                fanSnapshot("(1)", before),
                Ranged.shot("(1) a plain load: shoot the zombie on the lane", SHOT, ctx -> fan.get(0), crossbow),
                Step.waitTicks(FAN_LAND_TICKS),
                Step.server("(1) nothing readied, nothing on, only the struck zombie hurt and paid", ctx -> {
                    check(!ctx.mmo().getToolPreparationMode(ToolType.CROSSBOW), "(1) a plain load readied the "
                            + "crossbow");
                    check(!ctx.mmo().getAbilityMode(SUPER_SHOTGUN), "(1) a plain shot turned Super Shotgun on");
                    final List<Float> sides = lost(fan.subList(1, fan.size()));
                    check(sides.stream().allMatch(l -> l == 0.0F), "(1) the zombies off the lane lost " + sides);
                    scoreFan(ctx, "(1)", List.of(fan.get(0)), before);
                    fan.clear();
                    fan.addAll(fanArena(ctx));
                }),
                fanSnapshot("(2)", before),
                Abilities.withShift("(2) sneaking", Ranged.shot("(2) a sneaking load: shoot the zombie on the lane",
                        SHOT, ctx -> fan.get(0), crossbow)),
                Abilities.letGoOfShift(),
                Abilities.on(SUPER_SHOTGUN, "(2) the sneaking load and shot"),
                Step.waitTicks(FAN_LAND_TICKS),
                Step.server("(2) all five struck and paid; one arrow spent", ctx -> {
                    final List<Float> all = lost(fan);
                    check(all.stream().allMatch(l -> l > 0.0F), "(2) the fan's zombies (0, +1, -1, +2, -2 steps) lost "
                            + all);
                    scoreFan(ctx, "(2)", fan, before);
                    final int arrowsLeft = ctx.player().getOffhandItem().getCount();
                    check(arrowsLeft == 63, "(2) the off hand holds " + arrowsLeft + " arrows after one shot from 64: "
                            + "the extras must cost no ammo");
                    ctx.note("(2) zombies lost " + all);
                    Mobs.clearLane(ctx);
                }),
                Abilities.ends(SUPER_SHOTGUN),
                Abilities.cooldownPassed(SUPER_SHOTGUN),
                Abilities.withShift("(3) sneaking", Ranged.volley("(3) a Multishot crossbow, fired level", SHOT, ctx -> {
                    final ItemStack multishot = new ItemStack(Items.CROSSBOW);
                    multishot.enchant(ctx.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                            .getOrThrow(Enchantments.MULTISHOT), 1);
                    return multishot;
                }, arrows(), VOLLEY_PITCH, ctx -> {
                    check(ctx.mmo().getToolPreparationMode(ToolType.CROSSBOW), "(3) the sneaking load did not ready "
                            + "the crossbow");
                    ctx.note("(3) loaded; the crossbow is ready");
                }, volley)),
                Abilities.letGoOfShift(),
                Abilities.on(SUPER_SHOTGUN, "(3) the sneaking Multishot load and shot"),
                Step.server("(3) seven arrows in a 10-degree fan; one can be picked up; one arrow and 3 durability "
                        + "spent", ctx -> {
                    final double step = McMMOMod.getAdvancedConfig().getSuperShotgunSpreadDegrees();
                    final Vec3 from = ctx.recall(SHOT + ".from", Vec3.class);
                    final List<Double> landed = new ArrayList<>();
                    int pickable = 0;
                    for (AbstractArrow arrow : volley) {
                        landed.add(Math.toDegrees(Math.atan2(arrow.getZ() - from.z, arrow.getX() - from.x)));
                        if (arrow.pickup == AbstractArrow.Pickup.ALLOWED) {
                            pickable++;
                        }
                    }
                    landed.sort(null);
                    final List<Double> planned = new ArrayList<>();
                    for (int k = -3; k <= 3; k++) {
                        planned.add(bearing(k * step, VOLLEY_PITCH));
                    }
                    planned.sort(null);
                    final List<String> shown = new ArrayList<>();
                    for (double one : landed) {
                        shown.add(String.format("%.1f", one));
                    }
                    ctx.note("(3) arrows landed at bearings " + shown);
                    final List<String> nearby = new ArrayList<>();
                    for (AbstractArrow any : ctx.level().getEntitiesOfClass(AbstractArrow.class,
                            ctx.player().getBoundingBox().inflate(40.0D))) {
                        nearby.add(String.format("%s(%.1f,%.1f,%.1f %s %s)", Mobs.name(any.getType()), any.getX() - from.x,
                                any.getY() - from.y, any.getZ() - from.z, any.pickup,
                                any.getOwner() == ctx.player() ? "mine" : String.valueOf(any.getOwner())));
                    }
                    check(landed.size() == planned.size(), "(3) " + landed.size() + " arrows landed at " + shown
                            + "; Multishot's 3 and Super Shotgun's 4 are 7 (within 40 blocks: " + nearby + ")");
                    for (int i = 0; i < landed.size(); i++) {
                        check(Math.abs(landed.get(i) - planned.get(i)) <= BEARING_SLACK, "(3) the arrows landed at "
                                + shown + "; the fan is planned at " + planned + " (+-" + BEARING_SLACK + ")");
                    }
                    check(pickable == 1, "(3) " + pickable + " of the " + volley.size() + " arrows can be picked up; "
                            + "only the one the player loaded may be");
                    final int arrowsLeft = ctx.player().getOffhandItem().getCount();
                    check(arrowsLeft == 63, "(3) the off hand holds " + arrowsLeft + " arrows after one volley from 64");
                    final int worn = ctx.mainHand().getDamageValue();
                    check(worn == 3, "(3) the crossbow took " + worn + " durability; Multishot's three bolts cost 3 and "
                            + "the extras none");
                    // The fan lands past the lane's sides, where clearing the lane does not reach.
                    volley.forEach(AbstractArrow::discard);
                    Mobs.clearLane(ctx);
                }),
                Abilities.ends(SUPER_SHOTGUN),
                Abilities.settle()));
    }

    // --- Tempest (TODO.md 88.E E.4) ---------------------------------------------------------------------------------

    private static final SuperAbilityType TEMPEST = SuperAbilityType.TEMPEST;
    /** How far down the lane the struck zombie stands. */
    private static final double TEMPEST_RANGE = 8.0D;
    /** Ticks for a Tempest bolt to have lived its server life (20) and been removed, with a margin. */
    private static final int BOLT_GONE_TICKS = 30;
    /** A Tempest bolt's server life ({@code Tempest.BOLT_LIFE_TICKS}), restated. */
    private static final int BOLT_LIFE_TICKS = 20;
    /** How far from the struck zombie's feet the bolt may stand: it is called at them. */
    private static final double BOLT_SLACK = 0.5D;

    /** One throw's target: the zombie, the floor block under it (weathered copper), and what that block was before. */
    private record Strike(LivingEntity zombie, BlockPos floor, BlockState was) {
    }

    /**
     * Server thread: a sturdy zombie {@link #TEMPEST_RANGE} down the lane with no armour (so the trident's damage lands
     * unscaled and Tempest's bonus is exact), standing on weathered copper: what a real lightning bolt scrapes.
     */
    private static Strike tempestTarget(ScenarioContext ctx) {
        final LivingEntity zombie = sturdy(creature(ctx, "zombie", TEMPEST_RANGE));
        require(zombie.getAttribute(Attributes.ARMOR) != null, "a zombie has no armour attribute here");
        zombie.getAttribute(Attributes.ARMOR).setBaseValue(0.0D);
        require(zombie.getArmorValue() == 0, "the zombie still has " + zombie.getArmorValue() + " armour");
        final BlockPos floor = BlockPos.containing(zombie.getX(), zombie.getY() - 1.0E-6D, zombie.getZ());
        final BlockState was = ctx.level().getBlockState(floor);
        require(ctx.level().setBlockAndUpdate(floor, weatheredCopper().defaultBlockState()), "the floor under "
                + "the zombie could not be made weathered copper");
        return new Strike(zombie, floor, was);
    }

    /**
     * Weathered copper, by its registry id: the block constant became a {@code WeatheringCopperCollection} in Minecraft
     * 26.2, the id did not (scripts/mc-ids.txt, 26.1 – 26.3).
     */
    private static Block weatheredCopper() {
        final Block block = BuiltInRegistries.BLOCK.getOptional(Identifier.withDefaultNamespace("weathered_copper"))
                .orElse(null);
        require(block != null, "this Minecraft has no weathered_copper block");
        return block;
    }

    /**
     * Server thread: the lightning bolts standing where the struck zombie's feet were when the trident hit (the shot's
     * {@code .at}): the hit's knockback slides it on afterwards, and the bolt is called where it was struck.
     */
    private static List<LightningBolt> boltsAtTheStrike(ScenarioContext ctx) {
        final Vec3 at = ctx.recall(SHOT + ".at", Vec3.class);
        return ctx.level().getEntitiesOfClass(LightningBolt.class, new AABB(at, at)
                .inflate(3.0D), bolt -> bolt.position().distanceTo(at) <= BOLT_SLACK);
    }

    /** Every bolt the level accepted since the throw's snapshot at the strike ({@link #boltsAtTheStrike}'s place). */
    private static List<Lightning.Called> calledAtTheStrike(ScenarioContext ctx) {
        final Vec3 at = ctx.recall(SHOT + ".at", Vec3.class);
        return Lightning.called().stream().filter(bolt -> bolt.at().distanceTo(at) <= BOLT_SLACK).toList();
    }

    /** Server thread: the Loyalty the trident that struck carried. */
    private static byte struckLoyalty(ScenarioContext ctx) {
        final Object shot = ctx.recall(SHOT + ".projectile", Object.class);
        require(shot instanceof ThrownTrident, "the shot that struck was " + shot + ", not a thrown trident");
        return ((ThrownTrident) shot).getEntityData().get(ThrownTridentLoyaltyAccessor.mcmmo$loyalty());
    }

    /** Server: no XP into the level and the skills, and no bolt called, before a throw. */
    private static Step tempestSnapshot(String what, Map<PrimarySkillType, String> before) {
        return Step.server(what + ": no XP into the level, the skills", ctx -> {
            ctx.setLevel(PrimarySkillType.TRIDENTS, ctx.skillLevel(PrimarySkillType.TRIDENTS));
            before.clear();
            before.putAll(ctx.skillSnapshot());
            Lightning.reset();
        });
    }

    /**
     * 88.E E.4, as approved (owner, session 112: the bonus is a flat 5). A trident at Tempest's unlock, rolls OFF, a
     * sturdy armourless zombie 8 blocks down the lane on weathered copper. (1) A plain throw: nothing readied, nothing
     * on, no bolt, the trident's Loyalty 0, Tridents paid legacy's figure. (2) A fresh zombie, the same throw while
     * sneaking: the charge readies the trident, the throw turns Tempest on; a bolt stands at the zombie's feet; the
     * trident flew with Loyalty 3; the zombie lost exactly Bonus_Damage more than (1)'s; Tridents paid legacy's figure on
     * what it lost; once the bolt is gone, the copper is still weathered. Not covered here, stated in TODO.md: the
     * trident's flight home (vanilla's, from the Loyalty byte), a miss, a Riptide trident.
     */
    static Scenario tempest() {
        final Strike[] strike = new Strike[1];
        final float[] plainLoss = new float[1];
        final ServerTicks.Watch[] on = new ServerTicks.Watch[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final Ranged.Launcher trident = Ranged.Launcher.trident("a trident");
        return new Scenario("tridents.tempest", "the unhooked control: a throw nobody hooks pays nothing",
                SHOTS_TIMEOUT_TICKS, List.of(
                Step.server("set up: the arena, the level", ctx -> {
                    arena(ctx);
                    requirePve(PrimarySkillType.TRIDENTS);
                    ctx.mmo().resetAbilityMode();
                    for (ToolType tool : ToolType.values()) {
                        ctx.mmo().setToolPreparationMode(tool, false);
                    }
                    ctx.mmo().resetCooldowns();
                    Rolls.set(Rolls.Mode.OFF);
                    strike[0] = tempestTarget(ctx);
                    // Two throws pay: hold that many of the most one throw pays without a level-up.
                    Abilities.levelHolding(ctx, PrimarySkillType.TRIDENTS, Abilities.unlock(TEMPEST),
                            2.0F * mostOneShotPays(PrimarySkillType.TRIDENTS, strike[0].zombie()));
                }),
                tempestSnapshot("(1)", before),
                Ranged.shot("(1) a plain throw at the zombie", SHOT, ctx -> strike[0].zombie(), trident),
                Step.server("(1) nothing readied, nothing on, no bolt, no Loyalty; Tridents paid", ctx -> {
                    check(!ctx.mmo().getToolPreparationMode(ToolType.TRIDENTS), "(1) a plain throw readied the "
                            + "trident");
                    check(!ctx.mmo().getAbilityMode(TEMPEST), "(1) a plain throw turned Tempest on");
                    check(Lightning.called().isEmpty(), "(1) a plain throw called " + Lightning.called());
                    check(struckLoyalty(ctx) == 0, "(1) a plain trident flew with Loyalty " + struckLoyalty(ctx));
                    plainLoss[0] = ctx.recallFloat(SHOT + ".before") - ctx.recallFloat(SHOT + ".after");
                    check(plainLoss[0] > 0.0F, "(1) the zombie lost " + plainLoss[0]);
                    score(ctx, strike[0].zombie(), PrimarySkillType.TRIDENTS, Rule.FLAT, before);
                    ctx.note("(1) the zombie lost " + plainLoss[0]);
                    ctx.level().setBlockAndUpdate(strike[0].floor(), strike[0].was());
                    strike[0] = tempestTarget(ctx);
                }),
                tempestSnapshot("(2)", before),
                Step.server("(2) watch Tempest", ctx -> on[0] = ServerTicks.watch(
                        () -> ctx.mmo().getAbilityMode(TEMPEST))),
                Abilities.withShift("(2) sneaking", Ranged.shot("(2) a sneaking throw at the zombie", SHOT,
                        ctx -> strike[0].zombie(), trident)),
                Abilities.letGoOfShift(),
                // Watched, not read now: on a slow PC the ability can be over before the strike is read.
                Step.server(TEMPEST + " went on", ctx -> check(on[0].wasOn(), "(2) the sneaking throw did not turn "
                        + TEMPEST + " on")),
                Step.server("(2) a bolt at the zombie; Loyalty 3; Bonus_Damage more; Tridents paid", ctx -> {
                    final List<Lightning.Called> bolts = calledAtTheStrike(ctx);
                    check(bolts.size() == 1, "(2) " + bolts.size() + " lightning bolt(s) stood at the zombie's feet, "
                            + ctx.recall(SHOT + ".at", Vec3.class) + "; Tempest calls one; the level accepted "
                            + Lightning.called());
                    final int age = ctx.server().getTickCount() - bolts.get(0).tick();
                    check(age >= BOLT_LIFE_TICKS || !bolts.get(0).bolt().isRemoved(), "(2) the bolt was gone " + age
                            + " ticks after it was called; it stands for " + BOLT_LIFE_TICKS);
                    check(struckLoyalty(ctx) == 3, "(2) the trident flew with Loyalty " + struckLoyalty(ctx)
                            + "; Tempest sends it back with 3");
                    final float loss = ctx.recallFloat(SHOT + ".before") - ctx.recallFloat(SHOT + ".after");
                    final float bonus = McMMOMod.getAdvancedConfig().getTempestBonusDamage();
                    check(Math.abs(loss - plainLoss[0] - bonus) <= 0.01F, "(2) the zombie lost " + loss + " and (1)'s "
                            + plainLoss[0] + ": Tempest added " + (loss - plainLoss[0]) + ", not Bonus_Damage " + bonus);
                    score(ctx, strike[0].zombie(), PrimarySkillType.TRIDENTS, Rule.FLAT, before);
                    ctx.note("(2) the zombie lost " + loss + " ((1): " + plainLoss[0] + ")");
                }),
                Step.waitTicks(BOLT_GONE_TICKS),
                Step.server("(2) the bolt is gone; it changed no block", ctx -> {
                    check(boltsAtTheStrike(ctx).isEmpty(), "(2) the Tempest bolt was still standing "
                            + BOLT_GONE_TICKS + " ticks on");
                    final BlockState floor = ctx.level().getBlockState(strike[0].floor());
                    check(floor.is(weatheredCopper()), "(2) the weathered copper under the zombie is now "
                            + BuiltInRegistries.BLOCK.getKey(floor.getBlock()) + ": the bolt scraped it");
                    final List<String> fire = new ArrayList<>();
                    for (BlockPos pos : BlockPos.betweenClosed(strike[0].floor().offset(-3, 0, -3),
                            strike[0].floor().offset(3, 3, 3))) {
                        if (ctx.level().getBlockState(pos).is(Blocks.FIRE)) {
                            fire.add(pos.toShortString());
                        }
                    }
                    check(fire.isEmpty(), "(2) fire near the zombie at " + fire);
                    ctx.level().setBlockAndUpdate(strike[0].floor(), strike[0].was());
                    Mobs.clearLane(ctx);
                }),
                Abilities.ends(TEMPEST),
                Abilities.settle()));
    }
}
