package com.gmail.nossr50.clientsmoke;

import com.gmail.nossr50.locale.McLocale;
import com.gmail.nossr50.platform.PlatformPlayer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

/**
 * The language mcMMO's messages to the harness's player are in, as the server resolves it (TODO.md §93): the language
 * the real client reported, through {@code General.Locale}. Every expected message text is built in it, so a check
 * compares what the player was sent with what that player should have been sent, whatever the client's language is.
 */
public final class ExpectedLocale {

    private ExpectedLocale() {
    }

    /** The one player of the integrated server; anything else is a broken harness, never a guess. */
    public static @NotNull McLocale current() {
        final IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server == null) {
            throw new IllegalStateException("no integrated server: the expected language has no player to read");
        }
        final List<ServerPlayer> players = server.getPlayerList().getPlayers();
        if (players.size() != 1) {
            throw new IllegalStateException("the integrated server has " + players.size() + " players, not 1");
        }
        return PlatformPlayer.localeOf(players.get(0));
    }
}
