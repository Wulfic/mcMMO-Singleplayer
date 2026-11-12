package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.testableOnlyIf;

import com.gmail.nossr50.clientsmoke.scenario.Travel.Key;
import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.datatypes.skills.SuperAbilityType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.BlockUtils;
import com.gmail.nossr50.skills.movement.Medium;
import com.gmail.nossr50.util.skills.RankUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 87.D3 (TODO.md §87.D3): Blast Mining and the three abilities a held item fires. Each press is the client's own use
 * key with the item in hand, so the use-item packet crosses the real connection; a press whose {@code useItem} forward
 * never moves is INCONCLUSIVE (§87.A decision 3). Rolls OFF unless a step forces them ON. Each scenario's first claim
 * about mcMMO is a FAIL, so none passes under the unhooked control. Each ends with {@link Abilities#settle}.
 *
 * <p>Every press is a {@link Press}: the keys held and the server polled on every tick of the same step, so the tick
 * an ability turned on is read within one poll of the press ({@link Abilities#within} judges a length in that bracket).
 */
final class ItemAbilityScenarios {

    private static final SuperAbilityType BLAST = SuperAbilityType.BLAST_MINING;
    private static final SuperAbilityType SECOND_WIND = SuperAbilityType.SECOND_WIND;
    private static final SuperAbilityType SMOKE_BOMB = SuperAbilityType.SMOKE_BOMB;
    private static final SuperAbilityType HERDSMAN = SuperAbilityType.HERDSMANS_CALL;
    /** Server polls after the press's forward moved before the press is over (the blast's TNT explodes on its tick). */
    private static final int POLLS_AFTER_FORWARD = 5;
    /** How long a press may wait for its forward. */
    private static final int PRESS_TIMEOUT_TICKS = 60;
    /** An effect's ticks left at the first read: no more than its restated length, no less than that minus the ticks
     *  since the last poll that saw the ability off, minus this. */
    private static final int EFFECT_SLACK_TICKS = 2;
    /** An effect the ability applied is gone within this many ticks of the ability's end (they share one number). */
    private static final int EFFECT_END_TICKS = 20;
    private static final float STURDY_HEALTH = 100.0F;
    private static final double DAMAGE_TOLERANCE = 1.0E-3D;
    /** The blast sites, along +z from the player, far enough that a rank-3 blast (power 6) cannot reach them. */
    private static final int[] SITES = {14, 28, 42};
    /**
     * Around a site: what the blast may destroy, read before and after. A power-5 ray carries at most 6.5 / 0.75 = 8.7
     * blocks through air, so nothing past 9 can change.
     */
    private static final int SITE_RADIUS = 9;
    /** The glide's pitch (down) and height, as {@code flying.xp.glide}. */
    private static final float GLIDE_PITCH = 20.0F;
    private static final int GLIDE_START = 60;
    /** A refused press: the client's velocity jumps by less than this share of the restated burst. */
    private static final double NO_JUMP = 0.4D;
    /** A burst: the client's velocity jumps by at least this share of the restated burst. */
    private static final double JUMP = 0.8D;
    /**
     * The herd: the near cow along +z (inside Radius 16), the far one (outside it). A cow with AI strolls to a point at
     * most 10 blocks away, so neither can cross the 16-block box before the call. They are spawned right before each
     * press: spawned at setup, 10 and 26 blocks out, their positions by the horn were whatever their strolls made them,
     * and one smoke run in nine never saw the near cow called (§87.D3 shakeout; that run's cause was not captured).
     */
    private static final int NEAR_COW = 6;
    private static final int FAR_COW = 36;
    /** A cow mid-stroll is not redirected until its stroll ends (D3-M6): vanilla's strolls last a few seconds. */
    private static final int HERD_TIMEOUT_TICKS = 100;

    private ItemAbilityScenarios() {
    }

    static List<Scenario> all() {
        return List.of(blastMining(), dart(), aquaman(), limitless(), smokeBomb(), herdsmansCall());
    }

    // --- the press ------------------------------------------------------------------------------------------------

    /** What one press saw. Server ticks; the client's largest one-tick velocity change after the forward. */
    private static final class Press {
        int uses;
        int before = -1;
        int firstOn = -1;
        int pollsAfter;
        double jump;
        Vec3 lastVelocity;
        boolean forwarded;
    }

    /** {@code ability}'s sub-skill rank 1: the level its press first works at (RetroMode, skillranks.yml). */
    private static int unlock(SubSkillType subSkill) {
        final int level = RankUtils.getRankUnlockLevel(subSkill, 1);
        require(level >= 1, subSkill + " has no rank 1 at or above level 1 in skillranks.yml");
        return level;
    }

    /**
     * The use key held with {@code keys}, the look along +z at {@code pitch}, re-asserted every tick; on the same ticks
     * the server is polled: the press is over {@link #POLLS_AFTER_FORWARD} polls after its {@code useItem} forward
     * moved, or at the first poll that sees {@code ability} on (when it is not null). INCONCLUSIVE when the forward
     * never moves. The client's velocity is tracked throughout, for Limitless.
     */
    private static Step press(String what, Press press, float pitch, SuperAbilityType ability, Key... keys) {
        final Key[] held = new Key[keys.length + 1];
        System.arraycopy(keys, 0, held, 0, keys.length);
        held[keys.length] = Key.USE;
        final Step hold = Travel.hold(what + ": hold the keys", Integer.MAX_VALUE, pitch, ctx -> false, held);
        final Step poll = Step.untilServer(what + ": the press reaches mcMMO", ctx -> {
            final int tick = ctx.server().getTickCount();
            if (ability != null && ctx.mmo().getAbilityMode(ability)) {
                press.firstOn = tick;
                return true;
            }
            press.before = tick;
            if (ctx.forwards("useItem") > press.uses) {
                press.forwarded = true;
                return ++press.pollsAfter >= POLLS_AFTER_FORWARD;
            }
            return false;
        }, PRESS_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE, () -> forwardNote(press));
        return Step.sequence(what, List.of(
                Step.server(what + ": the forwards before", ctx -> {
                    press.uses = ctx.forwards("useItem");
                    press.before = ctx.server().getTickCount();
                }),
                new Step() {
                    @Override
                    public boolean tick(ScenarioContext ctx) {
                        hold.tick(ctx);
                        final Vec3 velocity = ctx.minecraft().player.getDeltaMovement();
                        if (press.lastVelocity != null && ctx.forwards("useItem") > press.uses) {
                            press.jump = Math.max(press.jump, velocity.subtract(press.lastVelocity).length());
                        }
                        press.lastVelocity = velocity;
                        return poll.tick(ctx);
                    }

                    @Override
                    public String what() {
                        return poll.what();
                    }
                },
                Step.client(what + ": let go of the use key", ctx -> ctx.minecraft().options.keyUse.setDown(false))));
    }

    private static String forwardNote(Press press) {
        return "useItem forwards before the press " + press.uses + (press.forwarded ? ", moved" : ", never moved");
    }

    /** Client then server: {@code item} in the main hand on both sides. */
    private static Step holding(String what, Item item) {
        return Step.sequence(what, List.of(
                Step.server(what + ": " + item + " in the main hand", ctx -> ctx.holdInMainHand(new ItemStack(item))),
                Step.untilClient(what + ": the client holds " + item, ctx -> ctx.minecraft().player != null
                        && ctx.minecraft().player.getMainHandItem().is(item), 40, Verdict.Kind.INCONCLUSIVE)));
    }

    /** Server: a refused press left {@code ability} off and its cooldown untouched. */
    private static Step refused(String what, SuperAbilityType ability) {
        return Step.server(what + ": refused, no cooldown", ctx -> {
            check(!ctx.mmo().getAbilityMode(ability), what + ": the press turned " + ability + " on");
            check(!ctx.mmo().isAbilityOnCooldown(ability), what + ": the refused press started " + ability
                    + "'s cooldown");
        });
    }

    /** Server: {@code ability} is on after the press, with its cooldown running. */
    private static Step turnedOn(String what, SuperAbilityType ability, Press press) {
        return Step.server(what + ": on", ctx -> {
            check(press.firstOn >= 0 && ctx.mmo().getAbilityMode(ability), what + ": the press did not turn "
                    + ability + " on");
            // isAbilityOnCooldown is false by definition while the ability is on: read the stamp itself.
            check(ctx.mmo().calculateTimeRemaining(ability) > 0, what + ": " + ability + " is on with no cooldown "
                    + "stamped");
        });
    }

    /** Server: on cooldown, a press leaves {@code ability} off. */
    private static Step tooTired(String what, SuperAbilityType ability) {
        return Step.server(what + ": refused on cooldown", ctx -> {
            check(!ctx.mmo().getAbilityMode(ability), what + ": a press inside " + ability + "'s cooldown turned "
                    + "it on");
            check(ctx.mmo().isAbilityOnCooldown(ability), what + ": " + ability + "'s cooldown is not running");
        });
    }

    /**
     * {@code ability} ends on its own, and its length in server ticks, from {@code press}, is {@code ticks} inside the
     * bracket ({@link Abilities#within}). {@code end[0]} is the first poll that saw it off.
     */
    private static Step lasts(String what, SuperAbilityType ability, Press press, int[] ticks, int[] end) {
        final int[] lastOn = new int[1];
        return Step.sequence(what, List.of(
                Step.untilServer(what + ": " + ability + " ends on its own", ctx -> {
                    if (ctx.mmo().getAbilityMode(ability)) {
                        lastOn[0] = ctx.server().getTickCount();
                        return false;
                    }
                    end[0] = ctx.server().getTickCount();
                    return true;
                }, Abilities.END_TIMEOUT_TICKS, Verdict.Kind.FAIL),
                Step.server(what + ": it lasted the restated length", ctx -> ctx.note(what + ": " + ticks[0]
                        + " ticks, " + Abilities.within(what + ": " + ability, ticks[0], press.before, press.firstOn,
                        Math.max(lastOn[0], press.firstOn), end[0])))));
    }

    /**
     * Server thread, right after {@code press} turned the ability on: the player carries {@code effect} at
     * {@code amplifier}, with {@code ticks} restated left (no more; no less than that minus the ticks since the last
     * poll that saw the ability off, minus {@link #EFFECT_SLACK_TICKS}).
     */
    private static MobEffectInstance carries(ScenarioContext ctx, String what, Holder<MobEffect> effect, int amplifier,
            int ticks, Press press) {
        final MobEffectInstance instance = ctx.player().getEffect(effect);
        check(instance != null, what + ": no " + effect.getRegisteredName() + " on the player");
        check(instance.getAmplifier() == amplifier, what + ": " + effect.getRegisteredName() + " at amplifier "
                + instance.getAmplifier() + ", not " + amplifier);
        final int elapsed = ctx.server().getTickCount() - press.before;
        final int left = instance.getDuration();
        check(left <= ticks && left >= ticks - elapsed - EFFECT_SLACK_TICKS, what + ": "
                + effect.getRegisteredName() + " has " + left + " ticks left " + elapsed + " ticks after the press, "
                + "not the restated " + ticks + " less those");
        return instance;
    }

    /** Server polls: none of {@code effects} on the player, within {@link #EFFECT_END_TICKS} of {@code end[0]}. */
    private static Step effectsGone(String what, List<Holder<MobEffect>> effects, int[] end) {
        final String[] seen = {"never polled"};
        return Step.untilServer(what + ": the effects end with the ability", ctx -> {
            final List<String> left = new ArrayList<>();
            for (Holder<MobEffect> effect : effects) {
                if (ctx.player().hasEffect(effect)) {
                    left.add(effect.getRegisteredName() + " " + ctx.player().getEffect(effect).getDuration());
                }
            }
            seen[0] = left.toString();
            check(left.isEmpty() || ctx.server().getTickCount() - end[0] <= EFFECT_END_TICKS, what + ": "
                    + EFFECT_END_TICKS + " ticks after the ability ended the player still carries " + left);
            return left.isEmpty();
        }, EFFECT_END_TICKS * 2, Verdict.Kind.FAIL, () -> seen[0]);
    }

    /** Server: back to the start of the runway (the client confirms before the next press). */
    private static Step backToTheStart(String what) {
        return Step.sequence(what, List.of(
                Step.server(what + ": the runway's start", ctx -> {
                    final BlockPos start = ctx.origin();
                    ctx.player().connection.teleport(start.getX() + 0.5D, start.getY(), start.getZ() + 0.5D, 0.0F,
                            0.0F);
                }),
                Step.untilClient(what + ": the client is at the start", ctx -> ctx.minecraft().player != null
                        && ctx.minecraft().player.position().distanceToSqr(ctx.origin().getX() + 0.5D,
                        ctx.origin().getY(), ctx.origin().getZ() + 0.5D) < 0.01D, 40, Verdict.Kind.INCONCLUSIVE),
                Travel.letGo(),
                Step.waitTicks(5)));
    }

    /** Sprint up the runway until the server sees the player sprinting (INCONCLUSIVE when it never does). */
    private static Step sprinting(String what) {
        return Step.sequence(what, List.of(
                Travel.hold(what + ": sprint", 15, Key.UP, Key.SPRINT),
                new Step() {
                    private final Step sees = Step.untilServer(what + ": the server sees the player sprinting",
                            ctx -> ctx.player().isSprinting(), 40, Verdict.Kind.INCONCLUSIVE);
                    private final Step keys = Travel.hold(what + ": keep sprinting", Integer.MAX_VALUE, Key.UP,
                            Key.SPRINT);

                    @Override
                    public boolean tick(ScenarioContext ctx) {
                        keys.tick(ctx);
                        return sees.tick(ctx);
                    }

                    @Override
                    public String what() {
                        return sees.what();
                    }
                }));
    }

    /** Server thread: no AI, no armour, 100 health; standing at {@code pos}. */
    private static LivingEntity sturdy(ScenarioContext ctx, String type, Vec3 pos, boolean ai) {
        final Entity entity = Mobs.type(type).create(ctx.level(), EntitySpawnReason.NATURAL);
        require(entity instanceof LivingEntity, "this world creates no living " + type);
        final LivingEntity living = (LivingEntity) entity;
        if (living instanceof Mob mob) {
            mob.setNoAi(!ai);
            mob.setPersistenceRequired();
        }
        living.snapTo(pos.x, pos.y, pos.z, 180.0F, 0.0F);
        require(ctx.level().addFreshEntity(living), "the world refused to add a " + type);
        require(living.getAttribute(Attributes.MAX_HEALTH) != null, type + " has no health");
        living.getAttribute(Attributes.MAX_HEALTH).setBaseValue(STURDY_HEALTH);
        living.setHealth(STURDY_HEALTH);
        if (living.getAttribute(Attributes.ARMOR) != null) {
            living.getAttribute(Attributes.ARMOR).setBaseValue(0.0D);
        }
        return living;
    }

    // --- Blast Mining ---------------------------------------------------------------------------------------------

    /** A blast site's centre: the TNT block, on the floor, {@code z} blocks along +z. */
    private static BlockPos site(ScenarioContext ctx, int z) {
        return ctx.at(0, 0, z);
    }

    /**
     * Server thread: a TNT block at {@code z} with iron ore on its +x, -x, +z sides and on top, stone on its four
     * diagonals, and one more iron ore on top of that one flagged as player-placed (the flag a placed block carries).
     * Nothing on the -z side, between the TNT and the player's aim (D3-M1). Returns the placed one.
     */
    private static BlockPos buildSite(ScenarioContext ctx, int z) {
        final BlockPos tnt = site(ctx, z);
        ctx.place(tnt, Blocks.TNT.defaultBlockState());
        for (BlockPos ore : List.of(tnt.east(), tnt.west(), tnt.south(), tnt.above())) {
            ctx.place(ore, Blocks.IRON_ORE.defaultBlockState());
            BlockUtils.markNatural(ctx.level(), ore);
        }
        for (BlockPos stone : List.of(tnt.east().south(), tnt.west().south(), tnt.east().north(),
                tnt.west().north())) {
            ctx.place(stone, Blocks.STONE.defaultBlockState());
            BlockUtils.markNatural(ctx.level(), stone);
        }
        final BlockPos placed = tnt.above(2);
        ctx.place(placed, Blocks.IRON_ORE.defaultBlockState());
        BlockUtils.markPlaced(ctx.level(), placed);
        require(BlockUtils.isRewardIneligible(ctx.level(), placed), "the placed iron ore does not read as placed");
        return placed;
    }

    /** Server thread: every block state in the site's box, by position. */
    private static Map<BlockPos, BlockState> survey(ScenarioContext ctx, int z) {
        final Map<BlockPos, BlockState> states = new HashMap<>();
        final BlockPos tnt = site(ctx, z);
        for (BlockPos pos : BlockPos.betweenClosed(tnt.offset(-SITE_RADIUS, -SITE_RADIUS, -SITE_RADIUS),
                tnt.offset(SITE_RADIUS, SITE_RADIUS, SITE_RADIUS))) {
            final BlockState state = ctx.level().getBlockState(pos);
            if (!state.isAir()) {
                states.put(pos.immutable(), state);
            }
        }
        return states;
    }

    /** What the blast destroyed: the surveyed blocks that are air now. */
    private record Crater(int naturalOres, boolean placedGone, Map<Item, Integer> debris) {
    }

    private static Crater crater(ScenarioContext ctx, Map<BlockPos, BlockState> before, BlockPos tnt, BlockPos placed) {
        int ores = 0;
        final Map<Item, Integer> debris = new HashMap<>();
        for (Map.Entry<BlockPos, BlockState> entry : before.entrySet()) {
            if (entry.getKey().equals(tnt) || !ctx.level().getBlockState(entry.getKey()).isAir()) {
                continue;
            }
            final BlockState state = entry.getValue();
            if (entry.getKey().equals(placed)) {
                continue;
            }
            if (state.is(Blocks.IRON_ORE)) {
                ores++;
            } else if (state.getBlock().asItem() != Items.AIR) {
                debris.merge(state.getBlock().asItem(), 1, Integer::sum);
            }
        }
        return new Crater(ores, ctx.level().getBlockState(placed).isAir(), debris);
    }

    /** Every item on the ground within {@link #SITE_RADIUS} + 2 of the site, by item. */
    private static Map<Item, Integer> groundItems(ScenarioContext ctx, BlockPos tnt) {
        final Map<Item, Integer> items = new HashMap<>();
        for (ItemEntity entity : ctx.level().getEntitiesOfClass(ItemEntity.class,
                new AABB(Vec3.atCenterOf(tnt), Vec3.atCenterOf(tnt)).inflate(SITE_RADIUS + 2.0D))) {
            items.merge(entity.getItem().getItem(), entity.getItem().getCount(), Integer::sum);
        }
        return items;
    }

    /** One remote detonation, sneaking with the pickaxe, aimed at the site at {@code z}; then 5 polls. */
    private static Step detonate(String what, int z, Press press) {
        return Step.sequence(what, List.of(
                Travel.hold(what + ": crouch", 5, Key.SHIFT),
                new Step() {
                    private final Step sees = Step.untilServer(what + ": the server sees the player sneaking",
                            ctx -> ctx.player().isShiftKeyDown(), 40, Verdict.Kind.INCONCLUSIVE);
                    private final Step keys = Travel.hold(what + ": keep crouching", Integer.MAX_VALUE, Key.SHIFT);

                    @Override
                    public boolean tick(ScenarioContext ctx) {
                        keys.tick(ctx);
                        return sees.tick(ctx);
                    }

                    @Override
                    public String what() {
                        return sees.what();
                    }
                },
                new Step() {
                    private Step inner;

                    @Override
                    public boolean tick(ScenarioContext ctx) {
                        if (inner == null) {
                            inner = press(what, press, aimAtClient(ctx, z), null, Key.SHIFT);
                        }
                        return inner.tick(ctx);
                    }

                    @Override
                    public String what() {
                        return inner == null ? what : inner.what();
                    }
                },
                Travel.letGo(),
                Step.untilServer(what + ": no primed TNT left near the site", ctx -> ctx.level().getEntitiesOfClass(
                        PrimedTnt.class, new AABB(site(ctx, z)).inflate(SITE_RADIUS)).isEmpty(), 40,
                        Verdict.Kind.FAIL),
                Step.waitTicks(3)));
    }

    /** Client thread: {@link #aimAt} from the client's own eye (the client sends the rotation with the press). */
    private static float aimAtClient(ScenarioContext ctx, int z) {
        final Minecraft minecraft = ctx.minecraft();
        final double drop = minecraft.player.getEyeHeight() - 0.5D;
        final double ahead = (ctx.origin().getZ() + z + 0.5D) - minecraft.player.getZ();
        return (float) Math.toDegrees(Math.atan2(drop, ahead));
    }

    /**
     * Blast Mining at rank 1 (D3-M1, D3-M2). Site A: Mining one below the unlock, a press detonates nothing; at the
     * unlock, rolls OFF: the TNT is gone, Mining paid experience.yml's Iron_Ore for each natural ore destroyed (the
     * placed one nothing), nothing on the ground. Site B: a press at once is refused (the TNT stands); cooldown moved,
     * rolls ON: each destroyed natural ore dropped one raw iron and each other destroyed block one of itself, the
     * placed ore nothing. Site C (twin): an untracked TNT primed with the player as owner pays no XP.
     */
    static Scenario blastMining() {
        final Press[] presses = {new Press(), new Press(), new Press(), new Press()};
        final BlockPos[] placed = new BlockPos[3];
        final List<Map<BlockPos, BlockState>> surveys = new ArrayList<>(List.of(Map.of(), Map.of(), Map.of()));
        final float[] miningBefore = new float[1];
        final int[] unlock = new int[1];
        return new Scenario("mining.blast_mining", "an untracked TNT primed with the player as owner pays nothing; "
                + "rolls OFF drop nothing", 20 * 180, List.of(
                Step.server("set up: three sites, an iron pickaxe, Mining one below the unlock, rolls OFF", ctx -> {
                    BlockSweeps.requireUnthrottledXp();
                    Travel.clearRunway(ctx);
                    for (int i = 0; i < SITES.length; i++) {
                        placed[i] = buildSite(ctx, SITES[i]);
                    }
                    unlock[0] = unlock(SubSkillType.MINING_BLAST_MINING);
                    ctx.setLevel(PrimarySkillType.MINING, unlock[0] - 1);
                    Rolls.set(Rolls.Mode.OFF);
                }),
                holding("the pickaxe", Items.IRON_PICKAXE),
                detonate("(A) one level below the unlock", SITES[0], presses[0]),
                Step.server("(A) nothing detonated", ctx -> {
                    check(ctx.level().getBlockState(site(ctx, SITES[0])).is(Blocks.TNT), "(A) a press one level below "
                            + "Blast Mining's unlock detonated the TNT");
                    check(!ctx.mmo().isAbilityOnCooldown(BLAST), "(A) the refused press started the cooldown");
                }),
                Step.server("(A) at the unlock; the site surveyed", ctx -> {
                    final float gain = BlockSweeps.scaledXp(PrimarySkillType.MINING, 4.0D * McMMOMod
                            .getExperienceConfig().getXp(PrimarySkillType.MINING, BlockSweeps.configName(
                                    Blocks.IRON_ORE)));
                    final int level = Abilities.levelHolding(ctx, PrimarySkillType.MINING, unlock[0], gain);
                    require(RankUtils.getRankUnlockLevel(SubSkillType.MINING_BLAST_MINING, 2) > level, "no level "
                            + "below Blast Mining's rank 2 holds a blast's XP (" + level + ")");
                    miningBefore[0] = ctx.xp(PrimarySkillType.MINING);
                    surveys.set(0, survey(ctx, SITES[0]));
                }),
                detonate("(A) at the unlock", SITES[0], presses[1]),
                Step.server("(A) paid for the natural ores, dropped nothing", ctx -> {
                    final BlockPos tnt = site(ctx, SITES[0]);
                    check(!ctx.level().getBlockState(tnt).is(Blocks.TNT), "(A) the press at Blast Mining's unlock "
                            + "did not detonate the TNT");
                    check(ctx.mmo().isAbilityOnCooldown(BLAST), "(A) a detonation started no cooldown");
                    final Crater crater = crater(ctx, surveys.get(0), tnt, placed[0]);
                    testableOnlyIf(crater.naturalOres() >= 3, "(A) the blast destroyed only "
                            + crater.naturalOres() + " of the 4 natural iron ores");
                    testableOnlyIf(crater.placedGone(), "(A) the blast left the placed iron ore standing");
                    final float expected = BlockSweeps.scaledXp(PrimarySkillType.MINING, crater.naturalOres()
                            * McMMOMod.getExperienceConfig().getXp(PrimarySkillType.MINING,
                            BlockSweeps.configName(Blocks.IRON_ORE)));
                    final float paid = ctx.xp(PrimarySkillType.MINING) - miningBefore[0];
                    check(Math.abs(paid - expected) < 0.001F, "(A) Mining gained " + paid + " for a blast that "
                            + "destroyed " + crater.naturalOres() + " natural iron ores and one placed; it must pay "
                            + expected);
                    final Map<Item, Integer> ground = groundItems(ctx, tnt);
                    check(ground.isEmpty(), "(A) with every roll OFF the blast dropped " + ground);
                    ctx.note("(A) " + crater.naturalOres() + " natural ores, " + crater.debris() + " other blocks, paid "
                            + paid);
                }),
                Step.server("(B) surveyed", ctx -> surveys.set(1, survey(ctx, SITES[1]))),
                detonate("(B) at once, on cooldown", SITES[1], presses[2]),
                Step.server("(B) refused", ctx -> check(ctx.level().getBlockState(site(ctx, SITES[1])).is(Blocks.TNT),
                        "(B) a press inside Blast Mining's cooldown detonated the TNT")),
                Abilities.cooldownPassed(BLAST),
                Step.server("(B) rolls ON; XP into the level reset; no item left on the ground", ctx -> {
                    for (ItemEntity item : ctx.level().getEntitiesOfClass(ItemEntity.class,
                            new AABB(site(ctx, SITES[1])).inflate(SITE_RADIUS + 2.0D))) {
                        item.discard();
                    }
                    ctx.setLevel(PrimarySkillType.MINING, ctx.skillLevel(PrimarySkillType.MINING));
                    miningBefore[0] = ctx.xp(PrimarySkillType.MINING);
                    Rolls.set(Rolls.Mode.ON);
                }),
                detonate("(B) after the cooldown, rolls ON", SITES[1], presses[3]),
                Step.server("(B) one round of each ore's loot, one of each other block", ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    final BlockPos tnt = site(ctx, SITES[1]);
                    check(!ctx.level().getBlockState(tnt).is(Blocks.TNT), "(B) the press after the cooldown did not "
                            + "detonate the TNT");
                    final Crater crater = crater(ctx, surveys.get(1), tnt, placed[1]);
                    testableOnlyIf(crater.naturalOres() >= 3 && crater.placedGone(), "(B) the blast destroyed "
                            + crater.naturalOres() + " natural ores, placed one gone " + crater.placedGone());
                    final Map<Item, Integer> expected = new HashMap<>(crater.debris());
                    expected.put(Items.RAW_IRON, crater.naturalOres());
                    final Map<Item, Integer> ground = groundItems(ctx, tnt);
                    check(ground.equals(expected), "(B) with every roll ON the blast dropped " + ground + ", not "
                            + expected + " (one raw iron per natural ore, one of each other block destroyed, nothing "
                            + "for the placed ore)");
                    ctx.note("(B) dropped " + ground);
                }),
                Step.server("(C) an untracked TNT, primed with the player as owner", ctx -> {
                    ctx.setLevel(PrimarySkillType.MINING, ctx.skillLevel(PrimarySkillType.MINING));
                    miningBefore[0] = ctx.xp(PrimarySkillType.MINING);
                    final BlockPos tnt = site(ctx, SITES[2]);
                    ctx.level().setBlockAndUpdate(tnt, Blocks.AIR.defaultBlockState());
                    final PrimedTnt primed = new PrimedTnt(ctx.level(), tnt.getX() + 0.5D, tnt.getY(),
                            tnt.getZ() + 0.5D, ctx.player());
                    primed.setFuse(0);
                    require(ctx.level().addFreshEntity(primed), "the world refused the primed TNT");
                }),
                Step.untilServer("(C) it exploded", ctx -> ctx.level().getEntitiesOfClass(PrimedTnt.class,
                        new AABB(site(ctx, SITES[2])).inflate(SITE_RADIUS)).isEmpty(), 40, Verdict.Kind.INCONCLUSIVE),
                Step.waitTicks(3),
                Step.server("(C) no Mining XP", ctx -> check(ctx.xp(PrimarySkillType.MINING) == miningBefore[0],
                        "(C) a TNT mcMMO did not detonate paid Mining " + (ctx.xp(PrimarySkillType.MINING)
                                - miningBefore[0]))),
                Abilities.settle()));
    }

    // --- Second Wind ----------------------------------------------------------------------------------------------

    /** Server thread: the skill one below Second Wind's unlock in {@code medium}, the feather, rolls OFF. */
    private static int secondWindUnlock(Medium medium) {
        return unlock(medium.secondWindSubSkill());
    }

    /**
     * Second Wind's land body, Dart (D3-M3), at Parkour's unlock. Standing: refused, no cooldown. One below the unlock,
     * sprinting: refused, no cooldown. At the unlock, sprinting at a cow in the path: on, the cow lost exactly
     * DartDamage, no combat skill moved, and the ability lasts its restated length. Again at once: refused on cooldown;
     * cooldown moved: on.
     */
    static Scenario dart() {
        final Press[] presses = {new Press(), new Press(), new Press(), new Press(), new Press()};
        final LivingEntity[] cow = new LivingEntity[1];
        final Map<PrimarySkillType, String> before = new HashMap<>();
        final int[] ticks = new int[1];
        final int[] end = new int[1];
        final int[] unlock = new int[1];
        return new Scenario("parkour.second_wind", "standing still, and one level below the unlock, the press is "
                + "refused", List.of(
                Step.server("set up: the runway, rolls OFF", ctx -> {
                    BlockSweeps.requireUnthrottledXp();
                    Travel.clearRunway(ctx);
                    Mobs.clear(ctx);
                    unlock[0] = secondWindUnlock(Medium.LAND);
                    Rolls.set(Rolls.Mode.OFF);
                }),
                holding("the feather", Items.FEATHER),
                Step.server("(1) at the unlock", ctx -> ctx.setLevel(PrimarySkillType.PARKOUR, unlock[0])),
                backToTheStart("(1)"),
                press("(1) standing, at the unlock", presses[0], 0.0F, SECOND_WIND),
                refused("(1) standing", SECOND_WIND),
                Step.server("(2) one below the unlock", ctx -> ctx.setLevel(PrimarySkillType.PARKOUR, unlock[0] - 1)),
                backToTheStart("(2)"),
                sprinting("(2)"),
                press("(2) sprinting, one below the unlock", presses[1], 0.0F, SECOND_WIND, Key.UP, Key.SPRINT),
                Travel.letGo(),
                refused("(2) one below the unlock", SECOND_WIND),
                Step.server("(3) at the unlock", ctx -> ctx.setLevel(PrimarySkillType.PARKOUR, unlock[0])),
                backToTheStart("(3)"),
                sprinting("(3)"),
                Step.server("(3) a cow in the path; the skills before", ctx -> {
                    final ServerPlayer player = ctx.player();
                    cow[0] = sturdy(ctx, "cow", player.position().add(0.0D, 0.0D, 3.5D), false);
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                    ticks[0] = Abilities.seconds(SECOND_WIND, unlock[0]) * 20;
                }),
                press("(3) sprinting at the cow", presses[2], 0.0F, SECOND_WIND, Key.UP, Key.SPRINT),
                Travel.letGo(),
                turnedOn("(3)", SECOND_WIND, presses[2]),
                Step.server("(3) the cow lost DartDamage; no combat skill moved", ctx -> {
                    final double damage = McMMOMod.getAdvancedConfig().getSecondWindDartDamage();
                    final float lost = STURDY_HEALTH - cow[0].getHealth();
                    check(Math.abs(lost - damage) <= DAMAGE_TOLERANCE, "(3) the cow in the Dart's path lost " + lost
                            + ", not DartDamage " + damage);
                    final List<String> moved = ctx.movedSince(before).stream()
                            .filter(line -> !line.startsWith(PrimarySkillType.PARKOUR + " ")).toList();
                    check(moved.isEmpty(), "(3) the Dart moved " + moved + " (a feather trains no combat skill)");
                    ctx.note("(3) the cow lost " + lost);
                    // It stands in the runway: the next sprint would run into it and stop sprinting.
                    Mobs.clear(ctx);
                }),
                lasts("(3)", SECOND_WIND, presses[2], ticks, end),
                backToTheStart("(4)"),
                sprinting("(4)"),
                press("(4) sprinting again at once", presses[3], 0.0F, SECOND_WIND, Key.UP, Key.SPRINT),
                Travel.letGo(),
                tooTired("(4)", SECOND_WIND),
                Abilities.cooldownPassed(SECOND_WIND),
                backToTheStart("(5)"),
                sprinting("(5)"),
                press("(5) sprinting after the cooldown", presses[4], 0.0F, SECOND_WIND, Key.UP, Key.SPRINT),
                Travel.letGo(),
                turnedOn("(5)", SECOND_WIND, presses[4]),
                Abilities.settle()));
    }

    /**
     * Second Wind's water body, Aquaman (D3-M3, D3-M4, ruling 15), at Swimming's unlock, standing in the channel: on,
     * Strength and Regeneration at AquamanAmplifier, Night Vision and Dolphin's Grace, each with the ability's restated
     * length in ticks left; the ability lasts that length and the effects end with it. One below the unlock: refused.
     */
    static Scenario aquaman() {
        final Press[] presses = {new Press(), new Press()};
        final int[] ticks = new int[1];
        final int[] end = new int[1];
        final int[] unlock = new int[1];
        final List<Holder<MobEffect>> effects = List.of(MobEffects.STRENGTH, MobEffects.REGENERATION,
                MobEffects.NIGHT_VISION, MobEffects.DOLPHINS_GRACE);
        return new Scenario("swimming.second_wind", "one level below the unlock, the press is refused", List.of(
                Step.server("set up: the channel, Swimming one below the unlock, rolls OFF", ctx -> {
                    BlockSweeps.requireUnthrottledXp();
                    Travel.clearRunway(ctx);
                    unlock[0] = secondWindUnlock(Medium.WATER);
                    ctx.setLevel(PrimarySkillType.SWIMMING, unlock[0] - 1);
                    Rolls.set(Rolls.Mode.OFF);
                    Travel.channel(ctx);
                }),
                Step.untilClient("the client is in the water", ctx -> ctx.minecraft().player != null
                        && ctx.minecraft().player.isInWater(), 60, Verdict.Kind.INCONCLUSIVE),
                holding("the feather", Items.FEATHER),
                Step.untilServer("the server sees the player in the water", ctx -> ctx.player().isInWater(), 40,
                        Verdict.Kind.INCONCLUSIVE),
                press("(1) one below the unlock", presses[0], 0.0F, SECOND_WIND),
                refused("(1) one below the unlock", SECOND_WIND),
                Step.server("(2) at the unlock", ctx -> {
                    ctx.setLevel(PrimarySkillType.SWIMMING, unlock[0]);
                    ticks[0] = Abilities.seconds(SECOND_WIND, unlock[0]) * 20;
                }),
                press("(2) at the unlock", presses[1], 0.0F, SECOND_WIND),
                turnedOn("(2)", SECOND_WIND, presses[1]),
                Step.server("(2) the four effects, each the ability's length", ctx -> {
                    final int amplifier = McMMOMod.getAdvancedConfig().getSecondWindAquamanAmplifier();
                    final List<String> seen = new ArrayList<>();
                    for (Holder<MobEffect> effect : effects) {
                        final boolean strong = effect == MobEffects.STRENGTH || effect == MobEffects.REGENERATION;
                        final MobEffectInstance instance = carries(ctx, "(2)", effect, strong ? amplifier : 0,
                                ticks[0], presses[1]);
                        seen.add(effect.getRegisteredName() + " " + instance.getDuration());
                    }
                    ctx.note("(2) " + ticks[0] + " ticks restated; " + seen);
                }),
                lasts("(2)", SECOND_WIND, presses[1], ticks, end),
                effectsGone("(2)", effects, end),
                Abilities.settle()));
    }

    /**
     * Second Wind's air body, Limitless (D3-M3), gliding: one below Flying's unlock, the press is refused and the
     * client's velocity does not jump; at the unlock it turns on and the client's velocity jumps by the restated
     * burst (look x LimitlessBoost + 0.5 up), which only the motion packet can carry to the client.
     */
    static Scenario limitless() {
        final Press[] presses = {new Press(), new Press()};
        final int[] unlock = new int[1];
        final double[] burst = new double[1];
        return new Scenario("flying.second_wind", "one level below the unlock, the press is refused and nothing "
                + "jumps", List.of(
                Step.server("an elytra; " + GLIDE_START + " blocks up; Flying one below the unlock", ctx -> {
                    BlockSweeps.requireUnthrottledXp();
                    Travel.clearRunway(ctx);
                    unlock[0] = secondWindUnlock(Medium.AIR);
                    ctx.setLevel(PrimarySkillType.FLYING, unlock[0] - 1);
                    Rolls.set(Rolls.Mode.OFF);
                    final ServerPlayer player = ctx.player();
                    player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
                    final double boost = McMMOMod.getAdvancedConfig().getSecondWindLimitlessBoost();
                    final double pitch = Math.toRadians(GLIDE_PITCH);
                    // Yaw 0 looks along +z: look = (0, -sin(pitch), cos(pitch)); the lift is 0.5 (SecondWindListener).
                    burst[0] = new Vec3(0.0D, -Math.sin(pitch) * boost + 0.5D, Math.cos(pitch) * boost).length();
                }),
                holding("the feather", Items.FEATHER),
                Step.server("up", ctx -> {
                    final BlockPos up = ctx.at(0, GLIDE_START, 2);
                    ctx.player().connection.teleport(up.getX() + 0.5D, up.getY(), up.getZ() + 0.5D, 0.0F, 0.0F);
                }),
                Step.untilClient("the client is falling", ctx -> ctx.minecraft().player != null
                        && !ctx.minecraft().player.onGround() && ctx.minecraft().player.getDeltaMovement().y < -0.2D,
                        60, Verdict.Kind.INCONCLUSIVE),
                Step.repeat("open the elytra", 3, () -> Step.sequence("press jump", List.of(
                        Travel.hold("jump", 2, Key.JUMP),
                        Travel.letGo(),
                        Step.waitTicks(5))),
                        ctx -> ctx.minecraft().player.isFallFlying(), "the client never started gliding"),
                Step.untilServer("the server glides", ctx -> ctx.player().isFallFlying(), 20,
                        Verdict.Kind.INCONCLUSIVE),
                Travel.hold("settle into the glide", 10, GLIDE_PITCH, ctx -> false),
                press("(1) gliding, one below the unlock", presses[0], GLIDE_PITCH, SECOND_WIND),
                refused("(1) one below the unlock", SECOND_WIND),
                Step.server("(1) no burst", ctx -> check(presses[0].jump < NO_JUMP * burst[0], "(1) a refused press "
                        + "moved the client's velocity by " + presses[0].jump + " in one tick (the burst is "
                        + burst[0] + ")")),
                Step.server("(2) at the unlock", ctx -> {
                    require(ctx.player().isFallFlying(), "(2) the server no longer sees the player gliding");
                    ctx.setLevel(PrimarySkillType.FLYING, unlock[0]);
                }),
                press("(2) gliding, at the unlock", presses[1], GLIDE_PITCH, SECOND_WIND),
                turnedOn("(2)", SECOND_WIND, presses[1]),
                Step.server("(2) the client's velocity jumped by the burst", ctx -> {
                    check(presses[1].jump >= JUMP * burst[0], "(2) Limitless turned on and the client's velocity "
                            + "moved by at most " + presses[1].jump + " in a tick, not the restated burst " + burst[0]
                            + " (a velocity set on the server alone never reaches the gliding client)");
                    ctx.note("(1) jump " + presses[0].jump + ", (2) jump " + presses[1].jump + ", burst " + burst[0]);
                }),
                Step.server("down", ctx -> {
                    final ServerPlayer player = ctx.player();
                    player.stopFallFlying();
                    player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                    final BlockPos down = ctx.at(0, 0, 2);
                    player.connection.teleport(down.getX() + 0.5D, down.getY(), down.getZ() + 0.5D, 0.0F, 0.0F);
                }),
                Abilities.settle()));
    }

    // --- Smoke Bomb -----------------------------------------------------------------------------------------------

    /**
     * Smoke Bomb (D3-M5): one below Stealth's unlock, refused, no effect, no cooldown. At the unlock: on; Invisibility
     * at amplifier 0, no particles, icon shown, the restated length left; the gunpowder not used up; the ability lasts
     * that length and the invisibility ends with it. Again: refused on cooldown; cooldown moved: on.
     */
    static Scenario smokeBomb() {
        final Press[] presses = {new Press(), new Press(), new Press(), new Press()};
        final int[] ticks = new int[1];
        final int[] end = new int[1];
        final int[] unlock = new int[1];
        return new Scenario("stealth.smoke_bomb", "one level below the unlock, the press is refused", List.of(
                Step.server("set up: Stealth one below the unlock, rolls OFF", ctx -> {
                    BlockSweeps.requireUnthrottledXp();
                    Travel.clearRunway(ctx);
                    unlock[0] = unlock(SubSkillType.STEALTH_SMOKE_BOMB);
                    ctx.setLevel(PrimarySkillType.STEALTH, unlock[0] - 1);
                    Rolls.set(Rolls.Mode.OFF);
                }),
                holding("the gunpowder", Items.GUNPOWDER),
                backToTheStart("(1)"),
                press("(1) one below the unlock", presses[0], 0.0F, SMOKE_BOMB),
                refused("(1) one below the unlock", SMOKE_BOMB),
                Step.server("(1) not invisible", ctx -> check(!ctx.player().hasEffect(MobEffects.INVISIBILITY),
                        "(1) a refused press made the player invisible")),
                Step.server("(2) at the unlock", ctx -> {
                    ctx.setLevel(PrimarySkillType.STEALTH, unlock[0]);
                    final AdvancedConfig advanced = McMMOMod.getAdvancedConfig();
                    ticks[0] = Math.max(Abilities.seconds(SMOKE_BOMB, unlock[0]) * 20,
                            advanced.getSmokeBombDurationTicks());
                }),
                press("(2) at the unlock", presses[1], 0.0F, SMOKE_BOMB),
                turnedOn("(2)", SMOKE_BOMB, presses[1]),
                Step.server("(2) invisible for the ability's length, no particles, the gunpowder kept", ctx -> {
                    final MobEffectInstance invisible = carries(ctx, "(2)", MobEffects.INVISIBILITY, 0, ticks[0],
                            presses[1]);
                    check(!invisible.isVisible(), "(2) Smoke Bomb's invisibility shows particles");
                    check(invisible.showIcon(), "(2) Smoke Bomb's invisibility hides its icon");
                    check(ctx.mainHand().is(Items.GUNPOWDER) && ctx.mainHand().getCount() == 1, "(2) the press used "
                            + "the gunpowder up (" + ctx.mainHand() + ")");
                    ctx.note("(2) " + ticks[0] + " ticks restated, " + invisible.getDuration() + " left");
                }),
                lasts("(2)", SMOKE_BOMB, presses[1], ticks, end),
                effectsGone("(2)", List.of(MobEffects.INVISIBILITY), end),
                press("(3) again at once", presses[2], 0.0F, SMOKE_BOMB),
                tooTired("(3)", SMOKE_BOMB),
                Abilities.cooldownPassed(SMOKE_BOMB),
                press("(4) after the cooldown", presses[3], 0.0F, SMOKE_BOMB),
                turnedOn("(4)", SMOKE_BOMB, presses[3]),
                Abilities.settle()));
    }

    // --- Herdsman's Call ------------------------------------------------------------------------------------------

    /** Server thread: {@code cow}'s navigation is heading for the player (its path ends by the player's feet). */
    private static boolean calledTo(ScenarioContext ctx, LivingEntity cow) {
        final Path path = ((Mob) cow).getNavigation().getPath();
        return path != null && path.getTarget().closerThan(ctx.player().blockPosition(), 2.5D);
    }

    /**
     * Server thread: the two cows, fresh, right before a horn press (any earlier ones gone). With AI: a mob with none
     * is never on the ground, so vanilla's navigation makes it no path, called or not. A cow mid-stroll is skipped by
     * the call (D3-M6), so the check below gives the near one time to finish a stroll.
     */
    private static void herd(ScenarioContext ctx, LivingEntity[] cows) {
        for (LivingEntity cow : cows) {
            if (cow != null) {
                cow.discard();
            }
        }
        final Vec3 at = Vec3.atBottomCenterOf(ctx.origin());
        cows[0] = sturdy(ctx, "cow", at.add(0.0D, 0.0D, NEAR_COW), true);
        cows[1] = sturdy(ctx, "cow", at.add(0.0D, 0.0D, FAR_COW), true);
    }

    /** Server thread: what {@code cow}'s navigation shows, for a herd check that did not hold. */
    private static String herdState(ScenarioContext ctx, LivingEntity cow) {
        final Path path = ((Mob) cow).getNavigation().getPath();
        return "the cow at " + cow.blockPosition() + (cow.onGround() ? " on the ground" : " NOT on the ground")
                + ", path " + (path == null ? "none" : "to " + path.getTarget() + (path.isDone() ? " (done)" : ""))
                + ", navigation " + (((Mob) cow).getNavigation().isDone() ? "idle" : "busy") + "; the player at "
                + ctx.player().blockPosition() + ", herd radius " + ctx.mmo().getHusbandryManager().getHerdRadius()
                + ", the call " + (ctx.mmo().getAbilityMode(HERDSMAN) ? "on" : "off");
    }

    /** One brush of {@code armadillo} with a fresh brush: Husbandry gains {@code pays ? Brush : 0}, scutes counted. */
    private static Step brush(String what, LivingEntity[] armadillo, boolean pays, int scutes) {
        final Map<PrimarySkillType, String> before = new HashMap<>();
        final int[] count = new int[1];
        return Step.sequence(what, List.of(
                Step.server(what + ": a fresh brush; the skills and scutes before", ctx -> {
                    ctx.holdInMainHand(new ItemStack(Items.BRUSH));
                    ctx.setLevel(PrimarySkillType.HUSBANDRY, ctx.skillLevel(PrimarySkillType.HUSBANDRY));
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                    count[0] = ctx.countItems(Items.ARMADILLO_SCUTE, ctx.origin(), 12.0D);
                }),
                Step.untilClient(what + ": the client holds the brush", ctx -> ctx.minecraft().player != null
                        && ctx.minecraft().player.getMainHandItem().is(Items.BRUSH), 40, Verdict.Kind.INCONCLUSIVE),
                Actions.interact(what + ": brush the armadillo", ctx -> armadillo[0]),
                Step.waitTicks(2),
                Step.server(what + ": scored", ctx -> {
                    final int got = ctx.countItems(Items.ARMADILLO_SCUTE, ctx.origin(), 12.0D) - count[0];
                    check(got == scutes, what + ": the brush dropped " + got + " scutes, not " + scutes);
                    Husbandry.scoreSince(ctx, before, pays ? Husbandry.flatXp(McMMOMod.getExperienceConfig()
                            .getHusbandryBrushXp()) : 0.0F, what);
                })));
    }

    /**
     * Herdsman's Call (D3-M6). One below Husbandry's unlock: the horn is refused. Before any call: an armadillo brushed
     * pays Brush with one scute, and again pays nothing (its harvest cooldown). At the unlock: on, for the restated
     * length (DurationTicks is the floor); the idle cow inside Radius has a path to the player, the one outside none;
     * the same armadillo brushed twice pays each time with two scutes (rolls OFF: not Bountiful Harvest). After the call:
     * a brush pays nothing (the call never stamped the cooldown).
     */
    static Scenario herdsmansCall() {
        final Press[] presses = {new Press(), new Press()};
        final LivingEntity[] armadillo = new LivingEntity[1];
        final LivingEntity[] cows = new LivingEntity[2];
        final int[] ticks = new int[1];
        final int[] end = new int[1];
        final int[] unlock = new int[1];
        final String[] herd = {"never polled"};
        final Predicate<ScenarioContext> hornReady = ctx -> !ctx.player().getCooldowns().isOnCooldown(
                ctx.mainHand());
        return new Scenario("husbandry.herdsmans_call", "one level below the unlock the horn is refused; the cow outside "
                + "the radius is not called; after the call a brush pays nothing", 20 * 150, List.of(
                Step.server("set up: an armadillo, two cows, Husbandry one below the unlock, rolls OFF", ctx -> {
                    BlockSweeps.requireUnthrottledXp();
                    require(McMMOMod.getExperienceConfig().getHusbandryHarvestCooldownSeconds() > 30, "experience.yml's "
                            + "harvest cooldown is too short to outlast the call");
                    Travel.clearRunway(ctx);
                    Mobs.clear(ctx);
                    unlock[0] = unlock(SubSkillType.HUSBANDRY_HERDSMANS_CALL);
                    final float gain = Husbandry.flatXp(McMMOMod.getExperienceConfig().getHusbandryBrushXp());
                    require(Abilities.levelHolding(ctx, PrimarySkillType.HUSBANDRY, unlock[0] - 1, gain)
                            == unlock[0] - 1, "a brush completes level " + (unlock[0] - 1));
                    require(Abilities.levelHolding(ctx, PrimarySkillType.HUSBANDRY, unlock[0], gain) == unlock[0],
                            "a brush completes level " + unlock[0]);
                    ctx.setLevel(PrimarySkillType.HUSBANDRY, unlock[0] - 1);
                    armadillo[0] = Mobs.spawn(ctx, Mobs.type("armadillo"), EntitySpawnReason.NATURAL);
                    Rolls.set(Rolls.Mode.OFF);
                }),
                holding("the horn", Items.GOAT_HORN),
                Step.server("(1) the herd, fresh", ctx -> herd(ctx, cows)),
                press("(1) one below the unlock", presses[0], 0.0F, HERDSMAN),
                refused("(1) one below the unlock", HERDSMAN),
                Step.server("(1) no cow called", ctx -> check(!calledTo(ctx, cows[0]),
                        "(1) a refused horn sent the near cow to the player")),
                brush("(2) before any call", armadillo, true, 1),
                brush("(2) again, inside its cooldown", armadillo, false, 1),
                Step.server("(3) at the unlock", ctx -> {
                    ctx.setLevel(PrimarySkillType.HUSBANDRY, unlock[0]);
                    ticks[0] = Math.max(Abilities.seconds(HERDSMAN, unlock[0]) * 20,
                            McMMOMod.getAdvancedConfig().getHerdsmansCallDurationTicks());
                }),
                holding("(3) the horn again", Items.GOAT_HORN),
                // D3-M7: a horn on its vanilla cooldown reaches no use-item forward on NeoForge / Forge.
                Step.untilServer("(3) the horn's vanilla cooldown is over", hornReady, 200,
                        Verdict.Kind.INCONCLUSIVE),
                Step.server("(3) the herd, fresh", ctx -> herd(ctx, cows)),
                press("(3) at the unlock", presses[1], 0.0F, HERDSMAN),
                turnedOn("(3)", HERDSMAN, presses[1]),
                Step.untilServer("(3) the near cow is called to the player", ctx -> {
                    herd[0] = herdState(ctx, cows[0]);
                    return calledTo(ctx, cows[0]);
                }, HERD_TIMEOUT_TICKS, Verdict.Kind.FAIL, () -> herd[0]),
                Step.server("(3) the far cow is not", ctx -> check(!calledTo(ctx, cows[1]),
                        "(3) a cow " + FAR_COW + " blocks away, outside Radius, was sent to the player")),
                brush("(3) under the call", armadillo, true, 2),
                brush("(3) again under the call", armadillo, true, 2),
                Step.server("(3) still on", ctx -> check(ctx.mmo().getAbilityMode(HERDSMAN), "(3) the call ended "
                        + "before the brushes were scored; the length check below names how long it lasted")),
                lasts("(3)", HERDSMAN, presses[1], ticks, end),
                brush("(4) after the call", armadillo, false, 1),
                Step.server("away", Mobs::clear),
                Abilities.settle()));
    }
}
