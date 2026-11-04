package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.probe.ProbeRecorder;
import com.gmail.nossr50.clientsmoke.scenario.ScenarioContext;
import com.gmail.nossr50.platform.BlockDrops;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Counts the bonus drop rounds mcMMO asks for ({@link ScenarioContext#BONUS_ROUNDS}), so a drop scenario sees
 * mcMMO's decision as well as the items in the world: for a block whose own drop is random, one round and two can
 * land the same count.
 * Probe jars only.
 */
@Mixin(value = BlockDrops.class, remap = false)
abstract class BlockDropsProbeMixin {

    @Inject(method = "dropBonusLoot", at = @At("HEAD"))
    private static void mcmmoScenario$bonusRounds(ServerLevel world, BlockPos pos, BlockState state,
            BlockEntity blockEntity, ServerPlayer breaker, ItemStack tool, int rounds, CallbackInfo ci) {
        for (int i = 0; i < rounds; i++) {
            ProbeRecorder.record(ScenarioContext.BONUS_ROUNDS);
        }
    }
}
