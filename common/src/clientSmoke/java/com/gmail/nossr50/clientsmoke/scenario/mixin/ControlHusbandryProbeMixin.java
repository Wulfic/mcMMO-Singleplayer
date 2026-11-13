package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.probe.RecordingLoaderEvents;
import com.gmail.nossr50.clientsmoke.scenario.HusbandryHarvestScenarios;
import com.gmail.nossr50.mc.listeners.HusbandryListener;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The unhooked control's reach into Husbandry (TODO.md §87.C5b, C5b-M9). Every Husbandry award runs from a COMMON
 * mixin into a static {@code HusbandryListener} method, not from a LoaderEvents forward, so the recorder's control mode
 * alone would leave it paying. While the control is active, mcMMO hears no breeding, raise, feed, harvest or hatch, and
 * vanilla's own handling (the growth, the drop) is left exactly as it was. Probe jars only.
 */
@Mixin(value = HusbandryListener.class, remap = false)
abstract class ControlHusbandryProbeMixin {

    @Inject(method = "onAnimalsBred", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedBreed(ServerPlayer breeder, Animal parent, Animal mate, AgeableMob child,
            CallbackInfo ci) {
        if (RecordingLoaderEvents.controlActive()) {
            ci.cancel();
        }
    }

    /** Multi-Breed's love spread (TODO.md §87.E4a), a common mixin's call. */
    @Inject(method = "onLovePlayer", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedLove(Animal fed, Player player, CallbackInfo ci) {
        if (RecordingLoaderEvents.controlActive()) {
            ci.cancel();
        }
    }

    /** Selective Breeding's bias (TODO.md §87.E4a), a common mixin's call. */
    @Inject(method = "beginSelectiveBreeding", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedSelective(Animal parent, Animal mate, CallbackInfo ci) {
        if (RecordingLoaderEvents.controlActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "onBreedingAgeChange", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedRaise(AgeableMob animal, int previousAge, int newAge, CallbackInfo ci) {
        if (RecordingLoaderEvents.controlActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "onGrowthApplied", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedFeed(AgeableMob animal, int growthSeconds,
            CallbackInfoReturnable<Integer> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(growthSeconds);
        }
    }

    @Inject(method = "onShearedItems", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedShear(LivingEntity sheared, BiConsumer<ServerLevel, ItemStack> dropper,
            CallbackInfoReturnable<BiConsumer<ServerLevel, ItemStack>> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(dropper);
        }
    }

    @Inject(method = "onHoneycombHarvested", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedHoneycomb(Player player, ItemStack usedItem, BlockState state,
            Level world, BlockPos pos, CallbackInfo ci) {
        if (RecordingLoaderEvents.controlActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "onHoneyBottled", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedBottle(Player player, CallbackInfo ci) {
        if (RecordingLoaderEvents.controlActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "onMilked", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedMilk(Entity animal, Player player, ItemStack filled, CallbackInfo ci) {
        if (RecordingLoaderEvents.controlActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "onBrushedItems", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedBrush(Entity armadillo, Entity brusher,
            BiConsumer<ServerLevel, ItemStack> dropper, CallbackInfoReturnable<BiConsumer<ServerLevel, ItemStack>> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(dropper);
        }
    }

    /** Bountiful Harvest's tool saves (TODO.md §87.E4b): a shear, a hive's shears and a brush wear as vanilla says. */
    @Inject(method = "onShearToolDamaged", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedShearSave(LivingEntity sheared, int damageAmount,
            CallbackInfoReturnable<Integer> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(damageAmount);
        }
    }

    @Inject(method = "onHiveToolDamaged", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedHiveSave(LivingEntity holder, int damageAmount,
            CallbackInfoReturnable<Integer> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(damageAmount);
        }
    }

    @Inject(method = "onBrushToolDamaged", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedBrushSave(Entity armadillo, int damageAmount,
            CallbackInfoReturnable<Integer> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(damageAmount);
        }
    }

    /** Beekeeper's calm (TODO.md §87.E4b): vanilla's own campfire test decides. */
    @Inject(method = "hiveHarvestLeavesBeesCalm", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedCalm(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(false);
        }
    }

    /**
     * Brood's two rolls (TODO.md §87.E4b): vanilla's own dice decide, pinned to a miss while a Brood round runs, so the
     * control is judged on the same eggs as the hooked run.
     */
    @Inject(method = "onEggHatchRoll", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedHatch(Entity egg, int roll, CallbackInfoReturnable<Integer> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(HusbandryHarvestScenarios.vanillaEggRoll(roll));
        }
    }

    @Inject(method = "onFullClutchRoll", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedClutch(Entity egg, int roll, CallbackInfoReturnable<Integer> cir) {
        if (RecordingLoaderEvents.controlActive()) {
            cir.setReturnValue(HusbandryHarvestScenarios.vanillaEggRoll(roll));
        }
    }

    @Inject(method = "onGhastlingHatched", at = @At("HEAD"), cancellable = true)
    private static void mcmmoScenario$unhookedHatch(ServerLevel world, BlockPos pos, Entity ghastling,
            CallbackInfo ci) {
        if (RecordingLoaderEvents.controlActive()) {
            ci.cancel();
        }
    }
}
