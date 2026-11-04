package com.gmail.nossr50.clientsmoke;

import com.gmail.nossr50.clientsmoke.scenario.ScenarioRunner;
import java.util.Optional;
import java.util.function.ToIntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

/**
 * What a loader's probe adapter drives on the client: gate 14's {@link ClientSmoke}, or gate 15's
 * {@link ScenarioRunner} (TODO.md §87), whichever the harness asked for. The adapter feeds it ticks and screens and
 * names no driver itself, so each loader needs no change when a driver is added.
 */
public interface ClientDriver {

    /** Client thread, once per tick. */
    void tick(Minecraft minecraft);

    /** Client thread: a screen opened. */
    void onScreenOpened(Screen screen);

    /** Client thread: a screen was closed or replaced. */
    void onScreenClosed(Screen screen);

    /**
     * The driver the system properties ask for, or empty when neither is set.
     *
     * @throws IllegalStateException when both are set: one launch proves one gate, so the harness asked for nothing
     *                               coherent, and a crash here fails the run instead of quietly picking one
     */
    static Optional<ClientDriver> fromSystemProperties(ToIntFunction<String> forwardCount,
            @Nullable ClientSmoke.ScreenCheck screenCheck) {
        final boolean smoke = isSet(ClientSmoke.PROPERTY);
        final boolean scenarios = isSet(ScenarioRunner.PROPERTY);
        if (smoke && scenarios) {
            throw new IllegalStateException("both -D" + ClientSmoke.PROPERTY + " and -D" + ScenarioRunner.PROPERTY
                    + " are set; a launch runs gate 14 or gate 15, not both");
        }
        if (scenarios) {
            return ScenarioRunner.fromSystemProperty(forwardCount).map(runner -> runner);
        }
        return ClientSmoke.fromSystemProperty(forwardCount, screenCheck).map(clientSmoke -> clientSmoke);
    }

    /** For the adapters' "inactive" log line. */
    static String properties() {
        return "-D" + ClientSmoke.PROPERTY + " / -D" + ScenarioRunner.PROPERTY;
    }

    private static boolean isSet(String property) {
        final String value = System.getProperty(property);
        return value != null && !value.isBlank();
    }
}
