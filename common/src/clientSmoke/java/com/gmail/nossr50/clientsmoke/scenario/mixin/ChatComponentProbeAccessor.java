package com.gmail.nossr50.clientsmoke.scenario.mixin;

import java.util.List;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Every chat message the client holds, newest first (TODO.md §87.E6b, E6b-M5): Call of the Wild and Beast Lore say what
 * they did only in chat, and a scenario reads it where the player does, after it crossed the connection. The field is
 * the same private {@code List<GuiMessage>} on 26.1, 26.2 and 26.3 ({@code javap -p}). In the mixin config's
 * {@code client} list: gate 3's dedicated server loads the same probe jar and has no ChatComponent. Probe jars only.
 */
@Mixin(ChatComponent.class)
public interface ChatComponentProbeAccessor {

    @Accessor("allMessages")
    List<GuiMessage> mcmmoScenario$allMessages();
}
