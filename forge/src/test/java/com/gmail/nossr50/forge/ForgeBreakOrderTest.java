package com.gmail.nossr50.forge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeModel;
import java.lang.classfile.MethodModel;
import java.lang.classfile.instruction.InvokeInstruction;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Pins the order in Forge's patched {@code ServerPlayerGameMode.destroyBlock} that TODO.md 85.H's session-48 ruling 2
 * states as a Forge-only difference: Forge damages the tool ({@code ItemStack.mineBlock}) BEFORE its private
 * {@code removeBlock(BlockPos, boolean)} removes the block, where {@code ForgeBlockBreakMixin} fires AFTER, so on the
 * swing that breaks the tool mcMMO's after-break handlers see an empty hand. Vanilla, and so Fabric, damages it after.
 *
 * <p>If a Forge build ever moves the damage after the removal, this fails: the gap is then gone, and the javadoc of
 * {@code ForgeBlockBreakMixin} and the TODO.md row must say so. It reads the patched class the node compiles against,
 * off the test classpath.
 */
class ForgeBreakOrderTest {

    private static final String GAME_MODE = "net/minecraft/server/level/ServerPlayerGameMode";
    private static final String MINE_BLOCK = "net/minecraft/world/item/ItemStack.mineBlock";
    private static final String REMOVE_BLOCK = GAME_MODE + ".removeBlock(Lnet/minecraft/core/BlockPos;Z)Z";
    private static final String BLOCK_DESTROY = "net/minecraft/world/level/block/Block.destroy";

    private static ClassModel gameMode() throws IOException {
        try (InputStream in = ClassLoader.getSystemResourceAsStream(GAME_MODE + ".class")) {
            assertNotNull(in, GAME_MODE + " is not on the test classpath: forge/build.gradle compiles against Forge");
            return ClassFile.of().parse(in.readAllBytes());
        }
    }

    /** {@code owner.name} for every invoke, plus the descriptor for calls on the class itself. */
    private static List<String> calls(ClassModel model, String method, String descriptor) {
        final MethodModel m = model.methods().stream()
                .filter(x -> x.methodName().equalsString(method) && x.methodType().equalsString(descriptor))
                .findFirst().orElseThrow(() -> new AssertionError(GAME_MODE + " has no " + method + descriptor));
        final CodeModel code = m.code().orElseThrow();
        final List<String> calls = new ArrayList<>();
        for (var element : code) {
            if (element instanceof InvokeInstruction invoke) {
                final String owner = invoke.owner().asInternalName();
                final String name = owner + "." + invoke.name().stringValue();
                calls.add(owner.equals(GAME_MODE) ? name + invoke.type().stringValue() : name);
            }
        }
        return calls;
    }

    /** True when the tool is damaged before the LAST removal call, the survival path's. */
    static boolean damagesBeforeRemoval(List<String> calls) {
        final int damage = calls.indexOf(MINE_BLOCK);
        final int removal = calls.lastIndexOf(REMOVE_BLOCK);
        return damage >= 0 && removal >= 0 && damage < removal;
    }

    @Test
    void forgeDamagesTheToolBeforeTheBlockIsRemoved() throws IOException {
        final List<String> calls = calls(gameMode(), "destroyBlock", "(Lnet/minecraft/core/BlockPos;)Z");
        assertTrue(calls.contains(MINE_BLOCK), "destroyBlock no longer calls mineBlock: " + calls);
        assertTrue(calls.contains(REMOVE_BLOCK), "destroyBlock no longer calls Forge's removeBlock: " + calls);
        assertTrue(damagesBeforeRemoval(calls), "Forge now damages the tool AFTER removing the block, as vanilla "
                + "does: the stated gap (TODO.md 85.H ruling 2) is gone. Update ForgeBlockBreakMixin's javadoc and the "
                + "TODO.md row, then this test. Calls: " + calls);
    }

    /** The AFTER hook's target: one {@code Block.destroy} in Forge's helper (allow = 1 on the mixin). */
    @Test
    void removeBlockDestroysOnce() throws IOException {
        final List<String> calls = calls(gameMode(), "removeBlock", "(Lnet/minecraft/core/BlockPos;Z)Z");
        assertEquals(1, calls.stream().filter(BLOCK_DESTROY::equals).count(), "removeBlock calls: " + calls);
    }

    /** The detector: vanilla's order reads as no gap, Forge's as the gap. */
    @Test
    void theOrderCheckSeesBothOrders() {
        assertTrue(damagesBeforeRemoval(List.of(REMOVE_BLOCK, MINE_BLOCK, REMOVE_BLOCK)),
                "Forge's shape: creative removal, then damage, then the survival removal");
        assertFalse(damagesBeforeRemoval(List.of(REMOVE_BLOCK, MINE_BLOCK)), "vanilla's shape: removal, then damage");
        assertFalse(damagesBeforeRemoval(List.of(REMOVE_BLOCK)), "no damage call at all is not the gap");
    }
}
