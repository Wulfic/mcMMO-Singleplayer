package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.clientsmoke.scenario.Scenario;
import com.gmail.nossr50.clientsmoke.scenario.ScenarioRegistry;
import com.gmail.nossr50.util.McTestRegistries;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Gate 15's registry (TODO.md §87.B, decision 7). {@code scripts/client-world-check.sh --scenarios} passes only when
 * the number of scenarios that RAN equals {@link ScenarioRegistry#EXPECTED_COUNT}; this holds the list to that same
 * number, so a scenario dropped from the list fails here and a run that stops early fails there.
 *
 * <p>🔴 Minecraft is bootstrapped HERE (TODO.md §87.E3a): a scenario may name a vanilla constant while it is built
 * ({@code AlchemyScenarios.placeClick}'s {@code Items.CARROT}), and in the game it always may. This guard used to pass
 * only when a sibling test class had bootstrapped first; run alone, or run first because Gradle schedules a class that
 * failed last time first, its {@code Items} failed to initialise and the poisoned class took a dozen other suites down
 * with it (measured: 12 failures in one full run).
 */
class ScenarioRegistryTest {

    private static final String ID_SHAPE = "[a-z][a-z_]*(\\.[a-z][a-z_]*)+";

    @BeforeAll
    static void bootstrapMinecraft() {
        McTestRegistries.bootstrap();
    }

    @Test
    void theRegistryHoldsExactlyTheCommittedCount() {
        assertEquals(ScenarioRegistry.EXPECTED_COUNT, ScenarioRegistry.all().size(),
                "ScenarioRegistry.all() and EXPECTED_COUNT disagree: change both together");
    }

    @Test
    void everyScenarioHasAUniqueWellFormedIdAndSteps() {
        final List<Scenario> all = ScenarioRegistry.all();
        final Map<String, Scenario> byId = byId(all);
        assertEquals(all.size(), byId.size(), "two scenarios share an id");
        for (Scenario scenario : byId.values()) {
            assertTrue(scenario.id().matches(ID_SHAPE), scenario.id() + " is not <skill>.<feature>[.<variant>]");
            assertFalse(scenario.steps().isEmpty(), scenario.id() + " has no steps");
        }
    }

    /** Decision 5(b): every scenario states its converse; a named twin exists and names this scenario back. */
    @Test
    void everyScenarioStatesItsConverseAndEveryTwinIsMutual() {
        final Map<String, Scenario> byId = byId(ScenarioRegistry.all());
        int twins = 0;
        for (Scenario scenario : byId.values()) {
            assertFalse(scenario.converse().isBlank(), scenario.id() + " states no converse");
            if (scenario.converse().startsWith(Scenario.TWIN)) {
                final String twinId = scenario.converse().substring(Scenario.TWIN.length());
                final Scenario twin = byId.get(twinId);
                assertTrue(twin != null, scenario.id() + " names twin " + twinId + ", which is not registered");
                assertEquals(Scenario.TWIN + scenario.id(), twin.converse(),
                        twinId + " does not name " + scenario.id() + " back as its twin");
                twins++;
            }
        }
        // The Double Drops pair: a floor, so a parser that never sees "twin " cannot pass this vacuously.
        assertTrue(twins >= 2, "only " + twins + " scenarios name a twin");
    }

    private static Map<String, Scenario> byId(List<Scenario> scenarios) {
        final Map<String, Scenario> byId = new HashMap<>();
        for (Scenario scenario : scenarios) {
            byId.put(scenario.id(), scenario);
        }
        return byId;
    }
}
