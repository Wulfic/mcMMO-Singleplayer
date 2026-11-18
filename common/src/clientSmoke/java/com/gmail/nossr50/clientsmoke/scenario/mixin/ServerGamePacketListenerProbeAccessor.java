package com.gmail.nossr50.clientsmoke.scenario.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Whether the server still awaits the client's confirmation of a teleport (TODO.md §92 M1): non-null from
 * {@code teleport(...)} until the client's accept-teleportation packet, and the client sends that only once it has
 * applied the move AND its rotation. Private with no getter (same name and type on 26.1, 26.1.2, 26.2 and 26.3,
 * javap). Probe jars only.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public interface ServerGamePacketListenerProbeAccessor {

    @Accessor("awaitingPositionFromClient")
    Vec3 mcmmoScenario$awaitingPosition();
}
