package com.gmail.nossr50.skills.taming;

import com.gmail.nossr50.datatypes.experience.XPGainReason;
import com.gmail.nossr50.datatypes.experience.XPGainSource;
import com.gmail.nossr50.datatypes.interactions.NotificationType;
import com.gmail.nossr50.datatypes.mobs.MobOrigin;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.player.UniqueDataType;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.datatypes.skills.subskills.taming.PetCombatMode;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.PlatformLivingEntity;
import com.gmail.nossr50.skills.SkillManager;
import com.gmail.nossr50.util.Permissions;
import com.gmail.nossr50.util.player.NotificationManager;
import com.gmail.nossr50.util.random.ProbabilityUtil;
import com.gmail.nossr50.platform.ParticleEffectUtils;
import com.gmail.nossr50.util.skills.RankUtils;
import org.jetbrains.annotations.NotNull;

/**
 * Taming skill manager (Phase 10.3 port, legacy 572 lines). Taming is overwhelmingly an
 * entity/summon skill, so its portable numeric core is thin: the sub-skill rank+permission gates and
 * the pure damage-modifier math (Gore, Sharpened Claws, Thick Fur, Shock Proof) survive as pure
 * functions, plus the Beast Lore horse-jump-strength conversion extracted from the display path.
 * Every body that touches a live {@code Wolf}/{@code Horse}/{@code LivingEntity}, spawns a summon,
 * mutates entity health/velocity, or reads the transient-entity tracker is deferred until the entity
 * adapters and Phase 11 scheduler land — same convention as
 * {@link com.gmail.nossr50.skills.fishing.FishingManager} and
 * {@link com.gmail.nossr50.skills.herbalism.HerbalismManager}.
 *
 * <p>Unlike {@code FishingManager}, this constructor performs <b>no</b> eager config read, so it
 * needs no {@code McMMOPlayerTest} fixture change: the legacy {@code init()} only primed the summon
 * timestamp and the transient-entity tracker/static COTW caches, all of which live on the deferred
 * summon path.
 *
 * <p><b>Deferred until the entity/item adapters + Phase 11 scheduler land (PORT Phase 10/11):</b>
 * <ul>
 *   <li>{@code awardTamingXP} — needs the {@code LivingEntity} target, the internal
 *       {@code McMMOPlayerTameEntityEvent} on the new event bus, and
 *       {@code ExperienceConfig.getTamingXP(entityConfigString)};</li>
 *   <li>{@code attackTarget} — the "sic your wolves on it" nearby-entity sweep, still deferred (needs
 *       a nearby-entity scan plus wolf-target mutation). Pummel, Environmentally Aware and Beast Lore
 *       are now wired (see below);</li>
 *   <li>the whole Call of the Wild summon path ({@code summonOcelot}/{@code summonWolf}/
 *       {@code summonHorse}/{@code processCallOfTheWild}/{@code spawnCOTWEntity}/{@code isCOTWItem}/
 *       {@code cleanupAllSummons}) — needs the entity-spawn adapter, the transient-entity tracker,
 *       the {@code CallOfTheWildType}/{@code TamingSummon} datatypes, and {@code Permissions.callOfTheWild};</li>
 *   <li>{@code processThickFurFire} — the fire-extinguish half is MC-typed glue and lives on the
 *       listener, since it mutates the wolf rather than computing anything.</li>
 * </ul>
 *
 * <p>The damage-modifier bodies are now driven by {@code fabric.listeners.EntityDamageListener} on
 * the K1 seam: Gore/Sharpened Claws/Fast Food Service/Pummel on the wolf-<em>attacker</em> arm (legacy
 * {@code CombatUtils#processTamingCombat}), and Thick Fur/Shock Proof/Holy Hound on the
 * wolf-<em>defender</em> arm (legacy {@code EntityListener#onEntityDamage}'s {@code Tameable} switch).
 * Environmentally Aware's teleport arm rides that same defender seam, while its FALL arm and Beast
 * Lore cancel their hit outright and so ride the listener's {@code ALLOW_DAMAGE} veto instead.
 */
public class TamingManager extends SkillManager {

    /** Minimum gap between Call-of-the-Wild summons (legacy's hardcoded 150 ms autofire guard). */
    private static final long SUMMON_DEBOUNCE_MS = 150L;

    /** Timestamp of this player's last COTW summon, for {@link #summonDebounceElapsed()}. */
    private long lastSummonTimeStamp = 0L;

    public TamingManager(@NotNull McMMOPlayer mmoPlayer) {
        super(mmoPlayer, PrimarySkillType.TAMING);
    }

    /**
     * Award Taming XP for taming an animal (legacy {@code awardTamingXP(LivingEntity)}). The MC-typed
     * caller ({@code fabric.listeners.TamingListener}) resolves the tamed entity's config-entity
     * string (e.g. {@code "Wolf"}); this looks up the per-entity XP and awards it, keeping the manager
     * MC-free.
     *
     * <p>The legacy cancellable {@code McMMOPlayerTameEntityEvent} (which could veto/adjust the award)
     * is dropped — there are no singleplayer listeners for it (K5 EventUtils; no-op with a breadcrumb).
     *
     * @param entityConfigString the config-entity string of the tamed animal
     */
    public void awardTamingXP(@NotNull String entityConfigString) {
        final int xp = McMMOMod.getExperienceConfig().getTamingXP(entityConfigString);
        if (xp <= 0) {
            return; // entity has no configured Taming XP (e.g. tamed a type mcMMO doesn't reward).
        }
        applyXpGain(xp, XPGainReason.PVE, XPGainSource.SELF);
    }

    /**
     * Whether taming a creature of this spawn origin pays Taming XP. Legacy's {@code EntityListener#onEntityTame}
     * refused a creature flagged {@code EGG_MOB} or {@code MOB_SPAWNER_MOB}; the port's {@code MobOrigins} stamps the
     * same two as {@link MobOrigin#PLAYER_PLACED} (a spawn egg, and also {@code /summon} and a dispenser, the same
     * cheese) and {@link MobOrigin#SPAWNER} (owner ruling, TODO.md §87.C5a C5-M4). A bred foal and a creature a
     * structure placed (a witch hut's cat) still pay, as in legacy. {@link MobOrigin#UNKNOWN} refuses: a marker exists
     * only because something disqualified the creature ({@code MobOrigin}'s fail-closed contract).
     *
     * <p>A switch with no {@code default}, so an origin added later is a compile error here, not a silent payout.
     *
     * @param origin the tamed creature's spawn origin
     * @return whether the tame pays
     */
    public static boolean paysForOrigin(@NotNull MobOrigin origin) {
        return switch (origin) {
            case NATURAL, BRED, STRUCTURE -> true;
            case PLAYER_PLACED, SPAWNER, UNKNOWN -> false;
        };
    }

    public boolean canUseThickFur() {
        return RankUtils.hasUnlockedSubskill(mmoPlayer, SubSkillType.TAMING_THICK_FUR)
                && Permissions.isSubSkillEnabled(getPlayer(), SubSkillType.TAMING_THICK_FUR);
    }

    public boolean canUseEnvironmentallyAware() {
        return RankUtils.hasUnlockedSubskill(mmoPlayer, SubSkillType.TAMING_ENVIRONMENTALLY_AWARE)
                && Permissions.isSubSkillEnabled(getPlayer(),
                SubSkillType.TAMING_ENVIRONMENTALLY_AWARE);
    }

    public boolean canUseShockProof() {
        return RankUtils.hasUnlockedSubskill(mmoPlayer, SubSkillType.TAMING_SHOCK_PROOF)
                && Permissions.isSubSkillEnabled(getPlayer(), SubSkillType.TAMING_SHOCK_PROOF);
    }

    /**
     * Holy Hound unlocks on its <em>own</em> rank ladder ({@code skillranks.yml} {@code Taming.HolyHound}). Legacy read
     * Environmentally Aware's ladder here (Taming 100 instead of 350) while its {@code /mcstats} line, the rank-up
     * advancement and the config all said 350; owner ruling 24 (TODO.md §87.E6, E6-M2) made the gate agree with them.
     */
    public boolean canUseHolyHound() {
        return RankUtils.hasUnlockedSubskill(mmoPlayer, SubSkillType.TAMING_HOLY_HOUND)
                && Permissions.isSubSkillEnabled(getPlayer(), SubSkillType.TAMING_HOLY_HOUND);
    }

    public boolean canUseFastFoodService() {
        return RankUtils.hasUnlockedSubskill(mmoPlayer, SubSkillType.TAMING_FAST_FOOD_SERVICE)
                && Permissions.isSubSkillEnabled(getPlayer(),
                SubSkillType.TAMING_FAST_FOOD_SERVICE);
    }

    public boolean canUseSharpenedClaws() {
        return RankUtils.hasUnlockedSubskill(mmoPlayer, SubSkillType.TAMING_SHARPENED_CLAWS)
                && Permissions.isSubSkillEnabled(getPlayer(), SubSkillType.TAMING_SHARPENED_CLAWS);
    }

    public boolean canUseGore() {
        return RankUtils.hasUnlockedSubskill(mmoPlayer, SubSkillType.TAMING_GORE)
                && Permissions.isSubSkillEnabled(getPlayer(), SubSkillType.TAMING_GORE);
    }

    public boolean canUseBeastLore() {
        return RankUtils.hasUnlockedSubskill(mmoPlayer, SubSkillType.TAMING_BEAST_LORE)
                && Permissions.isSubSkillEnabled(getPlayer(), SubSkillType.TAMING_BEAST_LORE);
    }

    /**
     * Whether the player may use Call of the Wild. Legacy gated each {@code summonWolf/Ocelot/Horse} on
     * {@code hasUnlockedSubskill(CALL_OF_THE_WILD)} plus {@code Permissions.callOfTheWild(player, type)};
     * the per-type permission collapses to the singleplayer-always-true {@code isSubSkillEnabled}, so
     * one gate covers all three summons.
     */
    public boolean canCallOfTheWild() {
        return RankUtils.hasUnlockedSubskill(mmoPlayer, SubSkillType.TAMING_CALL_OF_THE_WILD)
                && Permissions.isSubSkillEnabled(getPlayer(), SubSkillType.TAMING_CALL_OF_THE_WILD);
    }

    /**
     * Legacy's anti-autofire guard from {@code processCallOfTheWild}: a summon is only allowed if at
     * least 150 ms have passed since the last one, so holding down the (left-click) summon key can't
     * empty a stack of bones in a single tick-burst. Consumes the window when it returns {@code true}.
     *
     * @return {@code true} if a summon may proceed now (and the debounce window has been reset)
     */
    public boolean summonDebounceElapsed() {
        final long now = System.currentTimeMillis();
        if (lastSummonTimeStamp + SUMMON_DEBOUNCE_MS > now) {
            return false;
        }
        lastSummonTimeStamp = now;
        return true;
    }

    /**
     * This player's pet combat stance — whether their pets fight only what they fight, or pick their
     * own targets. Player-wide, not per-pet; see {@link PetCombatMode}.
     *
     * <p>Reads through {@link PetCombatMode#fromStoredValue(long)}, so a profile that predates this
     * feature (or one whose value has been hand-edited to something unreadable) answers
     * {@link PetCombatMode#PASSIVE} — the behaviour the mod had before the feature existed.
     *
     * <p>No rank gate and no permission gate, deliberately: this is quality-of-life, config-gated
     * only. The caller checks {@code GeneralConfig#isPetCombatModeEnabled} — a config switch, not a
     * skill level.
     */
    public @NotNull PetCombatMode getPetCombatMode() {
        return PetCombatMode.fromStoredValue(
                mmoPlayer.getProfile().getUniqueData(UniqueDataType.PET_COMBAT_MODE));
    }

    /**
     * Flips this player's pet combat stance and returns the mode they are now in.
     *
     * <p>⚠️ Returns the <em>new</em> mode rather than {@code void}, because every caller needs it for
     * the message it then sends, and a caller that had to re-read would be one refactor away from
     * announcing the old stance. {@code setUniqueData} marks the profile dirty, so the flip survives
     * a restart without an explicit save here.
     *
     * <p>Toggling to {@link PetCombatMode#PASSIVE} deliberately does <b>not</b> clear any pet's
     * current target (ruling R-6). Passive gates the acquisition of a <em>new</em> target; a fight
     * already under way finishes. Freezing a pet mid-swing with a hostile on it reads as a bug, and
     * this method touching entities at all would drag Minecraft types into a manager that has none.
     */
    public @NotNull PetCombatMode togglePetCombatMode() {
        final PetCombatMode next = getPetCombatMode().toggled();
        mmoPlayer.getProfile().setUniqueData(UniqueDataType.PET_COMBAT_MODE, next.storedValue());
        return next;
    }

    /**
     * Gore's chance roll: {@code Skills.Taming.Gore.ChanceMax} scaled by the Taming level up to
     * {@code MaxBonusLevel} (RetroMode 100 % at 1000, so 15 % at the unlock of 150), the same curve {@code /mcstats}
     * shows. Upstream and legacy never rolled, so the modifier landed on <em>every</em> bite while {@code /mcstats}
     * showed a chance; owner ruling 25 (TODO.md §87.E6, E6-M3) made the roll real rather than the display honest. A
     * deliberate difference from upstream, listed on the wiki's Differences page.
     *
     * @return whether this bite is gored
     */
    public boolean rollGore() {
        return ProbabilityUtil.isSkillRNGSuccessful(SubSkillType.TAMING_GORE, mmoPlayer);
    }

    /**
     * The bonus (extra) damage Gore adds once {@link #rollGore()} has won. Legacy {@code gore(target, damage)}: the
     * {@code target} argument was unused, so this is the whole of it: apply the configured Gore modifier and return
     * only the <em>additional</em> damage over the base hit. No bleed: Gore never applied Rupture, whatever its old
     * description said.
     *
     * @param damage the initial (base) damage
     * @return the extra damage Gore contributes on top of {@code damage}
     */
    public double gore(double damage) {
        return (damage * McMMOMod.getAdvancedConfig().getGoreModifier()) - damage;
    }

    /**
     * Fast Food Service: a summoned wolf heals itself for the damage it just dealt. Ports legacy
     * {@code fastFoodService(Wolf, double)} — the RNG gate and the heal, kept MC-free by taking the
     * wolf through {@link PlatformLivingEntity} (the same shape Rupture's DoT uses).
     *
     * <p>Legacy's {@code health < maxHealth} guard is preserved rather than folded into the
     * {@code min}: it keeps a full-health wolf from being written to at all.
     *
     * @param wolf the wolf that landed the hit
     * @param damage the damage the wolf dealt, which it heals for
     */
    public void fastFoodService(@NotNull PlatformLivingEntity wolf, double damage) {
        if (!ProbabilityUtil.isSkillRNGSuccessful(SubSkillType.TAMING_FAST_FOOD_SERVICE,
                mmoPlayer)) {
            return;
        }

        final float health = wolf.getHealth();
        final float maxHealth = wolf.getMaxHealth();
        if (health < maxHealth) {
            wolf.setHealth((float) Math.min(health + damage, maxHealth));
        }
    }

    /**
     * Holy Hound: a wolf is healed by the magic/poison/wither damage that would have hurt it. Ports
     * legacy {@code Taming.processHolyHound(Wolf, double)}.
     *
     * <p>Note there is no RNG gate and no {@code health < maxHealth} guard — the {@code min} clamp is
     * the whole of it, exactly as legacy wrote it. The caller still applies the damage: legacy heals
     * and lets the hit land, so the wolf nets zero rather than being made immune.
     *
     * <p>Dropped: the {@code EntityEffect.WOLF_HEARTS} particle — no particle adapter yet, the same
     * deferral as Dodge, Greater Impact and Rupture's bleed particles.
     *
     * @param wolf the wolf taking the damage
     * @param damage the incoming damage, which is healed back
     */
    public void processHolyHound(@NotNull PlatformLivingEntity wolf, double damage) {
        wolf.setHealth((float) Math.min(wolf.getHealth() + damage, wolf.getMaxHealth()));
    }

    /**
     * @return the flat bonus damage granted by Sharpened Claws
     */
    public double sharpenedClaws() {
        return McMMOMod.getAdvancedConfig().getSharpenedClawsBonus();
    }

    /** Pummel knockback multiplier (legacy hardcoded {@code 1.5D}). */
    private static final double PUMMEL_KNOCKBACK = 1.5D;

    /**
     * Pummel: an owner's wolf may knock its target back on hit. Ports legacy
     * {@code TamingManager#pummel(target, wolf)} — a rank gate, then the static Pummel chance roll,
     * then flinging the target along the wolf's look direction. Pummel does not alter the hit's
     * damage, so it runs as a side effect from the wolf-attacker arm rather than feeding the damage
     * total (mirroring legacy, where {@code pummel} sits inside {@code processTamingCombat} but never
     * touches {@code boostedDamage}).
     *
     * <p>Dropped: the {@code target instanceof Player} knocked-back notification (dead in
     * singleplayer — the only player is the wolf's owner).
     *
     * @param target the entity the wolf hit, flung back on a successful roll
     * @param wolf   the owner's wolf, whose look direction sets the knockback vector
     */
    public void processPummel(@NotNull PlatformLivingEntity target, @NotNull PlatformLivingEntity wolf) {
        if (!RankUtils.hasUnlockedSubskill(mmoPlayer, SubSkillType.TAMING_PUMMEL)) {
            return;
        }
        if (!ProbabilityUtil.isStaticSkillRNGSuccessful(PrimarySkillType.TAMING, mmoPlayer,
                McMMOMod.getAdvancedConfig().getPummelChance())) {
            return;
        }
        target.setVelocityAlongLookDirection(wolf, PUMMEL_KNOCKBACK);
        ParticleEffectUtils.playGreaterImpactEffect(target);
    }

    /**
     * Pure damage-reduction math extracted from legacy {@code Taming.processThickFur(Wolf, double)}:
     * a summoned wolf absorbs incoming damage divided by the Thick Fur modifier. The {@code WOLF_SHAKE}
     * effect the static also played is deferred with the Wolf-mutating call site (PORT Phase 10/11).
     *
     * @param damage the incoming damage
     * @return the reduced damage
     */
    public double processThickFur(double damage) {
        return damage / McMMOMod.getAdvancedConfig().getThickFurModifier();
    }

    /**
     * Pure damage-reduction math extracted from legacy {@code Taming.processShockProof(Wolf, double)}:
     * incoming (lightning/explosion) damage divided by the Shock Proof modifier. The {@code WOLF_SHAKE}
     * effect is deferred with the Wolf-mutating call site (PORT Phase 10/11).
     *
     * @param damage the incoming damage
     * @return the reduced damage
     */
    public double processShockProof(double damage) {
        return damage / McMMOMod.getAdvancedConfig().getShockProofModifier();
    }

    /**
     * Environmentally Aware (teleport arm): when a wolf takes environmental damage (cactus/berry
     * bush/dripstone contact, standing fire, lava, magma block) its owner yanks it back to safety.
     * Ports legacy {@code TamingManager#processEnvironmentallyAware(Wolf, double)} — teleport the wolf
     * to the owner and notify, unless the hit would kill it outright ({@code damage > wolf.getHealth()}),
     * in which case it is left to die.
     *
     * <p>The environmental damage itself still lands: legacy's CONTACT/FIRE/HOT_FLOOR/LAVA arm neither
     * reduces nor cancels the hit, it only teleports the wolf clear of continued contact. Only the
     * separate FALL arm cancels the damage, and that rides {@code EntityDamageListener}'s cancel-only
     * {@code ALLOW_DAMAGE} veto (as Arrow Deflect does) rather than this body.
     *
     * @param wolf   the wolf that took environmental damage
     * @param damage the incoming damage — the rescue is skipped when it would be lethal
     */
    public void processEnvironmentallyAware(@NotNull PlatformLivingEntity wolf, double damage) {
        if (damage > wolf.getHealth()) {
            return; // the hit is lethal — nothing to rescue.
        }
        wolf.teleportTo(getPlayer());
        NotificationManager.sendPlayerInformation(mmoPlayer, NotificationType.SUBSKILL_MESSAGE,
                "Taming.Listener.Wolf");
    }

    /**
     * The Beast Lore horse-stats conversion buried in legacy {@code beastLore}: it read a horse's raw
     * jump-strength attribute and converted it to the in-game jump height shown to the player. Pure
     * function of the raw attribute value (same "buried pure decision" extraction as Fishing's
     * {@code resolveMasterAnglerWaitTimes}); the eventual Beast Lore message body becomes a thin
     * wrapper that reads the live attribute and formats the result. Formula taken verbatim from
     * <a href="https://minecraft.wiki/w/Horse#Jump_strength">the wiki</a>.
     *
     * @param rawJumpStrength the horse's raw jump-strength attribute value
     * @return the converted jump strength (blocks) to display
     */
    public static double beastLoreHorseJumpStrength(double rawJumpStrength) {
        return -0.1817584952 * Math.pow(rawJumpStrength, 3)
                + 3.689713992 * Math.pow(rawJumpStrength, 2)
                + 2.128599134 * rawJumpStrength
                - 0.343930367;
    }
}
