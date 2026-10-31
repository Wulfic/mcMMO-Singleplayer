package com.gmail.nossr50.forge;

import com.gmail.nossr50.loader.LoaderEvents;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;

/**
 * {@link LoaderEvents} on Forge's EventBus 7: each call adds one listener to its event's own {@code BUS}, at normal
 * priority, so each bus runs them in mcMMO's call order. The mapping and every timing difference from Fabric is in
 * TODO.md "85.H — plan", read from Forge's patches for every pin.
 *
 * <p>The interaction forwards keep Fabric's "first non-{@code PASS} wins" without a check of their own: a listener
 * returning {@code true} cancels the event, and EventBus 7 runs no later normal listener on a cancelled one.
 *
 * <p>The two block-break hooks and the damage veto are mixins, not Forge events (ruling 6): Forge's
 * {@code BreakEvent} and {@code LivingAttackEvent} fire at the head of their methods, not where Fabric API's do.
 * {@link ForgeMixinHooks} holds those handlers.
 */
final class ForgeLoaderEvents implements LoaderEvents {

    @Override
    public void onUseBlock(UseBlock handler) {
        PlayerInteractEvent.RightClickBlock.BUS.addListener(event -> {
            final InteractionResult result = handler.interact(event.getEntity(), event.getLevel(),
                    event.getHand(), event.getHitVec());
            if (result == InteractionResult.PASS) {
                return false;
            }
            event.setCancellationResult(result);
            return true;
        });
    }

    @Override
    public void onUseItem(UseItem handler) {
        PlayerInteractEvent.RightClickItem.BUS.addListener(event -> {
            final InteractionResult result = handler.interact(event.getEntity(), event.getLevel(), event.getHand());
            if (result == InteractionResult.PASS) {
                return false;
            }
            event.setCancellationResult(result);
            return true;
        });
    }

    /**
     * The start of a break only, as Fabric API's {@code AttackBlockCallback}. On a non-{@code PASS} result the server
     * resends the block and its block entity before cancelling, as Fabric API does: Forge's own cancel path returns
     * from {@code handleBlockBreakAction} without telling the client, which has already started to break it.
     */
    @Override
    public void onAttackBlock(AttackBlock handler) {
        PlayerInteractEvent.LeftClickBlock.BUS.addListener(event -> {
            if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) {
                return false;
            }
            final InteractionResult result = handler.interact(event.getEntity(), event.getLevel(),
                    InteractionHand.MAIN_HAND, event.getPos(), event.getFace());
            if (result == InteractionResult.PASS) {
                return false;
            }
            if (event.getEntity() instanceof ServerPlayer player) {
                player.connection.send(new ClientboundBlockUpdatePacket(event.getLevel(), event.getPos()));
                if (event.getLevel().getBlockState(event.getPos()).hasBlockEntity()) {
                    final BlockEntity blockEntity = event.getLevel().getBlockEntity(event.getPos());
                    if (blockEntity != null && blockEntity.getUpdatePacket() != null) {
                        player.connection.send(blockEntity.getUpdatePacket());
                    }
                }
            }
            return true;
        });
    }

    /**
     * Forge fires {@code EntityInteractSpecific} inside {@code Player.interactOn}, with the clicked point local to the
     * entity, on every pin (62 to 66). Fabric API passes it in world space: the local point plus the entity's
     * position, as on NeoForge.
     */
    @Override
    public void onUseEntity(UseEntity handler) {
        PlayerInteractEvent.EntityInteractSpecific.BUS.addListener(event -> {
            final Entity target = event.getTarget();
            final InteractionResult result = handler.interact(event.getEntity(), event.getLevel(), event.getHand(),
                    target, new EntityHitResult(target,
                            event.getLocalPos().add(target.getX(), target.getY(), target.getZ())));
            if (result == InteractionResult.PASS) {
                return false;
            }
            event.setCancellationResult(result);
            return true;
        });
    }

    @Override
    public void onBeforeBlockBreak(BeforeBlockBreak handler) {
        ForgeMixinHooks.addBeforeBreak(handler);
    }

    @Override
    public void onAfterBlockBreak(AfterBlockBreak handler) {
        ForgeMixinHooks.addAfterBreak(handler);
    }

    @Override
    public void onAllowDamage(AllowDamage handler) {
        ForgeMixinHooks.addAllowDamage(handler);
    }

    /**
     * ⚠️ Timing differs from Fabric, stated rather than hidden: {@code LivingDeathEvent} fires at the top of
     * {@code die()}, before the loot drops, and Fabric API's {@code AFTER_DEATH} after them (NeoForge has the same
     * difference). Neither handler (Hunter's counters, Archery's arrow returns) reads the loot. LOWEST, as on
     * NeoForge, so the other mods' cancels come first, and a cancelled death (the entity lives) never reaches it:
     * EventBus 7 runs no later listener on a cancelled event.
     *
     * <p>🔴 Not a monitor ({@code (event, cancelled) ->}). EventBus 7 (7.0.1 – 7.0.6, every pin) installs a no-op
     * invoker on a cancellable bus whose normal-listener list is empty, and keeps monitors in a separate list, so a
     * monitor that is the bus's only listener NEVER runs. mcMMO's afterDeath was that monitor until H.2's probe
     * failed on it (TODO.md 85.H M22a).
     */
    @Override
    public void onAfterDeath(AfterDeath handler) {
        LivingDeathEvent.BUS.addListener(Priority.LOWEST, event -> {
            if (!event.getEntity().level().isClientSide()) {
                handler.afterDeath(event.getEntity(), event.getSource());
            }
            return false;
        });
    }

    /**
     * 🔴 {@code ServerAboutToStartEvent}, not {@code ServerStartingEvent}: Fabric API's {@code SERVER_STARTING} fires
     * before {@code loadLevel}, and so does this one, on the dedicated and the integrated server alike (read from the
     * patches). Forge's {@code ServerStartingEvent} fires after it, so the spawn chunks would load before mcMMO binds
     * its session and placed-block store.
     */
    @Override
    public void onServerStarting(ServerHook handler) {
        ServerAboutToStartEvent.BUS.addListener(event -> handler.on(event.getServer()));
    }

    @Override
    public void onServerStarted(ServerHook handler) {
        ServerStartedEvent.BUS.addListener(event -> handler.on(event.getServer()));
    }

    @Override
    public void onServerStopping(ServerHook handler) {
        ServerStoppingEvent.BUS.addListener(event -> handler.on(event.getServer()));
    }

    @Override
    public void onEndServerTick(ServerHook handler) {
        TickEvent.ServerTickEvent.Post.BUS.addListener(event -> handler.on(event.server()));
    }

    /**
     * A datapack sync to every player ({@code getPlayer() == null}) happens once per successful {@code /reload}, where
     * Fabric API fires {@code END_DATA_PACK_RELOAD}, as on NeoForge. A failed reload syncs nothing, so {@code success}
     * is always true here; mcMMO ignores it.
     */
    @Override
    public void onEndDataPackReload(DataPackReload handler) {
        OnDatapackSyncEvent.BUS.addListener(event -> {
            if (event.getPlayer() == null) {
                handler.endDataPackReload(event.getPlayerList().getServer(), true);
            }
        });
    }

    @Override
    public void onPlayerJoin(PlayerHook handler) {
        PlayerEvent.PlayerLoggedInEvent.BUS.addListener(event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                handler.on(player);
            }
        });
    }

    @Override
    public void onPlayerDisconnect(PlayerHook handler) {
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                handler.on(player);
            }
        });
    }

    /** {@code alive} is Fabric's "the player came back from the End", Forge's {@code isEndConquered()}. */
    @Override
    public void onAfterRespawn(AfterRespawn handler) {
        PlayerEvent.PlayerRespawnEvent.BUS.addListener(event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                handler.afterRespawn(player, event.isEndConquered());
            }
        });
    }

    @Override
    public void onRegisterCommands(CommandRegistration handler) {
        RegisterCommandsEvent.BUS.addListener(event ->
                handler.register(event.getDispatcher(), event.getBuildContext(), event.getCommandSelection()));
    }
}
