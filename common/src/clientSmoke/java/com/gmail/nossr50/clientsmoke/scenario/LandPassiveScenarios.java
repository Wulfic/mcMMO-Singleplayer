package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.configuredChance;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.levelThatHolds;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.requireUnthrottledXp;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.scaledXp;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.clientsmoke.scenario.Travel.Key;
import com.gmail.nossr50.clientsmoke.scenario.mixin.MovementManagerProbeAccessor;
import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.skills.movement.Medium;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * Parkour's, Stealth's and Unarmored's land passives (TODO.md §87.E5b): Fleet Footed (land), Snow Walker, Roll and
 * Graceful Roll, Dodge, Padfoot and Iron Skin. Every factor is restated from the loaded advanced.yml (the ramp
 * {@code MaxBonus × min(L / MaxBonusLevel, 1)}), skillranks.yml (nothing below the unlock) and experience.yml; nothing
 * is asked of mcMMO's managers. The world effect is the client's own movement (speeds, sinking), the health a hit or a
 * fall took, or the attribute on both sides.
 *
 * <p>Under the unhooked control every attribute write ({@code ControlAttributeProbeMixin}), the damage seam
 * ({@code ControlDamageProbeMixin}: Roll, Dodge) and Snow Walker's published set ({@code ControlSnowWalkerProbeMixin})
 * are cut: every scenario has a half that must FAIL there.
 */
final class LandPassiveScenarios {

    /** Ground speed settles as 0.546^n (vanilla's ground friction): after this many ticks it is within 1e-8. */
    private static final int WARM_TICKS = 30;
    private static final int SCORED_TICKS = 30;
    /**
     * A steady speed ratio is the attribute ratio (vanilla's ground movement is linear in it): smoke 2 measured every
     * ratio within 5e-6 of it (x1.10000, x1.20000, x0.30000, x0.65000, x1.00000).
     */
    private static final double SPEED_TOLERANCE = 1e-4D;
    /** The same-attribute, same-key check: two rounds that must move alike. */
    private static final double SAME_TOLERANCE = 1e-4D;
    private static final double ATTRIBUTE_TOLERANCE = 1e-9D;
    private static final double HEALTH_TOLERANCE = 1e-4D;
    /** The powder-snow strip, along the runway's floor. */
    private static final int SNOW_FROM = 5;
    private static final int SNOW_TO = 13;
    private static final int SNOW_WALK_TICKS = 120;
    /** 20 blocks down: 17 damage (vanilla's 3 safe blocks off the top), survivable from full health. */
    private static final int FALL_HEIGHT = 20;
    private static final double FALL_DAMAGE = FALL_HEIGHT - 3;
    private static final int LANDING_TIMEOUT_TICKS = 100;
    /** Dodge pays one mob six times under ExploitFix.Movement (E5-M5, the port's intended cap). */
    private static final int DODGE_AWARDS_PER_MOB = 6;
    /** Vanilla's sneaking_speed default and its clamp. */
    private static final double SNEAK_BASE = 0.3D;
    private static final double SNEAK_CEILING = 1.0D;
    /** mcMMO's frozen modifier ids (SkillAttributeIdsAreFrozenTest), spelled out so the harness reads vanilla's map. */
    private static final Identifier FLEET_FOOTED_ID = Identifier.fromNamespaceAndPath("mcmmo", "agility_fleet_footed");
    private static final Identifier PADFOOT_ID = Identifier.fromNamespaceAndPath("mcmmo", "stealth_padfoot");
    private static final Identifier IRON_SKIN_ID = Identifier.fromNamespaceAndPath("mcmmo", "unarmored_iron_skin");
    private static final int TIMEOUT_TICKS = 20 * 60 * 4;

    private LandPassiveScenarios() {
    }

    static List<Scenario> all() {
        return List.of(fleetFooted(), snowWalker(), roll(), dodge(), padfoot(), ironSkin());
    }

    // --- the restated factors ---------------------------------------------------------------------------------------

    private static AdvancedConfig advanced() {
        return McMMOMod.getAdvancedConfig();
    }

    private static ExperienceConfig experience() {
        return McMMOMod.getExperienceConfig();
    }

    private static double ramp(double max, int maxLevel, int level) {
        return maxLevel <= 0 ? max : max * Math.min(1.0D, (double) level / maxLevel);
    }

    private static boolean unlocked(SubSkillType subSkill, int level) {
        return level >= Anvils.unlockLevel(subSkill, 1);
    }

    /** Fleet Footed (land): the ADD_MULTIPLIED_TOTAL on movement_speed while sprinting. */
    private static double landBonus(int parkour) {
        return unlocked(SubSkillType.PARKOUR_FLEET_FOOTED, parkour) ? ramp(advanced().getFleetFootedMaxBonus(
                Medium.LAND), advanced().getFleetFootedMaxBonusLevel(Medium.LAND), parkour) : 0.0D;
    }

    /** Padfoot: the addition to sneaking_speed while crouched. */
    private static double padfoot(int stealth) {
        return unlocked(SubSkillType.STEALTH_PADFOOT, stealth) ? ramp(advanced().getPadfootMaxSneakSpeedBonus(),
                advanced().getPadfootMaxBonusLevel(), stealth) : 0.0D;
    }

    /** Iron Skin: the armour points of the highest rank reached (skillranks.yml), 0 below rank 1. */
    private static double skin(int unarmored) {
        final int tier = Anvils.rankAt(SubSkillType.UNARMORED_IRON_SKIN, unarmored);
        if (tier <= 0) {
            return 0.0D;
        }
        final double points = advanced().getIronSkinArmorPoints(tier, -1.0D);
        require(points >= 0.0D, "advanced.yml has no Iron Skin armour for tier " + tier);
        return points;
    }

    /** Vanilla's armour absorption ({@code CombatRules#getDamageAfterAbsorb}) restated, toughness 0, in float. */
    private static float afterArmour(float damage, float armour) {
        final float g = Math.min(20.0F, Math.max(armour * 0.2F, armour - damage / 2.0F));
        return damage * (1.0F - g / 25.0F);
    }

    private static double modifier(LivingEntity entity, Holder<Attribute> attribute, Identifier id) {
        final AttributeInstance instance = entity.getAttribute(attribute);
        final AttributeModifier modifier = instance == null ? null : instance.getModifier(id);
        return modifier == null ? 0.0D : modifier.amount();
    }

    private static void bare(ServerPlayer player) {
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                EquipmentSlot.FEET)) {
            player.setItemSlot(slot, ItemStack.EMPTY);
        }
    }

    private static void toStart(ScenarioContext ctx, int z) {
        final BlockPos start = ctx.at(0, 0, z);
        ctx.player().connection.teleport(start.getX() + 0.5D, start.getY(), start.getZ() + 0.5D, 0.0F, 0.0F);
    }

    // --- a run on the runway, scored on the client ------------------------------------------------------------------

    /** The client's steady ground speed over a run: blocks per client tick, and whether every scored tick was as asked. */
    private record Pace(double perTick, int scored, int offGround, int wrongState) {
    }

    /**
     * Client thread: {@code keys} held along +z for {@link #WARM_TICKS} + {@link #SCORED_TICKS} ticks, toggles off; the
     * last {@link #SCORED_TICKS} ticks' horizontal steps averaged. {@code sneak} names the state every scored tick must
     * be in (crouched, or sprinting when it is false and SPRINT is held).
     */
    private static Step run(String key, boolean sprint, boolean sneak, Key... keys) {
        return new Step() {
            private int ticks;
            private double sum;
            private int scored;
            private int offGround;
            private int wrongState;

            @Override
            public boolean tick(ScenarioContext ctx) {
                final Minecraft minecraft = ctx.minecraft();
                final LocalPlayer player = minecraft.player;
                if (ticks == 0) {
                    minecraft.options.toggleSprint().set(false);
                    minecraft.options.toggleCrouch().set(false);
                }
                Travel.face(minecraft, 0.0F);
                for (Key k : Key.values()) {
                    boolean down = false;
                    for (Key held : keys) {
                        down |= held == k;
                    }
                    k.of(minecraft.options).setDown(down);
                }
                if (ticks >= WARM_TICKS) {
                    final double dx = player.getX() - player.xo;
                    final double dz = player.getZ() - player.zo;
                    sum += Math.sqrt(dx * dx + dz * dz);
                    scored++;
                    if (!player.onGround()) {
                        offGround++;
                    }
                    if (player.isSprinting() != sprint || player.isShiftKeyDown() != sneak) {
                        wrongState++;
                    }
                }
                final boolean done = ++ticks >= WARM_TICKS + SCORED_TICKS;
                if (done) {
                    ctx.remember(key, new Pace(scored == 0 ? 0.0D : sum / scored, scored, offGround, wrongState));
                }
                return done;
            }

            @Override
            public String what() {
                return "hold " + List.of(keys) + " along the runway; the client's steady pace recorded";
            }
        };
    }

    private static Pace pace(ScenarioContext ctx, String key) {
        final Pace pace = ctx.recall(key, Pace.class);
        require(pace.scored() == SCORED_TICKS, key + ": only " + pace.scored() + " ticks scored");
        require(pace.offGround() == 0, key + ": the client left the ground on " + pace.offGround() + " scored ticks");
        require(pace.wrongState() == 0, key + ": the client was not in the asked state on " + pace.wrongState()
                + " scored ticks");
        require(pace.perTick() > 0.01D, key + ": the client barely moved (" + pace.perTick() + " b/tick)");
        return pace;
    }

    // --- Fleet Footed (land) ----------------------------------------------------------------------------------------

    /**
     * A sprint at Parkour 0, 500 and 1000: the server's Fleet Footed modifier is F(L), the client's movement_speed is the
     * server's, and the steady sprint is 1 + F(L) times Parkour 0's. A walk at 1000 carries no modifier and walks at
     * Parkour 0's pace (E5b-M4: only while sprinting).
     */
    static Scenario fleetFooted() {
        final List<Step> steps = new ArrayList<>();
        for (int parkour : new int[] {0, 500, 1000}) {
            steps.add(landRound("sprint", parkour, true));
        }
        steps.add(landRound("walk", 0, false));
        steps.add(landRound("walk", 1000, false));
        steps.add(Step.server("the paces", ctx -> {
            final double base = ctx.recall("pace.sprint.0", Double.class);
            for (int parkour : new int[] {500, 1000}) {
                final double ratio = ctx.recall("pace.sprint." + parkour, Double.class) / base;
                check(Math.abs(ratio - (1.0D + landBonus(parkour))) <= SPEED_TOLERANCE, String.format("Parkour %d "
                        + "sprints x%.5f Parkour 0's pace, not x%.5f", parkour, ratio, 1.0D + landBonus(parkour)));
                ctx.note(String.format("Parkour %d: sprint x%.5f (F = %.3f)", parkour, ratio, landBonus(parkour)));
            }
            final double walk = ctx.recall("pace.walk.1000", Double.class) / ctx.recall("pace.walk.0", Double.class);
            check(Math.abs(walk - 1.0D) <= SAME_TOLERANCE, String.format("Parkour 1000 walks x%.5f Parkour 0's pace",
                    walk));
            ctx.note(String.format("sprint at Parkour 0: %.4f b/tick; walk at 1000 / 0: x%.5f", base, walk));
        }));
        return new Scenario("parkour.fleet_footed", "Parkour 0 sprints at vanilla's pace with vanilla's attribute",
                TIMEOUT_TICKS, steps);
    }

    private static Step landRound(String gait, int parkour, boolean sprint) {
        final String key = gait + "." + parkour;
        return Step.sequence(gait + " at Parkour " + parkour, List.of(
                Step.server("the runway; Parkour " + parkour, ctx -> {
                    Rolls.set(Rolls.Mode.OFF);
                    // A sprint pays Parkour, and at 0 that pay reaches 1, where Fleet Footed unlocks (as E5a smoke 2).
                    TravelXp.freeze(true);
                    Travel.clearRunway(ctx);
                    ctx.setLevel(PrimarySkillType.PARKOUR, parkour);
                    ctx.player().getFoodData().setFoodLevel(20);
                    toStart(ctx, 1);
                }),
                Step.waitTicks(10),
                sprint ? run("run." + key, true, false, Key.UP, Key.SPRINT) : run("run." + key, false, false, Key.UP),
                Step.server("the server's modifier", ctx -> {
                    final ServerPlayer player = ctx.player();
                    require(ctx.skillLevel(PrimarySkillType.PARKOUR) == parkour, "Parkour levelled during the run");
                    require(player.isSprinting() == sprint, "the server's sprint state is " + player.isSprinting());
                    final double expected = sprint ? landBonus(parkour) : 0.0D;
                    final double applied = modifier(player, Attributes.MOVEMENT_SPEED, FLEET_FOOTED_ID);
                    check(Math.abs(applied - expected) < ATTRIBUTE_TOLERANCE, gait + " at Parkour " + parkour
                            + ": the server's Fleet Footed modifier is " + applied + ", expected " + expected);
                    ctx.remember("server." + key, player.getAttributeValue(Attributes.MOVEMENT_SPEED));
                }),
                Step.client("the client's movement_speed is the server's; the pace", ctx -> {
                    final double server = ctx.recall("server." + key, Double.class);
                    final double client = ctx.minecraft().player.getAttributeValue(Attributes.MOVEMENT_SPEED);
                    check(Math.abs(client - server) < ATTRIBUTE_TOLERANCE, gait + " at Parkour " + parkour
                            + ": the client's movement_speed is " + client + ", the server's " + server);
                    ctx.remember("pace." + key, pace(ctx, "run." + key).perTick());
                }),
                Travel.letGo(),
                Step.waitTicks(10)));
    }

    // --- Snow Walker ------------------------------------------------------------------------------------------------

    /** One client tick over the strip: the feet's height above the floor top, and whether the client is in the snow. */
    private record SnowRecord(int ticksOver, double lowest, int inSnow) {
    }

    /**
     * A powder-snow strip set into the runway floor, crossed on bare feet at a walk at Parkour unlock − 1 and at the
     * unlock: below it the client sinks into the snow; at it the client's feet stay on the floor top over every block of
     * the strip and it is never in the snow. A player's movement is the client's own; a server that disagreed would
     * correct it, and the correction shows in the client's height.
     */
    static Scenario snowWalker() {
        return new Scenario("parkour.snow_walker", "Parkour unlock - 1 sinks into the powder snow", TIMEOUT_TICKS,
                List.of(snowRound(-1, false), snowRound(0, true)));
    }

    /** The round at Snow Walker's unlock + {@code offset}; the unlock is read when the round runs, never at build time. */
    private static Step snowRound(int offset, boolean walksOnTop) {
        final String key = "snow." + (offset < 0 ? "below" : "at");
        return Step.sequence("cross the snow at the unlock " + (offset < 0 ? "- 1" : ""), List.of(
                Step.server("the strip; bare feet; Parkour at the unlock " + offset, ctx -> {
                    final int parkour = Anvils.unlockLevel(SubSkillType.PARKOUR_SNOW_WALKER, 1) + offset;
                    ctx.remember(key + ".level", parkour);
                    Rolls.set(Rolls.Mode.OFF);
                    TravelXp.freeze(true);
                    Travel.clearRunway(ctx);
                    bare(ctx.player());
                    ctx.setLevel(PrimarySkillType.PARKOUR, parkour);
                    for (int z = SNOW_FROM; z <= SNOW_TO; z++) {
                        for (int x = -1; x <= 1; x++) {
                            ctx.place(ctx.at(x, -1, z), Blocks.POWDER_SNOW.defaultBlockState());
                        }
                    }
                    toStart(ctx, 1);
                }),
                Step.waitTicks(10),
                crossSnow(key),
                Travel.letGo(),
                Step.server("score the crossing", ctx -> {
                    final int parkour = ctx.recallInt(key + ".level");
                    final SnowRecord record = ctx.recall(key, SnowRecord.class);
                    require(ctx.skillLevel(PrimarySkillType.PARKOUR) == parkour, "Parkour levelled during the walk");
                    require(record.ticksOver() >= 10, "the client spent only " + record.ticksOver()
                            + " ticks over the strip");
                    if (walksOnTop) {
                        check(record.lowest() > -1e-6 && record.inSnow() == 0, String.format("Parkour %d: the client's "
                                + "feet went %.3f below the floor top and it was in the snow on %d ticks", parkour,
                                -record.lowest(), record.inSnow()));
                    } else {
                        check(record.lowest() < -0.5D, String.format("Parkour %d: the client never sank (lowest %.3f "
                                + "above the floor top)", parkour, record.lowest()));
                    }
                    ctx.note(String.format("Parkour %d: %d ticks over the strip, lowest %.3f, in the snow %d", parkour,
                            record.ticksOver(), record.lowest(), record.inSnow()));
                    toStart(ctx, 1);
                }),
                Step.waitTicks(10)));
    }

    /** Client thread: walk forward until past the strip; every tick over it recorded. */
    private static Step crossSnow(String key) {
        return new Step() {
            private int ticks;
            private int over;
            private double lowest = Double.MAX_VALUE;
            private int inSnow;

            @Override
            public boolean tick(ScenarioContext ctx) {
                final Minecraft minecraft = ctx.minecraft();
                final LocalPlayer player = minecraft.player;
                if (ticks == 0) {
                    minecraft.options.toggleSprint().set(false);
                    minecraft.options.toggleCrouch().set(false);
                }
                Travel.face(minecraft, 0.0F);
                Travel.releaseKeys(minecraft);
                Key.UP.of(minecraft.options).setDown(true);
                final int z = player.blockPosition().getZ() - ctx.origin().getZ();
                if (z >= SNOW_FROM && z <= SNOW_TO) {
                    over++;
                    lowest = Math.min(lowest, player.getY() - ctx.origin().getY());
                    if (player.isInPowderSnow) {
                        inSnow++;
                    }
                }
                final boolean done = ++ticks >= SNOW_WALK_TICKS || z > SNOW_TO + 1;
                if (done) {
                    ctx.remember(key, new SnowRecord(over, over == 0 ? 0.0D : lowest, inSnow));
                }
                return done;
            }

            @Override
            public String what() {
                return "walk across the powder snow, the client's height recorded over it";
            }
        };
    }

    // --- Roll + Graceful Roll ---------------------------------------------------------------------------------------

    /** One fall onto block {@code z}: crouched (a Graceful Roll) or not, and the draw's side of the chance (-1 rolls). */
    private record Fall(String name, int z, boolean crouched, int side) {
    }

    /**
     * {@link #FALL_HEIGHT}-block falls at the lowest Parkour that holds one fall's XP, Roll's chance p restated there
     * (Graceful's 2p, legacy). Standing: a draw at p − ε rolls, at p + ε does not; crouched: 2p − ε rolls, 2p + ε does
     * not. A roll negates {@code DamageThreshold × 2} either way (ruling 23); every fall pays Parkour its XP.
     */
    static Scenario roll() {
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("full health, no regeneration; Roll-XP history and cooldown", ctx -> {
            requireUnthrottledXp();
            Rolls.set(Rolls.Mode.OFF);
            Travel.clearRunway(ctx);
            require(experience().isMovementExploitingPrevented(), "ExploitFix.Movement is off");
            ctx.server().getGameRules().set(GameRules.NATURAL_HEALTH_REGENERATION, false, ctx.server());
        }));
        // A fresh landing block each time: the fall history refuses a block already landed on.
        for (Fall fall : List.of(new Fall("standing, below p", 3, false, -1), new Fall("standing, above p", 6, false, 1),
                new Fall("crouched, below 2p", 9, true, -1), new Fall("crouched, above 2p", 12, true, 1))) {
            steps.add(fallStep(fall));
        }
        return new Scenario("parkour.roll", "under the control no fall rolls, whatever the draw", TIMEOUT_TICKS,
                steps);
    }

    private static Step fallStep(Fall fall) {
        final String key = "fall." + fall.z();
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("Parkour; the draw; full health", ctx -> {
            final ServerPlayer player = ctx.player();
            player.setHealth(player.getMaxHealth());
            final float xp = (float) ((int) (Math.min(20.0D, FALL_DAMAGE) * Math.max(experience().getRollXPModifier(),
                    experience().getFallXPModifier())));
            levelThatHolds(ctx, PrimarySkillType.PARKOUR, scaledXp(PrimarySkillType.PARKOUR, xp));
            final int level = ctx.skillLevel(PrimarySkillType.PARKOUR);
            final double p = configuredChance(SubSkillType.PARKOUR_ROLL, level);
            final double chance = fall.crouched() ? 2.0D * p : p;
            require(chance + Rolls.BOUNDARY < 1.0D && chance - Rolls.BOUNDARY > 0.0D, "at Parkour " + level
                    + " the chance " + chance + " leaves no draw on both sides of it");
            Rolls.force(chance + fall.side() * Rolls.BOUNDARY);
            final MovementManagerProbeAccessor manager = (MovementManagerProbeAccessor) ctx.mmo().getMovementManager();
            manager.mcmmoScenario$setRollXpCooldown(0L);
            manager.mcmmoScenario$setRollXpIntervalLengthen(10_000L);
            ctx.remember(key + ".level", level);
            ctx.remember(key + ".xp", ctx.xp(PrimarySkillType.PARKOUR));
            ctx.remember(key + ".before", Travel.Snapshot.of(ctx));
            if (!fall.crouched()) {
                final BlockPos above = ctx.at(0, FALL_HEIGHT, fall.z());
                player.connection.teleport(above.getX() + 0.5D, above.getY(), above.getZ() + 0.5D, 0.0F, 0.0F);
            }
        }));
        if (fall.crouched()) {
            steps.add(Travel.hold("crouch on the ground", 5, Key.SHIFT));
            steps.add(Step.server("up " + FALL_HEIGHT + " blocks", ctx -> {
                require(ctx.player().isShiftKeyDown(), "the server does not see the crouch");
                final BlockPos above = ctx.at(0, FALL_HEIGHT, fall.z());
                ctx.player().connection.teleport(above.getX() + 0.5D, above.getY(), above.getZ() + 0.5D, 0.0F,
                        0.0F);
            }));
            steps.add(crouchedUntilLanded());
        }
        steps.add(Step.untilServer("the player lands and is hurt", ctx -> ctx.player().getHealth()
                < ctx.player().getMaxHealth(), LANDING_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE, () -> "health "
                + "unchanged"));
        steps.add(Step.waitTicks(2));
        steps.add(Travel.letGo());
        steps.add(Step.server("score: " + fall.name(), ctx -> {
            final ServerPlayer player = ctx.player();
            final boolean rolls = fall.side() < 0;
            final double negated = advanced().getRollDamageThreshold() * 2.0D;
            final double expected = rolls ? Math.max(0.0D, FALL_DAMAGE - negated) : FALL_DAMAGE;
            final double lost = player.getMaxHealth() - player.getHealth();
            require(ctx.skillLevel(PrimarySkillType.PARKOUR) == ctx.recallInt(key + ".level"), "Parkour levelled on "
                    + "the fall");
            check(Math.abs(lost - expected) < HEALTH_TOLERANCE, String.format("%s at Parkour %d: the fall took %.2f, "
                    + "expected %.2f (%s)", fall.name(), ctx.recallInt(key + ".level"), lost, expected, rolls
                    ? "a roll negates " + negated : "no roll"));
            final float raw = (float) ((int) (Math.min(20.0D, FALL_DAMAGE) * (rolls ? experience().getRollXPModifier()
                    : experience().getFallXPModifier())));
            final float gained = ctx.xp(PrimarySkillType.PARKOUR) - ctx.recallFloat(key + ".xp");
            check(Kitchens.paidExactly(gained, scaledXp(PrimarySkillType.PARKOUR, raw)), fall.name() + ": Parkour "
                    + "gained " + gained + ", expected " + scaledXp(PrimarySkillType.PARKOUR, raw));
            final List<String> moved = new ArrayList<>(ctx.movedSince(ctx.recall(key + ".before",
                    Travel.Snapshot.class).skills()));
            moved.removeIf(line -> line.startsWith(PrimarySkillType.PARKOUR + " "));
            check(moved.isEmpty(), fall.name() + ": skills that must not move did: " + moved);
            ctx.note(String.format("%s: Parkour %d, took %.1f", fall.name(), ctx.recallInt(key + ".level"), lost));
            Rolls.set(Rolls.Mode.OFF);
            player.setHealth(player.getMaxHealth());
        }));
        steps.add(Step.untilServer("the player out of their hurt frames", ctx -> ctx.player().hurtTime == 0, 40,
                Verdict.Kind.INCONCLUSIVE));
        return Step.sequence("fall " + fall.name(), steps);
    }

    /** Client thread: crouch held until the client has been in the air and is back on the ground. */
    private static Step crouchedUntilLanded() {
        return new Step() {
            private int ticks;
            private boolean airborne;

            @Override
            public boolean tick(ScenarioContext ctx) {
                final Minecraft minecraft = ctx.minecraft();
                Travel.face(minecraft, 0.0F);
                Travel.releaseKeys(minecraft);
                Key.SHIFT.of(minecraft.options).setDown(true);
                final boolean onGround = minecraft.player.onGround();
                airborne |= !onGround;
                return ++ticks >= LANDING_TIMEOUT_TICKS || (airborne && onGround);
            }

            @Override
            public String what() {
                return "crouch held through the fall";
            }
        };
    }

    // --- Dodge ------------------------------------------------------------------------------------------------------

    private static Mob zombie(ScenarioContext ctx) {
        Mobs.clear(ctx);
        final LivingEntity living = Mobs.spawn(ctx, Mobs.type("zombie"), EntitySpawnReason.NATURAL);
        living.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 60, 0, false, false));
        require(living instanceof Mob, "a zombie is not a Mob here");
        return (Mob) living;
    }

    /**
     * {@code attacker} strikes the player with its own melee attack ({@code Mob#doHurtTarget}, what its AI calls), at
     * full health, once its hurt frames are over; {@code before} runs first on the server thread. Remembered: the
     * damage it dealt ({@code key.damage}), the health lost ({@code key.lost}), Parkour's XP before ({@code key.xp}).
     */
    private static Step strike(String what, Function<ScenarioContext, Mob> attacker, String key,
            Consumer<ScenarioContext> before) {
        return Step.sequence(what, List.of(
                Step.untilServer("the player out of their hurt frames", ctx -> ctx.player().hurtTime == 0, 100,
                        Verdict.Kind.INCONCLUSIVE),
                Step.server("the strike", ctx -> {
                    final ServerPlayer player = ctx.player();
                    player.setHealth(player.getMaxHealth());
                    final Mob mob = attacker.apply(ctx);
                    ctx.remember(key + ".damage", (float) mob.getAttributeValue(Attributes.ATTACK_DAMAGE));
                    before.accept(ctx);
                    ctx.remember(key + ".xp", ctx.xp(PrimarySkillType.PARKOUR));
                    ctx.remember(key + ".level", ctx.skillLevel(PrimarySkillType.PARKOUR));
                    final float health = player.getHealth();
                    require(mob.doHurtTarget(ctx.level(), player), "the zombie's strike did not land");
                    ctx.remember(key + ".lost", health - player.getHealth());
                    Rolls.set(Rolls.Mode.OFF);
                })));
    }

    private static float dodgeXp(float damage) {
        return scaledXp(PrimarySkillType.PARKOUR, damage * experience().getDodgeXPModifier());
    }

    /** Server thread: {@code key}'s strike took {@code expectedLost} and paid Parkour {@code expectedXp}. */
    private static void scoreStrike(ScenarioContext ctx, String key, float expectedLost, float expectedXp) {
        require(ctx.skillLevel(PrimarySkillType.PARKOUR) == ctx.recallInt(key + ".level"), key + ": Parkour levelled "
                + "on the strike");
        final float lost = ctx.recallFloat(key + ".lost");
        check(Math.abs(lost - expectedLost) < HEALTH_TOLERANCE, key + ": the strike took " + lost + ", expected "
                + expectedLost);
        final float gained = ctx.xp(PrimarySkillType.PARKOUR) - ctx.recallFloat(key + ".xp");
        check(Kitchens.paidExactly(gained, expectedXp), key + ": Parkour gained " + gained + ", expected "
                + expectedXp);
    }

    /**
     * Zombie strikes on a bare player at the lowest Parkour that holds one dodge's XP, Dodge's chance p restated there: a
     * draw at p + ε takes the whole hit and pays nothing; p − ε halves it (never below 1) and pays d × Dodge. The same
     * zombie pays six dodges in all, a seventh is still halved and pays 0; a fresh zombie pays again (E5-M5).
     */
    static Scenario dodge() {
        final Mob[] first = new Mob[1];
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena, a bare player", ctx -> {
            CombatScenarios.arena(ctx);
            bare(ctx.player());
            Rolls.set(Rolls.Mode.OFF);
            require(experience().isMovementExploitingPrevented(), "ExploitFix.Movement is off: Dodge's cap is off");
            first[0] = zombie(ctx);
            final float damage = (float) first[0].getAttributeValue(Attributes.ATTACK_DAMAGE);
            levelThatHolds(ctx, PrimarySkillType.PARKOUR, dodgeXp(damage));
            final int level = ctx.skillLevel(PrimarySkillType.PARKOUR);
            require(unlocked(SubSkillType.PARKOUR_DODGE, level), "Dodge is locked at Parkour " + level);
            ctx.remember("dodge.level", level);
        }));
        steps.add(strike("a draw above p", ctx -> first[0], "dodge.miss", ctx -> {
            ctx.setLevel(PrimarySkillType.PARKOUR, ctx.recallInt("dodge.level"));
            Rolls.force(configuredChance(SubSkillType.PARKOUR_DODGE, ctx.recallInt("dodge.level")) + Rolls.BOUNDARY);
        }));
        steps.add(Step.server("the whole hit, no XP", ctx -> scoreStrike(ctx, "dodge.miss",
                ctx.recallFloat("dodge.miss.damage"), 0.0F)));
        steps.add(strike("a draw below p", ctx -> first[0], "dodge.1", ctx -> {
            ctx.setLevel(PrimarySkillType.PARKOUR, ctx.recallInt("dodge.level"));
            Rolls.force(configuredChance(SubSkillType.PARKOUR_DODGE, ctx.recallInt("dodge.level")) - Rolls.BOUNDARY);
        }));
        steps.add(Step.server("halved, paid", ctx -> {
            final float damage = ctx.recallFloat("dodge.1.damage");
            scoreStrike(ctx, "dodge.1", (float) Math.max(damage / advanced().getDodgeDamageModifier(), 1.0D),
                    dodgeXp(damage));
            ctx.note(String.format("Parkour %d: p = %.4f, a %.1f hit dodged to %.2f", ctx.recallInt("dodge.level"),
                    configuredChance(SubSkillType.PARKOUR_DODGE, ctx.recallInt("dodge.level")), damage,
                    ctx.recallFloat("dodge.1.lost")));
        }));
        for (int award = 2; award <= DODGE_AWARDS_PER_MOB + 1; award++) {
            final String key = "dodge." + award;
            final boolean pays = award <= DODGE_AWARDS_PER_MOB;
            steps.add(strike("dodge " + award + " from the same zombie", ctx -> first[0], key, ctx -> {
                levelThatHolds(ctx, PrimarySkillType.PARKOUR, dodgeXp(ctx.recallFloat(key + ".damage")));
                Rolls.set(Rolls.Mode.ON);
            }));
            steps.add(Step.server(pays ? "halved, paid" : "halved, past the cap: nothing paid", ctx -> {
                final float damage = ctx.recallFloat(key + ".damage");
                scoreStrike(ctx, key, (float) Math.max(damage / advanced().getDodgeDamageModifier(), 1.0D),
                        pays ? dodgeXp(damage) : 0.0F);
            }));
        }
        steps.add(strike("a fresh zombie", LandPassiveScenarios::zombie, "dodge.fresh", ctx -> {
            levelThatHolds(ctx, PrimarySkillType.PARKOUR, dodgeXp(ctx.recallFloat("dodge.fresh.damage")));
            Rolls.set(Rolls.Mode.ON);
        }));
        steps.add(Step.server("a fresh zombie pays again", ctx -> {
            final float damage = ctx.recallFloat("dodge.fresh.damage");
            scoreStrike(ctx, "dodge.fresh", (float) Math.max(damage / advanced().getDodgeDamageModifier(), 1.0D),
                    dodgeXp(damage));
        }));
        return new Scenario("parkour.dodge", "under the control every strike lands whole", TIMEOUT_TICKS, steps);
    }

    // --- Padfoot ----------------------------------------------------------------------------------------------------

    /**
     * A sneak at Stealth 0, 500 and 1000 against a walk at 0: the server's Padfoot modifier is P(L), the client's
     * sneaking_speed is 0.3 + P(L), and the steady sneak is that fraction of the walk (1.0 at 1000: exactly walking
     * speed). A walk at 1000 carries no modifier and walks at Stealth 0's pace.
     */
    static Scenario padfoot() {
        final List<Step> steps = new ArrayList<>();
        steps.add(stealthRound("walk", 0, false));
        for (int stealth : new int[] {0, 500, 1000}) {
            steps.add(stealthRound("sneak", stealth, true));
        }
        steps.add(stealthRound("walk", 1000, false));
        steps.add(Step.server("the paces", ctx -> {
            final double walk = ctx.recall("pace.walk.0", Double.class);
            for (int stealth : new int[] {0, 500, 1000}) {
                final double ratio = ctx.recall("pace.sneak." + stealth, Double.class) / walk;
                final double expected = Math.min(SNEAK_CEILING, SNEAK_BASE + padfoot(stealth));
                check(Math.abs(ratio - expected) <= SPEED_TOLERANCE, String.format("Stealth %d sneaks x%.5f the walk, "
                        + "not x%.5f", stealth, ratio, expected));
                ctx.note(String.format("Stealth %d: sneak x%.5f the walk (sneaking_speed %.3f)", stealth, ratio,
                        expected));
            }
            final double walk1000 = ctx.recall("pace.walk.1000", Double.class) / walk;
            check(Math.abs(walk1000 - 1.0D) <= SAME_TOLERANCE, String.format("Stealth 1000 walks x%.5f Stealth 0's "
                    + "pace", walk1000));
        }));
        return new Scenario("stealth.padfoot", "Stealth 1000 sneaks at vanilla's 0.3 of the walk", TIMEOUT_TICKS,
                steps);
    }

    private static Step stealthRound(String gait, int stealth, boolean sneak) {
        final String key = gait + "." + stealth;
        return Step.sequence(gait + " at Stealth " + stealth, List.of(
                Step.server("the runway; Stealth " + stealth, ctx -> {
                    Rolls.set(Rolls.Mode.OFF);
                    // A sneak pays Stealth, and at 0 that pay reaches 1, where Padfoot unlocks.
                    TravelXp.freeze(true);
                    Travel.clearRunway(ctx);
                    ctx.setLevel(PrimarySkillType.STEALTH, stealth);
                    toStart(ctx, 1);
                }),
                Step.waitTicks(10),
                sneak ? run("run." + key, false, true, Key.UP, Key.SHIFT) : run("run." + key, false, false, Key.UP),
                Step.server("the server's modifier", ctx -> {
                    final ServerPlayer player = ctx.player();
                    require(ctx.skillLevel(PrimarySkillType.STEALTH) == stealth, "Stealth levelled during the run");
                    require(player.isShiftKeyDown() == sneak, "the server's crouch is " + player.isShiftKeyDown());
                    final double expected = sneak ? padfoot(stealth) : 0.0D;
                    final double applied = modifier(player, Attributes.SNEAKING_SPEED, PADFOOT_ID);
                    check(Math.abs(applied - expected) < ATTRIBUTE_TOLERANCE, gait + " at Stealth " + stealth
                            + ": the server's Padfoot modifier is " + applied + ", expected " + expected);
                    ctx.remember("server." + key, player.getAttributeValue(Attributes.SNEAKING_SPEED));
                }),
                Step.client("the client's sneaking_speed is the server's; the pace", ctx -> {
                    final double server = ctx.recall("server." + key, Double.class);
                    final double client = ctx.minecraft().player.getAttributeValue(Attributes.SNEAKING_SPEED);
                    check(Math.abs(client - server) < ATTRIBUTE_TOLERANCE, gait + " at Stealth " + stealth
                            + ": the client's sneaking_speed is " + client + ", the server's " + server);
                    ctx.remember("pace." + key, pace(ctx, "run." + key).perTick());
                }),
                Travel.letGo(),
                Step.waitTicks(10)));
    }

    // --- Iron Skin --------------------------------------------------------------------------------------------------

    /**
     * A zombie strikes a bare player at Unarmored rank 1's unlock − 1 and at each rank's unlock: the armour on the
     * server and on the client is the rank's points (0 below rank 1), and the strike takes vanilla's armour formula's
     * share of the hit. At the top rank in a leather chestplate the skin is gone: the chestplate's armour alone.
     */
    static Scenario ironSkin() {
        final Mob[] zombie = new Mob[1];
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena, a zombie, a bare player", ctx -> {
            CombatScenarios.arena(ctx);
            bare(ctx.player());
            Rolls.set(Rolls.Mode.OFF);
            zombie[0] = zombie(ctx);
        }));
        final int ranks = SubSkillType.UNARMORED_IRON_SKIN.getNumRanks();
        for (int rank = 0; rank <= ranks; rank++) {
            steps.add(skinRound(zombie, rank, false));
        }
        steps.add(skinRound(zombie, ranks, true));
        return new Scenario("unarmored.iron_skin", "under the control the bare player has no armour at any level",
                TIMEOUT_TICKS, steps);
    }

    /**
     * Unarmored at rank {@code rank}'s unlock ({@code 0}: one below rank 1's), read from skillranks.yml when the round
     * runs, never at build time (the registry is built before mcMMO loads a config: E5a's smoke 1).
     */
    private static int skinLevel(int rank) {
        return rank == 0 ? Anvils.unlockLevel(SubSkillType.UNARMORED_IRON_SKIN, 1) - 1
                : Anvils.unlockLevel(SubSkillType.UNARMORED_IRON_SKIN, rank);
    }

    private static Step skinRound(Mob[] zombie, int rank, boolean chestplate) {
        final String key = "skin.rank" + rank + (chestplate ? ".leather" : "");
        return Step.sequence("Iron Skin rank " + rank + (chestplate ? " in a leather chestplate" : " bare"), List.of(
                Step.server("Unarmored at rank " + rank + "'s unlock", ctx -> {
                    final int unarmored = skinLevel(rank);
                    ctx.remember(key + ".unarmored", unarmored);
                    ctx.setLevel(PrimarySkillType.UNARMORED, unarmored);
                    ctx.player().setItemSlot(EquipmentSlot.CHEST, chestplate ? new ItemStack(Items.LEATHER_CHESTPLATE)
                            : ItemStack.EMPTY);
                }),
                Step.waitTicks(5),
                Step.server("the server's armour", ctx -> {
                    final ServerPlayer player = ctx.player();
                    final double skin = chestplate ? 0.0D : skin(ctx.recallInt(key + ".unarmored"));
                    final double applied = modifier(player, Attributes.ARMOR, IRON_SKIN_ID);
                    check(Math.abs(applied - skin) < ATTRIBUTE_TOLERANCE, key + ": the server's Iron Skin modifier is "
                            + applied + ", expected " + skin);
                    ctx.remember(key + ".armour", player.getArmorValue());
                }),
                Step.client("the client's armour is the server's", ctx -> {
                    final int server = ctx.recallInt(key + ".armour");
                    final int client = ctx.minecraft().player.getArmorValue();
                    check(client == server, key + ": the client's armour is " + client + ", the server's " + server);
                }),
                strike("the strike", ctx -> zombie[0], key, ctx -> ctx.setLevel(PrimarySkillType.UNARMORED,
                        ctx.recallInt(key + ".unarmored"))),
                Step.server("vanilla's share of the hit", ctx -> {
                    final float damage = ctx.recallFloat(key + ".damage");
                    final int armour = ctx.recallInt(key + ".armour");
                    final double skin = chestplate ? 0.0D : skin(ctx.recallInt(key + ".unarmored"));
                    if (!chestplate) {
                        check(armour == (int) Math.floor(skin), key + ": the player's armour is " + armour
                                + ", the skin's " + skin);
                    }
                    final float expected = afterArmour(damage, armour);
                    final float lost = ctx.recallFloat(key + ".lost");
                    check(Math.abs(lost - expected) < HEALTH_TOLERANCE, String.format("%s: a %.1f hit at armour %d "
                            + "took %.4f, vanilla's formula %.4f", key, damage, armour, lost, expected));
                    ctx.note(String.format("%s: armour %d, a %.1f hit took %.3f", key, armour, damage, lost));
                    ctx.player().setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                    ctx.player().setHealth(ctx.player().getMaxHealth());
                })));
    }
}
