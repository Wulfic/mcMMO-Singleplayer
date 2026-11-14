package com.gmail.nossr50.util;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.jetbrains.annotations.NotNull;

/**
 * Stores hash tables for item and block names, keyed by their vanilla registry-id path (e.g.
 * {@code diamond_axe}). Pure {@link HashSet}/{@link HashMap} membership — no Minecraft types — so
 * it is the MC-free classification core that {@code ItemUtils}/{@code BlockUtils} delegate to once
 * they extract the id path from a live item/block. Singleplayer port: the legacy Bukkit
 * {@code Material} convenience overloads are dropped (callers always hold the registry-path
 * String); every classifier is the String form.
 */
public class MaterialMapStore {

    private final @NotNull HashSet<String> abilityBlackList;
    private final @NotNull HashSet<String> toolBlackList;
    private final @NotNull HashSet<String> mossyWhiteList;
    private final @NotNull HashSet<String> treeFellerDestructibleWhiteList;
    private final @NotNull HashSet<String> herbalismAbilityBlackList;
    private final @NotNull HashSet<String> blockCrackerWhiteList;
    private final @NotNull HashSet<String> canMakeShroomyWhiteList;
    private final @NotNull HashSet<String> multiBlockPlant;
    private final @NotNull HashSet<String> multiBlockHangingPlant;
    private final @NotNull HashSet<String> foodItemWhiteList;
    private final @NotNull HashSet<String> glassBlocks;
    private final @NotNull HashSet<String> hylianLuckFlowers;
    private final @NotNull HashSet<String> hylianLuckBushBlocks;

    private final @NotNull HashSet<String> netheriteArmor;
    private final @NotNull HashSet<String> netheriteTools;
    private final @NotNull HashSet<String> woodTools;
    private final @NotNull HashSet<String> stoneTools;
    private final @NotNull HashSet<String> leatherArmor;
    private final @NotNull HashSet<String> copperTools;
    private final @NotNull HashSet<String> copperArmor;
    private final @NotNull HashSet<String> ironArmor;
    private final @NotNull HashSet<String> ironTools;
    private final @NotNull HashSet<String> stringTools;
    private final @NotNull HashSet<String> prismarineTools;
    private final @NotNull HashSet<String> goldArmor;
    private final @NotNull HashSet<String> goldTools;
    private final @NotNull HashSet<String> chainmailArmor;
    private final @NotNull HashSet<String> diamondArmor;
    private final @NotNull HashSet<String> diamondTools;
    private final @NotNull HashSet<String> armors;

    private final @NotNull HashSet<String> swords;
    private final @NotNull HashSet<String> axes;
    private final @NotNull HashSet<String> hoes;
    private final @NotNull HashSet<String> shovels;
    private final @NotNull HashSet<String> pickAxes;
    private final @NotNull HashSet<String> tridents;
    private final @NotNull HashSet<String> bows;
    private final @NotNull HashSet<String> crossbows;
    private final @NotNull HashSet<String> maces;
    private final @NotNull HashSet<String> spears;
    private final @NotNull HashSet<String> enchantables;
    private final @NotNull HashSet<String> tools;

    private final @NotNull HashSet<String> ores;
    private final @NotNull HashSet<String> intendedToolPickAxe;
    private final @NotNull HashSet<String> intendedToolShovel;

    private final @NotNull HashMap<String, Integer> tierValue;


    public MaterialMapStore() {
        abilityBlackList = new HashSet<>();
        toolBlackList = new HashSet<>();
        mossyWhiteList = new HashSet<>();
        treeFellerDestructibleWhiteList = new HashSet<>();
        herbalismAbilityBlackList = new HashSet<>();
        blockCrackerWhiteList = new HashSet<>();
        canMakeShroomyWhiteList = new HashSet<>();
        multiBlockPlant = new HashSet<>();
        multiBlockHangingPlant = new HashSet<>();
        foodItemWhiteList = new HashSet<>();
        glassBlocks = new HashSet<>();
        hylianLuckFlowers = new HashSet<>();
        hylianLuckBushBlocks = new HashSet<>();

        leatherArmor = new HashSet<>();
        ironArmor = new HashSet<>();
        copperArmor = new HashSet<>();
        chainmailArmor = new HashSet<>();
        goldArmor = new HashSet<>();
        diamondArmor = new HashSet<>();
        netheriteArmor = new HashSet<>();
        armors = new HashSet<>();

        woodTools = new HashSet<>();
        stoneTools = new HashSet<>();
        copperTools = new HashSet<>();
        ironTools = new HashSet<>();
        goldTools = new HashSet<>();
        diamondTools = new HashSet<>();
        netheriteTools = new HashSet<>();
        bows = new HashSet<>();
        crossbows = new HashSet<>();
        stringTools = new HashSet<>();
        prismarineTools = new HashSet<>();
        swords = new HashSet<>();
        axes = new HashSet<>();
        pickAxes = new HashSet<>();
        shovels = new HashSet<>();
        hoes = new HashSet<>();
        tridents = new HashSet<>();
        spears = new HashSet<>();
        maces = new HashSet<>();
        tools = new HashSet<>();

        enchantables = new HashSet<>();

        ores = new HashSet<>();
        intendedToolPickAxe = new HashSet<>();
        intendedToolShovel = new HashSet<>();

        tierValue = new HashMap<>();

        fillVanillaMaterialRegisters();
    }

    private void fillVanillaMaterialRegisters() {
        //The order matters
        fillAbilityBlackList();
        fillToolBlackList();
        fillMossyWhiteList();
        fillTreeFellerDestructibleWhiteList();
        fillHerbalismAbilityBlackList();
        fillBlockCrackerWhiteList();
        fillShroomyWhiteList();
        fillMultiBlockPlantSet();
        fillMultiBlockHangingPlantSet();
        fillFoodWhiteList();
        fillGlassBlockWhiteList();
        fillHylianLuckFlowers();
        fillHylianLuckBushBlocks();
        fillArmors();
        fillTools();
        fillEnchantables();
        fillOres();
        fillIntendedTools();

        fillTierMap();
    }

    public boolean isMultiBlockPlant(@NotNull String id) {
        return multiBlockPlant.contains(id);
    }

    public boolean isMultiBlockHangingPlant(@NotNull String id) {
        return multiBlockHangingPlant.contains(id);
    }

    public boolean isAbilityActivationBlackListed(@NotNull String id) {
        return abilityBlackList.contains(id);
    }

    public boolean isToolActivationBlackListed(@NotNull String id) {
        return toolBlackList.contains(id);
    }

    public boolean isMossyWhiteListed(@NotNull String id) {
        return mossyWhiteList.contains(id);
    }

    public boolean isTreeFellerDestructible(@NotNull String id) {
        return treeFellerDestructibleWhiteList.contains(id);
    }

    public boolean isHerbalismAbilityWhiteListed(@NotNull String id) {
        return herbalismAbilityBlackList.contains(id);
    }

    public boolean isBlockCrackerWhiteListed(@NotNull String id) {
        return blockCrackerWhiteList.contains(id);
    }

    public boolean isShroomyWhiteListed(@NotNull String id) {
        return canMakeShroomyWhiteList.contains(id);
    }

    /**
     * Whether the block is one of the nine small flowers that make up the Hylian Luck "Flowers" group.
     * Legacy {@code TreasureConfig.registerHylianDrops} lists these nine explicitly (it does <em>not</em>
     * use the vanilla {@code small_flowers} tag, which is a superset), so they are hardcoded here to
     * match. See {@link BlockRules#hylianTreasureGroup}.
     */
    public boolean isHylianLuckFlower(@NotNull String id) {
        return hylianLuckFlowers.contains(id);
    }

    /**
     * Whether the block is one of the non-tag members of the Hylian Luck "Bushes" group ({@code fern},
     * {@code short_grass}, {@code dead_bush}). The saplings that also belong to that group are matched
     * live against the {@code saplings} block tag (as legacy does) rather than hardcoded here — see
     * {@link BlockRules#hylianTreasureGroup}.
     */
    public boolean isHylianLuckBushBlock(@NotNull String id) {
        return hylianLuckBushBlocks.contains(id);
    }

    private void fillTierMap() {
        for (String id : leatherArmor) {
            tierValue.put(id, 1);
        }

        for (String id : copperArmor) {
            tierValue.put(id, 1);
        }

        for (String id : ironArmor) {
            tierValue.put(id, 2);
        }

        for (String id : goldArmor) {
            tierValue.put(id, 3);
        }

        for (String id : chainmailArmor) {
            tierValue.put(id, 3);
        }

        for (String id : diamondArmor) {
            tierValue.put(id, 6);
        }

        for (String id : netheriteArmor) {
            tierValue.put(id, 12);
        }
    }

    private void fillOres() {
        ores.add("coal_ore");
        ores.add("diamond_ore");
        ores.add("nether_quartz_ore");
        ores.add("quartz_ore"); //Pre 1.13
        ores.add("gold_ore");
        ores.add("iron_ore");
        ores.add("lapis_ore");
        ores.add("lapis_lazuli_ore");
        ores.add("redstone_ore");
        ores.add("emerald_ore");
        ores.add("ancient_debris");
        ores.add("nether_gold_ore");
        ores.add("gilded_blackstone");

        //1.17 Mining Ore Blocks
        ores.add("deepslate_redstone_ore");
        ores.add("deepslate_copper_ore");
        ores.add("deepslate_coal_ore");
        ores.add("deepslate_diamond_ore");
        ores.add("deepslate_emerald_ore");
        ores.add("deepslate_iron_ore");
        ores.add("deepslate_gold_ore");
//        ores.add("deepslate_lapis_lazuli_ore");
        ores.add("deepslate_lapis_ore");
        ores.add("copper_ore");
    }

    private void fillIntendedTools() {
        intendedToolPickAxe.addAll(ores);

        intendedToolPickAxe.add("lapis_lazuli_ore");
        intendedToolPickAxe.add("packed_mud");
        intendedToolPickAxe.add("mud_bricks");
        intendedToolPickAxe.add("reinforced_deepslate");
        intendedToolPickAxe.add("ice");
        intendedToolPickAxe.add("packed_ice");
        intendedToolPickAxe.add("blue_ice");
        intendedToolPickAxe.add("frosted_ice");
        intendedToolPickAxe.add("anvil");
        intendedToolPickAxe.add("bell");
        intendedToolPickAxe.add("block_of_redstone");
        intendedToolPickAxe.add("brewing_stand");
        intendedToolPickAxe.add("cauldron");
        intendedToolPickAxe.add("chain");
        intendedToolPickAxe.add("hopper");
        intendedToolPickAxe.add("iron_bars");
        intendedToolPickAxe.add("iron_door");
        intendedToolPickAxe.add("iron_trapdoor");
        intendedToolPickAxe.add("lantern");
        intendedToolPickAxe.add("weighted_pressure_plates");
        intendedToolPickAxe.add("block_of_iron");
        intendedToolPickAxe.add("copper_blocks");
        intendedToolPickAxe.add("cut_copper");
        intendedToolPickAxe.add("cut_copper_slab");
        intendedToolPickAxe.add("cut_copper_stairs");
        intendedToolPickAxe.add("lapis_lazuli_block");
        intendedToolPickAxe.add("lightning_rod");
        intendedToolPickAxe.add("block_of_diamond");
        intendedToolPickAxe.add("block_of_emerald");
        intendedToolPickAxe.add("block_of_gold");
        intendedToolPickAxe.add("block_of_netherite");
        intendedToolPickAxe.add("piston");
        intendedToolPickAxe.add("sticky_piston");
        intendedToolPickAxe.add("conduit");
        intendedToolPickAxe.add("shulker_box");
        intendedToolPickAxe.add("element_constructor"); //be & ee
        intendedToolPickAxe.add("compound_creator"); //be & ee
        intendedToolPickAxe.add("material_reducer"); //be & ee
        intendedToolPickAxe.add("activator_rail");
        intendedToolPickAxe.add("detector_rail");
        intendedToolPickAxe.add("powered_rail");
        intendedToolPickAxe.add("rail");
        intendedToolPickAxe.add("andesite");
        intendedToolPickAxe.add("basalt");
        // Not in legacy's list, though vanilla mines it with a pickaxe like basalt: with no Mining XP, this list is
        // the only way into the Mining branch, so without it config.yml's Bonus_Drops.Mining.Polished_Basalt never
        // rolled (§87.C1, found by gate 15; BonusDropRowsReachableTest).
        intendedToolPickAxe.add("polished_basalt");
        intendedToolPickAxe.add("blackstone");
        intendedToolPickAxe.add("blast_furnace");
        intendedToolPickAxe.add("block_of_coal");
        intendedToolPickAxe.add("block_of_quartz");
        intendedToolPickAxe.add("bricks");
        intendedToolPickAxe.add("cobblestone");
        intendedToolPickAxe.add("cobblestone_wall");
        intendedToolPickAxe.add("concrete");
        intendedToolPickAxe.add("dark_prismarine");
        intendedToolPickAxe.add("diorite");
        intendedToolPickAxe.add("dispenser");
        intendedToolPickAxe.add("dripstone_block");
        intendedToolPickAxe.add("dropper");
        intendedToolPickAxe.add("enchantment_table");
        intendedToolPickAxe.add("end_stone");
        intendedToolPickAxe.add("ender_chest");
        intendedToolPickAxe.add("furnace");
        intendedToolPickAxe.add("glazed_terracotta");
        intendedToolPickAxe.add("granite");
        intendedToolPickAxe.add("grindstone");
        intendedToolPickAxe.add("heat_block"); //be & ee
        intendedToolPickAxe.add("lodestone");
        intendedToolPickAxe.add("mossy_cobblestone");
        intendedToolPickAxe.add("nether_bricks");
        intendedToolPickAxe.add("nether_brick_fence");
        intendedToolPickAxe.add("nether_gold_ore");
        intendedToolPickAxe.add("nether_quartz_ore");
        intendedToolPickAxe.add("netherrack");
        intendedToolPickAxe.add("observer");
        intendedToolPickAxe.add("prismarine");
        intendedToolPickAxe.add("prismarine_bricks");
        intendedToolPickAxe.add("pointed_dripstone");
        intendedToolPickAxe.add("polished_andesite");
        intendedToolPickAxe.add("polished_blackstone");
        intendedToolPickAxe.add("polished_blackstone_bricks");
        intendedToolPickAxe.add("polished_diorite");
        intendedToolPickAxe.add("polished_granite");
        intendedToolPickAxe.add("red_sandstone");
        intendedToolPickAxe.add("sandstone");
        intendedToolPickAxe.add("smoker");
        intendedToolPickAxe.add("spawner");
        intendedToolPickAxe.add("stonecutter");
//        intendedToolPickAxe.add("slabs");
        intendedToolPickAxe.add("colored_terracotta");
//        intendedToolPickAxe.add("stairs");
        intendedToolPickAxe.add("smooth_stone");
        intendedToolPickAxe.add("stone");
        intendedToolPickAxe.add("stone_bricks");
        intendedToolPickAxe.add("stone_button");
        intendedToolPickAxe.add("stone_pressure_plate");
        intendedToolPickAxe.add("terracotta");
        intendedToolPickAxe.add("ancient_debris");
        intendedToolPickAxe.add("crying_obsidian");
        intendedToolPickAxe.add("glowing_obsidian"); //be
        intendedToolPickAxe.add("obsidian");
        intendedToolPickAxe.add("respawn_anchor");

        //slabs
        intendedToolPickAxe.add("petrified_oak_slab");
        intendedToolPickAxe.add("stone_slab");
        intendedToolPickAxe.add("smooth_stone_slab");
        intendedToolPickAxe.add("cobblestone_slab");
        intendedToolPickAxe.add("mossy_cobblestone_slab");
        intendedToolPickAxe.add("stone_brick_slab");
        intendedToolPickAxe.add("mossy_stone_brick_slab");
        intendedToolPickAxe.add("andesite_slab");
        intendedToolPickAxe.add("polished_andesite_slab");
        intendedToolPickAxe.add("diorite_slab");
        intendedToolPickAxe.add("polished_diorite_slab");
        intendedToolPickAxe.add("granite_slab");
        intendedToolPickAxe.add("polished_granite_slab");
        intendedToolPickAxe.add("sandstone_slab");
        intendedToolPickAxe.add("cut_sandstone_slab");
        intendedToolPickAxe.add("smooth_sandstone_slab");
        intendedToolPickAxe.add("red_sandstone_slab");
        intendedToolPickAxe.add("cut_red_sandstone_slab");
        intendedToolPickAxe.add("smooth_red_sandstone_slab");
        intendedToolPickAxe.add("brick_slab");
        intendedToolPickAxe.add("prismarine_brick_slab");
        intendedToolPickAxe.add("dark_prismarine_slab");
        intendedToolPickAxe.add("nether_brick_slab");
        intendedToolPickAxe.add("red_netherbrick_slab");
        intendedToolPickAxe.add("quartz_slab");
        intendedToolPickAxe.add("smooth_quartz_slab");
        intendedToolPickAxe.add("purpur_slab");
        intendedToolPickAxe.add("end_stone_brick_slab");
        intendedToolPickAxe.add("blackstone_slab");
        intendedToolPickAxe.add("polished_blackstone_slab");
        intendedToolPickAxe.add("polished_blackstone_brick_slab");
        intendedToolPickAxe.add("lightly_weathered_cut_copper_slab");
        intendedToolPickAxe.add("semi_weathered_cut_copper_slab");
        intendedToolPickAxe.add("waxed_semi_weathered_cut_copper_slab");
        intendedToolPickAxe.add("weathered_cut_copper_slab");
        intendedToolPickAxe.add("waxed_cut_copper_slab");
        intendedToolPickAxe.add("waxed_lightly_weathered_cut_copper_slab");

        //stairs (not all of these exist, just copied the above list and replaced slab with stairs)
        intendedToolPickAxe.add("petrified_oak_stairs");
        intendedToolPickAxe.add("stone_stairs");
        intendedToolPickAxe.add("smooth_stone_stairs");
        intendedToolPickAxe.add("cobblestone_stairs");
        intendedToolPickAxe.add("mossy_cobblestone_stairs");
        intendedToolPickAxe.add("stone_brick_stairs");
        intendedToolPickAxe.add("mossy_stone_brick_stairs");
        intendedToolPickAxe.add("andesite_stairs");
        intendedToolPickAxe.add("polished_andesite_stairs");
        intendedToolPickAxe.add("diorite_stairs");
        intendedToolPickAxe.add("polished_diorite_stairs");
        intendedToolPickAxe.add("granite_stairs");
        intendedToolPickAxe.add("polished_granite_stairs");
        intendedToolPickAxe.add("sandstone_stairs");
        intendedToolPickAxe.add("cut_sandstone_stairs");
        intendedToolPickAxe.add("smooth_sandstone_stairs");
        intendedToolPickAxe.add("red_sandstone_stairs");
        intendedToolPickAxe.add("cut_red_sandstone_stairs");
        intendedToolPickAxe.add("smooth_red_sandstone_stairs");
        intendedToolPickAxe.add("brick_stairs");
        intendedToolPickAxe.add("prismarine_brick_stairs");
        intendedToolPickAxe.add("dark_prismarine_stairs");
        intendedToolPickAxe.add("nether_brick_stairs");
        intendedToolPickAxe.add("red_netherbrick_stairs");
        intendedToolPickAxe.add("quartz_stairs");
        intendedToolPickAxe.add("smooth_quartz_stairs");
        intendedToolPickAxe.add("purpur_stairs");
        intendedToolPickAxe.add("end_stone_brick_stairs");
        intendedToolPickAxe.add("blackstone_stairs");
        intendedToolPickAxe.add("polished_blackstone_stairs");
        intendedToolPickAxe.add("polished_blackstone_brick_stairs");
        intendedToolPickAxe.add("lightly_weathered_cut_copper_stairs");
        intendedToolPickAxe.add("semi_weathered_cut_copper_stairs");
        intendedToolPickAxe.add("waxed_semi_weathered_cut_copper_stairs");
        intendedToolPickAxe.add("weathered_cut_copper_stairs");
        intendedToolPickAxe.add("waxed_cut_copper_stairs");
        intendedToolPickAxe.add("waxed_lightly_weathered_cut_copper_stairs");

        //1.17 Mining (non-ores)
        intendedToolPickAxe.add("calcite");
        intendedToolPickAxe.add("smooth_basalt");
        intendedToolPickAxe.add("block_of_amethyst");
        intendedToolPickAxe.add("small_amethyst_bud");
        intendedToolPickAxe.add("medium_amethyst_bud");
        intendedToolPickAxe.add("large_amethyst_bud");
        intendedToolPickAxe.add("amethyst_cluster");
        intendedToolPickAxe.add("budding_amethyst");
        intendedToolPickAxe.add("deepslate");
        intendedToolPickAxe.add("cobbled_deepslate");
        intendedToolPickAxe.add("tuff");
    }

    private void fillArmors() {
        fillLeatherArmorWhiteList();
        fillCopperArmorWhiteList();
        fillIronArmorWhiteList();
        fillChainmailWhiteList();
        fillGoldArmorWhiteList();
        fillDiamondArmorWhiteList();
        fillnetheriteArmorWhiteList();

        //Add all armors to armors hashset
        armors.addAll(leatherArmor);
        armors.addAll(copperArmor);
        armors.addAll(ironArmor);
        armors.addAll(chainmailArmor);
        armors.addAll(goldArmor);
        armors.addAll(diamondArmor);
        armors.addAll(netheriteArmor);

        // The turtle shell's registry id is turtle_helmet. Upstream listed "turtle_shell", which no Minecraft version
        // has, so a mob wearing one was unarmoured to Axes (owner ruling 29, TODO.md §87.E7a-2).
        armors.add("turtle_helmet");
    }

    private void fillEnchantables() {
        enchantables.addAll(armors);
        enchantables.addAll(swords);
        enchantables.addAll(axes);
        enchantables.addAll(hoes);
        enchantables.addAll(pickAxes);
        enchantables.addAll(tridents);
        enchantables.addAll(bows);
        enchantables.addAll(crossbows);
        enchantables.addAll(maces);
        enchantables.addAll(spears);

        enchantables.add("shears");
        enchantables.add("fishing_rod");
        enchantables.add("carrot_on_a_stick");
        enchantables.add("enchanted_book");
        enchantables.add("flint_and_steel");
    }

    private void fillTools() {
        fillWoodToolsWhiteList();
        fillStoneToolsWhiteList();
        fillCopperToolsWhiteList();
        fillIronToolsWhiteList();
        fillGoldToolsWhiteList();
        fillDiamondToolsWhiteList();
        fillNetheriteToolsWhiteList();

        fillSwords();
        fillAxes();
        fillPickAxes();
        fillHoes();
        fillShovels();
        fillTridents();
        fillMaces();
        fillSpears();
        fillStringTools();
        fillPrismarineTools();
        fillBows();
        fillCrossbows();

        //Tools collection
        tools.addAll(woodTools);
        tools.addAll(stoneTools);
        tools.addAll(copperTools);
        tools.addAll(ironTools);
        tools.addAll(goldTools);
        tools.addAll(diamondTools);
        tools.addAll(netheriteTools);
        tools.addAll(tridents);
        tools.addAll(stringTools);
        tools.addAll(bows);
        tools.addAll(crossbows);
        tools.addAll(maces);
        tools.addAll(spears);
    }

    private void fillBows() {
        bows.add("bow");
    }

    private void fillCrossbows() {
        crossbows.add("crossbow");
    }

    private void fillStringTools() {
        stringTools.add("bow");
        stringTools.add("fishing_rod");
        stringTools.add("carrot_on_a_stick");
        stringTools.add("crossbow");
    }

    private void fillPrismarineTools() {
        prismarineTools.add("trident");
    }

    private void fillMaces() {
        maces.add("mace");
    }

    private void fillSpears() {
        spears.add("wooden_spear");
        spears.add("stone_spear");
        spears.add("copper_spear");
        spears.add("iron_spear");
        spears.add("golden_spear");
        spears.add("diamond_spear");
        spears.add("netherite_spear");
    }

    private void fillTridents() {
        tridents.add("trident");
    }

    private void fillSwords() {
        swords.add("wood_sword");
        swords.add("wooden_sword");
        swords.add("stone_sword");
        swords.add("copper_sword");
        swords.add("iron_sword");
        swords.add("gold_sword");
        swords.add("golden_sword");
        swords.add("diamond_sword");
        swords.add("netherite_sword");
    }

    private void fillAxes() {
        axes.add("wood_axe");
        axes.add("wooden_axe");
        axes.add("stone_axe");
        axes.add("copper_axe");
        axes.add("iron_axe");
        axes.add("gold_axe");
        axes.add("golden_axe");
        axes.add("diamond_axe");
        axes.add("netherite_axe");
    }

    private void fillPickAxes() {
        pickAxes.add("wood_pickaxe");
        pickAxes.add("wooden_pickaxe");
        pickAxes.add("stone_pickaxe");
        pickAxes.add("copper_pickaxe");
        pickAxes.add("iron_pickaxe");
        pickAxes.add("gold_pickaxe");
        pickAxes.add("golden_pickaxe");
        pickAxes.add("diamond_pickaxe");
        pickAxes.add("netherite_pickaxe");
    }

    private void fillHoes() {
        hoes.add("wood_hoe");
        hoes.add("wooden_hoe");
        hoes.add("stone_hoe");
        hoes.add("copper_hoe");
        hoes.add("iron_hoe");
        hoes.add("gold_hoe");
        hoes.add("golden_hoe");
        hoes.add("diamond_hoe");
        hoes.add("netherite_hoe");
    }

    private void fillShovels() {
        shovels.add("wood_shovel");
        shovels.add("wooden_shovel");
        shovels.add("stone_shovel");
        shovels.add("copper_shovel");
        shovels.add("iron_shovel");
        shovels.add("gold_shovel");
        shovels.add("golden_shovel");
        shovels.add("diamond_shovel");
        shovels.add("netherite_shovel");
    }

    private void fillLeatherArmorWhiteList() {
        leatherArmor.add("leather_helmet");
        leatherArmor.add("leather_chestplate");
        leatherArmor.add("leather_leggings");
        leatherArmor.add("leather_boots");
    }

    private void fillCopperArmorWhiteList() {
        copperArmor.add("copper_helmet");
        copperArmor.add("copper_chestplate");
        copperArmor.add("copper_leggings");
        copperArmor.add("copper_boots");
    }

    private void fillIronArmorWhiteList() {
        ironArmor.add("iron_helmet");
        ironArmor.add("iron_chestplate");
        ironArmor.add("iron_leggings");
        ironArmor.add("iron_boots");
    }

    private void fillChainmailWhiteList() {
        chainmailArmor.add("chainmail_helmet");
        chainmailArmor.add("chainmail_chestplate");
        chainmailArmor.add("chainmail_leggings");
        chainmailArmor.add("chainmail_boots");
    }

    private void fillGoldArmorWhiteList() {
        goldArmor.add("gold_helmet");
        goldArmor.add("gold_chestplate");
        goldArmor.add("gold_leggings");
        goldArmor.add("gold_boots");

        //Gold became Golden post 1.13
        goldArmor.add("golden_helmet");
        goldArmor.add("golden_chestplate");
        goldArmor.add("golden_leggings");
        goldArmor.add("golden_boots");
    }

    private void fillDiamondArmorWhiteList() {
        diamondArmor.add("diamond_helmet");
        diamondArmor.add("diamond_chestplate");
        diamondArmor.add("diamond_leggings");
        diamondArmor.add("diamond_boots");
    }

    private void fillnetheriteArmorWhiteList() {
        netheriteArmor.add("netherite_helmet");
        netheriteArmor.add("netherite_chestplate");
        netheriteArmor.add("netherite_leggings");
        netheriteArmor.add("netherite_boots");
    }

    private void fillWoodToolsWhiteList() {
        woodTools.add("wood_sword");
        woodTools.add("wood_axe");
        woodTools.add("wood_hoe");
        woodTools.add("wood_pickaxe");
        woodTools.add("wood_shovel");

        //Wood became wooden post 1.13
        woodTools.add("wooden_sword");
        woodTools.add("wooden_axe");
        woodTools.add("wooden_hoe");
        woodTools.add("wooden_pickaxe");
        woodTools.add("wooden_shovel");
        woodTools.add("wooden_spear");
    }

    private void fillStoneToolsWhiteList() {
        stoneTools.add("stone_sword");
        stoneTools.add("stone_axe");
        stoneTools.add("stone_hoe");
        stoneTools.add("stone_pickaxe");
        stoneTools.add("stone_shovel");
        stoneTools.add("stone_spear");
    }

    private void fillCopperToolsWhiteList() {
        copperTools.add("copper_sword");
        copperTools.add("copper_axe");
        copperTools.add("copper_hoe");
        copperTools.add("copper_pickaxe");
        copperTools.add("copper_shovel");
        copperTools.add("copper_spear");
    }

    private void fillIronToolsWhiteList() {
        ironTools.add("iron_sword");
        ironTools.add("iron_axe");
        ironTools.add("iron_hoe");
        ironTools.add("iron_pickaxe");
        ironTools.add("iron_shovel");
        ironTools.add("iron_spear");

        //Used for repair, remove in 2.2
        //TODO: Remove in config update
        ironTools.add("bucket");
        ironTools.add("flint_and_steel");
        ironTools.add("shears");
    }

    private void fillGoldToolsWhiteList() {
        goldTools.add("gold_sword");
        goldTools.add("gold_axe");
        goldTools.add("gold_hoe");
        goldTools.add("gold_pickaxe");
        goldTools.add("gold_shovel");

        //Gold became golden post 1.13
        goldTools.add("golden_sword");
        goldTools.add("golden_axe");
        goldTools.add("golden_hoe");
        goldTools.add("golden_pickaxe");
        goldTools.add("golden_shovel");
        goldTools.add("golden_spear");
    }

    private void fillDiamondToolsWhiteList() {
        diamondTools.add("diamond_sword");
        diamondTools.add("diamond_axe");
        diamondTools.add("diamond_hoe");
        diamondTools.add("diamond_pickaxe");
        diamondTools.add("diamond_shovel");
        diamondTools.add("diamond_spear");
    }

    private void fillNetheriteToolsWhiteList() {
        netheriteTools.add("netherite_sword");
        netheriteTools.add("netherite_axe");
        netheriteTools.add("netherite_hoe");
        netheriteTools.add("netherite_pickaxe");
        netheriteTools.add("netherite_shovel");
        netheriteTools.add("netherite_spear");
    }

    private void fillGlassBlockWhiteList() {
        glassBlocks.add("glass");
        glassBlocks.add("glass_pane");
        glassBlocks.add("black_stained_glass");
        glassBlocks.add("black_stained_glass_pane");
        glassBlocks.add("blue_stained_glass");
        glassBlocks.add("blue_stained_glass_pane");
        glassBlocks.add("brown_stained_glass");
        glassBlocks.add("brown_stained_glass_pane");
        glassBlocks.add("cyan_stained_glass");
        glassBlocks.add("cyan_stained_glass_pane");
        glassBlocks.add("gray_stained_glass");
        glassBlocks.add("gray_stained_glass_pane");
        glassBlocks.add("green_stained_glass");
        glassBlocks.add("green_stained_glass_pane");
        glassBlocks.add("light_blue_stained_glass");
        glassBlocks.add("light_blue_stained_glass_pane");
        glassBlocks.add("light_gray_stained_glass");
        glassBlocks.add("light_gray_stained_glass_pane");
        glassBlocks.add("lime_stained_glass");
        glassBlocks.add("lime_stained_glass_pane");
        glassBlocks.add("magenta_stained_glass");
        glassBlocks.add("magenta_stained_glass_pane");
        glassBlocks.add("orange_stained_glass");
        glassBlocks.add("orange_stained_glass_pane");
        glassBlocks.add("pink_stained_glass");
        glassBlocks.add("pink_stained_glass_pane");
        glassBlocks.add("purple_stained_glass");
        glassBlocks.add("purple_stained_glass_pane");
        glassBlocks.add("red_stained_glass");
        glassBlocks.add("red_stained_glass_pane");
        glassBlocks.add("white_stained_glass");
        glassBlocks.add("white_stained_glass_pane");
        glassBlocks.add("yellow_stained_glass");
        glassBlocks.add("yellow_stained_glass_pane");
    }

    private void fillFoodWhiteList() {
        foodItemWhiteList.add("apple");
        foodItemWhiteList.add("baked_potato");
        foodItemWhiteList.add("beetroot");
        foodItemWhiteList.add("beetroot_soup");
        foodItemWhiteList.add("bread");
        foodItemWhiteList.add("cake");
        foodItemWhiteList.add("carrot");
        foodItemWhiteList.add("chorus_fruit");
        foodItemWhiteList.add("cooked_chicken");
        foodItemWhiteList.add("cooked_cod");
        foodItemWhiteList.add("cooked_mutton");
        foodItemWhiteList.add("cooked_porkchop");
        foodItemWhiteList.add("cooked_rabbit");
        foodItemWhiteList.add("cooked_salmon");
        foodItemWhiteList.add("cookie");
        foodItemWhiteList.add("dried_kelp");
        foodItemWhiteList.add("golden_apple");
        foodItemWhiteList.add("enchanted_golden_apple");
        foodItemWhiteList.add("golden_carrot");
        foodItemWhiteList.add("melon_slice");
        foodItemWhiteList.add("mushroom_stew");
        foodItemWhiteList.add("poisonous_potato");
        foodItemWhiteList.add("potato");
        foodItemWhiteList.add("pumpkin_pie");
        foodItemWhiteList.add("rabbit_stew");
        foodItemWhiteList.add("raw_beef");
        foodItemWhiteList.add("raw_chicken");
        foodItemWhiteList.add("raw_cod");
        foodItemWhiteList.add("raw_mutton");
        foodItemWhiteList.add("raw_porkchop");
        foodItemWhiteList.add("raw_rabbit");
        foodItemWhiteList.add("raw_salmon");
        foodItemWhiteList.add("rotten_flesh");
        foodItemWhiteList.add("suspicious_stew");
        foodItemWhiteList.add("sweet_berries");
        foodItemWhiteList.add("tropical_fish");
    }

    /**
     * Checks if the id provided is used as armor
     *
     * @param id target item id
     * @return true if the item id matches armor
     */
    public boolean isArmor(@NotNull String id) {
        return armors.contains(id);
    }

    public boolean isTool(@NotNull String id) {
        return tools.contains(id);
    }

    public boolean isEnchantable(@NotNull String id) {
        return enchantables.contains(id);
    }

    public boolean isOre(@NotNull String id) {
        return ores.contains(id);
    }

    public boolean isBow(@NotNull String id) {
        return bows.contains(id);
    }

    public boolean isCrossbow(@NotNull String id) {
        return crossbows.contains(id);
    }

    public boolean isTrident(@NotNull String id) {
        return tridents.contains(id);
    }

    public boolean isMace(@NotNull String id) {
        return maces.contains(id);
    }

    public boolean isSpear(@NotNull String id) {
        return spears.contains(id);
    }

    /**
     * The registry-id paths of every spear, as an unmodifiable view.
     *
     * <p>Exposed so {@link com.gmail.nossr50.util.skills.SkillAvailability} can ask the item registry
     * whether <em>this</em> Minecraft version has any of them, without keeping a second copy of the
     * list. A second copy is how two answers to the same question start disagreeing: {@link #isSpear}
     * would classify an item the availability probe never looked for.
     */
    public @NotNull Set<String> getSpears() {
        return Collections.unmodifiableSet(spears);
    }

    /**
     * The registry-id paths of every mace, as an unmodifiable view.
     *
     * <p>Same contract and same reason as {@link #getSpears()}: {@link
     * com.gmail.nossr50.util.skills.SkillAvailability} asks the item registry whether this Minecraft
     * version furnishes any of them, and reads the list {@link #isMace} classifies from rather than
     * keeping a second copy that can drift out of agreement with it.
     */
    public @NotNull Set<String> getMaces() {
        return Collections.unmodifiableSet(maces);
    }

    public boolean isLeatherArmor(@NotNull String id) {
        return leatherArmor.contains(id);
    }

    public boolean isCopperArmor(@NotNull String id) {
        return copperArmor.contains(id);
    }

    public boolean isIronArmor(@NotNull String id) {
        return ironArmor.contains(id);
    }

    public boolean isGoldArmor(@NotNull String id) {
        return goldArmor.contains(id);
    }

    public boolean isDiamondArmor(@NotNull String id) {
        return diamondArmor.contains(id);
    }

    public boolean isChainmailArmor(@NotNull String id) {
        return chainmailArmor.contains(id);
    }

    public boolean isNetheriteArmor(@NotNull String id) {
        return netheriteArmor.contains(id);
    }

    public boolean isWoodTool(@NotNull String id) {
        return woodTools.contains(id);
    }

    public boolean isStoneTool(@NotNull String id) {
        return stoneTools.contains(id);
    }

    public boolean isCopperTool(@NotNull String id) {
        return copperTools.contains(id);
    }

    public boolean isIronTool(@NotNull String id) {
        return ironTools.contains(id);
    }

    public boolean isGoldTool(@NotNull String id) {
        return goldTools.contains(id);
    }

    public boolean isDiamondTool(@NotNull String id) {
        return diamondTools.contains(id);
    }

    public boolean isSword(@NotNull String id) {
        return swords.contains(id);
    }

    public boolean isAxe(@NotNull String id) {
        return axes.contains(id);
    }

    public boolean isPickAxe(@NotNull String id) {
        return pickAxes.contains(id);
    }

    public boolean isShovel(@NotNull String id) {
        return shovels.contains(id);
    }

    public boolean isHoe(@NotNull String id) {
        return hoes.contains(id);
    }

    public boolean isNetheriteTool(@NotNull String id) {
        return netheriteTools.contains(id);
    }

    public boolean isStringTool(@NotNull String id) {
        return stringTools.contains(id);
    }

    public boolean isPrismarineTool(@NotNull String id) {
        return prismarineTools.contains(id);
    }

    public boolean isGlass(@NotNull String id) {
        return glassBlocks.contains(id);
    }

    public boolean isFood(@NotNull String id) {
        return foodItemWhiteList.contains(id);
    }

    private void fillMultiBlockPlantSet() {
        //Multi-Block Plants
        multiBlockPlant.add("cactus");
        multiBlockPlant.add("cactus_flower");
        multiBlockPlant.add("chorus_plant");
        multiBlockPlant.add("chorus_flower");
        multiBlockPlant.add("sugar_cane");
        multiBlockPlant.add("kelp_plant");
        multiBlockPlant.add("kelp");
        multiBlockPlant.add("tall_seagrass");
        multiBlockPlant.add("large_fern");
        multiBlockPlant.add("tall_grass");
        multiBlockPlant.add("bamboo");
        // PORT (upstream bug, fixed): legacy lists "twisted_vines_plant" in the *hanging* set, which
        // is wrong twice over. The block is registered as `twisting_vines_plant` (both experience.yml
        // and config.yml spell it correctly), so the misspelled key never matched anything and
        // twisting vines were treated as a single-block plant. And they grow *upwards*
        // (`TwistingVinesBlock` passes `Direction.UP` to `AbstractPlantStemBlock`, bytecode-verified),
        // so breaking one detaches the column above it — an upward scan, i.e. this set, not the
        // hanging one. Weeping vines / cave vines / pale hanging moss really do hang downwards.
        multiBlockPlant.add("twisting_vines_plant");
    }

    private void fillMultiBlockHangingPlantSet() {
        multiBlockHangingPlant.add("weeping_vines_plant");
        multiBlockHangingPlant.add("cave_vines_plant");
        multiBlockHangingPlant.add("pale_hanging_moss");
    }

    private void fillShroomyWhiteList() {
        canMakeShroomyWhiteList.add("dirt");
        canMakeShroomyWhiteList.add("grass_block");
        canMakeShroomyWhiteList.add("dirt_path");
    }

    private void fillHylianLuckFlowers() {
        // The nine small flowers legacy TreasureConfig lists individually for the "Flowers" group.
        hylianLuckFlowers.add("poppy");
        hylianLuckFlowers.add("dandelion");
        hylianLuckFlowers.add("blue_orchid");
        hylianLuckFlowers.add("allium");
        hylianLuckFlowers.add("azure_bluet");
        hylianLuckFlowers.add("orange_tulip");
        hylianLuckFlowers.add("pink_tulip");
        hylianLuckFlowers.add("red_tulip");
        hylianLuckFlowers.add("white_tulip");
    }

    private void fillHylianLuckBushBlocks() {
        // The non-sapling members of the "Bushes" group (saplings come from the live saplings tag).
        hylianLuckBushBlocks.add("fern");
        hylianLuckBushBlocks.add("short_grass");
        hylianLuckBushBlocks.add("dead_bush");
    }

    private void fillBlockCrackerWhiteList() {
        blockCrackerWhiteList.add("stone_bricks");
        blockCrackerWhiteList.add("infested_stone_bricks");
        // Upstream bug: the four below are handled by the Block Cracker conversion switch (see
        // Unarmed#blockCrackerConversionTarget) but were never whitelisted here, and the whitelist
        // gates the call — so upstream could only ever crack the two stone-brick variants and those
        // switch arms were dead. Same class of bug as the stale grass_path in fillMossyWhiteList.
        blockCrackerWhiteList.add("deepslate_bricks");
        blockCrackerWhiteList.add("deepslate_tiles");
        blockCrackerWhiteList.add("polished_blackstone_bricks");
        blockCrackerWhiteList.add("nether_bricks");
    }

    private void fillHerbalismAbilityBlackList() {
        herbalismAbilityBlackList.add("dirt");
        herbalismAbilityBlackList.add("grass_block");
        herbalismAbilityBlackList.add("dirt_path");
        herbalismAbilityBlackList.add("farmland");
    }

    private void fillTreeFellerDestructibleWhiteList() {
        treeFellerDestructibleWhiteList.add("pale_hanging_moss");
        treeFellerDestructibleWhiteList.add("oak_leaves");
        treeFellerDestructibleWhiteList.add("cherry_leaves");
        treeFellerDestructibleWhiteList.add("acacia_leaves");
        treeFellerDestructibleWhiteList.add("birch_leaves");
        treeFellerDestructibleWhiteList.add("dark_oak_leaves");
        treeFellerDestructibleWhiteList.add("pale_oak_leaves");
        treeFellerDestructibleWhiteList.add("jungle_leaves");
        treeFellerDestructibleWhiteList.add("spruce_leaves");
        treeFellerDestructibleWhiteList.add("azalea_leaves");
        treeFellerDestructibleWhiteList.add("flowering_azalea_leaves");
        treeFellerDestructibleWhiteList.add("mangrove_leaves");
        treeFellerDestructibleWhiteList.add("mangrove_roots");
        treeFellerDestructibleWhiteList.add("nether_wart_block");
        treeFellerDestructibleWhiteList.add("warped_wart_block");
        treeFellerDestructibleWhiteList.add("brown_mushroom_block");
        treeFellerDestructibleWhiteList.add("red_mushroom_block");
    }

    private void fillMossyWhiteList() {
        mossyWhiteList.add("cobblestone");
        mossyWhiteList.add("dirt");
        // PORT (§F upstream-bug fix): upstream still lists only "grass_path", the pre-1.17 name of
        // this block. Against a modern registry that entry matches nothing, so a dirt path could
        // never be mossified even though the conversion table maps it (see
        // Herbalism#greenTerraConversionTarget). Both names are listed: "dirt_path" is what actually
        // matches, "grass_path" is kept so an operator's pre-1.17 expectations still read true.
        mossyWhiteList.add("dirt_path");
        mossyWhiteList.add("grass_path");
        mossyWhiteList.add("stone_bricks");
        mossyWhiteList.add("cobblestone_wall");
    }

    private void addCommonToBlackList(Set<String> blackList) {
        // All things that should be on both the tools and ability blacklist get added here
        addButtonsToBlackList(blackList);
        addTrapdoorsToBlackList(blackList);
        addFenceGatesToBlackList(blackList);
        addBedsToBlacklist(blackList);
        addPressurePlatesToBlackList(blackList);
        addChestsToBlackList(blackList);
        addGolemStatuesToBlackList(blackList);
        addShelvesToBlackList(blackList);
        addDoorsToBlackList(blackList);
        addFencesToBlackList(blackList);
        addSignsToBlackList(blackList);
        addHangingSignsToBlackList(blackList);
        addShulkerBoxesToBlackList(blackList);
        addMiscInteractableToBlackList(blackList);
    }

    private void addButtonsToBlackList(Set<String> blackList) {
        blackList.add("oak_button");
        blackList.add("spruce_button");
        blackList.add("birch_button");
        blackList.add("jungle_button");
        blackList.add("acacia_button");
        blackList.add("dark_oak_button");
        blackList.add("mangrove_button");
        blackList.add("cherry_button");
        blackList.add("pale_oak_button");
        blackList.add("bamboo_button");
        blackList.add("crimson_button");
        blackList.add("warped_button");
        // Non-wood buttons
        blackList.add("stone_button");
        blackList.add("polished_blackstone_button");
    }

    private void addTrapdoorsToBlackList(Set<String> blackList) {
        // Wood Trapdoors
        blackList.add("oak_trapdoor");
        blackList.add("spruce_trapdoor");
        blackList.add("birch_trapdoor");
        blackList.add("jungle_trapdoor");
        blackList.add("acacia_trapdoor");
        blackList.add("dark_oak_trapdoor");
        blackList.add("mangrove_trapdoor");
        blackList.add("cherry_trapdoor");
        blackList.add("pale_oak_trapdoor");
        blackList.add("bamboo_trapdoor");
        blackList.add("crimson_trapdoor");
        blackList.add("warped_trapdoor");

        // Copper Trapdoors
        blackList.add("waxed_copper_trapdoor");
        blackList.add("waxed_exposed_copper_trapdoor");
        blackList.add("waxed_weathered_copper_trapdoor");
        blackList.add("waxed_oxidized_copper_trapdoor");
        blackList.add("copper_trapdoor");
        blackList.add("exposed_copper_trapdoor");
        blackList.add("weathered_copper_trapdoor");
        blackList.add("oxidized_copper_trapdoor");

        // Other Trapdoors
        blackList.add("iron_trapdoor");
    }

    private void addFenceGatesToBlackList(Set<String> blackList) {
        // Fence Gates
        blackList.add("oak_fence_gate");
        blackList.add("spruce_fence_gate");
        blackList.add("birch_fence_gate");
        blackList.add("jungle_fence_gate");
        blackList.add("acacia_fence_gate");
        blackList.add("dark_oak_fence_gate");
        blackList.add("mangrove_fence_gate");
        blackList.add("cherry_fence_gate");
        blackList.add("pale_oak_fence_gate");
        blackList.add("bamboo_fence_gate");
        blackList.add("crimson_fence_gate");
        blackList.add("warped_fence_gate");
    }

    private void addBedsToBlacklist(Set<String> blackList) {
        blackList.add("black_bed");
        blackList.add("blue_bed");
        blackList.add("brown_bed");
        blackList.add("cyan_bed");
        blackList.add("gray_bed");
        blackList.add("green_bed");
        blackList.add("light_blue_bed");
        blackList.add("light_gray_bed");
        blackList.add("lime_bed");
        blackList.add("magenta_bed");
        blackList.add("orange_bed");
        blackList.add("pink_bed");
        blackList.add("purple_bed");
        blackList.add("red_bed");
        blackList.add("white_bed");
        blackList.add("yellow_bed");
    }

    private void addPressurePlatesToBlackList(Set<String> blackList) {
        blackList.add("oak_pressure_plate");
        blackList.add("spruce_pressure_plate");
        blackList.add("birch_pressure_plate");
        blackList.add("jungle_pressure_plate");
        blackList.add("acacia_pressure_plate");
        blackList.add("dark_oak_pressure_plate");
        blackList.add("mangrove_pressure_plate");
        blackList.add("cherry_pressure_plate");
        blackList.add("pale_oak_pressure_plate");
        blackList.add("bamboo_pressure_plate");
        blackList.add("crimson_pressure_plate");
        blackList.add("warped_pressure_plate");
        blackList.add("stone_pressure_plate");
        blackList.add("light_weighted_pressure_plate");
        blackList.add("heavy_weighted_pressure_plate");
        blackList.add("polished_blackstone_pressure_plate");
    }

    private void addChestsToBlackList(Set<String> blackList) {
        blackList.add("chest");
        blackList.add("copper_chest");
        blackList.add("waxed_copper_chest");
        blackList.add("exposed_copper_chest");
        blackList.add("weathered_copper_chest");
        blackList.add("oxidized_copper_chest");
        blackList.add("trapped_chest");
        blackList.add("ender_chest");
    }

    private void addShelvesToBlackList(Set<String> blackList) {
        blackList.add("oak_shelf");
        blackList.add("spruce_shelf");
        blackList.add("birch_shelf");
        blackList.add("jungle_shelf");
        blackList.add("acacia_shelf");
        blackList.add("dark_oak_shelf");
        blackList.add("mangrove_shelf");
        blackList.add("cherry_shelf");
        blackList.add("pale_oak_shelf");
        blackList.add("bamboo_shelf");
        blackList.add("crimson_shelf");
        blackList.add("warped_shelf");
    }

    private void addGolemStatuesToBlackList(Set<String> blackList) {
        blackList.add("copper_golem_statue");
        blackList.add("waxed_copper_golem_statue");
        blackList.add("exposed_copper_golem_statue");
        blackList.add("weathered_copper_golem_statue");
        blackList.add("oxidized_copper_golem_statue");
    }

    private void addDoorsToBlackList(Set<String> blackList) {
        // Doors
        blackList.add("oak_door");
        blackList.add("spruce_door");
        blackList.add("birch_door");
        blackList.add("jungle_door");
        blackList.add("acacia_door");
        blackList.add("dark_oak_door");
        blackList.add("mangrove_door");
        blackList.add("cherry_door");
        blackList.add("pale_oak_door");
        blackList.add("bamboo_door");
        blackList.add("crimson_door");
        blackList.add("warped_door");

        // Metal
        blackList.add("iron_door");
        blackList.add("copper_door");
        blackList.add("exposed_copper_door");
        blackList.add("weathered_copper_door");
        blackList.add("oxidized_copper_door");
        blackList.add("waxed_copper_door");
        blackList.add("waxed_exposed_copper_door");
        blackList.add("waxed_weathered_copper_door");
        blackList.add("waxed_oxidized_copper_door");
    }

    private void addFencesToBlackList(Set<String> blackList) {
        // Fences
        blackList.add("oak_fence");
        blackList.add("spruce_fence");
        blackList.add("birch_fence");
        blackList.add("jungle_fence");
        blackList.add("acacia_fence");
        blackList.add("dark_oak_fence");
        blackList.add("mangrove_fence");
        blackList.add("cherry_fence");
        blackList.add("pale_oak_fence");
        blackList.add("bamboo_fence");
        blackList.add("crimson_fence");
        blackList.add("warped_fence");
        blackList.add("dispenser");
        blackList.add("enchanting_table");

        // Metal Fences
        blackList.add("nether_brick_fence");
        blackList.add("iron_bars");
    }

    private void addSignsToBlackList(Set<String> blackList) {
        // Sign
        blackList.add("oak_sign");
        blackList.add("spruce_sign");
        blackList.add("birch_sign");
        blackList.add("jungle_sign");
        blackList.add("acacia_sign");
        blackList.add("dark_oak_sign");
        blackList.add("mangrove_sign");
        blackList.add("cherry_sign");
        blackList.add("pale_oak_sign");
        blackList.add("bamboo_sign");
        blackList.add("crimson_sign");
        blackList.add("warped_sign");
    }

    private void addHangingSignsToBlackList(Set<String> blackList) {
        // Hanging Sign
        blackList.add("oak_hanging_sign");
        blackList.add("spruce_hanging_sign");
        blackList.add("birch_hanging_sign");
        blackList.add("jungle_hanging_sign");
        blackList.add("acacia_hanging_sign");
        blackList.add("dark_oak_hanging_sign");
        blackList.add("mangrove_hanging_sign");
        blackList.add("cherry_hanging_sign");
        blackList.add("pale_oak_hanging_sign");
        blackList.add("bamboo_hanging_sign");
        blackList.add("crimson_hanging_sign");
        blackList.add("warped_hanging_sign");
    }

    private void addShulkerBoxesToBlackList(Set<String> blackList) {
        // Shulker Boxes
        blackList.add("black_shulker_box");
        blackList.add("blue_shulker_box");
        blackList.add("brown_shulker_box");
        blackList.add("cyan_shulker_box");
        blackList.add("gray_shulker_box");
        blackList.add("green_shulker_box");
        blackList.add("light_blue_shulker_box");
        blackList.add("lime_shulker_box");
        blackList.add("magenta_shulker_box");
        blackList.add("orange_shulker_box");
        blackList.add("pink_shulker_box");
        blackList.add("purple_shulker_box");
        blackList.add("red_shulker_box");
        blackList.add("light_gray_shulker_box");
        blackList.add("white_shulker_box");
        blackList.add("yellow_shulker_box");
        blackList.add("shulker_box");
    }

    private void addMiscInteractableToBlackList(Set<String> blackList) {
        blackList.add("bell");
        blackList.add("barrel");
        blackList.add("blast_furnace");
        blackList.add("campfire");
        blackList.add("soul_campfire");
        blackList.add("cartography_table");
        blackList.add("composter");
        blackList.add("grindstone");
        blackList.add("lectern");
        blackList.add("loom");
        blackList.add("scaffolding");
        blackList.add("smoker");
        blackList.add("stonecutter");
        blackList.add("sweet_berry_bush");
        blackList.add("smithing_table");
        blackList.add("lodestone");
        blackList.add("respawn_anchor");
        blackList.add("chiseled_bookshelf");
        blackList.add("brewing_stand");
        blackList.add("bookshelf");
        blackList.add("cake");
        blackList.add("dispenser");
        blackList.add("enchanting_table");
        blackList.add("furnace");
        blackList.add("jukebox");
        blackList.add("lever");
        blackList.add("note_block");
        blackList.add("crafting_table");
        blackList.add("beacon");
        blackList.add("anvil");
        blackList.add("dropper");
        blackList.add("hopper");
        blackList.add("armor_stand");
        blackList.add("mannequin");
    }

    private void fillAbilityBlackList() {
        addCommonToBlackList(abilityBlackList);
    }

    private void fillToolBlackList() {
        addCommonToBlackList(toolBlackList);
        // TODO: Organize later...
        toolBlackList.add("stripped_cherry_log");
        toolBlackList.add("stripped_cherry_wood");
        toolBlackList.add("stripped_acacia_log");
        toolBlackList.add("stripped_acacia_wood");
        toolBlackList.add("stripped_birch_log");
        toolBlackList.add("stripped_birch_wood");
        toolBlackList.add("stripped_dark_oak_log");
        toolBlackList.add("stripped_pale_oak_log");
        toolBlackList.add("stripped_dark_oak_wood");
        toolBlackList.add("stripped_pale_oak_wood");
        toolBlackList.add("stripped_jungle_log");
        toolBlackList.add("stripped_jungle_wood");
        toolBlackList.add("stripped_oak_log");
        toolBlackList.add("stripped_oak_wood");
        toolBlackList.add("stripped_spruce_log");
        toolBlackList.add("stripped_spruce_wood");
        toolBlackList.add("mangrove_wood");
        toolBlackList.add("mangrove_log");
        toolBlackList.add("stripped_mangrove_log");
        toolBlackList.add("acacia_log");
        toolBlackList.add("acacia_wood");
        toolBlackList.add("birch_log");
        toolBlackList.add("birch_wood");
        toolBlackList.add("dark_oak_log");
        toolBlackList.add("pale_oak_log");
        toolBlackList.add("dark_oak_wood");
        toolBlackList.add("pale_oak_wood");
        toolBlackList.add("jungle_log");
        toolBlackList.add("jungle_wood");
        toolBlackList.add("oak_log");
        toolBlackList.add("oak_wood");
        toolBlackList.add("spruce_log");
    }

    public boolean isIntendedToolPickaxe(@NotNull String string) {
        return intendedToolPickAxe.contains(string);
    }

    public @NotNull HashSet<String> getNetheriteArmor() {
        return netheriteArmor;
    }

    public @NotNull HashSet<String> getNetheriteTools() {
        return netheriteTools;
    }


    public int getTier(@NotNull String id) {
        return tierValue.getOrDefault(id, 1); //1 for unknown items
    }

    /**
     * How many other creatures a Serrated Strikes / Skull Splitter swing with this tool may strike (legacy
     * {@code CombatUtils#getTier}). Not {@link #getTier}, which is the armour-quality table.
     *
     * <p>Gold ranks with wood at 1, below stone: upstream's, and intentional. <b>Copper is 2, stone's tier</b> (owner
     * ruling 14, TODO.md §87.D2): legacy's ladder predates copper tools and scored them 0, so a copper weapon's AoE
     * struck nobody; vanilla gives copper stone's damage bonus. Anything else (a bare fist, an unknown id) is 0: no AoE.
     *
     * @param id the item's registry-id path
     * @return the number of extra creatures the AoE may strike
     */
    public int getWeaponTier(@NotNull String id) {
        if (isWoodTool(id) || isGoldTool(id)) {
            return 1;
        } else if (isStoneTool(id) || isCopperTool(id)) {
            return 2;
        } else if (isIronTool(id)) {
            return 3;
        } else if (isDiamondTool(id)) {
            return 4;
        } else if (isNetheriteTool(id)) {
            return 5;
        }
        return 0;
    }

    /** Every sword and axe id this store knows: the weapons whose super ability cleaves. For the tier test. */
    @NotNull Set<String> weaponIds() {
        final Set<String> ids = new HashSet<>(swords);
        ids.addAll(axes);
        return Collections.unmodifiableSet(ids);
    }

    private void addToHashSet(@NotNull String string, @NotNull HashSet<String> stringHashSet) {
        stringHashSet.add(string.toLowerCase(Locale.ENGLISH));
    }
}
