package com.gmail.nossr50.mc.listeners;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.util.McTestRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Explosive Shot's ready gesture (TODO.md 88.E E.2): a bow's right-click is its draw, so only a <b>sneaking</b> draw
 * readies Archery. Without the sneak gate every shot would announce "You ready your Bow" and arm the next one.
 */
class BowReadyTest {

    @BeforeAll
    static void bootstrap() {
        McTestRegistries.bootstrap();
    }

    private static ServerPlayer player(boolean sneaking) {
        final ServerPlayer player = mock(ServerPlayer.class);
        when(player.isShiftKeyDown()).thenReturn(sneaking);
        when(player.getMainHandItem()).thenReturn(new ItemStack(Items.BOW));
        when(player.getOffhandItem()).thenReturn(ItemStack.EMPTY);
        return player;
    }

    @Test
    void aSneakingDrawReadiesArchery() {
        final McMMOPlayer mmoPlayer = mock(McMMOPlayer.class);
        SuperAbilityListener.readyBowWhenSneaking(mmoPlayer, player(true));
        verify(mmoPlayer).processAbilityActivation(PrimarySkillType.ARCHERY);
    }

    @Test
    void aPlainDrawReadiesNothing() {
        final McMMOPlayer mmoPlayer = mock(McMMOPlayer.class);
        SuperAbilityListener.readyBowWhenSneaking(mmoPlayer, player(false));
        verify(mmoPlayer, never()).processAbilityActivation(PrimarySkillType.ARCHERY);
    }

    @Test
    void theOffhandHintNeverClaimsABowWasBlocked() {
        // The off-hand rule exempts a sneaking player, and only a sneaking draw readies a bow, so no bow ready can ever
        // be blocked by it: a "your off hand blocked the ready" hint for a bow would be a lie.
        assertFalse(SuperAbilityListener.wouldHaveReadiedATool(player(false)));
    }
}
