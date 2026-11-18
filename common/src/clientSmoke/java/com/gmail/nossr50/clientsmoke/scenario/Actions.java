package com.gmail.nossr50.clientsmoke.scenario;

import java.util.List;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The player's actions, each a real serverbound packet sent from the client (TODO.md §87.A decision 2), so it crosses
 * the real connection and the server's own packet handler on every loader. A direct server call would skip a hook
 * that only the packet path fires (§87.A M2: Fabric's entity use). Each action then waits for the forward it rides to
 * reach mcMMO (decision 3): an action that never did is INCONCLUSIVE, not a verdict on mcMMO.
 */
public final class Actions {

    /** How long a use-on gets to move its forward before it is resent, and how many are sent at most. */
    private static final int USE_RETRY_TICKS = 40;
    private static final int USE_ATTEMPTS = 3;
    /** How long the server gets to finish a break once STOP is sent (an iron pickaxe needs 8 ticks on stone). */
    private static final int BREAK_TIMEOUT_TICKS = 200;
    /** How long the server gets to recharge the attack and the target to leave its hurt frames. */
    private static final int CHARGE_TIMEOUT_TICKS = 100;
    /** How long a sent swing gets to show the hit. */
    private static final int HIT_TIMEOUT_TICKS = 40;
    /** Server polls in a row that must read a full charge before a swing (see {@link #attack}). */
    private static final int CHARGED_POLLS = 3;

    private Actions() {
    }

    /**
     * Right-click {@code face} of the block at {@code pos} with the main hand: the {@code useBlock} forward.
     *
     * <p>🔴 Vanilla drops a use-on, silently, while the server awaits a position confirmation, and it asks for one
     * whenever it corrects the client's movement (read in {@code ServerGamePacketListenerImpl.handleUseItemOn};
     * measured: 1 first right-click in 21 cells never reached the forward, §87.B). A player whose click is swallowed
     * clicks again, so this does: the packet is resent when its forward has not moved, up to {@link #USE_ATTEMPTS}
     * times, and every resend is named in the scenario's verdict. It cannot hide an mcMMO bug: under the unhooked
     * control the forward still fires, and only mcMMO's effect is judged.
     */
    public static Step useItemOn(String what, Function<ScenarioContext, BlockPos> pos, Direction face) {
        return new Step() {
            private int before;
            private int attempts;
            private int waited;

            @Override
            public boolean tick(ScenarioContext ctx) {
                if (attempts > 0 && ctx.forwards("useBlock") > before) {
                    if (attempts > 1) {
                        ctx.note(what + ": the use-on was resent " + (attempts - 1) + "x before it reached mcMMO");
                    }
                    return true;
                }
                if (attempts == 0 || ++waited >= USE_RETRY_TICKS) {
                    Verdict.require(attempts < USE_ATTEMPTS, "the useBlock forward never reached mcMMO in "
                            + USE_ATTEMPTS + " use-on packets");
                    before = ctx.forwards("useBlock");
                    final BlockPos at = pos.apply(ctx);
                    final Vec3 hit = Vec3.atCenterOf(at).add(face.getStepX() * 0.5D, face.getStepY() * 0.5D,
                            face.getStepZ() * 0.5D);
                    send(ctx, new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND,
                            new BlockHitResult(hit, face, at, false), 0));
                    attempts++;
                    waited = 0;
                }
                return false;
            }

            @Override
            public String what() {
                return what + " (use-on " + attempts + " of " + USE_ATTEMPTS + ")";
            }
        };
    }

    /**
     * Break the block at {@code pos} the way a player holding the attack key does: START, the ticks the held tool
     * needs (read on the server from the block and tool at that moment), then STOP. The server checks the progress
     * itself, and finishes an early STOP once the progress is there (vanilla's delayed destroy), so the step ends when
     * the server has actually broken the block and run the break forward.
     */
    public static Step breakBlock(String what, Function<ScenarioContext, BlockPos> pos, Direction face) {
        return breakBlock(what, pos, face, true);
    }

    /**
     * {@link #breakBlock}, for a break mcMMO may cancel on purpose and finish itself (Hylian Luck sets the block to air
     * and cancels the vanilla break, so vanilla's after-break forward never runs): only the attack forward and the
     * block being gone are required. The caller's score must then prove what mcMMO did (the drop).
     */
    public static Step breakBlockMayCancel(String what, Function<ScenarioContext, BlockPos> pos, Direction face) {
        return breakBlock(what, pos, face, false);
    }

    private static Step breakBlock(String what, Function<ScenarioContext, BlockPos> pos, Direction face,
            boolean afterForward) {
        final int[] attacks = new int[1];
        final int[] breaks = new int[1];
        final int[] ticksNeeded = new int[1];
        final String[] block = new String[1];
        final Block[] original = new Block[1];
        final String[] seen = {"never polled"};
        return Step.sequence(what, List.of(
                Step.server("read the block and the ticks the held tool needs", ctx -> {
                    final BlockPos at = pos.apply(ctx);
                    final BlockState state = ctx.level().getBlockState(at);
                    Verdict.require(!state.isAir(), "there is no block to break at " + at);
                    final float progress = state.getDestroyProgress(ctx.player(), ctx.level(), at);
                    Verdict.require(progress > 0.0F, state + " cannot be broken with " + ctx.mainHand());
                    ticksNeeded[0] = progress >= 1.0F ? 0 : Mth.ceil(1.0F / progress);
                    block[0] = state.toString();
                    original[0] = state.getBlock();
                }),
                Step.client("send START_DESTROY_BLOCK", ctx -> {
                    attacks[0] = ctx.forwards("attackBlock");
                    breaks[0] = ctx.forwards("afterBlockBreak");
                    send(ctx, new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK,
                            pos.apply(ctx), face, 0));
                }),
                Step.waitTicks("hold the attack key", ctx -> ticksNeeded[0] + 1),
                Step.client("send STOP_DESTROY_BLOCK", ctx -> {
                    if (ticksNeeded[0] > 0) {
                        send(ctx, new ServerboundPlayerActionPacket(
                                ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK, pos.apply(ctx), face, 0));
                    }
                }),
                // Gone, not air: a waterlogged block that broke leaves its water behind.
                Step.untilServer("the server breaks the block", ctx -> {
                    final BlockPos at = pos.apply(ctx);
                    final BlockState now = ctx.level().getBlockState(at);
                    seen[0] = "still " + now + ", the player " + String.format("%.2f", Math.sqrt(ctx.player()
                            .distanceToSqr(Vec3.atCenterOf(at)))) + " blocks away" + (ctx.player().isInWater()
                            ? ", in water" : "") + (ctx.player().onGround() ? "" : ", off the ground")
                            + (ctx.player().isAlive() ? "" : ", DEAD");
                    return !now.is(original[0]);
                }, BREAK_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE, () -> seen[0]),
                Step.server("the break reached mcMMO", ctx -> {
                    Verdict.require(ctx.forwards("attackBlock") > attacks[0], "the attackBlock forward never reached "
                            + "mcMMO for " + block[0]);
                    Verdict.require(!afterForward || ctx.forwards("afterBlockBreak") > breaks[0], "the server broke "
                            + block[0]
                            + " but the afterBlockBreak forward never reached mcMMO");
                })));
    }

    /**
     * Left-click {@code target} the way the client does (TODO.md §87.C3, C3-M1): a {@link ServerboundAttackPacket}, or
     * the {@code STAB} action when the held item is a piercing weapon (a spear), which the server answers by striking
     * along the player's look and which is the only way a spear hits (the server ignores an attack packet for one).
     * Waits first, on the server, for a full attack charge (the server drops a swing made early) and for the target's
     * hurt frames to run out. Then for the hit: the {@code allowDamage} forward moved AND the target's last damage is
     * the player's (or it died), so a swing the server dropped, or some other damage (a creature drying out), is never
     * read as the hit. A swing vanilla took nothing from at all (an armour stand handles its own hits) is a sweep skip;
     * anything else that never shows the hit is INCONCLUSIVE. The target's health just before the swing and where the
     * hit lands is remembered under {@code key + ".before"} and {@code key + ".after"}.
     */
    public static Step attack(String what, String key, Function<ScenarioContext, LivingEntity> target) {
        final boolean[] stab = new boolean[1];
        final int[] id = new int[1];
        final int[] damages = new int[1];
        final int[] polls = new int[1];
        final int[] charged = new int[1];
        final String[] seen = {"never polled"};
        return Step.sequence(what, List.of(
                Step.untilServer("a full attack charge and the target out of its hurt frames", ctx -> {
                    final LivingEntity living = target.apply(ctx);
                    Verdict.require(living.isAlive(), "the target is gone before the swing");
                    stab[0] = ctx.mainHand().has(DataComponents.PIERCING_WEAPON);
                    id[0] = living.getId();
                    ctx.remember(key + ".before", living.getHealth());
                    final float charge = ctx.player().getAttackStrengthScale(0.5F);
                    seen[0] = "charge " + charge + ", hurt time " + living.hurtTime;
                    // 🔴 Full on CHARGED_POLLS polls running, not one (§87.C3, fabricfloor-26.3: a wolf took a 64 %
                    // swing). The server resets the charge on the player's next tick after the held item changes,
                    // so a poll right after a scenario puts a weapon in hand still reads the old full charge.
                    charged[0] = charge >= 1.0F && living.hurtTime == 0 ? charged[0] + 1 : 0;
                    return charged[0] >= CHARGED_POLLS;
                }, CHARGE_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE, () -> seen[0]),
                Step.client("swing", ctx -> {
                    damages[0] = ctx.forwards("allowDamage");
                    send(ctx, stab[0]
                            ? new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.STAB,
                                    BlockPos.ZERO, Direction.DOWN)
                            : new ServerboundAttackPacket(id[0]));
                }),
                // Read where the hit lands, in the same server poll, so no later tick moves the health first.
                Step.untilServer("the hit reached mcMMO", ctx -> {
                    final LivingEntity living = target.apply(ctx);
                    final DamageSource last = living.getLastDamageSource();
                    final boolean ours = !living.isAlive() || (last != null && last.getEntity() == ctx.player());
                    if (ctx.forwards("allowDamage") > damages[0] && ours) {
                        Health.atTheHit(ctx, key, id[0], damages[0]);
                        Health.afterTheHit(ctx, key, id[0], damages[0], living.getHealth());
                        // Its velocity in the same poll: Greater Impact's fling (TODO.md §87.E7a-2).
                        ctx.remember(key + ".v", living.getDeltaMovement());
                        // How many damage forwards the swing produced (1 is one hit): named when a score fails.
                        ctx.remember(key + ".forwards", ctx.forwards("allowDamage") - damages[0]);
                        return true;
                    }
                    if (++polls[0] >= HIT_TIMEOUT_TICKS && living.isAlive()
                            && living.getHealth() == ctx.recallFloat(key + ".before")) {
                        Verdict.testableOnlyIf(false, "vanilla took nothing from the swing ("
                                + (ctx.forwards("allowDamage") - damages[0]) + " damage forwards, last damage "
                                + (last == null ? "none" : last.getMsgId()) + ")");
                    }
                    return false;
                }, HIT_TIMEOUT_TICKS + 5, Verdict.Kind.INCONCLUSIVE)));
    }

    /**
     * Right-click {@code target} with the main hand, as the client does (TODO.md §87.C5a, C5-M8): one
     * {@link ServerboundInteractPacket} carrying where on the creature the click landed (its middle, relative to its
     * position), not sneaking. The server runs {@code ServerPlayer.interactOn}, where every loader's {@code useEntity}
     * forward fires (§87.A M2). Resent like {@link #useItemOn} when that forward has not moved, up to
     * {@link #USE_ATTEMPTS} times, each resend named in the verdict.
     */
    public static Step interact(String what, Function<ScenarioContext, Entity> target) {
        return new Step() {
            private int before;
            private int attempts;
            private int waited;

            @Override
            public boolean tick(ScenarioContext ctx) {
                if (attempts > 0 && ctx.forwards("useEntity") > before) {
                    if (attempts > 1) {
                        ctx.note(what + ": the interact was resent " + (attempts - 1) + "x before it reached mcMMO");
                    }
                    return true;
                }
                if (attempts == 0 || ++waited >= USE_RETRY_TICKS) {
                    Verdict.require(attempts < USE_ATTEMPTS, "the useEntity forward never reached mcMMO in "
                            + USE_ATTEMPTS + " interact packets");
                    before = ctx.forwards("useEntity");
                    final Entity entity = target.apply(ctx);
                    send(ctx, new ServerboundInteractPacket(entity.getId(), InteractionHand.MAIN_HAND,
                            new Vec3(0.0D, entity.getBbHeight() / 2.0D, 0.0D), false));
                    attempts++;
                    waited = 0;
                }
                return false;
            }

            @Override
            public String what() {
                return what + " (interact " + attempts + " of " + USE_ATTEMPTS + ")";
            }
        };
    }

    /**
     * One left-click on the block at {@code pos}, as a super-ability strike (TODO.md §87.D1): START_DESTROY_BLOCK, then,
     * once the {@code attackBlock} forward has moved (INCONCLUSIVE when it never does), ABORT_DESTROY_BLOCK, so vanilla
     * mines nothing more. A block gone afterwards was taken by the strike itself: an insta-break, or a tool fast enough
     * to break it on the first tick.
     */
    public static Step strike(String what, Function<ScenarioContext, BlockPos> pos, Direction face) {
        final int[] attacks = new int[1];
        return Step.sequence(what, List.of(
                Step.client("send START_DESTROY_BLOCK", ctx -> {
                    attacks[0] = ctx.forwards("attackBlock");
                    send(ctx, new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK,
                            pos.apply(ctx), face, 0));
                }),
                Step.untilServer("the strike reached mcMMO", ctx -> ctx.forwards("attackBlock") > attacks[0],
                        HIT_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE),
                Step.client("send ABORT_DESTROY_BLOCK", ctx -> send(ctx, new ServerboundPlayerActionPacket(
                        ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK, pos.apply(ctx), face, 0)))));
    }

    /**
     * A command the player types ({@code command} without its slash): a real unsigned command packet, through the
     * server's own chat-command handler (TODO.md §87.D1).
     */
    public static Step command(String what, String command) {
        return Step.client(what, ctx -> send(ctx, new ServerboundChatCommandPacket(command)));
    }

    private static void send(ScenarioContext ctx, Packet<?> packet) {
        Verdict.require(ctx.minecraft().getConnection() != null, "the client has no connection to send on");
        ctx.minecraft().getConnection().send(packet);
    }
}
