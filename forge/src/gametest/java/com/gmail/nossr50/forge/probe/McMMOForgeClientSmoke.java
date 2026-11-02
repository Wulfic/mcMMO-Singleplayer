package com.gmail.nossr50.forge.probe;

import com.gmail.nossr50.clientsmoke.ClientSmoke;
import com.gmail.nossr50.clientsmoke.probe.ProbeRecorder;
import com.gmail.nossr50.clientsmoke.probe.ProbeRun;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;

/**
 * Runs common's {@link ClientSmoke} (gate 14 on Forge, TODO.md 85.H H.3) when the harness asks for it with
 * {@code -Dmcmmo.clientSmoke}. Forge has no client game-test API, so this feeds the smoke its ticks and screens, the
 * way ../CTCL's {@code CtclForgeClientSmoke} does. The forward counts are the probe's {@link ProbeRecorder}:
 * {@code McMMOForgeProbeMixin} wraps every forward in this jar, client or server. Forge's {@code @Mod} has no dist,
 * so {@link McMMOForgeForwardProbe} calls this only on a physical client.
 */
final class McMMOForgeClientSmoke {

    /** How often a stalled run says where it is: 5 s of ticks. */
    private static final int HEARTBEAT_TICKS = 100;

    private McMMOForgeClientSmoke() {
    }

    static void init() {
        ClientSmoke.fromSystemProperty(ProbeRecorder::count).ifPresentOrElse(smoke -> {
            final AtomicBoolean preSeen = new AtomicBoolean();
            final AtomicBoolean postSeen = new AtomicBoolean();
            // Client thread only. What the screen events said last, for the heartbeat.
            final String[] lastScreen = {"none opened", "none closed"};
            final int[] ticks = {0};
            ScreenEvent.Init.Post.BUS.addListener(event -> {
                lastScreen[0] = "opened " + name(event.getScreen());
                smoke.onScreenOpened(event.getScreen());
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
        }, () -> ProbeRun.LOGGER.info("mcMMO client smoke: inactive (no -D{})", ClientSmoke.PROPERTY));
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
