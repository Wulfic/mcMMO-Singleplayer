package com.gmail.nossr50.mc.listeners;

import com.gmail.nossr50.locale.McLocale;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.config.GeneralConfig;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.experience.XPGainReason;
import com.gmail.nossr50.datatypes.experience.XPGainSource;
import com.gmail.nossr50.datatypes.mobs.MobOrigin;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.player.PlayerProfile;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.loader.EntityData;
import com.gmail.nossr50.loader.TestLoader;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.PlatformPlayer;
import com.gmail.nossr50.skills.hunter.HunterManager;
import com.gmail.nossr50.skills.stealth.StealthManager;
import com.gmail.nossr50.skills.swords.SwordsManager;
import com.gmail.nossr50.util.McTestRegistries;
import com.gmail.nossr50.util.player.UserManager;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
//? if >=26.2 {
import net.minecraft.world.entity.EntityTypes;
//?}
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/**
 * A player hitting their own tamed pet (owner ruling, TODO.md §87.C3, C3-M4: legacy).
 *
 * <p>Legacy {@code CombatUtils#processCombatAttack} returns before its weapon dispatch when the target is the attacker's
 * own pet ({@code isFriendlyPet}): no super-ability activation, no bonus damage, no XP. And its
 * {@code processCombatXP} scales any mob a player tamed by {@code Experience_Formula.Player_Tamed.Multiplier} (0 by
 * default), after the spawn-origin markers in an {@code else if} chain, so a bred pet is paid as bred. Every test drives
 * the real dispatch ({@code onModifyAppliedDamage}) or the real arm, never a re-derived predicate.
 *
 * <p>The untamed and someone-else's-pet cases are the converse: the same swing, the same sword, and the bonus and the
 * XP both appear, so a check that switched every wolf off would fail here.
 */
class EntityDamageListenerOwnPetTest {

    @BeforeAll
    static void bootstrapRegistries() {
        McTestRegistries.bootstrap();
    }

    private static final float EPSILON = 1.0E-4F;
    private static final float SWING = 6.0F;
    private static final double STAB = 2.0D;
    /** {@code (int) (min(SWING + STAB, health) * Animals(1.0) * 10)}, the legacy formula for an untamed wolf. */
    private static final float WOLF_XP = 80.0F;

    private UUID playerId;
    private McMMOPlayer mmoPlayer;
    private ServerPlayer attacker;
    private SwordsManager swords;
    private ExperienceConfig experience;
    private EntityData entityData;

    @BeforeEach
    void setUp() {
        entityData = mock(EntityData.class);
        TestLoader.useEntityData(entityData);
        playerId = UUID.randomUUID();

        final GeneralConfig generalConfig = mock(GeneralConfig.class);
        lenient().when(generalConfig.getPVEEnabled(any())).thenReturn(true);
        lenient().when(generalConfig.getPVPEnabled(any())).thenReturn(true);
        McMMOMod.setGeneralConfig(generalConfig);

        final AdvancedConfig advancedConfig = mock(AdvancedConfig.class);
        lenient().when(advancedConfig.getHunterMasteryRangedDamageMultiplier()).thenReturn(1.0D);
        lenient().when(advancedConfig.doesNotificationUseActionBar(any())).thenReturn(false);
        McMMOMod.setAdvancedConfig(advancedConfig);

        experience = mock(ExperienceConfig.class);
        lenient().when(experience.getAnimalsXP(anyString())).thenReturn(1.0D);
        lenient().when(experience.getAnimalsXP()).thenReturn(1.0D);
        // The shipped multipliers: every origin but breeding pays nothing, a tamed mob pays nothing.
        lenient().when(experience.getMobOriginXpMultiplier(any())).thenAnswer(call -> {
            final MobOrigin origin = call.getArgument(0);
            return switch (origin) {
                case NATURAL, UNKNOWN, BRED -> 1.0D;
                default -> 0.0D;
            };
        });
        lenient().when(experience.getTamedMobXpMultiplier()).thenReturn(0.0D);
        lenient().when(experience.useCombatHPCeiling()).thenReturn(false);
        McMMOMod.setExperienceConfig(experience);

        final PlayerProfile profile = new PlayerProfile("Steve", playerId, 0);
        final PlatformPlayer platformPlayer = mock(PlatformPlayer.class);
        lenient().when(platformPlayer.locale()).thenReturn(McLocale.ENGLISH);
        lenient().when(platformPlayer.getUniqueId()).thenReturn(playerId);
        mmoPlayer = mock(McMMOPlayer.class);
        lenient().when(mmoPlayer.locale()).thenReturn(McLocale.ENGLISH);
        lenient().when(mmoPlayer.getPlayer()).thenReturn(platformPlayer);
        lenient().when(mmoPlayer.getProfile()).thenReturn(profile);
        lenient().when(mmoPlayer.useChatNotifications()).thenReturn(true);
        lenient().when(mmoPlayer.getAttackStrength()).thenReturn(1.0F);
        lenient().when(mmoPlayer.getHunterManager()).thenReturn(new HunterManager(mmoPlayer));
        swords = mock(SwordsManager.class);
        lenient().when(swords.canUseStab()).thenReturn(true);
        lenient().when(swords.getStabDamage()).thenReturn(STAB);
        lenient().when(swords.canActivateAbility()).thenReturn(true);
        lenient().when(mmoPlayer.getSwordsManager()).thenReturn(swords);
        UserManager.track(mmoPlayer);

        attacker = player(new ItemStack(Items.IRON_SWORD));
    }

    @AfterEach
    void tearDown() {
        UserManager.cleanupPlayer(mmoPlayer);
        McMMOMod.setGeneralConfig(null);
        McMMOMod.setAdvancedConfig(null);
        McMMOMod.setExperienceConfig(null);
        EntityDamageListener.clear();
        HunterListener.resetFirstKillLogForTesting();
    }

    // --- fixtures -------------------------------------------------------------------------------

    private ServerPlayer player(ItemStack mainHand) {
        final MinecraftServer server = mock(MinecraftServer.class);
        lenient().when(server.getTickCount()).thenReturn(10_000);
        final ServerLevel world = mock(ServerLevel.class);
        lenient().when(world.getServer()).thenReturn(server);

        final ServerPlayer player = mock(ServerPlayer.class);
        lenient().when(player.getUUID()).thenReturn(playerId);
        lenient().when(player.level()).thenReturn(world);
        lenient().when(player.getMainHandItem()).thenReturn(mainHand);
        lenient().when(player.isSprinting()).thenReturn(false);
        lenient().when(player.isShiftKeyDown()).thenReturn(false);
        return player;
    }

    /** A wolf with 20 health, tamed by {@code owner} (null: wild). */
    private static Wolf wolf(UUID owner) {
        final Wolf wolf = mock(Wolf.class);
        //? if >=26.2 {
        Mockito.doReturn(EntityTypes.WOLF).when(wolf).getType();
        //?} else {
        /*Mockito.doReturn(EntityType.WOLF).when(wolf).getType();
        *///?}
        lenient().when(wolf.getUUID()).thenReturn(UUID.randomUUID());
        lenient().when(wolf.getHealth()).thenReturn(20.0F);
        lenient().when(wolf.getOwnerReference()).thenReturn(owner == null ? null : EntityReference.of(owner));
        return wolf;
    }

    private DamageSource melee() {
        final DamageSource source = mock(DamageSource.class);
        lenient().when(source.getEntity()).thenReturn(attacker);
        lenient().when(source.getDirectEntity()).thenReturn(attacker);
        lenient().when(source.is(any(ResourceKey.class))).thenReturn(false);
        lenient().when(source.is(any(TagKey.class))).thenReturn(false);
        return source;
    }

    private DamageSource arrowFrom(Entity shooter) {
        final Arrow projectile = mock(Arrow.class);
        lenient().when(projectile.getOwner()).thenReturn(shooter);
        final DamageSource source = mock(DamageSource.class);
        lenient().when(source.getEntity()).thenReturn(shooter);
        lenient().when(source.getDirectEntity()).thenReturn(projectile);
        lenient().when(source.is(any(ResourceKey.class))).thenReturn(false);
        lenient().when(source.is(any(TagKey.class))).thenReturn(false);
        return source;
    }

    private void seedKills(String mobId, int count) {
        while (mmoPlayer.getProfile().getMobKills(mobId) < count) {
            mmoPlayer.getProfile().incrementMobKills(mobId);
        }
    }

    // --- the weapon arm -------------------------------------------------------------------------

    @Test
    void aSwordSwingAtYourOwnPetGetsNothingFromMcMMO() {
        final float landed = EntityDamageListener.onModifyAppliedDamage(wolf(playerId), melee(), SWING);

        assertEquals(SWING, landed, EPSILON, "mcMMO added damage to a swing at the player's own pet");
        verify(mmoPlayer, never()).beginXpGain(any(), anyFloat(), any(), any());
        verify(mmoPlayer, never()).checkAbilityActivation(any());
    }

    @Test
    void theSameSwingAtAWildWolfGetsTheBonusTheXpAndTheActivation() {
        final float landed = EntityDamageListener.onModifyAppliedDamage(wolf(null), melee(), SWING);

        assertEquals(SWING + (float) STAB, landed, EPSILON);
        verify(mmoPlayer).beginXpGain(eq(PrimarySkillType.SWORDS), eq(WOLF_XP), eq(XPGainReason.PVE),
                eq(XPGainSource.SELF));
        verify(mmoPlayer).checkAbilityActivation(PrimarySkillType.SWORDS);
    }

    @Test
    void someoneElsesPetTakesTheBonusButPaysXpTimesPlayerTamed() {
        final Wolf strangersPet = wolf(UUID.randomUUID());

        assertEquals(SWING + (float) STAB, EntityDamageListener.onModifyAppliedDamage(strangersPet, melee(), SWING),
                EPSILON);
        verify(mmoPlayer, never()).beginXpGain(any(), anyFloat(), any(), any());

        // Not a hard-coded zero: the operator's figure is what scales it.
        when(experience.getTamedMobXpMultiplier()).thenReturn(0.5D);
        EntityDamageListener.onModifyAppliedDamage(strangersPet, melee(), SWING);
        verify(mmoPlayer).beginXpGain(eq(PrimarySkillType.SWORDS), eq(WOLF_XP / 2), eq(XPGainReason.PVE),
                eq(XPGainSource.SELF));
    }

    @Test
    void aBredPetIsPaidAsBredBecauseTheOriginMarkerComesFirst() {
        // Legacy's else-if chain: spawner, portal, egg, bred, THEN tamed. A pup two tamed wolves made is bred.
        final Wolf bredPet = wolf(UUID.randomUUID());
        when(entityData.mobOrigin(bredPet)).thenReturn(MobOrigin.BRED.storageKey());

        EntityDamageListener.onModifyAppliedDamage(bredPet, melee(), SWING);

        verify(mmoPlayer).beginXpGain(eq(PrimarySkillType.SWORDS), eq(WOLF_XP), eq(XPGainReason.PVE),
                eq(XPGainSource.SELF));
    }

    @Test
    void anArrowIntoYourOwnPetKeepsItsBonusesButPaysNoXp() {
        // Legacy's projectile arm has no friendly-pet return; the Player_Tamed multiplier zeroes the XP. Hunter's
        // ranged mastery is the bonus here that this test can see, since no bow skill is mocked.
        seedKills("minecraft:wolf", HunterManager.MASTERY_THRESHOLDS[HunterManager.MASTERY_THRESHOLDS.length - 1]);
        final double bonus = HunterManager.MASTERY_DAMAGE_BONUS[HunterManager.MASTERY_DAMAGE_BONUS.length - 1];

        assertEquals(SWING + (float) bonus,
                EntityDamageListener.applyHunterMastery(wolf(playerId), arrowFrom(attacker), SWING), EPSILON);
    }

    // --- the port's own melee additions ----------------------------------------------------------

    @Test
    void huntersMeleeMasteryAddsNothingAgainstYourOwnPet() {
        seedKills("minecraft:wolf", HunterManager.MASTERY_THRESHOLDS[HunterManager.MASTERY_THRESHOLDS.length - 1]);
        final double bonus = HunterManager.MASTERY_DAMAGE_BONUS[HunterManager.MASTERY_DAMAGE_BONUS.length - 1];

        assertEquals(SWING, EntityDamageListener.applyHunterMastery(wolf(playerId), melee(), SWING), EPSILON);
        assertEquals(SWING + (float) bonus, EntityDamageListener.applyHunterMastery(wolf(null), melee(), SWING),
                EPSILON);
    }

    @Test
    void anAssassinBackstabOnYourOwnPetAddsNothing() {
        when(attacker.isShiftKeyDown()).thenReturn(true);
        final StealthManager stealth = mock(StealthManager.class);
        when(stealth.assassinReady(anyBoolean(), anyLong())).thenReturn(true);
        when(stealth.getAssassinDamageMultiplier()).thenReturn(3.0D);
        when(mmoPlayer.getStealthManager()).thenReturn(stealth);

        assertEquals(SWING, EntityDamageListener.applyAssassin(wolf(playerId), melee(), SWING), EPSILON);
        assertEquals(SWING * 3.0F, EntityDamageListener.applyAssassin(wolf(null), melee(), SWING), EPSILON);
    }
}
