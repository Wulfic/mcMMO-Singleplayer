package com.gmail.nossr50.mc.mixin;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Tempest (TODO.md 88.E E.4) sends every trident thrown while it is on straight back, by vanilla's own Loyalty: the
 * synced byte {@code ThrownTrident.ID_LOYALTY}, which {@code tick()} reads to fly a trident home once it has hit
 * something or sat in the ground. Setting it is the whole return; the client draws it from the same byte. The field is
 * {@code private static} with no getter on 26.1.2, 26.2 and 26.3 (javap), so an {@code @Accessor} is the only way in.
 */
@Mixin(ThrownTrident.class)
public interface ThrownTridentLoyaltyAccessor {

    @Accessor("ID_LOYALTY")
    static EntityDataAccessor<Byte> mcmmo$loyalty() {
        throw new AssertionError("mixin did not apply");
    }
}
