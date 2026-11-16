package com.gmail.nossr50.mc.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Super Shotgun's extras (TODO.md 88.E E.3) are made and aimed by the crossbow's own two steps, so each is exactly the
 * bolt vanilla would have fired: a rocket stack makes a rocket, an arrow stack the arrow with the weapon recorded (which
 * is how mcMMO tells a crossbow hit from a bow's), and the aim is the shooter's view turned about their up vector, with
 * the shot sound. Both are {@code protected} on {@code CrossbowItem}, with these signatures on 26.1.2, 26.2 and 26.3 and
 * in NeoForge's and Forge's patched classes (javap).
 */
@Mixin(CrossbowItem.class)
public interface CrossbowItemInvoker {

    @Invoker("createProjectile")
    Projectile mcmmo$createProjectile(Level level, LivingEntity shooter, ItemStack weapon, ItemStack ammo,
            boolean isCrit);

    @Invoker("shootProjectile")
    void mcmmo$shootProjectile(LivingEntity shooter, Projectile projectile, int index, float velocity,
            float inaccuracy, float angle, @Nullable LivingEntity target);
}
