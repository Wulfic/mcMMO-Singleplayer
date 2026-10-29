package com.gmail.nossr50.clientsmoke.probe;

import com.gmail.nossr50.loader.LoaderEvents;

/**
 * The loader's {@link LoaderEvents}, with every handler mcMMO registers wrapped so that it records its forward's name
 * and then runs unchanged. Each loader's probe mixin ({@code McMMONeoForgeProbeMixin}, {@code McMMOFabricProbeMixin})
 * hands this to {@code McMMOMod.init} in place of the real one, so each count is a loader event that really reached a
 * mcMMO handler through that loader's own LoaderEvents. Shared by both probes (TODO.md 85.F F.3b); loader-free.
 */
public final class RecordingLoaderEvents implements LoaderEvents {

    private final LoaderEvents delegate;

    public RecordingLoaderEvents(LoaderEvents delegate) {
        this.delegate = delegate;
    }

    @Override
    public void onUseBlock(UseBlock handler) {
        delegate.onUseBlock((player, level, hand, hit) -> {
            ProbeRecorder.record("useBlock");
            return handler.interact(player, level, hand, hit);
        });
    }

    @Override
    public void onUseItem(UseItem handler) {
        delegate.onUseItem((player, level, hand) -> {
            ProbeRecorder.record("useItem");
            return handler.interact(player, level, hand);
        });
    }

    @Override
    public void onAttackBlock(AttackBlock handler) {
        delegate.onAttackBlock((player, level, hand, pos, direction) -> {
            ProbeRecorder.record("attackBlock");
            return handler.interact(player, level, hand, pos, direction);
        });
    }

    @Override
    public void onUseEntity(UseEntity handler) {
        delegate.onUseEntity((player, level, hand, entity, hit) -> {
            ProbeRecorder.record("useEntity");
            return handler.interact(player, level, hand, entity, hit);
        });
    }

    @Override
    public void onBeforeBlockBreak(BeforeBlockBreak handler) {
        delegate.onBeforeBlockBreak((level, player, pos, state, blockEntity) -> {
            ProbeRecorder.record("beforeBlockBreak");
            return handler.beforeBlockBreak(level, player, pos, state, blockEntity);
        });
    }

    @Override
    public void onAfterBlockBreak(AfterBlockBreak handler) {
        delegate.onAfterBlockBreak((level, player, pos, state, blockEntity) -> {
            ProbeRecorder.record("afterBlockBreak");
            handler.afterBlockBreak(level, player, pos, state, blockEntity);
        });
    }

    @Override
    public void onAllowDamage(AllowDamage handler) {
        delegate.onAllowDamage((entity, source, amount) -> {
            ProbeRecorder.record("allowDamage");
            return handler.allowDamage(entity, source, amount);
        });
    }

    @Override
    public void onAfterDeath(AfterDeath handler) {
        delegate.onAfterDeath((entity, source) -> {
            ProbeRecorder.record("afterDeath");
            handler.afterDeath(entity, source);
        });
    }

    @Override
    public void onServerStarting(ServerHook handler) {
        delegate.onServerStarting(server -> {
            ProbeRecorder.record("serverStarting");
            handler.on(server);
        });
    }

    @Override
    public void onServerStarted(ServerHook handler) {
        delegate.onServerStarted(server -> {
            ProbeRecorder.record("serverStarted");
            handler.on(server);
        });
    }

    @Override
    public void onServerStopping(ServerHook handler) {
        delegate.onServerStopping(server -> {
            ProbeRecorder.record("serverStopping");
            handler.on(server);
        });
    }

    @Override
    public void onEndServerTick(ServerHook handler) {
        delegate.onEndServerTick(server -> {
            ProbeRecorder.record("endServerTick");
            handler.on(server);
        });
    }

    @Override
    public void onEndDataPackReload(DataPackReload handler) {
        delegate.onEndDataPackReload((server, success) -> {
            ProbeRecorder.record("endDataPackReload");
            handler.endDataPackReload(server, success);
        });
    }

    @Override
    public void onPlayerJoin(PlayerHook handler) {
        delegate.onPlayerJoin(player -> {
            ProbeRecorder.record("playerJoin");
            handler.on(player);
        });
    }

    @Override
    public void onPlayerDisconnect(PlayerHook handler) {
        delegate.onPlayerDisconnect(player -> {
            ProbeRecorder.record("playerDisconnect");
            handler.on(player);
        });
    }

    @Override
    public void onAfterRespawn(AfterRespawn handler) {
        delegate.onAfterRespawn((newPlayer, alive) -> {
            ProbeRecorder.record("afterRespawn");
            handler.afterRespawn(newPlayer, alive);
        });
    }

    @Override
    public void onRegisterCommands(CommandRegistration handler) {
        delegate.onRegisterCommands((dispatcher, context, selection) -> {
            ProbeRecorder.record("registerCommands");
            handler.register(dispatcher, context, selection);
        });
    }
}
