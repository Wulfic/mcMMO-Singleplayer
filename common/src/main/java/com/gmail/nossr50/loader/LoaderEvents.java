package com.gmail.nossr50.loader;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Every game event mcMMO listens to, as a loader-free registration surface. Each loader implements
 * this once by forwarding to its own event bus; mcMMO's listeners call it from their
 * {@code register(LoaderEvents)} and {@code McMMOMod.init} calls those in one fixed order.
 *
 * <p><b>Registration order is behaviour.</b> A loader runs an event's handlers in the order they
 * were registered, and for the interaction callbacks the first handler that does not return
 * {@link InteractionResult#PASS} wins. An implementation must keep that order: forward each call
 * straight to the loader's event, never batch or sort.
 *
 * <p>Every parameter is a Minecraft type. Where a loader hands its handler a type of its own (Fabric's
 * join event passes a packet handler and a packet sender), the implementation unwraps it to the type
 * mcMMO reads.
 */
public interface LoaderEvents {

    /** Right-click on a block, both logical sides. The first non-{@code PASS} result wins. */
    @FunctionalInterface
    interface UseBlock {
        InteractionResult interact(Player player, Level level, InteractionHand hand, BlockHitResult hit);
    }

    /** Right-click with an item, both logical sides. The first non-{@code PASS} result wins. */
    @FunctionalInterface
    interface UseItem {
        InteractionResult interact(Player player, Level level, InteractionHand hand);
    }

    /** Left-click on a block (the start of block damage), both logical sides. */
    @FunctionalInterface
    interface AttackBlock {
        InteractionResult interact(Player player, Level level, InteractionHand hand, BlockPos pos,
                Direction direction);
    }

    /** Right-click on an entity, both logical sides. The first non-{@code PASS} result wins. */
    @FunctionalInterface
    interface UseEntity {
        InteractionResult interact(Player player, Level level, InteractionHand hand, Entity entity,
                @Nullable EntityHitResult hit);
    }

    /** A player is about to break a block, server side. {@code false} cancels the break. */
    @FunctionalInterface
    interface BeforeBlockBreak {
        boolean beforeBlockBreak(Level level, Player player, BlockPos pos, BlockState state,
                @Nullable BlockEntity blockEntity);
    }

    /** A player broke a block, server side. */
    @FunctionalInterface
    interface AfterBlockBreak {
        void afterBlockBreak(Level level, Player player, BlockPos pos, BlockState state,
                @Nullable BlockEntity blockEntity);
    }

    /** A living entity is about to take damage, server side. {@code false} cancels the damage. */
    @FunctionalInterface
    interface AllowDamage {
        boolean allowDamage(LivingEntity entity, DamageSource source, float amount);
    }

    /** A living entity died, server side. */
    @FunctionalInterface
    interface AfterDeath {
        void afterDeath(LivingEntity entity, DamageSource source);
    }

    /** A server lifecycle point or the end of a server tick. */
    @FunctionalInterface
    interface ServerHook {
        void on(MinecraftServer server);
    }

    /** The end of a data-pack reload; {@code success} is whether the new packs were applied. */
    @FunctionalInterface
    interface DataPackReload {
        void endDataPackReload(MinecraftServer server, boolean success);
    }

    /** A player joined (ready to play) or left the server. */
    @FunctionalInterface
    interface PlayerHook {
        void on(ServerPlayer player);
    }

    /**
     * A player respawned: {@code newPlayer} is the new entity, {@code alive} is false after a death.
     * There is no old player: NeoForge's respawn event does not carry one (TODO.md 85.G).
     */
    @FunctionalInterface
    interface AfterRespawn {
        void afterRespawn(ServerPlayer newPlayer, boolean alive);
    }

    /** The server's command tree is being built. */
    @FunctionalInterface
    interface CommandRegistration {
        void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context,
                Commands.CommandSelection selection);
    }

    void onUseBlock(UseBlock handler);

    void onUseItem(UseItem handler);

    void onAttackBlock(AttackBlock handler);

    void onUseEntity(UseEntity handler);

    void onBeforeBlockBreak(BeforeBlockBreak handler);

    void onAfterBlockBreak(AfterBlockBreak handler);

    void onAllowDamage(AllowDamage handler);

    void onAfterDeath(AfterDeath handler);

    void onServerStarting(ServerHook handler);

    void onServerStarted(ServerHook handler);

    void onServerStopping(ServerHook handler);

    void onEndServerTick(ServerHook handler);

    void onEndDataPackReload(DataPackReload handler);

    void onPlayerJoin(PlayerHook handler);

    void onPlayerDisconnect(PlayerHook handler);

    void onAfterRespawn(AfterRespawn handler);

    void onRegisterCommands(CommandRegistration handler);
}
