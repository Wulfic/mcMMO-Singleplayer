package com.gmail.nossr50.forge.probe;

import com.gmail.nossr50.clientsmoke.ClientDriver;
import com.gmail.nossr50.clientsmoke.ClientSmoke;
import com.gmail.nossr50.clientsmoke.probe.ProbeRecorder;
import com.gmail.nossr50.clientsmoke.probe.ProbeRun;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.Priority;

/**
 * Runs common's {@link ClientSmoke} (gate 14 on Forge, TODO.md 85.H H.3) when the harness asks for it with
 * {@code -Dmcmmo.clientSmoke}, or gate 15's scenarios with {@code -Dmcmmo.scenarios} (TODO.md §87,
 * {@link ClientDriver}). Forge has no client game-test API, so this feeds the smoke its ticks and screens, the
 * way ../CTCL's {@code CtclForgeClientSmoke} does. The forward counts are the probe's {@link ProbeRecorder}:
 * {@code McMMOForgeProbeMixin} wraps every forward in this jar, client or server. Forge's {@code @Mod} has no dist,
 * so {@link McMMOForgeForwardProbe} calls this only on a physical client. {@link McMMOForgeScreenCheck} is this
 * loader's screen check: mcMMO's own settings screen (TODO.md 85.R-am.3).
 *
 * <p>A screen is reported when it OPENS ({@code ScreenEvent.Opening}, which {@code setScreen} posts for every screen
 * it shows, before {@code init}), as on NeoForge (M26 A): Forge's {@code Init.Post} fires on a screen's FIRST init
 * only, so the title screen shown again after the settings screen would go unreported (the {@code Screen.java} patch
 * on all five pins, 62.0.9 - 66.1.0, read in Forge's sources jars, M27). LOWEST, so it is the screen that actually
 * opens after any other listener replaced it. The plain {@code (priority, Consumer)} overload: a never-cancelling
 * listener registered through the cancellable one's {@code (priority, false, Consumer)} is REFUSED at mod construction
 * (EventBus 7, measured on 66.1.0, M27), and the probe mod never loads.
 */
final class McMMOForgeClientSmoke {

    /** How often a stalled run says where it is: 5 s of ticks. */
    private static final int HEARTBEAT_TICKS = 100;

    private McMMOForgeClientSmoke() {
    }

    static void init() {
        ClientDriver.fromSystemProperties(ProbeRecorder::count, new McMMOForgeScreenCheck()).ifPresentOrElse(smoke -> {
            final AtomicBoolean preSeen = new AtomicBoolean();
            final AtomicBoolean postSeen = new AtomicBoolean();
            // Client thread only. What the screen events said last, for the heartbeat.
            final String[] lastScreen = {"none opened", "none closed"};
            final int[] ticks = {0};
            ScreenEvent.Opening.BUS.addListener(Priority.LOWEST, event -> {
                lastScreen[0] = "opened " + name(event.getNewScreen());
                smoke.onScreenOpened(event.getNewScreen());
            });
            // Forge fires Closing whenever setScreen replaces a screen, not only on close (../CTCL).
            ScreenEvent.Closing.BUS.addListener(event -> {
                lastScreen[1] = "closed " + name(event.getScreen());
                smoke.onScreenClosed(event.getScreen());
            });
            TickEvent.ClientTickEvent.Pre.BUS.addListener(event -> once(preSeen, "first client tick (Pre)"));
            TickEvent.ClientTickEvent.Post.BUS.addListener(event -> {
                once(postSeen, "first client tick (Post)");
                final Minecraft minecraft = Minecraft.getInstance();
                if (++ticks[0] % HEARTBEAT_TICKS == 0) {
                    ProbeRun.LOGGER.info("mcMMO client smoke: tick {}, load finished {}, last {}, last {}", ticks[0],
                            minecraft.isGameLoadFinished(), lastScreen[0], lastScreen[1]);
                }
                smoke.tick(minecraft);
            });
            ProbeRun.LOGGER.info("mcMMO client smoke: listeners registered on Forge's screen and client tick buses");
        }, () -> ProbeRun.LOGGER.info("mcMMO client smoke: inactive (no {})", ClientDriver.properties()));
    }

    private static String name(Screen screen) {
        return screen.getClass().getName();
    }

    /** A run that stalls says which event never came (TODO.md 85.H M23). */
    private static void once(AtomicBoolean seen, String what) {
        if (seen.compareAndSet(false, true)) {
            ProbeRun.LOGGER.info("mcMMO client smoke: {}", what);
        }
    }
}
