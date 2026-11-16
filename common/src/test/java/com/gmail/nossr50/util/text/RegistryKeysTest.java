package com.gmail.nossr50.util.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The one key rule (TODO.md §88.C C-D4): vanilla keys by path, every other namespace by its whole id. */
class RegistryKeysTest {

    @Test
    void aVanillaIdKeysByItsPathWhetherBareOrNamespaced() {
        assertEquals("diamond_ore", RegistryKeys.key("minecraft:diamond_ore"));
        assertEquals("diamond_ore", RegistryKeys.key("diamond_ore"));
        assertTrue(RegistryKeys.isVanilla(RegistryKeys.key("minecraft:diamond_ore")));
    }

    @Test
    void aModdedIdKeepsItsNamespaceSoItCanNeverEqualAVanillaRow() {
        assertEquals("othermod:diamond_ore", RegistryKeys.key("othermod:diamond_ore"));
        assertNotEquals(RegistryKeys.key("minecraft:diamond_ore"), RegistryKeys.key("othermod:diamond_ore"));
        assertFalse(RegistryKeys.isVanilla(RegistryKeys.key("othermod:diamond_ore")));
    }

    @Test
    void keysAreLowerCased() {
        assertEquals("othermod:ruby_ore", RegistryKeys.key("OtherMod:Ruby_Ore"));
        assertEquals("ruby_ore", RegistryKeys.key("Minecraft:Ruby_Ore"));
    }

    @Test
    void aNamespaceThatOnlyStartsWithMinecraftIsNotVanilla() {
        // "minecraftplus:" is another mod; a startsWith("minecraft") check would strip it.
        assertEquals("minecraftplus:diamond_ore", RegistryKeys.key("minecraftplus:diamond_ore"));
    }
}
