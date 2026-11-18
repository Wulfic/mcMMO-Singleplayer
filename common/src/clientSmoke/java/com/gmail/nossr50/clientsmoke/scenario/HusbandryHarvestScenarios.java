package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.datatypes.treasure.HusbandryTreasure;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.ItemSpecBuilder;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Husbandry's harvest family (TODO.md §87.E4b): Bountiful Harvest, Beekeeper, Hidden Bounty and Brood, on harvests the
 * client makes itself (interact and use-on packets, a thrown egg). Every chance, level and treasure is restated from
 * the loaded advanced.yml, skillranks.yml and treasures.yml; every draw is placed by its position in the harvest's
 * roll order (E4b-M4) and the number of forced draws is asserted, so a roll that moved or vanished fails. Vanilla's
 * yields are read from a no-bonus round of the same harvest, never restated.
 *
 * <p>Under the unhooked control the harvest hooks, the tool saves, Beekeeper's calm and Brood's two rolls are cut
 * ({@code ControlHusbandryProbeMixin}), so every scenario has a half that must FAIL there.
 */
public final class HusbandryHarvestScenarios {

    private static final double E = Rolls.BOUNDARY;
    private static final double MIN = Double.MIN_VALUE;
    private static final double MISS = 1.0D;
    private static final int TIMEOUT_TICKS = 20 * 60 * 6;
    private static final int EGG_TIMEOUT_TICKS = 100;
    /** Long enough for the client's first use; one egg in hand, so a held key cannot throw a second. */
    private static final int EGG_HOLD_TICKS = 6;
    /** How long the server gets to take the egg out of the hand after a throw, and how many throws are tried. */
    private static final int EGG_SETTLE_TICKS = 5;
    private static final int EGG_THROWS = 3;
    /** Down and ahead: the egg lands a block or two in front of the player. */
    private static final float EGG_PITCH = 60.0F;
    private static final double COUNT_RADIUS = 12.0D;
    /** How far a failed egg round looks for its egg and for chickens, to tell a missing hatch from one out of reach. */
    private static final double WIDE_RADIUS = 48.0D;

    /**
     * While set, {@code BroodProbeMixin} hands mcMMO a missed roll in place of vanilla's own 1-in-8 and 1-in-32, so
     * a hatch, and four chicks, can only be Brood's. Server thread writes and reads.
     */
    private static volatile boolean pinVanillaEgg;

    private HusbandryHarvestScenarios() {
    }

    static List<Scenario> all() {
        return List.of(bountifulHarvest(), bountifulHarvestRate(), beekeeper(), hiddenBounty(), hiddenBountyRate(),
                brood(), broodRate());
    }

    /** The roll mcMMO's egg hooks see: vanilla's, or a miss while a Brood round pins it. */
    public static int vanillaEggRoll(int roll) {
        return pinVanillaEgg ? 1 : roll;
    }

    private static ExperienceConfig experience() {
        return McMMOMod.getExperienceConfig();
    }

    private static AdvancedConfig advanced() {
        return McMMOMod.getAdvancedConfig();
    }

    private static int unlock(SubSkillType subSkill) {
        return Anvils.unlockLevel(subSkill, 1);
    }

    private static int maxLevel(SubSkillType subSkill) {
        return advanced().getMaxBonusLevel(subSkill);
    }

    /** A second chance of {@code subSkill}'s, in percent at its maximum, scaled to {@code level} as a fraction. */
    private static double scaledPercent(double maxPercent, SubSkillType subSkill, int level) {
        if (level < unlock(subSkill) || maxPercent <= 0.0D) {
            return 0.0D;
        }
        final int max = maxLevel(subSkill);
        return Math.min(100.0D, max <= 0 ? maxPercent : maxPercent * Math.min(1.0D, (double) level / max)) / 100.0D;
    }

    private static Consumer<ScenarioContext> sequence(double... draws) {
        return ctx -> Rolls.sequence(MISS, draws);
    }

    private static Consumer<ScenarioContext> mode(Rolls.Mode mode) {
        return ctx -> Rolls.set(mode);
    }

    // --- one harvest by the client -----------------------------------------------------------------------------------

    /**
     * A harvest verb: what the client holds, what it harvests, and what vanilla hands over. Ids, resolved on the
     * server when a round runs: building the registry list must not touch {@code Items} before Minecraft bootstraps.
     */
    private enum Verb {
        SHEAR("snow golem", "snow_golem", "shears", "carved_pumpkin", true),
        HIVE_SHEARS("full hive", null, "shears", "honeycomb", true),
        HIVE_BOTTLE("full hive", null, "glass_bottle", "honey_bottle", false),
        BRUSH("armadillo", "armadillo", "brush", "armadillo_scute", true),
        MILK("cow", "cow", "bucket", "milk_bucket", false),
        STEW("mooshroom", "mooshroom", "bowl", "mushroom_stew", false);

        private final String what;
        private final String creature;
        private final String tool;
        private final String yieldId;
        private final boolean wears;

        Verb(String what, String creature, String tool, String yieldId, boolean wears) {
            this.what = what;
            this.creature = creature;
            this.tool = tool;
            this.yieldId = yieldId;
            this.wears = wears;
        }

        Item yield() {
            return HusbandryScenarios.item(yieldId);
        }

        String label() {
            return "a " + what + ", " + tool.replace('_', ' ');
        }
    }

    /** What one harvest did: the yield it handed over, the tool's damage after it, the forced draws, the XP before. */
    private record Outcome(int yield, int toolDamage, int draws, Map<PrimarySkillType, String> before) {
    }

    /**
     * One harvest by the client at Husbandry {@code level}: a fresh target (a no-AI creature in front, or a full hive
     * facing the player), a fresh tool, {@code draws} placed after everything else is set, the client's own interact
     * or use-on packet, then {@code score}. Vanilla must have handed over something (else INCONCLUSIVE: vanilla's part).
     */
    private static Step harvest(String name, Verb verb, int level, Consumer<ScenarioContext> draws,
            BiConsumer<ScenarioContext, Outcome> score) {
        final LivingEntity[] creature = new LivingEntity[1];
        final int[] before = new int[2];
        final Map<PrimarySkillType, String> skills = new EnumMap<>(PrimarySkillType.class);
        return Step.sequence(name, List.of(
                Step.server(name + ": " + verb.label() + ", Husbandry " + level, ctx -> {
                    Husbandry.home(ctx);
                    Mobs.clear(ctx);
                    if (verb.creature == null) {
                        ctx.place(HusbandryScenarios.hivePos(ctx), fullHive());
                    } else {
                        creature[0] = Mobs.spawn(ctx, Mobs.type(verb.creature), EntitySpawnReason.NATURAL);
                    }
                    ctx.setLevel(PrimarySkillType.HUSBANDRY, level);
                    ctx.holdInMainHand(new ItemStack(HusbandryScenarios.item(verb.tool)));
                    before[0] = ctx.countItems(verb.yield(), ctx.origin(), COUNT_RADIUS);
                    skills.clear();
                    skills.putAll(ctx.skillSnapshot());
                    draws.accept(ctx);
                    before[1] = Rolls.forcedDraws();
                }),
                Step.atArena("the client is at the arena"),
                verb.creature == null
                        ? Actions.useItemOn("use the " + verb.tool + " on the hive", HusbandryScenarios::hivePos,
                                Direction.WEST)
                        : Actions.interact("right-click the " + verb.what, ctx -> creature[0]),
                Step.server(name + ": score", ctx -> {
                    final int drawn = Rolls.forcedDraws() - before[1];
                    Rolls.set(Rolls.Mode.NATURAL);
                    final Outcome outcome = new Outcome(ctx.countItems(verb.yield(), ctx.origin(), COUNT_RADIUS)
                            - before[0], ctx.mainHand().getDamageValue(), drawn, Map.copyOf(skills));
                    // Cleared after the score: a find dropped at the player's feet (a full inventory) is counted first.
                    try {
                        require(outcome.yield() > 0, name + ": vanilla handed over no " + verb.yieldId + " for "
                                + verb.label());
                        score.accept(ctx, outcome);
                    } finally {
                        cleanUp(ctx);
                    }
                })));
    }

    private static net.minecraft.world.level.block.state.BlockState fullHive() {
        return Blocks.BEEHIVE.defaultBlockState().setValue(BeehiveBlock.FACING, Direction.WEST)
                .setValue(BeehiveBlock.HONEY_LEVEL, BeehiveBlock.MAX_HONEY_LEVELS);
    }

    private static void cleanUp(ScenarioContext ctx) {
        ctx.level().setBlockAndUpdate(HusbandryScenarios.hivePos(ctx), Blocks.AIR.defaultBlockState());
        Mobs.clear(ctx);
    }

    /** The no-bonus round's yield of {@code verb}, remembered under {@code key}; and its draws and tool. */
    private static BiConsumer<ScenarioContext, Outcome> base(String key, Verb verb, int drawCount) {
        return (ctx, outcome) -> {
            ctx.remember(key, outcome.yield());
            draws(key + " (no bonus)", outcome, drawCount);
            if (verb.wears) {
                check(outcome.toolDamage() > 0, key + ": every save rolled 1.0, and the " + verb.tool + " took no "
                        + "damage");
            }
            ctx.note(key + ": vanilla yields " + outcome.yield() + " " + verb.yieldId);
        };
    }

    /** The harvest yielded {@code helpings} x the remembered base (1 + bonus helpings), the tool as {@code worn}. */
    private static BiConsumer<ScenarioContext, Outcome> yields(String name, String key, int helpings, Verb verb,
            Boolean worn, int drawCount) {
        return (ctx, outcome) -> {
            final int base = ctx.recallInt(key);
            draws(name, outcome, drawCount);
            check(outcome.yield() == base * helpings, name + ": " + verb.label() + " yielded " + outcome.yield() + " "
                    + verb.yieldId + "; vanilla's " + base + " x " + helpings + " due");
            if (worn != null && verb.wears) {
                check((outcome.toolDamage() > 0) == worn, name + ": the " + verb.tool + " took " + outcome.toolDamage()
                        + " damage; " + (worn ? "vanilla's" : "none") + " due");
            }
        };
    }

    private static void draws(String name, Outcome outcome, int due) {
        check(outcome.draws() == due, name + ": the harvest drew " + outcome.draws() + " forced rolls, " + due + " due");
    }

    // --- Bountiful Harvest (E4-M5, ruling 21) ------------------------------------------------------------------------

    private static int maxBountiful() {
        return maxLevel(SubSkillType.HUSBANDRY_BOUNTIFUL_HARVEST);
    }

    /**
     * Each verb at Bountiful Harvest's maximum: all draws 1.0 reads vanilla's yield; the bonus roll won (every other
     * draw missed, the save won where a tool wears) yields twice it and spares the tool. A snow golem sheared below
     * the unlock under rolls ON yields vanilla's and wears the shears.
     */
    static Scenario bountifulHarvest() {
        final List<Step> rounds = new ArrayList<>();
        return new Scenario("husbandry.bountiful_harvest", "every draw at 1.0, and Husbandry below the unlock under "
                + "rolls ON, yield vanilla's helping and wear the tool", TIMEOUT_TICKS, List.of(
                Step.server("the rounds advanced.yml implies", ctx -> {
                    BlockSweeps.requireUnthrottledXp();
                    final int max = maxBountiful();
                    final int below = unlock(SubSkillType.HUSBANDRY_BOUNTIFUL_HARVEST) - 1;
                    // Roll order (E4b-M4). Shear: Hidden Bounty, Bountiful, save. Hive: Bountiful, Beekeeper, Hidden
                    // Bounty (+ save with shears). Brush: Bountiful, Hidden Bounty, save. Milk: Bountiful, Hidden Bounty.
                    rounds.add(harvest("shear, no bonus", Verb.SHEAR, max, mode(Rolls.Mode.OFF),
                            base("bountiful.shear", Verb.SHEAR, 3)));
                    rounds.add(harvest("shear, bonus won", Verb.SHEAR, max, sequence(MISS, MIN, MIN),
                            yields("shear, bonus won", "bountiful.shear", 2, Verb.SHEAR, false, 3)));
                    rounds.add(harvest("shear below the unlock, rolls ON", Verb.SHEAR, below, mode(Rolls.Mode.ON),
                            yields("shear at Husbandry " + below, "bountiful.shear", 1, Verb.SHEAR, true, 0)));
                    for (Verb hive : List.of(Verb.HIVE_SHEARS, Verb.HIVE_BOTTLE)) {
                        final int count = hive.wears ? 4 : 3;
                        final String key = "bountiful." + hive.name();
                        rounds.add(harvest(hive.label() + ", no bonus", hive, max, mode(Rolls.Mode.OFF),
                                base(key, hive, count)));
                        rounds.add(harvest(hive.label() + ", bonus won", hive, max, sequence(MIN),
                                yields(hive.label() + ", bonus won", key, 2, hive, true, count)));
                    }
                    rounds.add(harvest("brush, no bonus", Verb.BRUSH, max, mode(Rolls.Mode.OFF),
                            base("bountiful.brush", Verb.BRUSH, 3)));
                    rounds.add(harvest("brush, bonus won", Verb.BRUSH, max, sequence(MIN, MISS, MIN),
                            yields("brush, bonus won", "bountiful.brush", 2, Verb.BRUSH, false, 3)));
                    for (Verb milk : List.of(Verb.MILK, Verb.STEW)) {
                        final String key = "bountiful." + milk.name();
                        rounds.add(harvest(milk.label() + ", no bonus", milk, max, mode(Rolls.Mode.OFF),
                                base(key, milk, 2)));
                        rounds.add(harvest(milk.label() + ", bonus won", milk, max, sequence(MIN),
                                yields(milk.label() + ", bonus won", key, 2, milk, null, 2)));
                    }
                }),
                Step.each("harvest", ctx -> rounds, Step::what, step -> step)));
    }

    /**
     * The snow golem at Bountiful Harvest's maximum: a bonus draw just below advanced.yml's ChanceMax and a save draw
     * just below DurabilitySaveChanceMax yield twice and spare the shears; both just above yield once and wear them.
     */
    static Scenario bountifulHarvestRate() {
        final List<Step> rounds = new ArrayList<>();
        return new Scenario("husbandry.bountiful_harvest.rate", "draws just above both configured chances yield "
                + "vanilla's helping and wear the shears", TIMEOUT_TICKS, List.of(
                Step.server("the boundaries advanced.yml implies", ctx -> {
                    final int max = maxBountiful();
                    final double bonus = BlockSweeps.configuredChance(SubSkillType.HUSBANDRY_BOUNTIFUL_HARVEST, max);
                    final double save = scaledPercent(advanced().getBountifulHarvestDurabilitySaveChance(),
                            SubSkillType.HUSBANDRY_BOUNTIFUL_HARVEST, max);
                    require(bonus - E > 0.0D && bonus + E < 1.0D && save - E > 0.0D && save + E < 1.0D,
                            "Bountiful Harvest's chances " + bonus + " / " + save + " have no room");
                    rounds.add(harvest("shear, no bonus", Verb.SHEAR, max, mode(Rolls.Mode.OFF),
                            base("rate.shear", Verb.SHEAR, 3)));
                    rounds.add(harvest("just below " + bonus + " and " + save, Verb.SHEAR, max,
                            sequence(MISS, bonus - E, save - E),
                            yields("just below " + bonus + " and " + save, "rate.shear", 2, Verb.SHEAR, false, 3)));
                    rounds.add(harvest("just above " + bonus + " and " + save, Verb.SHEAR, max,
                            sequence(MISS, bonus + E, save + E),
                            yields("just above " + bonus + " and " + save, "rate.shear", 1, Verb.SHEAR, true, 3)));
                }),
                Step.each("harvest", ctx -> rounds, Step::what, step -> step)));
    }

    // --- Beekeeper (E4-M6) -------------------------------------------------------------------------------------------

    /**
     * A full hive holding a bee, no campfire, robbed with a bottle: one level below Beekeeper's unlock vanilla takes its
     * unsheltered branch and drives the bee out (EMERGENCY); at the unlock it takes the sheltered one, the campfire
     * branch Beekeeper answers, and the bee stays in. Which branch ran is read off the hive, not off the bees' anger: on
     * the arena's peaceful no bee keeps a target, the released one included (measured, smoke 2). At the maximum,
     * Beekeeper's own roll adds one helping, and stacks with Bountiful Harvest's.
     */
    static Scenario beekeeper() {
        final List<Step> rounds = new ArrayList<>();
        return new Scenario("husbandry.beekeeper", "one level below the unlock the hive's bee is driven out, and a "
                + "missed Beekeeper roll adds nothing", TIMEOUT_TICKS, List.of(
                Step.server("the rounds the ladder implies", ctx -> {
                    final int unlock = unlock(SubSkillType.HUSBANDRY_BEEKEEPER);
                    final int max = maxLevel(SubSkillType.HUSBANDRY_BEEKEEPER);
                    rounds.add(calmRound(unlock - 1, false));
                    rounds.add(calmRound(unlock, true));
                    final Verb bottle = Verb.HIVE_BOTTLE;
                    rounds.add(harvest("bottle, no bonus", bottle, max, mode(Rolls.Mode.OFF),
                            base("beekeeper.bottle", bottle, 3)));
                    rounds.add(harvest("bottle, Beekeeper won", bottle, max, sequence(MISS, MIN),
                            yields("bottle, Beekeeper won", "beekeeper.bottle", 2, bottle, null, 3)));
                    rounds.add(harvest("bottle, both won", bottle, max, sequence(MIN, MIN),
                            yields("bottle, Bountiful Harvest and Beekeeper won", "beekeeper.bottle", 3, bottle, null,
                                    3)));
                }),
                Step.each("round", ctx -> rounds, Step::what, step -> step)));
    }

    private static Step calmRound(int level, boolean calm) {
        final String name = "Husbandry " + level + (calm ? ", the bee stays in" : ", the bee is driven out");
        return Step.sequence(name, List.of(
                Step.server(name + ": a full hive holding a bee, a bottle", ctx -> {
                    Husbandry.home(ctx);
                    Mobs.clear(ctx);
                    final BlockPos hive = HusbandryScenarios.hivePos(ctx);
                    ctx.place(hive, fullHive());
                    require(ctx.level().getBlockEntity(hive) instanceof BeehiveBlockEntity, "the hive has no block "
                            + "entity");
                    final net.minecraft.world.entity.Entity created = Mobs.type("bee").create(ctx.level(),
                            EntitySpawnReason.NATURAL);
                    require(created instanceof Bee, "this world creates no bee");
                    final Bee inside = (Bee) created;
                    inside.snapTo(hive.getX() + 0.5D, hive.getY(), hive.getZ() + 0.5D, 0.0F, 0.0F);
                    ((BeehiveBlockEntity) ctx.level().getBlockEntity(hive)).addOccupant(inside);
                    require(((BeehiveBlockEntity) ctx.level().getBlockEntity(hive)).getOccupantCount() == 1,
                            "the hive did not take the bee in");
                    ctx.setLevel(PrimarySkillType.HUSBANDRY, level);
                    ctx.holdInMainHand(new ItemStack(Items.GLASS_BOTTLE));
                    Rolls.set(Rolls.Mode.OFF);
                }),
                Step.atArena("the client is at the arena"),
                Actions.useItemOn("rob the hive", HusbandryScenarios::hivePos, Direction.WEST),
                Step.server(name + ": score", ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    final BlockPos hive = HusbandryScenarios.hivePos(ctx);
                    final int honey = ctx.level().getBlockState(hive).getValue(BeehiveBlock.HONEY_LEVEL);
                    final int stayed = ctx.level().getBlockEntity(hive) instanceof BeehiveBlockEntity entity
                            ? entity.getOccupantCount() : -1;
                    final int out = ctx.level().getEntitiesOfClass(Bee.class, around(ctx)).size();
                    cleanUp(ctx);
                    require(honey == 0, name + ": the hive still holds honey level " + honey + ": vanilla did not "
                            + "harvest it");
                    if (calm) {
                        check(stayed == 1 && out == 0, name + ": the hive holds " + stayed + " bee(s) and " + out
                                + " are out; Beekeeper's sheltered harvest keeps the 1 in");
                    } else {
                        check(stayed == 0 && out == 1, name + ": the hive holds " + stayed + " bee(s) and " + out
                                + " are out; with no Beekeeper and no campfire vanilla drives the 1 out");
                    }
                    ctx.note(name + ": " + stayed + " bee(s) left in the hive, " + out + " out");
                })));
    }

    // --- Hidden Bounty (E4-M7) ---------------------------------------------------------------------------------------

    /** The treasure treasures.yml lists for {@code verb} that builds {@code item}. */
    private static HusbandryTreasure treasure(String verb, Item item) {
        for (HusbandryTreasure candidate : McMMOMod.getTreasureConfig().getHusbandryTreasures(verb)) {
            final Optional<ItemStack> built = ItemSpecBuilder.build(candidate.getDrop());
            if (built.isPresent() && built.get().is(item)) {
                return candidate;
            }
        }
        throw new Verdict.Inconclusive("treasures.yml lists no " + item + " for " + verb);
    }

    private static int amount(HusbandryTreasure treasure) {
        return ItemSpecBuilder.build(treasure.getDrop()).map(ItemStack::getCount).orElse(0);
    }

    /**
     * Every Husbandry treasure item arrived in exactly the amounts {@code found} names (others none), and Husbandry
     * gained the verb's price plus each found treasure's XP, both scaled.
     */
    private static BiConsumer<ScenarioContext, Outcome> finds(String name, String verb,
            ToIntFunction<ExperienceConfig> price, Map<Item, Integer> before, List<HusbandryTreasure> found,
            int drawCount) {
        return (ctx, outcome) -> {
            draws(name, outcome, drawCount);
            for (HusbandryTreasure candidate : McMMOMod.getTreasureConfig().getHusbandryTreasures(verb)) {
                final Item item = ItemSpecBuilder.build(candidate.getDrop()).map(ItemStack::getItem).orElseThrow();
                final int arrived = ctx.countItems(item, ctx.origin(), COUNT_RADIUS) - before.getOrDefault(item, 0);
                final int due = found.contains(candidate) ? amount(candidate) : 0;
                check(arrived == due, name + ": " + arrived + " " + item + " arrived, " + due + " due");
            }
            float expected = Husbandry.flatXp(price.applyAsInt(experience()));
            for (HusbandryTreasure treasure : found) {
                expected += Husbandry.flatXp(treasure.getXp());
            }
            Husbandry.scoreSince(ctx, outcome.before(), expected, name);
        };
    }

    /**
     * A harvest scored by {@link #finds}: every treasure item of {@code bountyVerb} counted, then the draws placed.
     * {@code found} names the treasures by item id, resolved on the server when the round scores.
     */
    private static Step bountyRound(String name, Verb verb, String bountyVerb, ToIntFunction<ExperienceConfig> price,
            int level, Consumer<ScenarioContext> draws, List<String> found, int drawCount) {
        final Map<Item, Integer> before = new java.util.HashMap<>();
        return harvest(name, verb, level, ctx -> {
            before.clear();
            for (HusbandryTreasure candidate : McMMOMod.getTreasureConfig().getHusbandryTreasures(bountyVerb)) {
                ItemSpecBuilder.build(candidate.getDrop()).ifPresent(stack ->
                        before.put(stack.getItem(), ctx.countItems(stack.getItem(), ctx.origin(), COUNT_RADIUS)));
            }
            draws.accept(ctx);
        }, (ctx, outcome) -> {
            final List<HusbandryTreasure> treasures = new ArrayList<>();
            for (String id : found) {
                treasures.add(treasure(bountyVerb, HusbandryScenarios.item(id)));
            }
            finds(name, bountyVerb, price, before, treasures, drawCount).accept(ctx, outcome);
        });
    }

    /**
     * A snow golem sheared one level below Hidden Bounty's unlock under rolls ON finds nothing; at the unlock (the main
     * roll and String's won; the name tag's level is not reached, so it draws nothing) two string and String's XP; at
     * the maximum (main and Name Tag won) a name tag; every draw 1.0, nothing. A cow milked at the unlock (Bountiful
     * missed, main and Leather won) gives leather.
     */
    static Scenario hiddenBounty() {
        final List<Step> rounds = new ArrayList<>();
        return new Scenario("husbandry.hidden_bounty", "one level below the unlock, and every draw at 1.0, find "
                + "nothing", TIMEOUT_TICKS, List.of(
                Step.server("the rounds the ladder and treasures.yml imply", ctx -> {
                    BlockSweeps.requireUnthrottledXp();
                    final int unlock = unlock(SubSkillType.HUSBANDRY_HIDDEN_BOUNTY);
                    final int max = maxLevel(SubSkillType.HUSBANDRY_HIDDEN_BOUNTY);
                    final HusbandryTreasure tag = treasure("Shear", Items.NAME_TAG);
                    final HusbandryTreasure string = treasure("Shear", Items.STRING);
                    require(tag.getDropLevel() > unlock && string.getDropLevel() <= unlock && tag.getDropLevel() <= max,
                            "treasures.yml's levels (name tag " + tag.getDropLevel() + ", string "
                                    + string.getDropLevel() + ") no longer split at Hidden Bounty's unlock " + unlock);
                    final ToIntFunction<ExperienceConfig> shear = ExperienceConfig::getHusbandryShearXp;
                    final ToIntFunction<ExperienceConfig> milk = ExperienceConfig::getHusbandryMilkXp;
                    // Shear: Hidden Bounty main, its reached treasures in file order, Bountiful, save (E4b-M4).
                    rounds.add(bountyRound("Husbandry " + (unlock - 1) + ", rolls ON", Verb.SHEAR, "Shear", shear,
                            unlock - 1, mode(Rolls.Mode.ON), List.of(), 2));
                    rounds.add(bountyRound("Husbandry " + unlock + ", main and String won", Verb.SHEAR, "Shear", shear,
                            unlock, sequence(MIN, MIN), List.of("string"), 4));
                    rounds.add(bountyRound("Husbandry " + max + ", main and Name Tag won", Verb.SHEAR, "Shear", shear,
                            max, sequence(MIN, MIN), List.of("name_tag"), 4));
                    rounds.add(bountyRound("Husbandry " + max + ", every draw 1.0", Verb.SHEAR, "Shear", shear, max,
                            mode(Rolls.Mode.OFF), List.of(), 3));
                    // Milk: Bountiful, Hidden Bounty main, its reached treasures.
                    rounds.add(bountyRound("a cow at Husbandry " + unlock + ", main and Leather won", Verb.MILK, "Milk",
                            milk, unlock, sequence(MISS, MIN, MIN), List.of("leather"), 3));
                }),
                Step.each("harvest", ctx -> rounds, Step::what, step -> step)));
    }

    /**
     * A snow golem at Hidden Bounty's maximum: a main draw just below ChanceMax finds the name tag, just above finds
     * nothing in one draw; with the main won, a Name Tag draw just below its Drop_Chance finds it, just above (String
     * missed) finds nothing.
     */
    static Scenario hiddenBountyRate() {
        final List<Step> rounds = new ArrayList<>();
        return new Scenario("husbandry.hidden_bounty.rate", "draws just above the configured chances find nothing",
                TIMEOUT_TICKS, List.of(
                Step.server("the boundaries advanced.yml and treasures.yml imply", ctx -> {
                    final int max = maxLevel(SubSkillType.HUSBANDRY_HIDDEN_BOUNTY);
                    final double main = BlockSweeps.configuredChance(SubSkillType.HUSBANDRY_HIDDEN_BOUNTY, max);
                    final double tag = treasure("Shear", Items.NAME_TAG).getDropChance() / 100.0D;
                    require(main - E > 0.0D && main + E < 1.0D && tag - E > 0.0D && tag + E < 1.0D,
                            "Hidden Bounty's chances " + main + " / " + tag + " have no room");
                    final ToIntFunction<ExperienceConfig> shear = ExperienceConfig::getHusbandryShearXp;
                    rounds.add(bountyRound("main just below " + main, Verb.SHEAR, "Shear", shear, max,
                            sequence(main - E, MIN), List.of("name_tag"), 4));
                    rounds.add(bountyRound("main just above " + main, Verb.SHEAR, "Shear", shear, max,
                            sequence(main + E), List.of(), 3));
                    rounds.add(bountyRound("Name Tag just below " + tag, Verb.SHEAR, "Shear", shear, max,
                            sequence(MIN, tag - E), List.of("name_tag"), 4));
                    rounds.add(bountyRound("Name Tag just above " + tag, Verb.SHEAR, "Shear", shear, max,
                            sequence(MIN, tag + E, MISS), List.of(), 5));
                }),
                Step.each("harvest", ctx -> rounds, Step::what, step -> step)));
    }

    // --- Brood (E4-M8) -----------------------------------------------------------------------------------------------

    private static double hatchChance(int level) {
        return BlockSweeps.configuredChance(SubSkillType.HUSBANDRY_BROOD, level);
    }

    private static double clutchChance(int level) {
        return scaledPercent(advanced().getBroodMultiChickChance(), SubSkillType.HUSBANDRY_BROOD, level);
    }

    /**
     * One egg thrown by the client (a real use), vanilla's own dice pinned to a miss: Husbandry {@code level}, the draws
     * placed, the egg lands; {@code chicks} baby chickens hatched and {@code drawCount} rolls were drawn.
     */
    private static Step eggRound(String name, int level, Consumer<ScenarioContext> draws, int chicks,
            int drawCount) {
        final int[] before = new int[1];
        final int[] flying = new int[1];
        final Vec3[] lastEgg = new Vec3[1];
        return Step.sequence(name, List.of(
                Step.server(name + ": one egg in hand, vanilla's dice pinned to a miss", ctx -> {
                    Husbandry.home(ctx);
                    Mobs.clear(ctx);
                    ctx.setLevel(PrimarySkillType.HUSBANDRY, level);
                    ctx.holdInMainHand(new ItemStack(Items.EGG));
                    pinVanillaEgg = true;
                    draws.accept(ctx);
                    before[0] = Rolls.forcedDraws();
                    lastEgg[0] = null;
                }),
                Step.atArena("the client is at the arena"),
                // 🔴 Vanilla drops a use, silently, while the server awaits a position confirmation (see
                // Actions.useItemOn): measured once in 21 cells here (quilt 26.3, the egg never left the hand). A player
                // whose throw is swallowed throws again, so this does, and names every resend.
                Step.repeat("husbandry.egg", EGG_THROWS, () -> Step.sequence("throw the egg", List.of(
                        Ranged.holdUse("hold use", ctx -> EGG_HOLD_TICKS, ctx -> Ranged.aim(ctx, EGG_PITCH)),
                        Ranged.letGo(),
                        Step.waitTicks(EGG_SETTLE_TICKS),
                        Step.server("did it leave the hand", ctx -> ctx.remember("husbandry.egg.thrown",
                                !ctx.mainHand().is(Items.EGG))))),
                        ctx -> ctx.recall("husbandry.egg.thrown", Boolean.class), "the egg never left the hand"),
                Step.server("name a resent throw", ctx -> {
                    final int throwsMade = ctx.recallInt("husbandry.egg.rounds");
                    if (throwsMade > 1) {
                        ctx.note(name + ": the throw was resent " + (throwsMade - 1) + "x before it left the hand");
                    }
                }),
                Step.untilServer("the egg has landed", ctx -> {
                    lastEgg[0] = eggSeen(ctx, lastEgg[0]);
                    return (flying[0] = eggsNear(ctx)) == 0;
                }, EGG_TIMEOUT_TICKS,
                        Verdict.Kind.INCONCLUSIVE, () -> flying[0] + " egg(s) still in flight"),
                Step.server(name + ": score", ctx -> {
                    final int drawn = Rolls.forcedDraws() - before[0];
                    Rolls.set(Rolls.Mode.NATURAL);
                    pinVanillaEgg = false;
                    final int hatched = chicksNear(ctx);
                    // TODO.md §92 M1: a whole-registry run hatched 0 where 1 or 4 were due, and --only passed. The
                    // FAIL names everything needed to tell a missing hatch from a hatch out of reach.
                    final String seen = hatched == chicks ? "" : "; " + drawn + " of " + drawCount + " forced rolls "
                            + "drawn; egg last seen " + offset(ctx, lastEgg[0]) + "; " + chickensAround(ctx);
                    Mobs.clear(ctx);
                    check(hatched == chicks, name + ": the egg hatched " + hatched + " chicks, " + chicks + " due"
                            + seen);
                    check(drawn == drawCount, name + ": the egg drew " + drawn + " forced rolls, " + drawCount + " due");
                    ctx.note(name + ": " + hatched + " chick(s)");
                })));
    }

    private static AABB around(ScenarioContext ctx) {
        return new AABB(Vec3.atCenterOf(ctx.origin()), Vec3.atCenterOf(ctx.origin())).inflate(COUNT_RADIUS);
    }

    private static int eggsNear(ScenarioContext ctx) {
        return ctx.level().getEntitiesOfClass(ThrownEgg.class, around(ctx)).size();
    }

    /** The thrower's egg nearest the arena within {@link #WIDE_RADIUS}, or {@code previous} when none is in flight. */
    private static Vec3 eggSeen(ScenarioContext ctx, Vec3 previous) {
        final List<ThrownEgg> eggs = ctx.level().getEntitiesOfClass(ThrownEgg.class,
                new AABB(ctx.origin()).inflate(WIDE_RADIUS), egg -> egg.getOwner() == ctx.player());
        return eggs.isEmpty() ? previous : eggs.get(0).position();
    }

    private static String offset(ScenarioContext ctx, Vec3 at) {
        if (at == null) {
            return "never";
        }
        final Vec3 o = Vec3.atBottomCenterOf(ctx.origin());
        return String.format("at %+.1f %+.1f %+.1f", at.x - o.x, at.y - o.y, at.z - o.z);
    }

    /** Every chicken within {@link #WIDE_RADIUS} of the arena: its age and where it stands, relative to the origin. */
    private static String chickensAround(ScenarioContext ctx) {
        final List<AgeableMob> chickens = ctx.level().getEntitiesOfClass(AgeableMob.class,
                new AABB(ctx.origin()).inflate(WIDE_RADIUS), mob -> "chicken".equals(Mobs.name(mob.getType())));
        final StringBuilder out = new StringBuilder(chickens.size() + " chicken(s) within " + (int) WIDE_RADIUS);
        for (AgeableMob chicken : chickens) {
            out.append(" [age ").append(chicken.getAge()).append(chicken.isAlive() ? "" : " dead").append(' ')
                    .append(offset(ctx, chicken.position())).append(']');
        }
        return out.toString();
    }

    private static int chicksNear(ScenarioContext ctx) {
        return ctx.level().getEntitiesOfClass(AgeableMob.class, around(ctx),
                mob -> mob.isBaby() && "chicken".equals(Mobs.name(mob.getType()))).size();
    }

    private static Step unpin() {
        return Step.server("vanilla's egg dice unpinned", ctx -> {
            pinVanillaEgg = false;
            Rolls.set(Rolls.Mode.NATURAL);
        });
    }

    /** One level below Brood's unlock under rolls ON: no chick, no draw. At it: ON 4 chicks, (won, missed) 1, OFF 0. */
    static Scenario brood() {
        final List<Step> rounds = new ArrayList<>();
        return new Scenario("husbandry.brood", "with vanilla's dice pinned to a miss, an egg one level below the unlock, "
                + "or with Brood's roll missed, hatches nothing", TIMEOUT_TICKS, List.of(
                Step.server("the rounds the ladder implies", ctx -> {
                    final int unlock = unlock(SubSkillType.HUSBANDRY_BROOD);
                    rounds.add(eggRound("Husbandry " + (unlock - 1) + ", rolls ON", unlock - 1, mode(Rolls.Mode.ON), 0,
                            0));
                    rounds.add(eggRound("Husbandry " + unlock + ", rolls ON", unlock, mode(Rolls.Mode.ON), 4, 2));
                    rounds.add(eggRound("Husbandry " + unlock + ", hatch won, four missed", unlock, sequence(MIN), 1,
                            2));
                    rounds.add(eggRound("Husbandry " + unlock + ", rolls OFF", unlock, mode(Rolls.Mode.OFF), 0, 1));
                }),
                Step.each("egg", ctx -> rounds, Step::what, step -> step),
                unpin()));
    }

    /** At Brood's maximum: the hatch draw either side of ChanceMax, the four-chick draw either side of its chance. */
    static Scenario broodRate() {
        final List<Step> rounds = new ArrayList<>();
        return new Scenario("husbandry.brood.rate", "draws just above the configured chances hatch nothing, or one",
                TIMEOUT_TICKS, List.of(
                Step.server("the boundaries advanced.yml implies", ctx -> {
                    final int max = maxLevel(SubSkillType.HUSBANDRY_BROOD);
                    final double hatch = hatchChance(max);
                    final double four = clutchChance(max);
                    require(hatch - E > 0.0D && hatch + E < 1.0D && four - E > 0.0D && four + E < 1.0D,
                            "Brood's chances " + hatch + " / " + four + " have no room");
                    rounds.add(eggRound("hatch just below " + hatch, max, sequence(hatch - E), 1, 2));
                    rounds.add(eggRound("hatch just above " + hatch, max, sequence(hatch + E), 0, 1));
                    rounds.add(eggRound("four just below " + four, max, sequence(MIN, four - E), 4, 2));
                    rounds.add(eggRound("four just above " + four, max, sequence(MIN, four + E), 1, 2));
                }),
                Step.each("egg", ctx -> rounds, Step::what, step -> step),
                unpin()));
    }
}
