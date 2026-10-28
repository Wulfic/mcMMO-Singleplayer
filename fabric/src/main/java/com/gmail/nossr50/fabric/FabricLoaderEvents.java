package com.gmail.nossr50.fabric;

import com.gmail.nossr50.loader.LoaderEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

/**
 * {@link LoaderEvents} on Fabric API: each call registers straight onto the Fabric event, so Fabric's
 * registration order is mcMMO's call order.
 */
final class FabricLoaderEvents implements LoaderEvents {

    @Override
    public void onUseBlock(UseBlock handler) {
        UseBlockCallback.EVENT.register(handler::interact);
    }

    @Override
    public void onUseItem(UseItem handler) {
        UseItemCallback.EVENT.register(handler::interact);
    }

    @Override
    public void onAttackBlock(AttackBlock handler) {
        AttackBlockCallback.EVENT.register(handler::interact);
    }

    @Override
    public void onUseEntity(UseEntity handler) {
        UseEntityCallback.EVENT.register(handler::interact);
    }

    @Override
    public void onBeforeBlockBreak(BeforeBlockBreak handler) {
        PlayerBlockBreakEvents.BEFORE.register(handler::beforeBlockBreak);
    }

    @Override
    public void onAfterBlockBreak(AfterBlockBreak handler) {
        PlayerBlockBreakEvents.AFTER.register(handler::afterBlockBreak);
    }

    @Override
    public void onAllowDamage(AllowDamage handler) {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(handler::allowDamage);
    }

    @Override
    public void onAfterDeath(AfterDeath handler) {
        ServerLivingEntityEvents.AFTER_DEATH.register(handler::afterDeath);
    }

    @Override
    public void onServerStarting(ServerHook handler) {
        ServerLifecycleEvents.SERVER_STARTING.register(handler::on);
    }

    @Override
    public void onServerStarted(ServerHook handler) {
        ServerLifecycleEvents.SERVER_STARTED.register(handler::on);
    }

    @Override
    public void onServerStopping(ServerHook handler) {
        ServerLifecycleEvents.SERVER_STOPPING.register(handler::on);
    }

    @Override
    public void onEndServerTick(ServerHook handler) {
        ServerTickEvents.END_SERVER_TICK.register(handler::on);
    }

    @Override
    public void onEndDataPackReload(DataPackReload handler) {
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register(
                (server, resourceManager, success) -> handler.endDataPackReload(server, success));
    }

    @Override
    public void onPlayerJoin(PlayerHook handler) {
        ServerPlayConnectionEvents.JOIN.register((packetListener, sender, server) ->
                handler.on(packetListener.player));
    }

    @Override
    public void onPlayerDisconnect(PlayerHook handler) {
        ServerPlayConnectionEvents.DISCONNECT.register((packetListener, server) ->
                handler.on(packetListener.player));
    }

    @Override
    public void onAfterRespawn(AfterRespawn handler) {
        ServerPlayerEvents.AFTER_RESPAWN.register(
                (oldPlayer, newPlayer, alive) -> handler.afterRespawn(newPlayer, alive));
    }

    @Override
    public void onRegisterCommands(CommandRegistration handler) {
        CommandRegistrationCallback.EVENT.register(handler::register);
    }
}
