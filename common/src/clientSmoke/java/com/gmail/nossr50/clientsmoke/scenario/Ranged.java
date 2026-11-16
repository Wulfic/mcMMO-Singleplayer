package com.gmail.nossr50.clientsmoke.scenario;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A bow drawn, a crossbow loaded and fired, a trident thrown (TODO.md §87.C4), by the client's own input: the client
 * player is turned to the aim and the use key is held for the draw, so the client sends its own use and release packets
 * exactly as a player's would. 🔴 Raw use packets cannot do this (C4-M1): the server syncs "using an item" back to the
 * player's own client, and a client whose use key is up answers with its own release on its next tick, cutting every
 * draw short.
 *
 * <p>A player's shot has a random spread (C4-M2) the harness cannot pin, so the aim is vanilla's flight simulated to
 * the target's centre, and a shot that lands, stops or vanishes without striking the target is a miss: shot again, up
 * to {@link #MAX_SHOTS} times, and named in the verdict, never scored.
 */
public final class Ranged {

    /** How a shot leaves the player, and the launch speed vanilla gives it (C4-M2). */
    public enum Kind { BOW, CROSSBOW, TRIDENT }

    /**
     * What the player shoots with: the weapon in the main hand, the ammunition (null: none) in the off hand, where both
     * a bow and a crossbow take it from first, and for a bow how many ticks the use key is held.
     */
    public record Launcher(String name, Kind kind, Supplier<ItemStack> weapon, @Nullable Supplier<ItemStack> ammo,
            int drawTicks) {

        public static Launcher bow(String name, int drawTicks, Supplier<ItemStack> ammo) {
            return new Launcher(name, Kind.BOW, () -> new ItemStack(Items.BOW), ammo, drawTicks);
        }

        public static Launcher crossbow(String name, Supplier<ItemStack> ammo) {
            return new Launcher(name, Kind.CROSSBOW, () -> new ItemStack(Items.CROSSBOW), ammo, 0);
        }

        public static Launcher trident(String name) {
            return new Launcher(name, Kind.TRIDENT, () -> new ItemStack(Items.TRIDENT), null, 0);
        }

        boolean firesFirework() {
            return ammo != null && ammo.get().is(Items.FIREWORK_ROCKET);
        }

        /**
         * Blocks per tick at launch: a bow's power x 3.0, a crossbow's 3.15 (a firework 1.6), a trident's 2.5. A bow
         * held {@code drawTicks} by {@link #holdUse} is in use one tick longer (the key goes down a tick before the use
         * starts and up a tick before the release), so the aim plans for that draw; the score reads the real one.
         */
        double speed() {
            return switch (kind) {
                case BOW -> BowItem.getPowerForTime(drawTicks + 1) * 3.0D;
                case CROSSBOW -> firesFirework() ? 1.6D : 3.15D;
                case TRIDENT -> 2.5D;
            };
        }
    }

    /** The server's draw, in ticks, for the last bow a player released ({@code BowDrawProbeMixin}); -1 when none. */
    private static volatile int lastBowDraw = -1;

    private static final int MAX_SHOTS = 6;
    /** A thrown trident needs 10 ticks held (vanilla's {@code TridentItem#releaseUsing}); a margin over it. */
    private static final int TRIDENT_HOLD_TICKS = 15;
    /** Ticks after the crossbow's charge time before the key goes up, so a tick of jitter cannot leave it empty. */
    private static final int CHARGE_MARGIN_TICKS = 5;
    /** Vanilla's 4-tick right-click delay, and a margin: the next press is ignored until it has run out. */
    private static final int CLICK_DELAY_TICKS = 6;
    private static final int LAUNCH_TIMEOUT_TICKS = 40;
    private static final int FLIGHT_TIMEOUT_TICKS = 100;
    private static final int CLIENT_SYNC_TICKS = 40;
    /** The target lane: +x of the player, as far as the longest shot, and beyond it for a miss. */
    private static final double LANE_LENGTH = 80.0D;
    /** Vanilla's arrow and trident flight (C4-M2): x 0.99 drag, then 0.05 gravity, each tick after the move. */
    private static final double DRAG = 0.99D;
    private static final double GRAVITY = 0.05D;
    /** Vanilla creates a shot this far below the shooter's eye (C4-M2). */
    public static final double LAUNCH_BELOW_EYE = 0.1D;

    private Ranged() {
    }

    /** {@code BowDrawProbeMixin}, server thread: the use ticks the server counted when a player let go of a bow. */
    public static void recordBowDraw(int ticks) {
        lastBowDraw = ticks;
    }

    /** Server thread: the lane the scenarios shoot along, from just behind the player to past the longest shot. */
    static AABB lane(ScenarioContext ctx) {
        final Vec3 at = Vec3.atBottomCenterOf(ctx.origin());
        return new AABB(at.x - 3.0D, at.y - 4.0D, at.z - 8.0D, at.x + LANE_LENGTH, at.y + 24.0D, at.z + 8.0D);
    }

    /**
     * Shoot {@code target} with {@code launcher} until a shot strikes it (at most {@link #MAX_SHOTS}). Remembers, under
     * {@code key}: {@code .before} / {@code .after} the target's health around the strike, {@code .from} where vanilla
     * created the shot (the shooter's eye less 0.1), {@code .at} the target's feet, {@code .draw} a bow's server draw,
     * {@code .forwards} the damage forwards the strike produced, {@code .projectile} the projectile that struck
     * (discarded, but its state as it struck is still readable).
     */
    public static Step shot(String what, String key, Function<ScenarioContext, LivingEntity> target,
            Launcher launcher) {
        final String[] missed = new String[1];
        return new Step() {
            private int shots;
            private Step current;

            @Override
            public boolean tick(ScenarioContext ctx) {
                if (current == null) {
                    missed[0] = null;
                    current = attempt(key, target, launcher, missed);
                    shots++;
                }
                if (!current.tick(ctx)) {
                    return false;
                }
                current = null;
                if (missed[0] == null) {
                    if (shots > 1) {
                        ctx.note(what + ": struck on shot " + shots + " (" + (shots - 1) + " missed)");
                    }
                    return true;
                }
                ctx.note(what + ": shot " + shots + " missed: " + missed[0]);
                Verdict.require(shots < MAX_SHOTS, what + ": " + shots + " shots with " + launcher.name()
                        + ", every one missed; the last " + missed[0]);
                return false;
            }

            @Override
            public String what() {
                return what + " (shot " + shots + " of " + MAX_SHOTS + ")" + (current == null ? ""
                        : " / " + current.what());
            }
        };
    }

    private static Step attempt(String key, Function<ScenarioContext, LivingEntity> target, Launcher launcher,
            String[] missed) {
        final Set<UUID> known = new HashSet<>();
        final float[] pitch = new float[1];
        final int[] charge = new int[1];
        final int[] damages = new int[1];
        final ItemStack[] held = new ItemStack[2];
        final java.util.List<Step> steps = new java.util.ArrayList<>();
        steps.add(Step.server("arm the player and aim", ctx -> {
            final LivingEntity living = target.apply(ctx);
            Verdict.require(living.isAlive(), "the target is gone before the shot");
            held[0] = launcher.weapon().get();
            held[1] = launcher.ammo() == null ? ItemStack.EMPTY : launcher.ammo().get();
            ctx.holdInMainHand(held[0].copy());
            ctx.player().setItemSlot(EquipmentSlot.OFFHAND, held[1].copy());
            known.clear();
            for (Projectile projectile : ctx.level().getEntitiesOfClass(Projectile.class, lane(ctx))) {
                known.add(projectile.getUUID());
            }
            Verdict.require(Math.abs(living.getZ() - ctx.player().getZ()) < 1.0E-3D, "the target is off the lane");
            final Vec3 from = new Vec3(ctx.player().getX(), ctx.player().getEyeY() - LAUNCH_BELOW_EYE,
                    ctx.player().getZ());
            final double horizontal = living.getX() - from.x;
            final double rise = living.getY() + living.getBbHeight() / 2.0D - from.y;
            pitch[0] = launcher.firesFirework() ? (float) -Math.toDegrees(Math.atan2(rise, horizontal))
                    : pitchTo(horizontal, rise, launcher.speed());
            ctx.remember(key + ".before", living.getHealth());
            ctx.remember(key + ".from", from);
            ctx.remember(key + ".at", living.position());
            charge[0] = launcher.kind() == Kind.CROSSBOW ? CrossbowItem.getChargeDuration(held[0], ctx.player()) : 0;
            lastBowDraw = -1;
            damages[0] = ctx.forwards("allowDamage");
        }));
        steps.add(Step.untilClient("the client holds the weapon and the ammunition", ctx -> {
            final var player = ctx.minecraft().player;
            return player != null && player.getMainHandItem().is(held[0].getItem())
                    && (held[1].isEmpty() ? player.getOffhandItem().isEmpty()
                            : player.getOffhandItem().is(held[1].getItem()));
        }, CLIENT_SYNC_TICKS, Verdict.Kind.INCONCLUSIVE));
        steps.add(Step.client("turn to the aim", ctx -> aim(ctx, pitch[0])));
        // One tick for the turn to reach the server before the use packet carries it again.
        steps.add(Step.waitTicks(1));
        switch (launcher.kind()) {
            case BOW -> {
                steps.add(holdUse("draw the bow", ctx -> launcher.drawTicks(), ctx -> aim(ctx, pitch[0])));
                steps.add(letGo());
            }
            case TRIDENT -> {
                steps.add(holdUse("ready the trident", ctx -> TRIDENT_HOLD_TICKS, ctx -> aim(ctx, pitch[0])));
                steps.add(letGo());
            }
            case CROSSBOW -> {
                steps.add(holdUse("load the crossbow", ctx -> charge[0] + CHARGE_MARGIN_TICKS, ctx -> aim(ctx, pitch[0])));
                steps.add(letGo());
                steps.add(Step.untilServer("the crossbow is loaded", ctx -> {
                    final ChargedProjectiles loaded = ctx.mainHand().get(DataComponents.CHARGED_PROJECTILES);
                    return loaded != null && !loaded.isEmpty();
                }, LAUNCH_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE));
                steps.add(Step.waitTicks(CLICK_DELAY_TICKS));
                steps.add(holdUse("fire the crossbow", ctx -> 1, ctx -> aim(ctx, pitch[0])));
                steps.add(letGo());
            }
            default -> throw new IllegalStateException("no launch for " + launcher.kind());
        }
        steps.add(watch(key, target, launcher, known, damages, pitch, missed));
        steps.add(Step.waitTicks(CLICK_DELAY_TICKS));
        return Step.sequence(launcher.name(), List.copyOf(steps));
    }

    /**
     * Server thread, polled: the shot appears (a projectile in the lane the player owns and the step had not seen),
     * then either strikes the target (its last damage came from that projectile and the damage forward moved, or it
     * died of it) or misses (it is gone, has stopped, has passed the target, or flew too long).
     */
    private static Step watch(String key, Function<ScenarioContext, LivingEntity> target, Launcher launcher,
            Set<UUID> known, int[] damages, float[] pitch, String[] missed) {
        final Projectile[] shot = new Projectile[1];
        final String[] launched = {"the server's aim never read"};
        final int[] polls = new int[1];
        final Vec3[] last = new Vec3[1];
        final long[] lastTick = {Long.MIN_VALUE};
        final String[] seen = {"never polled"};
        return Step.untilServer("the shot strikes or misses", ctx -> {
            final LivingEntity living = target.apply(ctx);
            polls[0]++;
            // The strike first, and from the damage itself: a close shot can be created, fly and strike (and an arrow
            // be removed) inside one server tick, before any poll could find it in the lane.
            final DamageSource lastDamage = living.getLastDamageSource();
            if (ctx.forwards("allowDamage") > damages[0] && lastDamage != null
                    && lastDamage.getDirectEntity() instanceof Projectile projectile
                    && projectile.getOwner() == ctx.player() && !known.contains(projectile.getUUID())) {
                shot[0] = projectile;
                rememberDraw(ctx, key, launcher);
                Health.atTheHit(ctx, key, living.getId(), damages[0]);
                ctx.remember(key + ".after", living.isAlive() ? living.getHealth() : 0.0F);
                ctx.remember(key + ".forwards", ctx.forwards("allowDamage") - damages[0]);
                // The projectile itself, for what it carried at the strike (Tempest, 88.E E.4: a trident's Loyalty).
                ctx.remember(key + ".projectile", projectile);
                projectile.discard();
                return true;
            }
            if (shot[0] == null) {
                // A volley (Multishot, Super Shotgun: TODO.md 88.E E.3) puts several new projectiles in the lane at
                // once; the shot is the one flying most nearly down it, at the target. One projectile: that one.
                double straightest = Double.MAX_VALUE;
                for (Projectile projectile : ctx.level().getEntitiesOfClass(Projectile.class, lane(ctx),
                        p -> p.getOwner() == ctx.player() && !known.contains(p.getUUID()))) {
                    final Vec3 velocity = projectile.getDeltaMovement();
                    final double sideways = Math.abs(velocity.z) / Math.max(velocity.length(), 1.0E-6D);
                    if (sideways < straightest) {
                        straightest = sideways;
                        shot[0] = projectile;
                    }
                }
                if (shot[0] == null) {
                    seen[0] = "no shot in the lane (" + launcher.name() + ", server draw " + lastBowDraw + ")";
                    Verdict.require(polls[0] < LAUNCH_TIMEOUT_TICKS, "the server fired nothing: " + seen[0]);
                    return false;
                }
                rememberDraw(ctx, key, launcher);
                // Where the server pointed the shot, against the plan: a miss then says whether the aim moved.
                launched[0] = String.format("the server aimed yaw %.2f pitch %.2f, planned -90.00 / %.2f",
                        ctx.player().getYRot(), ctx.player().getXRot(), pitch[0]);
                polls[0] = 0;
            }
            final Vec3 now = shot[0].position();
            // 🔴 Only across server ticks (§87.C4 grid, two Forge cells): polls are posted once per CLIENT tick, so on a
            // lagging server two can run inside one server tick, and a shot in mid-air read twice looked "stopped".
            final long tick = ctx.level().getGameTime();
            boolean stopped = false;
            if (tick != lastTick[0]) {
                stopped = last[0] != null && tick > lastTick[0] && now.distanceToSqr(last[0]) < 1.0E-6D;
                last[0] = now;
                lastTick[0] = tick;
            }
            seen[0] = Mobs.name(shot[0].getType()) + " at " + now;
            if (shot[0].isRemoved() || stopped || now.x > living.getX() + 3.0D || polls[0] > FLIGHT_TIMEOUT_TICKS) {
                missed[0] = String.format("%s %s at (%.2f, %.2f, %.2f), the target's centre (%.2f, %.2f, %.2f); %s",
                        Mobs.name(shot[0].getType()), shot[0].isRemoved() ? "removed" : stopped ? "stopped"
                                : polls[0] > FLIGHT_TIMEOUT_TICKS ? "still flying" : "past the target", now.x, now.y,
                        now.z, living.getX(), living.getY() + living.getBbHeight() / 2.0D, living.getZ(), launched[0]);
                shot[0].discard();
                return true;
            }
            return false;
        }, LAUNCH_TIMEOUT_TICKS + FLIGHT_TIMEOUT_TICKS + 10, Verdict.Kind.INCONCLUSIVE, () -> seen[0]);
    }

    /** Ticks after a volley is fired before its arrows are read: a level shot lands about 25 blocks out in under 15. */
    private static final int VOLLEY_SETTLE_TICKS = 30;
    /**
     * How far around the player a volley's arrows are looked for: a fan 30 degrees wide lands about 15 blocks off the
     * lane's side, past {@link #lane}'s 8 (measured, 88.E E.3 shakeout: a level volley's outer arrows at z +-14).
     */
    private static final double VOLLEY_READ_RADIUS = 48.0D;

    /**
     * A crossbow ({@code weapon}, made on the server thread) loaded with {@code ammo} and fired along the lane at
     * {@code pitch} (positive: below level) with no target (TODO.md 88.E E.3): every new arrow the player owns within
     * {@link #VOLLEY_READ_RADIUS} of them {@link #VOLLEY_SETTLE_TICKS} later is put in {@code arrows}. {@code onLoaded} runs on the server once the
     * crossbow is loaded, before it is fired. Remembers, under {@code key}: {@code .from}
     * where vanilla creates each shot (the shooter's eye less 0.1).
     */
    static Step volley(String what, String key, Function<ScenarioContext, ItemStack> weapon,
            Supplier<ItemStack> ammo, float pitch, java.util.function.Consumer<ScenarioContext> onLoaded,
            List<AbstractArrow> arrows) {
        final Set<UUID> known = new HashSet<>();
        final ItemStack[] held = new ItemStack[2];
        final int[] charge = new int[1];
        return Step.sequence(what, List.of(
                Step.server("arm the player", ctx -> {
                    held[0] = weapon.apply(ctx);
                    held[1] = ammo.get();
                    Verdict.require(held[0].getItem() instanceof CrossbowItem, "a volley needs a crossbow, not "
                            + held[0]);
                    ctx.holdInMainHand(held[0].copy());
                    ctx.player().setItemSlot(EquipmentSlot.OFFHAND, held[1].copy());
                    known.clear();
                    arrows.clear();
                    for (Projectile projectile : ctx.level().getEntitiesOfClass(Projectile.class,
                            ctx.player().getBoundingBox().inflate(VOLLEY_READ_RADIUS))) {
                        known.add(projectile.getUUID());
                    }
                    ctx.remember(key + ".from", new Vec3(ctx.player().getX(),
                            ctx.player().getEyeY() - LAUNCH_BELOW_EYE, ctx.player().getZ()));
                    charge[0] = CrossbowItem.getChargeDuration(held[0], ctx.player());
                }),
                Step.untilClient("the client holds the crossbow and the ammunition", ctx -> {
                    final var player = ctx.minecraft().player;
                    return player != null && player.getMainHandItem().is(held[0].getItem())
                            && player.getOffhandItem().is(held[1].getItem());
                }, CLIENT_SYNC_TICKS, Verdict.Kind.INCONCLUSIVE),
                Step.client("turn to the aim", ctx -> aim(ctx, pitch)),
                Step.waitTicks(1),
                holdUse("load the crossbow", ctx -> charge[0] + CHARGE_MARGIN_TICKS, ctx -> aim(ctx, pitch)),
                letGo(),
                Step.untilServer("the crossbow is loaded", ctx -> {
                    final ChargedProjectiles loaded = ctx.mainHand().get(DataComponents.CHARGED_PROJECTILES);
                    return loaded != null && !loaded.isEmpty();
                }, LAUNCH_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE),
                Step.server("loaded", onLoaded),
                Step.waitTicks(CLICK_DELAY_TICKS),
                holdUse("fire the crossbow", ctx -> 1, ctx -> aim(ctx, pitch)),
                letGo(),
                Step.waitTicks(VOLLEY_SETTLE_TICKS),
                Step.server("read the volley", ctx -> arrows.addAll(ctx.level().getEntitiesOfClass(
                        AbstractArrow.class, ctx.player().getBoundingBox().inflate(VOLLEY_READ_RADIUS),
                        a -> a.getOwner() == ctx.player() && !known.contains(a.getUUID()))))));
    }

    private static void rememberDraw(ScenarioContext ctx, String key, Launcher launcher) {
        if (launcher.kind() == Kind.BOW) {
            Verdict.require(lastBowDraw >= 0, "a bow shot left with no draw recorded");
            ctx.remember(key + ".draw", lastBowDraw);
        }
    }

    /**
     * Client thread: the use key held down, re-asserted every tick, for {@code ticks} of the client's own input reads
     * (at least one). 🔴 The client reads its keys at the start of a tick and the steps run at its end, and a sequence
     * runs the next step in the same tick, so a hold that ended on the tick it began (0) was never seen and the press
     * never happened (§87.C4 shakeout: a crossbow that never fired).
     */
    static Step holdUse(String what, java.util.function.ToIntFunction<ScenarioContext> ticks,
            java.util.function.Consumer<ScenarioContext> eachTick) {
        return new Step() {
            private int left = -1;

            @Override
            public boolean tick(ScenarioContext ctx) {
                if (left < 0) {
                    left = Math.max(1, ticks.applyAsInt(ctx));
                }
                eachTick.accept(ctx);
                ctx.minecraft().options.keyUse.setDown(true);
                return left-- <= 0;
            }

            @Override
            public String what() {
                return what;
            }
        };
    }

    /**
     * Client thread: the client player turned to the arena's +x lane at {@code pitch}. Re-asserted on every tick a key
     * is held, so nothing that turns the client between ticks (a mouse over a grabbed window on a shared machine) can
     * carry a shot off the aim. Defensive: the §87.C4 grid's Forge "misses" were measured with the server's aim equal
     * to the plan; their cause was the miss detector (see {@link #watch}).
     */
    static void aim(ScenarioContext ctx, float pitch) {
        final var player = ctx.minecraft().player;
        player.setYRot(-90.0F);
        player.setXRot(pitch);
        player.yRotO = player.getYRot();
        player.xRotO = player.getXRot();
    }

    static Step letGo() {
        return Step.client("let go of the use key", ctx -> ctx.minecraft().options.keyUse.setDown(false));
    }

    // --- the aim (C4-M2) -------------------------------------------------------------------------------------------

    /**
     * The pitch (Minecraft's: negative looks up) that carries a shot launched at {@code speed} through the point
     * {@code horizontal} blocks ahead and {@code rise} blocks up, on the low arc, by vanilla's own flight.
     */
    static float pitchTo(double horizontal, double rise, double speed) {
        double best = -30.0D;
        double bestHeight = Double.NEGATIVE_INFINITY;
        for (double up = -30.0D; up <= 60.0D; up += 0.5D) {
            final double height = heightAt(horizontal, up, speed);
            if (height > bestHeight) {
                bestHeight = height;
                best = up;
            }
        }
        Verdict.require(bestHeight >= rise, "a shot at " + speed + " blocks a tick cannot reach " + horizontal
                + " blocks out");
        double low = -30.0D;
        double high = best;
        for (int i = 0; i < 60; i++) {
            final double mid = (low + high) / 2.0D;
            if (heightAt(horizontal, mid, speed) < rise) {
                low = mid;
            } else {
                high = mid;
            }
        }
        return (float) -((low + high) / 2.0D);
    }

    /** The shot's height where it crosses {@code horizontal}, launched {@code upDegrees} above level. */
    static double heightAt(double horizontal, double upDegrees, double speed) {
        final double radians = Math.toRadians(upDegrees);
        double x = 0.0D;
        double y = 0.0D;
        double vx = speed * Math.cos(radians);
        double vy = speed * Math.sin(radians);
        for (int tick = 0; tick < 400 && vx > 1.0E-6D; tick++) {
            final double nx = x + vx;
            final double ny = y + vy;
            if (nx >= horizontal) {
                return y + (ny - y) * (horizontal - x) / (nx - x);
            }
            x = nx;
            y = ny;
            vx *= DRAG;
            vy = vy * DRAG - GRAVITY;
        }
        return Double.NEGATIVE_INFINITY;
    }
}
