package com.gmail.nossr50.clientsmoke.scenario.mixin;

import com.gmail.nossr50.clientsmoke.scenario.Lightning;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Records each lightning bolt the level accepts ({@link Lightning}, TODO.md §104 M5). A vanilla method, not mcMMO's: the
 * record is the world's, whoever called the bolt. Probe jars only.
 */
@Mixin(ServerLevel.class)
abstract class LightningProbeMixin {

    @Inject(method = "addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z", at = @At("RETURN"))
    private void mcmmoScenario$boltAccepted(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof LightningBolt bolt && cir.getReturnValueZ()) {
            Lightning.accepted(bolt, ((ServerLevel) (Object) this).getServer().getTickCount());
        }
    }
}
