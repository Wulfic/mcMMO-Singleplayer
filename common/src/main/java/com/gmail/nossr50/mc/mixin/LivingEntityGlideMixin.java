package com.gmail.nossr50.mc.mixin;

import com.gmail.nossr50.mc.listeners.GlideListener;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Flying's elytra perks: <b>Fleet Footed (air)</b> and <b>Glide</b>, applied to each tick's step.
 *
 * <p>Elytra flight is the one movement domain with no attribute behind it: {@code LivingEntity#travelFallFlying}
 * computes a velocity ({@code updateFallFlyingMovement}), stores it, and {@code move}s by it, consulting no attribute.
 * So the bonus is written into the movement itself.
 *
 * <p>⚠️ <b>The {@code move} argument, never the stored velocity (owner ruling 22, TODO.md §87.E5, E5-M1).</b> The
 * stored velocity is read back the next tick, so a factor on it compounds: this mixin did that until 2026-11-12, and at
 * Flying 1000 the speed grew ×1.14 a tick without bound. Scaling the vector handed to {@code move} changes how far the
 * player goes this tick and leaves vanilla's momentum alone. One {@code move} call in the method on 26.1 – 26.3
 * (measured, {@code javap -c}); {@code allow = 1} turns a second one into a build failure.
 *
 * <p><b>Why a mixin rather than a velocity write from the tick sweep.</b> The server never sends a player their own
 * velocity, so a server-side write would be overwritten by the client's own flight simulation. Both sides run this
 * injection and read the same published factors ({@link GlideListener}), so they move the player identically.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityGlideMixin {

    @ModifyArg(
            method = "travelFallFlying",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;move"
                            + "(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"),
            index = 1,
            allow = 1)
    private Vec3 mcmmo$scaleGlideStep(Vec3 step) {
        return GlideListener.scaleGlideStep((LivingEntity) (Object) this, step);
    }
}
