package com.gmail.nossr50.platform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import com.gmail.nossr50.util.McTestRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
//? if >=26.2 {
import net.minecraft.world.entity.EntityTypes;
//?}
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/**
 * {@link CombatUtils#isEnderman}, the type filter behind {@code EndermanEndermiteLureMixin}.
 *
 * <p>The mixin used to filter with {@code instanceof}, and the enderman class is not spelled the
 * same on every Minecraft version, so it matches on the registry id instead. An id that names no
 * registered entity compiles and loads without complaint, and the endermite-farm gate then goes
 * dead without a word in the log, so this test pins the id against the real registry on every node.
 */
class CombatUtilsEndermanIdTest {

    @BeforeAll
    static void bootstrapRegistries() {
        McTestRegistries.bootstrap();
    }

    @Test
    void endermanIdIsTheRegisteredEndermanType() {
        //? if >=26.2 {
        final EntityType<?> enderman = EntityTypes.ENDERMAN;
        //?} else {
        /*final EntityType<?> enderman = EntityType.ENDERMAN;
        *///?}
        assertEquals(CombatUtils.ENDERMAN_ID, BuiltInRegistries.ENTITY_TYPE.getKey(enderman));
    }

    @Test
    void matchesAnEndermanAndNothingElse() {
        //? if >=26.2 {
        assertTrue(CombatUtils.isEnderman(entityOf(EntityTypes.ENDERMAN)));
        assertFalse(CombatUtils.isEnderman(entityOf(EntityTypes.ENDERMITE)));
        assertFalse(CombatUtils.isEnderman(entityOf(EntityTypes.PIG)));
        //?} else {
        /*assertTrue(CombatUtils.isEnderman(entityOf(EntityType.ENDERMAN)));
        assertFalse(CombatUtils.isEnderman(entityOf(EntityType.ENDERMITE)));
        assertFalse(CombatUtils.isEnderman(entityOf(EntityType.PIG)));
        *///?}
    }

    private static Entity entityOf(EntityType<?> type) {
        final Entity entity = mock(Entity.class);
        Mockito.doReturn(type).when(entity).getType();
        return entity;
    }
}
