package com.gmail.nossr50.mc.mixin;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.mc.listeners.EntityDamageListener;
import com.gmail.nossr50.skills.crossbows.CrossbowsManager;
import com.gmail.nossr50.skills.crossbows.TrickShot;
import com.gmail.nossr50.skills.crossbows.TrickShotArrow;
import com.gmail.nossr50.util.player.UserManager;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Crossbows' Trick Shot (TODO.md §87.E8; owner rulings 31, 34, 35): a bolt the player loosed from a crossbow that hits
 * a block at a glancing angle ricochets off it, up to its Trick Shot rank in bounces.
 *
 * <h2>Why the same arrow, reflected in place</h2>
 * Upstream ({@code CrossbowsManager#spawnReflectedArrow}) spawned a <em>new</em> arrow along the reflection and copied
 * the old one's crit, pierce, pickup, knockback, potion, effects and metadata onto it, because a Bukkit
 * {@code ProjectileHitEvent} cannot stop the hit. Vanilla's {@code AbstractArrow#onHitBlock} is where an arrow sticks,
 * so here the stick is simply undone: every property upstream copied is kept, the arrow's {@code getWeaponItem()} stays
 * the crossbow (so a ricochet hit is Crossbows, never Archery: upstream's #5153 needed a marker for that), and its
 * launch marks (Arrow Retrieval, the fired-from point) keep their UUID.
 *
 * <h2>HEAD captures, TAIL relaunches</h2>
 * {@code onHitBlock} first runs {@code Projectile#onHitBlock} (the block's own reaction: a target block's signal, a
 * bell) and plays the hit sound, then sticks the arrow: velocity zero, {@code IN_GROUND}, crit off, pierce 0, sound
 * reset. Upstream's event let all of that run, so this does too. HEAD decides and records what the stick will erase;
 * TAIL takes the arrow out of the ground, restores it, and relaunches it with {@code shoot} at upstream's speed and
 * spread ({@link TrickShot#RELAUNCH_SPEED}). Vanilla has already backed the arrow 0.05 out of the face along its
 * travel, so the next tick starts outside the block.
 *
 * <p>Only a plain {@link Arrow} (upstream's Bukkit {@code Arrow}: never a spectral arrow, never a trident), only on the
 * server, only for a loaded player's crossbow shot. Everything else returns at HEAD with nothing recorded, so TAIL does
 * nothing.
 */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowTrickShotMixin implements TrickShotArrow {

    @Shadow
    private SoundEvent soundEvent;

    @Unique
    private int mcmmo$trickShotBounces;

    /** The relaunch direction HEAD decided on for the hit in progress; null when this hit is not a ricochet. */
    @Unique
    private @Nullable Vec3 mcmmo$ricochet;

    @Unique
    private boolean mcmmo$ricochetCrit;

    @Unique
    private byte mcmmo$ricochetPierce;

    @Unique
    private @Nullable SoundEvent mcmmo$ricochetSound;

    @Shadow
    protected abstract void setInGround(boolean inGround);

    @Shadow
    private void setPierceLevel(byte pierceLevel) {
        throw new AssertionError("a @Shadow body never runs");
    }

    @Override
    public int mcmmo$trickShotBounces() {
        return mcmmo$trickShotBounces;
    }

    @Inject(method = "onHitBlock(Lnet/minecraft/world/phys/BlockHitResult;)V", at = @At("HEAD"), allow = 1)
    private void mcmmo$trickShotCapture(BlockHitResult hitResult, CallbackInfo ci) {
        mcmmo$ricochet = null;
        final AbstractArrow self = (AbstractArrow) (Object) this;
        if (self.level().isClientSide() || !(self instanceof Arrow) || !EntityDamageListener.isCrossbowShot(self)) {
            return;
        }
        if (!(self.getOwner() instanceof ServerPlayer shooter)) {
            return; // a dispenser's, a pillager's, or an arrow whose owner is not loaded.
        }
        final McMMOPlayer mmoPlayer = UserManager.getPlayer(shooter.getUUID());
        if (mmoPlayer == null) {
            return; // the profile is not loaded (mid-join).
        }
        final CrossbowsManager crossbows = mmoPlayer.getCrossbowsManager();
        if (crossbows == null) {
            return;
        }
        final Vec3 v = self.getDeltaMovement();
        final Vec3i n = hitResult.getDirection().getUnitVec3i();
        final double angle = TrickShot.incidenceAngle(v.x, v.y, v.z, n.getX(), n.getY(), n.getZ());
        if (!crossbows.canTrickShot(mcmmo$trickShotBounces, angle)) {
            return;
        }
        final double[] r = TrickShot.reflect(v.x, v.y, v.z, n.getX(), n.getY(), n.getZ());
        mcmmo$ricochet = new Vec3(r[0], r[1], r[2]);
        mcmmo$ricochetCrit = self.isCritArrow();
        mcmmo$ricochetPierce = self.getPierceLevel();
        mcmmo$ricochetSound = soundEvent;
    }

    @Inject(method = "onHitBlock(Lnet/minecraft/world/phys/BlockHitResult;)V", at = @At("TAIL"), allow = 1)
    private void mcmmo$trickShotRelaunch(BlockHitResult hitResult, CallbackInfo ci) {
        final Vec3 r = mcmmo$ricochet;
        if (r == null) {
            return;
        }
        mcmmo$ricochet = null;
        final AbstractArrow self = (AbstractArrow) (Object) this;
        setInGround(false);
        self.setCritArrow(mcmmo$ricochetCrit);
        setPierceLevel(mcmmo$ricochetPierce);
        if (mcmmo$ricochetSound != null) {
            self.setSoundEvent(mcmmo$ricochetSound);
        }
        mcmmo$trickShotBounces++;
        self.shoot(r.x, r.y, r.z, TrickShot.RELAUNCH_SPEED, TrickShot.RELAUNCH_SPREAD);
    }
}
