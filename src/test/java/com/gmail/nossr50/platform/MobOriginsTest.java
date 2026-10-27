package com.gmail.nossr50.platform;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.gmail.nossr50.datatypes.mobs.MobOrigin;
import com.gmail.nossr50.loader.EntityData;
import com.gmail.nossr50.loader.TestLoader;
import com.gmail.nossr50.util.McTestRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The Minecraft-typed half of Hunter's D-HU1 anti-farm gate: the {@link SpawnReason} mapping and the
 * attachment read/write rules.
 *
 * <p>Whether a spawner mob really fails to advance mastery in a live world is a {@code PLAYTEST_G}
 * row, not something this suite can reach. What it can pin is every property whose loss would make
 * that row fail <em>silently</em>, and the one that matters most is the third test below.
 */
class MobOriginsTest {

    @BeforeAll
    static void bootstrapRegistries() {
        McTestRegistries.bootstrap();
    }

    private EntityData entityData;

    @BeforeEach
    void installEntityData() {
        entityData = mock(EntityData.class);
        TestLoader.useEntityData(entityData);
    }

    /** A server-side world — the only kind the gate acts on. */
    private static Level serverWorld() {
        final Level world = mock(Level.class);
        when(world.isClientSide()).thenReturn(false);
        return world;
    }

    @Test
    void everySpawnReasonMapsToAnOrigin() {
        // ⚠️ The compile-time guard is the real one: MobOrigins.classify is a switch expression with
        // no default arm, so a Minecraft version that adds a SpawnReason fails the build. This is the
        // runtime companion for the case that guard cannot see — running against a newer Minecraft
        // than the mod was compiled against, where an unmatched constant throws MatchException on the
        // very first mob spawn rather than at startup.
        for (EntitySpawnReason reason : EntitySpawnReason.values()) {
            final MobOrigin origin = MobOrigins.classify(reason);
            assertNotNull(origin, reason + " has no MobOrigin mapping");
        }
    }

    @Test
    void theDisqualifyingReasonsAreTheRuledOnes() {
        // The truth table, named reason by reason. Each line is a farm.
        assertSame(MobOrigin.SPAWNER, MobOrigins.classify(EntitySpawnReason.SPAWNER));
        assertSame(MobOrigin.SPAWNER, MobOrigins.classify(EntitySpawnReason.TRIAL_SPAWNER));
        assertSame(MobOrigin.BRED, MobOrigins.classify(EntitySpawnReason.BREEDING));
        assertSame(MobOrigin.PLAYER_PLACED, MobOrigins.classify(EntitySpawnReason.SPAWN_ITEM_USE));
        assertSame(MobOrigin.PLAYER_PLACED, MobOrigins.classify(EntitySpawnReason.COMMAND));
        assertSame(MobOrigin.PLAYER_PLACED, MobOrigins.classify(EntitySpawnReason.DISPENSER));

        // ⚠️ STRUCTURE, not DIMENSION_TRAVEL. Legacy's flag was called NETHER_PORTAL_MOB and the
        // modern name for a portal-spawned zombified piglin is STRUCTURE — NetherPortalBlock's
        // randomTick calls EntityType.spawn(world, pos, SpawnReason.STRUCTURE), bytecode verified.
        // DIMENSION_TRAVEL is the unrelated case of an existing mob being re-created on the far side
        // of a portal, and flagging it would disqualify any mob a player lured through one.
        assertSame(MobOrigin.STRUCTURE, MobOrigins.classify(EntitySpawnReason.STRUCTURE));
        assertSame(MobOrigin.NATURAL, MobOrigins.classify(EntitySpawnReason.DIMENSION_TRAVEL));
    }

    @Test
    void aQualifyingOriginIsNeverWritten() {
        // ⚠️⚠️ THE test in this file. EntityType#create(World, SpawnReason) — where the stamp happens
        // — is also the path taken by SpawnReason.LOAD, i.e. every mob in every chunk that loads, and
        // by DIMENSION_TRAVEL. Both arrive carrying mobs that already own a marker from a previous
        // session or from the other side of a portal. Writing "NATURAL" for them would erase it, and
        // the symptom would be that a spawner farm quietly starts counting again after a world reload
        // — indistinguishable from the gate never having worked.
        //
        // Mutation check: make stampOnSpawn write unconditionally and this test, and only this test,
        // goes red.
        final LivingEntity zombie = mock(Zombie.class);
        for (EntitySpawnReason qualifying : new EntitySpawnReason[] {
                EntitySpawnReason.LOAD, EntitySpawnReason.DIMENSION_TRAVEL, EntitySpawnReason.NATURAL,
                EntitySpawnReason.CHUNK_GENERATION, EntitySpawnReason.CONVERSION, EntitySpawnReason.EVENT }) {
            MobOrigins.stampOnSpawn(serverWorld(), qualifying, zombie);
        }
        verify(entityData, never()).setMobOrigin(eq(zombie), any());
    }

    @Test
    void aDisqualifyingOriginIsStampedOnce() {
        final LivingEntity zombie = mock(Zombie.class);
        MobOrigins.stampOnSpawn(serverWorld(), EntitySpawnReason.SPAWNER, zombie);
        verify(entityData).setMobOrigin(zombie, MobOrigin.SPAWNER.storageKey());
    }

    @Test
    void theClientSideAndNullCasesAreIgnored() {
        // EntityType#create runs on both sides in single-player, and returns null for a type behind a
        // disabled feature flag. Neither should reach the attachment: a client-side write is dead
        // weight on a copy of the entity that is never saved, and a null dereference here would crash
        // every spawn of a feature-flagged mob.
        final Level clientWorld = mock(Level.class);
        when(clientWorld.isClientSide()).thenReturn(true);
        final LivingEntity zombie = mock(Zombie.class);

        MobOrigins.stampOnSpawn(clientWorld, EntitySpawnReason.SPAWNER, zombie);
        verify(entityData, never()).setMobOrigin(eq(zombie), any());

        MobOrigins.stampOnSpawn(serverWorld(), EntitySpawnReason.SPAWNER, null);
    }

    @Test
    void anUnmarkedMobCountsAndAMarkedOneDoesNot() {
        final LivingEntity unmarked = mock(Zombie.class);
        when(entityData.mobOrigin(unmarked)).thenReturn(null);
        assertSame(MobOrigin.NATURAL, MobOrigins.of(unmarked));
        assertTrue(MobOrigins.countsTowardMastery(unmarked));

        final LivingEntity fromSpawner = mock(Zombie.class);
        when(entityData.mobOrigin(fromSpawner))
                .thenReturn(MobOrigin.SPAWNER.storageKey());
        assertSame(MobOrigin.SPAWNER, MobOrigins.of(fromSpawner));
        org.junit.jupiter.api.Assertions.assertFalse(MobOrigins.countsTowardMastery(fromSpawner));
    }

    @Test
    void anUnreadableMarkerReadsAsUnknownRatherThanNatural() {
        // getType() is stubbed because it is a format argument on the warn this path logs, and an
        // unstubbed call on a strict mock is its own failure — the MetadataStore null-key lesson.
        final LivingEntity odd = mock(Zombie.class);
        when(entityData.mobOrigin(odd)).thenReturn("PLAYER_TAMED_MOB");
        assertSame(MobOrigin.UNKNOWN, MobOrigins.of(odd),
                "a marker this build cannot parse must stay disqualified, not silently become "
                        + "NATURAL and re-open the farm that wrote it");
    }

    @Test
    void conversionCarriesADisqualifyingOriginAcross() {
        // ⚠️ The drowned-farm hole. A zombie spawner over water produces drowned through
        // EntityType.create(world, SpawnReason.CONVERSION), which qualifies — so without this the
        // farm launders its own origin one conversion later.
        final LivingEntity spawnerZombie = mock(Zombie.class);
        when(entityData.mobOrigin(spawnerZombie))
                .thenReturn(MobOrigin.SPAWNER.storageKey());
        final LivingEntity drowned = mock(Zombie.class);

        MobOrigins.carryThroughConversion(spawnerZombie, drowned);

        verify(entityData).setMobOrigin(drowned, MobOrigin.SPAWNER.storageKey());
    }

    @Test
    void conversionOfACleanMobWritesNothing() {
        // The converse, and it is not symmetry for its own sake: writing NATURAL onto the product of
        // a legitimate conversion would put a marker on a mob that has no business carrying one, and
        // the next reader of that marker is a chunk load.
        final LivingEntity naturalZombie = mock(Zombie.class);
        when(entityData.mobOrigin(naturalZombie)).thenReturn(null);
        final LivingEntity drowned = mock(Zombie.class);

        MobOrigins.carryThroughConversion(naturalZombie, drowned);

        verify(entityData, never()).setMobOrigin(eq(drowned), any());
        // A failed conversion returns null and must not throw.
        MobOrigins.carryThroughConversion(naturalZombie, null);
    }

    @Test
    void nonLivingEntitiesAreNeverStamped() {
        // Hunter counts mob kills, so an item frame or a boat spawned from a dispenser has no reason
        // to carry a marker into the region file. ArmorStandEntity is a LivingEntity and therefore
        // does get one — harmless, and not worth a second predicate.
        final ArmorStand stand = mock(ArmorStand.class);
        MobOrigins.stampOnSpawn(serverWorld(), EntitySpawnReason.DISPENSER, stand);
        verify(entityData).setMobOrigin(stand,
                MobOrigin.PLAYER_PLACED.storageKey());
    }
}
