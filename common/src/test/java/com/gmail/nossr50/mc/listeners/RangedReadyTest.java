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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The ranged weapons' ready gesture (TODO.md 88.E): a bow's right-click is its draw (Explosive Shot, E.2), a
 * crossbow's is its load or its shot (Super Shotgun, E.3) and a trident's is its throw's charge (Tempest, E.4), so only
 * a <b>sneaking</b> right-click readies Archery, Crossbows or Tridents. Without the sneak gate every shot would announce a ready and arm the next one. Which of the two readies is
 * {@code processAbilityActivation}'s held-weapon check, so both are asked here.
 */
class RangedReadyTest {

    @BeforeAll
    static void bootstrap() {
        McTestRegistries.bootstrap();
    }

    private static ServerPlayer player(boolean sneaking, Item weapon) {
        final ServerPlayer player = mock(ServerPlayer.class);
        when(player.isShiftKeyDown()).thenReturn(sneaking);
        when(player.getMainHandItem()).thenReturn(new ItemStack(weapon));
        when(player.getOffhandItem()).thenReturn(ItemStack.EMPTY);
        return player;
    }

    @Test
    void aSneakingDrawReadiesArchery() {
        final McMMOPlayer mmoPlayer = mock(McMMOPlayer.class);
        SuperAbilityListener.readyRangedWhenSneaking(mmoPlayer, player(true, Items.BOW));
        verify(mmoPlayer).processAbilityActivation(PrimarySkillType.ARCHERY);
    }

    @Test
    void aPlainDrawReadiesNothing() {
        final McMMOPlayer mmoPlayer = mock(McMMOPlayer.class);
        SuperAbilityListener.readyRangedWhenSneaking(mmoPlayer, player(false, Items.BOW));
        verify(mmoPlayer, never()).processAbilityActivation(PrimarySkillType.ARCHERY);
    }

    @Test
    void aSneakingCrossbowClickReadiesCrossbows() {
        final McMMOPlayer mmoPlayer = mock(McMMOPlayer.class);
        SuperAbilityListener.readyRangedWhenSneaking(mmoPlayer, player(true, Items.CROSSBOW));
        verify(mmoPlayer).processAbilityActivation(PrimarySkillType.CROSSBOWS);
    }

    @Test
    void aPlainCrossbowClickReadiesNothing() {
        // A plain load or shot must not ready: every crossbow shot would announce "You ready your Crossbow".
        final McMMOPlayer mmoPlayer = mock(McMMOPlayer.class);
        SuperAbilityListener.readyRangedWhenSneaking(mmoPlayer, player(false, Items.CROSSBOW));
        verify(mmoPlayer, never()).processAbilityActivation(PrimarySkillType.CROSSBOWS);
    }

    @Test
    void aSneakingTridentClickReadiesTridents() {
        final McMMOPlayer mmoPlayer = mock(McMMOPlayer.class);
        SuperAbilityListener.readyRangedWhenSneaking(mmoPlayer, player(true, Items.TRIDENT));
        verify(mmoPlayer).processAbilityActivation(PrimarySkillType.TRIDENTS);
    }

    @Test
    void aPlainTridentClickReadiesNothing() {
        // A plain right-click is the throw's charge: every throw would announce "You ready your Trident".
        final McMMOPlayer mmoPlayer = mock(McMMOPlayer.class);
        SuperAbilityListener.readyRangedWhenSneaking(mmoPlayer, player(false, Items.TRIDENT));
        verify(mmoPlayer, never()).processAbilityActivation(PrimarySkillType.TRIDENTS);
    }

    @Test
    void aSneakingSpearClickReadiesSpears() {
        final McMMOPlayer mmoPlayer = mock(McMMOPlayer.class);
        SuperAbilityListener.readyRangedWhenSneaking(mmoPlayer, player(true, Items.IRON_SPEAR));
        verify(mmoPlayer).processAbilityActivation(PrimarySkillType.SPEARS);
    }

    @Test
    void aPlainSpearClickReadiesNothing() {
        // A plain right-click is the spear's charge: every charge would announce "You ready your spear".
        final McMMOPlayer mmoPlayer = mock(McMMOPlayer.class);
        SuperAbilityListener.readyRangedWhenSneaking(mmoPlayer, player(false, Items.IRON_SPEAR));
        verify(mmoPlayer, never()).processAbilityActivation(PrimarySkillType.SPEARS);
    }

    @Test
    void theOffhandHintNeverClaimsARangedWeaponWasBlocked() {
        // The off-hand rule exempts a sneaking player, and only a sneaking click readies a bow or a crossbow, so no
        // ranged ready can ever be blocked by it: a "your off hand blocked the ready" hint for one would be a lie.
        assertFalse(SuperAbilityListener.wouldHaveReadiedATool(player(false, Items.BOW)));
        assertFalse(SuperAbilityListener.wouldHaveReadiedATool(player(false, Items.CROSSBOW)));
        assertFalse(SuperAbilityListener.wouldHaveReadiedATool(player(false, Items.TRIDENT)));
        assertFalse(SuperAbilityListener.wouldHaveReadiedATool(player(false, Items.IRON_SPEAR)));
    }
}
