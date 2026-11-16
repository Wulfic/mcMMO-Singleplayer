package com.gmail.nossr50.mc.mixin;

import com.gmail.nossr50.platform.SuperShotgun;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Crossbows' Super Shotgun (TODO.md 88.E E.3): brackets {@code CrossbowItem#performShooting}, the only method a
 * crossbow fires through (javap: {@code use} calls it for a loaded crossbow; a mob's attack calls it too). HEAD keeps
 * the loaded shot, TAIL fires the extras once vanilla's own shot is out ({@link SuperShotgun}).
 *
 * <p>TAIL, not RETURN: the method returns three times in vanilla (not a server level; nothing loaded; the end) and four
 * times under NeoForge and Forge, whose patch adds an arrow-loose event that can cancel the shot and return before the
 * charge is cleared. Every early return is a shot that did not happen, so only the last one, after the shot, wants the
 * extras, and TAIL is that one point on every loader. A volley left by an early return is cleared by the next HEAD.
 */
@Mixin(CrossbowItem.class)
public abstract class CrossbowSuperShotgunMixin {

    private static final String PERFORM_SHOOTING = "performShooting(Lnet/minecraft/world/level/Level;"
            + "Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;"
            + "Lnet/minecraft/world/item/ItemStack;FFLnet/minecraft/world/entity/LivingEntity;)V";

    @Inject(method = PERFORM_SHOOTING, at = @At("HEAD"), allow = 1)
    private void mcmmo$superShotgunBegin(Level level, LivingEntity shooter, InteractionHand hand, ItemStack weapon,
            float velocity, float inaccuracy, LivingEntity target, CallbackInfo ci) {
        SuperShotgun.beginShot(level, shooter, weapon);
    }

    @Inject(method = PERFORM_SHOOTING, at = @At("TAIL"), allow = 1)
    private void mcmmo$superShotgunEnd(Level level, LivingEntity shooter, InteractionHand hand, ItemStack weapon,
            float velocity, float inaccuracy, LivingEntity target, CallbackInfo ci) {
        SuperShotgun.endShot((CrossbowItem) (Object) this, level, weapon, velocity, inaccuracy);
    }
}
