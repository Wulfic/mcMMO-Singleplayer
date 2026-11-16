package com.gmail.nossr50.skills.crossbows;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.datatypes.skills.SuperAbilityType;
import com.gmail.nossr50.datatypes.skills.ToolType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.PlatformPlayer;
import com.gmail.nossr50.skills.SkillManager;
import com.gmail.nossr50.util.Permissions;
import com.gmail.nossr50.util.random.ProbabilityUtil;
import com.gmail.nossr50.util.skills.RankUtils;

/**
 * Crossbows skill manager — the twin of {@link com.gmail.nossr50.skills.archery.Archery}: Powered Shot's damage and
 * Trick Shot's ricochet gate ({@link #canTrickShot}).
 *
 * <p>Upstream's {@code handleRicochet} / {@code spawnReflectedArrow} spawned a <em>copy</em> of the arrow along the
 * reflection, because Bukkit cannot cancel a hit, and then copied its state and metadata across. This port reflects
 * the same arrow in place instead ({@code AbstractArrowTrickShotMixin}, geometry in {@link TrickShot}), so everything
 * upstream copied is simply kept. Upstream's {@code Crossbows} helper that fed it off {@code ProjectileHitEvent} is
 * that mixin.
 *
 * <p>Config statics use live {@link McMMOMod#getAdvancedConfig()} reads (same fragility fix as
 * {@code Archery}). Note {@code getPoweredShotDamageMax()} intentionally reads the Archery Skill Shot
 * cap in the bundled config — the legacy getter shares that key.
 */
public class CrossbowsManager extends SkillManager {
    public CrossbowsManager(McMMOPlayer mmoPlayer) {
        super(mmoPlayer, PrimarySkillType.CROSSBOWS);
    }

    /**
     * Whether this crossbow shot may turn Super Shotgun on (88.E E.3): the crossbow was readied by a sneaking
     * right-click. The rank, cooldown and "already on" gates are {@code checkAbilityActivation}'s.
     */
    public boolean canActivateAbility() {
        return mmoPlayer.getToolPreparationMode(ToolType.CROSSBOW);
    }

    /** Whether Super Shotgun is unlocked and on, so the crossbow shot being fired adds its extra bolts. */
    public boolean canUseSuperShotgun() {
        if (!RankUtils.hasUnlockedSubskill(mmoPlayer, SubSkillType.CROSSBOWS_SUPER_SHOTGUN)) {
            return false;
        }
        return mmoPlayer.getAbilityMode(SuperAbilityType.SUPER_SHOTGUN);
    }

    /**
     * Whether an arrow this player loosed from a crossbow ricochets off the block it just hit (Trick Shot, TODO.md
     * §87.E8). Upstream's {@code spawnReflectedArrow}, with one deliberate change.
     *
     * <p>🔑 <b>The cap is checked on every bounce, the first included (owner ruling 34).</b> Upstream compared
     * {@code bounceCount >= rank} only once the arrow already carried a bounce count, so a player below the unlock
     * (rank 0) still got one ricochet, while {@code /mcstats} and the wiki said Trick Shot unlocks at Crossbows 50.
     * Here no ricochet happens before rank 1, as with Master Chef (ruling 17).
     *
     * <p>Only the first bounce looks at the angle: the arrow's travel must be at least {@link TrickShot#MIN_FIRST_ANGLE}
     * off the face's inward normal (a glancing hit). A NaN angle (an arrow with no travel) never passes it. Later
     * bounces are not checked, as upstream.
     *
     * @param bouncesSoFar     how often this arrow has already ricocheted
     * @param incidenceRadians {@link TrickShot#incidenceAngle} for this hit
     */
    public boolean canTrickShot(int bouncesSoFar, double incidenceRadians) {
        if (bouncesSoFar < 0 || bouncesSoFar >= getTrickShotMaxBounceCount()) {
            return false;
        }
        if (!Permissions.isSubSkillEnabled(getPlayer(), SubSkillType.CROSSBOWS_TRICK_SHOT)) {
            return false;
        }
        return bouncesSoFar > 0 || incidenceRadians >= TrickShot.MIN_FIRST_ANGLE;
    }

    /** Trick Shot's maximum ricochet bounces equals the player's rank in the sub-skill. */
    public int getTrickShotMaxBounceCount() {
        return RankUtils.getRank(mmoPlayer, SubSkillType.CROSSBOWS_TRICK_SHOT);
    }

    /**
     * Whether Powered Shot may boost this player's crossbow damage. Mirrors the
     * {@code SkillUtils.canUseSubskill(player, CROSSBOWS_POWERED_SHOT)} gate legacy
     * {@code CombatUtils#processCrossbowsCombat} checks before calling {@link #poweredShot(double)},
     * and the twin of {@link com.gmail.nossr50.skills.archery.ArcheryManager#canSkillShot()}.
     */
    public boolean canPoweredShot() {
        if (!RankUtils.hasUnlockedSubskill(mmoPlayer, SubSkillType.CROSSBOWS_POWERED_SHOT)) {
            return false;
        }

        return Permissions.isSubSkillEnabled(getPlayer(), SubSkillType.CROSSBOWS_POWERED_SHOT);
    }

    public double getPoweredShotBonusDamage(PlatformPlayer player, double oldDamage) {
        double damageBonusPercent = getDamageBonusPercent(player);
        double newDamage = oldDamage + (oldDamage * damageBonusPercent);
        return Math.min(newDamage,
                (oldDamage + McMMOMod.getAdvancedConfig().getPoweredShotDamageMax()));
    }

    public double getDamageBonusPercent(PlatformPlayer player) {
        return ((RankUtils.getRank(player, SubSkillType.CROSSBOWS_POWERED_SHOT))
                * (McMMOMod.getAdvancedConfig().getPoweredShotRankDamageMultiplier()) / 100.0D);
    }

    /**
     * Calculates the damage to deal after Powered Shot has been applied.
     *
     * @param oldDamage the raw damage value of this bolt before we modify it
     * @return the boosted damage if Powered Shot activates, otherwise {@code oldDamage} unchanged
     */
    public double poweredShot(double oldDamage) {
        if (ProbabilityUtil.isNonRNGSkillActivationSuccessful(SubSkillType.CROSSBOWS_POWERED_SHOT,
                mmoPlayer)) {
            return getPoweredShotBonusDamage(getPlayer(), oldDamage);
        } else {
            return oldDamage;
        }
    }
}
