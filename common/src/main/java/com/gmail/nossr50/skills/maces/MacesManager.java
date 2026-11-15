package com.gmail.nossr50.skills.maces;

import com.gmail.nossr50.datatypes.interactions.NotificationType;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.datatypes.skills.SuperAbilityType;
import com.gmail.nossr50.datatypes.skills.ToolType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.PlatformLivingEntity;
import com.gmail.nossr50.skills.SkillManager;
import com.gmail.nossr50.util.Permissions;
import com.gmail.nossr50.util.player.NotificationManager;
import com.gmail.nossr50.util.random.ProbabilityUtil;
import com.gmail.nossr50.platform.ParticleEffectUtils;
import com.gmail.nossr50.util.skills.RankUtils;
import com.gmail.nossr50.util.sounds.SoundManager;
import com.gmail.nossr50.util.sounds.SoundType;
import com.gmail.nossr50.platform.PlatformSoundCategory;
import org.jetbrains.annotations.NotNull;

/**
 * Maces skill manager. Carries the Crush damage math (composed into the melee hit total by
 * {@link com.gmail.nossr50.skills.MeleeDamageBonus}) and the Cripple on-hit Slowness effect (driven
 * from {@code fabric.listeners.EntityDamageListener} after the hit is settled, alongside Rupture).
 *
 * <p>Legacy's {@code mockSpigotMatch} / {@code slowEffectType} registry-lookup plumbing is dropped:
 * it existed to resolve the Slowness {@code PotionEffectType} across Bukkit versions, whereas the
 * vanilla constant {@link net.minecraft.world.effect.MobEffects#SLOWNESS} is fixed. The Slowness
 * application itself lives behind {@link PlatformLivingEntity#applySlowness}, keeping this class
 * MC-free and unit-testable. The Cripple activation particle is deferred with the other combat
 * particles (Dodge/Rupture) until a particle adapter lands.
 */
public class MacesManager extends SkillManager {
    public MacesManager(McMMOPlayer mmoPlayer) {
        super(mmoPlayer, PrimarySkillType.MACES);
    }

    /**
     * Whether this hit may turn Shockwave on: the mace was readied (right-click), the Swords /
     * Axes shape. The rank, cooldown and "already on" gates are {@code checkAbilityActivation}'s.
     */
    public boolean canActivateAbility() {
        return mmoPlayer.getToolPreparationMode(ToolType.MACES);
    }

    /** Whether Shockwave is unlocked and on, so this mace hit sends one (88.E E.1). */
    public boolean canUseShockwave() {
        if (!RankUtils.hasUnlockedSubskill(mmoPlayer, SubSkillType.MACES_SHOCKWAVE)) {
            return false;
        }
        return mmoPlayer.getAbilityMode(SuperAbilityType.SHOCKWAVE);
    }

    /**
     * How far the shockwave reaches past the struck target's box, in blocks. A falling smash attack
     * (vanilla's {@code MACE_SMASH} damage) multiplies it.
     *
     * @param smash whether the hit is a mace smash attack
     */
    public static double getShockwaveRadius(boolean smash) {
        final double radius = McMMOMod.getAdvancedConfig().getShockwaveRadius();
        return smash ? radius * McMMOMod.getAdvancedConfig().getShockwaveSmashRadiusMultiplier() : radius;
    }

    /**
     * The damage each mob in the shockwave takes: {@code Damage_Fraction} of the hit's damage (the
     * damage the struck target takes, after mcMMO's own bonuses).
     */
    public static double getShockwaveDamage(double hitDamage) {
        return hitDamage * McMMOMod.getAdvancedConfig().getShockwaveDamageFraction();
    }

    /**
     * Get the Crush damage bonus.
     *
     * @return the Crush damage bonus.
     */
    public double getCrushDamage() {
        if (!Permissions.canUseSubSkill(getPlayer(), SubSkillType.MACES_CRUSH)) {
            return 0;
        }

        int rank = RankUtils.getRank(getPlayer(), SubSkillType.MACES_CRUSH);

        if (rank > 0) {
            return (0.5D + (rank * 1.D));
        }

        return 0;
    }

    /**
     * Process a Cripple attempt against a target the player just hit (and did not kill). Ports legacy
     * {@code MacesManager#processCripple}: if the target is not already slowed, roll the rank's
     * Chance_To_Apply_On_Hit (scaled by attack strength) and, on success, apply Slowness.
     *
     * <p>⚠️ FIXED UPSTREAM BUG (CONVERSION_TODO §F #9 — rank-0 array-index landmine): legacy gates
     * this on {@code Permissions.canUseSubSkill(MACES_CRIPPLE)}, a permission node that does <em>not</em>
     * imply a rank. At rank 0 the odds lookup {@code getCrippleChanceToApplyOnHit(0)} indexes
     * {@code defaultCrippleValues[-1]} — evaluated eagerly as the {@code getDouble} default argument —
     * and throws {@link ArrayIndexOutOfBoundsException}. The vendored {@code AdvancedConfig} carries the
     * identical pattern, so a mace-swinging player below the Cripple unlock would crash on hit. Gated
     * here on {@link RankUtils#hasUnlockedSubskill} (rank &ge; 1) instead — both crash-safe and the
     * check the permission node was standing in for (you cannot Cripple without having unlocked
     * Cripple).
     *
     * <p>⚠️ <b>This note used to add "and this port's permission check is unconditionally
     * {@code true}", which was correct and was the actual bug.</b> {@code canUseSubSkill} had dropped
     * legacy's {@code hasUnlockedSubskill} conjunct; it was diagnosed here, worked around locally, and
     * left broken for every other caller — where it went on to ship Mining's Mother Lode from level 1
     * (GitHub #11). 🔑 <em>A helper found lying is a defect in the helper, not a hazard to route
     * around.</em> The conjunct is restored, so this gate is now belt-and-braces rather than the only
     * thing standing between a rank-0 player and the exception.
     *
     * <p>The player-target branch of {@link #getCrippleTickDuration}/{@link #getCrippleStrength} is
     * dead in singleplayer (the only player is the attacker), so the mob values are used unconditionally
     * — the same honest collapse the rest of the port applies to PvP arms.
     *
     * @param target         the entity that was hit (already confirmed to have survived the swing)
     * @param attackStrength the attacker's captured attack-cooldown charge, scaling the roll
     */
    public void processCripple(@NotNull PlatformLivingEntity target, float attackStrength) {
        // Don't stack Cripple on an already-slowed target (legacy getPotionEffect(SLOWNESS) != null).
        if (target.hasSlowness()) {
            return;
        }
        if (!RankUtils.hasUnlockedSubskill(mmoPlayer, SubSkillType.MACES_CRIPPLE)) {
            return; // see §F #9 above — also the faithful "have you unlocked Cripple?" gate.
        }

        int crippleRank = RankUtils.getRank(getPlayer(), SubSkillType.MACES_CRIPPLE);
        double crippleOdds =
                McMMOMod.getAdvancedConfig().getCrippleChanceToApplyOnHit(crippleRank) * attackStrength;

        if (!ProbabilityUtil.isStaticSkillRNGSuccessful(PrimarySkillType.MACES, mmoPlayer,
                crippleOdds)) {
            return;
        }

        if (mmoPlayer.useChatNotifications()) {
            NotificationManager.sendPlayerInformation(mmoPlayer, NotificationType.SUBSKILL_MESSAGE,
                    "Maces.SubSkill.Cripple.Activated");
        }
        target.applySlowness(getCrippleTickDuration(), getCrippleStrength());
        ParticleEffectUtils.playCrippleEffect(target);
        // Legacy played this at the target's location; in singleplayer the only listener is the
        // attacker, so it routes through SoundManager like every other mcMMO sound and stays
        // governed by sounds.yml. 0.2F is legacy's pitch modifier.
        SoundManager.sendCategorizedSound(getPlayer(), SoundType.CRIPPLE, PlatformSoundCategory.PLAYERS,
                0.2F);
    }

    /**
     * How long a crippled target stays slowed, in ticks — now {@code Skills.Maces.Cripple
     * .Duration_Ticks}, closing upstream's {@code TODO: Make configurable}.
     *
     * <p>⚠️ <b>The {@code isPlayerTarget} parameter is gone, not defaulted.</b> Legacy returned a
     * weaker value (20 ticks / Slowness II) against players, and both call sites here passed
     * {@code false} — except {@code MacesStatsRenderer}, which passed {@code true} to print
     * "Cripple Duration: 1.0s vs Players, 1.5s vs Mobs" on {@code /mcstats maces}. There are no
     * other players in singleplayer, so half that line was a number describing something that
     * cannot happen. Same ruling as Unarmed's Disarm (audit item 1.1): strip the surface rather
     * than leave a knob that can never be honest.
     */
    public static int getCrippleTickDuration() {
        return McMMOMod.getAdvancedConfig().getCrippleDurationTicks();
    }

    /** The Slowness amplifier Cripple applies. @see #getCrippleTickDuration() */
    public static int getCrippleStrength() {
        return McMMOMod.getAdvancedConfig().getCrippleSlownessLevel();
    }
}
