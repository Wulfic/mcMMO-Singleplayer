package com.gmail.nossr50.clientsmoke.fixture;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
//? if >=26.4 {
/*import net.minecraft.world.level.block.sounds.BlockSoundSets;
*///?} else {
import net.minecraft.world.level.block.SoundType;
//?}
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * The modded content gate 15's {@code compat.*} scenarios break, swing, repair and fight (TODO.md 88.C C.6): a stand-in
 * for another mod, in the probe jar only, never in mcMMO's. Every loader's probe registers exactly this, in registry
 * order (blocks, items, entity types), from its own registration point; the tags, recipe, loot tables, models and the
 * mod compat file are data in the probe jar ({@code data/mcmmo_probe}, {@code data/c}, {@code data/minecraft}).
 *
 * <p>Each value is chosen so a wrong source shows: the plain ore is paid by its tag tier (1300, iron), the filed ore's
 * tag tier (900, stone) is beaten by the probe's compat file (1500), and the sword's durability sits between the vanilla
 * ladder's diamond and netherite rungs although it is repaired with iron.
 *
 * <p>The content namespace is {@value #NAMESPACE} on every loader, whatever the probe's mod id there, so one set of
 * data files and one set of ids serve all four.
 */
public final class ProbeContent {

    public static final String NAMESPACE = "mcmmo_probe";

    /** {@code #c:ores} + {@code #minecraft:needs_iron_tool}: mcMMO's tag default pays it as an iron-tier ore. */
    public static final Identifier ORE = id("probe_ore");
    /** {@code #c:ores} + {@code #minecraft:needs_stone_tool}, and named by the probe's compat file. */
    public static final Identifier FILED_ORE = id("probe_filed_ore");
    /** A {@link CropBlock} in {@code #minecraft:crops}, planted from {@link #SEEDS}. */
    public static final Identifier CROP = id("probe_crop");
    public static final Identifier SEEDS = id("probe_seeds");
    /** In {@code #minecraft:swords}, repaired with {@code #minecraft:iron_tool_materials}, crafted from 2 iron ingots. */
    public static final Identifier SWORD = id("probe_sword");
    /** A zombie under its own MONSTER type, which no config row and no compat file names. */
    public static final Identifier MONSTER = id("probe_monster");

    /** Between the vanilla ladder's diamond (1561) and netherite (2031) rungs, measured in C.2. */
    public static final int SWORD_DURABILITY = 1600;
    /** The compat file's figure for {@link #FILED_ORE} ({@code data/mcmmo_probe/mcmmo/compat/probe.json}). */
    public static final int FILED_ORE_FILE_XP = 1500;

    private static final ToolMaterial SWORD_MATERIAL = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL,
            SWORD_DURABILITY, 6.0F, 2.0F, 14, ItemTags.IRON_TOOL_MATERIALS);

    // Built inside each registry's registration window (a block or entity type built after its registry froze throws),
    // once: a loader that asks twice gets the same instances.
    private static Map<Identifier, Block> blocks;
    private static Map<Identifier, Item> items;
    private static EntityType<Zombie> monster;

    private ProbeContent() {
    }

    /** The blocks, in registration order. Call while the block registry takes entries. */
    public static synchronized Map<Identifier, Block> blocks() {
        if (blocks == null) {
            final Map<Identifier, Block> built = new LinkedHashMap<>();
            built.put(ORE, new Block(ore(ORE)));
            built.put(FILED_ORE, new Block(ore(FILED_ORE)));
            built.put(CROP, new ProbeCrop(BlockBehaviour.Properties.of().setId(key(Registries.BLOCK, CROP))
                    //? if >=26.4 {
                    /*.mapColor(MapColor.PLANT).noCollision().randomTicks().instabreak().sound(BlockSoundSets.CROP)));
                    *///?} else {
                    .mapColor(MapColor.PLANT).noCollision().randomTicks().instabreak().sound(SoundType.CROP)));
                    //?}
            blocks = built;
        }
        return blocks;
    }

    /** The items, in registration order. Call while the item registry takes entries, after {@link #blocks()}. */
    public static synchronized Map<Identifier, Item> items() {
        if (blocks == null) {
            throw new IllegalStateException("mcMMO probe: the item registry opened before the block registry; the "
                    + "probe's block items have no blocks");
        }
        if (items == null) {
            final Map<Identifier, Item> built = new LinkedHashMap<>();
            built.put(ORE, new BlockItem(blocks.get(ORE), itemProperties(ORE).useBlockDescriptionPrefix()));
            built.put(FILED_ORE, new BlockItem(blocks.get(FILED_ORE),
                    itemProperties(FILED_ORE).useBlockDescriptionPrefix()));
            built.put(SEEDS, new BlockItem(blocks.get(CROP), itemProperties(SEEDS).useItemDescriptionPrefix()));
            built.put(SWORD, new Item(itemProperties(SWORD).sword(SWORD_MATERIAL, 3.0F, -2.4F)));
            items = built;
        }
        return items;
    }

    /** The probe's monster type. Call while the entity type registry takes entries. */
    public static synchronized EntityType<Zombie> monster() {
        if (monster == null) {
            monster = EntityType.Builder.<Zombie>of(Zombie::new, MobCategory.MONSTER).sized(0.6F, 1.95F)
                    .clientTrackingRange(8).build(key(Registries.ENTITY_TYPE, MONSTER));
        }
        return monster;
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NAMESPACE, path);
    }

    private static <T> ResourceKey<T> key(ResourceKey<? extends net.minecraft.core.Registry<T>> registry,
            Identifier id) {
        return ResourceKey.create(registry, id);
    }

    private static BlockBehaviour.Properties ore(Identifier id) {
        return BlockBehaviour.Properties.of().setId(key(Registries.BLOCK, id)).mapColor(MapColor.STONE)
                // 26.4 made block sounds a data registry (block_sound_set): sound() takes a ResourceKey (javap).
                //? if >=26.4 {
                /*.requiresCorrectToolForDrops().strength(3.0F, 3.0F).sound(BlockSoundSets.STONE);
                *///?} else {
                .requiresCorrectToolForDrops().strength(3.0F, 3.0F).sound(SoundType.STONE);
                //?}
    }

    private static Item.Properties itemProperties(Identifier id) {
        return new Item.Properties().setId(key(Registries.ITEM, id));
    }

    /** A crop whose pick-block item is its own seeds, as a mod's crop is. */
    private static final class ProbeCrop extends CropBlock {

        ProbeCrop(BlockBehaviour.Properties properties) {
            super(properties);
        }

        @Override
        protected ItemLike getBaseSeedId() {
            return BuiltInRegistries.ITEM.getValue(SEEDS);
        }
    }
}
