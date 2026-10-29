package com.gmail.nossr50.neoforge.probe;

import com.gmail.nossr50.clientsmoke.probe.ProbeRecorder;
import com.mojang.authlib.GameProfile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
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
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * The probe's sequence: one step per server tick at most, each read against the {@link ProbeRecorder} counts taken
 * just before it acted, so a step passes only on what it caused. A step waits until every count it expects has
 * risen or its timeout runs out, then is graded. Everything here runs on the server thread.
 *
 * <p>NOT covered, stated rather than hidden: {@code playerJoin}, {@code playerDisconnect} and {@code afterRespawn}
 * (a FakePlayer never logs in; G.3's real client covers join), and every client-side fire.
 */
final class ProbeRun {

    /** The probe's site: high above a superflat spawn, in chunks it forceloads. */
    private static final BlockPos ORIGIN = new BlockPos(0, 100, 0);
    private static final BlockPos LAVA_SITE = new BlockPos(24, 100, 8);
    private static final String CANCEL_TAG = "mcmmo_probe_cancel";
    // The vanilla entity types moved from EntityType to EntityTypes in 26.2.
    //? if >=26.2 {
    private static final EntityType<?> PIG = EntityTypes.PIG;
    private static final EntityType<?> SHEEP = EntityTypes.SHEEP;
    private static final EntityType<?> MOOSHROOM = EntityTypes.MOOSHROOM;
    //?} else {
    /*private static final EntityType<?> PIG = EntityType.PIG;
    private static final EntityType<?> SHEEP = EntityType.SHEEP;
    private static final EntityType<?> MOOSHROOM = EntityType.MOOSHROOM;
    *///?}
    /** Ticks after ServerStarted before the first step: the forceloaded chunks reach full status. */
    private static final int SETTLE_TICKS = 40;

    private final Path verdictFile;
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

    ProbeRun(Path verdictFile) {
        this.verdictFile = verdictFile;
        defineSteps();
    }

    // --- the steps -----------------------------------------------------------------------------------------------

    private void defineSteps() {
        // The break mixin (NeoForgeBlockBreakMixin): BEFORE at playerWillDestroy, AFTER inside the patched removeBlock.
        steps.add(new Step("blockBreak", 5, List.of("beforeBlockBreak", "afterBlockBreak"), List.of(), c -> {
            final BlockPos pos = ORIGIN.offset(2, 0, 0);
            c.level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
            c.last = c.player.gameMode.destroyBlock(pos);
        }, List.of(
                new Extra("destroyBlock returned true", c -> Boolean.TRUE.equals(c.last)),
                new Extra("the block is gone", c -> c.level.getBlockState(ORIGIN.offset(2, 0, 0)).isAir()))));

        // LeftClickBlock, Action.START, fired at the head of handleBlockBreakAction.
        steps.add(new Step("attackBlock", 5, List.of("attackBlock"), List.of(), c -> {
            final BlockPos pos = ORIGIN.offset(3, 0, 0);
            c.level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
            c.player.gameMode.handleBlockBreakAction(pos, ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK,
                    Direction.UP, c.level.getMaxY(), 0);
        }, List.of()));

        // RightClickBlock, fired in useItemOn.
        steps.add(new Step("useBlock", 5, List.of("useBlock"), List.of(), c -> {
            final BlockPos pos = ORIGIN.offset(4, 0, 0);
            c.level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
            final ItemStack stick = hold(c, new ItemStack(Items.STICK));
            c.player.gameMode.useItemOn(c.player, c.level, stick, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        }, List.of()));

        // RightClickItem, fired in useItem.
        steps.add(new Step("useItem", 5, List.of("useItem"), List.of(), c -> {
            final ItemStack stick = hold(c, new ItemStack(Items.STICK));
            c.player.gameMode.useItem(c.player, c.level, stick, InteractionHand.MAIN_HAND);
        }, List.of()));

        // EntityInteract in Player.interactOn, and NeoForgePlayerEntityInteractMixin's HEAD / RETURN.
        steps.add(new Step("useEntity", 5,
                List.of("useEntity", "husbandry.beginPlayerInteraction", "husbandry.endPlayerInteraction"), List.of(),
                c -> {
                    hold(c, new ItemStack(Items.STICK));
                    final Entity pig = spawn(c, PIG, ORIGIN.offset(6, 0, 0));
                    c.player.interactOn(pig, InteractionHand.MAIN_HAND, pig.position());
                }, List.of()));

        // 🔑 The copy's reason to exist: NeoForge's fifth exit, the EntityInteract cancel, must clear too (allow = 5).
        // The cancel is taken at HIGHEST, so mcMMO's own forward must NOT fire here: that proves the path was taken.
        steps.add(new Step("useEntityCancelled", 5,
                List.of("probe.cancelInteract", "husbandry.beginPlayerInteraction", "husbandry.endPlayerInteraction"),
                List.of("useEntity"), c -> {
                    hold(c, new ItemStack(Items.STICK));
                    final Entity pig = spawn(c, PIG, ORIGIN.offset(8, 0, 0));
                    pig.addTag(CANCEL_TAG);
                    c.player.interactOn(pig, InteractionHand.MAIN_HAND, pig.position());
                }, List.of()));

        // NeoForgeShearsItemShearMixin: a sheep is sheared by ShearsItem.interactLivingEntity on NeoForge.
        steps.add(new Step("shearSheep", 5, List.of("husbandry.onShearToolDamaged.sheep"), List.of(), c -> {
            hold(c, new ItemStack(Items.SHEARS));
            final Entity sheep = spawn(c, SHEEP, ORIGIN.offset(10, 0, 0));
            c.entities.put("sheep", sheep);
            c.player.interactOn(sheep, InteractionHand.MAIN_HAND, sheep.position());
        }, List.of(new Extra("the sheep is sheared", c -> ((Sheep) c.entities.get("sheep")).isSheared()))));

        // NeoForgeMushroomCowShearMixin: a mooshroom still shears in its own mobInteract.
        steps.add(new Step("shearMooshroom", 5, List.of("husbandry.onShearToolDamaged.mooshroom"), List.of(), c -> {
            hold(c, new ItemStack(Items.SHEARS));
            final Entity mooshroom = spawn(c, MOOSHROOM, ORIGIN.offset(12, 0, 0));
            c.player.interactOn(mooshroom, InteractionHand.MAIN_HAND, mooshroom.position());
        }, List.of()));

        // NeoForgeBowShootMixin: HEAD captures the force, RETURN clears it.
        steps.add(new Step("bow", 5, List.of("archery.beginBowShot", "archery.endBowShot"), List.of(),
                c -> c.last = releaseBow(c), List.of(new Extra("the bow fired", c -> Boolean.TRUE.equals(c.last)))));

        // 🔑 NeoForge's fifth exit, the ArrowLooseEvent cancel (`if (timeHeld < 0) return false;`), must clear too.
        steps.add(new Step("bowCancelled", 5,
                List.of("probe.cancelArrow", "archery.beginBowShot", "archery.endBowShot"), List.of(), c -> {
                    cancelNextArrow = true;
                    c.last = releaseBow(c);
                }, List.of(new Extra("the cancelled bow did not fire", c -> Boolean.FALSE.equals(c.last)))));

        // LivingIncomingDamageEvent, in hurtServer.
        steps.add(new Step("damage", 5, List.of("allowDamage"), List.of(), c -> {
            final LivingEntity victim = (LivingEntity) spawn(c, PIG, ORIGIN.offset(14, 0, 0));
            c.entities.put("victim", victim);
            victim.hurtServer(c.level, c.level.damageSources().playerAttack(c.player), 1.0F);
        }, List.of()));

        // LivingDeathEvent, at the top of die().
        steps.add(new Step("death", 5, List.of("afterDeath"), List.of(),
                c -> c.entities.get("victim").kill(c.level),
                List.of(new Extra("the victim is dead", c -> !c.entities.get("victim").isAlive()))));

        // NeoForgeLavaFluidStoneFormationMixin: lava above a water source flows down into it and makes stone, through
        // NeoForge's setBlock(pos, fireFluidPlaceBlockEvent(...), 3). Lava ticks every 30 game ticks in the overworld.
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
        steps.add(new Step("commandTree", 1, List.of(), List.of(), c -> { }, List.of(
                new Extra("/mcmmo is in the dispatcher",
                        c -> c.server.getCommands().getDispatcher().getRoot().getChild("mcmmo") != null),
                new Extra("/mcstats is in the dispatcher",
                        c -> c.server.getCommands().getDispatcher().getRoot().getChild("mcstats") != null))));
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
        final Entity entity = type.create(c.level, EntitySpawnReason.COMMAND);
        if (entity == null) {
            throw new IllegalStateException("could not create " + EntityType.getKey(type));
        }
        entity.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        entity.setNoGravity(true);
        if (entity instanceof Mob mob) {
            mob.setNoAi(true);
        }
        if (!c.level.addFreshEntity(entity)) {
            throw new IllegalStateException("could not add " + EntityType.getKey(type) + " to the level");
        }
        return entity;
    }

    // --- the two cancel listeners (HIGHEST, see McMMOForwardProbe) --------------------------------------------------

    void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getTarget().entityTags().contains(CANCEL_TAG)) {
            ProbeRecorder.record("probe.cancelInteract");
            event.setCanceled(true);
        }
    }

    void onArrowLoose(ArrowLooseEvent event) {
        if (cancelNextArrow) {
            cancelNextArrow = false;
            ProbeRecorder.record("probe.cancelArrow");
            event.setCanceled(true);
        }
    }

    // --- the driver -------------------------------------------------------------------------------------------------

    void start(MinecraftServer server) {
        try {
            final ServerLevel level = server.overworld();
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "forceload add 0 0 31 15");
            level.getChunk(ORIGIN.getX() >> 4, ORIGIN.getZ() >> 4);
            level.getChunk(LAVA_SITE.getX() >> 4, LAVA_SITE.getZ() >> 4);
            final FakePlayer player = FakePlayerFactory.get(level,
                    new GameProfile(UUID.fromString("6d636d6d-6f00-4000-8000-70726f626521"), "mcmmo_probe"));
            player.setPos(ORIGIN.getX() + 0.5, ORIGIN.getY() + 1, ORIGIN.getZ() + 0.5);
            ctx = new Ctx(server, level, player);
            McMMOForwardProbe.LOGGER.info("mcMMO forward probe: started, {} steps, game mode {}", steps.size(),
                    player.gameMode.getGameModeForPlayer());
        } catch (RuntimeException e) {
            McMMOForwardProbe.LOGGER.error("mcMMO forward probe: ABORTED, the setup threw", e);
            failed.add("setup: threw " + e);
            finished = true;
        }
    }

    void tick() {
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
                McMMOForwardProbe.LOGGER.error("mcMMO forward probe: step {} threw", current.name(), e);
                failed.add(current.name() + ": threw " + e);
                advance();
            }
            return;
        }
        waited++;
        if (!allRose(current) && waited < current.timeoutTicks()) {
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
            McMMOForwardProbe.LOGGER.info("mcMMO forward probe: all steps ran ({} checks passed, {} failed)",
                    passed.size(), failed.size());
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
                McMMOForwardProbe.LOGGER.error("mcMMO forward probe: check '{}' threw", extra.name(), e);
                ok = false;
            }
            check(step.name() + ": " + extra.name(), ok);
        }
    }

    private void check(String name, boolean ok) {
        (ok ? passed : failed).add(name);
        if (!ok) {
            McMMOForwardProbe.LOGGER.warn("mcMMO forward probe: FAILED {}", name);
        }
    }

    /** At ServerStopped, so serverStopping has fired. Written to a temp file, then moved into place. */
    void writeVerdict() {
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
        passed.forEach(name -> lines.add("pass: " + name));
        failed.forEach(name -> lines.add("fail: " + name));
        lines.add("not covered: playerJoin, playerDisconnect, afterRespawn (no login), client-side fires");
        try {
            final Path tmp = verdictFile.resolveSibling(verdictFile.getFileName() + ".tmp");
            Files.write(tmp, lines, StandardCharsets.UTF_8);
            Files.move(tmp, verdictFile, StandardCopyOption.REPLACE_EXISTING);
            McMMOForwardProbe.LOGGER.info("mcMMO forward probe: verdict {} written to {}", lines.get(0),
                    verdictFile.toAbsolutePath());
        } catch (IOException e) {
            McMMOForwardProbe.LOGGER.error("mcMMO forward probe: could not write the verdict to {}", verdictFile, e);
        }
    }

    // --- types ------------------------------------------------------------------------------------------------------

    /** What the steps act on. {@code last} carries an act's return value to its extras. */
    static final class Ctx {
        final MinecraftServer server;
        final ServerLevel level;
        final FakePlayer player;
        final Map<String, Entity> entities = new HashMap<>();
        Object last;

        Ctx(MinecraftServer server, ServerLevel level, FakePlayer player) {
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

    /** {@code rises}: counts that must go up; {@code stays}: counts that must not. */
    record Step(String name, int timeoutTicks, List<String> rises, List<String> stays, Act act, List<Extra> extras) {
    }

    record Extra(String name, Test check) {
    }
}
