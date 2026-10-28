package com.gmail.nossr50.neoforge;

import com.gmail.nossr50.loader.LoaderEvents;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * {@link LoaderEvents} on NeoForge: each call adds one listener to {@link NeoForge#EVENT_BUS}, at NORMAL
 * priority, so the bus runs them in mcMMO's call order. The mapping and every timing difference from
 * Fabric is in TODO.md "85.G — plan", read from NeoForge's patched sources.
 *
 * <p>The interaction forwards keep Fabric's "first non-{@code PASS} wins" without a check of their own: a
 * listener added without {@code receiveCanceled} never sees an event an earlier listener cancelled.
 *
 * <p>The two block-break hooks are not NeoForge events: the 26.1.2 pin has only {@code BreakBlockEvent} and
 * the 26.1 betas only {@code BlockEvent.BreakEvent}, so one jar can name neither. {@link NeoForgeBlockBreaks}
 * holds them, and {@code NeoForgeBlockBreakMixin} fires them where Fabric API does.
 */
final class NeoForgeLoaderEvents implements LoaderEvents {

    @Override
    public void onUseBlock(UseBlock handler) {
        NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.RightClickBlock.class, event -> {
            final InteractionResult result = handler.interact(event.getEntity(), event.getLevel(),
                    event.getHand(), event.getHitVec());
            if (result != InteractionResult.PASS) {
                event.setCanceled(true);
                event.setCancellationResult(result);
            }
        });
    }

    @Override
    public void onUseItem(UseItem handler) {
        NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.RightClickItem.class, event -> {
            final InteractionResult result = handler.interact(event.getEntity(), event.getLevel(),
                    event.getHand());
            if (result != InteractionResult.PASS) {
                event.setCanceled(true);
                event.setCancellationResult(result);
            }
        });
    }

    /**
     * The start of a break only, as Fabric API's {@code AttackBlockCallback}. On a non-{@code PASS} result the
     * server resends the block and its block entity before cancelling, as Fabric API does: NeoForge's own cancel
     * path returns without telling the client, which has already started to break it.
     */
    @Override
    public void onAttackBlock(AttackBlock handler) {
        NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.LeftClickBlock.class, event -> {
            if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) {
                return;
            }
            final InteractionResult result = handler.interact(event.getEntity(), event.getLevel(),
                    InteractionHand.MAIN_HAND, event.getPos(), event.getFace());
            if (result == InteractionResult.PASS) {
                return;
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
            event.setCanceled(true);
        });
    }

    /**
     * Fabric API passes the hit at the clicked point in world space, the event's local position plus the entity's.
     * 26.2 merged NeoForge's two entity events into one that carries it; on 26.1.2 the "specific" event carries
     * it and the plain one has none, which Fabric reports as a {@code null} hit.
     */
    @Override
    public void onUseEntity(UseEntity handler) {
        //? if >=26.2 {
        NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.EntityInteract.class, event -> {
            final Entity target = event.getTarget();
            final InteractionResult result = handler.interact(event.getEntity(), event.getLevel(),
                    event.getHand(), target, worldHit(target, event.getLocation()));
            if (result != InteractionResult.PASS) {
                event.setCanceled(true);
                event.setCancellationResult(result);
            }
        });
        //?} else {
        /*NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.EntityInteractSpecific.class, event -> {
            final Entity target = event.getTarget();
            final InteractionResult result = handler.interact(event.getEntity(), event.getLevel(),
                    event.getHand(), target, worldHit(target, event.getLocalPos()));
            if (result != InteractionResult.PASS) {
                event.setCanceled(true);
                event.setCancellationResult(result);
            }
        });
        NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.EntityInteract.class, event -> {
            final InteractionResult result = handler.interact(event.getEntity(), event.getLevel(),
                    event.getHand(), event.getTarget(), null);
            if (result != InteractionResult.PASS) {
                event.setCanceled(true);
                event.setCancellationResult(result);
            }
        });
        *///?}
    }

    private static EntityHitResult worldHit(Entity target, Vec3 local) {
        return new EntityHitResult(target, local.add(target.getX(), target.getY(), target.getZ()));
    }

    @Override
    public void onBeforeBlockBreak(BeforeBlockBreak handler) {
        NeoForgeBlockBreaks.addBefore(handler);
    }

    @Override
    public void onAfterBlockBreak(AfterBlockBreak handler) {
        NeoForgeBlockBreaks.addAfter(handler);
    }

    /** Fires at the line Fabric API's {@code ALLOW_DAMAGE} does, before {@code isSleeping()} in {@code hurtServer}. */
    @Override
    public void onAllowDamage(AllowDamage handler) {
        NeoForge.EVENT_BUS.addListener(LivingIncomingDamageEvent.class, event -> {
            if (!handler.allowDamage(event.getEntity(), event.getSource(), event.getAmount())) {
                event.setCanceled(true);
            }
        });
    }

    /**
     * ⚠️ Timing differs from Fabric, stated rather than hidden: {@code LivingDeathEvent} fires at the top of
     * {@code die()}, before the loot drops, and Fabric API's {@code AFTER_DEATH} after them. Neither handler
     * (Hunter's counters, Archery's arrow returns) reads the loot. LOWEST, so another mod's cancel is seen first,
     * and a cancelled death (the entity lives) is never reported.
     */
    @Override
    public void onAfterDeath(AfterDeath handler) {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, LivingDeathEvent.class, event -> {
            if (!event.getEntity().level().isClientSide()) {
                handler.afterDeath(event.getEntity(), event.getSource());
            }
        });
    }

    /**
     * 🔴 {@code ServerAboutToStartEvent}, not {@code ServerStartingEvent}. Fabric API's {@code SERVER_STARTING}
     * fires before {@code loadLevel}; NeoForge's {@code ServerStartingEvent} after it, so the spawn chunks would
     * load before mcMMO binds its session and placed-block store.
     */
    @Override
    public void onServerStarting(ServerHook handler) {
        NeoForge.EVENT_BUS.addListener(ServerAboutToStartEvent.class, event -> handler.on(event.getServer()));
    }

    @Override
    public void onServerStarted(ServerHook handler) {
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, event -> handler.on(event.getServer()));
    }

    @Override
    public void onServerStopping(ServerHook handler) {
        NeoForge.EVENT_BUS.addListener(ServerStoppingEvent.class, event -> handler.on(event.getServer()));
    }

    @Override
    public void onEndServerTick(ServerHook handler) {
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, event -> handler.on(event.getServer()));
    }

    /**
     * A datapack sync to every player ({@code getPlayer() == null}) happens once per successful {@code /reload},
     * where Fabric API fires {@code END_DATA_PACK_RELOAD}. A failed reload syncs nothing, so {@code success} is
     * always true here; mcMMO ignores it. {@code TagsUpdatedEvent} is not used: it became sealed in 26.3.
     */
    @Override
    public void onEndDataPackReload(DataPackReload handler) {
        NeoForge.EVENT_BUS.addListener(OnDatapackSyncEvent.class, event -> {
            if (event.getPlayer() == null) {
                handler.endDataPackReload(event.getPlayerList().getServer(), true);
            }
        });
    }

    @Override
    public void onPlayerJoin(PlayerHook handler) {
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                handler.on(player);
            }
        });
    }

    @Override
    public void onPlayerDisconnect(PlayerHook handler) {
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                handler.on(player);
            }
        });
    }

    /** {@code alive} is Fabric's "the player came back from the End", NeoForge's {@code isEndConquered()}. */
    @Override
    public void onAfterRespawn(AfterRespawn handler) {
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerRespawnEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                handler.afterRespawn(player, event.isEndConquered());
            }
        });
    }

    @Override
    public void onRegisterCommands(CommandRegistration handler) {
        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, event ->
                handler.register(event.getDispatcher(), event.getBuildContext(), event.getCommandSelection()));
    }
}
