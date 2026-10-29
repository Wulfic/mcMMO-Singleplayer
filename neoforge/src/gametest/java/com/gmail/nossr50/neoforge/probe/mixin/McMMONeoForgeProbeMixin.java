package com.gmail.nossr50.neoforge.probe.mixin;

import com.gmail.nossr50.loader.LoaderEvents;
import com.gmail.nossr50.neoforge.McMMONeoForge;
import com.gmail.nossr50.clientsmoke.probe.RecordingLoaderEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Hands {@code McMMOMod.init} a {@link RecordingLoaderEvents} around NeoForge's own, so every forward the probe
 * drives is counted at the point it reaches mcMMO. mcMMO's shipped jar has no probe hook: this is the only seam.
 */
@Mixin(value = McMMONeoForge.class, remap = false)
abstract class McMMONeoForgeProbeMixin {

    @ModifyArg(method = "<init>", allow = 1, at = @At(value = "INVOKE",
            target = "Lcom/gmail/nossr50/mc/McMMOMod;init(Lcom/gmail/nossr50/loader/LoaderEvents;)V"))
    private LoaderEvents mcmmoProbe$record(LoaderEvents events) {
        return new RecordingLoaderEvents(events);
    }
}
