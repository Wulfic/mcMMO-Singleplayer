package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.levelThatHolds;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.requireUnthrottledXp;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.scaledXp;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.clientsmoke.scenario.mixin.ConfigLoaderProbeAccessor;
import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.config.YamlConfiguration;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.datatypes.treasure.Rarity;
import com.gmail.nossr50.mc.McMMOMod;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Fishing's five sub-skills (TODO.md §87.E3a): Master Angler, Treasure Hunter, Magic Hunter, Shake, Ice Fishing. Every
 * bound, chance, rate, bucket and level is restated from the loaded advanced.yml, skillranks.yml, fishing_treasures.yml
 * and experience.yml, every enchantment fact from vanilla; nothing is asked of {@code FishingManager}.
 *
 * <p>The decisions draw through {@code RollDraw} since §87.E3a commit 1, so a catch's draws are placed with
 * {@link Rolls#sequence}: the treasure roll, the bucket, then Magic Hunter's rarity and a halving walk of unknown
 * length, which all take the tail. Every round reads {@link Rolls#forcedDraws()} around the catch, so a round that
 * passed with its draws out of line is a FAIL, not a pass. Master Angler's wait is pinned at a bound
 * ({@link Fishing.WaitPin}), so the countdown a hook stores is exact.
 *
 * <p>Under the unhooked control the catch seam is cut ({@code FishingCatchProbeMixin}) and so are Shake, Ice Fishing,
 * the wait and the orb ({@code ControlFishingProbeMixin}): every scenario has a half that must FAIL there.
 */
final class FishingBonusScenarios {

    private static final double E = Rolls.BOUNDARY;
    private static final double MIN = Rolls.Mode.ON.draw();
    private static final double MAX = Rolls.Mode.OFF.draw();
    /** Legacy's walk over a rarity table, rarest first ({@code FishingManager#rollFishingTreasure}). */
    private static final List<String> WALK = List.of("MYTHIC", "LEGENDARY", "EPIC", "RARE", "UNCOMMON", "COMMON");
    private static final String ITEM_RATES = "Item_Drop_Rates";
    private static final String ENCHANT_RATES = "Enchantment_Drop_Rates";
    /** Vanilla's own wait bounds and Lure's reduction a level (E3-M2: javap 26.3 {@code FishingHook#catchingFish}). */
    private static final int VANILLA_MIN_WAIT = 100;
    private static final int VANILLA_MAX_WAIT = 600;
    private static final int LURE_TICKS_PER_LEVEL = 100;
    /** A countdown is read the tick it is drawn or the next; vanilla takes 0 - 2 off it a tick. */
    private static final int WAIT_READ_SLACK = 4;
    /** A hook that has sat in the water this long with no countdown drawn never will. */
    private static final int NO_COUNTDOWN_TICKS = 40;
    private static final double SHAKE_RANGE = 3.0D;
    private static final double ARENA_RADIUS = 24.0D;
    private static final int SHORT_TIMEOUT_TICKS = 20 * 60 * 5;
    private static final int CATCHES_TIMEOUT_TICKS = 20 * 60 * 20;
    private static final int LADDER_TIMEOUT_TICKS = 20 * 60 * 40;

    private FishingBonusScenarios() {
    }

    static List<Scenario> all() {
        return List.of(masterAngler(), treasureHunter(), treasureHunterRate(), magicHunter(), magicHunterRate(),
                shake(), shakeRate(), iceFishing());
    }

    // --- the loaded files, read here ------------------------------------------------------------------------------

    private static YamlConfiguration treasureFile() {
        return ((ConfigLoaderProbeAccessor) McMMOMod.getFishingTreasureConfig()).mcmmoScenario$config();
    }

    /** One {@code Fishing} entry of fishing_treasures.yml. */
    private record Treasure(String key, Item item, int amount, int xp) {
        String name() {
            return amount + " " + BuiltInRegistries.ITEM.getKey(item).getPath();
        }
    }

    /**
     * fishing_treasures.yml's {@code Fishing} section by rarity, in the order its keys load: the buckets a hit picks
     * from. Held to the loaded buckets' sizes, so an entry mcMMO skipped cannot shift every index silently.
     */
    private static Map<String, List<Treasure>> buckets() {
        final YamlConfiguration section = treasureFile().getConfigurationSection("Fishing");
        require(section != null, "fishing_treasures.yml has no Fishing section");
        final Map<String, List<Treasure>> buckets = new LinkedHashMap<>();
        WALK.forEach(rarity -> buckets.put(rarity, new ArrayList<>()));
        for (String key : section.getKeys(false)) {
            require(!key.contains("|"), "Fishing." + key + " is a potion; this restatement reads items only");
            final String rarity = section.getString(key + ".Rarity", "COMMON").toUpperCase(Locale.ROOT);
            require(buckets.containsKey(rarity), "Fishing." + key + " has rarity " + rarity);
            buckets.get(rarity).add(new Treasure(key, Anvils.item(key.toLowerCase(Locale.ROOT), "Fishing." + key),
                    section.getInt(key + ".Amount", 1), section.getInt(key + ".XP", 0)));
        }
        for (String rarity : WALK) {
            require(buckets.get(rarity).size() == McMMOMod.getFishingTreasureConfig().fishingRewards
                    .get(Rarity.valueOf(rarity)).size(), "the " + rarity + " bucket loaded " + McMMOMod
                    .getFishingTreasureConfig().fishingRewards.get(Rarity.valueOf(rarity)).size() + " entries, the file "
                    + "lists " + buckets.get(rarity).size());
        }
        return buckets;
    }

    /** A table's band rate at a tier, in percent; a missing key is 0 (how mcMMO reads it). */
    private static double rate(String table, int tier, String rarity) {
        return treasureFile().getDouble(table + ".Tier_" + tier + "." + rarity, 0.0D);
    }

    /** Where {@code rarity}'s slot of the walk ends at {@code tier}, in percent: every band up to it, rarest first. */
    private static double upTo(String table, int tier, String rarity) {
        double sum = 0.0D;
        for (String band : WALK) {
            sum += rate(table, tier, band);
            if (band.equals(rarity)) {
                return sum;
            }
        }
        throw new IllegalArgumentException(rarity);
    }

    private static double total(String table, int tier) {
        return upTo(table, tier, "COMMON");
    }

    /** The draw just below where a slot ends (inside it) or just above (past it), with room checked. */
    private static double below(double percent) {
        require(percent / 100.0D - E > 0.0D && percent / 100.0D + E < 1.0D, "a slot ending at " + percent
                + " % leaves no draw on both sides");
        return percent / 100.0D - E;
    }

    private static double above(double percent) {
        below(percent);
        return percent / 100.0D + E;
    }

    /** The draw that picks entry {@code index} of {@code size}: the middle of its share. */
    private static double slot(int index, int size) {
        return (index + 0.5D) / size;
    }

    private static int tier(int level) {
        return Anvils.rankAt(SubSkillType.FISHING_TREASURE_HUNTER, level);
    }

    private static int unlock(SubSkillType subSkill, int rank) {
        return Anvils.unlockLevel(subSkill, rank);
    }

    /** Magic Hunter rolls on a catch at {@code level}: both it and Treasure Hunter unlocked (E3-M4). */
    private static boolean magicHunts(int level) {
        return level >= unlock(SubSkillType.FISHING_MAGIC_HUNTER, 1)
                && level >= unlock(SubSkillType.FISHING_TREASURE_HUNTER, 1);
    }

    /** mcMMO's enchantable list (a data table, like the configs): Magic Hunter touches only these. */
    private static boolean enchantable(Item item) {
        return McMMOMod.getMaterialMapStore().isEnchantable(BuiltInRegistries.ITEM.getKey(item).getPath());
    }

    /** The draws a treasure catch takes: the roll, the bucket, and Magic Hunter's rarity if it rolls on this item. */
    private static int treasureDraws(int level, Item item) {
        return 2 + (magicHunts(level) && enchantable(item) ? 1 : 0);
    }

    // --- one catch -------------------------------------------------------------------------------------------------

    /**
     * A catch at a Fishing level (read when the round starts), with {@code rod} in hand and {@code draws} placed; the
     * wait pinned LOW wherever Master Angler applies (its lower bound is short), vanilla's own otherwise.
     */
    private static Step fish(String name, ToIntFunction<ScenarioContext> level, Function<ScenarioContext, ItemStack> rod,
            Runnable draws, BiConsumer<ScenarioContext, Fishing.Arrival> score) {
        return Fishing.bonusCatch(name, ctx -> {
            final int at = level.applyAsInt(ctx);
            ctx.setLevel(PrimarySkillType.FISHING, at);
            ctx.holdInMainHand(rod.apply(ctx));
            draws.run();
            Fishing.pinWait(at >= unlock(SubSkillType.FISHING_MASTER_ANGLER, 1) ? Fishing.WaitPin.LOW
                    : Fishing.WaitPin.NATURAL);
        }, score);
    }

    private static void checkDraws(ScenarioContext ctx, Fishing.Arrival arrival, int expected, String why) {
        final int drawn = Rolls.forcedDraws() - arrival.drawsBefore();
        check(drawn == expected, why + ": the catch drew " + drawn + " forced rolls, " + expected + " are due");
    }

    private static void onlyFishingMoved(ScenarioContext ctx, Fishing.Arrival arrival, String why) {
        final List<String> others = ctx.movedSince(arrival.before()).stream()
                .filter(line -> !line.startsWith(PrimarySkillType.FISHING + " ")).toList();
        check(others.isEmpty(), why + ": the catch moved " + others);
    }

    /** The cod alone arrived: no treasure. */
    private static void codOnly(ScenarioContext ctx, Fishing.Arrival arrival, String why) {
        check(arrival.items().size() == 1 && arrival.count(Items.COD) == 1, why + ": the cod alone should arrive, saw "
                + arrival.describe());
    }

    /** {@code treasure} arrived, in its amount, in place of the cod, and nothing else. */
    private static ItemStack treasureOnly(ScenarioContext ctx, Fishing.Arrival arrival, Treasure treasure, String why) {
        check(arrival.count(Items.COD) == 0, why + ": the cod arrived too (Extra_Fish is off), saw "
                + arrival.describe());
        check(arrival.items().size() == 1 && arrival.count(treasure.item()) == treasure.amount(), why + ": "
                + treasure.name() + " should arrive alone, saw " + arrival.describe());
        return arrival.only(treasure.item());
    }

    /** One treasure round: the level, the draws, the treasure due (null: none), the forced draws it takes, the rod. */
    private record TreasureRound(String name, int level, Runnable draws, @Nullable Treasure due, int drawCount,
            Function<ScenarioContext, ItemStack> rod) {

        /** With the default rod, Lure III. */
        TreasureRound(String name, int level, Runnable draws, @Nullable Treasure due, int drawCount) {
            this(name, level, draws, due, drawCount, Fishing::rod);
        }
    }

    private static Step treasureRound(TreasureRound round) {
        return fish(round.name(), ctx -> round.level(), round.rod(), round.draws(), (ctx, arrival) -> {
            onlyFishingMoved(ctx, arrival, round.name());
            if (round.due() == null) {
                codOnly(ctx, arrival, round.name());
            } else {
                treasureOnly(ctx, arrival, round.due(), round.name());
            }
            checkDraws(ctx, arrival, round.drawCount(), round.name());
        });
    }

    // --- Master Angler (E3-M2) -------------------------------------------------------------------------------------

    /** The wait mcMMO's bounds give, restated from advanced.yml: [lower, upper] as the hook stores it. */
    private static int[] waitBounds(int rank, boolean boat, int lureTicks) {
        if (rank <= 0) {
            return new int[] {VANILLA_MIN_WAIT - lureTicks, VANILLA_MAX_WAIT - lureTicks};
        }
        final AdvancedConfig advanced = McMMOMod.getAdvancedConfig();
        final int minFloor = Math.max(advanced.getFishingReductionMinWaitCap(), 0);
        final int maxFloor = Math.max(advanced.getFishingReductionMaxWaitCap(), minFloor + 40);
        final int min = Math.max(VANILLA_MIN_WAIT - advanced.getFishingReductionMinWaitTicks() * rank
                - (boat ? advanced.getFishingBoatReductionMinWaitTicks() : 0), minFloor);
        int max = Math.max(VANILLA_MAX_WAIT - advanced.getFishingReductionMaxWaitTicks() * rank
                - (boat ? advanced.getFishingBoatReductionMaxWaitTicks() : 0) - lureTicks, maxFloor);
        if (max < min) {
            max = min + 100;
        }
        // Lure is folded into the upper bound and its subtraction cancelled: the stored wait IS the draw.
        return new int[] {min, max};
    }

    /** One Master Angler setting: Fishing level, Lure level, in a boat, a second rod in the off hand. */
    private record WaitRound(String name, int level, int lure, boolean boat, boolean offHandRod) {
        int rank() {
            return offHandRod || level < unlock(SubSkillType.FISHING_MASTER_ANGLER, 1) ? 0
                    : Anvils.rankAt(SubSkillType.FISHING_MASTER_ANGLER, level);
        }
    }

    /**
     * Cast, pinned LOW then HIGH, and read the countdown each hook stores: Fishing 0 and a rod in each hand wait
     * vanilla's 100 / 600; rank 1 and rank 8 their bounds; rank 8 with Lure III the folded bound; rank 1 in a boat the
     * boat's bonus on top. 12 casts, no bite waited.
     */
    static Scenario masterAngler() {
        final List<WaitRound> rounds = new ArrayList<>();
        return new Scenario("fishing.master_angler", "Fishing 0, and a rod in each hand, wait vanilla's own bounds",
                SHORT_TIMEOUT_TICKS, List.of(
                Step.server("the arena: a pool; the settings the ladder implies", ctx -> {
                    Fishing.dig(ctx);
                    final SubSkillType angler = SubSkillType.FISHING_MASTER_ANGLER;
                    final int first = unlock(angler, 1);
                    final int last = unlock(angler, angler.getNumRanks());
                    require(first >= 1, "Master Angler unlocks at Fishing " + first + ", so no level is below it");
                    rounds.add(new WaitRound("Fishing " + (first - 1) + ", a plain rod", first - 1, 0, false, false));
                    rounds.add(new WaitRound("rank 1 (Fishing " + first + "), a plain rod", first, 0, false, false));
                    rounds.add(new WaitRound("rank " + angler.getNumRanks() + " (Fishing " + last + "), a plain rod",
                            last, 0, false, false));
                    rounds.add(new WaitRound("rank " + angler.getNumRanks() + ", Lure III", last, 3, false, false));
                    rounds.add(new WaitRound("rank 1, a plain rod, in a boat", first, 0, true, false));
                    rounds.add(new WaitRound("rank " + angler.getNumRanks() + ", a rod in each hand", last, 0, false,
                            true));
                }),
                Step.each("setting", ctx -> rounds, WaitRound::name, FishingBonusScenarios::waitRound),
                Step.server("fill the pool in", ctx -> {
                    Taming.home(ctx);
                    Fishing.fillIn(ctx);
                })));
    }

    private static Step waitRound(WaitRound round) {
        final UUID[] boat = new UUID[1];
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the rod, the level" + (round.boat() ? ", the boat" : ""), ctx -> {
            Taming.home(ctx);
            ctx.clearAround(ctx.origin(), ARENA_RADIUS);
            Fishing.discardHook(ctx);
            // A round that ended early never reached its "off the boat": its boat would catch the next round's cast
            // (smoke 1, fabric 26.3: "the cast landed outside the pool").
            ctx.level().getEntitiesOfClass(AbstractBoat.class, new AABB(Vec3.atCenterOf(ctx.origin()),
                    Vec3.atCenterOf(ctx.origin())).inflate(ARENA_RADIUS)).forEach(Entity::discard);
            ctx.setLevel(PrimarySkillType.FISHING, round.level());
            ctx.holdInMainHand(round.lure() > 0 ? Fishing.rod(ctx, Enchantments.LURE, round.lure()) : Fishing.plainRod());
            if (round.offHandRod()) {
                ctx.player().setItemSlot(EquipmentSlot.OFFHAND, Fishing.plainRod());
            }
            if (round.boat()) {
                final Entity made = Mobs.type("oak_boat").create(ctx.level(), EntitySpawnReason.COMMAND);
                require(made != null, "this world creates no oak boat");
                made.snapTo(ctx.origin().getX() + 3.5D, ctx.origin().getY() - 0.5D, ctx.origin().getZ() + 0.5D, -90.0F,
                        0.0F);
                require(ctx.level().addFreshEntity(made), "the world refused the boat");
                require(ctx.player().startRiding(made), "the player would not board the boat");
                boat[0] = made.getUUID();
            }
        }));
        steps.add(round.boat()
                ? Step.untilClient("the client sits in the boat", ctx -> ctx.minecraft().player != null
                        && ctx.minecraft().player.isPassenger(), 100, Verdict.Kind.INCONCLUSIVE)
                : Step.untilClient("the client is at the arena", ScenarioContext::clientAtOrigin, 100,
                        Verdict.Kind.INCONCLUSIVE));
        for (Fishing.WaitPin pin : List.of(Fishing.WaitPin.LOW, Fishing.WaitPin.HIGH)) {
            steps.add(waitCast(round, pin));
        }
        steps.add(Step.server("off the boat", ctx -> {
            Fishing.discardHook(ctx);
            Taming.home(ctx);
            if (boat[0] != null) {
                final Entity made = ctx.level().getEntity(boat[0]);
                if (made != null) {
                    made.discard();
                }
            }
        }));
        return Step.sequence(round.name(), steps);
    }

    private static Step waitCast(WaitRound round, Fishing.WaitPin pin) {
        final int[] inWater = new int[1];
        final int[] seen = new int[1];
        final String what = round.name() + ", pinned " + pin;
        return Step.sequence(what, List.of(
                Step.server("pin the wait " + pin, ctx -> {
                    Fishing.discardHook(ctx);
                    Fishing.pinWait(pin);
                    inWater[0] = 0;
                }),
                Fishing.castOnly(what, Fishing.CAST_PITCH, ctx -> {
                    final FishingHook hook = ctx.player().fishing;
                    require(!hook.onGround(), what + ": the cast landed outside the pool");
                    final int countdown = Fishing.timeUntilLured(hook);
                    if (countdown > 0) {
                        seen[0] = countdown;
                        return true;
                    }
                    check(++inWater[0] < NO_COUNTDOWN_TICKS, what + ": the hook sat in the water " + inWater[0]
                            + " ticks and no wait was ever drawn above 0 (" + Fishing.lastBounds() + ")");
                    return false;
                }),
                Step.server("read the wait", ctx -> {
                    Fishing.pinWait(Fishing.WaitPin.NATURAL);
                    Fishing.discardHook(ctx);
                    final int[] bounds = waitBounds(round.rank(), round.boat(), round.lure() * LURE_TICKS_PER_LEVEL);
                    final int due = pin == Fishing.WaitPin.LOW ? bounds[0] : bounds[1];
                    check(seen[0] <= due && seen[0] >= due - WAIT_READ_SLACK, what + ": the hook waits " + seen[0]
                            + " ticks, Master Angler rank " + round.rank() + " makes it " + due + " (mcMMO drew from "
                            + Fishing.lastBounds() + ")");
                    ctx.note(what + ": " + seen[0] + " ticks, " + due + " due");
                })));
    }

    // --- Treasure Hunter (E3-M3) -----------------------------------------------------------------------------------

    /**
     * Rolls OFF: the cod. A level that holds the gain, a draw just inside the tier's total and the first bucket entry:
     * the first COMMON treasure replaces the cod, and Fishing pays the cod's row plus the treasure's XP. Luck of the Sea
     * III scales a draw that misses on a plain rod into a hit. Tier 8's LEGENDARY slot and the book's entry: a book
     * storing the registry's first enchantment at 1 (bucket draw MIN) or its last at its maximum (1.0). The orb: kept at
     * vanilla's amount at Fishing 0, multiplied by the tier's VanillaXPMultiplier above it.
     */
    static Scenario treasureHunter() {
        final List<Step> rounds = new ArrayList<>();
        return new Scenario("fishing.treasure_hunter", "every roll OFF catches the cod, and no treasure",
                CATCHES_TIMEOUT_TICKS, List.of(
                Step.server("the arena: a pool; the book has no filter", ctx -> {
                    requireUnthrottledXp();
                    Fishing.dig(ctx);
                    final YamlConfiguration book = treasureFile().getConfigurationSection("Fishing.ENCHANTED_BOOK");
                    require(book != null && !book.contains("Enchantments_Whitelist")
                            && !book.contains("Enchantments_Blacklist"), "the shipped book filters its enchantments");
                }),
                Step.each("catch", ctx -> treasureHunterRounds(ctx, rounds), FishingBonusScenarios::stepName,
                        step -> step),
                Step.server("fill the pool in", Fishing::fillIn)));
    }

    private static String stepName(Step step) {
        return step.what();
    }

    private static List<Step> treasureHunterRounds(ScenarioContext ctx, List<Step> rounds) {
        rounds.clear();
        final Map<String, List<Treasure>> buckets = buckets();
        final Treasure first = buckets.get("COMMON").get(0);
        final float codXp = scaledXp(PrimarySkillType.FISHING, Fishing.row(Items.COD));

        rounds.add(Fishing.bonusCatch("every roll OFF", c -> {
            levelThatHolds(c, PrimarySkillType.FISHING, codXp + 1.0F);
            c.holdInMainHand(Fishing.rod(c));
            Rolls.set(Rolls.Mode.OFF);
            Fishing.pinWait(Fishing.WaitPin.LOW);
        }, (c, arrival) -> {
            codOnly(c, arrival, "every roll OFF");
            onlyFishingMoved(c, arrival, "every roll OFF");
            final float gained = c.xp(PrimarySkillType.FISHING) - arrival.fishingXpBefore();
            check(Math.abs(gained - codXp) < 0.001F, "every roll OFF: Fishing gained " + gained + ", the cod pays "
                    + codXp);
            checkDraws(c, arrival, 1, "every roll OFF");
        }));

        final float treasureGain = codXp + scaledXp(PrimarySkillType.FISHING, first.xp());
        final int[] level = new int[1];
        rounds.add(Fishing.bonusCatch("a treasure replaces the cod", c -> {
            levelThatHolds(c, PrimarySkillType.FISHING, treasureGain + 1.0F);
            level[0] = c.skillLevel(PrimarySkillType.FISHING);
            require(tier(level[0]) >= 1, "Fishing " + level[0] + " has no Treasure Hunter tier");
            c.holdInMainHand(Fishing.rod(c));
            Rolls.sequence(MAX, below(total(ITEM_RATES, tier(level[0]))), MIN);
            Fishing.pinWait(Fishing.WaitPin.LOW);
        }, (c, arrival) -> {
            final String why = "tier " + tier(level[0]) + " (Fishing " + level[0] + "), a draw inside its total";
            treasureOnly(c, arrival, first, why);
            onlyFishingMoved(c, arrival, why);
            final float gained = c.xp(PrimarySkillType.FISHING) - arrival.fishingXpBefore();
            check(Math.abs(gained - treasureGain) < 0.001F, why + ": Fishing gained " + gained + ", the cod's row and "
                    + first.name() + "'s XP pay " + treasureGain);
            checkDraws(c, arrival, treasureDraws(level[0], first.item()), why);
        }));

        final int luckLevel = unlock(SubSkillType.FISHING_TREASURE_HUNTER, 1);
        final double luckTotal = total(ITEM_RATES, tier(luckLevel));
        final double scale = 1.0D - 3 * McMMOMod.getGeneralConfig().getFishingLureModifier() / 100.0D;
        require(scale > 0.0D, "Luck of the Sea III scales every roll to nothing");
        final double luckDraw = luckTotal / (100.0D * scale) - E;
        require(luckDraw < 1.0D && luckDraw * 100.0D > luckTotal, "no draw misses on a plain rod and hits with Luck of "
                + "the Sea III at tier " + tier(luckLevel));
        rounds.add(treasureRound(new TreasureRound("Luck of the Sea III, a draw past the plain total", luckLevel,
                () -> Rolls.sequence(MAX, luckDraw, MIN), first, treasureDraws(luckLevel, first.item()),
                c -> Fishing.rod(c, Enchantments.LUCK_OF_THE_SEA, 3))));
        rounds.add(treasureRound(new TreasureRound("no luck, the same draw", luckLevel, () -> Rolls.force(luckDraw),
                null, 1)));

        final int top = unlock(SubSkillType.FISHING_TREASURE_HUNTER, SubSkillType.FISHING_TREASURE_HUNTER.getNumRanks());
        final List<Treasure> legendary = buckets.get("LEGENDARY");
        final int bookAt = indexOf(legendary, Items.ENCHANTED_BOOK);
        final double legendaryDraw = below(upTo(ITEM_RATES, tier(top), "LEGENDARY"));
        require(legendaryDraw * 100.0D > upTo(ITEM_RATES, tier(top), "MYTHIC"), "tier " + tier(top)
                + "'s LEGENDARY slot is empty");
        for (boolean last : List.of(false, true)) {
            final String why = "tier " + tier(top) + "'s book, the pool's " + (last ? "last" : "first") + " entry";
            rounds.add(fish(why, c -> top, Fishing::rod,
                    () -> Rolls.sequence(MIN, legendaryDraw, slot(bookAt, legendary.size()), last ? MAX : MIN),
                    (c, arrival) -> {
                        final ItemStack book = treasureOnly(c, arrival, legendary.get(bookAt), why);
                        final List<Holder.Reference<Enchantment>> pool = c.level().registryAccess()
                                .lookupOrThrow(Registries.ENCHANTMENT).listElements().toList();
                        require(!pool.isEmpty(), "this world has no enchantment");
                        final Holder<Enchantment> due = last ? pool.get(pool.size() - 1) : pool.get(0);
                        final int dueLevel = last ? due.value().getMaxLevel() : 1;
                        final Map<String, Integer> stored = enchantsOf(book);
                        check(stored.equals(Map.of(due.getRegisteredName(), dueLevel)), why + ": the book stores "
                                + stored + ", must store " + due.getRegisteredName() + " " + dueLevel);
                        checkDraws(c, arrival, 3, why);
                    }));
        }

        final int boostRank = firstBoostRank();
        for (int rank : List.of(0, boostRank)) {
            final int at = rank == 0 ? 0 : unlock(SubSkillType.FISHING_TREASURE_HUNTER, rank);
            final String why = rank == 0 ? "Fishing 0, the orb" : "tier " + rank + " (Fishing " + at + "), the orb";
            rounds.add(fish(why, c -> at, Fishing::rod, () -> Rolls.set(Rolls.Mode.OFF), (c, arrival) -> {
                codOnly(c, arrival, why);
                final int[] boost = arrival.boost();
                check(boost != null, why + ": no orb went through mcMMO's boost");
                final int multiplier = rank == 0 ? 0 : McMMOMod.getAdvancedConfig().getFishingVanillaXPModifier(rank);
                final int due = boost[0] * multiplier > 1 ? boost[0] * multiplier : boost[0];
                check(boost[1] == due, why + ": vanilla's orb of " + boost[0] + " left as " + boost[1] + ", "
                        + (rank == 0 ? "kept at vanilla's" : "x" + multiplier + " is " + due));
                final int gained = c.player().totalExperience - arrival.experienceBefore();
                check(gained == boost[1], why + ": the player gained " + gained + " experience from an orb of "
                        + boost[1]);
            }));
        }
        return rounds;
    }

    /** The first Treasure Hunter rank whose VanillaXPMultiplier is above 1 (where the boost shows). */
    private static int firstBoostRank() {
        for (int rank = 1; rank <= SubSkillType.FISHING_TREASURE_HUNTER.getNumRanks(); rank++) {
            if (McMMOMod.getAdvancedConfig().getFishingVanillaXPModifier(rank) > 1) {
                return rank;
            }
        }
        throw new Verdict.Inconclusive("no VanillaXPMultiplier rank is above 1");
    }

    private static int indexOf(List<Treasure> bucket, Item item) {
        for (int i = 0; i < bucket.size(); i++) {
            if (bucket.get(i).item() == item) {
                return i;
            }
        }
        throw new Verdict.Inconclusive("no bucket entry is " + BuiltInRegistries.ITEM.getKey(item).getPath());
    }

    /**
     * Every tier at its unlock: a draw just inside its total takes COMMON's first entry, one just past it takes no
     * treasure; the top tier: just inside each band's slot takes that band's first entry, and COMMON with the bucket
     * draw at 1.0 its last. 23 catches.
     */
    static Scenario treasureHunterRate() {
        final List<TreasureRound> rounds = new ArrayList<>();
        return new Scenario("fishing.treasure_hunter.rate", "a draw just past a tier's total catches no treasure",
                LADDER_TIMEOUT_TICKS, List.of(
                Step.server("the arena: a pool; the boundaries the tables imply", ctx -> {
                    requireUnthrottledXp();
                    Fishing.dig(ctx);
                    final Map<String, List<Treasure>> buckets = buckets();
                    final SubSkillType hunter = SubSkillType.FISHING_TREASURE_HUNTER;
                    for (int rank = 1; rank <= hunter.getNumRanks(); rank++) {
                        final int level = unlock(hunter, rank);
                        final double total = total(ITEM_RATES, tier(level));
                        final Treasure first = buckets.get("COMMON").get(0);
                        rounds.add(new TreasureRound("tier " + tier(level) + ", just inside " + total + " %", level,
                                sequence(MAX, below(total), MIN), first, treasureDraws(level, first.item())));
                        rounds.add(new TreasureRound("tier " + tier(level) + ", just past " + total + " %", level,
                                force(above(total)), null, 1));
                    }
                    final int top = unlock(hunter, hunter.getNumRanks());
                    for (String band : WALK.subList(0, WALK.size() - 1)) {
                        final double end = upTo(ITEM_RATES, tier(top), band);
                        final Treasure entry = buckets.get(band).get(0);
                        rounds.add(new TreasureRound("tier " + tier(top) + ", just inside " + band + " (" + end + " %)",
                                top, sequence(MAX, below(end), MIN), entry, treasureDraws(top, entry.item())));
                    }
                    final List<Treasure> common = buckets.get("COMMON");
                    final Treasure lastCommon = common.get(common.size() - 1);
                    rounds.add(new TreasureRound("tier " + tier(top) + ", COMMON's last entry", top,
                            sequence(MAX, below(total(ITEM_RATES, tier(top))), MAX), lastCommon,
                            treasureDraws(top, lastCommon.item())));
                }),
                Step.each("catch", ctx -> rounds, TreasureRound::name, FishingBonusScenarios::treasureRound),
                Step.server("fill the pool in", Fishing::fillIn)));
    }

    private static Runnable sequence(double tail, double... draws) {
        return () -> Rolls.sequence(tail, draws);
    }

    private static Runnable force(double draw) {
        return () -> Rolls.force(draw);
    }

    // --- Magic Hunter (E3-M4) --------------------------------------------------------------------------------------

    /** Id to level, as vanilla reads the stack (a book's stored enchantments included). */
    private static Map<String, Integer> enchantsOf(ItemStack stack) {
        final ItemEnchantments enchants = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        final Map<String, Integer> levels = new LinkedHashMap<>();
        for (Holder<Enchantment> enchantment : enchants.keySet()) {
            levels.put(enchantment.getRegisteredName(), enchants.getLevel(enchantment));
        }
        return levels;
    }

    /**
     * The band's {@code Enchantments_Rarity} entries vanilla allows on {@code stack}, by id, with their configured
     * level and their holder (for the compatibility checks).
     */
    private record Candidate(Holder<Enchantment> holder, int level) {
    }

    private static Map<String, Candidate> candidates(ScenarioContext ctx, String band, ItemStack stack) {
        final YamlConfiguration section = treasureFile().getConfigurationSection("Enchantments_Rarity." + band);
        require(section != null, "fishing_treasures.yml has no Enchantments_Rarity." + band);
        final Registry<Enchantment> registry = ctx.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        final Map<String, Candidate> candidates = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) {
            final Holder<Enchantment> holder = registry.get(Identifier.withDefaultNamespace(key.toLowerCase(Locale.ROOT)))
                    .orElse(null);
            require(holder != null, "Enchantments_Rarity." + band + "." + key + " is no enchantment in this world");
            if (holder.value().canEnchant(stack)) {
                candidates.put(holder.getRegisteredName(), new Candidate(holder, section.getInt(key)));
            }
        }
        return candidates;
    }

    /**
     * What Magic Hunter put on {@code stack}, held to {@code band}'s candidates: each at its configured level, all
     * pairwise compatible; {@code walkOn} (every walk draw accepts): a MAXIMAL such set, every candidate left off
     * conflicting with one on; otherwise exactly one. A band with no candidate for the item enchants nothing.
     */
    private static void checkMagicHunt(ScenarioContext ctx, ItemStack stack, String band, boolean walkOn, String why) {
        final Map<String, Candidate> candidates = candidates(ctx, band, stack);
        final Map<String, Integer> on = enchantsOf(stack);
        if (candidates.isEmpty()) {
            check(on.isEmpty(), why + ": nothing in " + band + " fits " + stack.getItem() + ", yet it carries " + on);
            return;
        }
        for (Map.Entry<String, Integer> entry : on.entrySet()) {
            final Candidate candidate = candidates.get(entry.getKey());
            check(candidate != null && candidate.level() == entry.getValue(), why + ": " + entry.getKey() + " "
                    + entry.getValue() + " is not one of " + band + "'s entries for it " + levels(candidates));
        }
        for (String a : on.keySet()) {
            for (String b : on.keySet()) {
                check(a.equals(b) || Enchantment.areCompatible(candidates.get(a).holder(), candidates.get(b).holder()),
                        why + ": " + a + " and " + b + " cannot go on together");
            }
        }
        if (!walkOn) {
            check(on.size() == 1, why + ": every walk draw refused, so the certain first is all; it carries " + on);
            return;
        }
        for (Map.Entry<String, Candidate> entry : candidates.entrySet()) {
            if (on.containsKey(entry.getKey())) {
                continue;
            }
            check(on.keySet().stream().anyMatch(held -> !Enchantment.areCompatible(candidates.get(held).holder(),
                    entry.getValue().holder())), why + ": every walk draw accepted, yet " + entry.getKey()
                    + " fits beside " + on);
        }
    }

    private static Map<String, Integer> levels(Map<String, Candidate> candidates) {
        final Map<String, Integer> levels = new LinkedHashMap<>();
        candidates.forEach((id, candidate) -> levels.put(id, candidate.level()));
        return levels;
    }

    /**
     * Fishing one below Magic Hunter: the first COMMON treasure arrives bare. At its unlock, the enchant draw just
     * inside COMMON's slot: a maximal compatible COMMON set with every walk draw ON, exactly one with every walk draw
     * OFF; just past the enchant total: bare; an entry mcMMO does not enchant (lapis): bare, and no enchant draw.
     */
    static Scenario magicHunter() {
        final List<Step> rounds = new ArrayList<>();
        return new Scenario("fishing.magic_hunter", "one level below Magic Hunter, and a draw past the enchant total, "
                + "catch the treasure bare", CATCHES_TIMEOUT_TICKS, List.of(
                Step.server("the arena: a pool", ctx -> {
                    requireUnthrottledXp();
                    Fishing.dig(ctx);
                }),
                Step.each("catch", ctx -> magicHunterRounds(rounds), FishingBonusScenarios::stepName, step -> step),
                Step.server("fill the pool in", Fishing::fillIn)));
    }

    private static List<Step> magicHunterRounds(List<Step> rounds) {
        rounds.clear();
        final Map<String, List<Treasure>> buckets = buckets();
        final List<Treasure> common = buckets.get("COMMON");
        final Treasure first = common.get(0);
        final int unlock = unlock(SubSkillType.FISHING_MAGIC_HUNTER, 1);
        require(unlock - 1 >= unlock(SubSkillType.FISHING_TREASURE_HUNTER, 1), "Magic Hunter unlocks with Treasure "
                + "Hunter, so no level has a treasure but no Magic Hunter");
        require(enchantable(first.item()), first.name() + " is not on mcMMO's enchantable list");
        final double below = below(total(ITEM_RATES, tier(unlock - 1)));
        final double at = below(total(ITEM_RATES, tier(unlock)));
        final double inCommon = below(total(ENCHANT_RATES, tier(unlock)));
        final double pastEnchants = above(total(ENCHANT_RATES, tier(unlock)));

        rounds.add(magicRound("Fishing " + (unlock - 1) + ", one below Magic Hunter", unlock - 1,
                sequence(MIN, below, MIN, inCommon), first, null, false, 2));
        rounds.add(magicRound("rank 1, every walk draw ON", unlock, sequence(MIN, at, MIN, inCommon), first, "COMMON",
                true, -1));
        rounds.add(magicRound("rank 1, every walk draw OFF", unlock, sequence(MAX, at, MIN, inCommon), first, "COMMON",
                false, -1));
        rounds.add(magicRound("rank 1, a draw past the enchant total", unlock, sequence(MIN, at, MIN, pastEnchants),
                first, null, false, 3));
        final int lapisAt = indexOf(common, Items.LAPIS_LAZULI);
        final Treasure lapis = common.get(lapisAt);
        require(!enchantable(lapis.item()), lapis.name() + " is on mcMMO's enchantable list");
        rounds.add(magicRound("rank 1, " + lapis.name(), unlock, sequence(MIN, at, slot(lapisAt, common.size())), lapis,
                null, false, 2));
        return rounds;
    }

    /**
     * A Magic Hunter catch: {@code treasure} arrives, enchanted from {@code band} ({@link #checkMagicHunt}) or bare
     * ({@code band} null); {@code draws} forced rolls, or any number (-1) where the walk's length is the shuffle's.
     */
    private static Step magicRound(String name, int level, Runnable draws, Treasure treasure, @Nullable String band,
            boolean walkOn, int drawCount) {
        return fish(name, ctx -> level, Fishing::rod, draws, (ctx, arrival) -> {
            final ItemStack caught = treasureOnly(ctx, arrival, treasure, name);
            if (band == null) {
                check(enchantsOf(caught).isEmpty(), name + ": " + treasure.name() + " should arrive bare, carries "
                        + enchantsOf(caught));
            } else {
                checkMagicHunt(ctx, caught, band, walkOn, name);
            }
            if (drawCount >= 0) {
                checkDraws(ctx, arrival, drawCount, name);
            }
        });
    }

    /**
     * Every tier from Magic Hunter's unlock: the enchant draw just inside the total, every walk draw OFF: exactly one
     * COMMON-band enchantment; just past it: bare. The top tier: just inside each band's slot: one of that band's (or
     * bare, where the band has none for the item). 21 catches.
     */
    static Scenario magicHunterRate() {
        final List<Step> rounds = new ArrayList<>();
        return new Scenario("fishing.magic_hunter.rate", "an enchant draw just past a tier's total catches the "
                + "treasure bare", LADDER_TIMEOUT_TICKS, List.of(
                Step.server("the arena: a pool", ctx -> {
                    requireUnthrottledXp();
                    Fishing.dig(ctx);
                }),
                Step.each("catch", ctx -> magicHunterRateRounds(rounds), FishingBonusScenarios::stepName, step -> step),
                Step.server("fill the pool in", Fishing::fillIn)));
    }

    private static List<Step> magicHunterRateRounds(List<Step> rounds) {
        rounds.clear();
        final Treasure first = buckets().get("COMMON").get(0);
        final SubSkillType hunter = SubSkillType.FISHING_TREASURE_HUNTER;
        final int unlock = unlock(SubSkillType.FISHING_MAGIC_HUNTER, 1);
        final List<Integer> levels = new ArrayList<>();
        levels.add(unlock);
        for (int rank = 1; rank <= hunter.getNumRanks(); rank++) {
            final int level = unlock(hunter, rank);
            if (level > unlock && tier(level) > tier(unlock)) {
                levels.add(level);
            }
        }
        for (int level : levels) {
            final int tier = tier(level);
            final double item = below(total(ITEM_RATES, tier));
            final double enchants = total(ENCHANT_RATES, tier);
            rounds.add(magicRound("tier " + tier + ", an enchant draw just inside " + enchants + " %", level,
                    sequence(MAX, item, MIN, below(enchants)), first, "COMMON", false, -1));
            rounds.add(magicRound("tier " + tier + ", an enchant draw just past " + enchants + " %", level,
                    sequence(MAX, item, MIN, above(enchants)), first, null, false, 3));
        }
        final int top = unlock(hunter, hunter.getNumRanks());
        for (String band : WALK.subList(0, WALK.size() - 1)) {
            final double end = upTo(ENCHANT_RATES, tier(top), band);
            rounds.add(magicRound("tier " + tier(top) + ", an enchant draw just inside " + band + " (" + end + " %)",
                    top, sequence(MAX, below(total(ITEM_RATES, tier(top))), MIN, below(end)), first, band, false, -1));
        }
        return rounds;
    }

    // --- Shake (E3-M5) ---------------------------------------------------------------------------------------------

    /** One {@code Shake.<creature>} entry and the chance it adds to the walk. */
    private record ShakeDrop(Item item, int amount, double chance) {
    }

    private static List<ShakeDrop> shakeDrops(String creature) {
        final YamlConfiguration section = treasureFile().getConfigurationSection("Shake." + creature);
        require(section != null, "fishing_treasures.yml has no Shake." + creature);
        final List<ShakeDrop> drops = new ArrayList<>();
        for (String key : section.getKeys(false)) {
            require(!key.contains("|"), "Shake." + creature + "." + key + " is a potion; pick another creature");
            drops.add(new ShakeDrop(Anvils.item(key.toLowerCase(Locale.ROOT), "Shake." + creature + "." + key),
                    section.getInt(key + ".Amount", 1), section.getDouble(key + ".Drop_Chance", 0.0D)));
        }
        return drops;
    }

    /** Legacy's pick: the first entry whose running chance passes the integer roll (E3-M5), or none. */
    private static @Nullable ShakeDrop shakePick(List<ShakeDrop> drops, int roll) {
        double cumulative = 0.0D;
        for (ShakeDrop drop : drops) {
            cumulative += drop.chance();
            if (roll < cumulative) {
                return drop;
            }
        }
        return null;
    }

    private static double shakeChance(int rank) {
        return McMMOMod.getAdvancedConfig().getShakeChance(rank) / 100.0D;
    }

    /** One reel of a hooked creature: its kind, sheared, Fishing level, draws, the drop due (null: nothing at all). */
    private record ShakeRound(String name, String creature, boolean sheared, int level, Runnable draws,
            @Nullable ShakeDrop due, int drawCount) {
    }

    private static Step shakeRound(ShakeRound round) {
        final UUID[] id = new UUID[1];
        final float[] health = new float[1];
        final float[] xp = new float[1];
        final int[] draws = new int[1];
        final List<String> moved = new ArrayList<>();
        final Map<PrimarySkillType, String> before = new java.util.EnumMap<>(PrimarySkillType.class);
        final Function<ScenarioContext, LivingEntity> creature = ctx -> {
            final Entity entity = ctx.level().getEntity(id[0]);
            require(entity instanceof LivingEntity, "the " + round.creature() + " is gone");
            return (LivingEntity) entity;
        };
        final float shakeXp = scaledXp(PrimarySkillType.FISHING, McMMOMod.getExperienceConfig().getFishingShakeXP());
        return Step.sequence(round.name(), List.of(
                Step.server("a " + round.creature() + " " + SHAKE_RANGE + " blocks out, the rod, the level", ctx -> {
                    Taming.home(ctx);
                    Mobs.clear(ctx);
                    ctx.clearAround(ctx.origin(), ARENA_RADIUS);
                    Fishing.discardHook(ctx);
                    final LivingEntity made = Mobs.spawnAt(ctx, Mobs.type(round.creature()), EntitySpawnReason.COMMAND,
                            SHAKE_RANGE);
                    if (made instanceof Sheep sheep) {
                        sheep.setSheared(round.sheared());
                    }
                    id[0] = made.getUUID();
                    health[0] = made.getHealth();
                    ctx.setLevel(PrimarySkillType.FISHING, round.level());
                    require(ctx.profile().getXpToLevel(PrimarySkillType.FISHING) > shakeXp, "the Shake XP completes "
                            + "Fishing " + round.level());
                    ctx.holdInMainHand(Fishing.plainRod());
                    xp[0] = ctx.xp(PrimarySkillType.FISHING);
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                    round.draws().run();
                    draws[0] = Rolls.forcedDraws();
                }),
                Step.untilClient("the client is at the arena", ScenarioContext::clientAtOrigin, 100,
                        Verdict.Kind.INCONCLUSIVE),
                Fishing.hookCreature(round.name(), creature),
                Step.server("score the shake", ctx -> {
                    final int drawn = Rolls.forcedDraws() - draws[0];
                    Rolls.set(Rolls.Mode.NATURAL);
                    final LivingEntity target = creature.apply(ctx);
                    final List<ItemStack> loose = looseItems(ctx);
                    moved.clear();
                    moved.addAll(ctx.movedSince(before).stream()
                            .filter(line -> !line.startsWith(PrimarySkillType.FISHING + " ")).toList());
                    check(moved.isEmpty(), round.name() + ": the reel moved " + moved);
                    final float gained = ctx.xp(PrimarySkillType.FISHING) - xp[0];
                    final String seen = loose.stream().map(s -> s.getCount() + " "
                            + BuiltInRegistries.ITEM.getKey(s.getItem()).getPath()).toList().toString();
                    if (round.due() == null) {
                        check(loose.isEmpty(), round.name() + ": nothing should shake loose, saw " + seen);
                        check(Math.abs(target.getHealth() - health[0]) < 0.001F, round.name() + ": the "
                                + round.creature() + " went from " + health[0] + " to " + target.getHealth()
                                + " health, nothing shook loose");
                        check(gained == 0.0F, round.name() + ": Fishing gained " + gained + " for no shake");
                    } else {
                        check(loose.size() == 1 && loose.get(0).is(round.due().item())
                                && loose.get(0).getCount() == round.due().amount(), round.name() + ": "
                                + round.due().amount() + " " + BuiltInRegistries.ITEM.getKey(round.due().item())
                                .getPath() + " should shake loose, saw " + seen);
                        final double damage = Math.min(Math.max(target.getMaxHealth() / 4.0D, 1.0D), 10.0D);
                        check(Math.abs(target.getHealth() - (health[0] - damage)) < 0.001D, round.name() + ": the "
                                + round.creature() + " went from " + health[0] + " to " + target.getHealth()
                                + " health, a shake takes " + damage);
                        check(Math.abs(gained - shakeXp) < 0.001F, round.name() + ": Fishing gained " + gained
                                + ", a shake pays " + shakeXp);
                    }
                    if (target instanceof Sheep sheep) {
                        check(sheep.isSheared() == (round.sheared() || round.due() != null), round.name()
                                + ": the sheep is " + (sheep.isSheared() ? "" : "not ") + "sheared");
                    }
                    check(drawn == round.drawCount(), round.name() + ": the reel drew " + drawn + " forced rolls, "
                            + round.drawCount() + " are due");
                    target.discard();
                })));
    }

    /** Every dropped item near the arena and every stack in the inventory but the rods. */
    private static List<ItemStack> looseItems(ScenarioContext ctx) {
        final List<ItemStack> loose = new ArrayList<>();
        final AABB box = new AABB(Vec3.atCenterOf(ctx.origin()), Vec3.atCenterOf(ctx.origin())).inflate(ARENA_RADIUS);
        ctx.level().getEntitiesOfClass(ItemEntity.class, box).forEach(item -> loose.add(item.getItem().copy()));
        final Inventory inventory = ctx.player().getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            final ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty() && !stack.is(Items.FISHING_ROD)) {
                loose.add(stack.copy());
            }
        }
        return loose;
    }

    /**
     * A no-AI cow: one level below Shake, rolls ON: nothing. At rank 1, both draws MIN: the cow's first entry (a roll
     * of 0); the success MIN and the pick 1.0: its last (a roll of 99); OFF: nothing. A sheared sheep under MIN, MIN:
     * nothing at all; an unsheared one: its wool, and it is sheared.
     */
    static Scenario shake() {
        final List<ShakeRound> rounds = new ArrayList<>();
        return new Scenario("fishing.shake", "one level below Shake, every roll OFF, and a sheared sheep shake nothing "
                + "loose", SHORT_TIMEOUT_TICKS, List.of(
                Step.server("the reels the tables imply", ctx -> {
                    requireUnthrottledXp();
                    final int unlock = unlock(SubSkillType.FISHING_SHAKE, 1);
                    final List<ShakeDrop> cow = shakeDrops("COW");
                    final ShakeDrop low = shakePick(cow, 0);
                    final ShakeDrop high = shakePick(cow, 99);
                    require(low != null && high != null && low.item() != high.item(), "Shake.COW's first and last "
                            + "picks are not two different drops");
                    final ShakeDrop wool = shakePick(shakeDrops("SHEEP"), 0);
                    require(wool != null && BuiltInRegistries.ITEM.getKey(wool.item()).getPath().endsWith("wool"),
                            "Shake.SHEEP's first pick is not wool");
                    rounds.add(new ShakeRound("Fishing " + (unlock - 1) + ", rolls ON", "cow", false, unlock - 1,
                            () -> Rolls.set(Rolls.Mode.ON), null, 0));
                    rounds.add(new ShakeRound("rank 1, the success and the pick MIN", "cow", false, unlock,
                            sequence(MAX, MIN, MIN), low, 2));
                    rounds.add(new ShakeRound("rank 1, the success MIN, the pick 1.0", "cow", false, unlock,
                            sequence(MAX, MIN, MAX), high, 2));
                    rounds.add(new ShakeRound("rank 1, rolls OFF", "cow", false, unlock, () -> Rolls.set(Rolls.Mode.OFF),
                            null, 1));
                    rounds.add(new ShakeRound("rank 1, a sheared sheep", "sheep", true, unlock, sequence(MAX, MIN, MIN),
                            null, 2));
                    rounds.add(new ShakeRound("rank 1, an unsheared sheep", "sheep", false, unlock,
                            sequence(MAX, MIN, MIN), wool, 2));
                }),
                Step.each("reel", ctx -> rounds, ShakeRound::name, FishingBonusScenarios::shakeRound),
                Step.server("clear the arena", Mobs::clear)));
    }

    /** Every rank at its unlock: a draw just below the chance shakes the cow's first entry loose, just above nothing. */
    static Scenario shakeRate() {
        final List<ShakeRound> rounds = new ArrayList<>();
        return new Scenario("fishing.shake.rate", "a draw just above the configured chance shakes nothing loose",
                SHORT_TIMEOUT_TICKS * 2, List.of(
                Step.server("the boundaries advanced.yml implies", ctx -> {
                    requireUnthrottledXp();
                    final ShakeDrop low = shakePick(shakeDrops("COW"), 0);
                    require(low != null, "Shake.COW drops nothing on a roll of 0");
                    final SubSkillType shake = SubSkillType.FISHING_SHAKE;
                    for (int rank = 1; rank <= shake.getNumRanks(); rank++) {
                        final int level = unlock(shake, rank);
                        final double chance = shakeChance(rank);
                        require(chance - E > 0.0D && chance + E < 1.0D, "Shake's rank " + rank + " chance " + chance
                                + " has no room for a draw on both sides");
                        rounds.add(new ShakeRound("rank " + rank + ", just below " + chance, "cow", false, level,
                                sequence(MAX, chance - E, MIN), low, 2));
                        rounds.add(new ShakeRound("rank " + rank + ", just above " + chance, "cow", false, level,
                                force(chance + E), null, 1));
                    }
                }),
                Step.each("reel", ctx -> rounds, ShakeRound::name, FishingBonusScenarios::shakeRound),
                Step.server("clear the arena", Mobs::clear)));
    }

    // --- Ice Fishing (E3-M6) ---------------------------------------------------------------------------------------

    private record IceRound(String name, int level, boolean overWater, boolean melts) {
    }

    /**
     * The pool iced over: a cast lands on the ice and is reeled in with the crosshair on it. One level below Ice
     * Fishing: no ice melts. At its unlock: the crosshair block and its eight neighbours are water sources, every
     * other ice block stands. Over stone (no water within four blocks below): no ice melts.
     */
    static Scenario iceFishing() {
        final List<IceRound> rounds = new ArrayList<>();
        return new Scenario("fishing.ice_fishing", "one level below Ice Fishing, and ice over dry ground, melt nothing",
                SHORT_TIMEOUT_TICKS, List.of(
                Step.server("the arena: a pool", ctx -> {
                    Fishing.dig(ctx);
                    final int unlock = unlock(SubSkillType.FISHING_ICE_FISHING, 1);
                    require(unlock >= 1, "Ice Fishing unlocks at Fishing " + unlock);
                    rounds.add(new IceRound("Fishing " + (unlock - 1) + ", ice over water", unlock - 1, true, false));
                    rounds.add(new IceRound("Fishing " + unlock + ", ice over water", unlock, true, true));
                    rounds.add(new IceRound("Fishing " + unlock + ", ice over stone", unlock, false, false));
                }),
                Step.each("reel", ctx -> rounds, IceRound::name, FishingBonusScenarios::iceRound),
                Step.server("fill the pool in", Fishing::fillIn)));
    }

    private static Step iceRound(IceRound round) {
        final BlockPos[] target = new BlockPos[1];
        final Map<PrimarySkillType, String> before = new java.util.EnumMap<>(PrimarySkillType.class);
        return Step.sequence(round.name(), List.of(
                Step.server("the ice, the rod, the level", ctx -> {
                    Taming.home(ctx);
                    ctx.clearAround(ctx.origin(), ARENA_RADIUS);
                    Fishing.discardHook(ctx);
                    Fishing.iceOver(ctx, round.overWater());
                    ctx.setLevel(PrimarySkillType.FISHING, round.level());
                    ctx.holdInMainHand(Fishing.plainRod());
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                }),
                Step.untilClient("the client is at the arena", ScenarioContext::clientAtOrigin, 100,
                        Verdict.Kind.INCONCLUSIVE),
                Fishing.castOnly(round.name(), Fishing.CAST_PITCH, ctx -> {
                    final FishingHook hook = ctx.player().fishing;
                    require(!hook.isInWater(), round.name() + ": the cast fell into water, not onto the ice");
                    final HitResult hit = ctx.player().pick(100.0D, 1.0F, false);
                    require(hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK
                            && ctx.level().getBlockState(block.getBlockPos()).is(Blocks.ICE), round.name()
                            + ": the crosshair is not on the ice (" + hit.getLocation() + ")");
                    target[0] = ((BlockHitResult) hit).getBlockPos().immutable();
                    return true;
                }),
                Fishing.reelIn(Fishing.CAST_PITCH),
                Step.server("score the ice", ctx -> {
                    final List<String> wrong = new ArrayList<>();
                    for (BlockPos pos : Fishing.poolBlocks(ctx, -1)) {
                        final boolean hole = round.melts() && Math.abs(pos.getX() - target[0].getX()) <= 1
                                && Math.abs(pos.getZ() - target[0].getZ()) <= 1 && pos.getY() == target[0].getY();
                        final boolean ok = hole ? ctx.level().getFluidState(pos).isSource()
                                && ctx.level().getBlockState(pos).is(Blocks.WATER)
                                : ctx.level().getBlockState(pos).is(Blocks.ICE);
                        if (!ok) {
                            wrong.add(pos.subtract(ctx.origin()).toShortString() + " is "
                                    + ctx.level().getBlockState(pos).getBlock().getDescriptionId()
                                    + (hole ? ", a hole is due" : ", ice is due"));
                        }
                    }
                    check(wrong.isEmpty(), round.name() + ": reeled with the crosshair on "
                            + target[0].subtract(ctx.origin()).toShortString() + ": " + wrong);
                    check(ctx.movedSince(before).isEmpty(), round.name() + ": the reel moved " + ctx.movedSince(before));
                })));
    }
}
