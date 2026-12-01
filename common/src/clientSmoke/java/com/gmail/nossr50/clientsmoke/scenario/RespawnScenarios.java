package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.configuredChance;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.levelThatHolds;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.scaledXp;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.clientsmoke.SettingsScreenWalk;
import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.util.Misc;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;

/**
 * A death and a respawn (TODO.md §94 M3b): the one gate 15 scenario that drives the respawn forward, on every loader.
 * Before it, no gate drove a death, so the respawn half of mcMMO's session was unproven on NeoForge and Forge.
 *
 * <p>Vanilla's respawn builds a NEW {@link ServerPlayer} and removes the old one, so mcMMO must re-point its handle at
 * the new entity and stamp the respawn time its Dodge grace reads ({@code PlayerSessionListener#onRespawn}). The player
 * is killed on the server and the client presses the death screen's own Respawn button, which sends vanilla's
 * {@code PERFORM_RESPAWN} packet. Asserted: the world's effect (a new, living player at full health; the old entity
 * removed), the same mcMMO profile with every skill unchanged, the handle on the new entity, the stamp at the respawn,
 * and the grace itself end to end (a forced Dodge inside it halves the hit and pays nothing; after it, pays). The grace
 * is wall-clock: when a lagging server reaches the strike after the real grace has ended, the strike's own step
 * re-stamps with mcMMO's {@code actualizeRespawnATS()} and says so in a note (TODO.md §97 M2c).
 *
 * <p>Under the unhooked control the respawn forward never reaches mcMMO, so the handle still points at the removed
 * entity and the check fails there, as it must. 🔑 <b>Registered LAST</b> ({@link ScenarioRegistry}): a run that
 * stops between the death and the respawn leaves the player dead, and every later scenario's reset would refuse.
 */
final class RespawnScenarios {

    private static final int TIMEOUT_TICKS = 20 * 60 * 2;
    private static final int DEATH_SCREEN_TICKS = 20 * 10;
    private static final int RESPAWN_TICKS = 20 * 10;
    private static final int TELEPORT_TICKS = 20 * 5;
    private static final double HEALTH_TOLERANCE = 1e-4D;
    /** The timeline's origin: the Respawn press, the moment every other mark is measured from. */
    private static final String PRESS = "press";
    /** vanilla's death screen key for its Respawn button (it is "Spectate World" only in hardcore). */
    private static final String RESPAWN_KEY = "deathScreen.respawn";

    private RespawnScenarios() {
    }

    static List<Scenario> all() {
        return List.of(session());
    }

    private static AdvancedConfig advanced() {
        return McMMOMod.getAdvancedConfig();
    }

    private static ExperienceConfig experience() {
        return McMMOMod.getExperienceConfig();
    }

    private static long nowSeconds() {
        return System.currentTimeMillis() / Misc.TIME_CONVERSION_FACTOR;
    }

    static Scenario session() {
        // Typed, so no unchecked cast reads it back; the scenario is built fresh per run, so is the holder.
        final List<Map<PrimarySkillType, String>> before = new ArrayList<>(1);
        // Wall-clock marks from the Respawn press on, written by both threads, read into the grace check's message:
        // the grace is wall-clock, so a strike that comes too late must say which stretch took the time.
        final Map<String, Long> marks = new ConcurrentHashMap<>();
        return new Scenario("respawn.session", "under the control mcMMO's handle stays on the removed entity",
                TIMEOUT_TICKS, List.of(
                Step.server("a profile with levels in three skills", ctx -> {
                    ctx.setLevel(PrimarySkillType.MINING, 23);
                    ctx.profile().setSkillXpLevel(PrimarySkillType.MINING, 17.5F);
                    ctx.setLevel(PrimarySkillType.WOODCUTTING, 5);
                    ctx.setLevel(PrimarySkillType.HERBALISM, 41);
                    before.clear();
                    before.add(ctx.skillSnapshot());
                    ctx.remember("before.player", ctx.player());
                    ctx.remember("before.mmo", ctx.mmo());
                    ctx.remember("before.profile", ctx.profile());
                }),
                // The stamp is in whole seconds: wait until a respawn now could not share the last stamp's second, so
                // "stamped at the respawn" cannot be confused with "stamped at login or at an earlier respawn".
                Step.untilServer("a second past mcMMO's last respawn stamp",
                        ctx -> nowSeconds() > ctx.mmo().getRespawnATS(), 60, Verdict.Kind.INCONCLUSIVE),
                Step.server("the player dies", ctx -> {
                    final ServerPlayer player = ctx.player();
                    player.kill(ctx.level());
                    require(player.isDeadOrDying(), "the player survived kill()");
                }),
                Step.untilClient("the client shows the death screen, Respawn active",
                        ctx -> respawnButton(ctx.minecraft()) != null, DEATH_SCREEN_TICKS, Verdict.Kind.INCONCLUSIVE),
                Step.client("press Respawn", ctx -> {
                    final AbstractButton button = respawnButton(ctx.minecraft());
                    require(button != null, "the Respawn button went away");
                    ctx.remember("respawn.second", nowSeconds());
                    marks.clear();
                    marks.put(PRESS, System.currentTimeMillis());
                    SettingsScreenWalk.press(button);
                }),
                Step.untilServer("the server built a new player", ctx -> {
                    final ServerPlayer now = ctx.player();
                    return mark(marks, "rebuilt", now != ctx.recall("before.player", ServerPlayer.class)
                            && now.isAlive());
                }, RESPAWN_TICKS, Verdict.Kind.INCONCLUSIVE),
                Step.untilClient("the client plays the new player", ctx -> {
                    final Minecraft minecraft = ctx.minecraft();
                    return mark(marks, "client plays", minecraft.player != null && minecraft.player.isAlive()
                            && !(SettingsScreenWalk.current(minecraft) instanceof DeathScreen));
                }, RESPAWN_TICKS, Verdict.Kind.INCONCLUSIVE),
                Step.server("the respawn: the world's half, then mcMMO's", ctx -> {
                    final ServerPlayer old = ctx.recall("before.player", ServerPlayer.class);
                    final ServerPlayer now = ctx.player();
                    check(old.isRemoved(), "vanilla kept the old player entity");
                    check(now.isAlive() && Math.abs(now.getHealth() - now.getMaxHealth()) < HEALTH_TOLERANCE,
                            "the new player is at " + now.getHealth() + " / " + now.getMaxHealth());
                    final McMMOPlayer mmo = ctx.mmo();
                    check(mmo == ctx.recall("before.mmo", McMMOPlayer.class), "mcMMO tracks a different McMMOPlayer "
                            + "after the respawn (the session was rebuilt, not carried)");
                    check(mmo.getProfile() == ctx.recall("before.profile", Object.class), "the profile was reloaded");
                    final List<String> moved = ctx.movedSince(before.get(0));
                    check(moved.isEmpty(), "skills moved across the death: " + moved);
                    // By identity: vanilla gives the new player the old one's entity id, so an id says nothing here.
                    final ServerPlayer handle = mmo.getPlayer().unwrap();
                    check(handle == now, "mcMMO's handle is not the new player (it is "
                            + (handle == old ? "the old one" : "a third entity") + ", removed=" + handle.isRemoved()
                            + ")");
                    final long pressed = ctx.recall("respawn.second", Long.class);
                    check(mmo.getRespawnATS() >= pressed, "mcMMO's respawn stamp is " + mmo.getRespawnATS()
                            + ", before the respawn at " + pressed);
                }),
                Step.server("back to the arena, a bare player", ctx -> {
                    mark(marks, "arena", true);
                    CombatScenarios.arena(ctx);
                    ctx.player().connection.teleport(ctx.origin().getX() + 0.5D, ctx.origin().getY(),
                            ctx.origin().getZ() + 0.5D, -90.0F, 0.0F);
                }),
                Step.atArena("the client applies the arena teleport", TELEPORT_TICKS),
                strike("a dodge inside the grace", RespawnScenarios::zombie, "grace.in", marks, ctx -> {
                    final McMMOPlayer mmo = ctx.mmo();
                    final long stamp = mmo.getRespawnATS();
                    final long deadline = graceDeadline(stamp);
                    // A note, so a PASS carries the timeline too: a late strike is read against a punctual one.
                    ctx.note("grace.in " + timeline(marks, stamp, deadline));
                    if (System.currentTimeMillis() >= deadline) {
                        // The grace is wall-clock and the server is not: late in a whole-registry run on NeoForge
                        // 26.1.x betas it stalled ~2.4 s around the respawn and ~1.7 s before the strike (TODO.md §97
                        // M2c), past the whole grace. The stamp AT the respawn is already asserted above; what is left
                        // to prove is that the guard reads it, so re-stamp with mcMMO's own respawn call, in this same
                        // server step as the strike. A grace mcMMO does not apply still pays here, and fails.
                        mmo.actualizeRespawnATS();
                        ctx.note("grace.in re-stamped with actualizeRespawnATS(): the server reached the strike after "
                                + "the real grace ended");
                        require(System.currentTimeMillis() < graceDeadline(mmo.getRespawnATS()),
                                "the strike came too late even for a stamp taken in its own step");
                    }
                    forceDodge(ctx);
                }),
                Step.server("halved, and nothing paid inside the grace", ctx -> {
                    final float damage = ctx.recallFloat("grace.in.damage");
                    scoreStrike(ctx, "grace.in", halved(damage), 0.0F);
                }),
                Step.untilServer("the grace is over", ctx -> System.currentTimeMillis()
                        >= (ctx.mmo().getRespawnATS() + Misc.PLAYER_RESPAWN_COOLDOWN_SECONDS + 1L)
                        * Misc.TIME_CONVERSION_FACTOR, 20 * (Misc.PLAYER_RESPAWN_COOLDOWN_SECONDS + 5),
                        Verdict.Kind.INCONCLUSIVE),
                strike("the same dodge after the grace", RespawnScenarios::zombie, "grace.out", marks,
                        RespawnScenarios::forceDodge),
                Step.server("halved, and paid", ctx -> {
                    final float damage = ctx.recallFloat("grace.out.damage");
                    scoreStrike(ctx, "grace.out", halved(damage), dodgeXp(damage));
                })));
    }

    /**
     * Wall-clock millis before which a hit is safely inside the grace of a respawn stamped at {@code stampSeconds}.
     * Restated from Misc, not asked of mcMMO: inside means before stamp + cooldown seconds, less a 500 ms margin.
     */
    private static long graceDeadline(long stampSeconds) {
        return (stampSeconds + Misc.PLAYER_RESPAWN_COOLDOWN_SECONDS) * Misc.TIME_CONVERSION_FACTOR - 500L;
    }

    /** {@code happened}, unchanged; the first time it is true, {@code name} is stamped with the wall clock. */
    private static boolean mark(Map<String, Long> marks, String name, boolean happened) {
        if (happened) {
            marks.putIfAbsent(name, System.currentTimeMillis());
        }
        return happened;
    }

    /** Every mark as milliseconds after the Respawn press, in time order, then now and the grace check's deadline. */
    private static String timeline(Map<String, Long> marks, long stampSeconds, long deadlineMillis) {
        final Long press = marks.get(PRESS);
        if (press == null) {
            return "no Respawn press was marked";
        }
        final StringBuilder out = new StringBuilder("respawn stamp " + stampSeconds + " s; after the press:");
        marks.entrySet().stream().filter(e -> !PRESS.equals(e.getKey())).sorted(Map.Entry.comparingByValue())
                .forEach(e -> out.append(' ').append(e.getKey()).append(" +").append(e.getValue() - press)
                        .append(" ms,"));
        return out.append(" now +").append(System.currentTimeMillis() - press).append(" ms, deadline +")
                .append(deadlineMillis - press).append(" ms").toString();
    }

    /** Client thread: the death screen's own Respawn button, once vanilla has made it pressable; else null. */
    private static @Nullable AbstractButton respawnButton(Minecraft minecraft) {
        final Screen screen = SettingsScreenWalk.current(minecraft);
        if (!(screen instanceof DeathScreen)) {
            return null;
        }
        final String label = Component.translatable(RESPAWN_KEY).getString();
        for (AbstractWidget widget : SettingsScreenWalk.widgets(screen)) {
            if (widget instanceof AbstractButton button && button.active
                    && label.equals(button.getMessage().getString())) {
                return button;
            }
        }
        return null;
    }

    /** Parkour at the lowest level that holds one dodge's XP, Dodge unlocked there, the roll forced to succeed. */
    private static void forceDodge(ScenarioContext ctx) {
        levelThatHolds(ctx, PrimarySkillType.PARKOUR, dodgeXp(ctx.recallFloat(ctx.recall("strike.key", String.class)
                + ".damage")));
        final int level = ctx.skillLevel(PrimarySkillType.PARKOUR);
        require(level >= Anvils.unlockLevel(SubSkillType.PARKOUR_DODGE, 1), "Dodge is locked at Parkour " + level);
        Rolls.force(configuredChance(SubSkillType.PARKOUR_DODGE, level) - Rolls.BOUNDARY);
    }

    private static float halved(float damage) {
        return (float) Math.max(damage / advanced().getDodgeDamageModifier(), 1.0D);
    }

    private static float dodgeXp(float damage) {
        return scaledXp(PrimarySkillType.PARKOUR, damage * experience().getDodgeXPModifier());
    }

    private static Mob zombie(ScenarioContext ctx) {
        Mobs.clear(ctx);
        final LivingEntity living = Mobs.spawn(ctx, Mobs.type("zombie"), EntitySpawnReason.NATURAL);
        living.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 60, 0, false, false));
        require(living instanceof Mob, "a zombie is not a Mob here");
        return (Mob) living;
    }

    /**
     * {@code attacker} strikes the player with its own melee attack ({@code Mob#doHurtTarget}, what its AI calls), at
     * full health, once its hurt frames are over; {@code before} runs first on the server thread. The same shape as
     * {@code LandPassiveScenarios#strike}: remembered are the damage it dealt ({@code key.damage}), the health lost
     * ({@code key.lost}) and Parkour's XP and level before ({@code key.xp}, {@code key.level}).
     */
    private static Step strike(String what, Function<ScenarioContext, Mob> attacker, String key,
            Map<String, Long> marks, Consumer<ScenarioContext> before) {
        return Step.sequence(what, List.of(
                Step.outOfHurtFrames(100),
                // After a respawn vanilla refuses every hit until the client reports its world loaded (or a 60-tick
                // timeout runs out): ServerPlayer.isInvulnerableTo reads connection.hasClientLoaded() and
                // isChangingDimension(). The arena teleport's confirmation can arrive first, so wait on vanilla's own
                // predicate; late in a whole-registry run the strike raced it (TODO.md §93 L1).
                Step.untilServer("vanilla lets the player be hurt again", ctx -> {
                    mark(marks, key + " out of hurt frames", true);
                    mark(marks, key + " client loaded", ctx.player().connection.hasClientLoaded());
                    return mark(marks, key + " hurtable", !ctx.player().isInvulnerableTo(ctx.level(),
                            ctx.level().damageSources().generic()));
                }, 100, Verdict.Kind.INCONCLUSIVE),
                Step.server("the strike", ctx -> {
                    final ServerPlayer player = ctx.player();
                    player.setHealth(player.getMaxHealth());
                    final Mob mob = attacker.apply(ctx);
                    ctx.remember(key + ".damage", (float) mob.getAttributeValue(Attributes.ATTACK_DAMAGE));
                    ctx.remember("strike.key", key);
                    before.accept(ctx);
                    ctx.remember(key + ".xp", ctx.xp(PrimarySkillType.PARKOUR));
                    ctx.remember(key + ".level", ctx.skillLevel(PrimarySkillType.PARKOUR));
                    final float health = player.getHealth();
                    require(mob.doHurtTarget(ctx.level(), player), "the zombie's strike did not land (clientLoaded="
                            + player.connection.hasClientLoaded() + ", changingDimension="
                            + player.isChangingDimension() + ", invulnerableToIt=" + player.isInvulnerableTo(
                            ctx.level(), ctx.level().damageSources().mobAttack(mob)) + ", hurtTime=" + player.hurtTime
                            + ", alive=" + player.isAlive() + ")");
                    ctx.remember(key + ".lost", health - player.getHealth());
                    Rolls.set(Rolls.Mode.OFF);
                })));
    }

    /** Server thread: {@code key}'s strike took {@code expectedLost} and paid Parkour {@code expectedXp}. */
    private static void scoreStrike(ScenarioContext ctx, String key, float expectedLost, float expectedXp) {
        require(ctx.skillLevel(PrimarySkillType.PARKOUR) == ctx.recallInt(key + ".level"), key + ": Parkour levelled "
                + "on the strike");
        final float lost = ctx.recallFloat(key + ".lost");
        check(Math.abs(lost - expectedLost) < HEALTH_TOLERANCE, key + ": the strike took " + lost + ", expected "
                + expectedLost);
        final float gained = ctx.xp(PrimarySkillType.PARKOUR) - ctx.recallFloat(key + ".xp");
        check(Kitchens.paidExactly(gained, expectedXp), key + ": Parkour gained " + gained + ", expected "
                + expectedXp);
    }
}
