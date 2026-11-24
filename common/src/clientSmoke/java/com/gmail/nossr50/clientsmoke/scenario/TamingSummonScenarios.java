package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.clientsmoke.scenario.mixin.ChatComponentProbeAccessor;
import com.gmail.nossr50.clientsmoke.scenario.mixin.TickSchedulerEntryProbeAccessor;
import com.gmail.nossr50.clientsmoke.scenario.mixin.TickSchedulerProbeAccessor;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.clientsmoke.ExpectedLocale;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.mc.CotwSummon;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.text.TextUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/**
 * Taming's Call of the Wild and Beast Lore (TODO.md §87.E6b). A summon is a real sneaking left-click on a block with the
 * summon item in hand ({@link Abilities#withShift} + {@link Actions#strike}); Beast Lore is a real swing with a bone.
 * Costs, caps and the lifespan are read from the loaded config.yml, the horse's bounds from advanced.yml, the unlock from
 * skillranks.yml; every chat line is read on the <b>client</b> ({@link ChatComponentProbeAccessor}), so it crossed the
 * connection, and compared with the locale filled from the creature's own numbers. Ruling 26: a summon pays no Taming
 * XP and moves no skill. Under the unhooked control mcMMO never hears the strike or the blow: every summon FAILs (no
 * animal comes) and Beast Lore's blow lands (measured on all four loaders, 26.3).
 */
final class TamingSummonScenarios {

    /** After a strike, how long a refused summon is watched for an animal or a chat line. */
    private static final int SETTLE_TICKS = 10;
    private static final int APPEAR_TICKS = 40;
    private static final int CHAT_TICKS = 40;
    /** Legacy's anti-autofire debounce is 150 ms of wall clock; a strike waits this long after the last one. */
    private static final long DEBOUNCE_WAIT_MS = 300L;
    private static final double SEARCH_RADIUS = 8.0D;
    private static final double HEALTH_TOLERANCE = 1e-4D;
    /** A horse summon's max health: legacy's 15 + random x 15. */
    private static final double HORSE_MIN_HEALTH = 15.0D;
    private static final double HORSE_MAX_HEALTH = 30.0D;
    private static final double WOLF_MAX_HEALTH = 20.0D;
    private static final int TIMEOUT_TICKS = 20 * 60 * 3;
    /** Remembered when a summon added no despawn task (memory holds no nulls). */
    private static final Object NO_TASK = new Object();

    private TamingSummonScenarios() {
    }

    static List<Scenario> all() {
        return List.of(callOfTheWild(), cap(), catAndHorse(), beastLore());
    }

    // --- config, restated -------------------------------------------------------------------------------------------

    static int unlock(SubSkillType subSkill) {
        return Anvils.unlockLevel(subSkill, 1);
    }

    static int cost(String section) {
        return McMMOMod.getGeneralConfig().getTamingCOTWCost(section);
    }

    private static int cap(String section) {
        return McMMOMod.getGeneralConfig().getTamingCOTWMaxAmount(section);
    }

    private static int lifespan(String section) {
        return McMMOMod.getGeneralConfig().getTamingCOTWLength(section);
    }

    /** The locale's message, as the client shows it: colour codes gone, in the player's language. */
    private static String plain(String key, Object... args) {
        return TextUtils.toText(LocaleLoader.getString(ExpectedLocale.current(), key, args)).getString();
    }

    // --- chat, read on the client -----------------------------------------------------------------------------------

    private static List<GuiMessage> messages(ScenarioContext ctx) {
        // The chat moved from Gui onto Gui.hud in 26.2 (javap 26.1 / 26.2 / 26.3).
        //? if >=26.2 {
        return ((ChatComponentProbeAccessor) ctx.minecraft().gui.hud.getChat()).mcmmoScenario$allMessages();
        //?} else {
        /*return ((ChatComponentProbeAccessor) ctx.minecraft().gui.getChat()).mcmmoScenario$allMessages();
        *///?}
    }

    /** Client: the newest chat message now, so a later read sees only what came after. */
    static Step markChat(String key) {
        return Step.client("mark the chat", ctx -> {
            final List<GuiMessage> all = messages(ctx);
            ctx.remember(key, new ChatMark(all.isEmpty() ? null : all.get(0)));
        });
    }

    private record ChatMark(GuiMessage newest) {
    }

    /** Client: every chat line after {@code key}'s mark, oldest first, as plain text. */
    static List<String> chatSince(ScenarioContext ctx, String key) {
        final GuiMessage mark = ctx.recall(key, ChatMark.class).newest();
        final List<String> lines = new ArrayList<>();
        for (GuiMessage message : messages(ctx)) {
            if (message == mark) {
                break;
            }
            lines.add(0, message.content().getString());
        }
        return lines;
    }

    /** Client: a line equal to {@code expectedKey}'s remembered text arrives after {@code mark}, else FAIL. */
    static Step chatArrives(String what, String mark, String expectedKey) {
        return Step.untilClient(what, ctx -> chatSince(ctx, mark).contains(ctx.recall(expectedKey, String.class)),
                CHAT_TICKS, Verdict.Kind.FAIL);
    }

    /** Client: no line after {@code mark} contains {@code fragmentKey}'s remembered text. */
    private static Step chatLacks(String what, String mark, String fragmentKey) {
        return Step.client(what, ctx -> {
            final String fragment = ctx.recall(fragmentKey, String.class);
            for (String line : chatSince(ctx, mark)) {
                check(!line.contains(fragment), what + ": the chat says \"" + line + "\"");
            }
        });
    }

    // --- the summon -------------------------------------------------------------------------------------------------

    /** The block the summoner left-clicks: beside where the summons appear, never under one. */
    private static BlockPos target(ScenarioContext ctx) {
        return ctx.at(2, 0, 0);
    }

    static void arena(ScenarioContext ctx) {
        ctx.remember("cotw.lastStrike", 0L);
        Mobs.clear(ctx);
        McMMOMod.getTransientEntityTracker().cleanupPlayer(ctx.player().getUUID());
        ctx.place(target(ctx), Blocks.DIRT.defaultBlockState());
    }

    private static <T extends Entity> List<T> near(ScenarioContext ctx, Class<T> type) {
        final AABB box = ctx.player().getBoundingBox().inflate(SEARCH_RADIUS);
        return ctx.level().getEntitiesOfClass(type, box, entity -> entity.isAlive());
    }

    /** Server: {@code count} of {@code item} in the main hand, and the client shown to hold them (INCONCLUSIVE if not). */
    static Step hold(String what, Item item, Function<ScenarioContext, Integer> count) {
        return Step.sequence(what, List.of(
                Step.server(what, ctx -> ctx.holdInMainHand(new ItemStack(item, count.apply(ctx)))),
                Step.untilClient(what + ": the client holds them", ctx -> ctx.minecraft().player != null
                        && ctx.minecraft().player.getMainHandItem().is(item)
                        && ctx.minecraft().player.getMainHandItem().getCount() == ctx.mainHand().getCount(), 40,
                        Verdict.Kind.INCONCLUSIVE)));
    }

    /** What the world held just before a strike: the animals of {@code type} near the player, the XP, the scheduler. */
    /** {@code tick}: the server's tick count before the strike, so a task's countdown since is known exactly. */
    private record Before(Set<UUID> animals, Map<PrimarySkillType, String> skills, Set<Object> tasks, int hand,
            int tick) {
    }

    private static Set<Object> schedulerEntries() {
        final TickSchedulerProbeAccessor scheduler = (TickSchedulerProbeAccessor) (Object) McMMOMod.getScheduler();
        final Set<Object> entries = Collections.newSetFromMap(new IdentityHashMap<>());
        entries.addAll(scheduler.mcmmoScenario$active());
        entries.addAll(scheduler.mcmmoScenario$pending());
        return entries;
    }

    /**
     * One sneaking left-click on {@link #target} with what is in hand, after the debounce: the world is remembered
     * under {@code key} first, and the chat marked under {@code key + ".chat"}.
     */
    static Step summon(String what, String key, Class<? extends Mob> type) {
        return Step.sequence(what, List.of(
                Step.untilServer(what + ": the summon debounce has passed", ctx -> System.currentTimeMillis()
                        - ctx.recall("cotw.lastStrike", Long.class) >= DEBOUNCE_WAIT_MS, 40, Verdict.Kind.INCONCLUSIVE),
                Step.server(what + ": before", ctx -> {
                    final Set<UUID> animals = new HashSet<>();
                    near(ctx, type).forEach(animal -> animals.add(animal.getUUID()));
                    ctx.remember(key, new Before(animals, ctx.skillSnapshot(), schedulerEntries(),
                            ctx.mainHand().getCount(), ctx.server().getTickCount()));
                }),
                markChat(key + ".chat"),
                Abilities.withShift(what + ": sneaking", Actions.strike(what + ": left-click the block",
                        TamingSummonScenarios::target, Direction.UP)),
                Step.server(what + ": struck", ctx -> ctx.remember("cotw.lastStrike", System.currentTimeMillis()))));
    }

    private static <T extends Mob> List<T> appeared(ScenarioContext ctx, String key, Class<T> type) {
        final Before before = ctx.recall(key, Before.class);
        final List<T> fresh = new ArrayList<>();
        for (T animal : near(ctx, type)) {
            if (!before.animals().contains(animal.getUUID())) {
                fresh.add(animal);
            }
        }
        return fresh;
    }

    /** Server: exactly one new {@code type} appeared after {@code key}'s strike (FAIL when none does in time). */
    static <T extends Mob> Step oneAppears(String what, String key, Class<T> type) {
        return Step.untilServer(what, ctx -> {
            final List<T> fresh = appeared(ctx, key, type);
            if (fresh.isEmpty()) {
                return false;
            }
            check(fresh.size() == 1, what + ": " + fresh.size() + " appeared, the config summons one");
            ctx.remember(key + ".animal", fresh.get(0));
            // Read in the tick the summon is first seen, before the despawn task counts down much further.
            ctx.remember(key + ".task", NO_TASK);
            for (Object entry : schedulerEntries()) {
                if (!ctx.recall(key, Before.class).tasks().contains(entry)) {
                    final Runnable task = ((TickSchedulerEntryProbeAccessor) entry).mcmmoScenario$task();
                    if (task.getClass().getName().startsWith(CotwSummon.class.getName())) {
                        ctx.remember(key + ".task", entry);
                    }
                }
            }
            return true;
        }, APPEAR_TICKS, Verdict.Kind.FAIL);
    }

    /** Server: after {@code key}'s strike nothing of {@code type} appeared and the hand holds what it held. */
    private static Step nothingSummoned(String what, String key, Class<? extends Mob> type) {
        return Step.sequence(what, List.of(
                Step.waitTicks(SETTLE_TICKS),
                Step.server(what, ctx -> {
                    check(appeared(ctx, key, type).isEmpty(), what + ": " + appeared(ctx, key, type).size()
                            + " appeared");
                    final int held = ctx.recall(key, Before.class).hand();
                    check(ctx.mainHand().getCount() == held, what + ": the hand holds " + ctx.mainHand().getCount()
                            + ", it held " + held + " (nothing is paid)");
                    noSkillMoved(ctx, key, what);
                })));
    }

    /** Ruling 26: a summon pays no Taming XP (and nothing else moves). */
    private static void noSkillMoved(ScenarioContext ctx, String key, String what) {
        final List<String> moved = ctx.movedSince(ctx.recall(key, Before.class).skills());
        check(moved.isEmpty(), what + ": skills moved: " + moved + " (a summon pays no XP, ruling 26)");
    }

    private static <T> T animal(ScenarioContext ctx, String key, Class<T> type) {
        return ctx.recall(key + ".animal", type);
    }

    /** Server: the summon is the player's, tame, grown, kept, named for the player and tracked. */
    private static void owned(ScenarioContext ctx, String key, Mob summon, String typeName) {
        check(Taming.ownedBy(summon, ctx.player()), key + ": the summon is not the player's");
        check(Taming.isTamed(summon), key + ": the summon is not tame");
        check(!summon.isBaby(), key + ": the summon is a baby");
        check(summon.isPersistenceRequired(), key + ": the summon would despawn with distance");
        check(McMMOMod.getTransientEntityTracker().isTransient(summon.getUUID()), key + ": mcMMO does not track it");
        final String name = plain("Taming.Summon.Name.Format", ctx.player().getName().getString(), typeName);
        check(summon.getCustomName() != null && name.equals(summon.getCustomName().getString()), key + ": named "
                + (summon.getCustomName() == null ? "nothing" : summon.getCustomName().getString()) + ", expected "
                + name);
    }

    /** Server: what the success line for {@code typeName} reads, remembered for the client. */
    private static Step expectSuccess(String key, String typeName, String section) {
        return Step.server("the success line", ctx -> ctx.remember(key + ".success", lifespan(section) > 0
                ? plain("Taming.Summon.COTW.Success.WithLifespan", typeName, String.valueOf(lifespan(section)))
                : plain("Taming.Summon.COTW.Success.WithoutLifespan", typeName)));
    }

    // --- the scenarios ----------------------------------------------------------------------------------------------

    /**
     * Below the unlock nothing comes and nothing is paid; at it one wolf, the player's, the bones paid, no XP, the
     * success line; its despawn task holds Summon_Length x 20 ticks, and when it fires the wolf is removed (not killed)
     * and the TimeExpired line comes.
     */
    static Scenario callOfTheWild() {
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena", TamingSummonScenarios::arena));
        steps.add(hold("the summon bones", Items.BONE, ctx -> cost("Wolf")));
        steps.add(Step.server("one level below Call of the Wild", ctx -> {
            ctx.setLevel(PrimarySkillType.TAMING, unlock(SubSkillType.TAMING_CALL_OF_THE_WILD) - 1);
            ctx.remember("cotw.success.fragment", plain("Taming.Summon.COTW.Success.WithLifespan", "Wolf",
                    String.valueOf(lifespan("Wolf"))));
        }));
        steps.add(summon("locked", "cotw.locked", Wolf.class));
        steps.add(nothingSummoned("locked: no wolf, no bones paid", "cotw.locked", Wolf.class));
        steps.add(chatLacks("locked: no summon line", "cotw.locked.chat", "cotw.success.fragment"));
        steps.add(Step.server("Call of the Wild's unlock",
                ctx -> ctx.setLevel(PrimarySkillType.TAMING, unlock(SubSkillType.TAMING_CALL_OF_THE_WILD))));
        steps.add(expectSuccess("cotw.wolf", "Wolf", "Wolf"));
        steps.add(summon("unlocked", "cotw.wolf", Wolf.class));
        steps.add(oneAppears("unlocked: one wolf", "cotw.wolf", Wolf.class));
        steps.add(Step.server("unlocked: the wolf, the bones, no XP", ctx -> {
            final Wolf wolf = animal(ctx, "cotw.wolf", Wolf.class);
            owned(ctx, "unlocked", wolf, "Wolf");
            check(Math.abs(wolf.getMaxHealth() - WOLF_MAX_HEALTH) < HEALTH_TOLERANCE
                    && Math.abs(wolf.getHealth() - WOLF_MAX_HEALTH) < HEALTH_TOLERANCE, "unlocked: the wolf has "
                    + wolf.getHealth() + " / " + wolf.getMaxHealth() + ", legacy's 20 / 20");
            check(ctx.mainHand().isEmpty(), "unlocked: " + ctx.mainHand().getCount() + " bones left of "
                    + cost("Wolf") + ", the cost");
            noSkillMoved(ctx, "cotw.wolf", "unlocked");
        }));
        steps.add(chatArrives("unlocked: the success line", "cotw.wolf.chat", "cotw.wolf.success"));
        // Marked before the task is moved: the TimeExpired line can reach the client before a later client step runs.
        steps.add(markChat("cotw.expired.chat"));
        steps.add(Step.server("the lifespan: Summon_Length x 20 ticks, then moved to the next tick", ctx -> {
            final Object entry = ctx.recall("cotw.wolf.task", Object.class);
            require(entry != NO_TASK, "the summon scheduled no despawn task");
            final long due = lifespan("Wolf") * 20L;
            final long left = ((TickSchedulerEntryProbeAccessor) entry).mcmmoScenario$remaining();
            // The task counts down once per server tick from the summon, which came after the strike's "before".
            final long elapsed = ctx.server().getTickCount() - ctx.recall("cotw.wolf", Before.class).tick();
            check(left <= due && left >= due - elapsed, "the despawn task has " + left + " ticks left, " + elapsed
                    + " ticks after the strike; expected " + due + " (Summon_Length " + lifespan("Wolf") + " s) less "
                    + "at most those");
            ctx.note("the wolf's despawn task: " + left + " of " + due + " ticks left, " + elapsed + " ticks after the "
                    + "strike");
            ((TickSchedulerEntryProbeAccessor) entry).mcmmoScenario$setRemaining(1L);
            ctx.remember("cotw.expired", plain("Taming.Summon.COTW.TimeExpired", "Wolf"));
        }));
        steps.add(Step.untilServer("the time is up: the wolf is removed", ctx -> animal(ctx, "cotw.wolf", Wolf.class)
                .isRemoved(), APPEAR_TICKS, Verdict.Kind.FAIL));
        steps.add(Step.server("removed, not killed, and forgotten", ctx -> {
            final Wolf wolf = animal(ctx, "cotw.wolf", Wolf.class);
            check(wolf.getRemovalReason() == Entity.RemovalReason.DISCARDED, "the wolf left as "
                    + wolf.getRemovalReason() + ", not DISCARDED (a death drops loot)");
            check(!McMMOMod.getTransientEntityTracker().isTransient(wolf.getUUID()), "mcMMO still tracks it");
        }));
        steps.add(chatArrives("the TimeExpired line", "cotw.expired.chat", "cotw.expired"));
        return new Scenario("taming.call_of_the_wild", "under the control no strike reaches mcMMO", TIMEOUT_TICKS,
                steps);
    }

    /**
     * Per_Player_Limit wolves at most: two summons bring two and pay twice; a third says Limit, brings none, pays
     * nothing; a stack one short says NeedMoreItems with the difference and pays nothing.
     */
    static Scenario cap() {
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena", TamingSummonScenarios::arena));
        steps.add(Step.server("Call of the Wild's unlock", ctx -> {
            ctx.setLevel(PrimarySkillType.TAMING, unlock(SubSkillType.TAMING_CALL_OF_THE_WILD));
            require(cap("Wolf") >= 1, "Per_Player_Limit for wolves is " + cap("Wolf"));
            ctx.remember("cap.limit.n", cap("Wolf"));
        }));
        steps.add(hold("bones for every summon and one more", Items.BONE, ctx -> cost("Wolf") * (cap("Wolf") + 1)));
        steps.add(Step.repeat("summon up to the cap", 10, () -> Step.sequence("one summon", List.of(
                summon("a summon under the cap", "cap.one", Wolf.class),
                oneAppears("a summon under the cap: one wolf", "cap.one", Wolf.class),
                Step.server("a summon under the cap: no XP", ctx -> {
                    noSkillMoved(ctx, "cap.one", "under the cap");
                    ctx.remember("cap.wolves", near(ctx, Wolf.class).size());
                }))),
                ctx -> ctx.recallInt("cap.wolves") >= ctx.recallInt("cap.limit.n"), "the cap was never reached"));
        steps.add(Step.server("at the cap", ctx -> {
            check(near(ctx, Wolf.class).size() == cap("Wolf"), near(ctx, Wolf.class).size() + " wolves, the cap is "
                    + cap("Wolf"));
            check(ctx.mainHand().getCount() == cost("Wolf"), ctx.mainHand().getCount() + " bones left, expected "
                    + cost("Wolf") + " (each summon paid once)");
            ctx.remember("cap.limit", plain("Taming.Summon.COTW.Limit", String.valueOf(cap("Wolf")), "Wolf"));
        }));
        steps.add(summon("one past the cap", "cap.over", Wolf.class));
        steps.add(nothingSummoned("one past the cap: no wolf, nothing paid", "cap.over", Wolf.class));
        steps.add(Step.server("one past the cap: the bones kept", ctx -> check(ctx.mainHand().getCount() == cost("Wolf"),
                "past the cap the hand holds " + ctx.mainHand().getCount() + ", expected " + cost("Wolf"))));
        steps.add(chatArrives("one past the cap: the Limit line", "cap.over.chat", "cap.limit"));
        steps.add(Step.server("lose the wolves", ctx -> {
            McMMOMod.getTransientEntityTracker().cleanupPlayer(ctx.player().getUUID());
            ctx.remember("cap.short.line", plain("Taming.Summon.COTW.NeedMoreItems", "1",
                    new ItemStack(Items.BONE).getHoverName().getString()));
        }));
        steps.add(hold("one bone short", Items.BONE, ctx -> cost("Wolf") - 1));
        steps.add(summon("one bone short", "cap.short", Wolf.class));
        steps.add(nothingSummoned("one bone short: no wolf, nothing paid", "cap.short", Wolf.class));
        steps.add(Step.server("one bone short: the bones kept", ctx -> check(ctx.mainHand().getCount()
                == cost("Wolf") - 1, "one short, the hand holds " + ctx.mainHand().getCount())));
        steps.add(chatArrives("one bone short: the NeedMoreItems line", "cap.short.chat", "cap.short.line"));
        return new Scenario("taming.call_of_the_wild.cap", "under the control no strike reaches mcMMO", TIMEOUT_TICKS,
                steps);
    }

    /** Cod brings a cat (its own cap), apples a horse with legacy's random health and the configured jump band. */
    static Scenario catAndHorse() {
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena", TamingSummonScenarios::arena));
        steps.add(Step.server("Call of the Wild's unlock", ctx -> {
            ctx.setLevel(PrimarySkillType.TAMING, unlock(SubSkillType.TAMING_CALL_OF_THE_WILD));
            require(cap("Ocelot") == 1, "Per_Player_Limit for cats is " + cap("Ocelot") + "; this scenario summons one");
        }));
        steps.add(hold("the summon cod", Items.COD, ctx -> cost("Ocelot")));
        steps.add(expectSuccess("cotw.cat", "Cat", "Ocelot"));
        steps.add(summon("cod", "cotw.cat", Cat.class));
        steps.add(oneAppears("cod: one cat", "cotw.cat", Cat.class));
        steps.add(Step.server("cod: the cat, the cod, no XP", ctx -> {
            owned(ctx, "cod", animal(ctx, "cotw.cat", Cat.class), "Cat");
            check(ctx.mainHand().isEmpty(), "cod: " + ctx.mainHand().getCount() + " cod left");
            noSkillMoved(ctx, "cotw.cat", "cod");
            ctx.remember("cotw.cat.limit", plain("Taming.Summon.COTW.Limit", String.valueOf(cap("Ocelot")), "Cat"));
        }));
        steps.add(chatArrives("cod: the success line", "cotw.cat.chat", "cotw.cat.success"));
        steps.add(hold("cod again", Items.COD, ctx -> cost("Ocelot")));
        steps.add(summon("cod at the cap", "cotw.cat2", Cat.class));
        steps.add(nothingSummoned("cod at the cap: no cat, nothing paid", "cotw.cat2", Cat.class));
        steps.add(chatArrives("cod at the cap: the Limit line", "cotw.cat2.chat", "cotw.cat.limit"));
        steps.add(hold("the summon apples", Items.APPLE, ctx -> cost("Horse")));
        steps.add(expectSuccess("cotw.horse", "Horse", "Horse"));
        steps.add(summon("apples", "cotw.horse", Horse.class));
        steps.add(oneAppears("apples: one horse", "cotw.horse", Horse.class));
        steps.add(Step.server("apples: the horse, its health and jump, no XP", ctx -> {
            final Horse horse = animal(ctx, "cotw.horse", Horse.class);
            owned(ctx, "apples", horse, "Horse");
            check(horse.getMaxHealth() >= HORSE_MIN_HEALTH && horse.getMaxHealth() <= HORSE_MAX_HEALTH,
                    "apples: the horse's max health is " + horse.getMaxHealth() + ", legacy's 15 + random x 15");
            check(Math.abs(horse.getHealth() - horse.getMaxHealth()) < HEALTH_TOLERANCE, "apples: the horse is at "
                    + horse.getHealth() + " of " + horse.getMaxHealth());
            final double jump = horse.getAttributeBaseValue(Attributes.JUMP_STRENGTH);
            final double min = McMMOMod.getAdvancedConfig().getMinHorseJumpStrength();
            final double max = McMMOMod.getAdvancedConfig().getMaxHorseJumpStrength();
            check(jump >= min - HEALTH_TOLERANCE && jump <= max + HEALTH_TOLERANCE, "apples: jump strength " + jump
                    + ", advanced.yml's band is [" + min + ", " + max + "]");
            check(ctx.mainHand().isEmpty(), "apples: " + ctx.mainHand().getCount() + " apples left");
            noSkillMoved(ctx, "cotw.horse", "apples");
            ctx.note(String.format("the horse: %.2f health, jump %.4f", horse.getMaxHealth(), jump));
        }));
        steps.add(chatArrives("apples: the success line", "cotw.horse.chat", "cotw.horse.success"));
        return new Scenario("taming.call_of_the_wild.cat_horse", "under the control no strike reaches mcMMO",
                TIMEOUT_TICKS, steps);
    }

    // --- Beast Lore -------------------------------------------------------------------------------------------------

    /** The wiki's jump height for a raw jump strength, restated (minecraft.wiki/w/Horse#Jump_strength). */
    private static double jumpBlocks(double strength) {
        return -0.1817584952D * Math.pow(strength, 3) + 3.689713992D * Math.pow(strength, 2)
                + 2.128599134D * strength - 0.343930367D;
    }

    private static LivingEntity creature(ScenarioContext ctx, String path) {
        Mobs.clear(ctx);
        final LivingEntity living = Mobs.spawnAt(ctx, Mobs.type(path), EntitySpawnReason.NATURAL, -1.0D);
        ctx.remember("lore.target", living);
        return living;
    }

    private static LivingEntity inspected(ScenarioContext ctx) {
        return ctx.recall("lore.target", LivingEntity.class);
    }

    /**
     * A swing at the target that mcMMO may cancel: a full charge first, then one attack packet; done when the
     * {@code allowDamage} forward moved or the target lost health (INCONCLUSIVE when neither shows the swing arrived).
     */
    private static Step inspect(String what) {
        final int[] charged = new int[1];
        final int[] id = new int[1];
        final int[] damages = new int[1];
        return Step.sequence(what, List.of(
                Step.untilServer(what + ": a full charge, the target out of its hurt frames", ctx -> {
                    final LivingEntity living = inspected(ctx);
                    id[0] = living.getId();
                    ctx.remember("lore.before", living.getHealth());
                    final boolean ready = ctx.player().getAttackStrengthScale(0.5F) >= 1.0F && living.hurtTime == 0;
                    charged[0] = ready ? charged[0] + 1 : 0;
                    return charged[0] >= 3;
                }, 100, Verdict.Kind.INCONCLUSIVE),
                Step.client(what + ": swing", ctx -> {
                    damages[0] = ctx.forwards("allowDamage");
                    ctx.minecraft().getConnection().send(new ServerboundAttackPacket(id[0]));
                }),
                Step.untilServer(what + ": the swing reached the server", ctx -> ctx.forwards("allowDamage")
                        > damages[0] || inspected(ctx).hurtTime > 0, 100, Verdict.Kind.INCONCLUSIVE),
                Step.waitTicks(2)));
    }

    /** Server: the Beast Lore readout this creature should get, piece by piece, remembered for the client. */
    private static void expectLore(ScenarioContext ctx, LivingEntity creature, boolean owned) {
        ctx.remember("lore.header", plain("Combat.BeastLore"));
        ctx.remember("lore.health", plain("Combat.BeastLoreHealth", creature.getHealth(), creature.getMaxHealth()));
        ctx.remember("lore.owner", plain("Combat.BeastLoreOwner", ctx.player().getName().getString()));
        // The owner line's text before the name: present only when the creature has an owner.
        final String ownerTemplate = plain("Combat.BeastLoreOwner", "\u0001");
        ctx.remember("lore.ownerPrefix", ownerTemplate.substring(0, ownerTemplate.indexOf('\u0001')));
        if (creature instanceof AbstractHorse horse) {
            ctx.remember("lore.speed", plain("Combat.BeastLoreHorseSpeed",
                    horse.getAttributeValue(Attributes.MOVEMENT_SPEED) * 43));
            ctx.remember("lore.jump", plain("Combat.BeastLoreHorseJumpStrength",
                    jumpBlocks(horse.getAttributeValue(Attributes.JUMP_STRENGTH))));
        }
        ctx.remember("lore.owned", owned);
        ctx.remember("lore.horse", creature instanceof AbstractHorse);
    }

    /** Client: the one readout after {@code mark}: header, owner (or none), health, and a horse's speed and jump. */
    private static Step loreArrives(String what, String mark) {
        return Step.untilClient(what, ctx -> {
            final String header = ctx.recall("lore.header", String.class);
            for (String line : chatSince(ctx, mark)) {
                if (!line.contains(header)) {
                    continue;
                }
                check(line.contains(ctx.recall("lore.health", String.class)), what + ": \"" + line
                        + "\" lacks \"" + ctx.recall("lore.health", String.class) + "\"");
                final boolean owned = ctx.recall("lore.owned", Boolean.class);
                check(owned ? line.contains(ctx.recall("lore.owner", String.class))
                        : !line.contains(ctx.recall("lore.ownerPrefix", String.class)), what + ": \"" + line
                        + "\" " + (owned ? "lacks the owner" : "names an owner for a wild creature"));
                if (ctx.recall("lore.horse", Boolean.class)) {
                    for (String part : List.of("lore.speed", "lore.jump")) {
                        check(line.contains(ctx.recall(part, String.class)), what + ": \"" + line + "\" lacks \""
                                + ctx.recall(part, String.class) + "\"");
                    }
                }
                ctx.note(what + ": \"" + line.replace('\n', '|') + "\"");
                return true;
            }
            return false;
        }, CHAT_TICKS, Verdict.Kind.FAIL);
    }

    private static Step noLore(String what, String mark) {
        return Step.sequence(what, List.of(
                Step.server(what + ": the header", ctx -> ctx.remember("lore.header", plain("Combat.BeastLore"))),
                Step.waitTicks(SETTLE_TICKS),
                chatLacks(what, mark, "lore.header")));
    }

    /**
     * A landed blow is read from {@code hurtTime}, which every hit that lands sets, never from health alone: vanilla
     * heals a horse by 1 at random, 1 tick in 900 ({@code AbstractHorse.aiStep}, javap 26.2), and one such heal during
     * the swing read a cancelled blow as health 52 -> 53 on fabric-26.2 (grid run 1).
     */
    private static Step tookTheBlow(String what) {
        return Step.server(what, ctx -> check(inspected(ctx).hurtTime > 0, what + ": no hurt frames, health "
                + ctx.recallFloat("lore.before") + " -> " + inspected(ctx).getHealth()));
    }

    private static Step unharmed(String what) {
        return Step.server(what, ctx -> check(inspected(ctx).hurtTime == 0
                && inspected(ctx).getHealth() >= ctx.recallFloat("lore.before") - HEALTH_TOLERANCE, what + ": hurt time "
                + inspected(ctx).hurtTime + ", health " + ctx.recallFloat("lore.before") + " -> "
                + inspected(ctx).getHealth() + " (Beast Lore cancels the blow)"));
    }

    /**
     * A bone, not crouching: below the unlock the player's own horse takes the blow and nothing is read; at the unlock
     * the blow is cancelled and the readout names the owner, the health, the speed and the jump; a wild wolf reads with
     * no owner; a cow (no owner possible) takes the blow and reads nothing.
     */
    static Scenario beastLore() {
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena", ctx -> {
            CombatScenarios.arena(ctx);
            final LivingEntity living = creature(ctx, "horse");
            require(living instanceof AbstractHorse, "a horse is not an AbstractHorse here");
            final AbstractHorse horse = (AbstractHorse) living;
            horse.setTamed(true);
            horse.setOwner(ctx.player());
            require(Taming.ownedBy(horse, ctx.player()), "the horse is not the player's");
            ctx.setLevel(PrimarySkillType.TAMING, unlock(SubSkillType.TAMING_BEAST_LORE) - 1);
        }));
        steps.add(hold("a bone", Items.BONE, ctx -> 1));
        steps.add(markChat("lore.locked.chat"));
        steps.add(inspect("locked, the player's horse"));
        steps.add(tookTheBlow("locked: the horse took the blow"));
        steps.add(noLore("locked: no readout", "lore.locked.chat"));
        steps.add(Step.server("Beast Lore's unlock", ctx -> {
            ctx.setLevel(PrimarySkillType.TAMING, unlock(SubSkillType.TAMING_BEAST_LORE));
            expectLore(ctx, inspected(ctx), true);
        }));
        steps.add(markChat("lore.horse.chat"));
        steps.add(inspect("unlocked, the player's horse"));
        steps.add(unharmed("unlocked: the horse"));
        steps.add(loreArrives("unlocked: the horse's readout", "lore.horse.chat"));
        steps.add(Step.server("a wild wolf", ctx -> {
            final LivingEntity wolf = creature(ctx, "wolf");
            require(wolf instanceof Wolf w && !w.isTame(), "the wolf is not wild");
            expectLore(ctx, wolf, false);
        }));
        steps.add(markChat("lore.wolf.chat"));
        steps.add(inspect("unlocked, a wild wolf"));
        steps.add(unharmed("unlocked: the wild wolf"));
        steps.add(loreArrives("unlocked: the wild wolf's readout", "lore.wolf.chat"));
        steps.add(Step.server("a cow", ctx -> creature(ctx, "cow")));
        steps.add(markChat("lore.cow.chat"));
        steps.add(inspect("unlocked, a cow"));
        steps.add(tookTheBlow("unlocked: the cow took the blow"));
        steps.add(noLore("unlocked: no readout for a cow", "lore.cow.chat"));
        return new Scenario("taming.beast_lore", "under the control the blow lands and nothing is read", TIMEOUT_TICKS,
                steps);
    }
}
