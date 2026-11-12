package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.datatypes.skills.SuperAbilityType;
import com.gmail.nossr50.datatypes.skills.ToolType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.util.skills.RankUtils;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 87.E1 (TODO.md §87.E1): the sub-skills on the explosion path (Bigger Bombs, Demolitions Expertise, Blast Mining's
 * flint and steel arm and its at-your-feet refusal) and on a tree's leaves (Leaf Blower, Knock on Wood). Every press,
 * use-on, strike and break is the client's own packet. Rolls OFF unless a step forces them ON. An explosion's damage is
 * restated from vanilla's formula ({@code ExplosionDamageCalculator#getEntityDamageAmount}) with vanilla's own exposure
 * ({@link ServerExplosion#getSeenPercent}), never read from mcMMO. Each scenario's first claim about mcMMO is a FAIL
 * under the unhooked control.
 */
final class BlastAndLeafScenarios {

    private static final SuperAbilityType BLAST = SuperAbilityType.BLAST_MINING;
    private static final SuperAbilityType FELLER = SuperAbilityType.TREE_FELLER;
    /** Vanilla's TNT power ({@code PrimedTnt}'s default), the number Bigger Bombs adds to. */
    private static final float TNT_POWER = 4.0F;
    /** {@code PrimedTnt#explode} centres its blast this far up its height. */
    private static final double TNT_CENTRE_SHARE = 0.0625D;
    /**
     * A primed TNT moves once before a fuse-0 charge goes off ({@code PrimedTnt#tick}: gravity, then move, then the
     * fuse): its constructor launches it 0.2 up less gravity's 0.04, and {@link #TNT_DRIFT} sideways in a direction
     * vanilla draws (not mcMMO's roll, so not pinnable). Measured in the first E1 smoke: restated at the spawn point,
     * the cow's and the player's damage were 1 – 2 % low, each the drift's worth of extra distance.
     */
    private static final double TNT_LIFT = 0.2F - 0.04D;
    private static final double TNT_DRIFT = 0.02D;
    private static final double DAMAGE_TOLERANCE = 0.01D;
    /** Bigger Bombs: two TNT along +z (tracked, then the twin), each with a cow this far past it. */
    private static final int[] BOMB_SITES = {14, 40};
    private static final int BOMB_COW = 9;
    /** Demolitions Expertise: two TNT along +z, the player this far short of each when it goes off. */
    private static final int[] DEMOLITION_SITES = {10, 40};
    private static final int DEMOLITION_DISTANCE = 10;
    /** Flint and steel: the TNT far off along +z (beyond reach: a press is a use-item), and one beside the player. */
    private static final int FAR_TNT = 14;
    /** Knock on Wood: the trees' trunks along +x, one tree per z. Each crown sits two blocks round its trunk. */
    private static final int TRUNK_X = 3;
    private static final int TRUNK_LOGS = 6;
    private static final int[] TREES = {0, 8, 16, 24};
    /** Above every tree, below the runway's clear box: what a fell may drop or spawn is counted in this. */
    private static final int TREE_BOX_RADIUS = 6;
    /** Tree Feller's flat search round a log (TreeFellerTraversal: the 5x5 square less its centre and corners). */
    private static final int[][] RING = {
            {-2, -1}, {-2, 0}, {-2, 1}, {-1, -2}, {-1, -1}, {-1, 0}, {-1, 1}, {-1, 2}, {0, -2}, {0, -1}, {0, 1},
            {0, 2}, {1, -2}, {1, -1}, {1, 0}, {1, 1}, {1, 2}, {2, -1}, {2, 0}, {2, 1}};

    private BlastAndLeafScenarios() {
    }

    static List<Scenario> all() {
        return List.of(biggerBombs(), demolitionsExpertise(), flintAndSteel(), leafBlower(), knockOnWood());
    }

    // --- the explosion, restated ----------------------------------------------------------------------------------

    /**
     * Where a TNT primed at {@code tnt} (spawned at the block's bottom centre, D3-M1) centres its blast, before its
     * sideways drift: lifted {@link #TNT_LIFT}, then {@link #TNT_CENTRE_SHARE} of its height.
     */
    private static Vec3 centre(BlockPos tnt) {
        return Vec3.atBottomCenterOf(tnt).add(0.0D, TNT_LIFT + Mobs.type("tnt").getHeight() * TNT_CENTRE_SHARE, 0.0D);
    }

    /**
     * Vanilla's damage to an entity at {@code feet} over every direction of the TNT's drift (one per degree): the
     * fewest and the most, so a loss inside that range is vanilla's damage for wherever the TNT drifted.
     */
    private static double[] damageRange(BlockPos tnt, Vec3 feet, float power, float exposure) {
        final Vec3 lifted = centre(tnt);
        final double[] range = {Double.MAX_VALUE, -Double.MAX_VALUE};
        for (int degree = 0; degree < 360; degree++) {
            final double angle = Math.toRadians(degree);
            final double damage = vanillaDamage(lifted.add(-Math.sin(angle) * TNT_DRIFT, 0.0D,
                    -Math.cos(angle) * TNT_DRIFT), feet, power, exposure);
            range[0] = Math.min(range[0], damage);
            range[1] = Math.max(range[1], damage);
        }
        return range;
    }

    /** {@code value} inside {@code range}, widened by {@link #DAMAGE_TOLERANCE} at each end. */
    private static boolean inside(double value, double[] range) {
        return value >= range[0] - DAMAGE_TOLERANCE && value <= range[1] + DAMAGE_TOLERANCE;
    }

    private static String show(double[] range) {
        return String.format("%.4f .. %.4f", range[0], range[1]);
    }

    /**
     * Server thread: vanilla's exposure of {@code entity} to a blast at {@code tnt}, read with the TNT block gone (the
     * detonation sets it to air before the blast, D3-M1), then the TNT put back.
     */
    private static float exposure(ScenarioContext ctx, BlockPos tnt, Entity entity) {
        final BlockState state = ctx.level().getBlockState(tnt);
        ctx.level().setBlock(tnt, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        try {
            return ServerExplosion.getSeenPercent(centre(tnt), entity);
        } finally {
            ctx.level().setBlock(tnt, state, Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Vanilla's explosion damage to an entity standing at {@code feet} ({@code ExplosionDamageCalculator}): 0 past twice
     * the power, else {@code (p^2 + p) / 2 x 7 x 2 x power + 1} with {@code p = (1 - distance / (2 x power)) x exposure}.
     */
    private static double vanillaDamage(Vec3 centre, Vec3 feet, float power, float exposure) {
        final float doubleRadius = power * 2.0F;
        final double distance = Math.sqrt(feet.distanceToSqr(centre)) / doubleRadius;
        if (distance > 1.0D) {
            return 0.0D;
        }
        final double p = (1.0D - distance) * exposure;
        return (float) ((p * p + p) / 2.0D * 7.0D * doubleRadius + 1.0D);
    }

    /** Server thread: Blast Mining's power at the player's current rank, restated: vanilla's + BlastRadiusModifier. */
    private static float power(ScenarioContext ctx) {
        final int rank = RankUtils.getRank(ctx.mmo(), SubSkillType.MINING_BLAST_MINING);
        require(rank >= 1, "Mining " + ctx.skillLevel(PrimarySkillType.MINING) + " has no Blast Mining rank");
        return TNT_POWER + (float) McMMOMod.getAdvancedConfig().getBlastRadiusModifier(rank);
    }

    private static List<PrimedTnt> primedNear(ScenarioContext ctx, BlockPos pos) {
        return ctx.level().getEntitiesOfClass(PrimedTnt.class, new AABB(pos).inflate(4.0D));
    }

    // --- Bigger Bombs ---------------------------------------------------------------------------------------------

    /**
     * Bigger Bombs (E1, measured): a TNT the player detonates at Blast Mining's rank 1 explodes at vanilla's power 4
     * plus BlastRadiusModifier, so a cow {@link #BOMB_COW} blocks off (past vanilla's reach of 8) loses vanilla's damage
     * for the bigger power. Twin, the same geometry: a TNT mcMMO did not detonate (primed by the server with the player
     * as its owner, a hand-lit TNT's shape) leaves its cow untouched.
     */
    static Scenario biggerBombs() {
        final ItemAbilityScenarios.Press press = new ItemAbilityScenarios.Press();
        final LivingEntity[] cows = new LivingEntity[BOMB_SITES.length];
        final double[][] expected = new double[1][];
        return new Scenario("mining.bigger_bombs", "a TNT mcMMO did not detonate, as far from its cow, leaves the cow "
                + "untouched", List.of(
                Step.server("set up: two TNT, a cow " + BOMB_COW + " blocks past each, Mining at Bigger Bombs' unlock, "
                        + "rolls OFF", ctx -> {
                    Travel.clearRunway(ctx);
                    Mobs.clear(ctx);
                    for (int i = 0; i < BOMB_SITES.length; i++) {
                        final BlockPos tnt = ItemAbilityScenarios.site(ctx, BOMB_SITES[i]);
                        ctx.place(tnt, Blocks.TNT.defaultBlockState());
                        cows[i] = ItemAbilityScenarios.sturdy(ctx, "cow", Vec3.atBottomCenterOf(tnt.south(BOMB_COW)),
                                false);
                    }
                    ctx.setLevel(PrimarySkillType.MINING, Math.max(ItemAbilityScenarios.unlock(
                            SubSkillType.MINING_BIGGER_BOMBS), ItemAbilityScenarios.unlock(
                            SubSkillType.MINING_BLAST_MINING)));
                    Rolls.set(Rolls.Mode.OFF);
                }),
                ItemAbilityScenarios.holding("the pickaxe", Items.IRON_PICKAXE),
                Step.server("(1) the damage restated", ctx -> {
                    final BlockPos tnt = ItemAbilityScenarios.site(ctx, BOMB_SITES[0]);
                    final float power = power(ctx);
                    require(power * 2.0F > BOMB_COW + 0.5F && TNT_POWER * 2.0F < BOMB_COW - 0.5F, "a cow " + BOMB_COW
                            + " blocks off cannot tell power " + power + " from vanilla's " + TNT_POWER);
                    final float seen = exposure(ctx, tnt, cows[0]);
                    require(seen > 0.0F, "(1) the blast cannot see the cow");
                    expected[0] = damageRange(tnt, cows[0].position(), power, seen);
                    ctx.note("(1) power " + power + ", exposure " + seen + ", restated " + show(expected[0]));
                }),
                ItemAbilityScenarios.detonate("(1) a TNT mcMMO detonates", BOMB_SITES[0], press),
                Step.server("(1) the cow lost the bigger blast's damage", ctx -> {
                    check(!ctx.level().getBlockState(ItemAbilityScenarios.site(ctx, BOMB_SITES[0])).is(Blocks.TNT),
                            "(1) the press at Blast Mining's unlock did not detonate the TNT");
                    final double lost = ItemAbilityScenarios.STURDY_HEALTH - cows[0].getHealth();
                    check(inside(lost, expected[0]), "(1) the cow " + BOMB_COW + " blocks off lost " + lost + ", "
                            + "outside the restated " + show(expected[0]) + " for Bigger Bombs' power");
                    ctx.note("(1) the cow lost " + lost);
                }),
                Step.server("(2) the twin: a TNT mcMMO did not detonate, primed with the player as owner", ctx -> {
                    final BlockPos tnt = ItemAbilityScenarios.site(ctx, BOMB_SITES[1]);
                    ctx.level().setBlockAndUpdate(tnt, Blocks.AIR.defaultBlockState());
                    final Vec3 at = Vec3.atBottomCenterOf(tnt);
                    final PrimedTnt primed = new PrimedTnt(ctx.level(), at.x, at.y, at.z, ctx.player());
                    primed.setFuse(0);
                    require(ctx.level().addFreshEntity(primed), "the world refused the primed TNT");
                }),
                Step.untilServer("(2) it exploded", ctx -> primedNear(ctx, ItemAbilityScenarios.site(ctx,
                        BOMB_SITES[1])).isEmpty(), 40, Verdict.Kind.INCONCLUSIVE),
                Step.waitTicks(3),
                Step.server("(2) its cow untouched", ctx -> check(cows[1].getHealth()
                        == ItemAbilityScenarios.STURDY_HEALTH, "(2) a TNT mcMMO did not detonate hurt a cow "
                        + BOMB_COW + " blocks off (" + cows[1].getHealth() + " health left): it was widened")),
                Step.server("away", Mobs::clear),
                Abilities.settle()));
    }

    // --- Demolitions Expertise ------------------------------------------------------------------------------------

    /**
     * Demolitions Expertise (E1, measured): the player's own Blast Mining charge hurts them by vanilla's damage less
     * the rank's BlastDamageDecrease; the cut starts at the first Blast Mining rank whose decrease is above 0. NORMAL
     * difficulty (PEACEFUL takes all explosion damage away from a player), regeneration off, the player
     * {@link #DEMOLITION_DISTANCE} blocks from each TNT and no armour. One level below that rank: vanilla's full damage.
     * At it: that damage less the cut. Both blasts at the same power (checked), so only the cut differs.
     */
    static Scenario demolitionsExpertise() {
        final ItemAbilityScenarios.Press[] presses = {new ItemAbilityScenarios.Press(),
                new ItemAbilityScenarios.Press()};
        final int[] levels = new int[2];
        final double[][] expected = new double[2][];
        final float[] health = new float[1];
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("set up: NORMAL, no regeneration, two TNT, a pickaxe, rolls OFF", ctx -> {
            Travel.clearRunway(ctx);
            Mobs.clear(ctx);
            ctx.server().setDifficulty(Difficulty.NORMAL, true);
            ctx.server().getGameRules().set(GameRules.NATURAL_HEALTH_REGENERATION, false, ctx.server());
            for (int z : DEMOLITION_SITES) {
                ctx.place(ItemAbilityScenarios.site(ctx, z), Blocks.TNT.defaultBlockState());
            }
            final AdvancedConfig advanced = McMMOMod.getAdvancedConfig();
            int cutRank = 0;
            for (int rank = 1; rank <= RankUtils.getHighestRank(SubSkillType.MINING_BLAST_MINING); rank++) {
                if (advanced.getBlastDamageDecrease(rank) > 0.0D) {
                    cutRank = rank;
                    break;
                }
            }
            require(cutRank >= 2, "advanced.yml cuts blast damage from Blast Mining rank " + cutRank + ": no rank below "
                    + "it to compare with");
            require(advanced.getBlastRadiusModifier(cutRank - 1) == advanced.getBlastRadiusModifier(cutRank),
                    "Blast Mining ranks " + (cutRank - 1) + " and " + cutRank + " blast at different powers");
            levels[1] = RankUtils.getRankUnlockLevel(SubSkillType.MINING_BLAST_MINING, cutRank);
            levels[0] = levels[1] - 1;
            require(ItemAbilityScenarios.unlock(SubSkillType.MINING_DEMOLITIONS_EXPERTISE) <= levels[0],
                    "Demolitions Expertise unlocks above level " + levels[0]);
            Rolls.set(Rolls.Mode.OFF);
        }));
        steps.add(ItemAbilityScenarios.holding("the pickaxe", Items.IRON_PICKAXE));
        for (int i = 0; i < 2; i++) {
            final int blast = i;
            final int z = DEMOLITION_SITES[i];
            final String what = blast == 0 ? "(1) one level below the cut" : "(2) at the cut";
            if (blast == 1) {
                steps.add(Abilities.cooldownPassed(BLAST));
            }
            steps.add(Step.server(what + ": Mining, full health, " + DEMOLITION_DISTANCE + " blocks short of the TNT",
                    ctx -> {
                        ctx.setLevel(PrimarySkillType.MINING, levels[blast]);
                        ctx.player().setHealth(ctx.player().getMaxHealth());
                        final BlockPos stand = ctx.at(0, 0, z - DEMOLITION_DISTANCE);
                        ctx.player().connection.teleport(stand.getX() + 0.5D, stand.getY(), stand.getZ() + 0.5D, 0.0F,
                                0.0F);
                    }));
            steps.add(Step.untilClient(what + ": the client is there", c -> c.minecraft().player != null
                    && c.minecraft().player.position().distanceToSqr(Vec3.atBottomCenterOf(c.at(0, 0,
                    z - DEMOLITION_DISTANCE))) < 0.01D, 40, Verdict.Kind.INCONCLUSIVE));
            steps.add(Travel.letGo());
            steps.add(Step.waitTicks(5));
            steps.add(Step.server(what + ": the damage restated", ctx -> {
                final BlockPos tnt = ItemAbilityScenarios.site(ctx, z);
                final float seen = exposure(ctx, tnt, ctx.player());
                // Standing; the press is made crouched, a lower box. In the open field both see the whole blast.
                require(seen == 1.0F, what + ": the blast sees " + seen + " of the player, not all of them");
                final double[] raw = damageRange(tnt, ctx.player().position(), power(ctx), seen);
                final int rank = RankUtils.getRank(ctx.mmo(), SubSkillType.MINING_BLAST_MINING);
                final double cut = McMMOMod.getAdvancedConfig().getBlastDamageDecrease(rank);
                expected[blast] = new double[] {raw[0] * (100.0D - cut) / 100.0D, raw[1] * (100.0D - cut) / 100.0D};
                health[0] = ctx.player().getHealth();
                require(raw[0] > 0.0D && raw[1] < health[0] - 1.0F, what + ": a blast of " + show(raw) + " is not a measurable, "
                        + "survivable hit at " + health[0] + " health");
                ctx.note(what + ": Mining " + levels[blast] + ", rank " + rank + ", vanilla " + show(raw) + ", cut "
                        + cut + " %, restated " + show(expected[blast]));
            }));
            steps.add(ItemAbilityScenarios.detonate(what, z, presses[blast]));
            steps.add(Step.server(what + ": the player lost the restated damage", ctx -> {
                check(!ctx.level().getBlockState(ItemAbilityScenarios.site(ctx, z)).is(Blocks.TNT), what + ": the "
                        + "press did not detonate the TNT");
                final double lost = health[0] - ctx.player().getHealth();
                check(inside(lost, expected[blast]), what + ": the player's own charge took " + lost + " health, "
                        + "outside the restated " + show(expected[blast]));
                ctx.note(what + ": lost " + lost);
            }));
            // Out of the hurt cooldown before the next blast.
            steps.add(Step.waitTicks(12));
        }
        steps.add(Abilities.settle());
        return new Scenario("mining.demolitions_expertise", "one level below the cut, the same blast takes vanilla's "
                + "full damage", 20 * 150, steps);
    }

    // --- Blast Mining's flint and steel ---------------------------------------------------------------------------

    /** The TNT beside the player, within reach, off the aim along +z. */
    private static BlockPos nearTnt(ScenarioContext ctx) {
        return ctx.at(1, 0, 1);
    }

    private static boolean fireAround(ScenarioContext ctx, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            final BlockState state = ctx.level().getBlockState(pos.relative(direction));
            if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Blast Mining's other detonator (E-M8): the default {@code Detonator_Name} is flint and steel. At Blast Mining's
     * unlock, sneaking: a use-on the TNT within reach is refused (legacy's "don't light it at your feet": no fire, not
     * primed, the flint and steel unused, no cooldown); upright, the same use-on lights it the vanilla way; sneaking,
     * a press aimed at a TNT beyond reach detonates it.
     */
    static Scenario flintAndSteel() {
        final ItemAbilityScenarios.Press press = new ItemAbilityScenarios.Press();
        return new Scenario("mining.blast_mining.flint_and_steel", "upright, the same use-on lights the TNT the vanilla "
                + "way", List.of(
                Step.server("set up: a TNT beside the player and one far off, flint and steel, Mining at Blast Mining's "
                        + "unlock, rolls OFF", ctx -> {
                    Travel.clearRunway(ctx);
                    Mobs.clear(ctx);
                    require("FLINT_AND_STEEL".equalsIgnoreCase(McMMOMod.getGeneralConfig().getDetonatorItemName()),
                            "config.yml's Detonator_Name is " + McMMOMod.getGeneralConfig().getDetonatorItemName()
                                    + ", not flint and steel");
                    ctx.place(nearTnt(ctx), Blocks.TNT.defaultBlockState());
                    ctx.place(ItemAbilityScenarios.site(ctx, FAR_TNT), Blocks.TNT.defaultBlockState());
                    ctx.setLevel(PrimarySkillType.MINING, ItemAbilityScenarios.unlock(SubSkillType.MINING_BLAST_MINING));
                    Rolls.set(Rolls.Mode.OFF);
                }),
                ItemAbilityScenarios.holding("flint and steel", Items.FLINT_AND_STEEL),
                Abilities.withShift("(1) sneaking", Actions.useItemOn("(1) sneaking, use-on the TNT beside the player",
                        BlastAndLeafScenarios::nearTnt, Direction.UP)),
                Step.waitTicks(5),
                Step.server("(1) refused: the TNT stands, unlit, no fire, the flint and steel unused", ctx -> {
                    final BlockPos tnt = nearTnt(ctx);
                    check(!fireAround(ctx, tnt), "(1) a sneaking use-on with the detonator set fire beside the TNT");
                    check(primedNear(ctx, tnt).isEmpty(), "(1) a sneaking use-on with the detonator lit the TNT at the "
                            + "player's feet");
                    check(ctx.level().getBlockState(tnt).is(Blocks.TNT), "(1) the TNT beside the player is gone");
                    check(ctx.mainHand().is(Items.FLINT_AND_STEEL) && ctx.mainHand().getDamageValue() == 0, "(1) the "
                            + "refused use-on wore the flint and steel (" + ctx.mainHand() + ")");
                    check(!ctx.mmo().isAbilityOnCooldown(BLAST), "(1) the refused use-on started Blast Mining's "
                            + "cooldown");
                }),
                Abilities.letGoOfShift(),
                Actions.useItemOn("(2) upright, use-on the TNT beside the player", BlastAndLeafScenarios::nearTnt,
                        Direction.UP),
                Step.untilServer("(2) the upright use-on lit it", ctx -> !primedNear(ctx, nearTnt(ctx)).isEmpty(), 20,
                        Verdict.Kind.FAIL),
                Step.server("(2) put out", ctx -> primedNear(ctx, nearTnt(ctx)).forEach(Entity::discard)),
                ItemAbilityScenarios.detonate("(3) sneaking, aimed at the TNT far off", FAR_TNT, press),
                Step.server("(3) detonated", ctx -> {
                    check(!ctx.level().getBlockState(ItemAbilityScenarios.site(ctx, FAR_TNT)).is(Blocks.TNT), "(3) a "
                            + "sneaking press with flint and steel did not detonate the TNT far off");
                    check(ctx.mmo().isAbilityOnCooldown(BLAST), "(3) the detonation started no cooldown");
                }),
                Abilities.settle()));
    }

    // --- Leaf Blower ----------------------------------------------------------------------------------------------

    /** Persistent oak leaves in front of the player at head height. */
    private static BlockPos leaf(ScenarioContext ctx) {
        return ctx.at(2, 1, 0);
    }

    private static BlockState persistentLeaves() {
        return Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
    }

    /**
     * Leaf Blower (E1, measured): with an axe, one strike (START_DESTROY) on leaves breaks them outright at the unlock,
     * as a player's break (the break forward runs); one level below, the same strike, aborted at once, leaves them
     * standing (an axe needs several ticks on leaves).
     */
    static Scenario leafBlower() {
        final int[] unlock = new int[1];
        final int[] breaks = new int[1];
        return new Scenario("woodcutting.leaf_blower", "one level below the unlock the same strike leaves the leaves "
                + "standing", List.of(
                Step.server("set up: oak leaves, an iron axe, Woodcutting one below Leaf Blower's unlock, rolls OFF",
                        ctx -> {
                    Travel.clearRunway(ctx);
                    Mobs.clear(ctx);
                    ctx.place(leaf(ctx), persistentLeaves());
                    unlock[0] = ItemAbilityScenarios.unlock(SubSkillType.WOODCUTTING_LEAF_BLOWER);
                    ctx.setLevel(PrimarySkillType.WOODCUTTING, unlock[0] - 1);
                    Rolls.set(Rolls.Mode.OFF);
                }),
                ItemAbilityScenarios.holding("the axe", Items.IRON_AXE),
                Step.server("(1) an axe needs more than one tick on the leaves", ctx -> require(ctx.level()
                        .getBlockState(leaf(ctx)).getDestroyProgress(ctx.player(), ctx.level(), leaf(ctx)) < 1.0F,
                        "an iron axe breaks oak leaves in one tick by itself")),
                Actions.strike("(1) one below the unlock", BlastAndLeafScenarios::leaf, Direction.WEST),
                Step.waitTicks(3),
                Step.server("(1) the leaves stand", ctx -> check(ctx.level().getBlockState(leaf(ctx))
                        .is(Blocks.OAK_LEAVES), "(1) a strike one level below Leaf Blower's unlock broke the leaves")),
                Step.server("(2) at the unlock", ctx -> {
                    ctx.setLevel(PrimarySkillType.WOODCUTTING, unlock[0]);
                    breaks[0] = ctx.forwards("afterBlockBreak");
                }),
                Actions.strike("(2) at the unlock", BlastAndLeafScenarios::leaf, Direction.WEST),
                Step.waitTicks(3),
                Step.server("(2) the strike broke them, as a player's break", ctx -> {
                    check(!ctx.level().getBlockState(leaf(ctx)).is(Blocks.OAK_LEAVES), "(2) a strike at Leaf Blower's "
                            + "unlock left the leaves standing");
                    check(ctx.forwards("afterBlockBreak") > breaks[0], "(2) the leaves are gone but no player break "
                            + "ran (the break forward never moved)");
                }),
                Abilities.settle()));
    }

    // --- Knock on Wood --------------------------------------------------------------------------------------------

    private static BlockPos trunk(ScenarioContext ctx, int dz, int y) {
        return ctx.at(TRUNK_X, y, dz);
    }

    /** The crown: Tree Feller's ring at every height from 2 to the top log's, and the block above the top log. */
    private static List<BlockPos> crown(ScenarioContext ctx, int dz) {
        final List<BlockPos> crown = new ArrayList<>();
        for (int y = 2; y <= TRUNK_LOGS; y++) {
            for (int[] offset : RING) {
                crown.add(trunk(ctx, dz, y).offset(offset[0], 0, offset[1]));
            }
        }
        crown.add(trunk(ctx, dz, TRUNK_LOGS));
        return crown;
    }

    /** Every tree, and the player's column beside them: what the fells may drop or spawn. */
    private static AABB treeBox(ScenarioContext ctx) {
        return new AABB(Vec3.atCenterOf(trunk(ctx, TREES[0], 3)), Vec3.atCenterOf(trunk(ctx, TREES[TREES.length - 1],
                3))).inflate(TREE_BOX_RADIUS);
    }

    private static int countInBox(ScenarioContext ctx, Item item) {
        int count = 0;
        for (ItemEntity entity : ctx.level().getEntitiesOfClass(ItemEntity.class, treeBox(ctx))) {
            if (entity.getItem().is(item)) {
                count += entity.getItem().getCount();
            }
        }
        final Inventory inventory = ctx.player().getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(item)) {
                count += inventory.getItem(slot).getCount();
            }
        }
        return count;
    }

    private static ItemStack fortuneAxe(ScenarioContext ctx) {
        final ItemStack axe = new ItemStack(Items.IRON_AXE);
        axe.enchant(ctx.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.FORTUNE), 3);
        return axe;
    }

    /** One tree's expectation: the level, the rolls, and what its leaves must give. */
    private record Tree(String what, int rank, Rolls.Mode rolls, boolean saplingsOnly, boolean orbs) {
    }

    /**
     * Knock on Wood (E1, measured; E-M6): in Tree Feller a felled leaf keeps its loot on a 24 % roll; when the roll
     * fails, rank 1 still drops the leaf's saplings, and rank 2 adds an XP orb roll. Four 6-log oaks with 101 leaves
     * each, an iron axe with Fortune III (vanilla's oak sapling chance 10 %, so 101 leaves drop none 1 time in 40000):
     * (1) one level below rank 1, rolls OFF: the leaves drop nothing; (2) rank 1, rolls OFF: saplings and nothing else
     * of the leaves' loot; (3) rank 1, rolls ON: no XP orb (rank 2's); (4) rank 2, rolls ON: XP orbs.
     */
    static Scenario knockOnWood() {
        final List<Step> steps = new ArrayList<>();
        final int[] xp = new int[1];
        final List<Tree> trees = List.of(
                new Tree("(1) one below rank 1, rolls OFF", 0, Rolls.Mode.OFF, false, false),
                new Tree("(2) rank 1, rolls OFF", 1, Rolls.Mode.OFF, true, false),
                new Tree("(3) rank 1, rolls ON", 1, Rolls.Mode.ON, false, false),
                new Tree("(4) rank 2, rolls ON", 2, Rolls.Mode.ON, false, true));
        steps.add(Step.server("set up: four oaks, each " + TRUNK_LOGS + " logs and a full crown", ctx -> {
            Travel.clearRunway(ctx);
            Mobs.clear(ctx);
            require(McMMOMod.getAdvancedConfig().isKnockOnWoodXPOrbEnabled(), "advanced.yml switches Knock on Wood's "
                    + "XP orbs off");
            require(RankUtils.getHighestRank(SubSkillType.WOODCUTTING_KNOCK_ON_WOOD) >= 2, "Knock on Wood has no "
                    + "rank 2");
            require(Abilities.unlock(FELLER) < RankUtils.getRankUnlockLevel(SubSkillType.WOODCUTTING_KNOCK_ON_WOOD, 1)
                    - 1, "Tree Feller unlocks above Knock on Wood's rank 1");
            final BlockState leaves = persistentLeaves();
            for (int dz : TREES) {
                for (int y = 0; y < TRUNK_LOGS; y++) {
                    ctx.place(trunk(ctx, dz, y), Blocks.OAK_LOG.defaultBlockState());
                }
                for (BlockPos pos : crown(ctx, dz)) {
                    ctx.place(pos, leaves);
                }
            }
        }));
        for (int i = 0; i < trees.size(); i++) {
            final Tree tree = trees.get(i);
            final int dz = TREES[i];
            steps.add(Step.server(tree.what() + ": the level, the rolls, a fresh Fortune III axe, the player beside the "
                    + "trunk", ctx -> {
                for (Entity entity : ctx.level().getEntities((Entity) null, treeBox(ctx),
                        e -> e instanceof ItemEntity || e instanceof ExperienceOrb)) {
                    entity.discard();
                }
                ctx.player().getInventory().clearContent();
                ctx.holdInMainHand(fortuneAxe(ctx));
                final int level = tree.rank() == 0
                        ? RankUtils.getRankUnlockLevel(SubSkillType.WOODCUTTING_KNOCK_ON_WOOD, 1) - 1
                        : RankUtils.getRankUnlockLevel(SubSkillType.WOODCUTTING_KNOCK_ON_WOOD, tree.rank());
                final int raw = McMMOMod.getExperienceConfig().getXp(PrimarySkillType.WOODCUTTING, "Oak_Log");
                final float gain = BlockSweeps.scaledXp(PrimarySkillType.WOODCUTTING, 2.0D * TRUNK_LOGS * raw);
                require(Abilities.levelHolding(ctx, PrimarySkillType.WOODCUTTING, level, gain) == level, tree.what()
                        + ": the fell's XP would complete Woodcutting " + level + " and change the rank mid-fell");
                Rolls.set(tree.rolls());
                xp[0] = ctx.player().totalExperience;
                final BlockPos stand = ctx.at(0, 0, dz);
                ctx.player().connection.teleport(stand.getX() + 0.5D, stand.getY(), stand.getZ() + 0.5D, -90.0F,
                        0.0F);
            }));
            steps.add(Step.untilClient(tree.what() + ": the client is beside the trunk", c -> c.minecraft().player
                    != null && c.minecraft().player.position().distanceToSqr(Vec3.atBottomCenterOf(c.at(0, 0, dz)))
                    < 0.01D && c.minecraft().player.getMainHandItem().is(Items.IRON_AXE), 40,
                    Verdict.Kind.INCONCLUSIVE));
            steps.add(Travel.letGo());
            steps.add(Abilities.readies(tree.what() + ": ready the axe on the grass", c -> c.at(0, -1, dz + 1),
                    Direction.UP, ToolType.AXE));
            steps.add(Actions.breakBlock(tree.what() + ": break the bottom log", c -> trunk(c, dz, 0), Direction.WEST));
            steps.add(Step.waitTicks(2));
            steps.add(Step.server(tree.what() + ": the leaves", ctx -> {
                check(ctx.mmo().getAbilityMode(FELLER), tree.what() + ": the readied break did not turn Tree Feller on");
                int standing = 0;
                for (BlockPos pos : crown(ctx, dz)) {
                    if (ctx.level().getBlockState(pos).is(Blocks.OAK_LEAVES)) {
                        standing++;
                    }
                }
                check(standing == 0, tree.what() + ": Tree Feller left " + standing + " of the crown's leaves");
                final int saplings = countInBox(ctx, Items.OAK_SAPLING);
                final int sticks = countInBox(ctx, Items.STICK);
                final int apples = countInBox(ctx, Items.APPLE);
                final int orbs = ctx.level().getEntitiesOfClass(ExperienceOrb.class, treeBox(ctx)).size();
                final int picked = ctx.player().totalExperience - xp[0];
                final String seen = saplings + " saplings, " + sticks + " sticks, " + apples + " apples, " + orbs
                        + " XP orbs on the ground, " + picked + " XP picked up";
                ctx.note(tree.what() + ": " + seen);
                if (tree.rolls() == Rolls.Mode.OFF) {
                    check(sticks == 0 && apples == 0, tree.what() + ": with the leaf roll OFF the leaves dropped their "
                            + "loot: " + seen);
                    if (tree.saplingsOnly()) {
                        check(saplings > 0, tree.what() + ": Knock on Wood dropped no sapling from "
                                + crown(ctx, dz).size() + " leaves: " + seen);
                    } else {
                        check(saplings == 0, tree.what() + ": below Knock on Wood the leaves dropped saplings: "
                                + seen);
                    }
                }
                if (tree.orbs()) {
                    check(orbs > 0 || picked > 0, tree.what() + ": Knock on Wood's rank 2 roll ON spawned no XP orb: "
                            + seen);
                } else {
                    check(orbs == 0 && picked == 0, tree.what() + ": XP orbs below Knock on Wood's rank 2 or with the "
                            + "roll OFF: " + seen);
                }
            }));
            steps.add(Abilities.ends(FELLER));
            steps.add(Abilities.cooldownPassed(FELLER));
        }
        steps.add(Step.server("rolls back to natural", ctx -> Rolls.set(Rolls.Mode.NATURAL)));
        steps.add(Abilities.settle());
        return new Scenario("woodcutting.knock_on_wood", "one level below rank 1 the same fell's leaves drop nothing; "
                + "rank 1 spawns no XP orb", 20 * 240, steps);
    }
}
