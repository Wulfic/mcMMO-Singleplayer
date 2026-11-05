package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.DROP_RADIUS;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.FACE;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.SWEEP_TIMEOUT_TICKS;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.configName;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.configuredChance;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.expectedXp;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.first;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.legacyPayer;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.levelThatHolds;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.name;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.placeAlone;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.requireUnthrottledXp;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.second;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.datatypes.treasure.ExcavationTreasure;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.util.skills.RankUtils;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Woodcutting and Excavation's main XP path, and the gathering rule over all four block skills (TODO.md §87.C1, owner
 * ruling: legacy rules). Every block experience.yml pays Woodcutting or Excavation for is broken alone in survival with
 * that skill's tool and must pay the skill the legacy rule names (Shroomlight and the two wart blocks: Herbalism), by
 * its configured figure. A creative break pays nothing. The tool gate is checked as a matrix of one block per skill,
 * and the three-skill blocks, against every kind of tool: the XP, and the bonus rounds and treasures each branch owns.
 * Every scenario also asserts something only mcMMO does (XP paid, a bonus round asked for), so none can pass under the
 * unhooked control.
 */
final class GatheringScenarios {

    private GatheringScenarios() {
    }

    static List<Scenario> all() {
        return List.of(
                xpEveryBlock("woodcutting.xp.every_block", PrimarySkillType.WOODCUTTING, () -> Items.NETHERITE_AXE),
                xpEveryBlock("excavation.xp.every_block", PrimarySkillType.EXCAVATION, () -> Items.NETHERITE_SHOVEL),
                creativePaysNothing(),
                xpToolGate(),
                bonusToolGate());
    }

    /** One break of the tool-gate matrix: a block and what the player holds (EMPTY = a bare hand). */
    private record Cell(Block block, Item tool) {
        ItemStack stack() {
            return tool == Items.AIR ? ItemStack.EMPTY : new ItemStack(tool);
        }

        String name() {
            return BlockSweeps.name(block) + " with " + (tool == Items.AIR ? "a bare hand" : BlockSweeps.name(tool));
        }
    }

    private static String held(ItemStack stack) {
        return stack.isEmpty() ? "a bare hand" : name(stack.getItem());
    }

    // --- every configured block ------------------------------------------------------------------------------------

    /**
     * Every block experience.yml pays {@code skill} for, broken alone in survival with {@code tool} (Efficiency V):
     * exactly the skill the legacy rule names is paid, by its configured figure times its multipliers, and no other
     * skill moves. Every roll is forced OFF, so no Archaeology treasure adds XP to an Excavation break.
     */
    static Scenario xpEveryBlock(String id, PrimarySkillType skill, Supplier<Item> tool) {
        final List<Block> blocks = new ArrayList<>();
        final List<String> elsewhere = new ArrayList<>();
        return new Scenario(id, "the unhooked control: a break nobody hooks pays nothing", SWEEP_TIMEOUT_TICKS,
                List.of(
                Step.server("check the config and list the blocks", ctx -> {
                    requireUnthrottledXp();
                    blocks.addAll(BlockSweeps.xpBlocks(skill));
                }),
                Step.each(skill + " XP blocks", ctx -> blocks, BlockSweeps::name, block -> {
                    final PrimarySkillType[] payer = new PrimarySkillType[1];
                    final float[] expected = new float[1];
                    final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
                    return Step.sequence(name(block), List.of(
                            Step.server("place it alone", ctx -> {
                                placeAlone(ctx, first(ctx), block);
                                final ItemStack stack = BlockSweeps.efficient(ctx, tool.get());
                                ctx.holdInMainHand(stack);
                                payer[0] = legacyPayer(block, stack);
                                require(payer[0] != null, "the legacy rule pays nobody for it with " + held(stack)
                                        + ", though experience.yml lists it under " + skill);
                                if (payer[0] != skill) {
                                    elsewhere.add(name(block) + " -> " + payer[0]);
                                }
                                expected[0] = expectedXp(payer[0], block);
                                levelThatHolds(ctx, payer[0], expected[0]);
                                Rolls.set(Rolls.Mode.OFF);
                                before.putAll(ctx.skillSnapshot());
                            }),
                            Actions.breakBlock("break it", BlockSweeps::first, FACE),
                            Step.server("score the XP", ctx -> {
                                Rolls.set(Rolls.Mode.NATURAL);
                                final List<String> moved = ctx.movedSince(before);
                                final float gained = ctx.xp(payer[0]);
                                check(Math.abs(gained - expected[0]) < 0.001F, payer[0] + " gained " + gained
                                        + " XP; experience.yml says " + expected[0] + " (skills that moved: " + moved
                                        + ")");
                                check(moved.size() == 1, "skills other than " + payer[0] + " moved: " + moved);
                            })));
                }),
                Step.server("name the blocks another skill is paid for", ctx -> ctx.note(elsewhere.isEmpty()
                        ? "every block paid " + skill : "paid to another skill by the legacy order: " + elsewhere))));
    }

    // --- creative --------------------------------------------------------------------------------------------------

    /**
     * Creative pays nothing (§87.A M3): an oak log cut with an axe and dirt dug with a shovel move no skill in
     * creative; the same player switched to survival is paid for both, which keeps this failing under the control.
     */
    static Scenario creativePaysNothing() {
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        return new Scenario("gathering.xp.creative",
                "the same player, switched to survival, is paid for the same two blocks", List.of(
                Step.server("set up: creative, an oak log and a dirt block", ctx -> {
                    requireUnthrottledXp();
                    levelThatHolds(ctx, PrimarySkillType.WOODCUTTING, expectedXp(PrimarySkillType.WOODCUTTING,
                            Blocks.OAK_LOG));
                    levelThatHolds(ctx, PrimarySkillType.EXCAVATION, expectedXp(PrimarySkillType.EXCAVATION,
                            Blocks.DIRT));
                    ctx.place(first(ctx), Blocks.OAK_LOG.defaultBlockState());
                    ctx.place(second(ctx), Blocks.DIRT.defaultBlockState());
                    ctx.player().setGameMode(GameType.CREATIVE);
                    Rolls.set(Rolls.Mode.OFF);
                }),
                Step.untilClient("the client plays in CREATIVE", ctx -> ctx.minecraft().gameMode != null
                        && ctx.minecraft().gameMode.getPlayerMode() == GameType.CREATIVE, 100,
                        Verdict.Kind.INCONCLUSIVE),
                Step.server("note the state; an axe", ctx -> {
                    before.putAll(ctx.skillSnapshot());
                    ctx.holdInMainHand(new ItemStack(Items.IRON_AXE));
                }),
                Actions.breakBlock("cut the log in creative", BlockSweeps::first, FACE),
                Step.server("a shovel", ctx -> ctx.holdInMainHand(new ItemStack(Items.IRON_SHOVEL))),
                Actions.breakBlock("dig the dirt in creative", BlockSweeps::second, FACE),
                Step.waitTicks(2),
                Step.server("creative paid nothing; now survival, and the blocks again", ctx -> {
                    check(ctx.movedSince(before).isEmpty(), "a creative break moved " + ctx.movedSince(before));
                    ctx.player().setGameMode(GameType.SURVIVAL);
                    ctx.place(first(ctx), Blocks.OAK_LOG.defaultBlockState());
                    ctx.place(second(ctx), Blocks.DIRT.defaultBlockState());
                    ctx.holdInMainHand(new ItemStack(Items.IRON_AXE));
                }),
                Step.untilClient("the client plays in SURVIVAL", ScenarioContext::clientInSurvival, 100,
                        Verdict.Kind.INCONCLUSIVE),
                Actions.breakBlock("cut the log in survival", BlockSweeps::first, FACE),
                Step.server("a shovel", ctx -> ctx.holdInMainHand(new ItemStack(Items.IRON_SHOVEL))),
                Actions.breakBlock("dig the dirt in survival", BlockSweeps::second, FACE),
                Step.server("survival paid both", ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    final float woodcutting = expectedXp(PrimarySkillType.WOODCUTTING, Blocks.OAK_LOG);
                    final float excavation = expectedXp(PrimarySkillType.EXCAVATION, Blocks.DIRT);
                    check(Math.abs(ctx.xp(PrimarySkillType.WOODCUTTING) - woodcutting) < 0.001F, "the log cut in "
                            + "survival paid " + ctx.xp(PrimarySkillType.WOODCUTTING) + " Woodcutting XP, not "
                            + woodcutting);
                    check(Math.abs(ctx.xp(PrimarySkillType.EXCAVATION) - excavation) < 0.001F, "the dirt dug in "
                            + "survival paid " + ctx.xp(PrimarySkillType.EXCAVATION) + " Excavation XP, not "
                            + excavation);
                })));
    }

    // --- the tool gate ---------------------------------------------------------------------------------------------

    /**
     * One block for each block skill, the three-skill Shroomlight and a flower, against every kind of tool the rule
     * tells apart and two it must not (a bare hand, a stick). Built when a scenario runs: {@code Blocks} and
     * {@code Items} need a bootstrapped Minecraft, which {@code ScenarioRegistryTest}'s JVM is not.
     */
    private static List<Cell> matrix() {
        final List<Cell> cells = new ArrayList<>();
        for (Block block : List.of(Blocks.STONE, Blocks.OAK_LOG, Blocks.DIRT, Blocks.SHROOMLIGHT, Blocks.POPPY)) {
            for (Item tool : List.of(Items.AIR, Items.STICK, Items.IRON_PICKAXE, Items.IRON_HOE, Items.IRON_AXE,
                    Items.IRON_SHOVEL)) {
                cells.add(new Cell(block, tool));
            }
        }
        return cells;
    }

    /**
     * Each matrix block broken with each tool, rolls OFF: exactly the skill the legacy rule names is paid, by its
     * configured figure, or no skill moves at all. A stone punched by hand, a log cut with a pickaxe and dirt dug with
     * an axe pay nothing; a hoe pays Mining; Shroomlight pays Herbalism whatever cuts it.
     */
    static Scenario xpToolGate() {
        return new Scenario("gathering.xp.tool_gate",
                "the cells the legacy rule pays nobody for must move no skill", SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("check the config", ctx -> requireUnthrottledXp()),
                Step.each("block x tool", ctx -> matrix(), Cell::name, cell -> {
                    final PrimarySkillType[] payer = new PrimarySkillType[1];
                    final float[] expected = new float[1];
                    final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
                    return Step.sequence(cell.name(), List.of(
                            Step.server("place it alone and take the tool", ctx -> {
                                placeAlone(ctx, first(ctx), cell.block());
                                final ItemStack stack = cell.stack();
                                ctx.holdInMainHand(stack);
                                payer[0] = legacyPayer(cell.block(), stack);
                                if (payer[0] != null) {
                                    expected[0] = expectedXp(payer[0], cell.block());
                                    levelThatHolds(ctx, payer[0], expected[0]);
                                }
                                Rolls.set(Rolls.Mode.OFF);
                                before.putAll(ctx.skillSnapshot());
                            }),
                            Actions.breakBlock("break it", BlockSweeps::first, FACE),
                            Step.server("score it", ctx -> {
                                Rolls.set(Rolls.Mode.NATURAL);
                                final List<String> moved = ctx.movedSince(before);
                                if (payer[0] == null) {
                                    check(moved.isEmpty(), "the legacy rule pays nobody, and " + moved + " moved");
                                    return;
                                }
                                final float gained = ctx.xp(payer[0]);
                                check(Math.abs(gained - expected[0]) < 0.001F, "the legacy rule pays " + payer[0]
                                        + " " + expected[0] + " XP; it gained " + gained + " (moved: " + moved + ")");
                                check(moved.size() == 1, "skills other than " + payer[0] + " moved: " + moved);
                            })));
                })));
    }

    /**
     * The tool gate for what each branch owns besides XP, every roll forced ON at the level that unlocks each skill's
     * bonus: Mining's Double Drops, Woodcutting's Harvest Lumber (below Clean Cuts) and Herbalism's Double Drops ask
     * for exactly one bonus round, and only in their own branch; Excavation's Archaeology drops a treasure only for a
     * shovel. Shroomlight cut with an axe is Herbalism's alone: one round, not Herbalism's and Woodcutting's both.
     */
    static Scenario bonusToolGate() {
        final Map<PrimarySkillType, Integer> levels = new EnumMap<>(PrimarySkillType.class);
        return new Scenario("gathering.bonus.tool_gate",
                "the cells outside a skill's branch must get no bonus round and no treasure", SWEEP_TIMEOUT_TICKS,
                List.of(
                Step.server("the levels that unlock each branch's bonus", ctx -> levels.putAll(bonusLevels(ctx))),
                Step.each("block x tool, rolls ON", ctx -> bonusCells(), Cell::name, cell -> bonusCell(cell, levels))));
    }

    /** Built when the scenario runs, as {@link #matrix()}. */
    private static List<Cell> bonusCells() {
        return List.of(
                new Cell(Blocks.STONE, Items.IRON_PICKAXE), new Cell(Blocks.STONE, Items.IRON_HOE),
                new Cell(Blocks.STONE, Items.IRON_AXE), new Cell(Blocks.STONE, Items.IRON_SHOVEL),
                new Cell(Blocks.STONE, Items.AIR),
                new Cell(Blocks.OAK_LOG, Items.IRON_AXE), new Cell(Blocks.OAK_LOG, Items.IRON_PICKAXE),
                new Cell(Blocks.OAK_LOG, Items.IRON_SHOVEL), new Cell(Blocks.OAK_LOG, Items.AIR),
                new Cell(Blocks.SHROOMLIGHT, Items.IRON_AXE), new Cell(Blocks.SHROOMLIGHT, Items.AIR),
                new Cell(Blocks.POPPY, Items.AIR), new Cell(Blocks.POPPY, Items.IRON_AXE),
                new Cell(Blocks.DIRT, Items.IRON_SHOVEL), new Cell(Blocks.DIRT, Items.IRON_PICKAXE),
                new Cell(Blocks.DIRT, Items.IRON_AXE), new Cell(Blocks.DIRT, Items.AIR));
    }

    private static Map<PrimarySkillType, Integer> bonusLevels(ScenarioContext ctx) {
        final Map<PrimarySkillType, Integer> levels = new EnumMap<>(PrimarySkillType.class);
        final int doubleDrops = Math.max(1, RankUtils.getUnlockLevel(SubSkillType.MINING_DOUBLE_DROPS));
        require(doubleDrops < RankUtils.getUnlockLevel(SubSkillType.MINING_MOTHER_LODE), "Mother Lode unlocks at or "
                + "below Double Drops, so a forced roll would triple");
        levels.put(PrimarySkillType.MINING, doubleDrops);
        // Clean Cuts has no rank of its own: it is gated on Harvest Lumber's rank 1 and rolls its own chance, as in
        // legacy (WoodcuttingManager#checkCleanCutsActivation), so from here a forced roll triples. expectedRounds says so.
        levels.put(PrimarySkillType.WOODCUTTING, Math.max(1, RankUtils.getUnlockLevel(
                SubSkillType.WOODCUTTING_HARVEST_LUMBER)));
        levels.put(PrimarySkillType.HERBALISM, Math.max(1, RankUtils.getUnlockLevel(
                SubSkillType.HERBALISM_DOUBLE_DROPS)));
        final List<ExcavationTreasure> dirt = ctx.mmo().getExcavationManager().getTreasures(name(Blocks.DIRT));
        require(!dirt.isEmpty(), "treasures.yml buries nothing in dirt, so Archaeology cannot be seen");
        levels.put(PrimarySkillType.EXCAVATION, Math.max(1, Math.max(RankUtils.getUnlockLevel(
                SubSkillType.EXCAVATION_ARCHAEOLOGY), dirt.stream().mapToInt(ExcavationTreasure::getDropLevel).min()
                .orElseThrow())));
        return levels;
    }

    private static Step bonusCell(Cell cell, Map<PrimarySkillType, Integer> levels) {
        final PrimarySkillType[] payer = new PrimarySkillType[1];
        final Set<Item> vanilla = new HashSet<>();
        final int[] rounds = new int[1];
        final int[] draws = new int[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        return Step.sequence(cell.name(), List.of(
                Step.server("place it alone, set every branch's bonus level, force every roll ON", ctx -> {
                    final BlockState state = placeAlone(ctx, first(ctx), cell.block());
                    final ItemStack stack = cell.stack();
                    ctx.holdInMainHand(stack);
                    payer[0] = legacyPayer(cell.block(), stack);
                    levels.forEach(ctx::setLevel);
                    vanilla.addAll(ctx.sampleVanillaDrops(state, first(ctx), 8).keySet());
                    before.putAll(ctx.skillSnapshot());
                    rounds[0] = ctx.forwards(ScenarioContext.BONUS_ROUNDS);
                    draws[0] = Rolls.forcedDraws();
                    Rolls.set(Rolls.Mode.ON);
                }),
                Actions.breakBlock("break it", BlockSweeps::first, FACE),
                Step.waitTicks(2),
                Step.server("score it", ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    final List<String> moved = ctx.movedSince(before);
                    final int asked = ctx.forwards(ScenarioContext.BONUS_ROUNDS) - rounds[0];
                    final int expected = expectedRounds(cell.block(), payer[0], levels);
                    final List<String> foreign = foreignItems(ctx, first(ctx), vanilla);
                    if (payer[0] == null) {
                        check(moved.isEmpty() && asked == 0 && foreign.isEmpty(), "the legacy rule gives this break "
                                + "to no skill, and it moved " + moved + ", asked for " + asked + " bonus rounds and "
                                + "dropped " + foreign);
                        return;
                    }
                    check(Rolls.forcedDraws() > draws[0], "mcMMO never rolled for it, so no branch processed it");
                    check(moved.size() == 1 && moved.get(0).startsWith(payer[0] + " "), "the legacy rule gives it "
                            + "to " + payer[0] + "; moved: " + moved);
                    check(asked == expected, payer[0] + "'s branch with every roll ON asked for " + asked + " bonus "
                            + "rounds; its own bonus gives " + expected);
                    if (payer[0] == PrimarySkillType.EXCAVATION) {
                        check(!foreign.isEmpty(), "a shovel on dirt at Excavation " + ctx.skillLevel(
                                PrimarySkillType.EXCAVATION) + " with every roll ON dropped no Archaeology treasure");
                    } else {
                        check(foreign.isEmpty(), payer[0] + "'s branch dropped " + foreign + ", which vanilla does "
                                + "not drop for it");
                    }
                })));
    }

    /**
     * The bonus rounds the paying skill's branch gives with every roll forced ON, at the levels this scenario set: none
     * unless config.yml's Bonus_Drops lists the block for that skill; else Mining's Double Drops and Herbalism's give
     * one, and Woodcutting gives Clean Cuts' two before Harvest Lumber's one, each where advanced.yml's chance at that
     * level is above zero (a forced-ON draw fires every chance above zero, never a zero one).
     */
    private static int expectedRounds(Block block, @Nullable PrimarySkillType payer,
            Map<PrimarySkillType, Integer> levels) {
        if (payer == null || !McMMOMod.getGeneralConfig().getDoubleDropsEnabled(payer, configName(block))) {
            return 0;
        }
        return switch (payer) {
            case MINING -> configuredChance(SubSkillType.MINING_DOUBLE_DROPS, levels.get(payer)) > 0 ? 1 : 0;
            case HERBALISM -> configuredChance(SubSkillType.HERBALISM_DOUBLE_DROPS, levels.get(payer)) > 0 ? 1 : 0;
            case WOODCUTTING -> configuredChance(SubSkillType.WOODCUTTING_CLEAN_CUTS, levels.get(payer)) > 0 ? 2
                    : configuredChance(SubSkillType.WOODCUTTING_HARVEST_LUMBER, levels.get(payer)) > 0 ? 1 : 0;
            default -> 0;
        };
    }

    /**
     * Items near {@code center}, or already picked up, that vanilla never drops for the broken block. The arena's
     * reset ({@code placeAlone}) left nothing but the held tool in the inventory.
     */
    private static List<String> foreignItems(ScenarioContext ctx, BlockPos center, Set<Item> vanilla) {
        final List<String> foreign = new ArrayList<>();
        for (ItemEntity entity : ctx.level().getEntitiesOfClass(ItemEntity.class,
                new AABB(Vec3.atCenterOf(center), Vec3.atCenterOf(center)).inflate(DROP_RADIUS))) {
            if (!vanilla.contains(entity.getItem().getItem())) {
                foreign.add(entity.getItem().getCount() + " " + name(entity.getItem().getItem()));
            }
        }
        final Inventory inventory = ctx.player().getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            final ItemStack stack = inventory.getItem(slot);
            if (slot != inventory.getSelectedSlot() && !stack.isEmpty() && !vanilla.contains(stack.getItem())) {
                foreign.add(stack.getCount() + " " + name(stack.getItem()) + " (picked up)");
            }
        }
        return foreign;
    }
}
