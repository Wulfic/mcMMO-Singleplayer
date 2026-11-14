package com.gmail.nossr50.forge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.MethodModel;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.FieldInstruction;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

/**
 * D-87F-1 (TODO.md 87.F): Forge's {@code Entity.load} replaced the persistent tag that holds mcMMO's markers, so a
 * spawner's mob, created with its origin and then loaded from the spawner's NBT, came out unmarked. These hold
 * {@code ForgeEntityData.keepThroughLoad}, the merge {@code ForgeEntityLoadMarkersMixin} assigns, and the patched
 * {@code load} that makes it necessary.
 */
class ForgeEntityLoadMarkersTest {

    private static final String ORIGIN = "mcmmo:mob_origin";
    private static final String BRED_BY = "mcmmo:bred_by";
    private static final String ENTITY = "net/minecraft/world/entity/Entity";

    private static CompoundTag origin(String value) {
        final CompoundTag tag = new CompoundTag();
        tag.putString(ORIGIN, value);
        return tag;
    }

    @Test
    void theMarkerKeysAreTheOnesTheClassWrites() {
        assertEquals(List.of(BRED_BY, ORIGIN), ForgeEntityData.MARKERS);
    }

    /** The spawner's case: the stamp, then NBT with no ForgeData at all. */
    @Test
    void aStampSurvivesALoadWithNoForgeData() {
        final CompoundTag result = ForgeEntityData.keepThroughLoad(origin("spawner"), null);
        assertNotNull(result, "the stamp was dropped: the load left no persistent tag");
        assertEquals("spawner", result.getStringOr(ORIGIN, ""));
    }

    @Test
    void aStampIsAddedToForgeDataThatLacksIt() {
        final CompoundTag loaded = new CompoundTag();
        loaded.putString("othermod:key", "theirs");
        final CompoundTag result = ForgeEntityData.keepThroughLoad(origin("player_placed"), loaded);
        assertSame(loaded, result);
        assertEquals("player_placed", result.getStringOr(ORIGIN, ""));
        assertEquals("theirs", result.getStringOr("othermod:key", ""), "another mod's loaded key was lost");
    }

    /** A chunk load or /data merge: the saved value is the truth. */
    @Test
    void aSavedMarkerWins() {
        final CompoundTag result = ForgeEntityData.keepThroughLoad(origin("spawner"), origin("bred"));
        assertNotNull(result);
        assertEquals("bred", result.getStringOr(ORIGIN, ""));
    }

    @Test
    void bothMarkersAreCarriedAndNothingElse() {
        final CompoundTag held = origin("bred");
        held.putString(BRED_BY, "someone");
        held.putString("othermod:key", "theirs");
        final CompoundTag result = ForgeEntityData.keepThroughLoad(held, null);
        assertNotNull(result);
        assertEquals("bred", result.getStringOr(ORIGIN, ""));
        assertEquals("someone", result.getStringOr(BRED_BY, ""));
        assertFalse(result.contains("othermod:key"), "only mcMMO's keys are carried; another mod's load is its own");
    }

    @Test
    void theCarriedTagIsACopy() {
        final CompoundTag held = new CompoundTag();
        final CompoundTag nested = new CompoundTag();
        held.put(BRED_BY, nested);
        final CompoundTag result = ForgeEntityData.keepThroughLoad(held, null);
        assertNotNull(result);
        assertNotSame(nested, result.get(BRED_BY), "the held tag's value was shared, not copied");
    }

    @Test
    void nothingToKeepChangesNothing() {
        final CompoundTag loaded = origin("bred");
        assertSame(loaded, ForgeEntityData.keepThroughLoad(null, loaded));
        assertNull(ForgeEntityData.keepThroughLoad(null, null));
        assertNull(ForgeEntityData.keepThroughLoad(new CompoundTag(), null), "an empty tag was invented from nothing");
    }

    /**
     * The hazard, off the patched class the node compiles against: {@code load} still writes the persistent tag, once.
     * If Forge stops overwriting it, the mixin's site is gone ({@code allow = 1} fails at apply time first); if it
     * writes twice, the mixin covers one. Either way this names the cause.
     */
    @Test
    void forgesLoadAssignsThePersistentTagOnce() throws IOException {
        final ClassModel entity;
        try (InputStream in = ClassLoader.getSystemResourceAsStream(ENTITY + ".class")) {
            assertNotNull(in, ENTITY + " is not on the test classpath: forge/build.gradle compiles against Forge");
            entity = ClassFile.of().parse(in.readAllBytes());
        }
        final MethodModel load = entity.methods().stream()
                .filter(m -> m.methodName().equalsString("load")
                        && m.methodType().equalsString("(Lnet/minecraft/world/level/storage/ValueInput;)V"))
                .findFirst().orElseThrow(() -> new AssertionError("Entity.load(ValueInput) is gone"));
        final long writes = load.code().orElseThrow().elementStream()
                .filter(e -> e instanceof FieldInstruction f && f.opcode() == Opcode.PUTFIELD
                        && f.owner().asInternalName().equals(ENTITY) && f.name().equalsString("persistentData"))
                .count();
        assertEquals(1, writes, "Entity.load writes persistentData " + writes + " times; "
                + "ForgeEntityLoadMarkersMixin wraps exactly one");
        assertTrue(entity.fields().stream().anyMatch(f -> f.fieldName().equalsString("persistentData")),
                "Forge's persistentData field is gone: ruling 8's storage moved");
    }
}
