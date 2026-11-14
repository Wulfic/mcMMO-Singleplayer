package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.probe.RecordingLoaderEvents;
import com.gmail.nossr50.mc.listeners.AlchemyListener;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The unhooked control's reach into Alchemy (TODO.md §87.C6c-2 call 6). The ingredient slot, the hopper and the brew
 * checks reach mcMMO through COMMON mixins into {@code AlchemyListener}, not through a LoaderEvents forward, so the
 * recorder's control mode alone would leave mcMMO's ingredients going in and its brews running (unowned, at tier 1).
 * Each answers "not mcMMO's" under the control, which leaves vanilla's own answer. Probe jars only.
 */
@Mixin(value = AlchemyListener.class, remap = false)
abstract class ControlAlchemyProbeMixin {

    @Inject(method = "mayPlaceByHand", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedHand(Player player, ItemStack stack,
            CallbackInfoReturnable<Boolean> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "mayPlaceByHopper", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedHopper(BlockPos pos, ItemStack stack,
            CallbackInfoReturnable<Boolean> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(false);
        }
    }

    /**
     * The Prevent_Hopper_Transfer_* switches (§87.E9) are judged in {@code BrewingStandBlockEntityMixin}, a common main-jar
     * mixin the recorder's control mode never reaches, so without this cut a shut slot would stay shut under the
     * control and {@code alchemy.hopper.prevent} would pass there.
     */
    @Inject(method = "hopperRefuses", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedHopperRefusal(int slot, CallbackInfoReturnable<Boolean> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "isValidBrewOfTickingStand", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedBrewCheck(NonNullList<ItemStack> slots,
            CallbackInfoReturnable<Boolean> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "isValidBrewAt", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedBrewAt(BlockPos pos, NonNullList<ItemStack> slots,
            CallbackInfoReturnable<Boolean> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(false);
        }
    }

    /**
     * Catalysis (§87.E2b): the brewing stand's tick reaches it through a common mixin. Under the control the owner map
     * is already empty (the claiming use-on is a forward), so this cut keeps the control from leaning on that.
     */
    @Inject(method = "applyCatalysis", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedCatalysis(BlockPos pos, BrewingStandBlockEntity stand,
            CallbackInfo ci) {
        if (RecordingLoaderEvents.controlActive()) {
            ci.cancel();
        }
    }
}
