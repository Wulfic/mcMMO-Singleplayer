package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.skills.repair.repairables.Repairable;
import com.gmail.nossr50.skills.salvage.salvageables.Salvageable;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/**
 * Repair's XP path and Salvage's yield (TODO.md §87.C6a): every item mcMMO calls repairable repaired once, every one
 * it calls salvageable salvaged once, each through the confirmation's two clicks; Repair's refusals and creative;
 * Salvage's minimum level and the owner's Scrap Collector ruling (§87.C6 ruling 2). Salvage pays no XP (C6-M2), so a
 * salvage scenario's proof is the item gone and the yield on the ground. Every scenario asserts an anvil action that
 * only mcMMO performs, so none can pass under the unhooked control (the anvil is a LoaderEvents forward).
 */
final class AnvilScenarios {

    /** Seventy-odd items, four packets each. */
    private static final int SWEEP_TIMEOUT_TICKS = 20 * 60 * 6;
    private static final int TIMEOUT_TICKS = 20 * 60 * 2;
    private static final String DAMAGE = "anvil.damage";
    private static final String EXPECTED_DAMAGE = "anvil.expectedDamage";
    private static final String EXPECTED_XP = "anvil.expectedXp";
    private static final String EXPECTED_YIELD = "anvil.expectedYield";
    private static final String XP_BEFORE = "anvil.xpBefore";
    private static final String BEFORE = "anvil.before";

    private AnvilScenarios() {
    }

    static List<Scenario> all() {
        return List.of(repairEveryItem(), repairRefusals(), repairCreative(), salvageEveryItem(), salvageMinLevel(),
                salvageScrapCollector());
    }

    // --- Repair -------------------------------------------------------------------------------------------------------

    /**
     * Server thread: {@code path} in hand at half its durability, one repair material in the inventory, Repair at the
     * lowest level that holds the largest gain this repair can pay; the expected damage and XP remembered.
     */
    private static void stageRepair(ScenarioContext ctx, String path, boolean withMaterial) {
        final Repairable repairable = Anvils.repairable(path);
        final int damage = Math.max(1, repairable.getMaximumDurability() / 2);
        ctx.clearAround(Anvils.anvil(ctx), 6.0D);
        ctx.player().getInventory().clearContent();
        ctx.holdInMainHand(Anvils.damaged(path, repairable.getMaximumDurability(), damage));
        if (withMaterial) {
            ctx.player().getInventory().setItem(Anvils.MATERIAL_SLOT,
                    new ItemStack(Anvils.item(repairable.getRepairMaterial(), "the repair material")));
        }
        // The most this repair can pay is the whole damage restored; a level that holds that holds the real gain.
        BlockSweeps.levelThatHolds(ctx, PrimarySkillType.REPAIR, Anvils.repairXp(repairable, damage, 0) + 1.0F);
        final int level = ctx.skillLevel(PrimarySkillType.REPAIR);
        final int repaired = Anvils.repairedDamage(repairable, damage, level);
        ctx.remember(DAMAGE, damage);
        ctx.remember(EXPECTED_DAMAGE, repaired);
        ctx.remember(EXPECTED_XP, Anvils.repairXp(repairable, damage, repaired));
        ctx.remember(XP_BEFORE, ctx.xp(PrimarySkillType.REPAIR));
        ctx.remember(BEFORE, new Anvils.Snapshot(ctx.skillSnapshot()));
    }

    /** Click 1 armed the confirmation and changed nothing: the item, its material and Repair XP are as staged. */
    private static void repairArmedOnly(ScenarioContext ctx, String path, int materials) {
        check(ctx.mmo().getRepairManager().getLastAnvilUse() != 0, path + ": click 1 did not arm the confirmation");
        check(ctx.mainHand().getDamageValue() == ctx.recallInt(DAMAGE), path + ": click 1 repaired it to "
                + ctx.mainHand().getDamageValue() + " (from " + ctx.recallInt(DAMAGE) + "): no confirmation asked");
        check(Anvils.countInInventory(ctx, material(path)) == materials, path + ": click 1 took a material");
        check(ctx.xp(PrimarySkillType.REPAIR) == ctx.recallFloat(XP_BEFORE), path + ": click 1 paid Repair XP");
    }

    /** Click 2 repaired to the expected damage, took the one material and paid the expected XP; nothing else moved. */
    private static void repairedAndPaid(ScenarioContext ctx, String path, boolean pays) {
        final ItemStack held = ctx.mainHand();
        check(held.is(Anvils.item(path, "the item")), path + ": the hand now holds " + held);
        check(held.getDamageValue() == ctx.recallInt(EXPECTED_DAMAGE), path + ": repaired from "
                + ctx.recallInt(DAMAGE) + " to " + held.getDamageValue() + ", the config says "
                + ctx.recallInt(EXPECTED_DAMAGE));
        check(Anvils.countInInventory(ctx, material(path)) == 0, path + ": the repair material was not taken");
        final float gained = ctx.xp(PrimarySkillType.REPAIR) - ctx.recallFloat(XP_BEFORE);
        final float expected = pays ? ctx.recallFloat(EXPECTED_XP) : 0.0F;
        check(Math.abs(gained - expected) <= Math.max(0.01F, expected * 1e-5F), path + ": Repair gained " + gained
                + " XP, it must pay " + expected);
        Anvils.onlyMoved(ctx, ctx.recall(BEFORE, Anvils.Snapshot.class).skills(), PrimarySkillType.REPAIR, path);
    }

    private static Item material(String path) {
        return Anvils.item(Anvils.repairable(path).getRepairMaterial(), "the repair material");
    }

    /**
     * One staged repair: click 1 arms, click 2 repairs and pays (or, in creative, repairs and pays nothing). The item
     * is read when the steps run, never when they are built: a scenario picks its item in an earlier step.
     */
    private static Step scoredRepair(Supplier<String> path, boolean pays) {
        return Step.sequence("repair", List.of(
                Step.server("stage", ctx -> stageRepair(ctx, path.get(), true)),
                Anvils.clickPair("repair", ctx -> repairArmedOnly(ctx, path.get(), 1),
                        ctx -> repairedAndPaid(ctx, path.get(), pays))));
    }

    /**
     * Every item mcMMO calls repairable (C6-M1: 77 in the shipped file, all MinimumLevel 0), at half durability: click
     * 1 only arms, click 2 restores the configured amount (Repair Mastery included), takes one material and pays the
     * configured XP. The loaded durability must be the item's own (call 3).
     */
    static Scenario repairEveryItem() {
        return new Scenario("repair.xp.every_item", "click 1 of every pair repairs nothing and pays nothing",
                SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("the repair anvil", ctx -> {
                    Anvils.ready(ctx, Anvils.repairAnvil());
                    ctx.note("damageable items mcMMO repairs none of: " + Anvils.damageableNotRepairable());
                }),
                Step.each("repairable", ctx -> Anvils.repairables(), path -> path,
                        path -> scoredRepair(() -> path, true))));
    }

    /**
     * A full-durability item and a damaged one with no material are refused (nothing taken, no XP, damage unchanged);
     * then the damaged one with its material repairs and pays, which keeps the scenario red under the control.
     */
    static Scenario repairRefusals() {
        final String[] path = new String[1];
        return new Scenario("repair.refusals", "the same damaged item, given its material, repairs and pays",
                TIMEOUT_TICKS, List.of(
                Step.server("the repair anvil", ctx -> {
                    Anvils.ready(ctx, Anvils.repairAnvil());
                    final List<String> all = Anvils.repairables();
                    require(!all.isEmpty(), "mcMMO calls nothing repairable");
                    path[0] = all.get(0);
                }),
                Step.server("a full-durability item", ctx -> {
                    stageRepair(ctx, path[0], true);
                    ctx.mainHand().setDamageValue(0);
                    ctx.remember(DAMAGE, 0);
                }),
                Anvils.clickPair("repair at full durability", ctx -> repairArmedOnly(ctx, path[0], 1), ctx -> {
                    check(ctx.mainHand().getDamageValue() == 0, path[0] + ": a full item came back damaged");
                    check(Anvils.countInInventory(ctx, material(path[0])) == 1,
                            path[0] + ": a full-durability repair took a material");
                    check(ctx.xp(PrimarySkillType.REPAIR) == ctx.recallFloat(XP_BEFORE),
                            path[0] + ": a full-durability repair paid Repair XP");
                }),
                Step.server("a damaged item, no material", ctx -> stageRepair(ctx, path[0], false)),
                Anvils.clickPair("repair without material", ctx -> repairArmedOnly(ctx, path[0], 0), ctx -> {
                    check(ctx.mainHand().getDamageValue() == ctx.recallInt(DAMAGE),
                            path[0] + ": repaired with no material in the inventory");
                    check(ctx.xp(PrimarySkillType.REPAIR) == ctx.recallFloat(XP_BEFORE),
                            path[0] + ": paid Repair XP with no material in the inventory");
                }),
                scoredRepair(() -> path[0], true)));
    }

    /** A creative repair restores the item and pays nothing (§87.A M3); the same in survival pays. */
    static Scenario repairCreative() {
        final String[] path = new String[1];
        return new Scenario("repair.xp.creative", "the same repair in survival pays", TIMEOUT_TICKS, List.of(
                Step.server("the repair anvil; creative", ctx -> {
                    Anvils.ready(ctx, Anvils.repairAnvil());
                    final List<String> all = Anvils.repairables();
                    require(!all.isEmpty(), "mcMMO calls nothing repairable");
                    path[0] = all.get(0);
                    ctx.player().setGameMode(GameType.CREATIVE);
                }),
                Step.untilClient("the client plays in CREATIVE", c -> c.minecraft().gameMode != null
                        && c.minecraft().gameMode.getPlayerMode() == GameType.CREATIVE, 100, Verdict.Kind.INCONCLUSIVE),
                Step.sequence("creative", List.of(
                        Step.server("stage", ctx -> stageRepair(ctx, path[0], true)),
                        Anvils.clickPair("repair in creative", ctx -> repairArmedOnly(ctx, path[0], 1),
                                ctx -> repairedAndPaid(ctx, path[0], false)))),
                Step.server("back to survival", ctx -> ctx.player().setGameMode(GameType.SURVIVAL)),
                Step.untilClient("the client plays in SURVIVAL", ScenarioContext::clientInSurvival, 100,
                        Verdict.Kind.INCONCLUSIVE),
                Step.sequence("survival", List.of(
                        Step.server("stage", ctx -> stageRepair(ctx, path[0], true)),
                        Anvils.clickPair("repair in survival", ctx -> repairArmedOnly(ctx, path[0], 1),
                                ctx -> repairedAndPaid(ctx, path[0], true))))));
    }

    // --- Salvage ------------------------------------------------------------------------------------------------------

    /** Server thread: {@code path} in hand with {@code damage} taken, the expected yield at the current level remembered. */
    private static void stageSalvage(ScenarioContext ctx, String path, int damage) {
        final Salvageable salvageable = Anvils.salvageable(path);
        ctx.clearAround(Anvils.anvil(ctx), 6.0D);
        ctx.player().getInventory().clearContent();
        ctx.holdInMainHand(Anvils.damaged(path, salvageable.getMaximumDurability(), damage));
        ctx.remember(EXPECTED_YIELD, Anvils.salvageYield(salvageable, damage,
                ctx.skillLevel(PrimarySkillType.SALVAGE)));
        ctx.remember(BEFORE, new Anvils.Snapshot(ctx.skillSnapshot()));
    }

    private static Item yieldItem(String path) {
        return Anvils.item(Anvils.salvageable(path).getSalvageMaterial(), "the salvage material");
    }

    /** Click 1 armed the confirmation and changed nothing: the item is still in hand and nothing popped. */
    private static void salvageArmedOnly(ScenarioContext ctx, String path) {
        check(ctx.mmo().getSalvageManager().getLastAnvilUse() != 0, path + ": click 1 did not arm the confirmation");
        check(ctx.mainHand().is(Anvils.item(path, "the item")), path + ": click 1 salvaged it: no confirmation asked");
        check(Anvils.yieldCount(ctx, yieldItem(path)) == 0, path + ": click 1 popped a yield");
    }

    /** Click 2 took the item and popped exactly the expected yield, or (yield 0) refused it whole; nothing moved. */
    private static void salvagedOrRefused(ScenarioContext ctx, String path, int level) {
        final int expected = ctx.recallInt(EXPECTED_YIELD);
        final int popped = Anvils.yieldCount(ctx, yieldItem(path));
        if (expected == 0) {
            check(ctx.mainHand().is(Anvils.item(path, "the item")), path + ": refused as too damaged, yet taken");
            check(popped == 0, path + ": refused as too damaged, yet " + popped + " popped");
        } else {
            check(ctx.mainHand().isEmpty(), path + ": still in hand after click 2 (" + ctx.mainHand() + ")");
            check(popped == expected, path + ": salvage at level " + level + " popped " + popped + " "
                    + yieldItem(path) + ", the config says " + expected);
        }
        Anvils.onlyMoved(ctx, ctx.recall(BEFORE, Anvils.Snapshot.class).skills(), null, path + "'s salvage (Salvage pays no XP)");
    }

    /** The level every salvageable is allowed at and Scrap Collector's top rank reached: the sweep's level. */
    private static int sweepLevel(List<String> paths) {
        int level = Anvils.unlockLevel(SubSkillType.SALVAGE_SCRAP_COLLECTOR,
                SubSkillType.SALVAGE_SCRAP_COLLECTOR.getNumRanks());
        for (String path : paths) {
            level = Math.max(level, Anvils.salvageable(path).getMinimumLevel());
        }
        return level;
    }

    /**
     * Every item mcMMO calls salvageable (C6-M2: 73 in the shipped file), a quarter damaged, at a Salvage level every
     * one is allowed at: click 1 only arms, click 2 takes the item and pops MaximumQuantity x the durability left,
     * rounded down, capped by Scrap Collector; a yield of 0 is refused whole. Salvage pays no XP: nothing moves.
     */
    static Scenario salvageEveryItem() {
        final int[] level = new int[1];
        return new Scenario("salvage.every_item", "click 1 of every pair takes nothing and pops nothing",
                SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("the salvage anvil, Repair = Fishing = the sweep level", ctx -> {
                    Anvils.ready(ctx, Anvils.salvageAnvil());
                    level[0] = sweepLevel(Anvils.salvageables());
                    Anvils.salvageLevel(ctx, level[0]);
                    ctx.note("Salvage " + level[0] + ", Scrap Collector limit " + Anvils.salvageLimit(level[0]));
                }),
                Step.each("salvageable", ctx -> Anvils.salvageables(), path -> path, path -> Step.sequence(path,
                        List.of(Step.server("stage " + path, ctx -> stageSalvage(ctx, path,
                                        Anvils.salvageable(path).getMaximumDurability() / 4)),
                                Anvils.clickPair("salvage " + path, ctx -> salvageArmedOnly(ctx, path),
                                        ctx -> salvagedOrRefused(ctx, path, level[0])))))));
    }

    /**
     * The salvageable with the highest MinimumLevel, one level below it (Scrap Collector unlocked): refused, the item
     * kept, nothing popped; at its MinimumLevel it salvages.
     */
    static Scenario salvageMinLevel() {
        final String[] path = new String[1];
        final int[] min = new int[1];
        return new Scenario("salvage.min_level", "at the item's MinimumLevel the same salvage pops its yield",
                TIMEOUT_TICKS, List.of(
                Step.server("the salvage anvil; the item with the highest MinimumLevel", ctx -> {
                    Anvils.ready(ctx, Anvils.salvageAnvil());
                    for (String candidate : Anvils.salvageables()) {
                        final int candidateMin = Anvils.salvageable(candidate).getMinimumLevel();
                        if (candidateMin > min[0]) {
                            min[0] = candidateMin;
                            path[0] = candidate;
                        }
                    }
                    require(path[0] != null, "no salvageable has a MinimumLevel above 0 in salvage.vanilla.yml");
                    require(min[0] - 1 >= Anvils.unlockLevel(SubSkillType.SALVAGE_SCRAP_COLLECTOR, 1),
                            path[0] + "'s MinimumLevel " + min[0] + " leaves no level below it with Scrap Collector");
                    Anvils.salvageLevel(ctx, min[0] - 1);
                    stageSalvage(ctx, path[0], 0);
                }),
                Anvils.clickPair("salvage below MinimumLevel", ctx -> salvageArmedOnly(ctx, path[0]), ctx -> {
                    check(ctx.mainHand().is(Anvils.item(path[0], "the item")), path[0] + ": salvaged at Salvage "
                            + (min[0] - 1) + ", below its MinimumLevel " + min[0]);
                    check(Anvils.yieldCount(ctx, yieldItem(path[0])) == 0, path[0] + ": popped a yield below its "
                            + "MinimumLevel");
                }),
                Step.server("at MinimumLevel", ctx -> {
                    Anvils.salvageLevel(ctx, min[0]);
                    stageSalvage(ctx, path[0], 0);
                    require(ctx.recallInt(EXPECTED_YIELD) > 0, path[0] + " yields nothing at its MinimumLevel");
                }),
                Anvils.clickPair("salvage at MinimumLevel", ctx -> salvageArmedOnly(ctx, path[0]),
                        ctx -> salvagedOrRefused(ctx, path[0], min[0]))));
    }

    /**
     * The owner's ruling (§87.C6 ruling 2): at Salvage 0, before Scrap Collector rank 1, the gold block does nothing,
     * the clock is not even armed and the item stays; at rank 1 the same undamaged item salvages for exactly 1.
     */
    static Scenario salvageScrapCollector() {
        final String[] path = new String[1];
        return new Scenario("salvage.scrap_collector", "at Scrap Collector rank 1 the same item salvages for 1",
                TIMEOUT_TICKS, List.of(
                Step.server("the salvage anvil; Salvage 0", ctx -> {
                    Anvils.ready(ctx, Anvils.salvageAnvil());
                    for (String candidate : Anvils.salvageables()) {
                        final Salvageable salvageable = Anvils.salvageable(candidate);
                        if (salvageable.getMinimumLevel() == 0 && salvageable.getMaximumQuantity() >= 2) {
                            path[0] = candidate;
                            break;
                        }
                    }
                    require(path[0] != null, "no salvageable at MinimumLevel 0 yields 2 or more");
                    Anvils.salvageLevel(ctx, 0);
                    require(Anvils.rankAt(SubSkillType.SALVAGE_SCRAP_COLLECTOR, 0) == 0,
                            "skillranks.yml unlocks Scrap Collector at level 0: ruling 2 cannot be reached");
                    stageSalvage(ctx, path[0], 0);
                }),
                Anvils.clickPair("salvage at Salvage 0", ctx -> {
                    check(ctx.mmo().getSalvageManager().getLastAnvilUse() == 0, path[0] + ": a Salvage-0 click armed "
                            + "the confirmation (ruling 2: the click is not mcMMO's)");
                    check(ctx.mainHand().is(Anvils.item(path[0], "the item")), path[0] + ": taken at Salvage 0");
                }, ctx -> {
                    check(ctx.mainHand().is(Anvils.item(path[0], "the item")), path[0] + ": taken at Salvage 0, "
                            + "before Scrap Collector rank 1 (ruling 2)");
                    check(Anvils.yieldCount(ctx, yieldItem(path[0])) == 0, path[0] + ": popped a yield at Salvage 0");
                }),
                Step.server("Scrap Collector rank 1", ctx -> {
                    final int rankOne = Anvils.unlockLevel(SubSkillType.SALVAGE_SCRAP_COLLECTOR, 1);
                    Anvils.salvageLevel(ctx, rankOne);
                    require(Anvils.salvageLimit(rankOne) == 1, "Scrap Collector's rank-1 level " + rankOne
                            + " is also a higher rank's");
                    stageSalvage(ctx, path[0], 0);
                    require(ctx.recallInt(EXPECTED_YIELD) == 1, path[0] + " would not be capped at 1 at rank 1");
                }),
                Anvils.clickPair("salvage at Scrap Collector rank 1", ctx -> salvageArmedOnly(ctx, path[0]),
                        ctx -> salvagedOrRefused(ctx, path[0],
                                Anvils.unlockLevel(SubSkillType.SALVAGE_SCRAP_COLLECTOR, 1)))));
    }
}
