package com.gmail.nossr50.fabric.probe.mixin;

import com.gmail.nossr50.clientsmoke.probe.RecordingLoaderEvents;
import com.gmail.nossr50.fabric.McMMOFabric;
import com.gmail.nossr50.loader.LoaderEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Hands {@code McMMOMod.init} a {@link RecordingLoaderEvents} around Fabric's own, so every forward the client smoke
 * counts is counted at the point it reaches mcMMO. mcMMO's shipped jar has no probe hook: this is the only seam.
 */
@Mixin(value = McMMOFabric.class, remap = false)
abstract class McMMOFabricProbeMixin {

    @ModifyArg(method = "onInitialize", allow = 1, at = @At(value = "INVOKE",
            target = "Lcom/gmail/nossr50/mc/McMMOMod;init(Lcom/gmail/nossr50/loader/LoaderEvents;)V"))
    private LoaderEvents mcmmoProbe$record(LoaderEvents events) {
        return new RecordingLoaderEvents(events);
    }
}
