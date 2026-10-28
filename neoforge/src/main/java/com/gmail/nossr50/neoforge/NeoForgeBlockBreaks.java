package com.gmail.nossr50.neoforge;

import com.gmail.nossr50.loader.LoaderEvents.AfterBlockBreak;
import com.gmail.nossr50.loader.LoaderEvents.BeforeBlockBreak;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * mcMMO's block-break handlers on NeoForge, fired by {@code NeoForgeBlockBreakMixin} where Fabric API fires
 * {@code PlayerBlockBreakEvents} (TODO.md 85.G point 1). Kept out of the mixin package, which Mixin reserves
 * for mixins. The handlers run in registration order, and BEFORE stops at the first {@code false}, as Fabric
 * API's invoker does.
 */
public final class NeoForgeBlockBreaks {

    private static final List<BeforeBlockBreak> BEFORE = new CopyOnWriteArrayList<>();
    private static final List<AfterBlockBreak> AFTER = new CopyOnWriteArrayList<>();

    private NeoForgeBlockBreaks() {
    }

    static void addBefore(BeforeBlockBreak handler) {
        BEFORE.add(handler);
    }

    static void addAfter(AfterBlockBreak handler) {
        AFTER.add(handler);
    }

    /** {@code false} cancels the break. */
    public static boolean fireBefore(Level level, Player player, BlockPos pos, BlockState state,
            @Nullable BlockEntity blockEntity) {
        for (BeforeBlockBreak handler : BEFORE) {
            if (!handler.beforeBlockBreak(level, player, pos, state, blockEntity)) {
                return false;
            }
        }
        return true;
    }

    public static void fireAfter(Level level, Player player, BlockPos pos, BlockState state,
            @Nullable BlockEntity blockEntity) {
        for (AfterBlockBreak handler : AFTER) {
            handler.afterBlockBreak(level, player, pos, state, blockEntity);
        }
    }
}
