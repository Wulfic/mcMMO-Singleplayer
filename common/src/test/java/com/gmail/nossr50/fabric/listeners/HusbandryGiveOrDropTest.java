package com.gmail.nossr50.fabric.listeners;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.gmail.nossr50.util.McTestRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * R-ak: a Husbandry bonus stack that doesn't fit in the player's inventory lands at their feet
 * through {@code Entity#spawnAtLocation}, never through {@code Player#drop}, which throws it and
 * whose signature is not the same on every 26.x version.
 */
class HusbandryGiveOrDropTest {

    @BeforeAll
    static void bootstrapRegistries() {
        McTestRegistries.bootstrap();
    }

    @Test
    void fullInventoryDropsAtTheFeet() {
        final ServerLevel level = mock(ServerLevel.class);
        final ServerPlayer player = playerWithRoom(false, level);
        final ItemStack stack = new ItemStack(Items.HONEY_BOTTLE);

        HusbandryListener.giveOrDrop(player, stack);

        verify(player).spawnAtLocation(level, stack);
    }

    @Test
    void roomInTheInventoryDropsNothing() {
        final ServerLevel level = mock(ServerLevel.class);
        final ServerPlayer player = playerWithRoom(true, level);

        HusbandryListener.giveOrDrop(player, new ItemStack(Items.HONEY_BOTTLE));

        verify(player, never()).spawnAtLocation(any(ServerLevel.class), any(ItemStack.class));
    }

    private static ServerPlayer playerWithRoom(boolean room, ServerLevel level) {
        final Inventory inventory = mock(Inventory.class);
        when(inventory.add(any(ItemStack.class))).thenReturn(room);
        final ServerPlayer player = mock(ServerPlayer.class);
        when(player.getInventory()).thenReturn(inventory);
        when(player.level()).thenReturn(level);
        return player;
    }
}
