package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.probe.RecordingLoaderEvents;
import com.gmail.nossr50.mc.listeners.PetCombatSweep;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The unhooked control's reach into Taming's aggressive stance (TODO.md §92 M2). The pet sweep rides the end-tick
 * forward, which the recorder passes through under the control, so the control alone would leave an aggressive pack
 * picking its own fights. While the control is active no pet is pointed at anything; the reach half is already cut
 * by {@code ControlAttributeProbeMixin}. Probe jars only.
 */
@Mixin(value = PetCombatSweep.class, remap = false)
abstract class ControlPetCombatProbeMixin {

    @Inject(method = "acquire", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedAcquire(Wolf pet, ServerPlayer player, List<Mob> candidates,
            CallbackInfo ci) {
        if (RecordingLoaderEvents.controlActive()) {
            ci.cancel();
        }
    }
}
