package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.skills.repair.repairables.Repairable;
import com.gmail.nossr50.skills.salvage.salvageables.Salvageable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * The anvil half of Repair and Salvage (TODO.md §87.C6a): which items mcMMO works on, the click pair the confirmation
 * asks for, and what a repair or a salvage must come to, restated from the config here and never asked of
 * {@code RepairManager} / {@code SalvageManager}, so a scenario holding mcMMO to it is not mcMMO grading itself.
 *
 * <p>Every repair and salvage is two real use-on packets on the anvil's top face (C6-M1): the first must only arm the
 * confirmation clock, the second must act. The clock is reset before each pair, so every item proves the confirmation.
 */
final class Anvils {

    /** The inventory slot a repair material goes in: the main inventory, never the hotbar's selected slot. */
    static final int MATERIAL_SLOT = 9;
    /** How far a popped salvage yield is looked for around the anvil. */
    static final double YIELD_RADIUS = 3.0D;

    /** Where a scenario's anvil stands: at the player's feet, two blocks ahead. */
    static BlockPos anvil(ScenarioContext ctx) {
        return ctx.at(2, 0, 0);
    }

    private Anvils() {
    }

    /** Every non-child skill's level and XP before an action (a record, so a step can recall it by type). */
    record Snapshot(Map<PrimarySkillType, String> skills) {
    }

    // --- what mcMMO works on -----------------------------------------------------------------------------------------

    /** Server thread: every registered item mcMMO calls repairable, by registry path, in registry order. */
    static List<String> repairables() {
        final List<String> paths = new ArrayList<>();
        for (Item item : Vanilla.items()) {
            final String path = BuiltInRegistries.ITEM.getKey(item).getPath();
            if (McMMOMod.getRepairableManager().getRepairable(path) != null) {
                paths.add(path);
            }
        }
        return paths;
    }

    /** Server thread: every registered item mcMMO calls salvageable, by registry path, in registry order. */
    static List<String> salvageables() {
        final List<String> paths = new ArrayList<>();
        for (Item item : Vanilla.items()) {
            final String path = BuiltInRegistries.ITEM.getKey(item).getPath();
            if (McMMOMod.getSalvageableManager().getSalvageable(path) != null) {
                paths.add(path);
            }
        }
        return paths;
    }

    /** Server thread: damageable vanilla items mcMMO repairs none of, for the PASS line (information, not a check). */
    static List<String> damageableNotRepairable() {
        final List<String> paths = new ArrayList<>();
        for (Item item : Vanilla.items()) {
            final String path = BuiltInRegistries.ITEM.getKey(item).getPath();
            if (new ItemStack(item).isDamageableItem()
                    && McMMOMod.getRepairableManager().getRepairable(path) == null) {
                paths.add(path);
            }
        }
        return paths;
    }

    static Repairable repairable(String path) {
        final Repairable repairable = McMMOMod.getRepairableManager().getRepairable(path);
        require(repairable != null, path + " is no longer repairable");
        return repairable;
    }

    static Salvageable salvageable(String path) {
        final Salvageable salvageable = McMMOMod.getSalvageableManager().getSalvageable(path);
        require(salvageable != null, path + " is no longer salvageable");
        return salvageable;
    }

    /** A registry path from the config as a vanilla item; a FAIL when the config names one this version lacks. */
    static Item item(String path, String role) {
        final Item item = BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(path)).orElse(null);
        check(item != null, "the config names " + role + " '" + path + "', which is not an item on this version");
        return item;
    }

    /**
     * A fresh {@code path} with {@code damage} taken, after checking that the loaded {@code configMax} is the item's
     * own maximum: the repair amount, the XP and the salvage yield are all computed against the loaded number (call 3).
     */
    static ItemStack damaged(String path, int configMax, int damage) {
        final ItemStack stack = new ItemStack(item(path, "the item"));
        check(stack.getMaxDamage() == configMax, path + ": mcMMO loaded a maximum durability of " + configMax
                + ", the item's own is " + stack.getMaxDamage());
        stack.setDamageValue(damage);
        return stack;
    }

    // --- the arithmetic, restated -----------------------------------------------------------------------------------

    /** A rank-1 unlock level from skillranks.yml, as loaded. */
    static int unlockLevel(SubSkillType subSkill, int rank) {
        return McMMOMod.getRankConfig().getSubSkillUnlockLevel(subSkill, rank);
    }

    /** The highest rank of {@code subSkill} reached at {@code level}: skillranks.yml's ladder, read here. */
    static int rankAt(SubSkillType subSkill, int level) {
        int rank = 0;
        for (int r = 1; r <= subSkill.getNumRanks(); r++) {
            if (level >= unlockLevel(subSkill, r)) {
                rank = r;
            }
        }
        return rank;
    }

    /**
     * The damage a repair at Repair {@code level} leaves: one material restores MaximumDurability / MinimumQuantity,
     * plus Repair Mastery's share once unlocked (advanced.yml: MaxBonusPercentage reached at MaxBonusLevel, linear
     * below; the sum truncated to whole points), never below zero. Super Repair is held off by the roll (Rolls.OFF).
     */
    static int repairedDamage(Repairable repairable, int damage, int level) {
        return Math.max(damage - repairAmount(repairable, level), 0);
    }

    /**
     * The durability one material restores at Repair {@code level} before Super Repair: MaximumDurability /
     * MinimumQuantity, plus Repair Mastery's share once unlocked, truncated to whole points (§87.E2b: Super Repair then
     * doubles this whole number).
     */
    static int repairAmount(Repairable repairable, int level) {
        final int base = repairable.getMaximumDurability() / repairable.getMinimumQuantity();
        if (level < unlockLevel(SubSkillType.REPAIR_REPAIR_MASTERY, 1)) {
            return base;
        }
        final AdvancedConfig advanced = McMMOMod.getAdvancedConfig();
        final double maxBonus = advanced.getRepairMasteryMaxBonus();
        final double share = Math.min(maxBonus / advanced.getMaxBonusLevel(SubSkillType.REPAIR_REPAIR_MASTERY)
                * (level / 100.0D), maxBonus / 100.0D);
        return (int) (base + base * share);
    }

    /**
     * Repair XP for taking {@code damage} down to {@code repaired}: the share of the item's durability restored, times
     * the item's XpMultiplier, experience.yml's Repair.Base and its material category's row, then Repair's own and the
     * global multipliers.
     */
    static float repairXp(Repairable repairable, int damage, int repaired) {
        final ExperienceConfig experience = McMMOMod.getExperienceConfig();
        final double share = (damage - repaired) / (double) repairable.getMaximumDurability();
        return BlockSweeps.scaledXp(PrimarySkillType.REPAIR, share * repairable.getXpMultiplier()
                * experience.getRepairXPBase() * experience.getRepairXP(repairable.getRepairMaterialType()));
    }

    /** Scrap Collector's yield cap at Salvage {@code level}: 1 at rank 1, twice the rank above it, 0 before it. */
    static int salvageLimit(int level) {
        final int rank = rankAt(SubSkillType.SALVAGE_SCRAP_COLLECTOR, level);
        return rank == 1 ? 1 : rank * 2;
    }

    /**
     * What one salvage of an item with {@code damage} taken yields at Salvage {@code level}: MaximumQuantity scaled by
     * the durability left, rounded down, capped by Scrap Collector. Zero means the anvil refuses it ("too damaged").
     */
    static int salvageYield(Salvageable salvageable, int damage, int level) {
        final int max = salvageable.getMaximumDurability();
        final int potential = (int) Math.floor(salvageable.getMaximumQuantity() * (max - damage) / (double) max);
        return potential <= 0 ? 0 : Math.min(potential, salvageLimit(level));
    }

    /** Server thread: Repair and Fishing both at {@code level}, so their child Salvage is exactly that level. */
    static void salvageLevel(ScenarioContext ctx, int level) {
        ctx.setLevel(PrimarySkillType.REPAIR, level);
        ctx.setLevel(PrimarySkillType.FISHING, level);
        require(ctx.skillLevel(PrimarySkillType.SALVAGE) == level, "Repair and Fishing at " + level + " put Salvage at "
                + ctx.skillLevel(PrimarySkillType.SALVAGE));
    }

    // --- the world ---------------------------------------------------------------------------------------------------

    static int countInInventory(ScenarioContext ctx, Item item) {
        final Inventory inventory = ctx.player().getInventory();
        int count = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            final ItemStack stack = inventory.getItem(slot);
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    /** Server thread: the arena's anvil, nothing on the ground, nothing in the inventory, the anvil clocks at rest. */
    static void ready(ScenarioContext ctx, Block anvilBlock) {
        BlockSweeps.requireUnthrottledXp();
        Rolls.set(Rolls.Mode.OFF);
        ctx.place(anvil(ctx), anvilBlock.defaultBlockState());
        ctx.clearAround(anvil(ctx), 6.0D);
        ctx.player().getInventory().clearContent();
        restClocks(ctx);
    }

    /** Both anvils' confirmation clocks at rest, so the next click must arm before anything happens. */
    static void restClocks(ScenarioContext ctx) {
        ctx.mmo().getRepairManager().setLastAnvilUse(0);
        ctx.mmo().getSalvageManager().setLastAnvilUse(0);
    }

    static Block repairAnvil() {
        final Block block = BuiltInRegistries.BLOCK.getOptional(Identifier.withDefaultNamespace(
                McMMOMod.getGeneralConfig().getRepairAnvilMaterialName().toLowerCase(java.util.Locale.ROOT)))
                .orElse(null);
        require(block != null, "config.yml's Repair anvil is not a block on this version");
        return block;
    }

    static Block salvageAnvil() {
        final Block block = BuiltInRegistries.BLOCK.getOptional(Identifier.withDefaultNamespace(
                McMMOMod.getGeneralConfig().getSalvageAnvilMaterialName().toLowerCase(java.util.Locale.ROOT)))
                .orElse(null);
        require(block != null, "config.yml's Salvage anvil is not a block on this version");
        return block;
    }

    /**
     * Two use-on packets on the anvil: {@code afterFirst} runs on the server between them (the confirmation's half),
     * {@code afterSecond} after the second (the action's half). The clocks are reset first, so the pair proves the
     * confirmation every time.
     */
    static Step clickPair(String what, Consumer<ScenarioContext> afterFirst, Consumer<ScenarioContext> afterSecond) {
        return Step.sequence(what, List.of(
                Step.server("the anvil clocks at rest", Anvils::restClocks),
                Actions.useItemOn("click 1", Anvils::anvil, Direction.UP),
                Step.server("after click 1", afterFirst),
                Actions.useItemOn("click 2", Anvils::anvil, Direction.UP),
                Step.server("after click 2", afterSecond)));
    }

    /**
     * Click 2 took {@code item}: the hand is empty, or holds one of {@code popped}. What a salvage pops lands at the
     * player's feet, and on a slow PC they had it back in the empty hand before the check read it (TODO.md §104 M5).
     */
    static void checkTaken(ItemStack hand, String what, Item item, Item... popped) {
        check(!hand.is(item), what + ": still in hand after click 2 (" + hand + ")");
        check(hand.isEmpty() || Arrays.stream(popped).anyMatch(hand::is), what + ": the hand holds " + hand
                + " after click 2, which the salvage never pops");
    }

    /** {@code item} on the ground around the anvil plus in the inventory. */
    static int yieldCount(ScenarioContext ctx, Item item) {
        return ctx.countItems(item, anvil(ctx), YIELD_RADIUS);
    }

    /** Nothing but {@code skill} moved since {@code before}; {@code skill} null means nothing moved at all. */
    static void onlyMoved(ScenarioContext ctx, Map<PrimarySkillType, String> before, PrimarySkillType skill,
            String what) {
        final List<String> moved = ctx.movedSince(before).stream()
                .filter(line -> skill == null || !line.startsWith(skill + " ")).toList();
        check(moved.isEmpty(), what + " moved " + moved);
    }
}
