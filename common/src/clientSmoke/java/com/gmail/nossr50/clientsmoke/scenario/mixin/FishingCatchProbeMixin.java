package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.probe.RecordingLoaderEvents;
import com.gmail.nossr50.clientsmoke.scenario.Fishing;
import com.gmail.nossr50.mc.listeners.FishingListener;
import java.util.Collection;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * mcMMO's catch seam, as a scenario needs it (TODO.md §87.C5a). One injector, so the order is fixed: (1) a pinned
 * catch (call 3) replaces vanilla's loot in the list mcMMO is handed, the same list vanilla then spawns, so the player
 * receives it; (2) the seam is counted, the scenario's proof the reel reached mcMMO; (3) under the unhooked control
 * (C5-M9) mcMMO never hears the catch. An empty list (a reeled-in creature) is left alone: it is immutable there, and
 * it is not a catch. Probe jars only.
 */
@Mixin(value = FishingListener.class, remap = false)
abstract class FishingCatchProbeMixin {

    @Inject(method = "onFishCaught", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$catch(FishingHook bobber, Collection<ItemStack> caught, CallbackInfo ci) {
        if (caught.isEmpty()) {
            return;
        }
        final ItemStack forced = Fishing.takeForcedCatch();
        if (forced != null) {
            caught.clear();
            caught.add(forced);
        }
        Fishing.seamReached();
        if (RecordingLoaderEvents.controlActive()) {
            ci.cancel();
        }
    }
}
