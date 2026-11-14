package com.gmail.nossr50.forge;

import com.gmail.nossr50.loader.LoaderEvents.AfterBlockBreak;
import com.gmail.nossr50.loader.LoaderEvents.AllowDamage;
import com.gmail.nossr50.loader.LoaderEvents.BeforeBlockBreak;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * mcMMO's handlers for the three seam hooks Forge has no event at the right point for (TODO.md 85.H ruling 6): the two
 * block-break hooks ({@code ForgeBlockBreakMixin}) and the damage veto ({@code ForgeAllowDamageMixin}), each fired
 * where Fabric API fires its own. Kept out of the mixin package, which Mixin reserves for mixins. The handlers run in
 * registration order, and each veto stops at the first {@code false}, as Fabric API's invokers do.
 */
public final class ForgeMixinHooks {

    private static final List<BeforeBlockBreak> BEFORE_BREAK = new CopyOnWriteArrayList<>();
    private static final List<AfterBlockBreak> AFTER_BREAK = new CopyOnWriteArrayList<>();
    private static final List<AllowDamage> ALLOW_DAMAGE = new CopyOnWriteArrayList<>();

    private ForgeMixinHooks() {
    }

    static void addBeforeBreak(BeforeBlockBreak handler) {
        BEFORE_BREAK.add(handler);
    }

    static void addAfterBreak(AfterBlockBreak handler) {
        AFTER_BREAK.add(handler);
    }

    static void addAllowDamage(AllowDamage handler) {
        ALLOW_DAMAGE.add(handler);
    }

    /** {@code false} cancels the break. */
    public static boolean fireBeforeBreak(Level level, Player player, BlockPos pos, BlockState state,
            @Nullable BlockEntity blockEntity) {
        for (BeforeBlockBreak handler : BEFORE_BREAK) {
            if (!handler.beforeBlockBreak(level, player, pos, state, blockEntity)) {
                return false;
            }
        }
        return true;
    }

    public static void fireAfterBreak(Level level, Player player, BlockPos pos, BlockState state,
            @Nullable BlockEntity blockEntity) {
        for (AfterBlockBreak handler : AFTER_BREAK) {
            handler.afterBlockBreak(level, player, pos, state, blockEntity);
        }
    }

    /** {@code false} cancels the damage. */
    public static boolean fireAllowDamage(LivingEntity entity, DamageSource source, float amount) {
        for (AllowDamage handler : ALLOW_DAMAGE) {
            if (!handler.allowDamage(entity, source, amount)) {
                return false;
            }
        }
        return true;
    }

    /**
     * The tag {@code Entity.load} should assign: {@code loaded}, plus mcMMO's markers from {@code held} that it lacks
     * ({@code ForgeEntityLoadMarkersMixin}, TODO.md 87.F D-87F-1).
     */
    public static @Nullable CompoundTag keepMarkersThroughLoad(@Nullable CompoundTag held,
            @Nullable CompoundTag loaded) {
        return ForgeEntityData.keepThroughLoad(held, loaded);
    }
}
