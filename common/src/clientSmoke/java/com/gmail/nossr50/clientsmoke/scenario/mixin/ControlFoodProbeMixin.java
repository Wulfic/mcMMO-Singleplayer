package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.probe.RecordingLoaderEvents;
import com.gmail.nossr50.mc.listeners.FoodListener;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The unhooked control's reach into a bite (TODO.md §87.E2a). Power Cook (and the two diets) run through the COMMON
 * {@code FoodComponentMixin} into {@code FoodListener.onFoodConsumed}, not through a LoaderEvents forward, so the
 * recorder's control mode alone would leave them on. Probe jars only.
 */
@Mixin(value = FoodListener.class, remap = false)
abstract class ControlFoodProbeMixin {

    @Inject(method = "onFoodConsumed", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedBite(Level world, LivingEntity user, ItemStack stack,
            FoodProperties food, CallbackInfo ci) {
        if (RecordingLoaderEvents.controlActive()) {
            ci.cancel();
        }
    }
}
