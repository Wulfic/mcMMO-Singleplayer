package com.gmail.nossr50.forge.mixin;

import com.gmail.nossr50.forge.ForgeMixinHooks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps mcMMO's two entity markers through Forge's {@code Entity.load} (TODO.md 87.F, D-87F-1). Forge-only: Fabric and
 * NeoForge keep the markers in data attachments, which {@code load} leaves alone when the NBT has none.
 *
 * <p>Ruling 8 keeps the markers in {@code getPersistentData()}, and Forge's patched {@code load(ValueInput)} assigns
 * that tag <b>unconditionally</b>: {@code this.persistentData = input.read("ForgeData", ...).orElse(null)}. Read in
 * the patched source of every pin (64.1.5, 65.1.5, 66.1.0). Vanilla creates a mob through {@code EntityType.create}
 * (where {@code EntityTypeSpawnOriginMixin} stamps its origin) and then, on two routes, loads NBT into it: a spawner
 * block ({@code BaseSpawner.serverTick} → {@code loadEntityRecursive}) and {@code /summon}. Their NBT has no
 * {@code ForgeData}, so the stamp was replaced with nothing, and a spawner's mobs paid full XP and counted toward mob
 * mastery on Forge.
 *
 * <p>This wraps that one field write. The keys the entity held before the load are carried into the loaded tag only
 * where the loaded tag lacks them ({@link ForgeMixinHooks#keepMarkersThroughLoad}), so a saved mob's own
 * {@code ForgeData} still wins: chunk loads and {@code /data merge} read back what was saved.
 */
@Mixin(Entity.class)
public abstract class ForgeEntityLoadMarkersMixin {

    @Shadow
    private CompoundTag persistentData;

    @WrapOperation(method = "load(Lnet/minecraft/world/level/storage/ValueInput;)V", allow = 1,
            at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
                    target = "Lnet/minecraft/world/entity/Entity;persistentData:Lnet/minecraft/nbt/CompoundTag;"))
    private void mcmmo$keepMarkersThroughLoad(Entity entity, CompoundTag loaded, Operation<Void> original) {
        original.call(entity, ForgeMixinHooks.keepMarkersThroughLoad(this.persistentData, loaded));
    }
}
