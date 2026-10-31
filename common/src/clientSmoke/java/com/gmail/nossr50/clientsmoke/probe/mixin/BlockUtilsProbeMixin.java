package com.gmail.nossr50.clientsmoke.probe.mixin;

import com.gmail.nossr50.clientsmoke.probe.ProbeRecorder;
import com.gmail.nossr50.platform.BlockUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Counts the handler the Lava mixin (common's or the loader's copy) calls when lava flowing into water makes stone. */
@Mixin(value = BlockUtils.class, remap = false)
abstract class BlockUtilsProbeMixin {

    @Inject(method = "markLavaFormed(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/level/block/Block;)V", at = @At("HEAD"))
    private static void mcmmoProbe$lavaFormed(Level world, BlockPos pos, Block formed, CallbackInfo ci) {
        ProbeRecorder.record("blockUtils.markLavaFormed");
    }
}
