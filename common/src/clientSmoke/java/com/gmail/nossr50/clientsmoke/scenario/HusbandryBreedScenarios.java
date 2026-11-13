package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.skills.husbandry.HusbandryManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Husbandry's breeding family (TODO.md §87.E4a): Multi-Breed, Twins, Accelerated Growth and Selective Breeding. Every
 * radius, chance, factor and bias is restated from the loaded advanced.yml and skillranks.yml, vanilla's feed formula is
 * vanilla's own ({@code AgeableMob.getSpeedUpSecondsWhenFeeding}); nothing is asked of {@code HusbandryManager}.
 *
 * <p>Under the unhooked control the love spread, the breeding, the feed and the foal's attributes are all cut
 * ({@code ControlHusbandryProbeMixin}), so every scenario has a half that must FAIL there.
 */
public final class HusbandryBreedScenarios {

    private static final double E = Rolls.BOUNDARY;
    /** The cows' boxes in a Multi-Breed round sit this far inside or outside the restated radius. */
    private static final double EDGE = 0.5D;
    /** A calf's age is read some ticks after its birth, and vanilla adds one a tick. */
    private static final int AGE_READ_SLACK = 40;
    private static final int FEED_SLACK_TICKS = 60;
    private static final int STAND_OFF = 20;
    private static final int TIMEOUT_TICKS = 20 * 60 * 6;

    /** {@code applyStatBias} as the probe saw it: rolled, min, max, returned. Server thread writes, any reads. */
    private static final List<double[]> BIASES = new CopyOnWriteArrayList<>();

    private HusbandryBreedScenarios() {
    }

    static List<Scenario> all() {
        return List.of(multiBreed(), twins(), twinsRate(), acceleratedGrowth(), selectiveBreeding());
    }

    /** Server thread, from {@code SelectiveBreedingProbeMixin}: one biased foal attribute. */
    public static void biased(double rolled, double min, double max, double returned) {
        BIASES.add(new double[] {rolled, min, max, returned});
    }

    private static double scaled(double max, int maxLevel, int level) {
        return max * Math.min(1.0D, (double) level / maxLevel);
    }

    private static int unlock(SubSkillType subSkill) {
        return Anvils.unlockLevel(subSkill, 1);
    }

    // --- one real breeding --------------------------------------------------------------------------------------------

    /**
     * A fresh pair of {@code route} in front of and behind the player, {@code setup} run (levels, draws), both fed by
     * the client's own interact packets, the player standing off, their AI on, and vanilla's breeding seen to happen.
     */
    private static List<Step> breed(String name, Husbandry.Route route, Consumer<ScenarioContext> setup,
            AgeableMob[] pair) {
        return List.of(
                Step.server("a fresh " + route.path() + " pair; " + name, ctx -> {
                    Husbandry.home(ctx);
                    Mobs.clear(ctx);
                    pair[0] = Husbandry.spawn(ctx, route.path(), 1);
                    pair[1] = Husbandry.spawn(ctx, route.path(), -1);
                    Husbandry.prepare(ctx, pair[0], route.setup());
                    Husbandry.prepare(ctx, pair[1], route.setup());
                    setup.accept(ctx);
                }),
                Step.untilClient("the client is at the arena", ScenarioContext::clientAtOrigin, 100,
                        Verdict.Kind.INCONCLUSIVE),
                Husbandry.feed("feed one " + route.path(), route, pair, 0),
                Husbandry.feed("feed the other", route, pair, 1),
                Step.server("the player stands off; their AI on", ctx -> {
                    ctx.player().connection.teleport(ctx.origin().getX() + 0.5D, ctx.origin().getY(),
                            ctx.origin().getZ() + 0.5D - STAND_OFF, -90.0F, 0.0F);
                    pair[1].snapTo(pair[0].getX(), pair[0].getY(), pair[0].getZ()
                            + (pair[0].getBbWidth() + pair[1].getBbWidth()) / 2.0D + 0.3D, 0.0F, 0.0F);
                    pair[0].setNoAi(false);
                    pair[1].setNoAi(false);
                }),
                Husbandry.bred(name, pair));
    }

    /** Server thread: the pen cleared, back home, peaceful, the natural roll. */
    private static void clearPen(ScenarioContext ctx) {
        Mobs.clear(ctx);
        Husbandry.peaceful(ctx);
        Husbandry.home(ctx);
        Rolls.set(Rolls.Mode.NATURAL);
    }

    // --- Multi-Breed (E4-M1) -----------------------------------------------------------------------------------------

    /** The radius advanced.yml gives at {@code level}: base + the scaled spread to max, capped at the code's 40. */
    private static double radius(int level) {
        final AdvancedConfig advanced = McMMOMod.getAdvancedConfig();
        final double base = Math.max(0.0D, advanced.getMultiBreedBaseRadius());
        final double max = Math.max(base, advanced.getMultiBreedMaxRadius());
        return Math.min(HusbandryManager.HARD_MAX_MULTI_BREED_RADIUS,
                base + scaled(max - base, advanced.getMultiBreedMaxBonusLevel(), level));
    }

    private record Spread(String name, int level) {
    }

    /**
     * Cows on a line from the one the client feeds: one whose box is {@link #EDGE} inside the restated radius loves, one
     * {@link #EDGE} outside does not, nor does a calf or a pig inside. Below the unlock, only the fed cow loves.
     */
    static Scenario multiBreed() {
        final List<Spread> rounds = new ArrayList<>();
        return new Scenario("husbandry.multi_breed", "one level below Multi-Breed, and a cow past the radius, a calf "
                + "and a pig inside it, are not set in love", TIMEOUT_TICKS, List.of(
                Step.server("the rounds the ladder implies", ctx -> {
                    final int unlock = unlock(SubSkillType.HUSBANDRY_MULTI_BREED);
                    rounds.add(new Spread("Husbandry " + (unlock - 1), unlock - 1));
                    rounds.add(new Spread("Husbandry " + unlock, unlock));
                    rounds.add(new Spread("Husbandry " + McMMOMod.getAdvancedConfig().getMultiBreedMaxBonusLevel() / 2,
                            McMMOMod.getAdvancedConfig().getMultiBreedMaxBonusLevel() / 2));
                }),
                Step.each("round", ctx -> rounds, Spread::name, HusbandryBreedScenarios::spread),
                Step.server("clear the pen", HusbandryBreedScenarios::clearPen)));
    }

    private static Step spread(Spread round) {
        final AgeableMob[] fed = new AgeableMob[1];
        final List<AgeableMob> inside = new ArrayList<>();
        final List<AgeableMob> notLoved = new ArrayList<>();
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final Husbandry.Route cow = Husbandry.of("cow");
        return Step.sequence(round.name(), List.of(
                Step.server("the cows, a calf and a pig on a line", ctx -> {
                    Husbandry.home(ctx);
                    Mobs.clear(ctx);
                    inside.clear();
                    notLoved.clear();
                    ctx.setLevel(PrimarySkillType.HUSBANDRY, round.level());
                    final boolean unlocked = round.level() >= unlock(SubSkillType.HUSBANDRY_MULTI_BREED);
                    // Below the unlock the radius the next level would give is used for the line, and nothing on it
                    // may love.
                    final double r = radius(Math.max(round.level(), unlock(SubSkillType.HUSBANDRY_MULTI_BREED)));
                    fed[0] = Husbandry.spawn(ctx, "cow", 1);
                    final double width = fed[0].getBbWidth();
                    final AgeableMob near = placed(ctx, "cow", fed[0], r + width - EDGE);
                    final AgeableMob far = placed(ctx, "cow", fed[0], r + width + EDGE);
                    final AgeableMob calf = placed(ctx, "cow", fed[0], Math.min(r, 3.0D) + width);
                    calf.setAge(AgeableMob.BABY_START_AGE);
                    final AgeableMob pig = placed(ctx, "pig", fed[0], -(Math.min(r, 3.0D) + width));
                    (unlocked ? inside : notLoved).add(near);
                    notLoved.add(far);
                    notLoved.add(calf);
                    notLoved.add(pig);
                    ctx.note(round.name() + ": radius " + String.format("%.3f", r));
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                }),
                Step.untilClient("the client is at the arena", ScenarioContext::clientAtOrigin, 100,
                        Verdict.Kind.INCONCLUSIVE),
                Husbandry.feed("feed the first cow", cow, fed, 0),
                Step.server("score the love", ctx -> {
                    for (AgeableMob mob : inside) {
                        check(((Animal) mob).isInLove(), round.name() + ": a cow "
                                + String.format("%.2f", mob.distanceTo(fed[0])) + " blocks off, inside the radius, is "
                                + "not in love");
                    }
                    for (AgeableMob mob : notLoved) {
                        check(!((Animal) mob).isInLove(), round.name() + ": a " + Mobs.name(mob.getType())
                                + (mob.isBaby() ? " calf" : "") + " " + String.format("%.2f", mob.distanceTo(fed[0]))
                                + " blocks off is in love");
                    }
                    check(ctx.movedSince(before).isEmpty(), round.name() + ": the feed moved "
                            + ctx.movedSince(before));
                    Mobs.clear(ctx);
                })));
    }

    /** A no-AI adult {@code path} {@code offset} blocks along +x from {@code from} (negative: the other way). */
    private static AgeableMob placed(ScenarioContext ctx, String path, AgeableMob from, double offset) {
        final AgeableMob mob = Husbandry.spawn(ctx, path, 1);
        mob.snapTo(from.getX() + offset, from.getY(), from.getZ(), 90.0F, 0.0F);
        return mob;
    }

    // --- Twins (E4-M2) -----------------------------------------------------------------------------------------------

    private static double twinsChance(int level) {
        return BlockSweeps.configuredChance(SubSkillType.HUSBANDRY_TWINS, level);
    }

    /** A breeding of cows at {@code level} under {@code draws}: {@code twins} calves or one, {@code drawCount} rolls. */
    private static Step twinRound(String name, int level, Runnable draws, boolean twins, int drawCount) {
        final AgeableMob[] pair = new AgeableMob[2];
        final int[] drawn = new int[1];
        final List<Step> steps = new ArrayList<>(breed(name, Husbandry.of("cow"), ctx -> {
            ctx.setLevel(PrimarySkillType.HUSBANDRY, level);
            Rolls.set(Rolls.Mode.OFF);
        }, pair));
        // The draws go on after the feeds and before the pair's AI wakes: the breeding is the only roll counted.
        steps.add(4, Step.server("place the draws", ctx -> {
            draws.run();
            drawn[0] = Rolls.forcedDraws();
        }));
        steps.add(Step.server("score the calves", ctx -> {
            final int rolls = Rolls.forcedDraws() - drawn[0];
            final List<AgeableMob> young = Husbandry.newborns(ctx, pair);
            check(young.size() == (twins ? 2 : 1), name + ": the breeding made " + young.size() + " calves, "
                    + (twins ? "twins" : "one") + " due");
            check(young.stream().allMatch(AgeableMob::isBaby), name + ": a calf is not a baby");
            check(rolls == drawCount, name + ": the breeding drew " + rolls + " forced rolls, " + drawCount + " due");
            clearPen(ctx);
        }));
        return Step.sequence(name, steps);
    }

    /** At Twins' MaxBonusLevel, rolls ON: twins; OFF: one calf. */
    static Scenario twins() {
        final List<Step> rounds = new ArrayList<>();
        return new Scenario("husbandry.twins", "rolls OFF breed one calf", TIMEOUT_TICKS, List.of(
                Step.server("the rounds advanced.yml implies", ctx -> {
                    rounds.add(twinRound("rolls ON", maxTwinsLevel(), () -> Rolls.set(Rolls.Mode.ON), true, 1));
                    rounds.add(twinRound("rolls OFF", maxTwinsLevel(), () -> Rolls.set(Rolls.Mode.OFF), false, 1));
                }),
                Step.each("breeding", ctx -> rounds, Step::what, step -> step)));
    }

    private static int maxTwinsLevel() {
        return McMMOMod.getAdvancedConfig().getMaxBonusLevel(SubSkillType.HUSBANDRY_TWINS);
    }

    /** At Twins' MaxBonusLevel: a draw just below the configured chance twins, just above does not. */
    static Scenario twinsRate() {
        final List<Step> rounds = new ArrayList<>();
        return new Scenario("husbandry.twins.rate", "a draw just above the configured chance breeds one calf",
                TIMEOUT_TICKS, List.of(
                Step.server("the boundary advanced.yml implies", ctx -> {
                    final int level = maxTwinsLevel();
                    final double chance = twinsChance(level);
                    require(chance - E > 0.0D && chance + E < 1.0D, "Twins' chance " + chance + " has no room");
                    rounds.add(twinRound("just below " + chance, level, () -> Rolls.force(chance - E), true, 1));
                    rounds.add(twinRound("just above " + chance, level, () -> Rolls.force(chance + E), false, 1));
                }),
                Step.each("breeding", ctx -> rounds, Step::what, step -> step)));
    }

    // --- Accelerated Growth (E4-M3) ----------------------------------------------------------------------------------

    /** The fraction of a childhood skipped at {@code level}: advanced.yml's maximum, scaled, 0 below the unlock. */
    private static double acceleration(int level) {
        if (level < unlock(SubSkillType.HUSBANDRY_ACCELERATED_GROWTH)) {
            return 0.0D;
        }
        final AdvancedConfig advanced = McMMOMod.getAdvancedConfig();
        return Math.min(HusbandryManager.HARD_MAX_GROWTH_ACCELERATION, scaled(advanced.getMaxGrowthAcceleration(),
                advanced.getMaxBonusLevel(SubSkillType.HUSBANDRY_ACCELERATED_GROWTH), level));
    }

    /**
     * Cows bred one level below the unlock, at it and at the maximum: the calf starts at vanilla's age shortened by the
     * restated fraction. Then the client feeds that calf: at the maximum, rolls ON doubles vanilla's feed, OFF does not;
     * one below the unlock, ON does not.
     */
    static Scenario acceleratedGrowth() {
        final List<Step> rounds = new ArrayList<>();
        return new Scenario("husbandry.accelerated_growth", "one level below the unlock, a calf is born at vanilla's "
                + "age and a feed grows it once", TIMEOUT_TICKS, List.of(
                Step.server("the rounds the ladder implies", ctx -> {
                    final int unlock = unlock(SubSkillType.HUSBANDRY_ACCELERATED_GROWTH);
                    final int max = McMMOMod.getAdvancedConfig()
                            .getMaxBonusLevel(SubSkillType.HUSBANDRY_ACCELERATED_GROWTH);
                    rounds.add(growRound("Husbandry " + (unlock - 1) + ", fed with rolls ON", unlock - 1,
                            Rolls.Mode.ON, 1));
                    rounds.add(growRound("Husbandry " + unlock + ", fed with rolls OFF", unlock, Rolls.Mode.OFF, 1));
                    rounds.add(growRound("Husbandry " + max + ", fed with rolls ON", max, Rolls.Mode.ON, 2));
                    rounds.add(growRound("Husbandry " + max + ", fed with rolls OFF", max, Rolls.Mode.OFF, 1));
                }),
                Step.each("round", ctx -> rounds, Step::what, step -> step)));
    }

    private static Step growRound(String name, int level, Rolls.Mode feedMode, int feedFactor) {
        final AgeableMob[] pair = new AgeableMob[2];
        final AgeableMob[] calf = new AgeableMob[1];
        final int[] ageBefore = new int[1];
        final List<Step> steps = new ArrayList<>(breed(name, Husbandry.of("cow"), ctx -> {
            ctx.setLevel(PrimarySkillType.HUSBANDRY, level);
            Rolls.set(Rolls.Mode.OFF);
        }, pair));
        steps.add(Step.server("the calf's age at birth", ctx -> {
            final List<AgeableMob> young = Husbandry.newborns(ctx, pair);
            require(young.size() == 1, name + ": the breeding made " + young.size() + " calves (Twins is OFF)");
            calf[0] = young.get(0);
            final int born = Math.min(-1, (int) Math.round(AgeableMob.BABY_START_AGE * (1.0D - acceleration(level))));
            final int age = calf[0].getAge();
            check(age >= born && age <= born + AGE_READ_SLACK, name + ": the calf is " + age + " ticks old, born at "
                    + born + " (" + String.format("%.4f", acceleration(level)) + " of " + AgeableMob.BABY_START_AGE
                    + " skipped)");
            pair[0].discard();
            pair[1].discard();
            Husbandry.home(ctx);
            calf[0].setNoAi(true);
            calf[0].snapTo(ctx.origin().getX() + 1.5D, ctx.origin().getY(), ctx.origin().getZ() + 0.5D, 90.0F, 0.0F);
        }));
        steps.add(Step.untilClient("the client is back at the arena", ScenarioContext::clientAtOrigin, 100,
                Verdict.Kind.INCONCLUSIVE));
        steps.add(Step.server("wheat in hand; the feed's draw", ctx -> {
            ctx.holdInMainHand(new ItemStack(Items.WHEAT, 4));
            Rolls.set(feedMode);
            ageBefore[0] = calf[0].getAge();
        }));
        steps.add(Actions.interact("feed the calf", ctx -> calf[0]));
        steps.add(Step.server("score the feed", ctx -> {
            Rolls.set(Rolls.Mode.NATURAL);
            final int seconds = AgeableMob.getSpeedUpSecondsWhenFeeding(-ageBefore[0]);
            final int due = seconds * 20 * feedFactor;
            final int moved = calf[0].getAge() - ageBefore[0];
            require(seconds > 0, name + ": vanilla grants this calf no growth from a feed");
            check(Math.abs(moved - due) <= FEED_SLACK_TICKS, name + ": a feed moved the calf " + moved + " ticks; "
                    + "vanilla's is " + seconds * 20 + (feedFactor == 2 ? ", doubled " + due : ""));
            clearPen(ctx);
        }));
        return Step.sequence(name, steps);
    }

    // --- Selective Breeding (E4-M4) ----------------------------------------------------------------------------------

    private static double bias(int level) {
        if (level < unlock(SubSkillType.HUSBANDRY_SELECTIVE_BREEDING)) {
            return 0.0D;
        }
        final AdvancedConfig advanced = McMMOMod.getAdvancedConfig();
        return Math.min(HusbandryManager.HARD_MAX_STAT_BIAS, scaled(advanced.getMaxSelectiveBreedingBias(),
                advanced.getMaxBonusLevel(SubSkillType.HUSBANDRY_SELECTIVE_BREEDING), level));
    }

    /**
     * Two horses bred by the player one level below the unlock, at it, and at the maximum: three attributes biased,
     * each to the restated {@code v + b(max - v)}, and the foal carries exactly those three.
     */
    static Scenario selectiveBreeding() {
        final List<Step> rounds = new ArrayList<>();
        return new Scenario("husbandry.selective_breeding", "one level below the unlock, a foal's attributes are "
                + "vanilla's rolls", TIMEOUT_TICKS, List.of(
                Step.server("the rounds the ladder implies", ctx -> {
                    final int unlock = unlock(SubSkillType.HUSBANDRY_SELECTIVE_BREEDING);
                    final int max = McMMOMod.getAdvancedConfig()
                            .getMaxBonusLevel(SubSkillType.HUSBANDRY_SELECTIVE_BREEDING);
                    for (int level : List.of(unlock - 1, unlock, max)) {
                        rounds.add(foalRound("Husbandry " + level, level));
                    }
                }),
                Step.each("foal", ctx -> rounds, Step::what, step -> step)));
    }

    private static Step foalRound(String name, int level) {
        final AgeableMob[] pair = new AgeableMob[2];
        final List<Step> steps = new ArrayList<>(breed(name, Husbandry.of("horse"), ctx -> {
            ctx.setLevel(PrimarySkillType.HUSBANDRY, level);
            Rolls.set(Rolls.Mode.OFF);
            BIASES.clear();
        }, pair));
        steps.add(Step.server("score the foal", ctx -> {
            final List<AgeableMob> young = Husbandry.newborns(ctx, pair);
            require(young.size() == 1, name + ": the breeding made " + young.size() + " foals (Twins is OFF)");
            final AgeableMob foal = young.get(0);
            final List<double[]> seen = List.copyOf(BIASES);
            check(seen.size() == 3, name + ": mcMMO biased " + seen.size() + " foal attributes, three are rolled");
            final double b = bias(level);
            for (double[] call : seen) {
                final double v = Math.min(call[2], Math.max(call[1], call[0]));
                final double due = b <= 0.0D ? call[0] : v + b * (call[2] - v);
                check(Math.abs(call[3] - due) < 1.0E-9D, name + ": a roll of " + call[0] + " in [" + call[1] + ", "
                        + call[2] + "] came out " + call[3] + "; bias " + b + " makes it " + due);
            }
            final List<Double> carried = new ArrayList<>(List.of(
                    foal.getAttributeBaseValue(Attributes.MAX_HEALTH),
                    foal.getAttributeBaseValue(Attributes.JUMP_STRENGTH),
                    foal.getAttributeBaseValue(Attributes.MOVEMENT_SPEED)));
            final List<Double> returned = new ArrayList<>(seen.stream().map(call -> call[3]).toList());
            carried.sort(Comparator.naturalOrder());
            returned.sort(Comparator.naturalOrder());
            for (int i = 0; i < 3; i++) {
                check(Math.abs(carried.get(i) - returned.get(i)) < 1.0E-9D, name + ": the foal carries " + carried
                        + ", mcMMO returned " + returned);
            }
            clearPen(ctx);
        }));
        return Step.sequence(name, steps);
    }
}
