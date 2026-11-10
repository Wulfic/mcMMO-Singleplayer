package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.probe.RecordingLoaderEvents;
import com.gmail.nossr50.mc.listeners.CookingListener;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The unhooked control's reach into the crafting grid (TODO.md §87.C6b call 5). A crafted food pays through the
 * COMMON {@code CraftingResultSlotMixin} into {@code CookingListener.onCraftedItemTaken}, not through a LoaderEvents
 * forward, so the recorder's control mode alone would leave it paying. The furnace and the campfire need no such
 * mixin: they pay their owner, and only the {@code useBlock} forward records one. Probe jars only.
 */
@Mixin(value = CookingListener.class, remap = false)
abstract class ControlCookingProbeMixin {

    @Inject(method = "onCraftedItemTaken", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedCraft(Player player, ItemStack result, int items, CallbackInfo ci) {
        if (RecordingLoaderEvents.controlActive()) {
            ci.cancel();
        }
    }
}
