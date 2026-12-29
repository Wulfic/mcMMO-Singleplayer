package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.clientsmoke.scenario.mixin.AlchemyListenerProbeAccessor;
import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.skills.repair.repairables.Repairable;
import com.gmail.nossr50.skills.salvage.salvageables.Salvageable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Super Repair, Arcane Forging, Arcane Salvage and Catalysis (TODO.md §87.E2b). Every chance is read from the loaded
 * advanced.yml and skillranks.yml, every enchantment's maximum from vanilla, every brew length measured on an unowned
 * twin stand: none is asked of mcMMO's managers.
 *
 * <p>The "one level lower" outcomes need a roll that succeeds and then one that fails, so those rounds use a draw
 * PATTERN ({@link Rolls#cycle}). 🔑 Only uniform patterns are used, on enchantments all above level 1: then a port that
 * draws the second roll eagerly and legacy, which drew it only when reached, consume the same two draws per
 * enchantment, and the round reads {@link Rolls#forcedDraws()} to prove the pattern stayed aligned. A level-1
 * enchantment is staged alone, where alignment cannot matter.
 */
final class RepairAlchemyBonusScenarios {

    private static final int TIMEOUT_TICKS = 20 * 60 * 2;
    /** Eight ranks, four rounds each, two packets a round. */
    private static final int LADDER_TIMEOUT_TICKS = 20 * 60 * 6;
    /** Three brews of at most vanilla's length, back to back. */
    private static final int BREW_TIMEOUT_TICKS = 20 * 60 * 3;
    private static final String DAMAGE = "e2b.damage";
    private static final String EXPECTED_DAMAGE = "e2b.expectedDamage";
    private static final String EXPECTED_XP = "e2b.expectedXp";
    private static final String XP_BEFORE = "e2b.xpBefore";
    private static final String BEFORE = "e2b.before";
    private static final String ENCHANTS = "e2b.enchants";
    private static final String DRAWS_BEFORE = "e2b.drawsBefore";
    private static final String EXPECTED_YIELD = "e2b.expectedYield";

    private RepairAlchemyBonusScenarios() {
    }

    static List<Scenario> all() {
        return List.of(superRepair(), superRepairRate(), arcaneForging(), arcaneForgingRate(), arcaneSalvage(),
                arcaneSalvageRate(), catalysis());
    }

    // --- the draws ------------------------------------------------------------------------------------------------

    private static Runnable mode(Rolls.Mode mode) {
        return () -> Rolls.set(mode);
    }

    private static Runnable force(double draw) {
        return () -> Rolls.force(draw);
    }

    private static Runnable cycle(double first, double second) {
        return () -> Rolls.cycle(first, second);
    }

    /** A chance with a draw of room on both sides, else no rate can be pinned at it. */
    private static void requireRoom(double chance, String what) {
        require(chance - Rolls.BOUNDARY > 0.0D && chance + Rolls.BOUNDARY <= 1.0D, what + " is " + chance
                + ", with no room for a draw on both sides");
    }

    // --- the enchantments -----------------------------------------------------------------------------------------

    /** An enchantment and the level it goes on at (one of the three above its maximum, on purpose). */
    private record Ench(ResourceKey<Enchantment> key, int level) {
    }

    /** What must be on the item (or the book) after the action, by enchantment id. */
    private record Enchants(Map<String, Integer> levels) {
    }

    /** Built when a step runs, never when the scenario is: the registry test has no Minecraft bootstrapped. */
    private static List<Ench> three() {
        return List.of(new Ench(Enchantments.SHARPNESS, 3), new Ench(Enchantments.UNBREAKING, 5),
                new Ench(Enchantments.EFFICIENCY, 4));
    }

    private static List<Ench> levelOne() {
        return List.of(new Ench(Enchantments.MENDING, 1));
    }

    private static Holder<Enchantment> holder(ScenarioContext ctx, ResourceKey<Enchantment> key) {
        return ctx.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    private static void enchant(ScenarioContext ctx, ItemStack stack, List<Ench> on) {
        for (Ench ench : on) {
            stack.enchant(holder(ctx, ench.key()), ench.level());
        }
    }

    /** Id to level, as vanilla reads the stack (an enchanted book's stored enchantments included). */
    private static Map<String, Integer> enchantsOf(ItemStack stack) {
        final ItemEnchantments enchants = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        final Map<String, Integer> levels = new TreeMap<>();
        for (Holder<Enchantment> enchantment : enchants.keySet()) {
            levels.put(enchantment.getRegisteredName(), enchants.getLevel(enchantment));
        }
        return levels;
    }

    /**
     * Each enchantment at its level clamped to vanilla's maximum (experience.yml {@code ExploitFix.UnsafeEnchantments}
     * off, the shipped value, checked here), {@code lower} levels down.
     */
    private static Map<String, Integer> expected(ScenarioContext ctx, List<Ench> on, int lower) {
        require(!McMMOMod.getExperienceConfig().allowUnsafeEnchantments(), "experience.yml allows unsafe "
                + "enchantments, so an over-maximum level is not clamped");
        final Map<String, Integer> levels = new TreeMap<>();
        for (Ench ench : on) {
            final Holder<Enchantment> enchantment = holder(ctx, ench.key());
            levels.put(enchantment.getRegisteredName(),
                    Math.min(ench.level(), enchantment.value().getMaxLevel()) - lower);
        }
        return levels;
    }

    /**
     * The three must stay above level 1 after the clamp (so the two-draw patterns are uniform) and one must be above
     * its maximum (so the clamp is exercised).
     */
    private static void requireThreeShape(ScenarioContext ctx) {
        boolean clamped = false;
        for (Ench ench : three()) {
            final int max = holder(ctx, ench.key()).value().getMaxLevel();
            require(Math.min(ench.level(), max) > 1, ench.key() + " at " + ench.level() + " clamps to " + max
                    + ", not above level 1");
            clamped |= ench.level() > max;
        }
        require(clamped, "none of the three is above its maximum on this version: the clamp goes unexercised");
    }

    /** Draws forced since the action was staged; a pattern round requires exactly its own. */
    private static void checkDraws(ScenarioContext ctx, int expected, String what) {
        if (expected < 0) {
            return;
        }
        final int drawn = Rolls.forcedDraws() - ctx.recallInt(DRAWS_BEFORE);
        check(drawn == expected, what + ": " + drawn + " rolls drawn, the round's pattern assumes " + expected
                + " (the pattern is misaligned, or mcMMO rolls a different number of times)");
    }

    // --- Repair: staging -------------------------------------------------------------------------------------------

    /** Server thread: the first repairable that {@code fits} accepts, in registry order. */
    private static String firstRepairable(Predicate<Repairable> fits, String why) {
        for (String path : Anvils.repairables()) {
            if (fits.test(Anvils.repairable(path))) {
                return path;
            }
        }
        throw new Verdict.Inconclusive("no repairable " + why);
    }

    /** Server thread: {@code path} with {@code damage} taken, {@code on} put on it, in hand; one material beside it. */
    private static void stageRepairItem(ScenarioContext ctx, String path, int damage, List<Ench> on) {
        final Repairable repairable = Anvils.repairable(path);
        ctx.clearAround(Anvils.anvil(ctx), 6.0D);
        ctx.player().getInventory().clearContent();
        final ItemStack item = Anvils.damaged(path, repairable.getMaximumDurability(), damage);
        enchant(ctx, item, on);
        ctx.holdInMainHand(item);
        ctx.player().getInventory().setItem(Anvils.MATERIAL_SLOT,
                new ItemStack(Anvils.item(repairable.getRepairMaterial(), "the repair material")));
        ctx.remember(DAMAGE, damage);
    }

    /** Click 1 only armed the confirmation: the item is as staged and nothing rolled. */
    private static void repairArmed(ScenarioContext ctx, String path) {
        check(ctx.mmo().getRepairManager().getLastAnvilUse() != 0, path + ": click 1 did not arm the confirmation");
        check(ctx.mainHand().getDamageValue() == ctx.recallInt(DAMAGE), path + ": click 1 repaired it");
        check(Rolls.forcedDraws() == ctx.recallInt(DRAWS_BEFORE), path + ": click 1 rolled");
    }

    // --- Super Repair ----------------------------------------------------------------------------------------------

    /** One repair: the Repair level, the draws, and whether Super Repair must double it. */
    private record RepairRound(String name, int level, Runnable rolls, boolean doubled) {
    }

    /**
     * Server thread: {@code path} one point short of broken, so a doubled repair still leaves damage; the damage and XP
     * the round must come to remembered.
     */
    private static void stageSuperRepair(ScenarioContext ctx, String path, RepairRound round) {
        final Repairable repairable = Anvils.repairable(path);
        final int damage = repairable.getMaximumDurability() - 1;
        stageRepairItem(ctx, path, damage, List.of());
        ctx.setLevel(PrimarySkillType.REPAIR, round.level());
        final int amount = Anvils.repairAmount(repairable, round.level()) * (round.doubled() ? 2 : 1);
        final int repaired = Math.max(damage - amount, 0);
        final float xp = Anvils.repairXp(repairable, damage, repaired);
        require(ctx.profile().getXpToLevel(PrimarySkillType.REPAIR) > xp, "Repair " + round.level()
                + " cannot hold a gain of " + xp + " XP");
        ctx.remember(EXPECTED_DAMAGE, repaired);
        ctx.remember(EXPECTED_XP, xp);
        ctx.remember(XP_BEFORE, ctx.xp(PrimarySkillType.REPAIR));
        ctx.remember(BEFORE, new Anvils.Snapshot(ctx.skillSnapshot()));
        round.rolls().run();
        ctx.remember(DRAWS_BEFORE, Rolls.forcedDraws());
    }

    /** Click 2 restored exactly the round's amount and paid its XP; only Repair moved. */
    private static void superRepaired(ScenarioContext ctx, String path, RepairRound round) {
        final ItemStack held = ctx.mainHand();
        check(held.is(Anvils.item(path, "the item")), path + ": the hand now holds " + held);
        check(held.getDamageValue() == ctx.recallInt(EXPECTED_DAMAGE), round.name() + ": " + path + " repaired from "
                + ctx.recallInt(DAMAGE) + " to " + held.getDamageValue() + ", " + (round.doubled() ? "twice " : "")
                + "the configured amount leaves " + ctx.recallInt(EXPECTED_DAMAGE));
        final float gained = ctx.xp(PrimarySkillType.REPAIR) - ctx.recallFloat(XP_BEFORE);
        final float expected = ctx.recallFloat(EXPECTED_XP);
        check(Math.abs(gained - expected) <= Math.max(0.01F, expected * 1e-5F), round.name() + ": Repair gained "
                + gained + " XP, the damage restored pays " + expected);
        Anvils.onlyMoved(ctx, ctx.recall(BEFORE, Anvils.Snapshot.class).skills(), PrimarySkillType.REPAIR, path);
    }

    private static Step superRepairRound(Supplier<String> path, RepairRound round) {
        return Step.sequence(round.name(), List.of(
                Step.server("stage", ctx -> stageSuperRepair(ctx, path.get(), round)),
                Anvils.clickPair(round.name(), ctx -> repairArmed(ctx, path.get()),
                        ctx -> superRepaired(ctx, path.get(), round))));
    }

    /** Server thread: an unenchanted repairable whose repair, doubled at {@code level}, still leaves damage. */
    private static String doublingRoom(int level) {
        return firstRepairable(r -> Anvils.repairAmount(r, level) > 0
                        && 2 * Anvils.repairAmount(r, level) < r.getMaximumDurability() - 1,
                "has room for a doubled repair at Repair " + level);
    }

    /**
     * Rolls ON: one below Super Repair's rank 1 the repair restores Repair Mastery's amount; at rank 1 twice it. Both
     * pay the XP of the damage actually restored.
     */
    static Scenario superRepair() {
        final String[] path = new String[1];
        final List<RepairRound> rounds = new ArrayList<>();
        return new Scenario("repair.super_repair", "at Super Repair's rank 1 the same repair restores twice the amount",
                TIMEOUT_TICKS, List.of(
                Step.server("the repair anvil; an item a doubled repair does not fill", ctx -> {
                    Anvils.ready(ctx, Anvils.repairAnvil());
                    final int unlock = Anvils.unlockLevel(SubSkillType.REPAIR_SUPER_REPAIR, 1);
                    require(unlock >= 1, "skillranks.yml unlocks Super Repair at " + unlock + ": no level is below it");
                    path[0] = doublingRoom(unlock);
                    rounds.add(new RepairRound("Repair " + (unlock - 1) + " (below rank 1), rolls ON", unlock - 1,
                            mode(Rolls.Mode.ON), false));
                    rounds.add(new RepairRound("Repair " + unlock + " (rank 1), rolls ON", unlock,
                            mode(Rolls.Mode.ON), true));
                }),
                Step.each("round", ctx -> rounds, RepairRound::name, round -> superRepairRound(() -> path[0], round))));
    }

    /** Repair at MaxBonusLevel / 2, p from advanced.yml: a draw just below p doubles, one just above does not. */
    static Scenario superRepairRate() {
        final String[] path = new String[1];
        final List<RepairRound> rounds = new ArrayList<>();
        return new Scenario("repair.super_repair.rate", "a draw just above the configured chance repairs once",
                TIMEOUT_TICKS, List.of(
                Step.server("the boundaries advanced.yml implies", ctx -> {
                    Anvils.ready(ctx, Anvils.repairAnvil());
                    final SubSkillType superRepair = SubSkillType.REPAIR_SUPER_REPAIR;
                    final int level = McMMOMod.getAdvancedConfig().getMaxBonusLevel(superRepair) / 2;
                    require(level >= Anvils.unlockLevel(superRepair, 1), "halfway to MaxBonusLevel (" + level
                            + ") is below Super Repair's rank 1");
                    final double chance = BlockSweeps.configuredChance(superRepair, level);
                    requireRoom(chance, "Super Repair's chance at " + level);
                    path[0] = doublingRoom(level);
                    rounds.add(new RepairRound("Repair " + level + ", a draw just below the chance " + chance, level,
                            force(chance - Rolls.BOUNDARY), true));
                    rounds.add(new RepairRound("Repair " + level + ", a draw just above the chance " + chance, level,
                            force(chance + Rolls.BOUNDARY), false));
                }),
                Step.each("round", ctx -> rounds, RepairRound::name, round -> superRepairRound(() -> path[0], round))));
    }

    // --- Arcane Forging --------------------------------------------------------------------------------------------

    /**
     * One repair of an enchanted item: the Repair level, the draws, what goes on, how many levels each must come off
     * ({@code lost}: none may be left), and the rolls the round must draw (-1: not counted).
     */
    private record ForgeRound(String name, int level, Runnable rolls, List<Ench> on, int lower, boolean lost,
            int draws) {
    }

    private static void stageForge(ScenarioContext ctx, String path, ForgeRound round) {
        final Repairable repairable = Anvils.repairable(path);
        stageRepairItem(ctx, path, Math.max(1, repairable.getMaximumDurability() / 2), round.on());
        ctx.setLevel(PrimarySkillType.REPAIR, round.level());
        ctx.remember(ENCHANTS, new Enchants(round.lost() ? Map.of() : expected(ctx, round.on(), round.lower())));
        round.rolls().run();
        ctx.remember(DRAWS_BEFORE, Rolls.forcedDraws());
    }

    /** Click 2 repaired the item and left exactly the round's enchantments. */
    private static void forged(ScenarioContext ctx, String path, ForgeRound round) {
        final ItemStack held = ctx.mainHand();
        check(held.is(Anvils.item(path, "the item")), round.name() + ": the hand now holds " + held);
        check(held.getDamageValue() < ctx.recallInt(DAMAGE), round.name() + ": " + path + " was not repaired");
        final Map<String, Integer> left = enchantsOf(held);
        final Map<String, Integer> expected = ctx.recall(ENCHANTS, Enchants.class).levels();
        check(left.equals(expected), round.name() + ": the repaired item carries " + left + ", must carry "
                + expected);
        checkDraws(ctx, round.draws(), round.name());
    }

    private static Step forgeRound(Supplier<String> path, ForgeRound round) {
        return Step.sequence(round.name(), List.of(
                Step.server("stage", ctx -> stageForge(ctx, path.get(), round)),
                Anvils.clickPair(round.name(), ctx -> repairArmed(ctx, path.get()),
                        ctx -> forged(ctx, path.get(), round))));
    }

    /**
     * One below Arcane Forging's rank 1, rolls ON: every enchantment stripped. Rank 1, ON: all kept, the over-maximum
     * one at its maximum. Rank 1, OFF: none left. Rank 1, kept then not spared: each one level lower. A level-1
     * enchantment alone under that pattern: kept at 1.
     */
    static Scenario arcaneForging() {
        final String[] path = new String[1];
        final List<ForgeRound> rounds = new ArrayList<>();
        return new Scenario("repair.arcane_forging", "at rank 1 with rolls ON the same repair keeps every enchantment",
                TIMEOUT_TICKS, List.of(
                Step.server("the repair anvil; the rounds", ctx -> {
                    Anvils.ready(ctx, Anvils.repairAnvil());
                    requireThreeShape(ctx);
                    final SubSkillType forging = SubSkillType.REPAIR_ARCANE_FORGING;
                    final int one = Anvils.unlockLevel(forging, 1);
                    require(one >= 1, "skillranks.yml unlocks Arcane Forging at " + one + ": no level is below it");
                    require(one < Anvils.unlockLevel(SubSkillType.REPAIR_SUPER_REPAIR, 1), "Arcane Forging's rank 1 ("
                            + one + ") reaches Super Repair, whose roll would join the pattern");
                    path[0] = firstRepairable(r -> r.getMaximumDurability() >= 2, "can be half damaged");
                    final int n = three().size();
                    final double on = Rolls.Mode.ON.draw();
                    final double off = Rolls.Mode.OFF.draw();
                    rounds.add(new ForgeRound("Repair " + (one - 1) + " (rank 0), rolls ON", one - 1,
                            mode(Rolls.Mode.ON), three(), 0, true, 0));
                    rounds.add(new ForgeRound("Repair " + one + " (rank 1), rolls ON", one, mode(Rolls.Mode.ON),
                            three(), 0, false, 2 * n));
                    rounds.add(new ForgeRound("Repair " + one + " (rank 1), rolls OFF", one, mode(Rolls.Mode.OFF),
                            three(), 0, true, -1));
                    rounds.add(new ForgeRound("Repair " + one + " (rank 1), kept then not spared", one,
                            cycle(on, off), three(), 1, false, 2 * n));
                    rounds.add(new ForgeRound("Repair " + one + " (rank 1), a level-1 enchantment alone, kept then "
                            + "not spared", one, cycle(on, off), levelOne(), 0, false, -1));
                }),
                Step.each("round", ctx -> rounds, ForgeRound::name, round -> forgeRound(() -> path[0], round))));
    }

    /**
     * Every rank at its unlock level, its keep and spare chances from advanced.yml (spare = 100 − Downgrades_Chance):
     * a draw just below keep keeps all at full level, just above keeps none; kept, a spare draw just below spare keeps
     * all at full level, just above lowers each by one.
     */
    static Scenario arcaneForgingRate() {
        final String[] path = new String[1];
        final List<ForgeRound> rounds = new ArrayList<>();
        return new Scenario("repair.arcane_forging.rate", "a draw just past each rank's chance changes the outcome",
                LADDER_TIMEOUT_TICKS, List.of(
                Step.server("the boundaries advanced.yml implies, rank by rank", ctx -> {
                    Anvils.ready(ctx, Anvils.repairAnvil());
                    requireThreeShape(ctx);
                    path[0] = firstRepairable(r -> r.getMaximumDurability() >= 2, "can be half damaged");
                    final AdvancedConfig advanced = McMMOMod.getAdvancedConfig();
                    final SubSkillType forging = SubSkillType.REPAIR_ARCANE_FORGING;
                    final int superRepair = Anvils.unlockLevel(SubSkillType.REPAIR_SUPER_REPAIR, 1);
                    final int n = three().size();
                    final double on = Rolls.Mode.ON.draw();
                    for (int rank = 1; rank <= forging.getNumRanks(); rank++) {
                        final int level = Anvils.unlockLevel(forging, rank);
                        require(Anvils.rankAt(forging, level) == rank, "Repair " + level + " is Arcane Forging rank "
                                + Anvils.rankAt(forging, level) + ", not " + rank);
                        final double keep = advanced.getArcaneForgingKeepEnchantsChance(rank) / 100.0D;
                        final double spare = 1.0D - advanced.getArcaneForgingDowngradeChance(rank) / 100.0D;
                        requireRoom(keep, "rank " + rank + "'s keep chance");
                        requireRoom(spare, "rank " + rank + "'s spare chance");
                        require(keep < spare, "rank " + rank + " keeps (" + keep + ") at or above sparing (" + spare
                                + "): a draw just below keep would also lower");
                        // Super Repair's roll comes after the enchantments' once it unlocks; only its count matters.
                        final int draws = 2 * n + (level >= superRepair ? 1 : 0);
                        final String at = "rank " + rank + " (Repair " + level + "), ";
                        rounds.add(new ForgeRound(at + "draw just below keep " + keep, level,
                                force(keep - Rolls.BOUNDARY), three(), 0, false, draws));
                        rounds.add(new ForgeRound(at + "draw just above keep " + keep, level,
                                force(keep + Rolls.BOUNDARY), three(), 0, true, -1));
                        rounds.add(new ForgeRound(at + "kept, spare draw just below " + spare, level,
                                cycle(on, spare - Rolls.BOUNDARY), three(), 0, false, draws));
                        rounds.add(new ForgeRound(at + "kept, spare draw just above " + spare, level,
                                cycle(on, spare + Rolls.BOUNDARY), three(), 1, false, draws));
                    }
                }),
                Step.each("round", ctx -> rounds, ForgeRound::name, round -> forgeRound(() -> path[0], round))));
    }

    // --- Arcane Salvage --------------------------------------------------------------------------------------------

    /**
     * One salvage of an enchanted item: the Salvage level, the draws, what goes on, how many levels each must come off
     * in the book, whether there is a book at all, and the rolls the round must draw (-1: not counted).
     */
    private record SalvageRound(String name, int level, Runnable rolls, List<Ench> on, int lower, boolean book,
            int draws) {
    }

    /** Server thread: every enchanted book on the ground around the anvil and in the inventory. */
    private static List<ItemStack> books(ScenarioContext ctx) {
        final List<ItemStack> books = new ArrayList<>();
        final BlockPos anvil = Anvils.anvil(ctx);
        for (ItemEntity entity : ctx.level().getEntitiesOfClass(ItemEntity.class,
                new AABB(Vec3.atCenterOf(anvil), Vec3.atCenterOf(anvil)).inflate(Anvils.YIELD_RADIUS))) {
            if (entity.getItem().is(Items.ENCHANTED_BOOK)) {
                books.add(entity.getItem());
            }
        }
        final Inventory inventory = ctx.player().getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(Items.ENCHANTED_BOOK)) {
                books.add(inventory.getItem(slot));
            }
        }
        return books;
    }

    private static void stageSalvage(ScenarioContext ctx, String path, SalvageRound round) {
        final Salvageable salvageable = Anvils.salvageable(path);
        ctx.clearAround(Anvils.anvil(ctx), 6.0D);
        ctx.player().getInventory().clearContent();
        Anvils.salvageLevel(ctx, round.level());
        final ItemStack item = Anvils.damaged(path, salvageable.getMaximumDurability(), 0);
        enchant(ctx, item, round.on());
        ctx.holdInMainHand(item);
        final int yield = Anvils.salvageYield(salvageable, 0, round.level());
        require(yield > 0, path + " yields nothing at Salvage " + round.level());
        ctx.remember(EXPECTED_YIELD, yield);
        ctx.remember(ENCHANTS, new Enchants(round.book() ? expected(ctx, round.on(), round.lower()) : Map.of()));
        round.rolls().run();
        ctx.remember(DRAWS_BEFORE, Rolls.forcedDraws());
    }

    private static void salvageArmed(ScenarioContext ctx, String path) {
        check(ctx.mmo().getSalvageManager().getLastAnvilUse() != 0, path + ": click 1 did not arm the confirmation");
        check(ctx.mainHand().is(Anvils.item(path, "the item")), path + ": click 1 salvaged it");
        check(books(ctx).isEmpty(), path + ": click 1 popped a book");
        check(Rolls.forcedDraws() == ctx.recallInt(DRAWS_BEFORE), path + ": click 1 rolled");
    }

    /** Click 2 took the item, popped its yield, and the book is exactly the round's (or there is none). */
    private static void salvaged(ScenarioContext ctx, String path, SalvageRound round) {
        final Salvageable salvageable = Anvils.salvageable(path);
        Anvils.checkTaken(ctx.mainHand(), round.name() + ": " + path, Anvils.item(path, "the item"),
                Anvils.item(salvageable.getSalvageMaterial(), "the salvage material"), Items.ENCHANTED_BOOK);
        final int popped = Anvils.yieldCount(ctx, Anvils.item(salvageable.getSalvageMaterial(), "the salvage material"));
        check(popped == ctx.recallInt(EXPECTED_YIELD), round.name() + ": popped " + popped + " "
                + salvageable.getSalvageMaterial() + ", the config says " + ctx.recallInt(EXPECTED_YIELD));
        final List<ItemStack> books = books(ctx);
        if (round.book()) {
            check(books.size() == 1, round.name() + ": " + books.size() + " enchanted books, must be 1");
            final Map<String, Integer> stored = enchantsOf(books.get(0));
            final Map<String, Integer> expected = ctx.recall(ENCHANTS, Enchants.class).levels();
            check(stored.equals(expected), round.name() + ": the book holds " + stored + ", must hold " + expected);
        } else {
            check(books.isEmpty(), round.name() + ": a book holding " + (books.isEmpty() ? "" : enchantsOf(books.get(0)))
                    + " popped, and none may");
        }
        checkDraws(ctx, round.draws(), round.name());
    }

    private static Step salvageRound(Supplier<String> path, SalvageRound round) {
        return Step.sequence(round.name(), List.of(
                Step.server("stage", ctx -> stageSalvage(ctx, path.get(), round)),
                Anvils.clickPair(round.name(), ctx -> salvageArmed(ctx, path.get()),
                        ctx -> salvaged(ctx, path.get(), round))));
    }

    /** Server thread: the first salvageable allowed one below Arcane Salvage's rank 1, in registry order. */
    private static String salvageItem(int belowRankOne) {
        for (String path : Anvils.salvageables()) {
            final Salvageable salvageable = Anvils.salvageable(path);
            if (salvageable.getMinimumLevel() <= belowRankOne && salvageable.getMaximumQuantity() >= 1) {
                return path;
            }
        }
        throw new Verdict.Inconclusive("no salvageable is allowed at Salvage " + belowRankOne);
    }

    /**
     * One below Arcane Salvage's rank 1, rolls ON: no book, the yield still pops. Rank 1, ON: a book with every
     * enchantment at full level (the over-maximum one clamped). OFF: no book. Full missed, partial made: a book with
     * each one level lower. A level-1 enchantment alone under that pattern: no book (no level 0 to extract).
     */
    static Scenario arcaneSalvage() {
        final String[] path = new String[1];
        final List<SalvageRound> rounds = new ArrayList<>();
        return new Scenario("salvage.arcane_salvage", "at rank 1 with rolls ON the same salvage pops a full book",
                TIMEOUT_TICKS, List.of(
                Step.server("the salvage anvil; the rounds", ctx -> {
                    Anvils.ready(ctx, Anvils.salvageAnvil());
                    requireThreeShape(ctx);
                    final int one = Anvils.unlockLevel(SubSkillType.SALVAGE_ARCANE_SALVAGE, 1);
                    require(one - 1 >= Anvils.unlockLevel(SubSkillType.SALVAGE_SCRAP_COLLECTOR, 1), "Arcane "
                            + "Salvage's rank 1 (" + one + ") leaves no level below it that can salvage at all");
                    path[0] = salvageItem(one - 1);
                    final int n = three().size();
                    final double on = Rolls.Mode.ON.draw();
                    final double off = Rolls.Mode.OFF.draw();
                    rounds.add(new SalvageRound("Salvage " + (one - 1) + " (rank 0), rolls ON", one - 1,
                            mode(Rolls.Mode.ON), three(), 0, false, 0));
                    rounds.add(new SalvageRound("Salvage " + one + " (rank 1), rolls ON", one, mode(Rolls.Mode.ON),
                            three(), 0, true, -1));
                    rounds.add(new SalvageRound("Salvage " + one + " (rank 1), rolls OFF", one, mode(Rolls.Mode.OFF),
                            three(), 0, false, -1));
                    rounds.add(new SalvageRound("Salvage " + one + " (rank 1), full missed, partial made", one,
                            cycle(off, on), three(), 1, true, 2 * n));
                    rounds.add(new SalvageRound("Salvage " + one + " (rank 1), a level-1 enchantment alone, full "
                            + "missed, partial made", one, cycle(off, on), levelOne(), 0, false, -1));
                }),
                Step.each("round", ctx -> rounds, SalvageRound::name, round -> salvageRound(() -> path[0], round))));
    }

    /**
     * Every rank at its unlock level, its full and partial chances from advanced.yml: a draw just below full gives a
     * full book, just above none (partial is the smaller chance); full missed, a partial draw just below partial gives
     * a book one level lower, just above none.
     */
    static Scenario arcaneSalvageRate() {
        final String[] path = new String[1];
        final List<SalvageRound> rounds = new ArrayList<>();
        return new Scenario("salvage.arcane_salvage.rate", "a draw just past each rank's chance changes the book",
                LADDER_TIMEOUT_TICKS, List.of(
                Step.server("the boundaries advanced.yml implies, rank by rank", ctx -> {
                    Anvils.ready(ctx, Anvils.salvageAnvil());
                    requireThreeShape(ctx);
                    final AdvancedConfig advanced = McMMOMod.getAdvancedConfig();
                    final SubSkillType arcane = SubSkillType.SALVAGE_ARCANE_SALVAGE;
                    path[0] = salvageItem(Anvils.unlockLevel(arcane, 1));
                    final int n = three().size();
                    final double off = Rolls.Mode.OFF.draw();
                    for (int rank = 1; rank <= arcane.getNumRanks(); rank++) {
                        final int level = Anvils.unlockLevel(arcane, rank);
                        require(Anvils.rankAt(arcane, level) == rank, "Salvage " + level + " is Arcane Salvage rank "
                                + Anvils.rankAt(arcane, level) + ", not " + rank);
                        final double full = advanced.getArcaneSalvageExtractFullEnchantsChance(rank) / 100.0D;
                        final double partial = advanced.getArcaneSalvageExtractPartialEnchantsChance(rank) / 100.0D;
                        requireRoom(full, "rank " + rank + "'s full chance");
                        requireRoom(partial, "rank " + rank + "'s partial chance");
                        require(partial < full, "rank " + rank + "'s partial chance (" + partial + ") is not below its "
                                + "full chance (" + full + "): a draw just above full would still extract");
                        final String at = "rank " + rank + " (Salvage " + level + "), ";
                        rounds.add(new SalvageRound(at + "draw just below full " + full, level,
                                force(full - Rolls.BOUNDARY), three(), 0, true, -1));
                        rounds.add(new SalvageRound(at + "draw just above full " + full, level,
                                force(full + Rolls.BOUNDARY), three(), 0, false, 2 * n));
                        rounds.add(new SalvageRound(at + "full missed, partial draw just below " + partial, level,
                                cycle(off, partial - Rolls.BOUNDARY), three(), 1, true, 2 * n));
                        rounds.add(new SalvageRound(at + "full missed, partial draw just above " + partial, level,
                                cycle(off, partial + Rolls.BOUNDARY), three(), 0, false, 2 * n));
                    }
                }),
                Step.each("round", ctx -> rounds, SalvageRound::name, round -> salvageRound(() -> path[0], round))));
    }

    // --- Catalysis -------------------------------------------------------------------------------------------------

    private static BlockPos ownedStand(ScenarioContext ctx) {
        return ctx.at(3, 0, -2);
    }

    private static BlockPos twinStand(ScenarioContext ctx) {
        return ctx.at(3, 0, 2);
    }

    /**
     * The brew speed advanced.yml promises at Alchemy {@code level}: MinSpeed up to Catalysis's unlock, then linear to
     * MaxSpeed at MaxBonusLevel, never above it (the file's own comments).
     */
    private static double catalysisSpeed(int level) {
        final AdvancedConfig advanced = McMMOMod.getAdvancedConfig();
        final double min = advanced.getCatalysisMinSpeed();
        final double max = advanced.getCatalysisMaxSpeed();
        final int unlock = Anvils.unlockLevel(SubSkillType.ALCHEMY_CATALYSIS, 1);
        if (level < unlock) {
            return min;
        }
        return Math.min(max, min + (max - min) * (level - unlock)
                / (double) (advanced.getCatalysisMaxBonusLevel() - unlock));
    }

    /** One stand's brew: the tick it was first seen brewing and the tick it was first seen done. */
    private static final class Timing {
        long start = -1;
        long end = -1;

        /** Server thread, once a tick: true once this stand's brew is over. */
        boolean poll(ScenarioContext ctx, BlockPos pos, long now) {
            final int brewTime = Brews.brewTime(Brews.stand(ctx, pos));
            if (start < 0 && brewTime > 0) {
                start = now;
            } else if (start >= 0 && end < 0 && brewTime == 0) {
                end = now;
            }
            return end >= 0;
        }

        long length() {
            return end - start;
        }
    }

    /** Server thread: three water bottles and a nether wart in the stand at {@code pos}, its fuel topped up. */
    private static void load(ScenarioContext ctx, BlockPos pos) {
        final BrewingStandBlockEntity stand = Brews.stand(ctx, pos);
        require(Brews.brewTime(stand) == 0, "the stand at " + pos + " is still brewing");
        for (int slot = 0; slot < 3; slot++) {
            stand.setItem(slot, PotionContents.createItemStack(Items.POTION, Potions.WATER));
        }
        stand.setItem(Brews.INGREDIENT, new ItemStack(Items.NETHER_WART));
        stand.setItem(Brews.FUEL, new ItemStack(Items.BLAZE_POWDER, 64));
    }

    /**
     * A vanilla brew with blaze powder, on every node: 26.1 / 26.2 set 400 ticks, 26.3+ 400 x the fuel's speed
     * multiplier, which is 1 for blaze powder (javap; every Alchemy 0 pair measured 399 / 399).
     */
    static final int VANILLA_BREW_TICKS = 400;

    /**
     * The owned stand's expected brew length, from the twin's measured one (TODO.md §103 M5). Both stands are loaded in
     * the same tick and first seen brewing in the same poll, so both lengths lose the SAME start lag; the twin is
     * vanilla, so that lag is {@code 400 - twin}. The owned brew is {@code 400 / speed} long and loses the same lag.
     * The old {@code twin / speed} divided that lag by the speed too, so a lag of 2+ ticks (a loaded machine polls the
     * server less often) failed a correct Catalysis: twin 398, owned 158, expected 159.2 +/- 1.
     */
    static double expectedOwnedTicks(long twinLength, double speed) {
        return VANILLA_BREW_TICKS / speed - (VANILLA_BREW_TICKS - twinLength);
    }

    /** Each brew's end is seen only at a poll, so either length may run long by up to the widest gap between polls. */
    static double tolerance(long widestPollGap) {
        return Math.max(1.0D, widestPollGap);
    }

    /** The owned and the twin stand brew the same thing from the same tick at Alchemy {@code level}; both timed. */
    private static Step brewPair(int level) {
        final Timing owned = new Timing();
        final Timing twin = new Timing();
        final long[] polls = {-1L, 1L};  // the last poll's game time, the widest gap between two polls
        return Step.sequence("Alchemy " + level, List.of(
                Step.server("Alchemy " + level + "; both stands loaded", ctx -> {
                    ctx.setLevel(PrimarySkillType.ALCHEMY, level);
                    final Map<Long, UUID> owners = AlchemyListenerProbeAccessor.mcmmoScenario$owners();
                    check(ctx.player().getUUID().equals(owners.get(ownedStand(ctx).asLong())),
                            "the stand the player used is not the player's");
                    require(!owners.containsKey(twinStand(ctx).asLong()), "the twin stand has an owner");
                    load(ctx, ownedStand(ctx));
                    load(ctx, twinStand(ctx));
                }),
                Step.untilServer("both brews over", ctx -> {
                    final long now = ctx.level().getGameTime();
                    if (polls[0] >= 0) {
                        polls[1] = Math.max(polls[1], now - polls[0]);
                    }
                    polls[0] = now;
                    final boolean ownedOver = owned.poll(ctx, ownedStand(ctx), now);
                    final boolean twinOver = twin.poll(ctx, twinStand(ctx), now);
                    return ownedOver && twinOver;
                }, BREW_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE, () -> "owned " + owned.start + " - " + owned.end
                        + ", twin " + twin.start + " - " + twin.end),
                Step.server("Alchemy " + level + ": the owned brew is the twin's over the speed", ctx -> {
                    final double speed = catalysisSpeed(level);
                    final double expected = expectedOwnedTicks(twin.length(), speed);
                    final double slack = tolerance(polls[1]);
                    ctx.note("Alchemy " + level + ": speed " + speed + ", owned " + owned.length() + " ticks, twin "
                            + twin.length() + ", widest poll gap " + polls[1]);
                    check(Math.abs(owned.length() - expected) <= slack, "Alchemy " + level + ": the owned stand brewed "
                            + "in " + owned.length() + " ticks, the unowned twin in " + twin.length() + "; at speed "
                            + speed + " the owned one must take " + expected + " (+/- " + slack + ")");
                })));
    }

    /**
     * An owned (claimed) and an unowned stand brew water + nether wart side by side: at Alchemy 0 in the same time, at
     * MaxBonusLevel / 2 and at MaxBonusLevel the owned one in the twin's time over the configured speed.
     */
    static Scenario catalysis() {
        final List<Integer> levels = new ArrayList<>();
        final Function<ScenarioContext, BlockPos> owned = RepairAlchemyBonusScenarios::ownedStand;
        return new Scenario("alchemy.catalysis", "the claimed stand brews faster than its unowned twin",
                BREW_TIMEOUT_TICKS, List.of(
                Step.server("two stands; the twin owned by nobody", ctx -> {
                    Brews.ready(ctx);
                    final int top = McMMOMod.getAdvancedConfig().getCatalysisMaxBonusLevel();
                    levels.addAll(List.of(0, top / 2, top));
                    require(catalysisSpeed(top / 2) > 1.0D, "Catalysis at Alchemy " + top / 2 + " is no faster than "
                            + "vanilla");
                    Brews.placeStand(ctx, ownedStand(ctx));
                    Brews.placeStand(ctx, twinStand(ctx));
                    AlchemyListenerProbeAccessor.mcmmoScenario$owners().remove(twinStand(ctx).asLong());
                }),
                Brews.claim("claim one stand", owned),
                Step.each("Alchemy level", ctx -> levels, level -> "Alchemy " + level,
                        RepairAlchemyBonusScenarios::brewPair)));
    }
}
