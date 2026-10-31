package com.gmail.nossr50.forge.probe;

import com.mojang.authlib.GameProfile;
import io.netty.channel.ChannelFutureListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/**
 * The probe's fake player on Forge, which has no FakePlayer (TODO.md 85.H point 3): a {@link ServerPlayer} that is in
 * no player list and is never ticked, with a connection that has no channel and drops every packet sent to it, as
 * NeoForge's FakePlayer does. Probe-only; mcMMO's jar never sees this class.
 */
final class ProbePlayer extends ServerPlayer {

    private ProbePlayer(MinecraftServer server, ServerLevel level, GameProfile profile) {
        super(server, level, profile, ClientInformation.createDefault());
    }

    static ServerPlayer create(ServerLevel level, GameProfile profile) {
        final MinecraftServer server = level.getServer();
        final ProbePlayer player = new ProbePlayer(server, level, profile);
        // The listener's constructor sets player.connection to itself (read from 64 / 65 / 66's bytecode).
        new DroppingListener(server, player, profile);
        return player;
    }

    /** A game listener on a channel-less connection whose sends go nowhere. */
    private static final class DroppingListener extends ServerGamePacketListenerImpl {

        DroppingListener(MinecraftServer server, ServerPlayer player, GameProfile profile) {
            // Qualified: inside a ServerPlayer, a bare `Connection` is the inherited WaypointTransmitter.Connection.
            super(server, new net.minecraft.network.Connection(PacketFlow.SERVERBOUND), player,
                    CommonListenerCookie.createInitial(profile, false));
        }

        @Override
        public void send(Packet<?> packet) {
        }

        @Override
        public void send(Packet<?> packet, ChannelFutureListener listener) {
        }
    }
}
