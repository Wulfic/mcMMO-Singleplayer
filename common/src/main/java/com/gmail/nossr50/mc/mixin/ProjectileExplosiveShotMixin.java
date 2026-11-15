package com.gmail.nossr50.mc.mixin;

import com.gmail.nossr50.platform.ExplosiveShot;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Archery's Explosive Shot (TODO.md 88.E E.2): where a marked arrow lands, it explodes ({@link ExplosiveShot}).
 *
 * <p>{@code Projectile#onHit} is the one place both kinds of landing pass: it dispatches to {@code onHitEntity} or
 * {@code onHitBlock}, and {@code AbstractArrow} overrides those two but not {@code onHit} itself (javap, 26.1.2, 26.2
 * and 26.3; the method has a single {@code return}, so TAIL is one point). At TAIL vanilla has already dealt the arrow's
 * own hit, so the struck mob takes the arrow and then the blast, as a mob shot beside lit TNT would.
 *
 * <p>Every projectile passes here; {@link ExplosiveShot#onProjectileHit} returns at once for anything but an arrow
 * carrying the mark, and on the client.
 */
@Mixin(Projectile.class)
public abstract class ProjectileExplosiveShotMixin {

    @Inject(method = "onHit(Lnet/minecraft/world/phys/HitResult;)V", at = @At("TAIL"), allow = 1)
    private void mcmmo$explosiveShot(HitResult hitResult, CallbackInfo ci) {
        ExplosiveShot.onProjectileHit((Projectile) (Object) this, hitResult);
    }
}
