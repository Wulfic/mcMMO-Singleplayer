package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.FACE;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.expectedXp;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.first;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.requireUnthrottledXp;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.scaledXp;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.second;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SuperAbilityType;
import com.gmail.nossr50.datatypes.skills.ToolType;
import com.gmail.nossr50.datatypes.treasure.ExcavationTreasure;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.util.skills.RankUtils;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 87.D1 (TODO.md §87.D): the shared super-ability machinery (length, rank, tool lowering, one at a time,
 * {@code /mcability}, sneak-only, the off-hand rule, the global switch) on Giga Drill Breaker, then Giga Drill
 * Breaker's, Tree Feller's, Green Terra's and Berserk's block effects. Rolls OFF unless a scenario forces them ON. Every
 * figure is read from mcMMO's config at run time, and every scenario's first claim about mcMMO is a FAIL, so none
 * passes under the unhooked control. Each ends with {@link Abilities#settle}.
 */
final class AbilityScenarios {

    private static final SuperAbilityType GIGA = SuperAbilityType.GIGA_DRILL_BREAKER;
    private static final SuperAbilityType FELLER = SuperAbilityType.TREE_FELLER;
    private static final double DROP_RADIUS = 6.0D;
    /** Logs in the Tree Feller trunks (the bottom one breaks the vanilla way, the rest are felled). */
    private static final int TRUNK = 5;
    /** The splinter trees stand this far apart along z: Tree Feller's walk reaches 2 blocks sideways (D-M5). */
    private static final int TREE_SPACING = 3;
    private static final float XP_TOLERANCE = 0.01F;

    private AbilityScenarios() {
    }

    static List<Scenario> all() {
        return List.of(duration(), rankLocked(), toolLowers(), oneAtATime(), mcability(), sneakOnly(), offhand(),
                globallyOff(), gigaDrill(), gigaDrillTreasures(), treeFeller(), treeFellerPlayerPlaced(),
                treeFellerSplinter(), greenTerra(), berserkBlocks());
    }

    // --- places in the arena --------------------------------------------------------------------------------------

    /** The block a ready right-clicks, beside the two {@link BlockSweeps#first} / {@link BlockSweeps#second}. */
    private static BlockPos third(ScenarioContext ctx) {
        return ctx.at(2, 0, 2);
    }

    /** A grass block of the floor, beside the player: an axe readies on it and tills nothing. */
    private static BlockPos ground(ScenarioContext ctx) {
        return ctx.at(1, -1, 1);
    }

    /** Server: an iron shovel in hand and sand at {@code first}, {@code second} and {@link #third}. */
    private static void shovelAndSand(ScenarioContext ctx) {
        ctx.holdInMainHand(new ItemStack(Items.IRON_SHOVEL));
        for (BlockPos pos : List.of(first(ctx), second(ctx), third(ctx))) {
            ctx.place(pos, Blocks.SAND.defaultBlockState());
        }
        Rolls.set(Rolls.Mode.OFF);
    }

    /** The lowest level, from the ability's unlock up, at which it lasts at least {@code seconds}. */
    private static int levelForSeconds(SuperAbilityType ability, int seconds) {
        final int level = Math.max(Abilities.unlock(ability),
                (seconds - 2) * McMMOMod.getAdvancedConfig().getAbilityLength());
        require(Abilities.seconds(ability, level) >= seconds, ability + " lasts " + Abilities.seconds(ability, level)
                + " s at level " + level + ", not the " + seconds + " s this scenario needs (CapLevel or Max_Seconds)");
        return level;
    }

    // --- the machinery, on Giga Drill Breaker ---------------------------------------------------------------------

    /**
     * The length (D-M3): at the unlock level and two IncreaseLevels above it, the stored deactivation is the restated
     * length from the strike, and the ability really ends that many seconds of server ticks later; then with
     * {@code Max_Seconds} set below the formula, the length is the cap.
     */
    static Scenario duration() {
        final int[] levels = new int[2];
        return new Scenario("abilities.duration", "a strike one level below the unlock activates nothing: "
                + "abilities.rank_locked", List.of(
                Step.server("set up: a shovel, sand, the levels, Max_Seconds 0", ctx -> {
                    shovelAndSand(ctx);
                    require(McMMOMod.getGeneralConfig().getMaxLength(GIGA) == 0, "config.yml caps Giga Drill "
                            + "Breaker's length (Max_Seconds " + McMMOMod.getGeneralConfig().getMaxLength(GIGA)
                            + "), so the formula itself cannot be measured");
                    levels[0] = Abilities.unlock(GIGA);
                    levels[1] = levels[0] + 2 * McMMOMod.getAdvancedConfig().getAbilityLength();
                    require(Abilities.seconds(GIGA, levels[1]) == Abilities.seconds(GIGA, levels[0]) + 2,
                            "advanced.yml's CapLevel stops the length growing between levels " + levels[0] + " and "
                                    + levels[1]);
                }),
                timedActivation("at the unlock level", ctx -> levels[0]),
                Abilities.cooldownPassed(GIGA),
                timedActivation("two IncreaseLevels up", ctx -> levels[1]),
                Abilities.cooldownPassed(GIGA),
                Step.server("cap the length one second below the formula", ctx -> {
                    final int capped = Abilities.seconds(GIGA, levels[1]) - 1;
                    ConfigOverrides.setGeneral("Abilities.Max_Seconds." + GIGA, capped,
                            () -> McMMOMod.getGeneralConfig().getMaxLength(GIGA) == capped);
                }),
                timedActivation("capped by Max_Seconds", ctx -> levels[1]),
                Abilities.settle()));
    }

    /**
     * One activation at {@code level}: readied, struck between two wall-clock reads, the stored deactivation (whole
     * seconds) between those reads plus the restated length, and the real length in server ticks inside a bracket
     * ({@link Abilities#within}). A difference of two polls (the first draft) read 57 or 58 ticks for 60 on every run,
     * and 56 when the client stalled after the world join (§87.D1 run 1).
     */
    private static Step timedActivation(String what, ToIntFunction<ScenarioContext> level) {
        final long[] before = new long[1];
        final int[] expected = new int[1];
        final int[] beforeTick = new int[1];
        final int[] onTick = new int[1];
        final int[] lastOnTick = new int[1];
        final int[] offTick = new int[1];
        return Step.sequence(what, List.of(
                Step.server("the level and a fresh sand block", ctx -> {
                    final int at = level.applyAsInt(ctx);
                    ctx.setLevel(PrimarySkillType.EXCAVATION, at);
                    ctx.place(first(ctx), Blocks.SAND.defaultBlockState());
                    expected[0] = Abilities.seconds(GIGA, at);
                }),
                Abilities.readies(what + ": ready the shovel", AbilityScenarios::third, FACE, ToolType.SHOVEL),
                Step.server("the time and tick before the strike", ctx -> {
                    before[0] = System.currentTimeMillis();
                    beforeTick[0] = ctx.server().getTickCount();
                }),
                Actions.strike(what + ": strike the sand", BlockSweeps::first, FACE),
                Step.server("on, and stamped with the restated length", ctx -> {
                    final long after = System.currentTimeMillis();
                    check(ctx.mmo().getAbilityMode(GIGA), what + ": the readied strike did not turn Giga Drill "
                            + "Breaker on");
                    onTick[0] = ctx.server().getTickCount();
                    lastOnTick[0] = onTick[0];
                    final long stamp = ctx.profile().getAbilityDATS(GIGA);
                    final long low = (before[0] + expected[0] * 1000L) / 1000L;
                    final long high = (after + expected[0] * 1000L) / 1000L;
                    check(stamp >= low && stamp <= high, what + ": the stored deactivation is " + stamp + " s, not "
                            + "the strike + " + expected[0] + " s (" + low + " .. " + high + ")");
                }),
                Step.untilServer(what + ": Giga Drill Breaker ends on its own", ctx -> {
                    if (ctx.mmo().getAbilityMode(GIGA)) {
                        lastOnTick[0] = ctx.server().getTickCount();
                        return false;
                    }
                    offTick[0] = ctx.server().getTickCount();
                    return true;
                }, Abilities.END_TIMEOUT_TICKS, Verdict.Kind.FAIL),
                Step.server("it lasted the restated length", ctx -> ctx.note(what + ": " + expected[0] + " s, "
                        + Abilities.within(what + ": Giga Drill Breaker", expected[0] * 20, beforeTick[0], onTick[0],
                                lastOnTick[0], offTick[0])))));
    }

    /** Legacy's rank gate sits on the strike, not on the ready: below the unlock the tool readies, nothing activates. */
    static Scenario rankLocked() {
        final int[] unlock = new int[1];
        return new Scenario("abilities.rank_locked", "the same strike at the unlock level activates it", List.of(
                Step.server("set up: Excavation one level below Giga Drill Breaker's unlock", ctx -> {
                    shovelAndSand(ctx);
                    unlock[0] = RankUtils.getSuperAbilityUnlockRequirement(GIGA);
                    require(unlock[0] >= 1, "Giga Drill Breaker unlocks at level " + unlock[0] + ": nothing is below");
                    ctx.setLevel(PrimarySkillType.EXCAVATION, unlock[0] - 1);
                }),
                Abilities.readies("ready the shovel below the unlock", AbilityScenarios::third, FACE, ToolType.SHOVEL),
                Actions.strike("strike the sand below the unlock", BlockSweeps::first, FACE),
                Abilities.off(GIGA, "a strike one level below the unlock"),
                Step.server("Excavation at the unlock", ctx -> ctx.setLevel(PrimarySkillType.EXCAVATION, unlock[0])),
                Abilities.readies("ready the shovel at the unlock", AbilityScenarios::third, FACE, ToolType.SHOVEL),
                Actions.strike("strike the sand at the unlock", BlockSweeps::first, FACE),
                Abilities.on(GIGA, "a readied strike at the unlock level"),
                Abilities.ends(GIGA),
                Abilities.settle()));
    }

    /**
     * {@code ToolLowerTask}: a readied tool lowers {@link Abilities#LOWER_TICKS} later (in a bracket, as the duration),
     * and then strikes nothing.
     */
    static Scenario toolLowers() {
        final int[] beforeTick = new int[1];
        final int[] readyTick = new int[1];
        final int[] lastReadyTick = new int[1];
        final int[] lowTick = new int[1];
        return new Scenario("abilities.tool_lowers", "readied again and struck at once, it activates", List.of(
                Step.server("set up: Excavation at Giga Drill Breaker's unlock", ctx -> {
                    shovelAndSand(ctx);
                    ctx.setLevel(PrimarySkillType.EXCAVATION, Abilities.unlock(GIGA));
                }),
                Step.server("the tick before the ready", ctx -> beforeTick[0] = ctx.server().getTickCount()),
                Abilities.readies("ready the shovel", AbilityScenarios::third, FACE, ToolType.SHOVEL),
                Step.server("the tick it was seen ready, its lower task scheduled", ctx -> {
                    readyTick[0] = ctx.server().getTickCount();
                    lastReadyTick[0] = readyTick[0];
                    // Every settle waits for this count to reach 0: one that never sees a task waits for nothing.
                    require(Abilities.abilityTasks() >= 1, "a ready scheduled no ToolLowerTask the probe can see: "
                            + "every ability scenario's settle would be vacuous");
                }),
                Step.untilServer("the shovel lowers on its own", ctx -> {
                    if (ctx.mmo().getToolPreparationMode(ToolType.SHOVEL)) {
                        lastReadyTick[0] = ctx.server().getTickCount();
                        return false;
                    }
                    lowTick[0] = ctx.server().getTickCount();
                    return true;
                }, Abilities.LOWER_TICKS + 40, Verdict.Kind.FAIL),
                Step.server("it lowered 4 s after the ready", ctx -> ctx.note("lowered in " + Abilities.within(
                        "the readied shovel", Abilities.LOWER_TICKS, beforeTick[0], readyTick[0], lastReadyTick[0],
                        lowTick[0]))),
                Actions.strike("strike the sand with the lowered shovel", BlockSweeps::first, FACE),
                Abilities.off(GIGA, "a strike after the shovel lowered"),
                Abilities.readies("ready the shovel again", AbilityScenarios::third, FACE, ToolType.SHOVEL),
                Actions.strike("strike the sand at once", BlockSweeps::first, FACE),
                Abilities.on(GIGA, "a strike right after the ready"),
                Abilities.ends(GIGA),
                Abilities.settle()));
    }

    /** No tool readies while any super ability is on (legacy {@code processAbilityActivation}'s first loop). */
    static Scenario oneAtATime() {
        return new Scenario("abilities.one_at_a_time", "once it has ended, the pickaxe readies", List.of(
                Step.server("set up: Excavation and Mining at their unlocks, stone beside the sand", ctx -> {
                    shovelAndSand(ctx);
                    ctx.place(third(ctx), Blocks.STONE.defaultBlockState());
                    ctx.place(ctx.at(2, 0, -2), Blocks.SAND.defaultBlockState());
                    ctx.setLevel(PrimarySkillType.EXCAVATION, Abilities.unlock(GIGA));
                    ctx.setLevel(PrimarySkillType.MINING, Abilities.unlock(SuperAbilityType.SUPER_BREAKER));
                }),
                Abilities.readies("ready the shovel on sand", ctx -> ctx.at(2, 0, -2), FACE, ToolType.SHOVEL),
                Actions.strike("strike the sand", BlockSweeps::first, FACE),
                Abilities.on(GIGA, "the readied strike"),
                Step.server("a pickaxe in hand", ctx -> ctx.holdInMainHand(new ItemStack(Items.IRON_PICKAXE))),
                Abilities.readiesNothing("right-click stone while Giga Drill Breaker is on", AbilityScenarios::third,
                        FACE, ToolType.PICKAXE),
                Abilities.ends(GIGA),
                Abilities.readies("right-click stone once it has ended", AbilityScenarios::third, FACE,
                        ToolType.PICKAXE),
                Abilities.settle()));
    }

    /** {@code /mcability}, typed by the player: readying off, then on again. */
    static Scenario mcability() {
        return new Scenario("abilities.mcability", "typed again, the shovel readies", List.of(
                Step.server("set up: Excavation at Giga Drill Breaker's unlock", ctx -> {
                    shovelAndSand(ctx);
                    ctx.setLevel(PrimarySkillType.EXCAVATION, Abilities.unlock(GIGA));
                    require(ctx.mmo().getAbilityUse(), "ability use is already off before /mcability");
                }),
                Actions.command("type /mcability", "mcability"),
                Step.untilServer("/mcability turned ability use off", ctx -> !ctx.mmo().getAbilityUse(), 40,
                        Verdict.Kind.FAIL),
                Abilities.readiesNothing("right-click sand after /mcability", AbilityScenarios::third, FACE,
                        ToolType.SHOVEL),
                Actions.command("type /mcability again", "mcability"),
                Step.untilServer("/mcability turned ability use back on", ctx -> ctx.mmo().getAbilityUse(), 40,
                        Verdict.Kind.FAIL),
                Abilities.readies("right-click sand after the second /mcability", AbilityScenarios::third, FACE,
                        ToolType.SHOVEL),
                Abilities.settle()));
    }

    /** {@code Abilities.Activation.Only_Activate_When_Sneaking}: an upright right-click readies nothing. */
    static Scenario sneakOnly() {
        return new Scenario("abilities.sneak_only", "the same right-click while sneaking readies", List.of(
                Step.server("set up: Only_Activate_When_Sneaking on", ctx -> {
                    shovelAndSand(ctx);
                    ctx.setLevel(PrimarySkillType.EXCAVATION, Abilities.unlock(GIGA));
                    ConfigOverrides.setGeneral("Abilities.Activation.Only_Activate_When_Sneaking", true,
                            () -> McMMOMod.getGeneralConfig().getAbilitiesOnlyActivateWhenSneaking());
                }),
                Abilities.readiesNothing("right-click sand upright", AbilityScenarios::third, FACE, ToolType.SHOVEL),
                Abilities.withShift("sneaking", Abilities.readies("right-click sand sneaking", AbilityScenarios::third,
                        FACE, ToolType.SHOVEL)),
                Abilities.letGoOfShift(),
                Abilities.settle()));
    }

    /**
     * The off-hand rule (ships off, wiki Super-Abilities): with a torch in the off hand the shovel readies; with
     * {@code Offhand_Blocks_Readying} on it does not, unless the player sneaks (legacy's exemption).
     */
    static Scenario offhand() {
        return new Scenario("abilities.offhand", "sneaking, or with the option off, the shovel readies", List.of(
                Step.server("set up: a torch in the off hand, Offhand_Blocks_Readying on", ctx -> {
                    shovelAndSand(ctx);
                    ctx.setLevel(PrimarySkillType.EXCAVATION, Abilities.unlock(GIGA));
                    ctx.player().setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
                    require(!McMMOMod.getGeneralConfig().getOffhandBlocksReadying(), "config.yml has "
                            + "Offhand_Blocks_Readying on; it ships off");
                    ConfigOverrides.setGeneral("Abilities.Activation.Offhand_Blocks_Readying", true,
                            () -> McMMOMod.getGeneralConfig().getOffhandBlocksReadying());
                }),
                Abilities.readiesNothing("right-click sand, torch in the off hand", AbilityScenarios::third, FACE,
                        ToolType.SHOVEL),
                Abilities.withShift("sneaking", Abilities.readies("right-click sand sneaking, torch in the off hand",
                        AbilityScenarios::third, FACE, ToolType.SHOVEL)),
                Abilities.letGoOfShift(),
                Step.untilServer("the shovel lowers", ctx -> !ctx.mmo().getToolPreparationMode(ToolType.SHOVEL),
                        Abilities.LOWER_TICKS + 40, Verdict.Kind.FAIL),
                Step.server("Offhand_Blocks_Readying off (as shipped)", ctx -> ConfigOverrides.setGeneral(
                        "Abilities.Activation.Offhand_Blocks_Readying", false,
                        () -> !McMMOMod.getGeneralConfig().getOffhandBlocksReadying())),
                Abilities.readies("right-click sand upright, torch in the off hand, option off",
                        AbilityScenarios::third, FACE, ToolType.SHOVEL),
                Abilities.settle()));
    }

    /** {@code Abilities.Enabled: false}: no right-click readies a tool. */
    static Scenario globallyOff() {
        return new Scenario("abilities.globally_off", "switched back on, the shovel readies", List.of(
                Step.server("set up: Abilities.Enabled false", ctx -> {
                    shovelAndSand(ctx);
                    ctx.setLevel(PrimarySkillType.EXCAVATION, Abilities.unlock(GIGA));
                    ConfigOverrides.setGeneral("Abilities.Enabled", false,
                            () -> !McMMOMod.getGeneralConfig().getAbilitiesEnabled());
                }),
                Abilities.readiesNothing("right-click sand, abilities off", AbilityScenarios::third, FACE,
                        ToolType.SHOVEL),
                Step.server("Abilities.Enabled true", ctx -> ConfigOverrides.setGeneral("Abilities.Enabled", true,
                        () -> McMMOMod.getGeneralConfig().getAbilitiesEnabled())),
                Abilities.readies("right-click sand, abilities on", AbilityScenarios::third, FACE, ToolType.SHOVEL),
                Abilities.settle()));
    }

    // --- Giga Drill Breaker ---------------------------------------------------------------------------------------

    /**
     * D-M4: a break under Giga Drill Breaker pays three breaks' Excavation XP, the shovel carries advanced.yml's
     * Efficiency while it runs and loses {@code 1 + Durability_Loss}; then the buff is gone, the cooldown refuses a
     * ready, and once the stored cooldown is past the shovel readies again.
     */
    static Scenario gigaDrill() {
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final float[] base = new float[1];
        final float[] xp = new float[1];
        final int[] damage = new int[1];
        return new Scenario("excavation.giga_drill", "the same sand broken without it pays one break", List.of(
                Step.server("set up: a level that holds four breaks", ctx -> {
                    requireUnthrottledXp();
                    shovelAndSand(ctx);
                    base[0] = expectedXp(PrimarySkillType.EXCAVATION, Blocks.SAND);
                    require(base[0] > 0.0F, "experience.yml pays no Excavation XP for sand");
                    Abilities.levelHolding(ctx, PrimarySkillType.EXCAVATION, levelForSeconds(GIGA, 5), 4 * base[0]);
                    before.putAll(ctx.skillSnapshot());
                    xp[0] = ctx.xp(PrimarySkillType.EXCAVATION);
                }),
                Actions.breakBlock("break sand, no ability", BlockSweeps::first, FACE),
                Step.server("one break's XP", ctx -> {
                    final float paid = ctx.xp(PrimarySkillType.EXCAVATION) - xp[0];
                    check(Math.abs(paid - base[0]) < XP_TOLERANCE, "a sand break paid " + paid + " Excavation XP, "
                            + "experience.yml says " + base[0]);
                    xp[0] = ctx.xp(PrimarySkillType.EXCAVATION);
                    damage[0] = ctx.mainHand().getDamageValue();
                }),
                Abilities.readies("ready the shovel", AbilityScenarios::third, FACE, ToolType.SHOVEL),
                Actions.breakBlock("break sand with the readied shovel", BlockSweeps::second, FACE),
                Step.server("on: three breaks' XP, the buff, the extra wear", ctx -> {
                    check(ctx.mmo().getAbilityMode(GIGA), "the readied break did not turn Giga Drill Breaker on");
                    final float paid = ctx.xp(PrimarySkillType.EXCAVATION) - xp[0];
                    check(Math.abs(paid - 3 * base[0]) < XP_TOLERANCE, "the break under Giga Drill Breaker paid "
                            + paid + " Excavation XP, not three breaks' " + 3 * base[0]);
                    final int buff = McMMOMod.getAdvancedConfig().getEnchantBuff();
                    check(efficiency(ctx, ctx.mainHand()) == buff, "the shovel has Efficiency "
                            + efficiency(ctx, ctx.mainHand()) + " under Giga Drill Breaker; advanced.yml's "
                            + "EnchantBuff is " + buff);
                    final int wear = ctx.mainHand().getDamageValue() - damage[0];
                    final int expected = 1 + McMMOMod.getGeneralConfig().getAbilityToolDamage();
                    check(wear == expected, "the shovel lost " + wear + " durability on the break, not 1 + "
                            + "Durability_Loss = " + expected);
                }),
                Abilities.ends(GIGA),
                Step.server("the buff went with it, and the cooldown runs", ctx -> {
                    check(efficiency(ctx, ctx.mainHand()) == 0, "the shovel kept Efficiency "
                            + efficiency(ctx, ctx.mainHand()) + " after Giga Drill Breaker ended");
                    check(ctx.mmo().isAbilityOnCooldown(GIGA), "Giga Drill Breaker is not on cooldown after it ended");
                    Anvils.onlyMoved(ctx, before, PrimarySkillType.EXCAVATION, "Giga Drill Breaker");
                }),
                Abilities.readiesNothing("right-click sand during the cooldown", AbilityScenarios::third, FACE,
                        ToolType.SHOVEL),
                Abilities.cooldownPassed(GIGA),
                Abilities.readies("right-click sand after the cooldown", AbilityScenarios::third, FACE,
                        ToolType.SHOVEL),
                Abilities.settle()));
    }

    /**
     * D-M4: rolls ON at a level every sand treasure allows, one break drops each of treasures.yml's sand treasures once,
     * and one break under Giga Drill Breaker drops them three times (three independent checks).
     */
    static Scenario gigaDrillTreasures() {
        final int[] perCheck = new int[1];
        return new Scenario("excavation.giga_drill.treasures", "without the ability, one check's treasures",
                List.of(
                Step.server("set up: rolls ON, a level every sand treasure allows", ctx -> {
                    shovelAndSand(ctx);
                    int level = levelForSeconds(GIGA, 5);
                    for (ExcavationTreasure treasure : sandTreasures(ctx)) {
                        level = Math.max(level, treasure.getDropLevel());
                    }
                    ctx.setLevel(PrimarySkillType.EXCAVATION, level);
                    for (ExcavationTreasure treasure : sandTreasures(ctx)) {
                        if (treasure.getDropChance() > 0.0D) {
                            perCheck[0] += treasure.getDrop().getAmount();
                        }
                    }
                    require(perCheck[0] > 0, "treasures.yml has no sand treasure");
                    Rolls.set(Rolls.Mode.ON);
                    ctx.clearAround(first(ctx), DROP_RADIUS);
                }),
                Actions.breakBlock("break sand, no ability", BlockSweeps::first, FACE),
                Step.waitTicks(2),
                Step.server("one check's treasures", ctx -> {
                    final int found = itemsBut(ctx, first(ctx), Items.SAND);
                    check(found == perCheck[0], "a sand break with rolls ON dropped " + found + " treasure items; "
                            + "treasures.yml's sand treasures at this level total " + perCheck[0]);
                    ctx.clearAround(first(ctx), DROP_RADIUS);
                }),
                Abilities.readies("ready the shovel", AbilityScenarios::third, FACE, ToolType.SHOVEL),
                Actions.breakBlock("break sand with the readied shovel", BlockSweeps::second, FACE),
                Step.waitTicks(2),
                Step.server("three checks' treasures", ctx -> {
                    check(ctx.mmo().getAbilityMode(GIGA), "the readied break did not turn Giga Drill Breaker on");
                    final int found = itemsBut(ctx, second(ctx), Items.SAND);
                    check(found == 3 * perCheck[0], "a sand break under Giga Drill Breaker dropped " + found
                            + " treasure items, not three checks' " + 3 * perCheck[0]);
                }),
                Abilities.ends(GIGA),
                Abilities.settle()));
    }

    private static List<ExcavationTreasure> sandTreasures(ScenarioContext ctx) {
        return ctx.mmo().getExcavationManager().getTreasures("sand");
    }

    // --- Tree Feller ----------------------------------------------------------------------------------------------

    /**
     * D-M5: the bottom log broken with Tree Feller on fells the trunk and its crown: every log on the ground, nothing of
     * the tree left, Woodcutting paid the first log plus each felled log's restated Tree Feller XP, and the axe worn
     * by one per vanilla break plus {@code Durability_Loss} per felled log.
     */
    static Scenario treeFeller() {
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final float[] expected = new float[1];
        final float[] xp = new float[1];
        final int[] damage = new int[1];
        return new Scenario("woodcutting.tree_feller", "a tree the player placed part of stops at that part: "
                + "woodcutting.tree_feller.player_placed", List.of(
                Step.server("set up: a 5-log oak with a crown, an iron axe", ctx -> {
                    requireUnthrottledXp();
                    Rolls.set(Rolls.Mode.OFF);
                    ctx.holdInMainHand(new ItemStack(Items.IRON_AXE));
                    trunk(ctx, 0, TRUNK);
                    crown(ctx);
                    final ExperienceConfig experience = McMMOMod.getExperienceConfig();
                    final int raw = experience.getXp(PrimarySkillType.WOODCUTTING, "Oak_Log");
                    require(raw > 0, "experience.yml pays no Woodcutting XP for an oak log");
                    int felled = 0;
                    for (int log = 0; log < TRUNK - 1; log++) {
                        felled += experience.isTreeFellerXPReduced() ? Math.max(1, raw - log * 5) : raw;
                    }
                    expected[0] = scaledXp(PrimarySkillType.WOODCUTTING, raw + felled);
                    Abilities.levelHolding(ctx, PrimarySkillType.WOODCUTTING, levelForSeconds(FELLER, 5),
                            expected[0] + 1.0F);
                    before.putAll(ctx.skillSnapshot());
                    xp[0] = ctx.xp(PrimarySkillType.WOODCUTTING);
                    damage[0] = ctx.mainHand().getDamageValue();
                }),
                Abilities.readies("ready the axe on the grass", AbilityScenarios::ground, Direction.UP, ToolType.AXE),
                Actions.breakBlock("break the bottom log", ctx -> ctx.at(2, 0, 0), FACE),
                Step.waitTicks(2),
                Step.server("the whole tree fell", ctx -> {
                    check(ctx.mmo().getAbilityMode(FELLER), "the readied break did not turn Tree Feller on");
                    final List<String> standing = new ArrayList<>();
                    for (BlockPos pos : treePositions(ctx)) {
                        final BlockState state = ctx.level().getBlockState(pos);
                        if (state.is(Blocks.OAK_LOG) || state.is(Blocks.OAK_LEAVES)) {
                            standing.add(pos.subtract(ctx.origin()).toShortString());
                        }
                    }
                    check(standing.isEmpty(), "Tree Feller left " + standing.size() + " of the tree standing: "
                            + standing);
                    final int logs = ctx.countItems(Items.OAK_LOG, ctx.at(2, 2, 0), DROP_RADIUS);
                    check(logs == TRUNK, logs + " oak logs dropped, not the trunk's " + TRUNK);
                    final float paid = ctx.xp(PrimarySkillType.WOODCUTTING) - xp[0];
                    check(Math.abs(paid - expected[0]) < XP_TOLERANCE, "the fell paid " + paid + " Woodcutting XP, "
                            + "not the first log plus each felled log's Tree Feller XP: " + expected[0]);
                    final int wear = ctx.mainHand().getDamageValue() - damage[0];
                    final int expectedWear = 1 + (TRUNK - 1) * McMMOMod.getGeneralConfig().getAbilityToolDamage();
                    check(wear == expectedWear, "the axe lost " + wear + " durability, not 1 + " + (TRUNK - 1)
                            + " x Durability_Loss = " + expectedWear);
                    Anvils.onlyMoved(ctx, before, PrimarySkillType.WOODCUTTING, "the fell");
                }),
                Abilities.ends(FELLER),
                Abilities.settle()));
    }

    /** D-M5: a log the player placed (a real place packet) is no part of the tree: it stands, the logs below it fell. */
    static Scenario treeFellerPlayerPlaced() {
        return new Scenario("woodcutting.tree_feller.player_placed", "the logs below it fell", List.of(
                Step.server("set up: a 3-log trunk, a log in hand", ctx -> {
                    Rolls.set(Rolls.Mode.OFF);
                    trunk(ctx, 0, 3);
                    ctx.setLevel(PrimarySkillType.WOODCUTTING, levelForSeconds(FELLER, 5));
                    ctx.holdInMainHand(new ItemStack(Items.OAK_LOG));
                }),
                Actions.useItemOn("place a log on top of the trunk", ctx -> ctx.at(2, 2, 0), Direction.UP),
                Step.server("the log is placed; an iron axe in hand", ctx -> {
                    require(ctx.level().getBlockState(ctx.at(2, 3, 0)).is(Blocks.OAK_LOG), "the player's log was "
                            + "not placed on the trunk");
                    ctx.holdInMainHand(new ItemStack(Items.IRON_AXE));
                }),
                Abilities.readies("ready the axe on the grass", AbilityScenarios::ground, Direction.UP, ToolType.AXE),
                Actions.breakBlock("break the bottom log", ctx -> ctx.at(2, 0, 0), FACE),
                Step.waitTicks(2),
                Step.server("the trunk fell, the player's log stands", ctx -> {
                    check(ctx.mmo().getAbilityMode(FELLER), "the readied break did not turn Tree Feller on");
                    for (int y = 1; y <= 2; y++) {
                        check(!ctx.level().getBlockState(ctx.at(2, y, 0)).is(Blocks.OAK_LOG), "the trunk's log at "
                                + "height " + y + " did not fall");
                    }
                    check(ctx.level().getBlockState(ctx.at(2, 3, 0)).is(Blocks.OAK_LOG), "Tree Feller felled the "
                            + "log the player placed");
                }),
                Abilities.ends(FELLER),
                Abilities.settle()));
    }

    /**
     * D-M5 + ruling 13: an axe too worn for the fell splinters: the fell stops (the trunk stands), the durability is
     * spent, and the player takes legacy's {@code nextInt((int) (health - 1))}, never lethal. Three trees in one
     * activation, so a mutation that drops the damage is seen (all three drawing 0 is (1/19)^3: INCONCLUSIVE).
     */
    static Scenario treeFellerSplinter() {
        final List<Integer> damage = new ArrayList<>();
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("set up: three 5-log trunks, regeneration off, a worn axe", ctx -> {
            Rolls.set(Rolls.Mode.OFF);
            for (int tree = -1; tree <= 1; tree++) {
                trunk(ctx, tree * TREE_SPACING, TRUNK);
            }
            ctx.setLevel(PrimarySkillType.WOODCUTTING, levelForSeconds(FELLER, 12));
            // The health read must be the splinter's damage, not regeneration (the C7 fall's lesson).
            ctx.server().getGameRules().set(GameRules.NATURAL_HEALTH_REGENERATION, false, ctx.server());
            ctx.holdInMainHand(wornAxe());
        }));
        steps.add(Abilities.readies("ready the axe on the grass", AbilityScenarios::ground, Direction.UP,
                ToolType.AXE));
        for (int tree = -1; tree <= 1; tree++) {
            final int dz = tree * TREE_SPACING;
            final float[] health = new float[1];
            steps.add(Step.server("tree at z " + dz + ": a worn axe, the health before", ctx -> {
                if (!ctx.mainHand().is(Items.IRON_AXE) || ctx.mainHand().getDamageValue() != wornAxe().getDamageValue()) {
                    ctx.holdInMainHand(wornAxe());
                }
                health[0] = ctx.player().getHealth();
            }));
            steps.add(Actions.breakBlock("break the bottom log at z " + dz, ctx -> ctx.at(2, 0, dz), FACE));
            steps.add(Step.server("tree at z " + dz + ": splintered", ctx -> {
                check(ctx.mmo().getAbilityMode(FELLER), "Tree Feller is not on for the tree at z " + dz);
                for (int y = 1; y < TRUNK; y++) {
                    check(ctx.level().getBlockState(ctx.at(2, y, dz)).is(Blocks.OAK_LOG), "a worn axe felled the log "
                            + "at height " + y + " of the tree at z " + dz + ": it should splinter");
                }
                check(ctx.mainHand().getDamageValue() == ctx.mainHand().getMaxDamage(), "the splintered axe is at "
                        + ctx.mainHand().getDamageValue() + " of " + ctx.mainHand().getMaxDamage() + " damage: the "
                        + "fell's durability was not spent");
                check(ctx.player().isAlive(), "the splinter killed the player");
                final float lost = health[0] - ctx.player().getHealth();
                final int bound = (int) (health[0] - 1);
                check(lost >= 0.0F && lost <= bound - 1, "the splinter took " + lost + " health from " + health[0]
                        + ": legacy's draw is 0 .. " + (bound - 1));
                damage.add(Math.round(lost));
            }));
            // Out of the hurt cooldown before the next splinter (a hit inside it can be ignored).
            steps.add(Step.waitTicks(12));
        }
        steps.add(Step.server("at least one splinter hurt", ctx -> {
            ctx.note("splinter damage " + damage);
            require(damage.stream().anyMatch(d -> d > 0), "all three splinters drew 0 damage " + damage
                    + ": the damage was not shown to be dealt");
        }));
        steps.add(Abilities.ends(FELLER));
        steps.add(Abilities.settle());
        return new Scenario("woodcutting.tree_feller.splinter", "an axe with the durability fells the tree: "
                + "woodcutting.tree_feller", steps);
    }

    /** An iron axe with 3 durability left: vanilla's break takes 1, the fell needs 4 (one per log above). */
    private static ItemStack wornAxe() {
        final ItemStack axe = new ItemStack(Items.IRON_AXE);
        axe.setDamageValue(axe.getMaxDamage() - 3);
        return axe;
    }

    /** Server: {@code logs} oak logs upward from {@code at(2, 0, dz)}, as a world-grown trunk (not player-placed). */
    private static void trunk(ScenarioContext ctx, int dz, int logs) {
        for (int y = 0; y < logs; y++) {
            ctx.place(ctx.at(2, y, dz), Blocks.OAK_LOG.defaultBlockState());
        }
    }

    /**
     * Server: a 3x3x3 crown of persistent oak leaves around the top two logs of the {@link #TRUNK} trunk at z 0 (every
     * leaf inside Tree Feller's walk, D-M5). Persistent so vanilla's decay cannot take one first.
     */
    private static void crown(ScenarioContext ctx) {
        final BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
        for (BlockPos pos : crownPositions(ctx)) {
            ctx.place(pos, leaves);
        }
    }

    private static List<BlockPos> crownPositions(ScenarioContext ctx) {
        final List<BlockPos> crown = new ArrayList<>();
        for (int x = 1; x <= 3; x++) {
            for (int y = TRUNK - 2; y <= TRUNK; y++) {
                for (int z = -1; z <= 1; z++) {
                    if (!(x == 2 && z == 0 && y < TRUNK)) {
                        crown.add(ctx.at(x, y, z));
                    }
                }
            }
        }
        return crown;
    }

    private static List<BlockPos> treePositions(ScenarioContext ctx) {
        final List<BlockPos> tree = new ArrayList<>(crownPositions(ctx));
        for (int y = 0; y < TRUNK; y++) {
            tree.add(ctx.at(2, y, 0));
        }
        return tree;
    }

    // --- Green Terra ----------------------------------------------------------------------------------------------

    /**
     * D-M7: a hoe readied on farmland (the one Herbalism ready block a hoe does not till, GitHub #1); the strike turns
     * Green Terra on and that cobblestone mossy for one wheat seed; with no seed a cobblestone stays; mature wheat
     * drops three wheat with rolls ON (two extra rounds) and is replanted with rolls OFF (Green Thumb's bypass).
     */
    static Scenario greenTerra() {
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        return new Scenario("herbalism.green_terra", "with no seed the cobblestone stays", List.of(
                Step.server("set up: farmland, cobblestone, two mature wheat, a hoe and one seed", ctx -> {
                    Rolls.set(Rolls.Mode.OFF);
                    ctx.place(ground(ctx), Blocks.FARMLAND.defaultBlockState());
                    ctx.place(first(ctx), Blocks.COBBLESTONE.defaultBlockState());
                    ctx.place(second(ctx), Blocks.COBBLESTONE.defaultBlockState());
                    for (BlockPos wheat : List.of(wheat(ctx, 1), wheat(ctx, 2))) {
                        ctx.place(wheat.below(), Blocks.FARMLAND.defaultBlockState());
                        ctx.place(wheat, Blocks.WHEAT.defaultBlockState().setValue(BlockStateProperties.AGE_7, 7));
                    }
                    ctx.holdInMainHand(new ItemStack(Items.IRON_HOE));
                    ctx.player().getInventory().setItem(nextSlot(ctx), new ItemStack(Items.WHEAT_SEEDS));
                    require(McMMOMod.getGeneralConfig().getDoubleDropsEnabled(PrimarySkillType.HERBALISM, "Wheat"),
                            "config.yml gives wheat no Herbalism bonus drops");
                    Abilities.levelHolding(ctx, PrimarySkillType.HERBALISM, levelForSeconds(SuperAbilityType.GREEN_TERRA,
                            8), 3 * expectedXp(PrimarySkillType.HERBALISM, Blocks.WHEAT) + 1.0F);
                    before.putAll(ctx.skillSnapshot());
                }),
                Abilities.readies("ready the hoe on farmland", AbilityScenarios::ground, Direction.UP, ToolType.HOE),
                Actions.strike("strike the first cobblestone", BlockSweeps::first, FACE),
                Step.server("on, the cobblestone mossy, the seed spent", ctx -> {
                    check(ctx.mmo().getAbilityMode(SuperAbilityType.GREEN_TERRA), "the readied strike on cobblestone "
                            + "did not turn Green Terra on");
                    check(ctx.level().getBlockState(first(ctx)).is(Blocks.MOSSY_COBBLESTONE), "the strike that turned "
                            + "Green Terra on left " + ctx.level().getBlockState(first(ctx)) + ", not mossy cobblestone");
                    check(ctx.countItems(Items.WHEAT_SEEDS, first(ctx), DROP_RADIUS) == 0, "the conversion did not "
                            + "spend the wheat seed");
                }),
                Actions.strike("strike the second cobblestone, no seed left", BlockSweeps::second, FACE),
                Step.server("no seed, no conversion; seeds and rolls ON for the wheat", ctx -> {
                    check(ctx.level().getBlockState(second(ctx)).is(Blocks.COBBLESTONE), "a strike with no seed "
                            + "turned the cobblestone into " + ctx.level().getBlockState(second(ctx)));
                    ctx.player().getInventory().setItem(nextSlot(ctx), new ItemStack(Items.WHEAT_SEEDS, 16));
                    Rolls.set(Rolls.Mode.ON);
                }),
                Actions.breakBlock("break mature wheat, rolls ON", ctx -> wheat(ctx, 1), FACE),
                wheatReplanted(1),
                Step.server("three wheat; rolls OFF", ctx -> {
                    final int wheat = ctx.countItems(Items.WHEAT, wheat(ctx, 1), DROP_RADIUS);
                    check(wheat == 3, "mature wheat under Green Terra with rolls ON dropped " + wheat + " wheat, not "
                            + "3 (two extra rounds)");
                    clearWheat(ctx);
                    Rolls.set(Rolls.Mode.OFF);
                }),
                Actions.breakBlock("break mature wheat, rolls OFF", ctx -> wheat(ctx, 2), FACE),
                wheatReplanted(2),
                Step.server("one wheat", ctx -> {
                    final int wheat = ctx.countItems(Items.WHEAT, wheat(ctx, 2), DROP_RADIUS);
                    check(wheat == 1, "mature wheat with rolls OFF dropped " + wheat + " wheat, not 1");
                    Anvils.onlyMoved(ctx, before, PrimarySkillType.HERBALISM, "Green Terra");
                }),
                Abilities.ends(SuperAbilityType.GREEN_TERRA),
                Abilities.settle()));
    }

    private static BlockPos wheat(ScenarioContext ctx, int which) {
        return ctx.at(2, 0, -which);
    }

    /** Green Thumb re-sets a harvested crop a second later (D-M7: always, while Green Terra is on). */
    private static Step wheatReplanted(int which) {
        return Step.untilServer("the wheat is replanted", ctx -> ctx.level().getBlockState(wheat(ctx, which))
                .is(Blocks.WHEAT), 60, Verdict.Kind.FAIL);
    }

    /** Server: every wheat item on the ground and in the inventory gone (the hoe and the seeds stay). */
    private static void clearWheat(ScenarioContext ctx) {
        for (ItemEntity item : ctx.level().getEntitiesOfClass(ItemEntity.class, box(ctx.at(2, 0, 0)))) {
            item.discard();
        }
        final Inventory inventory = ctx.player().getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(Items.WHEAT)) {
                inventory.setItem(slot, ItemStack.EMPTY);
            }
        }
    }

    private static int nextSlot(ScenarioContext ctx) {
        return (ctx.player().getInventory().getSelectedSlot() + 1) % 9;
    }

    // --- Berserk --------------------------------------------------------------------------------------------------

    /**
     * D-M8: bare fists readied on stone; one strike (no STOP: vanilla mines nothing) on dirt turns Berserk on and takes
     * the dirt at once, glass the same, and stone is not something Berserk breaks.
     */
    static Scenario berserkBlocks() {
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        return new Scenario("unarmed.berserk.blocks", "stone, which Berserk does not affect, stands", List.of(
                Step.server("set up: dirt, glass and stone, empty hands", ctx -> {
                    Rolls.set(Rolls.Mode.OFF);
                    ctx.place(first(ctx), Blocks.DIRT.defaultBlockState());
                    ctx.place(second(ctx), Blocks.GLASS.defaultBlockState());
                    ctx.place(third(ctx), Blocks.STONE.defaultBlockState());
                    ctx.setLevel(PrimarySkillType.UNARMED, levelForSeconds(SuperAbilityType.BERSERK, 8));
                    require(ctx.mainHand().isEmpty(), "the main hand is not empty");
                    before.putAll(ctx.skillSnapshot());
                }),
                Abilities.readies("ready the fists on stone", AbilityScenarios::third, FACE, ToolType.FISTS),
                Actions.strike("strike the dirt once", BlockSweeps::first, FACE),
                Step.server("on, the dirt gone at once", ctx -> {
                    check(ctx.mmo().getAbilityMode(SuperAbilityType.BERSERK), "the readied strike on dirt did not "
                            + "turn Berserk on");
                    check(!ctx.level().getBlockState(first(ctx)).is(Blocks.DIRT), "one strike under Berserk left the "
                            + "dirt standing");
                }),
                Step.waitTicks(2),
                Step.server("the dirt dropped", ctx -> check(ctx.countItems(Items.DIRT, first(ctx), DROP_RADIUS) == 1,
                        "the dirt Berserk broke dropped " + ctx.countItems(Items.DIRT, first(ctx), DROP_RADIUS)
                                + " dirt, not 1 (a normal break)")),
                Actions.strike("strike the glass once", BlockSweeps::second, FACE),
                Step.server("the glass gone at once", ctx -> check(!ctx.level().getBlockState(second(ctx))
                        .is(Blocks.GLASS), "one strike under Berserk left the glass standing")),
                Actions.strike("strike the stone once", AbilityScenarios::third, FACE),
                Step.waitTicks(10),
                Step.server("the stone stands", ctx -> {
                    check(ctx.level().getBlockState(third(ctx)).is(Blocks.STONE), "one strike under Berserk broke "
                            + "stone, which Berserk does not affect");
                    Anvils.onlyMoved(ctx, before, PrimarySkillType.UNARMED, "Berserk");
                }),
                Abilities.ends(SuperAbilityType.BERSERK),
                Abilities.settle()));
    }

    // --- shared reads ---------------------------------------------------------------------------------------------

    private static AABB box(BlockPos center) {
        return new AABB(Vec3.atCenterOf(center), Vec3.atCenterOf(center)).inflate(DROP_RADIUS);
    }

    /** Items on the ground near {@code center} and in the inventory, but the main-hand tool and {@code but}. */
    private static int itemsBut(ScenarioContext ctx, BlockPos center, Item but) {
        int count = 0;
        for (ItemEntity entity : ctx.level().getEntitiesOfClass(ItemEntity.class, box(center))) {
            if (!entity.getItem().is(but)) {
                count += entity.getItem().getCount();
            }
        }
        final Inventory inventory = ctx.player().getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            final ItemStack stack = inventory.getItem(slot);
            if (slot != inventory.getSelectedSlot() && !stack.isEmpty() && !stack.is(but)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static int efficiency(ScenarioContext ctx, ItemStack stack) {
        final Holder<Enchantment> efficiency = ctx.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.EFFICIENCY);
        return EnchantmentHelper.getItemEnchantmentLevel(efficiency, stack);
    }
}
