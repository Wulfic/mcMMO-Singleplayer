package com.gmail.nossr50.platform;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.mc.mixin.ThrownTridentLoyaltyAccessor;
import com.gmail.nossr50.skills.tridents.TridentsManager;
import com.gmail.nossr50.util.LogUtils;
import com.gmail.nossr50.util.player.UserManager;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
//? if >=26.2 {
import net.minecraft.world.entity.EntityTypes;
//?} else {
/*import net.minecraft.world.entity.EntityType;
*///?}
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import org.jetbrains.annotations.NotNull;

/**
 * Tridents' <b>Tempest</b> (TODO.md 88.E E.4, an owner-approved design: upstream never designed this ability). While it
 * is on, every trident the player throws comes back as if it had Loyalty, and one that hits a mob calls down a lightning
 * bolt that is only for show and deals {@code Bonus_Damage} more (owner, session 112: a flat 5, vanilla lightning's own).
 *
 * <h2>The three halves</h2>
 * <ol>
 *   <li><b>Throw</b> ({@link #onThrow}, from {@code ProjectileListener}): a readied trident's throw turns the ability
 *       on, and every trident thrown while it is on is marked and given Loyalty, so it returns whether it hits or
 *       misses (Loyalty's own rule).</li>
 *   <li><b>Strike</b> ({@link #strike}, from the damage seam's trident arm, next to Impale): a marked trident's hit adds
 *       the bonus, which the seam pays Tridents XP on with the rest of the hit, and calls the bolt at the mob's
 *       feet. Once per throw: the mark is spent.</li>
 *   <li><b>The bolt</b> ({@link #tickBolt}, from {@code LightningBoltTempestMixin}): skips its server tick, so nothing
 *       in the world changes (see the mixin for what vanilla's visual-only bolt still does), and is removed after
 *       {@link #BOLT_LIFE_TICKS}.</li>
 * </ol>
 */
public final class Tempest {

    /** On a trident thrown while Tempest was on; spent by its first strike. */
    public static final String TEMPEST_TRIDENT_KEY = "mcmmo:tempest_trident";

    /** As the arrow marks ({@code ProjectileListener}): a trident that never strikes must not leak its mark. */
    private static final long MARK_CLEANUP_DELAY_TICKS = 20 * 120;

    /**
     * How long the server keeps a Tempest bolt. The client's own copy plays the strike in its first few ticks and removes
     * itself; this only has to outlast that, so the server's removal never cuts the flash short.
     */
    static final long BOLT_LIFE_TICKS = 20;

    /** The bolts mcMMO called, and the game time each was called at. Server thread only; weak, so none can leak. */
    private static final Map<LightningBolt, Long> BOLTS = new WeakHashMap<>();

    private Tempest() {
    }

    /**
     * Throw half: {@code trident} was just thrown by {@code thrower}. A trident readied by a sneaking right-click turns
     * Tempest on (the rank, cooldown and "already on" gates are {@code checkAbilityActivation}'s), and a trident thrown
     * while it is on is marked to strike and given Loyalty to come back.
     */
    public static void onThrow(@NotNull ThrownTrident trident, @NotNull ServerPlayer thrower) {
        final McMMOPlayer mmoPlayer = UserManager.getPlayer(thrower.getUUID());
        if (mmoPlayer == null) {
            return; // data not loaded (mid-join).
        }
        final TridentsManager tridents = mmoPlayer.getTridentsManager();
        if (tridents == null) {
            return;
        }
        if (tridents.canActivateAbility()) {
            mmoPlayer.checkAbilityActivation(PrimarySkillType.TRIDENTS);
        }
        if (!tridents.canUseTempest()) {
            return;
        }
        MetadataStore.setFlag(trident, TEMPEST_TRIDENT_KEY);
        final UUID tridentId = trident.getUUID();
        McMMOMod.getScheduler().runLater(() -> MetadataStore.remove(tridentId, TEMPEST_TRIDENT_KEY),
                MARK_CLEANUP_DELAY_TICKS);
        final EntityDataAccessor<Byte> loyalty = ThrownTridentLoyaltyAccessor.mcmmo$loyalty();
        trident.getEntityData().set(loyalty, TridentsManager.tempestLoyalty(trident.getEntityData().get(loyalty)));
    }

    /**
     * Strike half, from the damage seam: {@code trident} is hitting {@code target} right now. A marked trident spends its
     * mark, calls a bolt at the target's feet and answers the bonus damage to add to the hit; anything else answers 0.
     */
    public static float strike(@NotNull ThrownTrident trident, @NotNull LivingEntity target) {
        if (!MetadataStore.has(trident, TEMPEST_TRIDENT_KEY)) {
            return 0.0F;
        }
        // Spent first: a trident deals damage once per throw, but a hit that is somehow seen twice must not strike twice.
        MetadataStore.remove(trident, TEMPEST_TRIDENT_KEY);
        if (target.level() instanceof ServerLevel level) {
            callBolt(level, target);
        }
        return McMMOMod.getAdvancedConfig().getTempestBonusDamage();
    }

    private static void callBolt(ServerLevel level, LivingEntity target) {
        // The entity-type constants moved to EntityTypes in Minecraft 26.2.
        //? if >=26.2 {
        final LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        //?} else {
        /*final LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        *///?}
        if (bolt == null) {
            LogUtils.debug(McMMOMod.LOGGER, "Tempest: the lightning bolt could not be created; the bonus still lands");
            return;
        }
        // Belt and braces: the mixin keeps it from ever ticking on the server, and visual-only is vanilla's own "harm
        // nothing" should a loader ever tick it some other way.
        bolt.setVisualOnly(true);
        bolt.snapTo(target.position());
        BOLTS.put(bolt, level.getGameTime());
        if (!level.addFreshEntity(bolt)) {
            BOLTS.remove(bolt);
            LogUtils.debug(McMMOMod.LOGGER, "Tempest: the level refused the lightning bolt at " + target.position()
                    + "; the bonus still lands");
        }
    }

    /**
     * From {@code LightningBolt#tick} HEAD: whether {@code bolt} is one Tempest called, on the server. Such a bolt's
     * vanilla tick is cancelled, and it is removed once it has lived {@link #BOLT_LIFE_TICKS}.
     */
    public static boolean tickBolt(@NotNull LightningBolt bolt) {
        if (!(bolt.level() instanceof ServerLevel level)) {
            return false;
        }
        final Long calledAt = BOLTS.get(bolt);
        if (calledAt == null) {
            return false;
        }
        if (level.getGameTime() - calledAt >= BOLT_LIFE_TICKS) {
            BOLTS.remove(bolt);
            bolt.discard();
        }
        return true;
    }
}
