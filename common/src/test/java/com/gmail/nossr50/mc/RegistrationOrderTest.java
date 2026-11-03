package com.gmail.nossr50.mc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gmail.nossr50.config.settings.McMMOSettingsSpec;
import com.gmail.nossr50.loader.LoaderEvents;
import com.gmail.nossr50.loader.TestLoader;
import com.gmail.nossr50.util.McTestRegistries;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pins the order {@link McMMOMod#init} registers every handler in, and which class registers each.
 *
 * <p>A loader runs an event's handlers in registration order, and for the interaction callbacks the
 * first non-{@code PASS} result wins: Super Ability's right-click readies a tool before Smelting,
 * Cooking, Repair or Alchemy see the click. Reordering two {@code register} calls is a gameplay
 * change that no other test sees, and with more than one loader the list exists once, here.
 *
 * <p>The expected list was copied from {@code McMMOMod.onInitialize} and each listener's
 * {@code register()} before the loader seam existed (85.E step E.1), so it is the order that shipped.
 */
class RegistrationOrderTest {

    private static final List<String> SHIPPED_ORDER = List.of(
            "serverStarting McMMOMod",
            "serverStopping McMMOMod",
            "endServerTick McMMOMod",
            "playerJoin PlayerSessionListener",
            "afterRespawn PlayerSessionListener",
            "playerDisconnect PlayerSessionListener",
            "registerCommands McMMOCommands",
            "beforeBlockBreak BlockBreakListener",
            "afterBlockBreak BlockBreakListener",
            "useBlock SuperAbilityListener",
            "useItem SuperAbilityListener",
            "attackBlock SuperAbilityListener",
            "useBlock SmeltingListener",
            "serverStarted SmeltingListener",
            "endDataPackReload SmeltingListener",
            "useBlock CookingListener",
            "useBlock RepairSalvageListener",
            "useBlock AlchemyListener",
            "allowDamage EntityDamageListener",
            "afterDeath ProjectileListener",
            "afterDeath HunterListener",
            "endServerTick PlayerMovementTracker",
            "playerDisconnect PlayerMovementTracker",
            "useItem SecondWindListener",
            "useItem SmokeBombListener",
            "useItem HerdsmansCallListener",
            "useEntity PetCombatModeListener");

    @BeforeAll
    static void bootstrapRegistries() {
        // Listener classes hold item and block constants, which need the registries to initialize.
        McTestRegistries.bootstrap();
        // init's boot line names the installed loader, and init registers settings.toml under its config dir.
        TestLoader.useConfigDir(configDir);
    }

    @AfterAll
    static void failClosedAgain() {
        TestLoader.clearConfigDir();
    }

    @TempDir
    static Path configDir;

    @Test
    void initRegistersEveryHandlerInTheShippedOrder() {
        final RecordingEvents events = new RecordingEvents();

        TestLoader.REGISTERED_CONFIGS.clear();
        McMMOMod.init(events);

        assertEquals(SHIPPED_ORDER, events.registered,
                "McMMOMod.init's registration order changed. Handlers of one event run in this order"
                        + " on every loader, so this is a gameplay change: update SHIPPED_ORDER only"
                        + " if the new order is intended.");
        assertEquals(List.of(McMMOSettingsSpec.FILE_NAME), TestLoader.REGISTERED_CONFIGS,
                "init must register settings.toml with the loader exactly once (TODO.md 85.R-am)");
    }

    /** Records each registration as "event RegisteringClass", in call order. */
    private static final class RecordingEvents implements LoaderEvents {

        private static final StackWalker WALKER =
                StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);

        final List<String> registered = new ArrayList<>();

        private void record(String event) {
            // Frame 0 is this method, frame 1 the on* method, frame 2 the class that registered.
            final Class<?> caller = WALKER.walk(frames -> frames.skip(2).findFirst()).orElseThrow()
                    .getDeclaringClass();
            registered.add(event + " " + caller.getSimpleName());
        }

        @Override
        public void onUseBlock(UseBlock handler) {
            record("useBlock");
        }

        @Override
        public void onUseItem(UseItem handler) {
            record("useItem");
        }

        @Override
        public void onAttackBlock(AttackBlock handler) {
            record("attackBlock");
        }

        @Override
        public void onUseEntity(UseEntity handler) {
            record("useEntity");
        }

        @Override
        public void onBeforeBlockBreak(BeforeBlockBreak handler) {
            record("beforeBlockBreak");
        }

        @Override
        public void onAfterBlockBreak(AfterBlockBreak handler) {
            record("afterBlockBreak");
        }

        @Override
        public void onAllowDamage(AllowDamage handler) {
            record("allowDamage");
        }

        @Override
        public void onAfterDeath(AfterDeath handler) {
            record("afterDeath");
        }

        @Override
        public void onServerStarting(ServerHook handler) {
            record("serverStarting");
        }

        @Override
        public void onServerStarted(ServerHook handler) {
            record("serverStarted");
        }

        @Override
        public void onServerStopping(ServerHook handler) {
            record("serverStopping");
        }

        @Override
        public void onEndServerTick(ServerHook handler) {
            record("endServerTick");
        }

        @Override
        public void onEndDataPackReload(DataPackReload handler) {
            record("endDataPackReload");
        }

        @Override
        public void onPlayerJoin(PlayerHook handler) {
            record("playerJoin");
        }

        @Override
        public void onPlayerDisconnect(PlayerHook handler) {
            record("playerDisconnect");
        }

        @Override
        public void onAfterRespawn(AfterRespawn handler) {
            record("afterRespawn");
        }

        @Override
        public void onRegisterCommands(CommandRegistration handler) {
            record("registerCommands");
        }
    }
}
