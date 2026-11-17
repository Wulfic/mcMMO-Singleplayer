package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.DROP_RADIUS;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.FACE;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.first;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.levelThatHolds;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.placeAlone;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.requireUnthrottledXp;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.scaledXp;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.clientsmoke.fixture.ProbeContent;
import com.gmail.nossr50.config.compat.TagDefaults;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.skills.repair.repairables.Repairable;
import com.gmail.nossr50.skills.salvage.salvageables.Salvageable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Another mod's content in game (TODO.md 88.C C.6b): the probe's modded ore, filed ore, sword, crop and monster
 * ({@link ProbeContent}) broken, swung, repaired, salvaged and inspected by a real player, on every loader.
 *
 * <p>🔑 Every expectation is restated here from the fixture's own facts (iron tier, the compat file's 1500, durability
 * 1600, a 2-ingot recipe, Zombie's MONSTER category) and from experience.yml's {@code Mod_Defaults.*} numbers, never
 * asked of mcMMO's resolvers ({@code xpSourced}, {@code GearDefaults}): a scenario that read its expectation from the
 * code under test would pass whatever that code did. Every scenario also asserts something only mcMMO does (XP paid,
 * a bonus round, a repair, a replant), so none passes under the unhooked control; {@code compat.inspect.look_at}
 * ends with a break for that reason (a command is no forward).
 *
 * <p>A probe id that is not registered means the probe jar is not on this game's classpath: INCONCLUSIVE, never a pass.
 */
final class CompatScenarios {

    private static final String HIT = CombatScenarios.HIT;
    private static final String CHAT = "compat.inspect.chat";
    /** Server ticks a replant gets (Green Thumb plants on a delayed task). */
    private static final int REPLANT_WAIT_TICKS = 40;
    /** Client ticks the inspect reply gets to reach the chat. */
    private static final int CHAT_TICKS = 60;
    /** Where the inspected ore stands: in front of the player's eyes (pitch 0), inside the look-at reach. */
    private static final int EYE_ROW = 1;

    private CompatScenarios() {
    }

    static List<Scenario> all() {
        return List.of(oreTier(), fileBeatsTag(), bonusDrops(), swordXp(), weaponTier(), repair(), salvage(), crop(),
                monster(), inspectLookAt());
    }

    // --- the probe's content, looked up when a step runs ----------------------------------------------------------

    private static Block block(Identifier id) {
        require(BuiltInRegistries.BLOCK.containsKey(id), id + " is not registered: the probe's modded content is "
                + "not in this game");
        return BuiltInRegistries.BLOCK.getValue(id);
    }

    private static Item item(Identifier id) {
        require(BuiltInRegistries.ITEM.containsKey(id), id + " is not registered: the probe's modded content is "
                + "not in this game");
        return BuiltInRegistries.ITEM.getValue(id);
    }

    private static EntityType<?> entityType(Identifier id) {
        require(BuiltInRegistries.ENTITY_TYPE.containsKey(id), id + " is not registered: the probe's modded content "
                + "is not in this game");
        return BuiltInRegistries.ENTITY_TYPE.getValue(id);
    }

    /** The probe sword at {@code damage}, its durability checked against the fixture's. */
    private static ItemStack sword(int damage) {
        final ItemStack stack = new ItemStack(item(ProbeContent.SWORD));
        require(stack.getMaxDamage() == ProbeContent.SWORD_DURABILITY, ProbeContent.SWORD + " has durability "
                + stack.getMaxDamage() + ", the fixture says " + ProbeContent.SWORD_DURABILITY);
        stack.setDamageValue(damage);
        return stack;
    }

    private static ExperienceConfig experience() {
        return McMMOMod.getExperienceConfig();
    }

    // --- Mining XP: the tag default, and the mod file over it -------------------------------------------------------

    /**
     * {@code ore} placed alone, broken with a netherite pickaxe: Mining gains {@code raw} (after the multipliers), and
     * no other skill moves.
     */
    private static Scenario oreXp(String id, String converse, Identifier ore, ToIntFunction<ScenarioContext> raw,
            String why) {
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final float[] expected = new float[1];
        return new Scenario(id, converse, List.of(
                Step.server("the ore alone, a pickaxe, a level that holds the gain", ctx -> {
                    requireUnthrottledXp();
                    expected[0] = scaledXp(PrimarySkillType.MINING, raw.applyAsInt(ctx));
                    require(expected[0] > 0.0F, ore + ": " + why + " is 0, so nothing could be measured");
                    placeAlone(ctx, first(ctx), block(ore));
                    ctx.holdInMainHand(ctx.fastNetheritePickaxe());
                    levelThatHolds(ctx, PrimarySkillType.MINING, expected[0]);
                    before.putAll(ctx.skillSnapshot());
                }),
                Actions.breakBlock("break it", BlockSweeps::first, FACE),
                Step.server("score the XP", ctx -> {
                    final List<String> moved = ctx.movedSince(before);
                    final float gained = ctx.xp(PrimarySkillType.MINING);
                    check(Math.abs(gained - expected[0]) < 0.001F, ore + ": Mining gained " + gained + " XP; " + why
                            + " says " + expected[0] + " (skills that moved: " + moved + ")");
                    check(moved.size() == 1, "skills other than Mining moved: " + moved);
                })));
    }

    /**
     * An ore no row and no file names, tagged {@code #c:ores} + {@code #minecraft:needs_iron_tool}: paid
     * {@code Mod_Defaults.Mining.Ore_Needs_Iron_Tool}, which must differ from the stone tier's so a misread tier shows.
     */
    static Scenario oreTier() {
        return oreXp("compat.ore_tier", "the unhooked control: a break nobody hooks pays nothing", ProbeContent.ORE,
                ctx -> {
                    final int iron = experience().getModDefaultOreXp(TagDefaults.OreTier.IRON);
                    require(iron != experience().getModDefaultOreXp(TagDefaults.OreTier.STONE), "experience.yml pays "
                            + "the iron and stone ore tiers the same, so a misread tier cannot show");
                    return iron;
                }, "experience.yml Mod_Defaults.Mining.Ore_Needs_Iron_Tool (its #minecraft:needs_iron_tool tier)");
    }

    /**
     * An ore the probe's compat file pays {@value ProbeContent#FILED_ORE_FILE_XP}, whose tag (stone tier) would pay
     * {@code Mod_Defaults.Mining.Ore_Needs_Stone_Tool}: the file's number, never the tag's.
     */
    static Scenario fileBeatsTag() {
        return oreXp("compat.file_beats_tag", "the unhooked control: a break nobody hooks pays nothing",
                ProbeContent.FILED_ORE, ctx -> {
                    require(experience().getModDefaultOreXp(TagDefaults.OreTier.STONE)
                            != ProbeContent.FILED_ORE_FILE_XP, "the stone-tier default equals the compat file's "
                            + ProbeContent.FILED_ORE_FILE_XP + ", so the file cannot be told from the tag");
                    return ProbeContent.FILED_ORE_FILE_XP;
                }, "the probe's compat file (data/mcmmo_probe/mcmmo/compat/probe.json)");
    }

    // --- Mining bonus drops ----------------------------------------------------------------------------------------

    /**
     * Both modded ores (bonus drops on: one by its {@code #c:ores} tag default, one by the compat file) at Double
     * Drops' unlock with every roll ON: mcMMO asks for exactly one bonus round, and the ore (which drops itself, once)
     * lands twice.
     */
    static Scenario bonusDrops() {
        final int[] unlock = new int[1];
        return new Scenario("compat.bonus_drops", "the unhooked control: mcMMO never rolls, so each ore drops once",
                List.of(
                Step.server("Double Drops' unlock, below Mother Lode's", ctx -> {
                    requireUnthrottledXp();
                    unlock[0] = Math.max(1, Anvils.unlockLevel(SubSkillType.MINING_DOUBLE_DROPS, 1));
                    final int motherLode = Anvils.unlockLevel(SubSkillType.MINING_MOTHER_LODE, 1);
                    require(unlock[0] < motherLode, "Mother Lode unlocks at " + motherLode + ", at or below Double "
                            + "Drops' " + unlock[0] + ", so a forced triple would confound the count");
                }),
                Step.each("modded ore", ctx -> List.of(ProbeContent.ORE, ProbeContent.FILED_ORE), Identifier::toString,
                        ore -> bonusDropOre(ore, unlock))));
    }

    private static Step bonusDropOre(Identifier ore, int[] level) {
        final int[] before = new int[2];
        return Step.sequence(ore.toString(), List.of(
                Step.server("the ore alone, its own drop measured, every roll ON", ctx -> {
                    final BlockState state = placeAlone(ctx, first(ctx), block(ore));
                    ctx.holdInMainHand(ctx.fastNetheritePickaxe());
                    ctx.setLevel(PrimarySkillType.MINING, level[0]);
                    final Map<Item, int[]> vanilla = ctx.sampleVanillaDrops(state, first(ctx), 8);
                    final int[] own = vanilla.get(item(ore));
                    require(vanilla.size() == 1 && own != null && own[0] == 1 && own[1] == 1, ore + " does not drop "
                            + "exactly itself once (its loot table, the fixture's): " + vanilla.keySet());
                    before[0] = ctx.countItems(item(ore), first(ctx), DROP_RADIUS);
                    before[1] = ctx.forwards(ScenarioContext.BONUS_ROUNDS);
                    Rolls.set(Rolls.Mode.ON);
                }),
                Actions.breakBlock("break it", BlockSweeps::first, FACE),
                Step.waitTicks(2),
                Step.server("one bonus round, two of the ore", ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    check(ctx.xp(PrimarySkillType.MINING) > 0.0F, ore + ": no Mining XP, so mcMMO never paid the break");
                    final int asked = ctx.forwards(ScenarioContext.BONUS_ROUNDS) - before[1];
                    check(asked == 1, ore + ": mcMMO asked for " + asked + " bonus rounds with every roll ON, not 1");
                    final int dropped = ctx.countItems(item(ore), first(ctx), DROP_RADIUS) - before[0];
                    check(dropped == 2, ore + ": " + dropped + " dropped with one bonus round, not 2");
                })));
    }

    // --- the sword ---------------------------------------------------------------------------------------------------

    /** Server thread: a natural zombie (or {@code type}) at melee reach, fire resistant, the player armed. */
    private static LivingEntity target(ScenarioContext ctx, EntityType<?> type, ItemStack weapon) {
        CombatScenarios.arena(ctx);
        final LivingEntity living = Mobs.spawn(ctx, type, EntitySpawnReason.NATURAL);
        living.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 60, 0, false, false));
        ctx.holdInMainHand(weapon);
        Rolls.set(Rolls.Mode.OFF);
        return living;
    }

    /** {@code skill} gained a figure in {@code expected}, and nothing else moved. */
    private static void scoreSwing(ScenarioContext ctx, PrimarySkillType skill, float[] expected,
            Map<PrimarySkillType, String> before, String what) {
        Rolls.set(Rolls.Mode.NATURAL);
        final float gained = ctx.xp(skill);
        final List<String> moved = ctx.movedSince(before);
        check(gained >= expected[0] - 0.001F && gained <= expected[1] + 0.001F, what + ": " + skill + " gained "
                + gained + " XP for " + ctx.recallFloat(HIT + ".before") + " -> " + ctx.recallFloat(HIT + ".after")
                + " health; legacy's formula says " + expected[0] + (expected[0] == expected[1] ? "" : " to "
                + expected[1]) + " (skills that moved: " + moved + ")");
        check(moved.size() == 1, what + ": skills other than " + skill + " moved: " + moved);
    }

    /**
     * The probe sword ({@code #minecraft:swords}, no mcMMO list names it) at a vanilla zombie: Swords gains legacy's
     * per-hit figure for the zombie, and nothing else moves (Unarmed above all: it is no bare hand).
     */
    static Scenario swordXp() {
        final LivingEntity[] zombie = new LivingEntity[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        return new Scenario("compat.sword_xp", "the unhooked control: a swing nobody hooks pays nothing", List.of(
                Step.server("a zombie, the probe sword in hand", ctx -> {
                    zombie[0] = target(ctx, Mobs.type("zombie"), sword(0));
                    CombatScenarios.requirePve(PrimarySkillType.SWORDS);
                    levelThatHolds(ctx, PrimarySkillType.SWORDS, Mobs.mostOneHitPays(PrimarySkillType.SWORDS,
                            zombie[0]));
                    before.putAll(ctx.skillSnapshot());
                }),
                Actions.attack("swing at it", HIT, ctx -> zombie[0]),
                Step.server("Swords paid, nothing else", ctx -> {
                    scoreSwing(ctx, PrimarySkillType.SWORDS, Mobs.legacyHitXp(PrimarySkillType.SWORDS, zombie[0],
                            EntitySpawnReason.NATURAL, ctx.recallFloat(HIT + ".before"),
                            ctx.recallFloat(HIT + ".after")), before, "the probe sword");
                    zombie[0].discard();
                })));
    }

    /**
     * The durability ladder (owner, session 116), restated from this Minecraft's own swords and axes: per tier, the
     * lowest durability of any of them; a modded weapon is the highest tier whose figure it reaches, floor 1.
     */
    private static int ladderTier(int durability) {
        final int[] lowest = new int[6];
        for (Item weapon : Vanilla.items()) {
            final ItemStack stack = new ItemStack(weapon);
            final String kind = stack.is(ItemTags.SWORDS) ? "_sword" : stack.is(ItemTags.AXES) ? "_axe" : null;
            if (kind == null || stack.getMaxDamage() <= 0) {
                continue;
            }
            final int tier = CombatAbilityScenarios.restatedTier(weapon, kind);
            if (lowest[tier] == 0 || stack.getMaxDamage() < lowest[tier]) {
                lowest[tier] = stack.getMaxDamage();
            }
        }
        int tier = 1;
        for (int t = 1; t < lowest.length; t++) {
            if (lowest[t] > 0 && durability >= lowest[t]) {
                tier = t;
            }
        }
        return tier;
    }

    /**
     * Serrated Strikes with the probe sword, seven zombies around the one struck: exactly the ladder tier's count of
     * them struck. Its durability (1600) puts it on the diamond rung although it is repaired with iron, so a tier read
     * from the material would strike one fewer.
     */
    static Scenario weaponTier() {
        return CombatAbilityScenarios.serratedStrikesWith("compat.weapon_tier",
                "the unhooked control: no ready, so nothing turns on", ctx -> sword(0), ctx -> {
                    final int tier = ladderTier(ProbeContent.SWORD_DURABILITY);
                    require(tier != CombatAbilityScenarios.restatedTier(Items.IRON_SWORD, "_sword"), "the ladder puts "
                            + "the probe sword on the iron rung, so a tier read from its iron repair material cannot "
                            + "show");
                    ctx.note("the ladder puts durability " + ProbeContent.SWORD_DURABILITY + " at tier " + tier);
                    return tier;
                });
    }

    // --- Repair and Salvage ------------------------------------------------------------------------------------------

    private static final String SWORD_KEY = ProbeContent.SWORD.toString();
    /** The fixture's sword recipe: two iron ingots and a stick. */
    private static final String IRON = "iron_ingot";
    private static final int RECIPE_INGOTS = 2;

    /**
     * The probe sword at half durability with one iron ingot: the automatic Repair entry is the fixture's (iron ingot,
     * quantity 2 from the recipe, durability 1600, level 0); click 1 only arms, click 2 restores the restated amount,
     * takes the ingot and pays the restated Repair XP; nothing else moves.
     */
    static Scenario repair() {
        final Repairable[] entry = new Repairable[1];
        final int damage = ProbeContent.SWORD_DURABILITY / 2;
        final int[] expectedDamage = new int[1];
        final float[] expectedXp = new float[1];
        final float[] xpBefore = new float[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        return new Scenario("compat.repair", "click 1 repairs nothing and pays nothing", List.of(
                Step.server("the repair anvil; the entry is the fixture's; the sword half worn, one ingot", ctx -> {
                    Anvils.ready(ctx, Anvils.repairAnvil());
                    final Repairable r = McMMOMod.getRepairableManager().getRepairable(SWORD_KEY);
                    check(r != null, SWORD_KEY + " is not repairable: no automatic entry from its repairable "
                            + "component");
                    check(IRON.equals(r.getRepairMaterial()) && r.getMinimumQuantity() == RECIPE_INGOTS
                                    && r.getMaximumDurability() == ProbeContent.SWORD_DURABILITY
                                    && r.getMinimumLevel() == 0,
                            SWORD_KEY + "'s repair entry is " + r.getRepairMaterial() + " x" + r.getMinimumQuantity()
                                    + ", durability " + r.getMaximumDurability() + ", level " + r.getMinimumLevel()
                                    + "; the fixture says " + IRON + " x" + RECIPE_INGOTS + ", "
                                    + ProbeContent.SWORD_DURABILITY + ", 0");
                    entry[0] = r;
                    ctx.holdInMainHand(sword(damage));
                    ctx.player().getInventory().setItem(Anvils.MATERIAL_SLOT, new ItemStack(Items.IRON_INGOT));
                    levelThatHolds(ctx, PrimarySkillType.REPAIR, Anvils.repairXp(r, damage, 0) + 1.0F);
                    final int level = ctx.skillLevel(PrimarySkillType.REPAIR);
                    expectedDamage[0] = Anvils.repairedDamage(r, damage, level);
                    expectedXp[0] = Anvils.repairXp(r, damage, expectedDamage[0]);
                    xpBefore[0] = ctx.xp(PrimarySkillType.REPAIR);
                    before.putAll(ctx.skillSnapshot());
                }),
                Anvils.clickPair("repair", ctx -> {
                    check(ctx.mmo().getRepairManager().getLastAnvilUse() != 0, "click 1 did not arm the confirmation");
                    check(ctx.mainHand().getDamageValue() == damage, "click 1 repaired it: no confirmation asked");
                    check(Anvils.countInInventory(ctx, Items.IRON_INGOT) == 1, "click 1 took the ingot");
                }, ctx -> {
                    check(ctx.mainHand().is(item(ProbeContent.SWORD)), "the hand now holds " + ctx.mainHand());
                    check(ctx.mainHand().getDamageValue() == expectedDamage[0], "repaired from " + damage + " to "
                            + ctx.mainHand().getDamageValue() + "; the restated repair says " + expectedDamage[0]);
                    check(Anvils.countInInventory(ctx, Items.IRON_INGOT) == 0, "the iron ingot was not taken");
                    final float gained = ctx.xp(PrimarySkillType.REPAIR) - xpBefore[0];
                    check(Math.abs(gained - expectedXp[0]) <= Math.max(0.01F, expectedXp[0] * 1e-5F), "Repair gained "
                            + gained + " XP, the restated figure is " + expectedXp[0]);
                    Anvils.onlyMoved(ctx, before, PrimarySkillType.REPAIR, "the modded repair");
                })));
    }

    /**
     * The undamaged probe sword on the salvage anvil, Scrap Collector at its top rank: the automatic Salvage entry is
     * the fixture's (iron ingot, at most 2: what the recipe cost), click 1 only arms, click 2 takes the sword and pops
     * exactly 2 iron ingots, never more; Salvage pays no XP, so nothing moves.
     */
    static Scenario salvage() {
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        return new Scenario("compat.salvage", "click 1 takes nothing and pops nothing", List.of(
                Step.server("the salvage anvil; the entry is the fixture's; the sword whole", ctx -> {
                    Anvils.ready(ctx, Anvils.salvageAnvil());
                    final Salvageable s = McMMOMod.getSalvageableManager().getSalvageable(SWORD_KEY);
                    check(s != null, SWORD_KEY + " is not salvageable: no automatic entry from its recipe");
                    check(IRON.equals(s.getSalvageMaterial()) && s.getMaximumQuantity() == RECIPE_INGOTS
                                    && s.getMaximumDurability() == ProbeContent.SWORD_DURABILITY,
                            SWORD_KEY + "'s salvage entry is " + s.getSalvageMaterial() + " up to x"
                                    + s.getMaximumQuantity() + ", durability " + s.getMaximumDurability()
                                    + "; the fixture's recipe says " + IRON + " x" + RECIPE_INGOTS + ", "
                                    + ProbeContent.SWORD_DURABILITY);
                    final int level = Math.max(s.getMinimumLevel(), Anvils.unlockLevel(
                            SubSkillType.SALVAGE_SCRAP_COLLECTOR, SubSkillType.SALVAGE_SCRAP_COLLECTOR.getNumRanks()));
                    Anvils.salvageLevel(ctx, level);
                    require(Anvils.salvageLimit(level) >= RECIPE_INGOTS, "Scrap Collector caps the yield below "
                            + RECIPE_INGOTS + " at its top rank");
                    ctx.holdInMainHand(sword(0));
                    before.putAll(ctx.skillSnapshot());
                }),
                Anvils.clickPair("salvage", ctx -> {
                    check(ctx.mmo().getSalvageManager().getLastAnvilUse() != 0, "click 1 did not arm the confirmation");
                    check(ctx.mainHand().is(item(ProbeContent.SWORD)), "click 1 salvaged it: no confirmation asked");
                    check(Anvils.yieldCount(ctx, Items.IRON_INGOT) == 0, "click 1 popped a yield");
                }, ctx -> {
                    check(ctx.mainHand().isEmpty(), "the sword is still in hand after click 2 (" + ctx.mainHand()
                            + ")");
                    final int popped = Anvils.yieldCount(ctx, Items.IRON_INGOT);
                    check(popped == RECIPE_INGOTS, "salvaging the whole sword popped " + popped + " iron ingots; "
                            + "its recipe cost " + RECIPE_INGOTS);
                    Anvils.onlyMoved(ctx, before, null, "the modded salvage (Salvage pays no XP)");
                })));
    }

    // --- the crop ----------------------------------------------------------------------------------------------------

    private static BlockPos cropSpot(ScenarioContext ctx) {
        return ctx.at(2, 0, 0);
    }

    /**
     * The probe crop ({@code #minecraft:crops}, its own seeds) mature on farmland, broken with a hoe at Green Thumb's
     * rank with every roll ON and its seeds in another slot: Herbalism gains {@code Mod_Defaults.Herbalism.Crop}, nothing
     * else moves, and the crop stands again at wheat's rule held below its ripe age (the Green Thumb rank, at most 6).
     */
    static Scenario crop() {
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final float[] expected = new float[1];
        final int[] age = new int[1];
        return new Scenario("compat.crop", "the unhooked control: nothing pays and nothing replants", List.of(
                Step.server("the ripe crop on farmland, a hoe, its seeds, Green Thumb, every roll ON", ctx -> {
                    requireUnthrottledXp();
                    expected[0] = scaledXp(PrimarySkillType.HERBALISM, experience().getModDefaultCropXp());
                    require(expected[0] > 0.0F, "experience.yml Mod_Defaults.Herbalism.Crop is 0");
                    final Block crop = block(ProbeContent.CROP);
                    ctx.clearAround(cropSpot(ctx), DROP_RADIUS);
                    ctx.place(cropSpot(ctx).below(), Blocks.FARMLAND.defaultBlockState());
                    final BlockState ripe = crop.defaultBlockState().setValue(BlockStateProperties.AGE_7,
                            BlockStateProperties.MAX_AGE_7);
                    ctx.place(cropSpot(ctx), ripe);
                    ctx.holdInMainHand(new ItemStack(Items.IRON_HOE));
                    ctx.player().getInventory().setItem((ctx.player().getInventory().getSelectedSlot() + 1) % 9,
                            new ItemStack(item(ProbeContent.SEEDS), 16));
                    levelThatHolds(ctx, PrimarySkillType.HERBALISM, expected[0]);
                    final int rankOne = Anvils.unlockLevel(SubSkillType.HERBALISM_GREEN_THUMB, 1);
                    if (ctx.skillLevel(PrimarySkillType.HERBALISM) < rankOne) {
                        ctx.setLevel(PrimarySkillType.HERBALISM, rankOne);
                    }
                    final int rank = Anvils.rankAt(SubSkillType.HERBALISM_GREEN_THUMB,
                            ctx.skillLevel(PrimarySkillType.HERBALISM));
                    require(rank >= 1, "Green Thumb is locked at Herbalism " + ctx.skillLevel(PrimarySkillType.HERBALISM));
                    age[0] = Math.min(rank, BlockStateProperties.MAX_AGE_7 - 1);
                    before.putAll(ctx.skillSnapshot());
                    Rolls.set(Rolls.Mode.ON);
                }),
                Actions.breakBlock("break the crop", CompatScenarios::cropSpot, FACE),
                Step.waitTicks(REPLANT_WAIT_TICKS),
                Step.server("Herbalism paid; the crop replanted", ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    final List<String> moved = ctx.movedSince(before);
                    final float gained = ctx.xp(PrimarySkillType.HERBALISM);
                    check(Math.abs(gained - expected[0]) < 0.001F, "Herbalism gained " + gained + " XP; experience.yml "
                            + "Mod_Defaults.Herbalism.Crop says " + expected[0] + " (skills that moved: " + moved + ")");
                    check(moved.size() == 1, "skills other than Herbalism moved: " + moved);
                    final BlockState now = ctx.level().getBlockState(cropSpot(ctx));
                    check(now.is(block(ProbeContent.CROP)), "nothing was replanted (the spot holds " + now + ")");
                    check(now.getValue(BlockStateProperties.AGE_7) == age[0], "the crop came back at age "
                            + now.getValue(BlockStateProperties.AGE_7) + ", Green Thumb's rule says " + age[0]);
                })));
    }

    // --- the monster -------------------------------------------------------------------------------------------------

    /**
     * The probe monster (a zombie under its own MONSTER type that no row and no file names) struck with a netherite
     * sword: Swords gains legacy's per-hit figure at {@code Mod_Defaults.Combat.Monster}'s multiplier (vanilla pays an
     * unlisted monster nothing), and nothing else moves.
     */
    static Scenario monster() {
        final LivingEntity[] mob = new LivingEntity[1];
        final double[] base = new double[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        return new Scenario("compat.monster", "the unhooked control: a swing nobody hooks pays nothing", List.of(
                Step.server("the probe monster, a netherite sword", ctx -> {
                    base[0] = experience().getModDefaultMonsterXP();
                    require(base[0] > 0.0D, "experience.yml Mod_Defaults.Combat.Monster is 0");
                    mob[0] = target(ctx, entityType(ProbeContent.MONSTER), new ItemStack(Items.NETHERITE_SWORD));
                    require(mob[0] instanceof Monster, ProbeContent.MONSTER + " is not a Monster here");
                    CombatScenarios.requirePve(PrimarySkillType.SWORDS);
                    levelThatHolds(ctx, PrimarySkillType.SWORDS, scaledXp(PrimarySkillType.SWORDS,
                            mob[0].getMaxHealth() * base[0] * 10.0D) + 1.0F);
                    before.putAll(ctx.skillSnapshot());
                }),
                Actions.attack("swing at it", HIT, ctx -> mob[0]),
                Step.server("Swords paid at the modded-monster multiplier", ctx -> {
                    scoreSwing(ctx, PrimarySkillType.SWORDS, Mobs.hitXpForBase(PrimarySkillType.SWORDS, base[0],
                            ctx.recallFloat(HIT + ".before"), ctx.recallFloat(HIT + ".after"), 1.0D, 1.0D), before,
                            "the probe monster");
                    mob[0].discard();
                })));
    }

    // --- /mcmmo inspect, looked at -----------------------------------------------------------------------------------

    private static BlockPos eyeLevel(ScenarioContext ctx) {
        return ctx.at(2, EYE_ROW, 0);
    }

    /** Client: the lines of the report whose header is {@code header}, up to the next header. */
    private static List<String> report(List<String> lines, String header) {
        final List<String> report = new ArrayList<>();
        boolean in = false;
        for (String line : lines) {
            if (line.startsWith("Inspect ")) {
                in = line.equals(header);
                continue;
            }
            if (in) {
                report.add(line);
            }
        }
        return report;
    }

    /** The row of {@code report} for {@code table} ("Mining XP"), or FAIL naming the report. */
    private static String row(List<String> report, String table, String header) {
        for (String line : report) {
            if (line.startsWith(table + ": ")) {
                return line;
            }
        }
        check(false, header + " has no '" + table + "' row: " + report);
        return "";
    }

    /**
     * A real player types {@code /mcmmo inspect} holding the probe sword and looking at the probe ore. The chat (read on
     * the client) must say: the ore's Mining XP is {@code Mod_Defaults.Mining.Ore_Needs_Iron_Tool}'s, from the ore tag
     * and its iron tier, with bonus drops on by default; the sword is a sword on the ladder's tier, repaired and
     * salvaged automatically with iron ingots x2. Then the same ore is broken: Mining must gain exactly what inspect
     * printed, which is what keeps this red under the unhooked control (a command is no forward).
     */
    static Scenario inspectLookAt() {
        final String blockHeader = "Inspect block " + ProbeContent.ORE;
        final String itemHeader = "Inspect item " + ProbeContent.SWORD;
        final int[] iron = new int[1];
        final int[] tier = new int[1];
        final int[] printed = new int[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        return new Scenario("compat.inspect.look_at", "the ore broken after the command must pay what inspect printed",
                List.of(
                Step.server("the probe ore at eye level, the probe sword in hand", ctx -> {
                    requireUnthrottledXp();
                    iron[0] = experience().getModDefaultOreXp(TagDefaults.OreTier.IRON);
                    tier[0] = ladderTier(ProbeContent.SWORD_DURABILITY);
                    Mobs.clear(ctx);
                    placeAlone(ctx, eyeLevel(ctx), block(ProbeContent.ORE));
                    ctx.holdInMainHand(sword(0));
                }),
                TamingSummonScenarios.markChat(CHAT),
                Actions.command("type /mcmmo inspect", "mcmmo inspect"),
                Step.untilClient("both reports reach the chat", ctx -> {
                    final List<String> lines = TamingSummonScenarios.chatSince(ctx, CHAT);
                    return lines.contains(itemHeader) && report(lines, blockHeader).stream()
                            .anyMatch(line -> line.startsWith("Block class: "));
                }, CHAT_TICKS, Verdict.Kind.FAIL),
                Step.client("read the rows", ctx -> {
                    final List<String> lines = TamingSummonScenarios.chatSince(ctx, CHAT);
                    final List<String> ore = report(lines, blockHeader);
                    final String xp = row(ore, "Mining XP", blockHeader);
                    check(xp.contains(" - default: ore tag + #minecraft:needs_iron_tool"), "the Mining XP row does not "
                            + "name the ore tag and its iron tier: \"" + xp + "\"");
                    final String number = xp.substring("Mining XP: ".length(), xp.indexOf(" - "));
                    check(number.matches("\\d+"), "the Mining XP row's value is not a number: \"" + xp + "\"");
                    printed[0] = Integer.parseInt(number);
                    check(printed[0] == iron[0], "inspect says the ore pays " + printed[0] + " Mining XP; experience.yml "
                            + "Mod_Defaults.Mining.Ore_Needs_Iron_Tool is " + iron[0]);
                    final String drops = row(ore, "Mining bonus drops", blockHeader);
                    check(drops.startsWith("Mining bonus drops: on - default: "), "\"" + drops + "\"");
                    final List<String> sword = report(lines, itemHeader);
                    check(row(sword, "Item class", itemHeader).startsWith("Item class: sword - default: tags "),
                            "the sword's class row: " + sword);
                    check(row(sword, "Weapon tier", itemHeader).startsWith("Weapon tier: " + tier[0] + " - default: "),
                            "the restated ladder puts it at tier " + tier[0] + ": " + sword);
                    final String repair = row(sword, "Repair", itemHeader);
                    check(repair.startsWith("Repair: " + IRON + " x" + RECIPE_INGOTS + ", ")
                            && repair.contains(" - automatic: "), "\"" + repair + "\"");
                    final String salvage = row(sword, "Salvage", itemHeader);
                    check(salvage.startsWith("Salvage: " + IRON + " up to x" + RECIPE_INGOTS + ", ")
                            && salvage.contains(" - automatic: "), "\"" + salvage + "\"");
                }),
                Step.server("a pickaxe, a level that holds what inspect printed", ctx -> {
                    ctx.holdInMainHand(ctx.fastNetheritePickaxe());
                    levelThatHolds(ctx, PrimarySkillType.MINING, scaledXp(PrimarySkillType.MINING, printed[0]));
                    before.putAll(ctx.skillSnapshot());
                }),
                Actions.breakBlock("break the inspected ore", CompatScenarios::eyeLevel, FACE),
                Step.server("the break paid what inspect printed", ctx -> {
                    final float expected = scaledXp(PrimarySkillType.MINING, printed[0]);
                    final float gained = ctx.xp(PrimarySkillType.MINING);
                    check(Math.abs(gained - expected) < 0.001F, "inspect printed " + printed[0] + " Mining XP ("
                            + expected + " after the multipliers); the break paid " + gained + " (skills that moved: "
                            + ctx.movedSince(before) + ")");
                })));
    }
}
