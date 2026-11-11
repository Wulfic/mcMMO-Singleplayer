package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.scenario.Travel;
import java.util.function.BooleanSupplier;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The movement scenarios' tick record (TODO.md §87.C7, call 2): the tracked player sampled at the end of every server
 * tick, where every loader's end-tick forward runs (Fabric's at this same TAIL, NeoForge's and Forge's just before it,
 * with no packet handled between), so the positions are the ones mcMMO's movement tracker sees. A vanilla method, not
 * mcMMO's, so the record runs whatever mcMMO does with the tick. Probe jars only.
 */
@Mixin(MinecraftServer.class)
abstract class TravelRecordProbeMixin {

    @Inject(method = "tickServer(Ljava/util/function/BooleanSupplier;)V", at = @At("TAIL"))
    private void mcmmoScenario$recordTravel(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        Travel.record((MinecraftServer) (Object) this);
    }
}
