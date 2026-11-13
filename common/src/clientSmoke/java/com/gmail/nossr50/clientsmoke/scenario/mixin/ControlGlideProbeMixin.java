package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.probe.RecordingLoaderEvents;
import com.gmail.nossr50.mc.listeners.GlideListener;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The unhooked control's reach into the elytra step (TODO.md §87.E5a). Fleet Footed (air) and Glide run through the
 * COMMON {@code LivingEntityGlideMixin} into {@code GlideListener}, not through a LoaderEvents forward, so the recorder's
 * control mode alone would leave them on; under the control every glide moves by vanilla's velocity. Probe jars only.
 */
@Mixin(value = GlideListener.class, remap = false)
abstract class ControlGlideProbeMixin {

    @Inject(method = "scaleGlideStep", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedGlide(LivingEntity entity, Vec3 step, CallbackInfoReturnable<Vec3> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(step);
        }
    }
}
