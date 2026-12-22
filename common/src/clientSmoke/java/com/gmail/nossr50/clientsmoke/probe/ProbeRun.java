package com.gmail.nossr50.clientsmoke.probe;

import com.gmail.nossr50.datatypes.mobs.MobOrigin;
import com.gmail.nossr50.datatypes.skills.subskills.taming.CallOfTheWildType;
import com.gmail.nossr50.loader.EntityData;
import com.gmail.nossr50.mc.CotwSummon;
import com.gmail.nossr50.mc.McMMOMod;
import com.mojang.authlib.GameProfile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
//? if >=26.4 {
/*import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.ParseContext;
*///?}
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
//? if >=26.2 {
import net.minecraft.world.entity.EntityTypes;
//?}
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The forward probe's sequence, written as gate 6's stand-in on the loaders with no carpet (TODO.md 85.G M13; shared
 * by 85.H ruling 9): one step per server tick at most, each read against the {@link ProbeRecorder} counts taken just before
 * it acted, so a step passes only on what it caused. A step waits until every count it expects has risen or its
 * timeout runs out, then is graded. Everything here runs on the server thread. Loader-free: each loader's probe mod
 * feeds it the server's lifecycle, hands it a fake player through {@link Loader}, and asks it whether to cancel the
 * two events the cancel steps need ({@link #cancelInteract}, {@link #cancelArrow}).
 *
 * <p>Two phases (TODO.md 85.H M22b): {@link Phase#STAMP}, the default, runs the forward steps and stamps both
 * {@link EntityData} markers on a pig; boot-check then stops the server and boots the SAME world with
 * {@code -Dmcmmo.forwardProbe.phase=verify}, and {@link Phase#VERIFY} reads them back. That is the only check that
 * the loader's storage writes the markers into the save, rather than holding them in memory for one session. The same
 * two boots check the converse for a Call of the Wild summon (TODO.md §87.E6b): one tracked in STAMP, for an owner no
 * logout ever reaches, must be gone from the save in VERIFY while a plain persistent wolf beside it loads.
 *
 * <p>Two scopes (TODO.md 85.R-am M26, ruling 3): {@link Scope#FORWARD} (NeoForge, Forge) runs the forward steps and
 * the persistence step; {@link Scope#PERSISTENCE} ({@link #persistenceOnly}, Fabric and Quilt) runs the persistence
 * step only, because Fabric's forward paths are driven by a real player elsewhere: gate 6 (carpet) until TODO.md
 * §87.F, gate 15 (the real client's scenarios) since. The verdict names the scope.
 *
 * <p>NOT covered, stated rather than hidden: {@code playerJoin}, {@code playerDisconnect} and {@code afterRespawn}
 * (a fake player never logs in; the real client check covers join), and every client-side fire.
 */
public final class ProbeRun {

    /** The probe mods' logger: boot-check reads its lines. */
    public static final Logger LOGGER = LoggerFactory.getLogger("mcmmo_gametest");

    /** Which phase this boot runs: absent = {@code stamp}; boot-check's second boot passes {@code verify}. */
    public static final String PHASE_PROPERTY = "mcmmo.forwardProbe.phase";

    /** The probe's site: high above a superflat spawn, in chunks it forceloads. */
    private static final BlockPos ORIGIN = new BlockPos(0, 100, 0);
    private static final BlockPos LAVA_SITE = new BlockPos(24, 100, 8);
    private static final String CANCEL_TAG = "mcmmo_probe_cancel";
    /** The persistence pigs, at fixed UUIDs so the verify boot can find them, inside the forceloaded chunks. */
    private static final UUID MARKED = UUID.fromString("6d636d6d-6f00-4000-8000-6d61726b6564");
    private static final UUID CONTROL = UUID.fromString("6d636d6d-6f00-4000-8000-636f6e74726f");
    private static final UUID BREEDER = UUID.fromString("6d636d6d-6f00-4000-8000-627265656472");
    private static final BlockPos PERSIST_SITE = ORIGIN.offset(16, 0, 0);
    /** A value no spawn could stamp on these pigs: they are created NATURAL, which mcMMO leaves unmarked. */
    private static final String STAMPED_ORIGIN = MobOrigin.SPAWNER.storageKey();
    /**
     * The Call of the Wild wolves (TODO.md §87.E6b, E6b-M3): one registered as a summon of {@link #SUMMONER}, a player who
     * never logs in, so no logout ever cleans it up; one plain persistent wolf as the control that the save loaded.
     */
    private static final UUID SUMMON = UUID.fromString("6d636d6d-6f00-4000-8000-73756d6d6f6e");
    private static final UUID CONTROL_WOLF = UUID.fromString("6d636d6d-6f00-4000-8000-776f6c66636f");
    private static final UUID SUMMONER = UUID.fromString("6d636d6d-6f00-4000-8000-6f776e657221");
    // The vanilla entity types moved from EntityType to EntityTypes in 26.2.
    //? if >=26.2 {
    private static final EntityType<?> PIG = EntityTypes.PIG;
    private static final EntityType<?> SHEEP = EntityTypes.SHEEP;
    private static final EntityType<?> MOOSHROOM = EntityTypes.MOOSHROOM;
    private static final EntityType<?> WOLF = EntityTypes.WOLF;
    //?} else {
    /*private static final EntityType<?> PIG = EntityType.PIG;
    private static final EntityType<?> SHEEP = EntityType.SHEEP;
    private static final EntityType<?> MOOSHROOM = EntityType.MOOSHROOM;
    private static final EntityType<?> WOLF = EntityType.WOLF;
    *///?}
    /** Ticks after ServerStarted before the first step: the forceloaded chunks reach full status. */
    private static final int SETTLE_TICKS = 40;

    private final Path verdictFile;
    private final Scope scope;
    /** {@code null} in {@link Scope#PERSISTENCE}: no step there uses a player, so none is made. */
    private final Loader loader;
    private final List<Step> steps = new ArrayList<>();
    private final List<String> passed = new ArrayList<>();
    private final List<String> failed = new ArrayList<>();

    private Ctx ctx;
    private boolean finished;
    private int settle = SETTLE_TICKS;
    private int index;
    private Step current;
    private Map<String, Integer> before;
    private int waited;
    private boolean cancelNextArrow;

    /** {@code phase} is the {@link #PHASE_PROPERTY} value; an unknown one is a failed run, never a quiet STAMP. */
    public ProbeRun(Path verdictFile, String phase, Loader loader) {
        this(verdictFile, phase, Scope.FORWARD, Objects.requireNonNull(loader, "loader"));
    }

    /** The persistence step and the lifecycle checks only, with no fake player: Fabric's and Quilt's probe. */
    public static ProbeRun persistenceOnly(Path verdictFile, String phase) {
        return new ProbeRun(verdictFile, phase, Scope.PERSISTENCE, null);
    }

    private ProbeRun(Path verdictFile, String phase, Scope scope, Loader loader) {
        this.verdictFile = verdictFile;
        this.scope = scope;
        this.loader = loader;
        final Phase parsed = Phase.parse(phase);
        if (parsed == null) {
            LOGGER.error("mcMMO forward probe: ABORTED, unknown -D{}={} (stamp or verify)", PHASE_PROPERTY, phase);
            failed.add("setup: unknown phase '" + phase + "'");
            finished = true;
            return;
        }
        if (parsed == Phase.VERIFY) {
            defineVerifySteps();
        } else {
            if (scope == Scope.FORWARD) {
                defineSteps();
            }
            defineStampSteps();
        }
        LOGGER.info("mcMMO forward probe: phase {}, scope {}", parsed, scope);
    }

    // --- the steps -----------------------------------------------------------------------------------------------

    private void defineSteps() {
        // The loader's break mixin (NeoForge's or Forge's): BEFORE before anything changes, AFTER at the removal.
        steps.add(new Step("blockBreak", 5, List.of("beforeBlockBreak", "afterBlockBreak"), List.of(), c -> {
            final BlockPos pos = ORIGIN.offset(2, 0, 0);
            c.level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
            c.last = c.player.gameMode.destroyBlock(pos);
        }, List.of(
                new Extra("destroyBlock returned true", c -> Boolean.TRUE.equals(c.last)),
                new Extra("the block is gone", c -> c.level.getBlockState(ORIGIN.offset(2, 0, 0)).isAir()))));

        // The attack-block forward (LeftClickBlock, Action.START), fired at the head of handleBlockBreakAction.
        steps.add(new Step("attackBlock", 5, List.of("attackBlock"), List.of(), c -> {
            final BlockPos pos = ORIGIN.offset(3, 0, 0);
            c.level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
            c.player.gameMode.handleBlockBreakAction(pos, ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK,
                    Direction.UP, c.level.getMaxY(), 0);
        }, List.of()));

        // The use-block forward (RightClickBlock), fired in useItemOn.
        steps.add(new Step("useBlock", 5, List.of("useBlock"), List.of(), c -> {
            final BlockPos pos = ORIGIN.offset(4, 0, 0);
            c.level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
            final ItemStack stick = hold(c, new ItemStack(Items.STICK));
            c.player.gameMode.useItemOn(c.player, c.level, stick, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        }, List.of()));

        // The use-item forward (RightClickItem), fired in useItem.
        steps.add(new Step("useItem", 5, List.of("useItem"), List.of(), c -> {
            final ItemStack stick = hold(c, new ItemStack(Items.STICK));
            c.player.gameMode.useItem(c.player, c.level, stick, InteractionHand.MAIN_HAND);
        }, List.of()));

        // The use-entity forward, fired in Player.interactOn, and the loader's PlayerEntityInteract copy's HEAD and
        // RETURN.
        steps.add(new Step("useEntity", 5,
                List.of("useEntity", "husbandry.beginPlayerInteraction", "husbandry.endPlayerInteraction"), List.of(),
                c -> {
                    hold(c, new ItemStack(Items.STICK));
                    final Entity pig = spawn(c, PIG, ORIGIN.offset(6, 0, 0));
                    c.player.interactOn(pig, InteractionHand.MAIN_HAND, pig.position());
                }, List.of()));

        // 🔑 The copy's reason to exist: the loader's fifth exit, its interact event's cancel, must clear too
        // (allow = 5).
        // The cancel is taken at HIGHEST, so mcMMO's own forward must NOT fire here: that proves the path was taken.
        steps.add(new Step("useEntityCancelled", 5,
                List.of("probe.cancelInteract", "husbandry.beginPlayerInteraction", "husbandry.endPlayerInteraction"),
                List.of("useEntity"), c -> {
                    hold(c, new ItemStack(Items.STICK));
                    final Entity pig = spawn(c, PIG, ORIGIN.offset(8, 0, 0));
                    pig.addTag(CANCEL_TAG);
                    c.player.interactOn(pig, InteractionHand.MAIN_HAND, pig.position());
                }, List.of()));

        // A sheep is sheared by ShearsItem.interactLivingEntity on NeoForge and Forge 62 - 64, and by its own
        // mobInteract on Forge 65 / 66.
        steps.add(new Step("shearSheep", 5, List.of("husbandry.onShearToolDamaged.sheep"), List.of(), c -> {
            hold(c, new ItemStack(Items.SHEARS));
            final Entity sheep = spawn(c, SHEEP, ORIGIN.offset(10, 0, 0));
            c.entities.put("sheep", sheep);
            c.player.interactOn(sheep, InteractionHand.MAIN_HAND, sheep.position());
        }, List.of(new Extra("the sheep is sheared", c -> ((Sheep) c.entities.get("sheep")).isSheared()))));

        // A mooshroom shears in its own mobInteract on NeoForge and Forge 65 / 66, by ShearsItem on Forge 62 - 64.
        steps.add(new Step("shearMooshroom", 5, List.of("husbandry.onShearToolDamaged.mooshroom"), List.of(), c -> {
            hold(c, new ItemStack(Items.SHEARS));
            final Entity mooshroom = spawn(c, MOOSHROOM, ORIGIN.offset(12, 0, 0));
            c.player.interactOn(mooshroom, InteractionHand.MAIN_HAND, mooshroom.position());
        }, List.of()));

        // The loader's bow copy: HEAD captures the force, RETURN clears it.
        steps.add(new Step("bow", 5, List.of("archery.beginBowShot", "archery.endBowShot"), List.of(),
                c -> c.last = releaseBow(c), List.of(new Extra("the bow fired", c -> Boolean.TRUE.equals(c.last)))));

        // 🔑 The loader's fifth exit, the ArrowLooseEvent cancel (`if (timeHeld < 0) return false;`), must clear too.
        steps.add(new Step("bowCancelled", 5,
                List.of("probe.cancelArrow", "archery.beginBowShot", "archery.endBowShot"), List.of(), c -> {
                    cancelNextArrow = true;
                    c.last = releaseBow(c);
                }, List.of(new Extra("the cancelled bow did not fire", c -> Boolean.FALSE.equals(c.last)))));

        // The damage veto, in hurtServer (NeoForge: LivingIncomingDamageEvent; Forge: its allow-damage mixin).
        steps.add(new Step("damage", 5, List.of("allowDamage"), List.of(), c -> {
            final LivingEntity victim = (LivingEntity) spawn(c, PIG, ORIGIN.offset(14, 0, 0));
            c.entities.put("victim", victim);
            victim.hurtServer(c.level, c.level.damageSources().playerAttack(c.player), 1.0F);
        }, List.of()));

        // LivingDeathEvent, at the top of die().
        steps.add(new Step("death", 5, List.of("afterDeath"), List.of(),
                c -> c.entities.get("victim").kill(c.level),
                List.of(new Extra("the victim is dead", c -> !c.entities.get("victim").isAlive()))));

        // The Lava mixin (common's, or the loader's copy): lava above a water source flows down into it and makes
        // stone, through the loader's spreadTo. Lava ticks every 30 game ticks in the overworld.
        steps.add(new Step("lavaStone", 200, List.of("blockUtils.markLavaFormed"), List.of(), c -> {
            c.level.setBlock(LAVA_SITE, Blocks.WATER.defaultBlockState(), 3);
            c.level.setBlock(LAVA_SITE.above(), Blocks.LAVA.defaultBlockState(), 3);
        }, List.of(new Extra("stone formed in the water",
                c -> c.level.getBlockState(LAVA_SITE).is(Blocks.STONE)))));

        // OnDatapackSyncEvent with no player, once per successful /reload.
        steps.add(new Step("reload", 600, List.of("endDataPackReload"), List.of(),
                c -> c.server.getCommands().performPrefixedCommand(c.server.createCommandSourceStack(), "reload"),
                List.of()));

        // RegisterCommandsEvent: the tree mcMMO registered is the one the server dispatches from.
        //? if >=26.4 {
        /*// 26.4's Commands keeps its dispatcher behind ParseBox / SuggestionBox, with no getter (javap): the server's own
        // parse box resolving the literal is the same question. Both literals execute bare, so unpack() throws only when
        // the node is missing; the converse extra keeps the check from passing on a parse box that accepts anything.
        steps.add(new Step("commandTree", 1, List.of(), List.of(), c -> { }, List.of(
                new Extra("/mcmmo is in the dispatcher", c -> dispatches(c.server, "mcmmo")),
                new Extra("/mcstats is in the dispatcher", c -> dispatches(c.server, "mcstats")),
                new Extra("an unregistered command is not", c -> !dispatches(c.server, "mcmmo_probe_no_such_command")))));
    }

    private static boolean dispatches(MinecraftServer server, String command) {
        try {
            server.getCommands().parseBox().parse(command, ParseContext.of(server.createCommandSourceStack())).unpack();
            return true;
        } catch (CommandSyntaxException e) {
            return false;
        }
    }
    *///?} else {
        steps.add(new Step("commandTree", 1, List.of(), List.of(), c -> { }, List.of(
                new Extra("/mcmmo is in the dispatcher",
                        c -> c.server.getCommands().getDispatcher().getRoot().getChild("mcmmo") != null),
                new Extra("/mcstats is in the dispatcher",
                        c -> c.server.getCommands().getDispatcher().getRoot().getChild("mcstats") != null))));
    }
    //?}

    // --- persistence (M22b): STAMP writes both markers, VERIFY reads them after a restart ---------------------------

    private void defineStampSteps() {
        // The same-boot read-back isolates a VERIFY failure to the save itself.
        steps.add(new Step("persistStamp", 5, List.of(), List.of(), c -> {
            final Entity marked = spawn(c, PIG, PERSIST_SITE, EntitySpawnReason.NATURAL, MARKED);
            spawn(c, PIG, PERSIST_SITE.offset(2, 0, 0), EntitySpawnReason.NATURAL, CONTROL);
            data().setBredBy(marked, BREEDER);
            data().setMobOrigin(marked, STAMPED_ORIGIN);
        }, List.of(
                new Extra("the marked pig's origin reads back",
                        c -> STAMPED_ORIGIN.equals(data().mobOrigin(entity(c, MARKED)))),
                // removeBredBy is the only read the seam has, so the marker is put back for the save.
                new Extra("the marked pig's breeder reads back", c -> {
                    final Entity marked = entity(c, MARKED);
                    final UUID breeder = data().removeBredBy(marked);
                    data().setBredBy(marked, BREEDER);
                    return BREEDER.equals(breeder);
                }),
                new Extra("the control pig has no origin", c -> data().mobOrigin(entity(c, CONTROL)) == null),
                new Extra("the control pig has no breeder", c -> data().removeBredBy(entity(c, CONTROL)) == null))));

        // A Call of the Wild summon must not outlive its session (TODO.md §87.E6b, E6b-M3). It is registered the way
        // CallOfTheWildHandler registers one, for an owner with no login, so no logout runs for it: vanilla skips the
        // singleplayer logout about 1 quit in 13, and a logout inside stopServer comes after serverStopping.
        steps.add(new Step("summonStamp", 5, List.of(), List.of(), c -> {
            final LivingEntity summon = (LivingEntity) spawn(c, WOLF, PERSIST_SITE.offset(4, 0, 0),
                    EntitySpawnReason.NATURAL, SUMMON);
            spawn(c, WOLF, PERSIST_SITE.offset(6, 0, 0), EntitySpawnReason.NATURAL, CONTROL_WOLF);
            McMMOMod.getTransientEntityTracker().addSummon(SUMMONER, new CotwSummon(summon, CallOfTheWildType.WOLF,
                    SUMMONER, McMMOMod.getTransientEntityTracker(), 240));
        }, List.of(
                new Extra("the summon is tracked", c -> McMMOMod.getTransientEntityTracker().isTransient(SUMMON)),
                new Extra("the control wolf is not tracked",
                        c -> !McMMOMod.getTransientEntityTracker().isTransient(CONTROL_WOLF)),
                new Extra("the summon is alive at the stop", c -> entity(c, SUMMON).isAlive()))));
    }

    private void defineVerifySteps() {
        // The pigs come back with their chunks' entity sections, which load after the chunks themselves.
        steps.add(new Step("persistVerify", 200, List.of(), List.of(), c -> { },
                c -> c.level.getEntity(MARKED) != null && c.level.getEntity(CONTROL) != null, List.of(
                new Extra("the marked pig was saved and loaded", c -> c.level.getEntity(MARKED) != null),
                new Extra("the control pig was saved and loaded", c -> c.level.getEntity(CONTROL) != null),
                new Extra("the marked pig's origin survived the restart",
                        c -> STAMPED_ORIGIN.equals(data().mobOrigin(entity(c, MARKED)))),
                new Extra("the marked pig's breeder survived the restart",
                        c -> BREEDER.equals(data().removeBredBy(entity(c, MARKED)))),
                // The converse: a reader that returned a constant would pass the two above and fail these.
                new Extra("the control pig still has no origin", c -> data().mobOrigin(entity(c, CONTROL)) == null),
                new Extra("the control pig still has no breeder",
                        c -> data().removeBredBy(entity(c, CONTROL)) == null))));

        // The control wolf proves its entity section loaded, so the summon's absence is the save's, not a slow load.
        steps.add(new Step("summonVerify", 200, List.of(), List.of(), c -> { },
                c -> c.level.getEntity(CONTROL_WOLF) != null, List.of(
                new Extra("the control wolf was saved and loaded", c -> c.level.getEntity(CONTROL_WOLF) != null),
                new Extra("the Call of the Wild summon was not saved", c -> c.level.getEntity(SUMMON) == null))));
    }

    /**
     * The seam mcMMO itself writes through, so the loader's real storage is what is tested. Qualified: this class's
     * own {@link Loader} would shadow an import.
     */
    private static EntityData data() {
        return com.gmail.nossr50.loader.Loader.entityData();
    }

    private static Entity entity(Ctx c, UUID id) {
        return Objects.requireNonNull(c.level.getEntity(id), () -> "no entity " + id + " in the overworld");
    }

    private static ItemStack hold(Ctx c, ItemStack stack) {
        c.player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return stack;
    }

    /** A full draw (20 ticks held) with arrows in the inventory, through BowItem.releaseUsing. */
    private static boolean releaseBow(Ctx c) {
        final ItemStack bow = hold(c, new ItemStack(Items.BOW));
        c.player.getInventory().setItem(9, new ItemStack(Items.ARROW, 16));
        final BowItem item = (BowItem) Items.BOW;
        return item.releaseUsing(bow, c.level, c.player, item.getUseDuration(bow, c.player) - 20);
    }

    private static Entity spawn(Ctx c, EntityType<?> type, BlockPos at) {
        return spawn(c, type, at, EntitySpawnReason.COMMAND, null);
    }

    /** {@code id}: a fixed UUID, or {@code null} for a random one. */
    private static Entity spawn(Ctx c, EntityType<?> type, BlockPos at, EntitySpawnReason reason, UUID id) {
        final Entity entity = type.create(c.level, reason);
        if (entity == null) {
            throw new IllegalStateException("could not create " + EntityType.getKey(type));
        }
        if (id != null) {
            entity.setUUID(id);
        }
        entity.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        entity.setNoGravity(true);
        if (entity instanceof Mob mob) {
            mob.setNoAi(true);
            mob.setPersistenceRequired();
        }
        if (!c.level.addFreshEntity(entity)) {
            throw new IllegalStateException("could not add " + EntityType.getKey(type) + " to the level");
        }
        return entity;
    }

    // --- the two cancel decisions (each loader's listener asks at HIGHEST, before mcMMO's) -------------------------

    /** Whether the loader's entity-interact listener cancels: only the cancel step's tagged pig. */
    public boolean cancelInteract(Entity target) {
        if (target.entityTags().contains(CANCEL_TAG)) {
            ProbeRecorder.record("probe.cancelInteract");
            return true;
        }
        return false;
    }

    /** Whether the loader's ArrowLooseEvent listener cancels: only the release the cancel step asked for. */
    public boolean cancelArrow() {
        if (cancelNextArrow) {
            cancelNextArrow = false;
            ProbeRecorder.record("probe.cancelArrow");
            return true;
        }
        return false;
    }

    // --- the driver -------------------------------------------------------------------------------------------------

    public void start(MinecraftServer server) {
        try {
            final ServerLevel level = server.overworld();
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "forceload add 0 0 31 15");
            level.getChunk(ORIGIN.getX() >> 4, ORIGIN.getZ() >> 4);
            level.getChunk(LAVA_SITE.getX() >> 4, LAVA_SITE.getZ() >> 4);
            ServerPlayer player = null;
            if (loader != null) {
                player = loader.fakePlayer(level,
                        new GameProfile(UUID.fromString("6d636d6d-6f00-4000-8000-70726f626521"), "mcmmo_probe"));
                player.setPos(ORIGIN.getX() + 0.5, ORIGIN.getY() + 1, ORIGIN.getZ() + 0.5);
            }
            ctx = new Ctx(server, level, player);
            LOGGER.info("mcMMO forward probe: started, {} steps, game mode {}", steps.size(),
                    player == null ? "none (no fake player)" : player.gameMode.getGameModeForPlayer());
        } catch (RuntimeException e) {
            LOGGER.error("mcMMO forward probe: ABORTED, the setup threw", e);
            failed.add("setup: threw " + e);
            finished = true;
        }
    }

    public void tick() {
        if (ctx == null || finished) {
            return;
        }
        if (settle > 0) {
            settle--;
            return;
        }
        if (current == null) {
            current = steps.get(index);
            before = snapshot(current);
            waited = 0;
            ctx.last = null;
            try {
                current.act().run(ctx);
            } catch (RuntimeException e) {
                LOGGER.error("mcMMO forward probe: step {} threw", current.name(), e);
                failed.add(current.name() + ": threw " + e);
                advance();
            }
            return;
        }
        waited++;
        if (!(allRose(current) && ready(current)) && waited < current.timeoutTicks()) {
            return;
        }
        grade(current);
        advance();
    }

    private void advance() {
        current = null;
        index++;
        if (index >= steps.size()) {
            finished = true;
            LOGGER.info("mcMMO forward probe: all steps ran ({} checks passed, {} failed)",
                    passed.size(), failed.size());
        }
    }

    /** A ready test that throws is graded now: its extras then say what was missing. */
    private boolean ready(Step step) {
        try {
            return step.ready().test(ctx);
        } catch (RuntimeException e) {
            LOGGER.error("mcMMO forward probe: step {}'s ready test threw", step.name(), e);
            return true;
        }
    }

    private Map<String, Integer> snapshot(Step step) {
        final Map<String, Integer> counts = new HashMap<>();
        for (String name : step.rises()) {
            counts.put(name, ProbeRecorder.count(name));
        }
        for (String name : step.stays()) {
            counts.put(name, ProbeRecorder.count(name));
        }
        return counts;
    }

    private boolean allRose(Step step) {
        for (String name : step.rises()) {
            if (ProbeRecorder.count(name) <= before.get(name)) {
                return false;
            }
        }
        return true;
    }

    private void grade(Step step) {
        for (String name : step.rises()) {
            check(step.name() + ": " + name + " fired", ProbeRecorder.count(name) > before.get(name));
        }
        for (String name : step.stays()) {
            check(step.name() + ": " + name + " did NOT fire", ProbeRecorder.count(name) == before.get(name));
        }
        for (Extra extra : step.extras()) {
            boolean ok;
            try {
                ok = extra.check().test(ctx);
            } catch (RuntimeException e) {
                LOGGER.error("mcMMO forward probe: check '{}' threw", extra.name(), e);
                ok = false;
            }
            check(step.name() + ": " + extra.name(), ok);
        }
    }

    private void check(String name, boolean ok) {
        (ok ? passed : failed).add(name);
        if (!ok) {
            LOGGER.warn("mcMMO forward probe: FAILED {}", name);
        }
    }

    /** At ServerStopped, so serverStopping has fired. Written to a temp file, then moved into place. */
    public void writeVerdict() {
        if (ctx == null && failed.isEmpty()) {
            failed.add("never started: no ServerStarted");
        } else if (!finished) {
            failed.add("incomplete: the server stopped during step " + (current == null ? index : current.name()));
        }
        for (String name : List.of("serverStarting", "serverStarted", "endServerTick", "registerCommands",
                "serverStopping")) {
            check("lifecycle: " + name + " fired", ProbeRecorder.count(name) > 0);
        }
        final List<String> lines = new ArrayList<>();
        lines.add(failed.isEmpty() ? "PASS " + passed.size() : "FAIL: " + String.join(", ", failed));
        lines.add("scope: " + scope.description);
        passed.forEach(name -> lines.add("pass: " + name));
        failed.forEach(name -> lines.add("fail: " + name));
        lines.add("not covered: "
                + (scope == Scope.PERSISTENCE ? "every forward step (gate 15's on this loader), " : "")
                + "playerJoin, playerDisconnect, afterRespawn (no login), client-side fires");
        try {
            final Path tmp = verdictFile.resolveSibling(verdictFile.getFileName() + ".tmp");
            Files.write(tmp, lines, StandardCharsets.UTF_8);
            Files.move(tmp, verdictFile, StandardCopyOption.REPLACE_EXISTING);
            LOGGER.info("mcMMO forward probe: verdict {} written to {}", lines.get(0),
                    verdictFile.toAbsolutePath());
        } catch (IOException e) {
            LOGGER.error("mcMMO forward probe: could not write the verdict to {}", verdictFile, e);
        }
    }

    // --- types ------------------------------------------------------------------------------------------------------

    /** The boot's phase; see the class doc. */
    public enum Phase {
        STAMP, VERIFY;

        /** Absent or blank = STAMP; {@code null} for a value that is neither. */
        static Phase parse(String raw) {
            if (raw == null || raw.isBlank()) {
                return STAMP;
            }
            return switch (raw.trim().toLowerCase(Locale.ROOT)) {
                case "stamp" -> STAMP;
                case "verify" -> VERIFY;
                default -> null;
            };
        }
    }

    /** What this run covers; see the class doc. */
    public enum Scope {
        FORWARD("forward + persistence"),
        PERSISTENCE("persistence only (the forward steps are gate 15's on this loader)");

        final String description;

        Scope(String description) {
            this.description = description;
        }
    }

    /** What a loader's probe mod gives the run. */
    @FunctionalInterface
    public interface Loader {
        /** A server player in no player list whose connection drops every packet: the loader's FakePlayer. */
        ServerPlayer fakePlayer(ServerLevel level, GameProfile profile);
    }

    /**
     * What the steps act on. {@code last} carries an act's return value to its extras; {@code player} is null in
     * {@link Scope#PERSISTENCE}.
     */
    static final class Ctx {
        final MinecraftServer server;
        final ServerLevel level;
        final ServerPlayer player;
        final Map<String, Entity> entities = new HashMap<>();
        Object last;

        Ctx(MinecraftServer server, ServerLevel level, ServerPlayer player) {
            this.server = server;
            this.level = level;
            this.player = player;
        }
    }

    @FunctionalInterface
    interface Act {
        void run(Ctx ctx);
    }

    @FunctionalInterface
    interface Test {
        boolean test(Ctx ctx);
    }

    /**
     * {@code rises}: counts that must go up; {@code stays}: counts that must not; {@code ready}: graded once it holds
     * (and every rise has risen) or the timeout runs out.
     */
    record Step(String name, int timeoutTicks, List<String> rises, List<String> stays, Act act, Test ready,
            List<Extra> extras) {

        Step(String name, int timeoutTicks, List<String> rises, List<String> stays, Act act, List<Extra> extras) {
            this(name, timeoutTicks, rises, stays, act, c -> true, extras);
        }
    }

    record Extra(String name, Test check) {
    }
}
