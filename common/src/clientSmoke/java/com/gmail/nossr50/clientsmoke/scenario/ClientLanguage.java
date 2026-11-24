package com.gmail.nossr50.clientsmoke.scenario;

import net.minecraft.client.Options;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * The real client's language, as a locale scenario changes it (TODO.md §93 L1): the client's own option, sent to the
 * server the way the Language screen sends it ({@link Options#broadcastOptions}), and back to the run's own before the
 * next scenario ({@link ScenarioContext#reset}).
 */
final class ClientLanguage {

    /** Ticks the server gets to receive the client's information packet. */
    private static final int ARRIVE_TICKS = 40;

    /** The client's language before the first change of the run; {@code null} while nothing changed it. */
    private static volatile @Nullable String baseline;

    private ClientLanguage() {
    }

    /**
     * Client: the language option set to {@code code} and broadcast, then server: the player's information carries it
     * (INCONCLUSIVE if it never arrives: nothing about mcMMO was tested).
     */
    static Step set(String code) {
        return Step.sequence("the client's language is " + code, java.util.List.of(
                Step.client("set the language option to " + code + " and send it", ctx -> {
                    final Options options = ctx.minecraft().options;
                    if (baseline == null) {
                        baseline = options.languageCode;
                    }
                    options.languageCode = code;
                    options.broadcastOptions();
                }),
                Step.untilServer("the server sees the client's language " + code,
                        ctx -> code.equals(ctx.player().clientInformation().language()), ARRIVE_TICKS,
                        Verdict.Kind.INCONCLUSIVE)));
    }

    /**
     * Server: a language a scenario left behind put back, on the server at once and on the client's option, so the next
     * scenario's messages are in the run's own language. No packet is needed: both sides are set directly.
     */
    static void restore(ScenarioContext ctx) {
        final String original = baseline;
        if (original == null) {
            return;
        }
        final ServerPlayer player = ctx.player();
        final ClientInformation info = player.clientInformation();
        if (!original.equals(info.language())) {
            player.updateOptions(new ClientInformation(original, info.viewDistance(), info.chatVisibility(),
                    info.chatColors(), info.modelCustomisation(), info.mainHand(), info.textFilteringEnabled(),
                    info.allowsListing(), info.particleStatus()));
        }
        ctx.minecraft().execute(() -> ctx.minecraft().options.languageCode = original);
    }
}
