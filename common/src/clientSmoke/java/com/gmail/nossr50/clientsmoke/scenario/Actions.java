package com.gmail.nossr50.clientsmoke.scenario;

import java.util.List;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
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
                    Verdict.require(ctx.forwards("afterBlockBreak") > breaks[0], "the server broke " + block[0]
                            + " but the afterBlockBreak forward never reached mcMMO");
                })));
    }

    private static void send(ScenarioContext ctx, Packet<?> packet) {
        Verdict.require(ctx.minecraft().getConnection() != null, "the client has no connection to send on");
        ctx.minecraft().getConnection().send(packet);
    }
}
