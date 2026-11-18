package com.gmail.nossr50.mc.mixin;

import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.mc.listeners.PetCombatSweep;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Taming's reach fix, at the moment a pet takes a target (TODO.md §92 M2): the head of {@code Mob.setTarget}, the one
 * call every route to a target goes through (the owner's hit, a hit on the pet, the aggressive sweep). Wolf does not
 * override it on 26.1.2 – 26.3 (javap). {@link PetCombatSweep#onTargetSet} filters to a player's tamed wolf.
 *
 * <p>A throw here would surface inside a mob's AI tick and take the server with it, so it is caught and logged.
 */
@Mixin(Mob.class)
public abstract class MobTargetEngageMixin {

    @Inject(method = "setTarget", allow = 1, at = @At("HEAD"))
    private void mcmmo$onSetTarget(LivingEntity target, CallbackInfo ci) {
        try {
            PetCombatSweep.onTargetSet((Mob) (Object) this, target);
        } catch (RuntimeException e) {
            McMMOMod.LOGGER.error("Taming's pet reach boost failed for {}; the pet keeps vanilla's reach",
                    ((Mob) (Object) this).getName().getString(), e);
        }
    }
}
