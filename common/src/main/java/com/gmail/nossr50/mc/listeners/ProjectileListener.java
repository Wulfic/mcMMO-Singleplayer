package com.gmail.nossr50.mc.listeners;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.ExplosiveShot;
import com.gmail.nossr50.platform.Tempest;
import com.gmail.nossr50.platform.MetadataStore;
import com.gmail.nossr50.platform.PlatformItem;
import com.gmail.nossr50.skills.archery.Archery;
import com.gmail.nossr50.skills.archery.ArcheryManager;
import com.gmail.nossr50.util.player.UserManager;
import com.gmail.nossr50.loader.LoaderEvents;
import java.util.UUID;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;

/**
 * Both ends of Archery's <b>Arrow Retrieval</b>: the launch mark and the death drop. Replaces legacy
 * {@code EntityListener#onProjectileLaunch} (driven here by {@code fabric.mixin.ProjectileSpawnMixin},
 * since vanilla fires no launch event) and the {@code Archery.arrowRetrievalCheck(entity)} line of
 * legacy {@code EntityListener#onEntityDeath}.
 *
 * <p>The middle of the lifecycle — crediting a struck entity when a marked arrow hits it — belongs to
 * the damage pipeline and so lives on {@link EntityDamageListener}'s Archery arm, exactly where legacy
 * put it ({@code CombatUtils#processArcheryCombat}).
 *
 * <p><b>Deliberately not ported from the legacy launch handler</b>, because each would create state
 * that nothing reads — the "config that lies" failure mode this port keeps hitting:
 * <ul>
 *   <li>{@code METADATA_KEY_ARROW_DISTANCE} / {@code METADATA_KEY_BOW_FORCE} — both feed
 *       <em>per-hit</em> Archery XP multipliers. Both are now ported onto the per-hit XP model (see
 *       {@link com.gmail.nossr50.platform.CombatUtils#processCombatXP}): the distance stamp is set
 *       above, and the draw-force stamp rides {@code BowShootMixin} (vanilla fires no shoot event).</li>
 *   <li>{@code METADATA_KEY_MULTI_SHOT_ARROW} — write-only <em>upstream too</em>: legacy sets it here
 *       and nothing anywhere reads it (see the §F note in CONVERSION_TODO).</li>
 * </ul>
 */
public final class ProjectileListener {

    /**
     * How long a launch mark survives if the arrow never strikes a living entity. Legacy's
     * {@code CombatUtils#delayArrowMetaCleanup} used {@code 20 * 120} ticks; kept verbatim (note it is
     * two minutes, not the one minute its comment claims). Without it every arrow ever fired would
     * leave an entry on the {@link MetadataStore} side-table until server stop.
     */
    private static final long MARK_CLEANUP_DELAY_TICKS = 20 * 120;

    private ProjectileListener() {
    }

    /** Register the death half of Arrow Retrieval. Called once from {@code McMMOMod#init}. */
    public static void register(LoaderEvents events) {
        events.onAfterDeath(ProjectileListener::onDeath);
    }

    /**
     * Launch half: roll Arrow Retrieval and mark the arrow if it wins. Driven from
     * {@code ProjectileSpawnMixin} for <em>every</em> projectile vanilla spawns, so this does the
     * narrowing legacy's handler did — a player-owned arrow, and nothing else.
     *
     * <p>{@code instanceof ArrowEntity} is legacy's {@code instanceof Arrow}, not a widening to
     * {@code PersistentProjectileEntity}: {@code SpectralArrowEntity} and {@code TridentEntity} are
     * <em>siblings</em> under it, mirroring Bukkit where {@code SpectralArrow}/{@code Trident}
     * implement {@code AbstractArrow} rather than {@code Arrow}. Neither was ever retrievable upstream.
     */
    public static void onProjectileSpawn(Projectile projectile, ServerLevel world) {
        // Explosive Shot (88.E E.2): any arrow a player's bow fires, spectral and tipped ones too, which is wider than
        // the plain-Arrow gate below. `currentBowShotForce` is set only while a player's bow is releasing.
        if (projectile instanceof AbstractArrow bowArrow && Archery.currentBowShotForce() != null
                && bowArrow.getOwner() instanceof ServerPlayer bowman) {
            ExplosiveShot.onBowShot(bowArrow, bowman);
        }
        // Tempest (88.E E.4): a player's thrown trident. A ThrownTrident's owner is the player only for a player's own
        // throw (TridentItem#releaseUsing); a drowned's has the drowned, and a dispenser cannot throw one.
        if (projectile instanceof ThrownTrident trident && trident.getOwner() instanceof ServerPlayer thrower) {
            Tempest.onThrow(trident, thrower);
            return;
        }
        if (!(projectile instanceof Arrow arrow)) {
            return;
        }
        if (!(arrow.getOwner() instanceof ServerPlayer shooter)) {
            return; // wild/dispenser arrow — legacy's `getShooter() instanceof Player` check.
        }
        final UUID arrowId = arrow.getUUID();

        // ORDER IS LOAD-BEARING, and it is legacy's: the fired-from stamp and the cleanup schedule
        // come before *every* later gate — the Piercing check, the retrieval roll, even the profile
        // lookup. Distance XP is owed on a shot regardless of whether its arrow is retrievable, so
        // sinking either of these below those early returns would silently drop it (and leak the
        // mark) for exactly the shots that fail them.
        Archery.markFiredFrom(arrowId, new Archery.FiredFrom(
                world.dimension().identifier().toString(), arrow.getX(), arrow.getY(),
                arrow.getZ()));
        // Bow draw force, captured one frame up by `BowShootMixin` (vanilla has no shoot event). Null
        // for anything that did not come from a bow — a crossbow bolt, a dispenser arrow — which is
        // exactly the arrow legacy's launch handler defaulted to a force of 1.0. Stamped here, above
        // the retrieval gates, because force XP is owed on the shot regardless of whether it is
        // retrievable, just as the fired-from mark is.
        final Double drawForce = Archery.currentBowShotForce();
        if (drawForce != null) {
            Archery.markBowForce(arrowId, drawForce);
        }
        scheduleMarkCleanup(arrowId);

        final McMMOPlayer mmoPlayer = UserManager.getPlayer(shooter.getUUID());
        if (mmoPlayer == null) {
            return; // data not loaded (e.g. mid-join).
        }
        final ArcheryManager archery = mmoPlayer.getArcheryManager();
        if (archery == null) {
            return;
        }
        if (isInfinityShot(arrow) || hasPiercingInHands(shooter)) {
            return;
        }
        if (!archery.rollArrowRetrieval()) {
            return;
        }

        MetadataStore.setFlag(arrow, Archery.TRACKED_ARROW_KEY);
    }

    /**
     * Legacy's {@code CombatUtils#delayArrowMetaCleanup} → {@code ProjectileUtils
     * #cleanupProjectileMetadata}, which strips <em>every</em> mcMMO arrow key at once
     * ({@code ARROW_METADATA_KEYS}); the two this port stamps are cleared together the same way.
     * Scheduled once per player-fired arrow, as legacy does — the launch mark is unconditional now, so
     * without this every arrow ever fired would leak an entry until server stop.
     */
    private static void scheduleMarkCleanup(UUID arrowId) {
        McMMOMod.getScheduler().runLater(() -> {
            MetadataStore.remove(arrowId, Archery.TRACKED_ARROW_KEY);
            MetadataStore.remove(arrowId, Archery.FIRED_FROM_KEY);
            MetadataStore.remove(arrowId, Archery.BOW_FORCE_KEY);
        }, MARK_CLEANUP_DELAY_TICKS);
    }

    /**
     * Whether this arrow was fired from an Infinity bow, in which case retrieving it would duplicate
     * ammo the shooter never spent.
     *
     * <p>Legacy reached the same conclusion by a longer route: a second handler
     * ({@code onEntityShootBow}) stamped {@code METADATA_KEY_INF_ARROW} from the bow, and the hit-side
     * check read it back. The firing weapon is recorded on the arrow itself in 1.21
     * ({@code PersistentProjectileEntity#getWeaponStack()}), so the marker is redundant — skipping the
     * mark at launch and never marking are indistinguishable to the hit side.
     *
     * <p>{@code getWeaponStack()} is genuinely nullable (vanilla's own {@code readCustomData} restores
     * it with {@code orElse(null)}), hence the guard — though on this path the arrow was just built by
     * {@code RangedWeaponItem#createArrowEntity}, which always records the weapon.
     */
    private static boolean isInfinityShot(Arrow arrow) {
        final ItemStack weapon = arrow.getWeaponItem();
        if (weapon == null || weapon.isEmpty()) {
            return false;
        }
        return new PlatformItem(weapon).getEnchantmentLevel(Enchantments.INFINITY) > 0;
    }

    /**
     * Legacy's {@code ItemUtils.doesPlayerHaveEnchantmentInHands(player, PIERCING)}: a Piercing shot is
     * never tracked. Checks both hands, as legacy does, rather than the arrow's recorded weapon — the
     * looser check is the ported behaviour.
     */
    private static boolean hasPiercingInHands(ServerPlayer shooter) {
        return hasPiercing(shooter.getMainHandItem()) || hasPiercing(shooter.getOffhandItem());
    }

    private static boolean hasPiercing(ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && new PlatformItem(stack).getEnchantmentLevel(Enchantments.PIERCING) > 0;
    }

    /**
     * Death half: hand back every tracked arrow stuck in the entity that just died (legacy
     * {@code Archery.arrowRetrievalCheck}).
     *
     * <p>This is mcMMO's only remaining death hook: combat XP is paid per hit from the K1 damage seam,
     * so nothing else needs to know what landed the killing blow — and the arrows are owed regardless
     * of what did.
     *
     * <p>PORT deviation (benign): legacy spawned {@code count} separate one-arrow item entities;
     * this drops a single stack of {@code count}. The player picks up the same arrows either way —
     * vanilla would have merged the stacks on the ground within a tick.
     */
    private static void onDeath(LivingEntity victim, DamageSource source) {
        final int arrowCount = Archery.arrowRetrievalCheck(victim.getUUID());
        if (arrowCount <= 0) {
            return;
        }
        if (!(victim.level() instanceof ServerLevel world)) {
            return;
        }
        final ItemEntity drop = new ItemEntity(world, victim.getX(), victim.getY(), victim.getZ(),
                new ItemStack(Items.ARROW, arrowCount));
        drop.setDefaultPickUpDelay(); // Bukkit's World#dropItem behaviour.
        world.addFreshEntity(drop);
    }
}
