package com.gmail.nossr50.mc.mixin;

import com.gmail.nossr50.platform.Tempest;
import net.minecraft.world.entity.LightningBolt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tempest's bolt is only for show (TODO.md 88.E E.4), and vanilla's {@code visualOnly} flag does not make it so: it
 * gates only the fire and the entity damage. The same server tick still powers a lightning rod, scrapes the copper under
 * the bolt, sends the lightning game event to sculk, and fires the lightning advancement trigger as the bolt ends
 * (javap {@code LightningBolt#tick}, 26.1.2, 26.2 and 26.3). So a bolt mcMMO called skips its server tick entirely and
 * is removed after its life ({@link Tempest#tickBolt}). The client ticks its own copy, which is where the flash, the sky
 * flash and the thunder are, so the player still sees and hears the strike.
 *
 * <p>Every bolt passes here; {@link Tempest#tickBolt} answers false at once for one mcMMO did not call (a storm's, a
 * Channeling trident's, a {@code /summon}), and on the client.
 */
@Mixin(LightningBolt.class)
public abstract class LightningBoltTempestMixin {

    @Inject(method = "tick()V", at = @At("HEAD"), cancellable = true, allow = 1)
    private void mcmmo$tempestBolt(CallbackInfo ci) {
        if (Tempest.tickBolt((LightningBolt) (Object) this)) {
            ci.cancel();
        }
    }
}
