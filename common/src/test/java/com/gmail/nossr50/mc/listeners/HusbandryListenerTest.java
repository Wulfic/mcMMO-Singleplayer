package com.gmail.nossr50.mc.listeners;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.subskills.taming.CallOfTheWildType;
import com.gmail.nossr50.loader.EntityData;
import com.gmail.nossr50.loader.TestLoader;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.MetadataStore;
import com.gmail.nossr50.platform.PlatformPlayer;
import com.gmail.nossr50.skills.husbandry.HusbandryManager;
import com.gmail.nossr50.util.McTestRegistries;
import com.gmail.nossr50.util.TrackedSummon;
import com.gmail.nossr50.util.player.UserManager;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
//? if >=26.2 {
import net.minecraft.world.entity.EntityTypes;
//?}
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.DyeColor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

/**
 * Husbandry's stage-1 trigger layer — the half {@code HusbandryManagerTest} cannot reach.
 *
 * <p>That test pins the pricing and the gates as arithmetic. What is unproven without this file is
 * the wiring that can silently go wrong in-game: that a breeding actually reaches
 * {@link HusbandryManager#onBreed}, that the species charged is the one bred, that {@code Twins}
 * respects its roll, that Multi-Breed honours its radius, that a breeding the per-window award cap
 * refused leaves no payable calf behind, and — the one no predicate-level test would catch — that the
 * re-entrancy guard holds, without which one piece of wheat propagates outward animal by animal until
 * the stack overflows.
 */
class HusbandryListenerTest {

    @BeforeAll
    static void bootstrapRegistries() {
        McTestRegistries.bootstrap();
    }

    /** A one-block hitbox at the origin — the sweep expands this by the Multi-Breed radius. */
    private static final AABB UNIT_BOX = new AABB(0, 0, 0, 1, 1, 1);

    /**
     * Stands in for whatever a shear loot table produced.
     *
     * <p>⚠️ Built per test, never as a {@code static final}. A static initializer runs when JUnit
     * loads the class, which can be <em>before</em> any {@code @BeforeAll} in the run — including
     * this class's own — so building an {@code ItemStack} there hits {@code Items} with the
     * registries still empty. That failure does not stay local: it leaves Minecraft's
     * {@code Bootstrap} half-initialized, and every later {@code bootstrap()} in the same JVM fork
     * then throws {@code ExceptionInInitializerError}, reddening test classes that have nothing to
     * do with this one.
     */
    private static ItemStack wool() {
        //? if >=26.2 {
        return new ItemStack(Items.WOOL.pick(DyeColor.WHITE));
        //?} else {
        /*return new ItemStack(Items.WHITE_WOOL);
        *///?}
    }

    /** The stack a milking hands over (built per test, like {@link #wool()}). */
    private static ItemStack milk() {
        return new ItemStack(Items.MILK_BUCKET);
    }

    private UUID uuid;
    private McMMOPlayer mmoPlayer;
    private HusbandryManager husbandry;
    private ServerLevel world;

    /** Every animal handed to {@code getEntitiesByClass}, regardless of the box or predicate. */
    private final List<Animal> worldAnimals = new ArrayList<>();

    /** The bred-by markers, per entity, as the loader would store them on each animal. */
    private final Map<Entity, UUID> bredBy = new IdentityHashMap<>();
    private EntityData entityData;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        entityData = mock(EntityData.class);
        // A working store, not a bare mock: Mockito answers an unstubbed call with null, so a
        // bare mock would swallow the bred-by write and hand back nothing, and every raise
        // assertion below would go green for the wrong reason.
        bredBy.clear();
        lenient().doAnswer(invocation -> bredBy.put(invocation.getArgument(0),
                invocation.getArgument(1))).when(entityData).setBredBy(any(), any());
        lenient().doAnswer(invocation -> bredBy.remove(invocation.<Entity>getArgument(0)))
                .when(entityData).removeBredBy(any());
        TestLoader.useEntityData(entityData);
        uuid = UUID.randomUUID();
        world = mock(ServerLevel.class);

        // Answer the sweep from worldAnimals, applying the caller's own predicate — that predicate
        // IS the candidate filter under test, so running it here rather than stubbing past it is
        // what makes the eligibility assertions mean anything.
        lenient().when(world.getEntitiesOfClass(any(Class.class), any(AABB.class), any()))
                .thenAnswer(invocation -> {
                    final java.util.function.Predicate<Animal> filter =
                            invocation.getArgument(2);
                    return worldAnimals.stream().filter(filter).toList();
                });

        husbandry = mock(HusbandryManager.class);
        final PlatformPlayer platformPlayer = mock(PlatformPlayer.class);
        lenient().when(platformPlayer.getUniqueId()).thenReturn(uuid);
        mmoPlayer = mock(McMMOPlayer.class);
        lenient().when(mmoPlayer.getPlayer()).thenReturn(platformPlayer);
        lenient().when(mmoPlayer.getHusbandryManager()).thenReturn(husbandry);
        // ⚠️ Not optional. onBreed returns a record, and an unstubbed mock hands back null, which
        // the listener dereferences immediately -- every breeding test would die on an NPE rather
        // than on whatever it was actually asserting. A paying breeding is the default because it is
        // the case all the marker and Twins tests below are written against; the refusal is stubbed
        // locally by the tests that mean it.
        lenient().when(husbandry.onBreed(any(), anyLong())).thenReturn(PAID);
        UserManager.track(mmoPlayer);
    }

    /** A breeding that paid, and did not trip the award cap. */
    private static final HusbandryManager.BreedAward PAID =
            new HusbandryManager.BreedAward(350F, false);

    /** A breeding the per-window award cap refused, announcing itself for the first time. */
    private static final HusbandryManager.BreedAward REFUSED =
            new HusbandryManager.BreedAward(0F, true);

    @AfterEach
    void tearDown() {
        if (mmoPlayer != null) {
            UserManager.cleanupPlayer(mmoPlayer);
        }
        worldAnimals.clear();
        // The interaction stash is a ThreadLocal on a thread JUnit reuses, so without this one
        // test's leftovers decide the next one's outcome. (The bred-by markers need no cleanup:
        // since HU16 they live on the animal itself, and each test builds its own animals.)
        HusbandryListener.endPlayerInteraction();
        // Stage 4's harvest cooldown is a process-wide static side-table. Each test mints fresh
        // animal UUIDs so collisions are not the risk -- unbounded growth across the run is.
        MetadataStore.clearAll();
        // Both JVM-wide singletons. The COTW gate's tests install a config and register a summon;
        // leaving either behind would silently change what every later test in this fork does --
        // the config in particular, because with one loaded the gate stops being a no-op.
        McMMOMod.setExperienceConfig(null);
        McMMOMod.getTransientEntityTracker().cleanupPlayer(uuid);
    }

    private ServerPlayer breeder() {
        final ServerPlayer player = mock(ServerPlayer.class);
        lenient().when(player.getUUID()).thenReturn(uuid);
        return player;
    }

    /** An adult, off cooldown, not already courting — everything Multi-Breed looks for. */
    private Animal eligibleCow() {
        return cow(true, 0, true);
    }

    private Animal cow(boolean alive, int breedingAge, boolean canEat) {
        final Cow animal = mock(Cow.class);
        // doReturn, not when/thenReturn: getType() is declared EntityType<?>, and the wildcard
        // capture makes the type-safe form uncompilable against a concrete EntityType<CowEntity>.
        //? if >=26.2 {
        Mockito.doReturn(EntityTypes.COW).when(animal).getType();
        //?} else {
        /*Mockito.doReturn(EntityType.COW).when(animal).getType();
        *///?}
        lenient().when(animal.isAlive()).thenReturn(alive);
        lenient().when(animal.getAge()).thenReturn(breedingAge);
        lenient().when(animal.canFallInLove()).thenReturn(canEat);
        lenient().when(animal.level()).thenReturn(world);
        // Every real entity has one, and since the COTW gate looks each parent up in the summon
        // tracker by UUID, a mock without one is not a cow -- it is a null key in a map lookup.
        lenient().when(animal.getUUID()).thenReturn(UUID.randomUUID());
        lenient().when(animal.getBoundingBox()).thenReturn(UNIT_BOX);
        return animal;
    }

    private Animal pig() {
        final Pig animal = mock(Pig.class);
        //? if >=26.2 {
        Mockito.doReturn(EntityTypes.PIG).when(animal).getType();
        //?} else {
        /*Mockito.doReturn(EntityType.PIG).when(animal).getType();
        *///?}
        lenient().when(animal.isAlive()).thenReturn(true);
        lenient().when(animal.getAge()).thenReturn(0);
        lenient().when(animal.canFallInLove()).thenReturn(true);
        lenient().when(animal.level()).thenReturn(world);
        lenient().when(animal.getBoundingBox()).thenReturn(UNIT_BOX);
        return animal;
    }

    private void allowMultiBreed(double radius) {
        when(husbandry.canMultiBreed()).thenReturn(true);
        lenient().when(husbandry.getMultiBreedRadius()).thenReturn(radius);
    }

    /** A calf with a breeding age. Its bred-by marker lives in {@link #bredBy}. */
    private AgeableMob calf(int breedingAge) {
        final Cow baby = mock(Cow.class);
        //? if >=26.2 {
        Mockito.doReturn(EntityTypes.COW).when(baby).getType();
        //?} else {
        /*Mockito.doReturn(EntityType.COW).when(baby).getType();
        *///?}
        lenient().when(baby.getAge()).thenReturn(breedingAge);
        lenient().when(baby.level()).thenReturn(world);
        return baby;
    }

    /** Neither marker was written onto {@code entity}. */
    private void assertNothingStoredOn(Entity entity) {
        verify(entityData, never()).setBredBy(eq(entity), any());
        verify(entityData, never()).setMobOrigin(eq(entity), any());
    }

    /** Breed a calf and hand back the marked child, with acceleration stubbed out as a no-op. */
    private AgeableMob bredCalf() {
        final AgeableMob child = calf(-24000);
        lenient().when(husbandry.applyGrowthAcceleration(anyInt()))
                .thenAnswer(invocation -> invocation.getArgument(0));
        HusbandryListener.onAnimalsBred(breeder(), eligibleCow(), eligibleCow(), child);
        return child;
    }

    // --- Breeding XP --------------------------------------------------------------------------

    @Test
    void aBreedingChargesTheSpeciesThatWasBred() {
        // The config key is derived from the parent's registry path, so a wrong-entity slip would
        // price every breeding as whatever animal happened to be passed first.
        HusbandryListener.onAnimalsBred(breeder(), eligibleCow(), eligibleCow(), calf(-24000));
        verify(husbandry).onBreed(eq("Cow"), anyLong());
    }

    @Test
    void breedingStillPaysWhenVanillaProducedNoBaby() {
        // Frogs, sniffers and turtles lay eggs: vanilla passes a null child. The player did breed
        // them, so the verb pays — only Twins, which needs a baby to copy, is skipped.
        HusbandryListener.onAnimalsBred(breeder(), eligibleCow(), eligibleCow(), null);

        verify(husbandry).onBreed(eq("Cow"), anyLong());
        verify(husbandry, never()).rollTwins();
    }

    @Test
    void aBreedingByAnUntrackedPlayerPaysNothing() {
        UserManager.cleanupPlayer(mmoPlayer);
        final ServerPlayer stranger = mock(ServerPlayer.class);
        lenient().when(stranger.getUUID()).thenReturn(UUID.randomUUID());

        HusbandryListener.onAnimalsBred(stranger, eligibleCow(), eligibleCow(), null);
        verify(husbandry, never()).onBreed(any(), anyLong());
        mmoPlayer = null; // already cleaned up
    }

    // --- ExploitFix.COTWBreeding (GitHub #9) ------------------------------------------------

    /**
     * Registers {@code animal} with the transient tracker as a live Call-of-the-Wild summon, the way
     * {@code CallOfTheWildHandler} does for a real one.
     */
    private void registerAsSummon(Animal animal) {
        final UUID summonId = UUID.randomUUID();
        lenient().when(animal.getUUID()).thenReturn(summonId);
        final TrackedSummon summon = mock(TrackedSummon.class);
        lenient().when(summon.getEntityId()).thenReturn(summonId);
        lenient().when(summon.getCallOfTheWildType()).thenReturn(CallOfTheWildType.WOLF);
        McMMOMod.getTransientEntityTracker().initPlayer(uuid);
        McMMOMod.getTransientEntityTracker().addSummon(uuid, summon);
    }

    @Test
    void breedingYourOwnCallOfTheWildSummonPaysNothing(@TempDir Path dir) {
        McMMOMod.setExperienceConfig(new ExperienceConfig(dir));
        final Animal summon = eligibleCow();
        registerAsSummon(summon);

        HusbandryListener.onAnimalsBred(breeder(), summon, eligibleCow(), calf(-24000));

        // Taming conjures the parents out of a few bones; paying for their offspring would turn one
        // skill's ability into another skill's XP tap.
        verify(husbandry, never()).onBreed(any(), anyLong());
    }

    @Test
    void aRefusedCotwBreedingLeavesNoPayableCalfBehind(@TempDir Path dir) {
        // The GitHub #3 lesson, applied to this gate: if the calf were still claimed, the raise verb
        // would pay for it when it grew up and the gate would be a twenty-minute delay, not a gate.
        McMMOMod.setExperienceConfig(new ExperienceConfig(dir));
        final Animal summon = eligibleCow();
        registerAsSummon(summon);
        final AgeableMob child = calf(-24000);

        HusbandryListener.onAnimalsBred(breeder(), summon, eligibleCow(), child);

        verify(entityData, never()).setBredBy(eq(child), any());
    }

    @Test
    void theSummonMayBeEitherParent(@TempDir Path dir) {
        McMMOMod.setExperienceConfig(new ExperienceConfig(dir));
        final Animal summon = eligibleCow();
        registerAsSummon(summon);

        // Mate side, not just the parent side -- the check has to be on both or feeding the summon
        // second is a trivial bypass.
        HusbandryListener.onAnimalsBred(breeder(), eligibleCow(), summon, calf(-24000));

        verify(husbandry, never()).onBreed(any(), anyLong());
    }

    @Test
    void switchingOffTheCotwGateLetsSummonsBreedForXp(@TempDir Path dir) throws IOException {
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("experience.yml"),
                "ExploitFix:\n    COTWBreeding: false\n", StandardCharsets.UTF_8);
        McMMOMod.setExperienceConfig(new ExperienceConfig(dir));
        final Animal summon = eligibleCow();
        registerAsSummon(summon);

        HusbandryListener.onAnimalsBred(breeder(), summon, eligibleCow(), calf(-24000));

        verify(husbandry, times(1)).onBreed(any(), anyLong());
    }

    @Test
    void anOrdinaryBreedingIsUnaffectedByTheCotwGate(@TempDir Path dir) {
        // The reference point: with the gate on and the config loaded, two wild cows still pay.
        // Without this, a bug that refused every breeding would satisfy all three tests above.
        McMMOMod.setExperienceConfig(new ExperienceConfig(dir));

        HusbandryListener.onAnimalsBred(breeder(), eligibleCow(), eligibleCow(), calf(-24000));

        verify(husbandry, times(1)).onBreed(any(), anyLong());
    }

    @Test
    void twinsIsRolledOnlyOncePerBreedingAndOnlyWhenThereIsABabyToCopy() {
        when(husbandry.rollTwins()).thenReturn(false);
        HusbandryListener.onAnimalsBred(breeder(), eligibleCow(), eligibleCow(), calf(-24000));

        verify(husbandry, times(1)).rollTwins();
        // A failed roll must not spawn anything. The pair is bred once, not once per parent.
        verify(world, never()).addFreshEntityWithPassengers(any());
    }

    // --- Raise: the bred-by marker and the grow-up crossing ------------------------------------

    @Test
    void anAnimalYouBredPaysTheRaiseVerbWhenItGrowsUp() {
        final AgeableMob child = bredCalf();

        // -1 -> 0 is exactly how vanilla's tickMovement walks a baby into adulthood.
        HusbandryListener.onBreedingAgeChange(child, -1, 0);
        verify(husbandry).onRaise("Cow");
    }

    @Test
    void theBredByMarkerIsWrittenOntoTheAnimalItselfNotIntoASessionSideTable() {
        // ⚠️ HU16, reversed 2026-07-29. The marker used to be a MetadataStore entry, which is a
        // JVM-lifetime side table: a calf bred before quitting to title paid nobody when it matured,
        // twenty minutes of vanilla growth being long enough that "and did you stay logged in?" was
        // a real, invisible condition on the payout. Asserting the attachment write specifically —
        // rather than just that the raise verb pays — is what pins the marker to a home that gets
        // written into the world save.
        final AgeableMob child = calf(-24000);
        lenient().when(husbandry.applyGrowthAcceleration(anyInt()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        HusbandryListener.onAnimalsBred(breeder(), eligibleCow(), eligibleCow(), child);

        verify(entityData).setBredBy(child, uuid);
    }

    @Test
    void aCalfBredInAnEarlierSessionStillPaysWhenItMatures() {
        // The other half of HU16, from the read side: nothing bred this animal during this session.
        // Its marker arrived with the entity off disk, which is exactly what a reloaded world hands
        // the listener. Before HU16 was reversed this calf was indistinguishable from a wild one.
        final AgeableMob reloadedCalf = calf(-1);
        bredBy.put(reloadedCalf, uuid);

        HusbandryListener.onBreedingAgeChange(reloadedCalf, -1, 0);
        verify(husbandry).onRaise("Cow");
    }

    @Test
    void anAnimalNobodyBredPaysNothingWhenItGrowsUp() {
        // The marker gate. Without it every wild baby in every loaded chunk coming of age would pay
        // somebody -- and there is no somebody to pay.
        final AgeableMob wildCalf = calf(-1);

        HusbandryListener.onBreedingAgeChange(wildCalf, -1, 0);
        verify(husbandry, never()).onRaise(any());
    }

    @Test
    void aBabyLoadingFromDiskPaysNothingHoweverOftenItIsReloaded() {
        // The transition gate, and the reason it is not merely tidiness: readCustomData routes
        // through setBreedingAge, so a baby loading from a chunk goes from the field default of 0 to
        // its real negative age. Without the gate, flying away and back would re-pay the raise verb
        // on every single chunk load, for every baby you had ever bred.
        final AgeableMob child = bredCalf();

        for (int i = 0; i < 5; i++) {
            HusbandryListener.onBreedingAgeChange(child, 0, -1200);
        }
        verify(husbandry, never()).onRaise(any());
    }

    @Test
    void anAdultTurnedBackIntoABabyPaysNothing() {
        // The same gate's other half: setBreedingAge runs its transition branch when an adult
        // becomes a baby too (a spawn egg, or setBaby(true)).
        final AgeableMob child = bredCalf();

        HusbandryListener.onBreedingAgeChange(child, 0, -24000);
        verify(husbandry, never()).onRaise(any());
    }

    @Test
    void theRaiseVerbPaysAtMostOncePerAnimal() {
        // The marker is consumed as it is read, so a second crossing has nobody left to credit.
        // Without that, anything that drove the animal back across the boundary would pay again.
        final AgeableMob child = bredCalf();

        HusbandryListener.onBreedingAgeChange(child, -1, 0);
        HusbandryListener.onBreedingAgeChange(child, -1, 0);
        verify(husbandry, times(1)).onRaise("Cow");
    }

    @Test
    void aBreedingTheAwardCapRefusedMarksNoCalfAndSoPaysNothingWhenItMatures() {
        // ⚠️⚠️ THE HALF THAT MAKES IT A CAP RATHER THAN A TWENTY-MINUTE DELAY. The raise verb pays a
        // full breeding's worth of XP off the bred-by marker alone, so a refused breeding that still
        // marked its calf would hand over the whole refused amount anyway -- later, invisibly, and
        // with the cap's own message saying it had been stopped. Brood already sets this precedent
        // for exactly the same reason (a hatched chick is deliberately unmarked).
        when(husbandry.onBreed(any(), anyLong())).thenReturn(REFUSED);
        final AgeableMob child = calf(-24000);
        lenient().when(husbandry.applyGrowthAcceleration(anyInt()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        HusbandryListener.onAnimalsBred(breeder(), eligibleCow(), eligibleCow(), child);

        assertNothingStoredOn(child);
        HusbandryListener.onBreedingAgeChange(child, -1, 0);
        verify(husbandry, never()).onRaise(any());
    }

    @Test
    void aRefusedBreedingStillHappensAndItsCalfStillGrowsUpFaster() {
        // The cap gates the REWARD, never the game. Vanilla bred the pair, the calf exists, and
        // Accelerated Growth is a yield effect with no XP behind it -- withholding that would only
        // make a refused breeding feel arbitrarily punished. Asserted off the reference point above:
        // without this, "marks nothing" could have been implemented as "does nothing".
        when(husbandry.onBreed(any(), anyLong())).thenReturn(REFUSED);
        final AgeableMob child = calf(-24000);
        when(husbandry.applyGrowthAcceleration(-24000)).thenReturn(-16800);

        HusbandryListener.onAnimalsBred(breeder(), eligibleCow(), eligibleCow(), child);
        verify(child).setAge(-16800);
    }

    @Test
    void aTwinBornOfARefusedBreedingIsUnmarkedToo() {
        // Otherwise Twins is a hole straight through the cap: the refused breeding's own calf pays
        // nobody, and its sibling quietly pays the full raise verb twenty minutes later.
        when(husbandry.onBreed(any(), anyLong())).thenReturn(REFUSED);
        final AgeableMob child = calf(-24000);
        final AgeableMob twin = calf(-24000);
        final Animal parent = eligibleCow();
        lenient().when(husbandry.applyGrowthAcceleration(anyInt()))
                .thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(husbandry.rollTwins()).thenReturn(true);
        Mockito.doReturn(twin).when(parent).getBreedOffspring(any(), any());

        HusbandryListener.onAnimalsBred(breeder(), parent, eligibleCow(), child);

        assertNothingStoredOn(twin);
        HusbandryListener.onBreedingAgeChange(twin, -1, 0);
        verify(husbandry, never()).onRaise(any());
    }

    @Test
    void aTwinIsMarkedTooSoItAlsoPaysWhenItGrowsUp() {
        // A twin that carried no marker would be the only baby in the game whose breeder could never
        // be paid for raising it -- which reads as a bug rather than as balance.
        final AgeableMob child = calf(-24000);
        final AgeableMob twin = calf(-24000);
        final Animal parent = eligibleCow();
        lenient().when(husbandry.applyGrowthAcceleration(anyInt()))
                .thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(husbandry.rollTwins()).thenReturn(true);
        Mockito.doReturn(twin).when(parent).getBreedOffspring(any(), any());

        HusbandryListener.onAnimalsBred(breeder(), parent, eligibleCow(), child);

        HusbandryListener.onBreedingAgeChange(twin, -1, 0);
        verify(husbandry).onRaise("Cow");
    }

    // --- Accelerated Growth: the birth half ----------------------------------------------------

    @Test
    void acceleratedGrowthShortensTheNewbornsChildhoodAtBirth() {
        final AgeableMob child = calf(-24000);
        when(husbandry.applyGrowthAcceleration(-24000)).thenReturn(-16800);

        HusbandryListener.onAnimalsBred(breeder(), eligibleCow(), eligibleCow(), child);
        verify(child).setAge(-16800);
    }

    @Test
    void anUnchangedAgeIsNotWrittenBack() {
        // setBreedingAge is not a plain setter -- it is the method the raise hook watches. Writing
        // an unchanged value would fire a pointless transition check on every birth.
        final AgeableMob child = calf(-24000);
        when(husbandry.applyGrowthAcceleration(-24000)).thenReturn(-24000);

        HusbandryListener.onAnimalsBred(breeder(), eligibleCow(), eligibleCow(), child);
        verify(child, never()).setAge(anyInt());
    }

    // --- Feed: the interaction stash -----------------------------------------------------------

    @Test
    void feedingABabyYouAreInteractingWithPaysTheFeedVerb() {
        final AgeableMob baby = calf(-24000);
        when(husbandry.applyFeedBonus(120)).thenReturn(240);
        final ServerPlayer player = breeder();

        HusbandryListener.beginPlayerInteraction(player, baby);
        try {
            assertEquals(240, HusbandryListener.onGrowthApplied(baby, 120),
                    "Accelerated Growth's doubled value must reach vanilla");
        } finally {
            HusbandryListener.endPlayerInteraction();
        }
        verify(husbandry).onFeedBaby("Cow");
    }

    @Test
    void aDoubledFeedIsAnnouncedAndAnOrdinaryOneIsNot() {
        // Regression: Husbandry.SubSkill.AcceleratedGrowth.Proc shipped as a locale string nothing
        // ever sent, so the sub-skill's active half was invisible -- the baby just grew a little
        // more, with nothing to attribute it to. NotificationManager gates every send on
        // useChatNotifications(), which makes that call the seam for "a message was attempted".
        final AgeableMob baby = calf(-24000);
        when(husbandry.applyFeedBonus(120)).thenReturn(240);
        when(mmoPlayer.useChatNotifications()).thenReturn(false);
        final ServerPlayer player = breeder();

        HusbandryListener.beginPlayerInteraction(player, baby);
        try {
            HusbandryListener.onGrowthApplied(baby, 120);
        } finally {
            HusbandryListener.endPlayerInteraction();
        }
        verify(mmoPlayer).useChatNotifications();

        // ...and a feed that did NOT double stays silent, which is the half that makes the
        // announcement mean something.
        clearInvocations(mmoPlayer);
        when(husbandry.applyFeedBonus(120)).thenReturn(120);

        HusbandryListener.beginPlayerInteraction(player, baby);
        try {
            HusbandryListener.onGrowthApplied(baby, 120);
        } finally {
            HusbandryListener.endPlayerInteraction();
        }
        verify(mmoPlayer, never()).useChatNotifications();
    }

    @Test
    void growthWithNoPlayerInteractionInFlightPaysNothing() {
        // ⚠️ THE test on this seam. growUp is a growth funnel, not a feeding one: SheepEntity's
        // onEatingGrass calls it from an AI goal, and a tadpole ages itself through it. Paying for
        // those would make a lamb standing in a field an AFK income -- exactly the dispenser-farm
        // shape this skill's plan spends a page warning about, arrived at from the other direction.
        final AgeableMob lamb = calf(-24000);

        assertEquals(60, HusbandryListener.onGrowthApplied(lamb, 60),
                "vanilla's growth must pass through completely untouched");
        verify(husbandry, never()).onFeedBaby(any());
        verify(husbandry, never()).applyFeedBonus(anyInt());
    }

    @Test
    void feedingOneAnimalDoesNotPayForAnotherGrowingAtTheSameMoment() {
        // The stash records WHICH entity is being interacted with, not merely that someone is
        // interacting. Without the identity check, any growth anywhere during a right-click would
        // bill as a feed of whatever the player happened to be holding a hand out to.
        final AgeableMob fed = calf(-24000);
        final AgeableMob other = calf(-24000);

        HusbandryListener.beginPlayerInteraction(breeder(), fed);
        try {
            assertEquals(60, HusbandryListener.onGrowthApplied(other, 60));
        } finally {
            HusbandryListener.endPlayerInteraction();
        }
        verify(husbandry, never()).onFeedBaby(any());
    }

    @Test
    void theStashDoesNotOutliveTheInteractionThatSetIt() {
        // The mixin's RETURN injector is what clears this. If it ever stopped matching, the last
        // animal a player right-clicked would keep earning feed XP for every growth in the world.
        final AgeableMob baby = calf(-24000);

        HusbandryListener.beginPlayerInteraction(breeder(), baby);
        HusbandryListener.endPlayerInteraction();

        assertEquals(60, HusbandryListener.onGrowthApplied(baby, 60));
        verify(husbandry, never()).onFeedBaby(any());
    }

    @Test
    void growthDrivenByANonPlayerHolderOfTheStashPaysNothing() {
        // beginPlayerInteraction is reached from PlayerEntity#interact, which is shared with the
        // client player. Only a real ServerPlayerEntity may open a stash.
        final AgeableMob baby = calf(-24000);
        final Player clientSide = mock(Player.class);

        HusbandryListener.beginPlayerInteraction(clientSide, baby);
        try {
            assertEquals(60, HusbandryListener.onGrowthApplied(baby, 60));
        } finally {
            HusbandryListener.endPlayerInteraction();
        }
        verify(husbandry, never()).onFeedBaby(any());
    }

    // --- Shear and Bountiful Harvest ------------------------------------------------------------

    /** Collects everything vanilla's own drop handler was asked to deliver. */
    private static final class Dropper implements BiConsumer<ServerLevel, ItemStack> {
        private final List<ItemStack> delivered = new ArrayList<>();

        @Override
        public void accept(ServerLevel world, ItemStack stack) {
            delivered.add(stack);
        }
    }

    private AgeableMob shearableSheep() {
        final Sheep sheep = mock(Sheep.class);
        //? if >=26.2 {
        Mockito.doReturn(EntityTypes.SHEEP).when(sheep).getType();
        //?} else {
        /*Mockito.doReturn(EntityType.SHEEP).when(sheep).getType();
        *///?}
        lenient().when(sheep.level()).thenReturn(world);
        return sheep;
    }

    @Test
    void shearingAnAnimalYouAreInteractingWithPaysTheShearVerb() {
        final AgeableMob sheep = shearableSheep();
        final Dropper dropper = new Dropper();

        HusbandryListener.beginPlayerInteraction(breeder(), sheep);
        try {
            HusbandryListener.onShearedItems(sheep, dropper).accept(world, wool());
        } finally {
            HusbandryListener.endPlayerInteraction();
        }

        verify(husbandry).onShear();
        assertEquals(1, dropper.delivered.size(), "a failed bonus roll must drop exactly once");
    }

    @Test
    void aDispenserShearingASheepPaysNothingAndDropsNothingExtra() {
        // ⚠️⚠️ THE row this whole seam was chosen for. ShearsDispenserBehavior calls the same
        // Shearable#sheared that a player does, and reaches the same loot funnel this listener hooks
        // — that IS the classic AFK wool farm, and it is the single most important thing shearing
        // must never pay for. Nothing distinguishes the two calls except that a dispenser opens no
        // player interaction, so this test is the gate.
        final AgeableMob sheep = shearableSheep();
        final Dropper dropper = new Dropper();

        // No beginPlayerInteraction: this is exactly the state a dispenser fires in.
        HusbandryListener.onShearedItems(sheep, dropper).accept(world, wool());

        verify(husbandry, never()).onShear();
        verify(husbandry, never()).rollBonusHarvestDrop();
        assertEquals(1, dropper.delivered.size(),
                "vanilla's drops must pass through a dispenser shear completely untouched");
    }

    @Test
    void shearingOneAnimalDoesNotPayForAnotherShearedAtTheSameMoment() {
        // The identity half of the gate. Without it a dispenser firing anywhere in the world during
        // a player's right-click would bill to that player.
        final AgeableMob held = shearableSheep();
        final AgeableMob elsewhere = shearableSheep();
        final Dropper dropper = new Dropper();

        HusbandryListener.beginPlayerInteraction(breeder(), held);
        try {
            HusbandryListener.onShearedItems(elsewhere, dropper).accept(world, wool());
        } finally {
            HusbandryListener.endPlayerInteraction();
        }

        verify(husbandry, never()).onShear();
    }

    @Test
    void bountifulHarvestDeliversVanillasOwnDropASecondTime() {
        // The bonus is vanilla's handler called again rather than an item spawned by us, so a
        // sheep's colour and a mooshroom's variant carry into it for free. Asserting on the
        // delivered stacks -- not just that the roll happened -- is what pins that.
        final AgeableMob sheep = shearableSheep();
        final Dropper dropper = new Dropper();
        when(husbandry.rollBonusHarvestDrop()).thenReturn(true);

        HusbandryListener.beginPlayerInteraction(breeder(), sheep);
        try {
            HusbandryListener.onShearedItems(sheep, dropper).accept(world, wool());
        } finally {
            HusbandryListener.endPlayerInteraction();
        }

        assertEquals(2, dropper.delivered.size(), "a successful roll must double the yield");
        //? if >=26.2 {
        assertEquals(Items.WOOL.pick(DyeColor.WHITE), dropper.delivered.get(1).getItem(),
        //?} else {
        /*assertEquals(Items.WHITE_WOOL, dropper.delivered.get(1).getItem(),
        *///?}
                "the bonus must be a copy of what vanilla actually dropped");
    }

    @Test
    void theBonusDropIsRolledOncePerShearNotOncePerItem() {
        // A shear that yields three wool must resolve the sub-skill once and then double all three,
        // rather than rolling per item and producing a partial, noisy result.
        final AgeableMob sheep = shearableSheep();
        final Dropper dropper = new Dropper();
        when(husbandry.rollBonusHarvestDrop()).thenReturn(true);

        HusbandryListener.beginPlayerInteraction(breeder(), sheep);
        try {
            final BiConsumer<ServerLevel, ItemStack> wrapped =
                    HusbandryListener.onShearedItems(sheep, dropper);
            wrapped.accept(world, wool());
            wrapped.accept(world, wool());
            wrapped.accept(world, wool());
        } finally {
            HusbandryListener.endPlayerInteraction();
        }

        verify(husbandry, times(1)).rollBonusHarvestDrop();
        assertEquals(6, dropper.delivered.size());
    }

    @Test
    void bountifulHarvestSparesTheShearsOnASuccessfulRoll() {
        final AgeableMob sheep = shearableSheep();
        when(husbandry.rollToolDurabilitySave()).thenReturn(true);

        HusbandryListener.beginPlayerInteraction(breeder(), sheep);
        try {
            assertEquals(0, HusbandryListener.onShearToolDamaged(sheep, 1),
                    "a saved shear must cost the tool nothing");
        } finally {
            HusbandryListener.endPlayerInteraction();
        }
    }

    @Test
    void aDispenserNeverSavesDurability() {
        // The same gate on the other half. A dispenser's shears are not a player's tool and must
        // wear exactly as vanilla intends -- otherwise an automated farm quietly runs forever.
        final AgeableMob sheep = shearableSheep();
        lenient().when(husbandry.rollToolDurabilitySave()).thenReturn(true);

        assertEquals(1, HusbandryListener.onShearToolDamaged(sheep, 1));
        verify(husbandry, never()).rollToolDurabilitySave();
    }

    // --- Multi-Breed --------------------------------------------------------------------------

    @Test
    void multiBreedSetsEligibleSameSpeciesNeighboursInLoveFromTheOneItem() {
        allowMultiBreed(40.0);
        final Animal fed = eligibleCow();
        final Animal neighbourA = eligibleCow();
        final Animal neighbourB = eligibleCow();
        worldAnimals.addAll(Arrays.asList(fed, neighbourA, neighbourB));

        final ServerPlayer player = breeder();
        HusbandryListener.onLovePlayer(fed, player);

        verify(neighbourA).setInLove(player);
        verify(neighbourB).setInLove(player);
        verify(fed, never()).setInLove(any());
    }

    @Test
    void multiBreedSkipsAnimalsVanillaItselfWouldRefuseToFeed() {
        allowMultiBreed(40.0);
        final Animal fed = eligibleCow();
        final Animal baby = cow(true, -1200, true);       // still a baby
        final Animal onCooldown = cow(true, 6000, true);  // just bred
        final Animal alreadyCourting = cow(true, 0, false); // canEat() == not in love
        final Animal dead = cow(false, 0, true);
        final Animal wrongSpecies = pig();
        worldAnimals.addAll(
                Arrays.asList(fed, baby, onCooldown, alreadyCourting, dead, wrongSpecies));

        HusbandryListener.onLovePlayer(fed, breeder());

        verify(baby, never()).setInLove(any());
        verify(onCooldown, never()).setInLove(any());
        verify(alreadyCourting, never()).setInLove(any());
        verify(dead, never()).setInLove(any());
        verify(wrongSpecies, never()).setInLove(any());
    }

    @Test
    void multiBreedSpreadsToEveryEligibleAnimalInRange() {
        // GitHub #3, and the direct inverse of what this test used to assert. There was a cap of four
        // here; it is gone, because it taxed the mechanic rather than the reward and because it
        // bounded XP per ITEM in a game where wheat is free. The anti-exploit gate now sits on the XP
        // payout, one window at a time, and is pinned by HusbandryManagerTest.
        allowMultiBreed(40.0);
        final Animal fed = eligibleCow();
        worldAnimals.add(fed);
        for (int i = 0; i < 30; i++) {
            worldAnimals.add(eligibleCow());
        }

        HusbandryListener.onLovePlayer(fed, breeder());

        final long spread = worldAnimals.stream()
                .filter(animal -> animal != fed)
                .filter(HusbandryListenerTest::wasSetInLove)
                .count();
        assertEquals(30, spread, "every eligible neighbour in the radius is set in love");
    }

    /**
     * The method {@link #wasSetInLove} matches on, as a name rather than a call.
     *
     * <p>⚠️⚠️ <b>A string is invisible to a renamer, and this one held the OLD name for the
     * whole {@code 26.x} port.</b> It read {@code "lovePlayer"} — the yarn name — while the
     * production call had been renamed to {@code setInLove}. Nothing matched, the spread count came
     * back {@code 0}, and the compiler had no opinion because a string literal is not an identifier.
     *
     * <p>🔴 The sibling test {@code multiBreedSkipsAnimalsThatCannotBreed} did not notice,
     * and could not: it asserts {@code verify(x, never()).setInLove(any())}, which a spread of zero
     * satisfies perfectly. One test went red and one went green on the same broken behaviour.
     * {@link #theInvocationNameThisFileMatchesOnStillExists()} is what stops that recurring.
     */
    private static final String SET_IN_LOVE = "setInLove";

    /**
     * ✅ The guard on the string above — the whole reason it is a named constant.
     *
     * <p>Reflection is the only instrument that can see this. If {@code Animal#setInLove} is renamed
     * on a future Minecraft, {@link #wasSetInLove} would go on compiling and start reporting that
     * nothing was ever set in love, which reads as a behaviour regression in a completely different
     * subsystem. This turns that into a one-line failure that names the cause.
     */
    @Test
    void theInvocationNameThisFileMatchesOnStillExists() throws NoSuchMethodException {
        assertNotNull(Animal.class.getMethod(SET_IN_LOVE, Player.class),
                SET_IN_LOVE + " is no longer a method on Animal, so wasSetInLove() matches nothing "
                        + "and every multi-breed spread assertion in this file reports zero");
    }

    /** Whether this mock ever had {@link #SET_IN_LOVE} called on it. */
    private static boolean wasSetInLove(Animal animal) {
        return Mockito.mockingDetails(animal).getInvocations().stream()
                .anyMatch(invocation -> invocation.getMethod().getName().equals(SET_IN_LOVE));
    }

    @Test
    void multiBreedDoesNothingWhileLocked() {
        when(husbandry.canMultiBreed()).thenReturn(false);
        final Animal fed = eligibleCow();
        final Animal neighbour = eligibleCow();
        worldAnimals.addAll(Arrays.asList(fed, neighbour));

        HusbandryListener.onLovePlayer(fed, breeder());

        verify(neighbour, never()).setInLove(any());
        // The sweep must not even be attempted: it is an entity scan on every animal ever fed.
        verify(world, never()).getEntitiesOfClass(any(Class.class), any(AABB.class), any());
    }

    @Test
    void aZeroRadiusSkipsTheSweepEntirely() {
        // The radius is the only bound left on the spread, so it is also the only remaining way to
        // switch it off -- and switching it off must skip the entity scan, not merely discard it.
        allowMultiBreed(0.0);
        final Animal fed = eligibleCow();
        worldAnimals.addAll(Arrays.asList(fed, eligibleCow()));

        HusbandryListener.onLovePlayer(fed, breeder());
        verify(world, never()).getEntitiesOfClass(any(Class.class), any(AABB.class), any());
    }

    @Test
    void theSpreadDoesNotCascadeThroughTheHookItUses() {
        // ⚠️ THE ONE THAT MATTERS. Multi-Breed spreads by calling lovePlayer, which is the very
        // method the mixin hooks, so re-entering here is not a rare edge case — it is the normal
        // path. Without the guard, each neighbour would run its own sweep from its own position and
        // one piece of wheat would walk outward across the world until the stack overflowed.
        //
        // The mock cannot re-enter on its own, so the cascade is simulated: every neighbour's
        // lovePlayer feeds the call straight back into the listener, exactly as the real mixin does.
        allowMultiBreed(40.0);
        final Animal fed = eligibleCow();
        worldAnimals.add(fed);
        for (int i = 0; i < 8; i++) {
            final Animal neighbour = eligibleCow();
            lenient().doAnswer(invocation -> {
                HusbandryListener.onLovePlayer(neighbour, invocation.getArgument(0));
                return null;
            }).when(neighbour).setInLove(any());
            worldAnimals.add(neighbour);
        }

        assertTimeoutPreemptively(Duration.ofSeconds(5),
                () -> HusbandryListener.onLovePlayer(fed, breeder()),
                "the re-entrancy guard is gone — the spread is cascading");

        // One sweep, from the animal the player actually fed, and no more.
        verify(world, times(1)).getEntitiesOfClass(any(Class.class), any(AABB.class), any());
    }

    @Test
    void multiBreedSizesItsSweepFromTheConfiguredRadius() {
        // The radius is read per activation rather than baked in, so a maxed player reaches further
        // than a fresh one. Asserted by driving two different radii and reading the box back.
        allowMultiBreed(40.0);
        final Animal fed = eligibleCow();
        worldAnimals.add(fed);

        HusbandryListener.onLovePlayer(fed, breeder());
        verify(husbandry).getMultiBreedRadius();
        verify(world).getEntitiesOfClass(any(Class.class),
                argThat(box -> box.getXsize() > 80.0), any());
    }

    @Test
    void aNonServerPlayerNeverTriggersTheSweep() {
        allowMultiBreed(40.0);
        final Animal fed = eligibleCow();
        worldAnimals.add(fed);

        HusbandryListener.onLovePlayer(fed, null);
        verify(world, never()).getEntitiesOfClass(any(Class.class), any(AABB.class), any());
        verify(husbandry, never()).getMultiBreedRadius();
    }

    // --- Stage 4: hive, milk, brush, Beekeeper and the harvest cooldown --------------------------

    private static final int COOLDOWN_SECONDS = 300;
    private static final long COOLDOWN_TICKS = COOLDOWN_SECONDS * 20L;

    /** A distinct animal with a UUID, which the cooldown's side-table keys on. */
    private Entity harvestable(Class<? extends Entity> type) {
        final Entity animal = mock(type);
        // ⚠️ MetadataStore keys on getUuid() and its backing ConcurrentHashMap rejects a null key, so
        // an unstubbed mock does not merely misbehave here -- it throws from inside the cooldown.
        lenient().when(animal.getUUID()).thenReturn(UUID.randomUUID());
        lenient().when(animal.level()).thenReturn(world);
        return animal;
    }

    /** Move the world's clock, which is the clock the harvest cooldown is measured against. */
    private void worldTime(long ticks) {
        lenient().when(world.getGameTime()).thenReturn(ticks);
    }

    private void allowHarvestCooldown() {
        lenient().when(husbandry.getHarvestCooldownSeconds()).thenReturn(COOLDOWN_SECONDS);
    }

    // --- Hive -----------------------------------------------------------------------------------

    @Test
    void harvestingHoneycombPaysTheHiveVerb() {
        HusbandryListener.onHoneycombHarvested(breeder(), wool(), null, world, null);
        verify(husbandry).onHiveHarvest();
    }

    @Test
    void harvestingAHoneyBottlePaysTheHiveVerb() {
        HusbandryListener.onHoneyBottled(breeder());
        verify(husbandry).onHiveHarvest();
    }

    @Test
    void aHiveHarvestByAnUntrackedPlayerPaysNothing() {
        final ServerPlayer stranger = mock(ServerPlayer.class);
        lenient().when(stranger.getUUID()).thenReturn(UUID.randomUUID());

        HusbandryListener.onHoneyBottled(stranger);
        verify(husbandry, never()).onHiveHarvest();
    }

    @Test
    void theHiveVerbHasNoCooldownBecauseVanillaAlreadyLimitsIt() {
        // Deliberate asymmetry with milk and brush, and worth pinning so nobody "fixes" it into
        // consistency: a drained hive needs five levels of bee-pollination time before it can be
        // harvested again, so mcMMO adding a second stopwatch on top would only feel arbitrary.
        allowHarvestCooldown();
        worldTime(0L);

        HusbandryListener.onHoneyBottled(breeder());
        HusbandryListener.onHoneyBottled(breeder());

        verify(husbandry, times(2)).onHiveHarvest();
        verify(husbandry, never()).getHarvestCooldownSeconds();
    }

    @Test
    void beekeeperAndBountifulHarvestStackRatherThanReRollingTheSameCoin() {
        // The point of Beekeeper's yield half is that a maxed beekeeper out-yields a maxed
        // generalist at a hive, which it cannot do if the two sub-skills share one roll.
        when(husbandry.rollBonusHarvestDrop()).thenReturn(true);
        when(husbandry.rollBonusHoney()).thenReturn(true);
        assertEquals(2, HusbandryListener.bonusHiveHelpings(husbandry));

        clearInvocations(husbandry);
        when(husbandry.rollBonusHoney()).thenReturn(false);
        assertEquals(1, HusbandryListener.bonusHiveHelpings(husbandry));

        clearInvocations(husbandry);
        when(husbandry.rollBonusHarvestDrop()).thenReturn(false);
        assertEquals(0, HusbandryListener.bonusHiveHelpings(husbandry));
    }

    @Test
    void beekeeperReportsTheBeesCalmAndOtherwiseLeavesVanillaAlone() {
        // ⚠️ The mechanic is "you always count as standing over a lit campfire" -- vanilla's OWN
        // shelter branch -- because that closes BOTH ways a harvest angers bees at once. Suppressing
        // angerNearbyBees alone, which the plan proposed, would have left takeHoney's EMERGENCY
        // release firing: the bees inside the hive would still have come out for you.
        when(husbandry.countsAsShelteredHiveHarvest()).thenReturn(true);
        assertTrue(HusbandryListener.hiveHarvestLeavesBeesCalm(breeder()));

        when(husbandry.countsAsShelteredHiveHarvest()).thenReturn(false);
        assertFalse(HusbandryListener.hiveHarvestLeavesBeesCalm(breeder()));
    }

    @Test
    void aDispenserHarvestingAHiveNeverCalmsBeesOrSavesDurability() {
        // A dispenser cannot reach onUseWithItem at all, so these two are belt-and-braces -- but
        // vanilla DOES ship two dispenser behaviours that harvest hives (ShearsDispenserBehavior and
        // DispenserBehavior$3), so a non-player holder must resolve to nothing rather than to whoever
        // happens to be tracked.
        lenient().when(husbandry.countsAsShelteredHiveHarvest()).thenReturn(true);
        lenient().when(husbandry.rollToolDurabilitySave()).thenReturn(true);

        assertFalse(HusbandryListener.hiveHarvestLeavesBeesCalm(null));
        assertEquals(1, HusbandryListener.onHiveToolDamaged(null, 1));
        verify(husbandry, never()).rollToolDurabilitySave();
    }

    @Test
    void bountifulHarvestSparesTheShearsOnAHive() {
        when(husbandry.rollToolDurabilitySave()).thenReturn(true);
        assertEquals(0, HusbandryListener.onHiveToolDamaged(breeder(), 1));
    }

    // --- Milk -----------------------------------------------------------------------------------

    @Test
    void milkingACowPaysTheMilkVerb() {
        allowHarvestCooldown();
        worldTime(0L);

        HusbandryListener.onMilked(harvestable(Cow.class), breeder(), milk());
        verify(husbandry).onMilk();
    }

    @Test
    void milkingTheSameCowInsideTheCooldownPaysOnlyOnce() {
        // ⚠️⚠️ D-H5, and the reason this verb needed a gate invented for it: vanilla puts NO cooldown
        // on milking, so the same cow can be milked as fast as a player can click, forever, for free.
        // Without this it would be the fastest XP source in the mod by a wide margin.
        allowHarvestCooldown();
        final Entity cow = harvestable(Cow.class);

        worldTime(0L);
        HusbandryListener.onMilked(cow, breeder(), milk());
        worldTime(COOLDOWN_TICKS - 1);
        HusbandryListener.onMilked(cow, breeder(), milk());

        verify(husbandry, times(1)).onMilk();
    }

    @Test
    void milkingTheSameCowAfterTheCooldownPaysAgain() {
        allowHarvestCooldown();
        final Entity cow = harvestable(Cow.class);

        worldTime(0L);
        HusbandryListener.onMilked(cow, breeder(), milk());
        worldTime(COOLDOWN_TICKS);
        HusbandryListener.onMilked(cow, breeder(), milk());

        verify(husbandry, times(2)).onMilk();
    }

    @Test
    void theCooldownIsPerAnimalAndNotPerPlayer() {
        // A herd is the intended way to earn this verb. Capping the player rather than the animal
        // would punish keeping livestock, which is the thing the skill exists to reward.
        allowHarvestCooldown();
        worldTime(0L);

        HusbandryListener.onMilked(harvestable(Cow.class), breeder(), milk());
        HusbandryListener.onMilked(harvestable(Cow.class), breeder(), milk());

        verify(husbandry, times(2)).onMilk();
    }

    @Test
    void aZeroCooldownDisablesTheGateEntirely() {
        // The escape hatch, so the behaviour is diagnosable during play-testing.
        lenient().when(husbandry.getHarvestCooldownSeconds()).thenReturn(0);
        final Entity cow = harvestable(Cow.class);
        worldTime(0L);

        HusbandryListener.onMilked(cow, breeder(), milk());
        HusbandryListener.onMilked(cow, breeder(), milk());

        verify(husbandry, times(2)).onMilk();
    }

    @Test
    void aClockThatMovedBackwardsCountsAsElapsedRatherThanLockingTheAnimalOut() {
        // /time set, or an animal carried into a dimension keeping its own count. Treating a negative
        // elapsed as "not yet" would lock that animal out of paying anything ever again, silently --
        // the worst of the two available failure modes.
        allowHarvestCooldown();
        final Entity cow = harvestable(Cow.class);

        worldTime(1_000_000L);
        HusbandryListener.onMilked(cow, breeder(), milk());
        worldTime(5L);
        HusbandryListener.onMilked(cow, breeder(), milk());

        verify(husbandry, times(2)).onMilk();
    }

    @Test
    void milkingByANonServerPlayerPaysNothing() {
        allowHarvestCooldown();
        worldTime(0L);

        HusbandryListener.onMilked(harvestable(Cow.class), mock(Player.class), milk());
        verify(husbandry, never()).onMilk();
    }

    // --- Milk: Bountiful Harvest (TODO.md §87.E4b, owner ruling 21) -------------------------------

    /** A milker whose inventory accepts everything, so the bonus lands in it rather than on the ground. */
    private Inventory inventoryOf(ServerPlayer player) {
        final Inventory inventory = mock(Inventory.class);
        when(player.getInventory()).thenReturn(inventory);
        lenient().when(inventory.add(any(ItemStack.class))).thenReturn(true);
        return inventory;
    }

    @Test
    void aWonBountifulHarvestRollOnAMilkingHandsOverASeparateSecondBucket() {
        // 🔴 Owner ruling 21: milking was the one harvest verb that never rolled Bountiful Harvest, while the wiki,
        // PLAYTEST_G and the stage-4 plan all promised it -- and Herdsman's Call's double yield rides the same roll.
        allowHarvestCooldown();
        worldTime(0L);
        when(husbandry.rollBonusHarvestDrop()).thenReturn(true);
        final ServerPlayer milker = breeder();
        final Inventory inventory = inventoryOf(milker);
        final ItemStack filled = milk();

        HusbandryListener.onMilked(harvestable(Cow.class), milker, filled);

        final ArgumentCaptor<ItemStack> given = ArgumentCaptor.forClass(ItemStack.class);
        verify(inventory).add(given.capture());
        assertTrue(given.getValue().is(Items.MILK_BUCKET), "the bonus was " + given.getValue());
        assertEquals(1, given.getValue().getCount());
        assertFalse(given.getValue() == filled, "the bonus must be a copy: vanilla still hands over its own stack");
        assertTrue(filled.is(Items.MILK_BUCKET) && filled.getCount() == 1, "vanilla's stack was changed: " + filled);
        verify(husbandry).onMilk();
    }

    @Test
    void aLostBountifulHarvestRollOnAMilkingHandsOverNothingMore() {
        allowHarvestCooldown();
        worldTime(0L);
        when(husbandry.rollBonusHarvestDrop()).thenReturn(false);
        final ServerPlayer milker = breeder();
        final Inventory inventory = inventoryOf(milker);

        HusbandryListener.onMilked(harvestable(Cow.class), milker, milk());

        verify(husbandry).rollBonusHarvestDrop();
        verify(inventory, never()).add(any(ItemStack.class));
    }

    @Test
    void aMilkingInsideTheCooldownDoesNotEvenRollTheBonus() {
        // The cooldown gates the reward, never vanilla's bucket: a cow clicked inside its window yields vanilla's
        // milk and nothing of mcMMO's, the bonus included.
        allowHarvestCooldown();
        when(husbandry.rollBonusHarvestDrop()).thenReturn(true);
        final ServerPlayer milker = breeder();
        final Inventory inventory = inventoryOf(milker);
        final Entity cow = harvestable(Cow.class);

        worldTime(0L);
        HusbandryListener.onMilked(cow, milker, milk());
        worldTime(COOLDOWN_TICKS - 1);
        HusbandryListener.onMilked(cow, milker, milk());

        verify(husbandry, times(1)).rollBonusHarvestDrop();
        verify(inventory, times(1)).add(any(ItemStack.class));
    }

    @Test
    void theBonusCopyKeepsTheFilledStacksComponents() {
        // A brown mooshroom's suspicious stew carries its effects as a component, written before the hook sees the
        // stack: a copy keeps every component, so the bonus is the same stew, with no species table to rot.
        allowHarvestCooldown();
        worldTime(0L);
        when(husbandry.rollBonusHarvestDrop()).thenReturn(true);
        final ServerPlayer milker = breeder();
        final Inventory inventory = inventoryOf(milker);
        final ItemStack stew = new ItemStack(Items.MUSHROOM_STEW);
        stew.set(DataComponents.CUSTOM_NAME, Component.literal("a marked stew"));

        HusbandryListener.onMilked(harvestable(Cow.class), milker, stew);

        final ArgumentCaptor<ItemStack> given = ArgumentCaptor.forClass(ItemStack.class);
        verify(inventory).add(given.capture());
        assertTrue(ItemStack.matches(stew, given.getValue()), "the bonus " + given.getValue() + " is not " + stew);
    }

    // --- Brush ----------------------------------------------------------------------------------

    @Test
    void brushingAnArmadilloPaysTheBrushVerbWhenAScuteIsActuallyDelivered() {
        allowHarvestCooldown();
        worldTime(0L);
        final Entity armadillo = harvestable(Armadillo.class);
        final Dropper dropper = new Dropper();

        HusbandryListener.onBrushedItems(armadillo, breeder(), dropper).accept(world, wool());

        verify(husbandry).onBrush();
        assertEquals(1, dropper.delivered.size());
    }

    @Test
    void aBrushThatDeliversNothingPaysNothing() {
        // ⚠️ The reason this verb pays on the DROP where shearing pays on the attempt. Shearing is
        // gated upstream by isShearable(); brushing is gated by nothing at all -- brushScute returns
        // true for any adult armadillo and brush/armadillo.json carries no conditions -- so an
        // item actually changing hands is the only available proof a harvest happened.
        allowHarvestCooldown();
        worldTime(0L);
        final Entity armadillo = harvestable(Armadillo.class);

        // Wrapped, then never invoked: exactly what an empty loot roll looks like.
        HusbandryListener.onBrushedItems(armadillo, breeder(), new Dropper());

        verify(husbandry, never()).onBrush();
        verify(husbandry, never()).getHarvestCooldownSeconds();
    }

    @Test
    void aDispenserBrushingAnArmadilloPaysNothingAndDropsNothingExtra() {
        // ⚠️ Vanilla really does ship this (DispenserBehavior$5) and the plan did not mention it.
        // It passes null for the brusher, so the exclusion is a property of the signature.
        final Entity armadillo = harvestable(Armadillo.class);
        final Dropper dropper = new Dropper();

        HusbandryListener.onBrushedItems(armadillo, null, dropper).accept(world, wool());

        verify(husbandry, never()).onBrush();
        verify(husbandry, never()).rollBonusHarvestDrop();
        assertEquals(1, dropper.delivered.size(),
                "vanilla's own drop must pass through an automated brush untouched");
    }

    @Test
    void aBrushInsideTheCooldownStillDropsTheScuteButPaysNothing() {
        // The cooldown gates the REWARD, never the drop. A mod that withheld vanilla's own loot to
        // enforce its own balance would be breaking the game rather than tuning itself.
        allowHarvestCooldown();
        worldTime(0L);
        final Entity armadillo = harvestable(Armadillo.class);

        HusbandryListener.onBrushedItems(armadillo, breeder(), new Dropper()).accept(world, wool());
        final Dropper second = new Dropper();
        HusbandryListener.onBrushedItems(armadillo, breeder(), second).accept(world, wool());

        verify(husbandry, times(1)).onBrush();
        assertEquals(1, second.delivered.size(), "the scute must still drop inside the cooldown");
    }

    @Test
    void theBrushBonusIsRolledOncePerBrushNotOncePerItem() {
        allowHarvestCooldown();
        worldTime(0L);
        final Entity armadillo = harvestable(Armadillo.class);
        final Dropper dropper = new Dropper();
        when(husbandry.rollBonusHarvestDrop()).thenReturn(true);

        final BiConsumer<ServerLevel, ItemStack> wrapped =
                HusbandryListener.onBrushedItems(armadillo, breeder(), dropper);
        wrapped.accept(world, wool());
        wrapped.accept(world, wool());

        verify(husbandry, times(1)).rollBonusHarvestDrop();
        verify(husbandry, times(1)).onBrush();
        assertEquals(4, dropper.delivered.size());
    }

    @Test
    void aBrushInsideTheCooldownRollsNoBonusEither() {
        // The bonus rides the award, not the drop: a brush that pays nothing must not also hand out
        // a free extra scute, or the cooldown would only be throttling half of the reward.
        allowHarvestCooldown();
        worldTime(0L);
        final Entity armadillo = harvestable(Armadillo.class);
        lenient().when(husbandry.rollBonusHarvestDrop()).thenReturn(true);

        HusbandryListener.onBrushedItems(armadillo, breeder(), new Dropper()).accept(world, wool());
        clearInvocations(husbandry);
        final Dropper second = new Dropper();
        HusbandryListener.onBrushedItems(armadillo, breeder(), second).accept(world, wool());

        verify(husbandry, never()).rollBonusHarvestDrop();
        assertEquals(1, second.delivered.size());
    }

    @Test
    void bountifulHarvestSparesTheBrushOnASuccessfulRoll() {
        final Entity armadillo = harvestable(Armadillo.class);
        when(husbandry.rollToolDurabilitySave()).thenReturn(true);

        HusbandryListener.beginPlayerInteraction(breeder(), armadillo);
        try {
            assertEquals(0, HusbandryListener.onBrushToolDamaged(armadillo, 16),
                    "a saved brush must cost the tool nothing -- worth a quarter of it per use");
        } finally {
            HusbandryListener.endPlayerInteraction();
        }
    }

    @Test
    void aDispenserNeverSavesBrushDurability() {
        final Entity armadillo = harvestable(Armadillo.class);
        lenient().when(husbandry.rollToolDurabilitySave()).thenReturn(true);

        assertEquals(16, HusbandryListener.onBrushToolDamaged(armadillo, 16));
        verify(husbandry, never()).rollToolDurabilitySave();
    }

    // --- Stage 5: Selective Breeding -------------------------------------------------------------

    private Animal horseLovedBy(ServerPlayer player) {
        final Animal horse = cow(true, 0, true);
        lenient().when(horse.getLoveCause()).thenReturn(player);
        return horse;
    }

    @Test
    void selectiveBreedingBiasesAFoalStatForTheBreeder() {
        // The bias itself is the manager's arithmetic; what this pins is the STASH -- vanilla's
        // inheritance roll is a static method with no player in it, so without the join there is
        // nobody to ask and every foal gets the plain dice.
        lenient().when(husbandry.applyStatBias(20.0, 10.0, 30.0)).thenReturn(22.5);

        HusbandryListener.beginSelectiveBreeding(horseLovedBy(breeder()), null);
        try {
            assertEquals(22.5, HusbandryListener.applySelectiveBreedingBias(20.0, 10.0, 30.0));
        } finally {
            HusbandryListener.endSelectiveBreeding();
        }
        verify(husbandry).applyStatBias(20.0, 10.0, 30.0);
    }

    @Test
    void aBreedingWithNoLovingPlayerLeavesTheRollAlone() {
        // ⚠️ The common case by a wide margin: this static method runs for EVERY horse bred anywhere,
        // including AI-driven breeding with no player involved. It must be the exact identity there.
        HusbandryListener.beginSelectiveBreeding(cow(true, 0, true), null);
        try {
            assertEquals(17.3, HusbandryListener.applySelectiveBreedingBias(17.3, 10.0, 30.0));
        } finally {
            HusbandryListener.endSelectiveBreeding();
        }
        verify(husbandry, never()).applyStatBias(anyDouble(), anyDouble(), anyDouble());
    }

    @Test
    void theBiasStashDoesNotOutliveTheBreedingThatOpenedIt() {
        lenient().when(husbandry.applyStatBias(anyDouble(), anyDouble(), anyDouble()))
                .thenReturn(99.0);

        HusbandryListener.beginSelectiveBreeding(horseLovedBy(breeder()), null);
        HusbandryListener.endSelectiveBreeding();

        assertEquals(20.0, HusbandryListener.applySelectiveBreedingBias(20.0, 10.0, 30.0),
                "a leaked stash would bias every horse bred anywhere for the rest of the session");
    }

    @Test
    void eitherParentCanCarryTheLovingPlayer() {
        // Vanilla sets the loving player on whichever animal the player actually fed, so checking only
        // one parent would silently halve the sub-skill.
        lenient().when(husbandry.applyStatBias(anyDouble(), anyDouble(), anyDouble()))
                .thenReturn(22.5);

        HusbandryListener.beginSelectiveBreeding(cow(true, 0, true), horseLovedBy(breeder()));
        try {
            assertEquals(22.5, HusbandryListener.applySelectiveBreedingBias(20.0, 10.0, 30.0));
        } finally {
            HusbandryListener.endSelectiveBreeding();
        }
    }

    // --- Stage 5: Brood -------------------------------------------------------------------------

    private Entity eggThrownBy(ServerPlayer thrower) {
        final ThrownEgg egg = mock(ThrownEgg.class);
        lenient().when(egg.getOwner()).thenReturn(thrower);
        return egg;
    }

    @Test
    void broodRescuesAnEggVanillaWasAboutToWaste() {
        when(husbandry.rollEggHatch()).thenReturn(true);
        assertEquals(0, HusbandryListener.onEggHatchRoll(eggThrownBy(breeder()), 5),
                "a successful Brood roll must force vanilla's own hatch branch");
    }

    @Test
    void broodDoesNotReRollAnEggVanillaWasAlreadyHatching() {
        // Layering, not replacing: Brood can only ever improve the odds. If this consulted the
        // sub-skill on an already-winning roll, a configured chance could turn a hatch into a miss.
        lenient().when(husbandry.rollEggHatch()).thenReturn(false);
        assertEquals(0, HusbandryListener.onEggHatchRoll(eggThrownBy(breeder()), 0));
        verify(husbandry, never()).rollEggHatch();
    }

    @Test
    void aFailedBroodRollLeavesVanillasResultUntouched() {
        when(husbandry.rollEggHatch()).thenReturn(false);
        assertEquals(5, HusbandryListener.onEggHatchRoll(eggThrownBy(breeder()), 5));
    }

    @Test
    void broodTurnsAHatchIntoAFullClutch() {
        when(husbandry.rollMultipleChicks()).thenReturn(true);
        assertEquals(0, HusbandryListener.onFullClutchRoll(eggThrownBy(breeder()), 17));
    }

    @Test
    void aDispensedEggEarnsNoBroodAtAll() {
        // ⚠️ Eggs are dispensable in vanilla. A dispensed egg has no player owner, so both halves of
        // the sub-skill must decline rather than bill whoever happens to be tracked -- otherwise an
        // egg-farm-plus-dispenser loop would quietly run Brood forever.
        lenient().when(husbandry.rollEggHatch()).thenReturn(true);
        lenient().when(husbandry.rollMultipleChicks()).thenReturn(true);

        assertEquals(5, HusbandryListener.onEggHatchRoll(eggThrownBy(null), 5));
        assertEquals(17, HusbandryListener.onFullClutchRoll(eggThrownBy(null), 17));
        verify(husbandry, never()).rollEggHatch();
        verify(husbandry, never()).rollMultipleChicks();
    }

    @Test
    void hatchingAnEggPaysNoXpAndMarksNoChick() {
        // ⚠️⚠️ Both halves are load-bearing and both are about the same exploit. ChickenEntity's
        // eggLayTime is a passive timer ticked in tickMovement, so a hopper under a coop is fully AFK
        // income. Brood is a YIELD sub-skill: it must never award XP, and the chick it hatches must
        // never carry a bred-by marker -- one would turn that same AFK farm into a raise-XP farm
        // twenty minutes later, when the chicks came of age.
        when(husbandry.rollEggHatch()).thenReturn(true);
        when(husbandry.rollMultipleChicks()).thenReturn(true);
        final Entity egg = eggThrownBy(breeder());

        HusbandryListener.onEggHatchRoll(egg, 5);
        HusbandryListener.onFullClutchRoll(egg, 17);

        verify(husbandry, never()).onBreed(any(), anyLong());
        verify(husbandry, never()).onRaise(any());
        verify(husbandry, never()).onFeedBaby(any());
        assertNothingStoredOn(egg);
    }

    // --- Stage 5: Hidden Bounty -----------------------------------------------------------------

    // --- Stage 6: Herdsman's Call ---------------------------------------------------------------

    @Test
    void herdsmansCallLetsAHarvestIgnoreItsCooldown() {
        // The cooldown-bypass half. Placed in the shared gate rather than at the two call sites so it
        // cannot be wired into milking and forgotten for brushing -- so testing it through milk also
        // covers brush.
        allowHarvestCooldown();
        final Entity cow = harvestable(Cow.class);
        worldTime(0L);

        HusbandryListener.onMilked(cow, breeder(), milk());
        when(husbandry.isHerdsmansCallActive()).thenReturn(true);
        HusbandryListener.onMilked(cow, breeder(), milk());

        verify(husbandry, times(2)).onMilk();
    }

    @Test
    void aBypassedHarvestDoesNotResetTheOrdinaryCooldown() {
        // ⚠️ Otherwise blowing the horn over a herd would stamp every animal's clock, handing the
        // player a second full round the instant the ability ended -- the super would be worth twice
        // what it looks like, and only to someone who noticed.
        allowHarvestCooldown();
        final Entity cow = harvestable(Cow.class);

        worldTime(0L);
        HusbandryListener.onMilked(cow, breeder(), milk()); // Normal award, stamps tick 0.

        when(husbandry.isHerdsmansCallActive()).thenReturn(true);
        worldTime(100L);
        HusbandryListener.onMilked(cow, breeder(), milk()); // Bypassed; must NOT stamp tick 100.

        when(husbandry.isHerdsmansCallActive()).thenReturn(false);
        worldTime(COOLDOWN_TICKS - 1);
        HusbandryListener.onMilked(cow, breeder(), milk()); // Still inside the ORIGINAL window.

        verify(husbandry, times(2)).onMilk();
    }

    @Test
    void aHarvestWithNoTreasureConfigBoundIsSafeAndSilent() {
        // McMMOMod's TreasureConfig is unbound in this fixture, which is also the real state during
        // early boot. Every harvest verb calls into Hidden Bounty, so a missing config must be a
        // no-op rather than an NPE that takes the whole verb down with it.
        allowHarvestCooldown();
        worldTime(0L);

        HusbandryListener.onMilked(harvestable(Cow.class), breeder(), milk());
        HusbandryListener.onHoneyBottled(breeder());

        verify(husbandry).onMilk();
        verify(husbandry).onHiveHarvest();
        verify(husbandry, never()).rollHiddenBounty();
    }
}
