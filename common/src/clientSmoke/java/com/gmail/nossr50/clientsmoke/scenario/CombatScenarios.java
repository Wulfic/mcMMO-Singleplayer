package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.levelThatHolds;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.requireUnthrottledXp;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.scaledXp;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.util.skills.RankUtils;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Melee combat's main XP path (TODO.md §87.C3): Swords, Axes, Unarmed, Maces, Spears and melee Tridents per hit, Hunter
 * per kill, Unarmored per hit taken. Every hit is a real attack packet (or a spear's STAB) from this client at a full
 * charge, on a creature created as a natural spawn with no AI, and is scored against legacy's formula restated in
 * {@link Mobs} on the health the creature actually lost. Every scenario asserts something only mcMMO does (XP paid), so
 * none can pass under the unhooked control, which now also unhooks mcMMO's damage seam ({@code ControlDamageProbeMixin}).
 */
final class CombatScenarios {

    /** A sweep over every living type this Minecraft registers. */
    private static final int SWEEP_TIMEOUT_TICKS = 20 * 60 * 8;
    static final String HIT = "hit";
    /** How many swings {@link #healingTarget} may take to see one heal between the hit and the poll (each ~1 in 2). */
    private static final int HEAL_SWINGS = 12;
    private static final Set<PrimarySkillType> NOTHING = EnumSet.noneOf(PrimarySkillType.class);

    private CombatScenarios() {
    }

    static List<Scenario> all() {
        return List.of(
                everyEntity(),
                weapons(),
                creativePaysNothing(),
                origins(),
                originRoutes(),
                ownPet(),
                healingTarget(),
                hunterEveryEntity(),
                hunterGates(),
                unarmored(),
                unarmoredAttackerCap());
    }

    // --- shared ---------------------------------------------------------------------------------------------------

    /** Server thread, once per scenario: hostile creatures stay (PEACEFUL removes them), and gains are not throttled. */
    static void arena(ScenarioContext ctx) {
        requireUnthrottledXp();
        ctx.server().setDifficulty(Difficulty.NORMAL, true);
        // A zombie burning in daylight sets what it strikes on fire; fire on the player is damage no scenario scores.
        ctx.player().addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 60, 0, false, false));
        Mobs.clear(ctx);
    }

    /**
     * Server thread: a fresh creature for one hit. Fire resistance, so an undead creature in daylight takes no burn
     * damage between the swing and the read (the world's clock cannot be stopped at night on every 26.x node the same
     * way); a creature's own resistance to fire changes nothing a sword does.
     */
    private static LivingEntity creature(ScenarioContext ctx, EntityType<?> type, EntitySpawnReason reason) {
        Mobs.clear(ctx);
        final LivingEntity living = Mobs.spawn(ctx, type, reason);
        living.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 60, 0, false, false));
        return living;
    }

    /** Server thread: an iron chestplate, so nothing that stings the player back (a guardian's spikes) pays Unarmored. */
    private static void armour(ScenarioContext ctx) {
        ctx.player().setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
    }

    /** The PVE switch for {@code skill} is on (the shipped default): a scenario that needs it off belongs to 87.E. */
    static void requirePve(PrimarySkillType skill) {
        require(McMMOMod.getSkillTools().getPVEEnabled(skill), skill + " is switched off for PVE in config.yml");
    }

    /**
     * One scored swing: {@code make} the creature, hold {@code weapon}, put {@code skill} where the hit cannot complete
     * a level, every roll OFF, swing, then: {@code skill} gained legacy's figure for the health the creature lost (it
     * was created with {@code reason}), and nothing moved but {@code skill} and those in {@code alsoMay}. A null
     * {@code skill} means the swing must pay nothing at all.
     */
    private static Step scoredHit(String name, EntitySpawnReason reason,
            Function<ScenarioContext, LivingEntity> make, Supplier<ItemStack> weapon,
            @Nullable PrimarySkillType skill, Function<LivingEntity, Set<PrimarySkillType>> alsoMay) {
        final LivingEntity[] target = new LivingEntity[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        return Step.sequence(name, List.of(
                Step.server("make it and arm the player", ctx -> {
                    target[0] = make.apply(ctx);
                    ctx.holdInMainHand(weapon.get());
                    armour(ctx);
                    if (skill != null) {
                        requirePve(skill);
                        // Never lower a level the scenario set on purpose (own pet: Stab's unlock); a higher level
                        // still holds the gain.
                        final int wanted = ctx.skillLevel(skill);
                        levelThatHolds(ctx, skill, Mobs.mostOneHitPays(skill, target[0]));
                        if (ctx.skillLevel(skill) < wanted) {
                            ctx.setLevel(skill, wanted);
                        }
                    }
                    Rolls.set(Rolls.Mode.OFF);
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                }),
                Actions.attack("swing at it", HIT, ctx -> target[0]),
                Step.server("score the XP", ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    scoreHit(ctx, target[0], reason, skill, before, alsoMay.apply(target[0]));
                    target[0].discard();
                })));
    }

    static void scoreHit(ScenarioContext ctx, LivingEntity target, EntitySpawnReason reason,
            @Nullable PrimarySkillType skill, Map<PrimarySkillType, String> before, Set<PrimarySkillType> alsoMay) {
        final float healthBefore = ctx.recallFloat(HIT + ".before");
        final float healthAfter = ctx.recallFloat(HIT + ".after");
        final List<String> moved = ctx.movedSince(before);
        final List<String> stray = new ArrayList<>();
        for (String line : moved) {
            final PrimarySkillType which = PrimarySkillType.valueOf(line.substring(0, line.indexOf(' ')));
            if (which != skill && !alsoMay.contains(which)) {
                stray.add(line);
            }
        }
        check(stray.isEmpty(), "the swing (" + healthBefore + " -> " + healthAfter + " health) moved " + stray);
        if (skill == null) {
            return;
        }
        final float[] expected = Mobs.legacyHitXp(skill, target, reason, healthBefore, healthAfter);
        final float gained = ctx.xp(skill);
        check(gained >= expected[0] - 0.001F && gained <= expected[1] + 0.001F, skill + " gained " + gained
                + " XP for " + healthBefore + " -> " + healthAfter + " health; legacy's formula says "
                + (expected[0] == expected[1] ? expected[0] : expected[0] + " to " + expected[1]) + " ("
                + ctx.recallInt(HIT + ".forwards") + " damage forwards during the swing)");
    }

    /** The last swing killed its target: its health where the hit landed (read before the creature is discarded). */
    private static boolean died(ScenarioContext ctx) {
        return ctx.recallFloat(HIT + ".after") <= 0.0F;
    }

    private static Set<PrimarySkillType> nothingElse(LivingEntity target) {
        return NOTHING;
    }

    /** Hunter is paid for a kill, so a swing that killed may move it too; Hunter's figure is its own scenario's. */
    private static Set<PrimarySkillType> hunterIfDead(LivingEntity target) {
        return target.isAlive() ? NOTHING : EnumSet.of(PrimarySkillType.HUNTER);
    }

    private static Supplier<ItemStack> netheriteSword() {
        return () -> new ItemStack(Items.NETHERITE_SWORD);
    }

    // --- every creature -------------------------------------------------------------------------------------------

    /**
     * Every living type this Minecraft registers, bar the player, struck once with a netherite sword: Swords gains
     * legacy's figure for the health it lost (its row of experience.yml's Combat.Multiplier, the Animals row, 0 for an
     * unlisted monster, 1.0 for anything else unlisted), and nothing else moves but Hunter when the swing killed it.
     */
    static Scenario everyEntity() {
        return new Scenario("combat.xp.every_entity", "the unhooked control: a swing nobody hooks pays nothing",
                SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("the arena", CombatScenarios::arena),
                Step.each("living type", Mobs::livingTypes, Mobs::name, type -> scoredHit(Mobs.name(type),
                        EntitySpawnReason.NATURAL, ctx -> creature(ctx, type, EntitySpawnReason.NATURAL),
                        netheriteSword(), PrimarySkillType.SWORDS, CombatScenarios::hunterIfDead))));
    }

    // --- every weapon ---------------------------------------------------------------------------------------------

    private record Weapon(Item item, @Nullable PrimarySkillType skill) {
        String name() {
            return item == Items.AIR ? "a bare hand" : BuiltInRegistries.ITEM.getKey(item).getPath();
        }

        ItemStack stack() {
            return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
        }
    }

    /**
     * Legacy's melee dispatch, restated (C3-M3): a spear (keyed on the spear damage type, which every spear stamps),
     * a sword, an axe, an empty hand, a trident, a mace; vanilla's own item tags, not mcMMO's material lists. Every
     * item this Minecraft tags as a sword, axe or spear is listed, so a new tier joins with no list to update.
     */
    private static List<Weapon> weaponList() {
        require(!McMMOMod.getGeneralConfig().getUnarmedItemsAsUnarmed(), "config.yml has Items_As_Unarmed on; this "
                + "matrix states the shipped rule (only an empty hand is Unarmed)");
        final List<Weapon> weapons = new ArrayList<>();
        for (Item item : Vanilla.items()) {
            final ItemStack stack = new ItemStack(item);
            if (stack.is(ItemTags.SPEARS)) {
                weapons.add(new Weapon(item, PrimarySkillType.SPEARS));
            } else if (stack.is(ItemTags.SWORDS)) {
                weapons.add(new Weapon(item, PrimarySkillType.SWORDS));
            } else if (stack.is(ItemTags.AXES)) {
                weapons.add(new Weapon(item, PrimarySkillType.AXES));
            }
        }
        weapons.add(new Weapon(Items.AIR, PrimarySkillType.UNARMED));
        weapons.add(new Weapon(Items.TRIDENT, PrimarySkillType.TRIDENTS));
        weapons.add(new Weapon(Items.MACE, PrimarySkillType.MACES));
        for (Item none : List.of(Items.IRON_PICKAXE, Items.IRON_SHOVEL, Items.IRON_HOE, Items.STICK, Items.BOW,
                Items.COBBLESTONE)) {
            weapons.add(new Weapon(none, null));
        }
        return weapons;
    }

    /**
     * A fresh zombie per item: every sword, axe and spear (a spear by its STAB), a trident, a mace and a bare hand pay
     * their skill legacy's figure; a pickaxe, a shovel, a hoe, a stick, a bow and a block pay nothing.
     */
    static Scenario weapons() {
        return new Scenario("combat.xp.weapons", "the unhooked control: a swing nobody hooks pays nothing",
                SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("the arena", CombatScenarios::arena),
                Step.each("weapon", ctx -> weaponList(), Weapon::name, weapon -> scoredHit(weapon.name(),
                        EntitySpawnReason.NATURAL, ctx -> creature(ctx, Mobs.type("zombie"), EntitySpawnReason.NATURAL),
                        weapon::stack, weapon.skill(), CombatScenarios::nothingElse))));
    }

    // --- creative -------------------------------------------------------------------------------------------------

    /** A creative swing pays nothing (§87.A M3); the same player in survival is paid, which keeps it red under the control. */
    static Scenario creativePaysNothing() {
        return new Scenario("combat.xp.creative", "the same player, switched to survival, is paid", List.of(
                Step.server("the arena; creative", ctx -> {
                    arena(ctx);
                    ctx.player().setGameMode(GameType.CREATIVE);
                }),
                Step.untilClient("the client plays in CREATIVE", c -> c.minecraft().gameMode != null
                        && c.minecraft().gameMode.getPlayerMode() == GameType.CREATIVE, 100, Verdict.Kind.INCONCLUSIVE),
                scoredHit("a zombie, in creative", EntitySpawnReason.NATURAL,
                        ctx -> creature(ctx, Mobs.type("zombie"), EntitySpawnReason.NATURAL), netheriteSword(), null,
                        CombatScenarios::nothingElse),
                Step.server("back to survival", ctx -> ctx.player().setGameMode(GameType.SURVIVAL)),
                Step.untilClient("the client plays in SURVIVAL", ScenarioContext::clientInSurvival, 100,
                        Verdict.Kind.INCONCLUSIVE),
                scoredHit("a zombie, in survival", EntitySpawnReason.NATURAL,
                        ctx -> creature(ctx, Mobs.type("zombie"), EntitySpawnReason.NATURAL), netheriteSword(),
                        PrimarySkillType.SWORDS, CombatScenarios::nothingElse)));
    }

    // --- spawn origin ---------------------------------------------------------------------------------------------

    private record Origin(String type, EntitySpawnReason reason) {
        String name() {
            return type + " " + reason.name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /**
     * Per-hit XP times experience.yml's multiplier for how the creature came to be (C3-M5): a spawner's, a spawn egg's
     * or command's, a portal's (Minecraft spawns those as STRUCTURE) zombie, and a bred cow; a natural zombie and cow
     * pay in full.
     */
    static Scenario origins() {
        final List<Origin> origins = List.of(new Origin("zombie", EntitySpawnReason.NATURAL),
                new Origin("zombie", EntitySpawnReason.SPAWNER), new Origin("zombie", EntitySpawnReason.COMMAND),
                new Origin("zombie", EntitySpawnReason.STRUCTURE), new Origin("cow", EntitySpawnReason.NATURAL),
                new Origin("cow", EntitySpawnReason.BREEDING));
        return new Scenario("combat.xp.origin", "the unhooked control: the natural zombie and cow pay nothing either",
                SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("the arena", ctx -> {
                    arena(ctx);
                    // So the natural zombie pays, and the scenario cannot pass with nothing paid anywhere.
                    require(McMMOMod.getExperienceConfig().getCombatXP("Zombie") > 0.0D, "experience.yml pays nothing "
                            + "for a zombie");
                }),
                Step.each("origin", ctx -> origins, Origin::name, origin -> scoredHit(origin.name(), origin.reason(),
                        ctx -> creature(ctx, Mobs.type(origin.type()), origin.reason()), netheriteSword(),
                        PrimarySkillType.SWORDS, CombatScenarios::nothingElse))));
    }

    // --- spawn origin, by the real routes (TODO.md §87.F, ruling 38) -------------------------------------------------

    /** A route has this long to put its zombie in the world (a dispenser fires 4 ticks after it is powered). */
    private static final int ROUTE_TIMEOUT_TICKS = 100;
    /** How far from the route's spawn point its zombie is looked for. */
    private static final double ROUTE_RADIUS = 2.5D;

    /** Where every route puts its zombie: on the floor, three blocks in front of the player. */
    private static BlockPos routeSpawn(ScenarioContext ctx) {
        return ctx.at(3, 0, 0);
    }

    /**
     * Where the spawner and then the dispenser stand: behind the spawn point. The dispenser faces the player, so it fires
     * its egg onto that point.
     */
    private static BlockPos behindSpawn(ScenarioContext ctx) {
        return ctx.at(4, 0, 0);
    }

    /** Server thread: runs {@code command} on the server's own source, which the world's no-cheats setting doesn't gate. */
    private static void serverCommand(ScenarioContext ctx, String command) {
        ctx.server().getCommands().performPrefixedCommand(ctx.server().createCommandSourceStack().withLevel(ctx.level())
                .withSuppressedOutput(), command);
    }

    /**
     * {@link #origins} creates each zombie with its reason itself, at the very seam mcMMO stamps
     * ({@code EntityType#create(Level, EntitySpawnReason)}), so it proves the reason's mapping and never that a real
     * route still reaches the seam. mc/1.21.1 broke on exactly that, one route at a time, and NeoForge and Forge patch
     * spawn eggs and dispensers. So: a natural zombie pays Swords (the unhooked control fails here), then a zombie from
     * each real route, a spawner block, {@code /summon}, a spawn egg used on the floor (a real use-on packet), a
     * dispenser firing one, is struck once and pays experience.yml's {@code Spawned} or {@code Eggs} multiplier, each of
     * which must be below a natural zombie's 1.0 (both ship 0) or the routes cannot be told from a natural spawn. Gate
     * 6's three spawn controls, ported (ruling 38), plus the spawner: the spawner and {@code /summon} create the mob and
     * then load NBT into it, and Forge's {@code Entity.load} replaced the marker's tag there (TODO.md 87.F, D-87F-1), so
     * the spawner leg runs first, being the farm the gate exists for.
     */
    static Scenario originRoutes() {
        final EntityType<?> zombie = Mobs.type("zombie");
        final LivingEntity[] found = new LivingEntity[1];
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena", ctx -> {
            arena(ctx);
            require(McMMOMod.getExperienceConfig().getCombatXP("Zombie") > 0.0D, "experience.yml pays nothing for a "
                    + "zombie");
            final double eggs = McMMOMod.getExperienceConfig().getEggXpMultiplier();
            require(eggs < 1.0D, "experience.yml's Eggs multiplier is " + eggs + ": a zombie from a command, an egg or a "
                    + "dispenser pays what a natural one does, so no route can be told apart");
            final double spawned = McMMOMod.getExperienceConfig().getSpawnedMobXpMultiplier();
            require(spawned < 1.0D, "experience.yml's Spawned multiplier is " + spawned + ": a spawner's zombie pays "
                    + "what a natural one does, so the spawner route cannot be told apart");
        }));
        steps.add(scoredHit("a natural zombie", EntitySpawnReason.NATURAL,
                ctx -> creature(ctx, zombie, EntitySpawnReason.NATURAL), netheriteSword(), PrimarySkillType.SWORDS,
                CombatScenarios::nothingElse));
        steps.add(route("a spawner", EntitySpawnReason.SPAWNER, zombie, found, List.of(
                Step.server("a spawner behind the spawn point, set to put one zombie on it", ctx -> {
                    final BlockPos at = behindSpawn(ctx);
                    final BlockPos to = routeSpawn(ctx);
                    // Pos pins where the zombie lands; custom_spawn_rules {} lifts the light check (the arena is lit);
                    // the long re-arm delay and MaxNearbyEntities 1 keep it to one zombie.
                    serverCommand(ctx, "setblock " + at.getX() + " " + at.getY() + " " + at.getZ()
                            + " minecraft:spawner{Delay:0s,MinSpawnDelay:32000,MaxSpawnDelay:32000,SpawnCount:1,"
                            + "MaxNearbyEntities:1,RequiredPlayerRange:16,SpawnData:{entity:{id:\"minecraft:zombie\","
                            + "Pos:[" + (to.getX() + 0.5D) + "d," + to.getY() + "d," + (to.getZ() + 0.5D) + "d]},"
                            + "custom_spawn_rules:{}}}");
                    require(ctx.level().getBlockState(at).is(Blocks.SPAWNER), "/setblock put no spawner at " + at);
                }))));
        steps.add(Step.server("take the spawner down",
                ctx -> ctx.level().setBlockAndUpdate(behindSpawn(ctx), Blocks.AIR.defaultBlockState())));
        steps.add(route("/summon", EntitySpawnReason.COMMAND, zombie, found, List.of(
                Step.server("summon a zombie on the server's command source", ctx -> {
                    final BlockPos at = routeSpawn(ctx);
                    serverCommand(ctx, "summon minecraft:zombie " + (at.getX() + 0.5D) + " " + at.getY() + " "
                            + (at.getZ() + 0.5D));
                }))));
        steps.add(route("a spawn egg", EntitySpawnReason.SPAWN_ITEM_USE, zombie, found, List.of(
                Step.server("a zombie spawn egg in hand", ctx -> ctx.holdInMainHand(new ItemStack(Items.ZOMBIE_SPAWN_EGG))),
                Actions.useItemOn("use it on the floor", ctx -> routeSpawn(ctx).below(), Direction.UP))));
        steps.add(route("a dispenser", EntitySpawnReason.DISPENSER, zombie, found, List.of(
                Step.server("a dispenser facing the player, holding a zombie spawn egg; power it", ctx -> {
                    final BlockPos at = behindSpawn(ctx);
                    ctx.place(at, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.WEST));
                    require(ctx.level().getBlockEntity(at) instanceof DispenserBlockEntity, "the dispenser has no "
                            + "block entity");
                    ((DispenserBlockEntity) ctx.level().getBlockEntity(at)).setItem(0,
                            new ItemStack(Items.ZOMBIE_SPAWN_EGG));
                    ctx.place(at.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                }))));
        steps.add(Step.server("take the dispenser down", ctx -> {
            ctx.level().setBlockAndUpdate(behindSpawn(ctx).above(), Blocks.AIR.defaultBlockState());
            ctx.level().setBlockAndUpdate(behindSpawn(ctx), Blocks.AIR.defaultBlockState());
        }));
        return new Scenario("combat.xp.origin.routes", "the unhooked control: the natural zombie pays nothing either",
                List.copyOf(steps));
    }

    /**
     * One route: nothing near its spawn point, {@code spawn} (whose last step puts a zombie there), then exactly one
     * zombie appears within {@link #ROUTE_RADIUS} of the point, is pinned in front of the player and struck once, and
     * Swords is paid for {@code reason}'s multiplier and nothing else moves.
     */
    private static Step route(String name, EntitySpawnReason reason, EntityType<?> type, LivingEntity[] found,
            List<Step> spawn) {
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("nothing near the spawn point", ctx -> {
            Mobs.clear(ctx);
            found[0] = null;
        }));
        steps.addAll(spawn);
        steps.add(Step.untilServer("exactly one zombie from " + name, ctx -> {
            final List<LivingEntity> near = Mobs.near(ctx, type, routeSpawn(ctx), ROUTE_RADIUS);
            found[0] = near.size() == 1 ? near.get(0) : null;
            return found[0] != null;
        }, ROUTE_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE));
        steps.add(Step.server("pin it in front of the player", ctx -> {
            Mobs.pin(ctx, found[0]);
            found[0].addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 60, 0, false, false));
        }));
        steps.add(scoredHit("the zombie from " + name, reason, ctx -> found[0], netheriteSword(), PrimarySkillType.SWORDS,
                CombatScenarios::nothingElse));
        return Step.sequence(name, steps);
    }

    // --- your own pet (owner ruling, C3-M4) -------------------------------------------------------------------------

    /**
     * A wild wolf and the player's own, each with 100 health so one sword swing cannot kill either, struck at a Swords
     * level where Stab adds damage: the wild one pays legacy's figure and takes the bonus; the pet pays nothing and
     * loses less, because mcMMO adds nothing to a swing at your own pet.
     */
    static Scenario ownPet() {
        final float[] lost = new float[2];
        return new Scenario("combat.xp.own_pet", "the wild wolf: the same swing pays, and takes mcMMO's bonus",
                List.of(
                Step.server("the arena", CombatScenarios::arena),
                scoredHit("a wild wolf", EntitySpawnReason.NATURAL, ctx -> sturdyWolf(ctx, false),
                        CombatScenarios::netheriteSwordAtStab, PrimarySkillType.SWORDS, CombatScenarios::nothingElse),
                Step.server("remember what it lost", ctx -> {
                    lost[0] = ctx.recallFloat(HIT + ".before") - ctx.recallFloat(HIT + ".after");
                    stabLevel(ctx);
                }),
                scoredHit("the player's own wolf", EntitySpawnReason.NATURAL, ctx -> sturdyWolf(ctx, true),
                        CombatScenarios::netheriteSwordAtStab, null, CombatScenarios::nothingElse),
                Step.server("the pet took no bonus", ctx -> {
                    lost[1] = ctx.recallFloat(HIT + ".before") - ctx.recallFloat(HIT + ".after");
                    require(lost[1] > 0.0F, "the swing at the pet landed no damage");
                    check(lost[1] < lost[0], "the pet lost " + lost[1] + ", the wild wolf " + lost[0]
                            + ": mcMMO's bonus reached the player's own pet (or never reached the wild wolf)");
                })));
    }

    private static ItemStack netheriteSwordAtStab() {
        return new ItemStack(Items.NETHERITE_SWORD);
    }

    /** Server thread: Swords at least where Stab unlocks, so mcMMO has a bonus to withhold. */
    private static void stabLevel(ScenarioContext ctx) {
        final int stab = RankUtils.getRankUnlockLevel(SubSkillType.SWORDS_STAB, 1);
        require(stab >= 0, "Stab has no rank 1 in skillranks.yml");
        if (ctx.skillLevel(PrimarySkillType.SWORDS) < stab) {
            ctx.setLevel(PrimarySkillType.SWORDS, stab);
        }
    }

    /**
     * The swing is scored on the health where the hit LANDED, not where the poll a tick later found it (TODO.md §92 M1):
     * two whole-registry runs failed {@code every_entity} on whichever creature healed in that window (an allay, then
     * a skeleton horse). A cow with 100 health and Regeneration X heals 1 every tick, so a swing whose poll came a
     * tick after the hit reads 1 or more high there. Swung until one swing shows that heal (the hit and the poll
     * share a tick about half the time), every swing scored; reverting {@code Health.afterTheHit} to the polled
     * health fails the healed swing.
     */
    static Scenario healingTarget() {
        return new Scenario("combat.xp.healing_target", "the unhooked control: a swing nobody hooks pays nothing",
                List.of(
                Step.server("the arena", CombatScenarios::arena),
                Step.repeat("combat.healing", HEAL_SWINGS, () -> scoredHit("a cow that heals every tick",
                        EntitySpawnReason.NATURAL, CombatScenarios::healingCow, netheriteSword(),
                        PrimarySkillType.SWORDS, CombatScenarios::nothingElse),
                        ctx -> ctx.recallFloat(HIT + ".afterPolled") > ctx.recallFloat(HIT + ".after"),
                        "no swing's poll saw the cow heal after the hit landed"),
                Step.server("name the heal", ctx -> ctx.note("the healed swing landed at "
                        + ctx.recallFloat(HIT + ".after") + " and was polled at " + ctx.recallFloat(HIT + ".afterPolled")
                        + ", round " + ctx.recallInt("combat.healing.rounds")))));
    }

    private static LivingEntity healingCow(ScenarioContext ctx) {
        final LivingEntity cow = creature(ctx, Mobs.type("cow"), EntitySpawnReason.NATURAL);
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100.0D);
        cow.setHealth(100.0F);
        // Amplifier 9: MobEffect's interval 50 >> 9 is 0, which vanilla reads as every tick.
        cow.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 60 * 60, 9, false, false));
        return cow;
    }

    private static LivingEntity sturdyWolf(ScenarioContext ctx, boolean tamed) {
        final LivingEntity living = creature(ctx, Mobs.type("wolf"), EntitySpawnReason.NATURAL);
        require(living instanceof Wolf, "a wolf is not a Wolf here");
        final Wolf wolf = (Wolf) living;
        if (tamed) {
            wolf.tame(ctx.player());
            require(wolf.isOwnedBy(ctx.player()), "the wolf did not take the player as its owner");
        }
        wolf.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100.0D);
        wolf.setHealth(100.0F);
        stabLevel(ctx);
        return wolf;
    }

    // --- Hunter ---------------------------------------------------------------------------------------------------

    /**
     * Every living type, brought to 1 health and killed by one sword swing: Hunter gains its tier's price (advanced.yml's
     * rule, restated in {@link Mobs#hunterTier}) and its kill count goes up by one, unless it is a creature Hunter does
     * not count (a built golem); Swords is paid for the 1 health. A creature vanilla removes without a death (an armour
     * stand) is a named skip.
     */
    static Scenario hunterEveryEntity() {
        return new Scenario("hunter.xp.every_entity", "the unhooked control: a kill nobody hooks pays nothing",
                SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("the arena", ctx -> {
                    arena(ctx);
                    requirePve(PrimarySkillType.HUNTER);
                }),
                Step.each("living type", Mobs::livingTypes, Mobs::name, type -> {
                    final int[] kills = new int[1];
                    final LivingEntity[] victim = new LivingEntity[1];
                    return Step.sequence(Mobs.name(type), List.of(
                            Step.server("level Hunter", ctx -> {
                                levelThatHolds(ctx, PrimarySkillType.HUNTER, scaledXp(PrimarySkillType.HUNTER,
                                        McMMOMod.getExperienceConfig().getHunterXpForTier(4)) + 1.0F);
                                kills[0] = ctx.profile().getMobKills(BuiltInRegistries.ENTITY_TYPE.getKey(type)
                                        .toString());
                            }),
                            killed(() -> type, EntitySpawnReason.NATURAL, victim, null),
                            Step.server("score Hunter", ctx -> {
                                Verdict.testableOnlyIf(died(ctx), "one swing at 1 health did not kill it "
                                        + "(vanilla ends it some other way)");
                                final boolean counts = Mobs.huntersKill(victim[0]);
                                final float expected = counts ? Mobs.hunterKillXp(victim[0]) : 0.0F;
                                final float gained = ctx.xp(PrimarySkillType.HUNTER);
                                check(Math.abs(gained - expected) < 0.001F, "Hunter gained " + gained + " for the kill; "
                                        + (counts ? "its tier " + Mobs.hunterTier(victim[0]) + " pays " + expected
                                        : "Hunter does not count it"));
                                final int after = ctx.profile().getMobKills(BuiltInRegistries.ENTITY_TYPE.getKey(type)
                                        .toString());
                                check(after == kills[0] + (counts ? 1 : 0), "its kill count went " + kills[0] + " -> "
                                        + after);
                            })));
                })));
    }

    /**
     * Server thread steps: a {@code type} (resolved when the step runs) created with {@code reason}, prepared by {@code tweak} (null: as created), at
     * 1 health, killed by one netherite sword swing, Swords scored as for any hit, Hunter free to move.
     */
    private static Step killed(Supplier<EntityType<?>> type, EntitySpawnReason reason, LivingEntity[] victim,
            @Nullable java.util.function.BiConsumer<ScenarioContext, LivingEntity> tweak) {
        return scoredHit("kill it", reason, ctx -> {
            final LivingEntity living = creature(ctx, type.get(), reason);
            if (tweak != null) {
                tweak.accept(ctx, living);
            }
            living.setHealth(1.0F);
            victim[0] = living;
            return living;
        }, netheriteSword(), PrimarySkillType.SWORDS, target -> EnumSet.of(PrimarySkillType.HUNTER));
    }

    private record Gate(String name, String type, EntitySpawnReason reason,
            @Nullable java.util.function.BiConsumer<ScenarioContext, LivingEntity> tweak) {
    }

    /**
     * The creatures Hunter refuses, each killed by the player (C3-M6, and the owner's tamed-creature ruling): a
     * spawner's, a spawn egg's and a portal's zombie, a bred cow, a player-made iron golem, a snow golem, the player's
     * own wolf. A natural zombie killed the same way is paid, and one killed by something other than the player is
     * not.
     */
    static Scenario hunterGates() {
        final List<Gate> refused = List.of(
                new Gate("a spawner's zombie", "zombie", EntitySpawnReason.SPAWNER, null),
                new Gate("a spawn egg's zombie", "zombie", EntitySpawnReason.SPAWN_ITEM_USE, null),
                new Gate("a portal's zombie", "zombie", EntitySpawnReason.STRUCTURE, null),
                new Gate("a bred cow", "cow", EntitySpawnReason.BREEDING, null),
                new Gate("a player-made iron golem", "iron_golem", EntitySpawnReason.NATURAL,
                        (ctx, golem) -> ((IronGolem) golem).setPlayerCreated(true)),
                new Gate("a snow golem", "snow_golem", EntitySpawnReason.NATURAL, null),
                new Gate("the player's own wolf", "wolf", EntitySpawnReason.NATURAL,
                        (ctx, wolf) -> ((Wolf) wolf).tame(ctx.player())));
        final LivingEntity[] victim = new LivingEntity[1];
        final float[] hunter = new float[1];
        return new Scenario("hunter.xp.gates", "the natural zombie: the same kill pays", SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("the arena", ctx -> {
                    arena(ctx);
                    requirePve(PrimarySkillType.HUNTER);
                    levelThatHolds(ctx, PrimarySkillType.HUNTER, scaledXp(PrimarySkillType.HUNTER,
                            McMMOMod.getExperienceConfig().getHunterXpForTier(4)) + 1.0F);
                }),
                Step.each("refused kill", ctx -> refused, Gate::name, gate -> Step.sequence(gate.name(), List.of(
                        Step.server("note Hunter", ctx -> hunter[0] = ctx.xp(PrimarySkillType.HUNTER)),
                        killed(() -> Mobs.type(gate.type()), gate.reason(), victim, gate.tweak()),
                        Step.server("Hunter was not paid", ctx -> {
                            require(died(ctx), "the swing did not kill it");
                            check(ctx.xp(PrimarySkillType.HUNTER) == hunter[0], "Hunter was paid "
                                    + (ctx.xp(PrimarySkillType.HUNTER) - hunter[0]) + " for it");
                        })))),
                Step.server("a natural zombie killed by something else", ctx -> {
                    final LivingEntity zombie = creature(ctx, Mobs.type("zombie"), EntitySpawnReason.NATURAL);
                    hunter[0] = ctx.xp(PrimarySkillType.HUNTER);
                    zombie.hurtServer(ctx.level(), ctx.level().damageSources().generic(), 1000.0F);
                    require(!zombie.isAlive(), "generic damage did not kill the zombie");
                    check(ctx.xp(PrimarySkillType.HUNTER) == hunter[0], "Hunter was paid for a kill that was not "
                            + "the player's");
                    hunter[0] = ctx.xp(PrimarySkillType.HUNTER);
                }),
                killed(() -> Mobs.type("zombie"), EntitySpawnReason.NATURAL, victim, null),
                Step.server("the natural zombie the player killed paid", ctx -> {
                    require(died(ctx), "the swing did not kill it");
                    final float expected = Mobs.hunterKillXp(victim[0]);
                    final float gained = ctx.xp(PrimarySkillType.HUNTER) - hunter[0];
                    check(Math.abs(gained - expected) < 0.001F, "Hunter gained " + gained + "; its tier pays "
                            + expected);
                })));
    }

    // --- Unarmored ------------------------------------------------------------------------------------------------

    /** Server thread: nothing in any armour slot, so Unarmored can pay. */
    private static void bare(ScenarioContext ctx) {
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                EquipmentSlot.FEET)) {
            ctx.player().setItemSlot(slot, ItemStack.EMPTY);
        }
    }

    /** Server thread: a natural zombie with no AI, to be the player's attacker. */
    private static LivingEntity attacker(ScenarioContext ctx) {
        final LivingEntity zombie = creature(ctx, Mobs.type("zombie"), EntitySpawnReason.NATURAL);
        require(zombie instanceof Mob, "a zombie is not a Mob here");
        return zombie;
    }

    /**
     * {@code attacker} strikes the player with its own melee attack ({@code Mob#doHurtTarget}, what its AI calls), once
     * the player's hurt frames have run out, at full health; the damage it dealt is remembered under {@code key}.
     */
    private static Step struckBy(String what, Function<ScenarioContext, LivingEntity> attacker, String key) {
        return Step.sequence(what, List.of(
                Step.untilServer("the player out of their hurt frames", ctx -> ctx.player().hurtTime == 0, 100,
                        Verdict.Kind.INCONCLUSIVE),
                Step.server("the strike", ctx -> {
                    ctx.player().setHealth(ctx.player().getMaxHealth());
                    final Mob mob = (Mob) attacker.apply(ctx);
                    final float health = ctx.player().getHealth();
                    require(mob.doHurtTarget(ctx.level(), ctx.player()), "the zombie's strike did not land");
                    require(ctx.player().getHealth() < health, "the strike took no health");
                    ctx.remember(key, (float) mob.getAttributeValue(Attributes.ATTACK_DAMAGE));
                })));
    }

    /** Unarmored's figure for one hit taken: the damage up to 20, times experience.yml's Damage_Taken. */
    private static float unarmoredXp(float damage) {
        return scaledXp(PrimarySkillType.UNARMORED,
                Math.min(damage, 20.0F) * McMMOMod.getExperienceConfig().getUnarmoredXpPerDamage());
    }

    /**
     * A zombie's strike on a player with no armour pays Unarmored legacy-style for the damage (up to 20); the same strike
     * on a player in a leather chestplate pays nothing, and cactus damage (no living attacker) pays nothing.
     */
    static Scenario unarmored() {
        final LivingEntity[] zombie = new LivingEntity[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        return new Scenario("unarmored.xp", "the chestplate and the cactus: the same damage pays nothing", List.of(
                Step.server("the arena, a zombie, a bare player", ctx -> {
                    arena(ctx);
                    requirePve(PrimarySkillType.UNARMORED);
                    bare(ctx);
                    zombie[0] = attacker(ctx);
                    levelThatHolds(ctx, PrimarySkillType.UNARMORED, unarmoredXp(20.0F) * 3.0F);
                    Rolls.set(Rolls.Mode.OFF);
                    before.putAll(ctx.skillSnapshot());
                }),
                struckBy("struck bare", ctx -> zombie[0], "damage"),
                Step.server("Unarmored paid for it", ctx -> {
                    final float expected = unarmoredXp(ctx.recallFloat("damage"));
                    final float gained = ctx.xp(PrimarySkillType.UNARMORED);
                    check(Math.abs(gained - expected) < 0.001F, "Unarmored gained " + gained + " for a "
                            + ctx.recallFloat("damage") + "-damage strike; the rule says " + expected);
                    final List<String> moved = ctx.movedSince(before);
                    check(moved.size() == 1, "skills other than Unarmored moved: " + moved);
                    ctx.player().setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                }),
                struckBy("struck in a chestplate", ctx -> zombie[0], "damage"),
                Step.server("a chestplate pays nothing", ctx -> {
                    check(ctx.movedSince(before).isEmpty(), "a strike on armour moved " + ctx.movedSince(before));
                    ctx.player().setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                }),
                Step.untilServer("the player out of their hurt frames", ctx -> ctx.player().hurtTime == 0, 100,
                        Verdict.Kind.INCONCLUSIVE),
                Step.server("cactus damage pays nothing", ctx -> {
                    ctx.player().setHealth(ctx.player().getMaxHealth());
                    final float health = ctx.player().getHealth();
                    ctx.player().hurtServer(ctx.level(), ctx.level().damageSources().cactus(), 2.0F);
                    require(ctx.player().getHealth() < health, "the cactus damage took no health");
                    Rolls.set(Rolls.Mode.NATURAL);
                    check(ctx.movedSince(before).isEmpty(), "cactus damage moved " + ctx.movedSince(before));
                })));
    }

    /**
     * One attacker pays Unarmored for exactly experience.yml's Max_Awards_Per_Attacker strikes, the next pays nothing,
     * and a second attacker pays again.
     */
    static Scenario unarmoredAttackerCap() {
        final LivingEntity[] first = new LivingEntity[1];
        final LivingEntity[] second = new LivingEntity[1];
        final int[] cap = new int[1];
        final float[] xp = new float[1];
        return new Scenario("unarmored.xp.attacker_cap", "the second zombie: a fresh attacker pays again",
                SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("the arena, a zombie, a bare player", ctx -> {
                    arena(ctx);
                    requirePve(PrimarySkillType.UNARMORED);
                    cap[0] = McMMOMod.getExperienceConfig().getUnarmoredMaxAwardsPerAttacker();
                    require(cap[0] > 0, "experience.yml switches the per-attacker cap off");
                    bare(ctx);
                    first[0] = attacker(ctx);
                    levelThatHolds(ctx, PrimarySkillType.UNARMORED, unarmoredXp(20.0F) * (cap[0] + 3));
                    Rolls.set(Rolls.Mode.OFF);
                }),
                Step.each("strike", ctx -> java.util.stream.IntStream.rangeClosed(1, cap[0] + 1).boxed().toList(),
                        n -> "strike " + n, n -> Step.sequence("strike " + n, List.of(
                                Step.server("note Unarmored", ctx -> xp[0] = ctx.xp(PrimarySkillType.UNARMORED)),
                                struckBy("struck", ctx -> first[0], "damage"),
                                Step.server("paid while under the cap", ctx -> {
                                    final float gained = ctx.xp(PrimarySkillType.UNARMORED) - xp[0];
                                    final float expected = n <= cap[0] ? unarmoredXp(ctx.recallFloat("damage")) : 0.0F;
                                    check(Math.abs(gained - expected) < 0.001F, "strike " + n + " of a cap of "
                                            + cap[0] + " paid " + gained + "; expected " + expected);
                                })))),
                Step.server("a second zombie", ctx -> {
                    final LivingEntity kept = first[0];
                    second[0] = creature(ctx, Mobs.type("zombie"), EntitySpawnReason.NATURAL);
                    require(kept.isRemoved(), "the first zombie should be gone");
                    xp[0] = ctx.xp(PrimarySkillType.UNARMORED);
                }),
                struckBy("struck by the second zombie", ctx -> second[0], "damage"),
                Step.server("the second attacker paid", ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    final float gained = ctx.xp(PrimarySkillType.UNARMORED) - xp[0];
                    final float expected = unarmoredXp(ctx.recallFloat("damage"));
                    check(Math.abs(gained - expected) < 0.001F, "a fresh attacker paid " + gained + "; expected "
                            + expected);
                })));
    }
}
