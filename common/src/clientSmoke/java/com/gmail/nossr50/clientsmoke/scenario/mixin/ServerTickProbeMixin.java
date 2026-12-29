package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.scenario.ServerTicks;
import java.util.function.BooleanSupplier;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The end of every server tick, for {@link ServerTicks} (TODO.md §104 M5), where {@code TravelRecordProbeMixin} records.
 * A vanilla method, not mcMMO's, so it runs under the unhooked control too. Probe jars only.
 */
@Mixin(MinecraftServer.class)
abstract class ServerTickProbeMixin {

    @Inject(method = "tickServer(Ljava/util/function/BooleanSupplier;)V", at = @At("TAIL"))
    private void mcmmoScenario$serverTickEnded(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        ServerTicks.ended(((MinecraftServer) (Object) this).getTickCount());
    }
}
