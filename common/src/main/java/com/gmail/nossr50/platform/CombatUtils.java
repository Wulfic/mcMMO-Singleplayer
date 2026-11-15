package com.gmail.nossr50.platform;

import com.gmail.nossr50.datatypes.experience.XPGainReason;
import com.gmail.nossr50.datatypes.experience.XPGainSource;
import com.gmail.nossr50.datatypes.mobs.MobOrigin;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.MetadataStore;
import com.gmail.nossr50.platform.PlatformLivingEntity;
import com.gmail.nossr50.skills.CombatXp;
import com.gmail.nossr50.skills.maces.MacesManager;
import com.gmail.nossr50.platform.MobOrigins;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.NotNull;

/**
 * The MC-typed combat helpers, ported from legacy {@code util/skills/CombatUtils}. Only the pieces
 * the ported combat bodies need are here: {@link #safeDealDamage} (mcMMO dealing damage of its own),
 * {@link #applyAbilityAoE} (the Serrated Strikes / Skull Splitter area-of-effect),
 * {@link #canCombatSkillsTrigger} (the operator's PVE/PVP switches) and {@link #processCombatXP}
 * (per-hit combat XP).
 *
 * <p>Legacy's damage-routing half of this class ({@code processCombatAttack} and its
 * {@code processSwordCombat}/{@code processAxeCombat}/… branches) is <em>not</em> ported here: that
 * dispatch is this port's {@code fabric.listeners.EntityDamageListener} sitting on the K1
 * {@code modifyAppliedDamage} mixin seam. This class holds only what those bodies call into.
 */
public final class CombatUtils {

    /**
     * Transient marker on an enderman that has been aggro'd by an endermite — the signature of an
     * endermite-lure grinder ({@code ExploitFix.EndermanEndermiteFarms}, legacy's
     * {@code METADATA_KEY_EXPLOITED_ENDERMEN}). Stamped by
     * {@code fabric.mixin.EndermanEndermiteLureMixin}, read by {@link #processCombatXP}.
     *
     * <p>The name matches legacy's key so the two are recognisably the same flag, even though
     * upstream never reads its own.
     */
    public static final String ENDERMITE_LURED_KEY = "mcmmo_exploited_endermen";

    /**
     * The enderman's registry id. {@code EndermanEndermiteLureMixin} matches on it rather than on
     * the class, because the class name is not the same on every Minecraft version (it was renamed
     * from {@code EnderMan} to {@code Enderman} in 26.3).
     */
    public static final Identifier ENDERMAN_ID = Identifier.withDefaultNamespace("enderman");

    /**
     * Whether {@code entity} is an enderman, by registry id. Entity to id, never id to entity: the
     * entity-type registry is defaulted, and a lookup that misses returns the pig.
     */
    public static boolean isEnderman(Entity entity) {
        return ENDERMAN_ID.equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
    }

    /**
     * Set for the duration of an mcMMO-dealt {@link #safeDealDamage} call, so the K1 damage hook can
     * tell mcMMO's own damage apart from a player's swing and decline to process it again — see
     * {@link #isProcessingMcMMODamage()}.
     *
     * <p>Legacy needed <em>two</em> mechanisms for this: this same {@code ThreadLocal} (guarding
     * {@code safeDealDamage} against re-entering itself) plus a {@code METADATA_KEY_CUSTOM_DAMAGE}
     * marker on the target, because its damage hook was a Bukkit event handler that could only read
     * state off the entity. Our hook is a direct call made from inside {@code damage()}, on the same
     * thread and within this exact window, so the {@code ThreadLocal} covers both roles and the
     * metadata marker is dropped as redundant.
     */
    private static final ThreadLocal<Boolean> IN_MCMMO_DAMAGE = ThreadLocal.withInitial(() -> false);

    /** Bukkit {@code getNearbyEntities(2.5, 2.5, 2.5)}: the AoE reach, in blocks, on each axis. */
    private static final double ABILITY_AOE_RANGE = 2.5D;

    private CombatUtils() {
    }

    /**
     * Whether the current thread is inside an mcMMO-dealt {@link #safeDealDamage} call. The K1 damage
     * hook checks this first and passes the damage straight through: mcMMO must not re-apply its
     * on-hit bonuses (or, worse, re-trigger the very AoE that is dealing this damage) to damage it
     * dealt itself.
     */
    public static boolean isProcessingMcMMODamage() {
        return IN_MCMMO_DAMAGE.get();
    }

    /**
     * Hurt {@code player} with damage nobody dealt, without mcMMO processing it: legacy's no-attacker
     * {@code safeDealDamage(target, amount)}, Bukkit's generic damage marked as mcMMO's own. Its one
     * caller is Tree Feller's splinter (TODO.md §87.D ruling 13). Generic, not a player attack: the
     * damage is the axe's, and attributing it to the player would run mcMMO's own combat path on it.
     * Inside {@link #IN_MCMMO_DAMAGE}, so the damage hook passes it straight through (no Unarmored XP,
     * no Dodge), as legacy's custom-damage marker did.
     *
     * @param player the player to hurt
     * @param amount the damage; nothing happens at 0 or below
     */
    public static void dealSelfDamage(@NotNull ServerPlayer player, float amount) {
        if (amount <= 0F || IN_MCMMO_DAMAGE.get() || !player.isAlive()) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            McMMOMod.LOGGER.warn("mcMMO: {} damage for {} was not dealt: the player is not in a server level",
                    amount, player.getScoreboardName());
            return;
        }
        try {
            IN_MCMMO_DAMAGE.set(true);
            player.hurtServer(level, level.damageSources().generic(), amount);
        } finally {
            IN_MCMMO_DAMAGE.set(false);
        }
    }

    /**
     * Deal damage to {@code target} on {@code attacker}'s behalf, without mcMMO re-processing it as a
     * player swing. Ports legacy {@code CombatUtils#safeDealDamage}.
     *
     * <p>Legacy's no-attacker overload is {@link #dealSelfDamage}: its only caller hurts the player
     * themself. Every other mcMMO body that deals damage — this AoE, and Counter Attack when it
     * lands — attributes it to the player.
     *
     * @param target the entity to damage
     * @param amount the damage to deal
     * @param attacker the player the damage is attributed to
     */
    public static void safeDealDamage(@NotNull LivingEntity target, double amount,
            @NotNull ServerPlayer attacker) {
        if (IN_MCMMO_DAMAGE.get() || !target.isAlive()) {
            return;
        }
        if (!(target.level() instanceof ServerLevel serverWorld)) {
            return; // damage is server-side only.
        }

        try {
            IN_MCMMO_DAMAGE.set(true);
            final DamageSource source = serverWorld.damageSources().playerAttack(attacker);
            target.hurtServer(serverWorld, source, (float) amount);
        } finally {
            IN_MCMMO_DAMAGE.set(false);
        }
    }

    /**
     * Whether a player has tamed {@code entity}: it has an owner (a wolf, cat, parrot, any horse or llama). Legacy
     * flagged this when the taming happened; an owner reference is the same fact, kept by the game.
     *
     * <p>Legacy tests tamed-ness with {@code Tameable#isTamed()}; the modern interface exposes it as a non-null
     * {@code getOwnerReference()}. {@code getOwner()} is deliberately not used here — it resolves the reference and
     * yields null for an owner who is not currently loaded, which would misreport a tamed animal as wild.
     */
    public static boolean isTamed(@NotNull Entity entity) {
        return entity instanceof OwnableEntity tameable && tameable.getOwnerReference() != null;
    }

    /**
     * Whether a combat skill is allowed to act on {@code target} at all, per the operator's
     * {@code Enabled_For_PVP} / {@code Enabled_For_PVE} switches. Restores legacy
     * {@code SkillTools#canCombatSkillsTrigger}, which was dropped at Phase 10 for want of an entity
     * adapter (see the breadcrumb in {@code SkillTools}); it lives here rather than back on the
     * MC-free {@code SkillTools} because deciding "player or tamed" needs the MC types.
     *
     * <p>{@code target} is the entity the skill <em>acts upon</em> — the victim of the player's swing
     * on the attacker side, and the counter-attacked assailant on the defender side. Passing the
     * wrong one silently swaps which config switch applies; see the §F note on
     * {@code EntityDamageListener#maybeProcessCounterAttack}. "Tamed" is {@link #isTamed}.
     */
    public static boolean canCombatSkillsTrigger(@NotNull PrimarySkillType primarySkillType,
            @NotNull Entity target) {
        final boolean isPlayerOrTamed = target instanceof Player || isTamed(target);

        return isPlayerOrTamed
                ? McMMOMod.getSkillTools().getPVPEnabled(primarySkillType)
                : McMMOMod.getSkillTools().getPVEEnabled(primarySkillType);
    }

    /**
     * Apply a super ability's area-of-effect: damage up to {@code tier} nearby entities around the
     * one that was just hit. Ports legacy {@code CombatUtils#applyAbilityAoE}, backing both Swords'
     * Serrated Strikes and Axes' Skull Splitter.
     *
     * <p>The number of extra entities struck is the tier of the weapon in hand (see
     * {@link #weaponTier}), so a netherite sword cleaves five and a wooden one just the single
     * neighbour. Each struck entity takes {@code damage} (floored at 1); for Swords they also get a
     * chance at Rupture, exactly as the primary target does.
     *
     * <p>Dropped from the legacy body, all dead in singleplayer:
     * <ul>
     *   <li>the {@code Swords.Combat.SS.Struck} / {@code Axes.Combat.SS.Struck} notifications — both
     *       only fire {@code if (entity instanceof Player)}, and the only player present is the
     *       attacker, whom {@link #shouldBeAffected} excludes;</li>
     *   <li>the {@code isNPCInteractionPrevented} / {@code Misc.isNPCEntityExcludingVillagers} skip —
     *       NPC support came from third-party plugins (removed in Phase 9); {@code Misc}'s NPC
     *       helpers were not ported.</li>
     * </ul>
     *
     * <p>AoE damage pays no combat XP, matching legacy: it deals its damage through
     * {@link #safeDealDamage}, and the K1 seam passes anything dealt inside that window straight
     * through untouched (see {@link #isProcessingMcMMODamage()}) — which is exactly the role legacy's
     * {@code METADATA_KEY_CUSTOM_DAMAGE} marker played for its own per-hit XP handler.
     *
     * @param attacker the attacking player
     * @param mmoPlayer the attacking player's mcMMO profile
     * @param target the entity that was hit (the AoE spreads from it, and it is never re-struck)
     * @param damage the per-entity AoE damage, already divided by the ability's modifier
     * @param type the skill whose ability is firing
     */
    public static void applyAbilityAoE(@NotNull ServerPlayer attacker,
            @NotNull McMMOPlayer mmoPlayer, @NotNull LivingEntity target, double damage,
            @NotNull PrimarySkillType type) {
        // The higher the weapon tier, the more targets you hit.
        int numberOfTargets = weaponTier(attacker.getMainHandItem());
        final double damageAmount = Math.max(damage, 1);

        // Bukkit's Entity#getNearbyEntities(x, y, z) inflates the entity's own bounding box by that
        // much on each axis and returns everything else inside it — getOtherEntities is the same
        // query, and likewise excludes the entity it is centred on (so the primary target, which the
        // triggering hit already damaged, is never struck twice).
        for (Entity entity : target.level().getEntities(target,
                target.getBoundingBox().inflate(ABILITY_AOE_RANGE), e -> true)) {
            if (numberOfTargets <= 0) {
                break;
            }
            if (!(entity instanceof LivingEntity livingEntity)
                    || !shouldBeAffected(attacker, entity)) {
                continue;
            }

            if (type == PrimarySkillType.SWORDS) {
                mmoPlayer.getSwordsManager().processRupture(new PlatformLivingEntity(livingEntity),
                        mmoPlayer.getAttackStrength());
            }

            safeDealDamage(livingEntity, damageAmount, attacker);
            numberOfTargets--;
        }
    }

    /**
     * Maces' <b>Shockwave</b> (88.E E.1, an owner-approved design: upstream never designed this
     * ability). While it is on, a mace hit also strikes every hostile mob within the radius of the
     * struck target's box for a share of the hit's damage, and knocks it away from the target.
     *
     * <p>Differs from {@link #applyAbilityAoE} on purpose, as approved: there is no tier cap, only
     * {@link Enemy} mobs are struck (never a passive animal or a villager), and each one struck
     * <b>pays Maces' per-hit XP</b>. The XP is paid first because {@code processCombatXP} reads the
     * victim's pre-hit health; the damage then goes through {@link #safeDealDamage}, which mcMMO's own
     * seam passes through untouched, so no bonus is applied twice and no second XP is paid.
     *
     * @param attacker  the attacking player
     * @param mmoPlayer the attacking player's mcMMO profile
     * @param target    the entity that was hit (the shockwave spreads from it and never re-strikes it)
     * @param source    the hit's damage source (the knockback carries it on Minecraft versions that ask)
     * @param hitDamage the damage the struck target takes, after mcMMO's own bonuses
     * @param smash     whether the hit was a falling smash attack (vanilla's {@code MACE_SMASH})
     * @return how many mobs the shockwave struck
     */
    public static int applyShockwave(@NotNull ServerPlayer attacker, @NotNull McMMOPlayer mmoPlayer,
            @NotNull LivingEntity target, @NotNull DamageSource source, double hitDamage,
            boolean smash) {
        final double radius = MacesManager.getShockwaveRadius(smash);
        final double damage = MacesManager.getShockwaveDamage(hitDamage);
        final double knockback = McMMOMod.getAdvancedConfig().getShockwaveKnockbackStrength();
        int struck = 0;
        for (Entity entity : target.level().getEntities(target,
                target.getBoundingBox().inflate(radius), e -> true)) {
            if (!(entity instanceof LivingEntity living) || !isHostileAbilityTarget(attacker, living)) {
                continue;
            }
            processCombatXP(mmoPlayer, living, PrimarySkillType.MACES, damage);
            safeDealDamage(living, damage, attacker);
            if (knockback > 0 && living.isAlive()) {
                // Away from the struck target: knockback's x/z point FROM the source of the push.
                living.knockback(knockback,
                        //? if >=26.2 {
                        target.getX() - living.getX(), target.getZ() - living.getZ(),
                        source, (float) damage);
                        //?} else {
                        /*target.getX() - living.getX(), target.getZ() - living.getZ());
                        *///?}
            }
            struck++;
        }
        return struck;
    }

    /**
     * Whether an area super ability strikes {@code living}: a live hostile mob ({@link Enemy}) that
     * the shared AoE rule spares neither (never a player, never the attacker's own pet). Shockwave's
     * rule (88.E E.1), and Explosive Shot's blast's (E.2, owner session 110: hostiles only).
     */
    public static boolean isHostileAbilityTarget(@NotNull ServerPlayer attacker, @NotNull LivingEntity living) {
        return living instanceof Enemy && living.isAlive() && shouldBeAffected(attacker, living);
    }

    /**
     * Whether an entity caught in an AoE should actually be struck. Ports legacy
     * {@code CombatUtils#shouldBeAffected}, which collapses sharply in singleplayer.
     *
     * <p>Legacy's player arm resolved a pile of PvP questions — world PvP flag, god mode, party
     * membership/allies, vanish, spectator — before deciding, but its very first check is
     * {@code defender == player → false}. The attacker is the only player in singleplayer (and
     * {@code getOtherEntities} hands them to us, since the box is centred on the target, not on
     * them), so that check answers the whole arm and the rest is unreachable. Hence: no player is
     * ever affected.
     *
     * <p>Legacy's pet arm ({@code isFriendlyPet} → {@code friendlyFire(player) &&
     * friendlyFire(owner)}) collapses the same way. {@code isFriendlyPet} is true when the pet is
     * tamed and its owner is the attacker <em>or</em> a party member/ally — parties were cut in
     * §1.5, so only "tamed by the attacker" survives. The {@code mcmmo.party.friendlyfire} node then
     * decides, and per the Phase 6 rule opt-in perk nodes are never granted in singleplayer (which
     * also matches legacy's default: friendly fire off). So it resolves to {@code false} and the
     * player's own pets are spared — the correct outcome, and why {@code Permissions.friendlyFire}
     * is not ported rather than being an oversight.
     */
    private static boolean shouldBeAffected(@NotNull ServerPlayer attacker,
            @NotNull Entity entity) {
        if (entity instanceof Player) {
            return false;
        }

        // Tameable covers wolves/cats/parrots and the horse family alike, as Bukkit's Tameable did.
        // getOwner() is null unless the animal is tamed, so this is the whole isFriendlyPet check.
        if (entity instanceof OwnableEntity pet && pet.getOwner() == attacker) {
            return false;
        }

        return true;
    }

    /**
     * Award a player the combat XP for a single hit. Ports legacy
     * {@code CombatUtils#processCombatXP} plus the {@code AwardCombatXpTask} it scheduled; the
     * arithmetic lives MC-free in {@link CombatXp}, and this owns the MC-typed reads — the victim's
     * registry id, its category, and the health it has left.
     *
     * <p>Called from each attacker arm of {@code fabric.listeners.EntityDamageListener} exactly where
     * legacy called it: at the end of the corresponding {@code processXCombat}, once the boosted damage
     * is settled, with that boosted damage. This runs inside {@code modifyAppliedDamage}, before
     * vanilla writes the new health, so {@link LivingEntity#getHealth()} is the pre-hit health legacy's
     * task captured at construction — no next-tick health diff needed.
     *
     * <p>Two deliberate deviations, both benign and flagged for the tuning pass (CONVERSION_TODO §F):
     * <ul>
     *   <li><b>Absorption.</b> Vanilla subtracts absorption <em>after</em> this seam returns, so a hit
     *       fully soaked by a mob's absorption hearts pays XP here where legacy's health diff would
     *       have measured nothing. Vanilla mobs do not have absorption.</li>
     *   <li><b>Mob-origin multipliers — now live (GitHub #9).</b> Legacy scales the base by where the
     *       mob came from (spawner / nether portal / egg / bred) and zeroes it for a Call-of-the-Wild
     *       summon. This note used to say they "do nothing yet" because {@code MobMetaFlagType} was
     *       unported — a reason that expired when {@link com.gmail.nossr50.datatypes.mobs.MobOrigin}
     *       landed and {@code EntityTypeSpawnOriginMixin} began stamping every mob. Only the config
     *       lookup was ever missing; it is
     *       {@link com.gmail.nossr50.config.experience.ExperienceConfig#getMobOriginXpMultiplier}.</li>
     * </ul>
     *
     * <p>Dropped: legacy's PvP arm (there is no second player to hit) and its
     * {@code runAtEntity}/{@code runAtEntity} scheduler hops, which existed to defer the health diff
     * and to satisfy Folia's region threading.
     *
     * @param mmoPlayer  the attacking player's mcMMO profile
     * @param target     the entity being hit
     * @param skill      the skill the hit trains
     * @param damage     the damage this hit is about to land, after mcMMO's own bonuses
     * @param multiplier the skill's per-hit XP multiplier (legacy's {@code processCombatXP} 4th arg)
     */
    public static void processCombatXP(@NotNull McMMOPlayer mmoPlayer, @NotNull LivingEntity target,
            @NotNull PrimarySkillType skill, double damage, double multiplier) {
        // A player must not farm XP off their own Call-of-the-Wild summons (hitting a summoned wolf /
        // cat / horse). Legacy zeroed a COTW summon's XP via the COTW_SUMMONED_MOB mob-flag; the
        // transient tracker already knows every live summon, so it answers the same question directly.
        if (McMMOMod.getTransientEntityTracker().isTransient(target.getUUID())) {
            return;
        }

        // Legacy's `type == IRON_GOLEM && !ironGolem.isPlayerCreated()` gate: a village-spawned golem
        // pays its configured 2.0 multiplier, a player-built one pays nothing. Without it a golem farm
        // is an XP exploit — which is the whole reason upstream singles the check out.
        if (target instanceof IronGolem golem && golem.isPlayerCreated()) {
            return;
        }

        // An enderman that has been lured by an endermite is farm output, not a fight
        // (ExploitFix.EndermanEndermiteFarms). The flag is stamped by EndermanEndermiteLureMixin.
        //
        // ⚠️ Legacy stamps this flag and NEVER READS IT -- `EXPLOITED_ENDERMEN` appears in exactly one
        // place upstream, the write in EntityListener#onEntityTargetEntity, and no arm of upstream's
        // own mob-flag XP chain mentions it. So upstream's endermite gate has never done anything at
        // all, in any version. It is implemented here rather than faithfully left dead because the
        // key ships in our experience.yml claiming to prevent exactly this, and an endermite lure is
        // the standard way to build an enderman grinder.
        //
        // Re-checked against the config here as well as at the write, so switching the gate off frees
        // endermen that were already flagged instead of blacklisting them for the rest of the session.
        final ExperienceConfig experienceConfig = McMMOMod.getExperienceConfig();
        if (experienceConfig != null && experienceConfig.isEndermanEndermiteFarmingPrevented()
                && MetadataStore.has(target, ENDERMITE_LURED_KEY)) {
            return;
        }

        // Scale by where the mob came from (Experience_Formula.Mobspawners / Eggs / Nether_Portal /
        // Breeding). All but breeding ship at 0, so a spawner grinder pays no combat XP at all --
        // which is what experience.yml has claimed since the port began while nothing read the keys.
        // Applied to the multiplier rather than the result so a 0 short-circuits on the xp <= 0 check
        // below, and so the scaling happens before xpForHit truncates.
        double originScaled = multiplier;
        if (experienceConfig != null) {
            // Legacy's else-if chain: a spawn-origin marker decides first, and only a mob with none is scaled as
            // tamed (Experience_Formula.Player_Tamed, 0 by default), so a pup two tamed wolves made is paid as bred.
            // A melee swing at your OWN pet never gets here (EntityDamageListener#isOwnPet); this is every other hit
            // on a tamed creature: an arrow, a trident, a wolf, a LAN friend's pet (owner ruling, TODO.md §87.C3).
            final MobOrigin origin = MobOrigins.of(target);
            originScaled *= origin == MobOrigin.NATURAL && isTamed(target)
                    ? experienceConfig.getTamedMobXpMultiplier()
                    : experienceConfig.getMobOriginXpMultiplier(origin);
        }

        final int xp = CombatXp.xpForHit(
                BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString(), categoryOf(target),
                damage, target.getHealth(), originScaled);
        if (xp <= 0) {
            return;
        }
        mmoPlayer.beginXpGain(skill, xp, XPGainReason.PVE, XPGainSource.SELF);
    }

    /** {@link #processCombatXP} with legacy's default multiplier of {@code 1.0}. */
    public static void processCombatXP(@NotNull McMMOPlayer mmoPlayer, @NotNull LivingEntity target,
            @NotNull PrimarySkillType skill, double damage) {
        processCombatXP(mmoPlayer, target, skill, damage, 1.0);
    }

    /**
     * The victim's coarse category, mirroring legacy's {@code instanceof Animals} /
     * {@code instanceof Monster} / else branch in {@code processCombatXP}.
     */
    private static CombatXp.MobCategory categoryOf(@NotNull LivingEntity entity) {
        if (entity instanceof Monster) {
            return CombatXp.MobCategory.MONSTER;
        }
        if (entity instanceof Animal) {
            return CombatXp.MobCategory.ANIMAL;
        }
        return CombatXp.MobCategory.OTHER;
    }

    /**
     * The upgrade tier of the item in hand, which is how many entities an ability AoE may strike.
     * Ports legacy {@code CombatUtils#getTier}, plus copper (owner ruling 14, TODO.md §87.D2): the
     * ladder lives MC-free in {@link com.gmail.nossr50.util.MaterialMapStore#getWeaponTier}, where a
     * test walks every sword and axe the store knows.
     */
    private static int weaponTier(@NotNull ItemStack inHand) {
        return McMMOMod.getMaterialMapStore().getWeaponTier(
                BuiltInRegistries.ITEM.getKey(inHand.getItem()).getPath());
    }
}
