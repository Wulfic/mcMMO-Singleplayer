package com.gmail.nossr50.platform;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.skills.archery.ArcheryManager;
import com.gmail.nossr50.util.LogUtils;
import com.gmail.nossr50.util.player.UserManager;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Archery's <b>Explosive Shot</b> (TODO.md 88.E E.2, an owner-approved design: upstream never designed this ability).
 * While it is on, every arrow the player fires from a bow explodes where it lands.
 *
 * <h2>The three halves</h2>
 * <ol>
 *   <li><b>Launch</b> ({@link #onBowShot}, from {@code ProjectileListener}): a readied bow's shot turns the ability on,
 *       and every bow arrow fired while it is on is marked.</li>
 *   <li><b>Landing</b> ({@link #onProjectileHit}, from {@code ProjectileExplosiveShotMixin} at {@code Projectile#onHit}
 *       TAIL, after vanilla has dealt the arrow's own hit): a marked arrow's mark is spent, the arrow is gone, and a
 *       vanilla explosion goes off at the hit point.</li>
 *   <li><b>XP</b> ({@link #blastDealing}, read by {@code EntityDamageListener}'s seam): each mob the blast hurts pays
 *       Archery's per-hit XP on what lands, as any arrow hit does.</li>
 * </ol>
 *
 * <h2>Who the blast touches</h2>
 * Hostile mobs only (owner, session 110): the {@link Calculator} answers vanilla's per-entity "damage it?" and "push
 * it?" with {@link CombatUtils#isHostileAbilityTarget}, so the shooter, other players, the shooter's pets, passive
 * mobs, villagers, dropped items, item frames and paintings take no damage and no push. It never sets fire, and breaks
 * blocks only when {@code Breaks_Blocks} says so (as TNT, under the TNT game rule).
 *
 * <h2>Why the blast's damage source has no direct entity</h2>
 * {@code explosion(null, shooter)}: the shooter is the cause (so a mob it kills is the player's kill), and nothing is
 * the direct entity. Every arm of mcMMO's damage seam that adds a bonus asks for a direct entity that is the attacker
 * (a melee swing) or a projectile (an arrow hit), so none of them re-fires on the blast: no Skill Shot on an explosion,
 * no Arrow Retrieval credit, no second Archery hit. The seam's one arm for it is the XP, recognised by this exact
 * source object while the blast is in progress.
 */
public final class ExplosiveShot {

    /** On an arrow fired while Explosive Shot was on; spent by its first landing. */
    public static final String EXPLOSIVE_ARROW_KEY = "mcmmo:explosive_arrow";

    /** As the other arrow marks ({@code ProjectileListener}): an arrow that never lands must not leak its mark. */
    private static final long MARK_CLEANUP_DELAY_TICKS = 20 * 120;

    /** The blast in progress on this thread: set only around {@code ServerLevel#explode}, which runs synchronously. */
    private static final ThreadLocal<Blast> CURRENT = new ThreadLocal<>();

    /**
     * One blast: whose it is, the arrow that set it off (its launch marks give the hit's XP multiplier), and the
     * damage source it hurts with.
     */
    public record Blast(@NotNull ServerPlayer shooter, @NotNull McMMOPlayer mmoPlayer, @NotNull AbstractArrow arrow,
            @NotNull DamageSource source) {
    }

    private ExplosiveShot() {
    }

    /**
     * Launch half: {@code arrow} was just fired from a bow by {@code shooter}. A bow readied by a sneaking draw turns
     * Explosive Shot on (the rank, cooldown and "already on" gates are {@code checkAbilityActivation}'s), and an arrow
     * fired while it is on is marked to explode.
     */
    public static void onBowShot(@NotNull AbstractArrow arrow, @NotNull ServerPlayer shooter) {
        final McMMOPlayer mmoPlayer = UserManager.getPlayer(shooter.getUUID());
        if (mmoPlayer == null) {
            return; // data not loaded (mid-join).
        }
        final ArcheryManager archery = mmoPlayer.getArcheryManager();
        if (archery == null) {
            return;
        }
        if (archery.canActivateAbility()) {
            mmoPlayer.checkAbilityActivation(PrimarySkillType.ARCHERY);
        }
        if (!archery.canUseExplosiveShot()) {
            return;
        }
        MetadataStore.setFlag(arrow, EXPLOSIVE_ARROW_KEY);
        final UUID arrowId = arrow.getUUID();
        McMMOMod.getScheduler().runLater(() -> MetadataStore.remove(arrowId, EXPLOSIVE_ARROW_KEY),
                MARK_CLEANUP_DELAY_TICKS);
    }

    /**
     * Landing half: {@code projectile} has just hit something and vanilla has handled the hit. A marked arrow
     * explodes at the hit point, once.
     */
    public static void onProjectileHit(@NotNull Projectile projectile, @NotNull HitResult hit) {
        if (!(projectile instanceof AbstractArrow arrow) || hit.getType() == HitResult.Type.MISS) {
            return;
        }
        if (!(arrow.level() instanceof ServerLevel level) || !MetadataStore.has(arrow, EXPLOSIVE_ARROW_KEY)) {
            return;
        }
        // Spent before anything else: an arrow that bounced off (a shield, an enderman) must not blow up twice.
        MetadataStore.remove(arrow, EXPLOSIVE_ARROW_KEY);
        if (!(arrow.getOwner() instanceof ServerPlayer shooter)) {
            LogUtils.debug(McMMOMod.LOGGER, "Explosive Shot: arrow " + arrow.getUUID()
                    + " landed with no loaded owner; no blast");
            return;
        }
        final McMMOPlayer mmoPlayer = UserManager.getPlayer(shooter.getUUID());
        if (mmoPlayer == null) {
            LogUtils.debug(McMMOMod.LOGGER, "Explosive Shot: " + shooter.getScoreboardName()
                    + "'s profile is not loaded; no blast");
            return;
        }
        explode(level, shooter, mmoPlayer, arrow, hit.getLocation());
    }

    private static void explode(ServerLevel level, ServerPlayer shooter, McMMOPlayer mmoPlayer, AbstractArrow arrow,
            Vec3 at) {
        // The arrow goes up with its blast: stuck in a block it would be a free arrow back, bounced off it would fly on.
        if (!arrow.isRemoved()) {
            arrow.discard();
        }
        final DamageSource source = level.damageSources().explosion(null, shooter);
        final Level.ExplosionInteraction interaction = McMMOMod.getAdvancedConfig().getExplosiveShotBreaksBlocks()
                ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE;
        try {
            CURRENT.set(new Blast(shooter, mmoPlayer, arrow, source));
            level.explode(shooter, source, new Calculator(shooter), at.x, at.y, at.z,
                    McMMOMod.getAdvancedConfig().getExplosiveShotPower(), false, interaction);
        } finally {
            CURRENT.remove();
        }
    }

    /**
     * The blast dealing {@code source} right now, or null when {@code source} is not an Explosive Shot blast's. Read
     * by the damage seam, which pays the blast's XP; matched on the very source object, so no other damage taken
     * while a blast is in progress (a death's side effect, a nested hit) is mistaken for it.
     */
    public static @Nullable Blast blastDealing(@NotNull DamageSource source) {
        final Blast blast = CURRENT.get();
        return blast != null && blast.source() == source ? blast : null;
    }

    /**
     * Whether the blast hurts and pushes {@code entity}: a hostile mob the shared ability rule allows, which Archery
     * may act on ({@code Enabled_For_PVE}). Package-private for {@code ExplosiveShotTest}.
     */
    static boolean isVictim(@NotNull ServerPlayer shooter, @Nullable Entity entity) {
        return entity instanceof LivingEntity living && CombatUtils.isHostileAbilityTarget(shooter, living)
                && CombatUtils.canCombatSkillsTrigger(PrimarySkillType.ARCHERY, living);
    }

    /** Vanilla's per-entity questions, answered with {@link #isVictim}: no damage and no push for anything else. */
    static final class Calculator extends ExplosionDamageCalculator {

        private final ServerPlayer shooter;

        Calculator(ServerPlayer shooter) {
            this.shooter = shooter;
        }

        @Override
        public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
            return isVictim(shooter, entity) && super.shouldDamageEntity(explosion, entity);
        }

        @Override
        public float getKnockbackMultiplier(Entity entity) {
            return isVictim(shooter, entity) ? super.getKnockbackMultiplier(entity) : 0.0F;
        }
    }
}
