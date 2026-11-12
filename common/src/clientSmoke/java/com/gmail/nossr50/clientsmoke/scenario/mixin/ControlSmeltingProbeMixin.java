package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.probe.RecordingLoaderEvents;
import com.gmail.nossr50.mc.listeners.SmeltingListener;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The unhooked control's reach into a furnace take (TODO.md §87.E2a). Understanding the Art boosts the orbs through the
 * COMMON {@code FurnaceOutputSlotMixin} into {@code SmeltingListener.beginFurnaceExtract}, keyed on the taker, not on
 * the owner map the {@code useBlock} forward fills, so the recorder's control mode alone would leave it boosting.
 * Probe jars only.
 */
@Mixin(value = SmeltingListener.class, remap = false)
abstract class ControlSmeltingProbeMixin {

    @Inject(method = "beginFurnaceExtract", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedExtract(Player player, ItemStack extracted, CallbackInfo ci) {
        if (RecordingLoaderEvents.controlActive()) {
            ci.cancel();
        }
    }
}
