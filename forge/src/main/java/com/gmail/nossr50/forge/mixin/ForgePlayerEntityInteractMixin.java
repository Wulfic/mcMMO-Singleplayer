package com.gmail.nossr50.forge.mixin;

import com.gmail.nossr50.mc.listeners.HusbandryListener;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Common's {@code PlayerEntityInteractMixin} on Forge, which drops it ({@code forge_mixins_dropped}, TODO.md 85.H). The
 * reasoning is that class's javadoc. The handlers are the same, and {@code ForgeMixinVariantsTest} holds them equal.
 *
 * <p>The only difference is {@code allow = 5} at RETURN. Forge adds a fifth exit, the EntityInteractSpecific cancel
 * ({@code if (BUS.post(event)) return event.getCancellationResult();}), on every pin (62 to 66, read from the patches
 * 2026-10-29). HEAD/RETURN is try/finally only if that exit clears too. Under common's {@code allow = 4}, Mixin refuses
 * the class at load.
 */
@Mixin(Player.class)
public abstract class ForgePlayerEntityInteractMixin {

    @Inject(method = "interactOn(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/InteractionHand;"
            + "Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/InteractionResult;",
            allow = 1, at = @At("HEAD"))
    private void mcmmo$beginInteraction(Entity target, InteractionHand hand, Vec3 hitPos,
            CallbackInfoReturnable<InteractionResult> cir) {
        HusbandryListener.beginPlayerInteraction((Player) (Object) this, target);
    }

    // Every exit: vanilla's (four on 26.1 - 26.3, five on 26.4) plus Forge's cancel exit (mixin-allow-audit.py --jar,
    // TODO.md §103).
    //? if >=26.4 {
    /*@Inject(method = "interactOn(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/InteractionHand;"
            + "Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/InteractionResult;",
            allow = 6, at = @At("RETURN"))
    *///?} else {
    @Inject(method = "interactOn(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/InteractionHand;"
            + "Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/InteractionResult;",
            allow = 5, at = @At("RETURN"))
    //?}
    private void mcmmo$endInteraction(Entity target, InteractionHand hand, Vec3 hitPos,
            CallbackInfoReturnable<InteractionResult> cir) {
        HusbandryListener.endPlayerInteraction();
    }
}
