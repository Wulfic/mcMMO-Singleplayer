package com.gmail.nossr50.clientsmoke.probe;

import com.gmail.nossr50.loader.LoaderEvents;
import net.minecraft.world.InteractionResult;

/**
 * The loader's {@link LoaderEvents}, with every handler mcMMO registers wrapped so that it records its forward's name
 * and then runs unchanged. Each loader's probe mixin ({@code McMMONeoForgeProbeMixin}, {@code McMMOFabricProbeMixin})
 * hands this to {@code McMMOMod.init} in place of the real one, so each count is a loader event that really reached a
 * mcMMO handler through that loader's own LoaderEvents. Shared by both probes (TODO.md 85.F F.3b); loader-free.
 */
public final class RecordingLoaderEvents implements LoaderEvents {

    /**
     * Gate 15's unhooked control (TODO.md §87.A decision 5): {@code unhooked} makes every GAMEPLAY forward (use,
     * attack, break, damage, death, respawn) record and then return the loader's neutral answer without running
     * mcMMO's handler. The loader event still fires and is still counted, so a scenario's action is proven to have
     * happened, and mcMMO never hears it: every scenario must then FAIL. Lifecycle, join, disconnect, ticks, reloads
     * and commands still run, so the world, the session and the profile exist as in a real run.
     */
    public static final String CONTROL_PROPERTY = "mcmmo.scenarios.control";

    private static volatile boolean controlActive;

    private final LoaderEvents delegate;
    private final boolean unhooked;

    public RecordingLoaderEvents(LoaderEvents delegate) {
        this.delegate = delegate;
        this.unhooked = controlRequested();
        if (unhooked) {
            controlActive = true;
            ProbeRun.LOGGER.warn("mcMMO probe: UNHOOKED CONTROL ({}=unhooked): gameplay forwards are counted and "
                    + "never reach mcMMO", CONTROL_PROPERTY);
        }
    }

    /** The harness asked for the unhooked control. */
    public static boolean controlRequested() {
        return "unhooked".equals(System.getProperty(CONTROL_PROPERTY));
    }

    /** A recorder in this JVM was built in control mode, so the control really took effect. */
    public static boolean controlActive() {
        return controlActive;
    }

    @Override
    public void onUseBlock(UseBlock handler) {
        delegate.onUseBlock((player, level, hand, hit) -> {
            ProbeRecorder.record("useBlock");
            return unhooked ? InteractionResult.PASS : handler.interact(player, level, hand, hit);
        });
    }

    @Override
    public void onUseItem(UseItem handler) {
        delegate.onUseItem((player, level, hand) -> {
            ProbeRecorder.record("useItem");
            return unhooked ? InteractionResult.PASS : handler.interact(player, level, hand);
        });
    }

    @Override
    public void onAttackBlock(AttackBlock handler) {
        delegate.onAttackBlock((player, level, hand, pos, direction) -> {
            ProbeRecorder.record("attackBlock");
            return unhooked ? InteractionResult.PASS : handler.interact(player, level, hand, pos, direction);
        });
    }

    @Override
    public void onUseEntity(UseEntity handler) {
        delegate.onUseEntity((player, level, hand, entity, hit) -> {
            ProbeRecorder.record("useEntity");
            return unhooked ? InteractionResult.PASS : handler.interact(player, level, hand, entity, hit);
        });
    }

    @Override
    public void onBeforeBlockBreak(BeforeBlockBreak handler) {
        delegate.onBeforeBlockBreak((level, player, pos, state, blockEntity) -> {
            ProbeRecorder.record("beforeBlockBreak");
            return unhooked || handler.beforeBlockBreak(level, player, pos, state, blockEntity);
        });
    }

    @Override
    public void onAfterBlockBreak(AfterBlockBreak handler) {
        delegate.onAfterBlockBreak((level, player, pos, state, blockEntity) -> {
            ProbeRecorder.record("afterBlockBreak");
            if (!unhooked) {
                handler.afterBlockBreak(level, player, pos, state, blockEntity);
            }
        });
    }

    @Override
    public void onAllowDamage(AllowDamage handler) {
        delegate.onAllowDamage((entity, source, amount) -> {
            ProbeRecorder.record("allowDamage");
            ProbeRecorder.recordDamage(entity.getId(), entity.getHealth());
            return unhooked || handler.allowDamage(entity, source, amount);
        });
    }

    @Override
    public void onAfterDeath(AfterDeath handler) {
        delegate.onAfterDeath((entity, source) -> {
            ProbeRecorder.record("afterDeath");
            if (!unhooked) {
                handler.afterDeath(entity, source);
            }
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
            if (!unhooked) {
                handler.afterRespawn(newPlayer, alive);
            }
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
