package com.gmail.nossr50.platform;

import com.gmail.nossr50.platform.ItemUtils;
import com.gmail.nossr50.util.LogUtils;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.Relative;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Adapter over a vanilla {@link LivingEntity}, replacing {@code org.bukkit.entity.LivingEntity}
 * (the mob combat targets mcMMO cares about: {@code target}/{@code defender}/{@code attacker},
 * ~50 refs). {@link PlatformPlayer} is the player-specific counterpart.
 *
 * <p>Grounded in mined usage: {@code getType}, {@code isValid}, {@code getLocation},
 * {@code getHealth}, {@code getWorld}, {@code getUniqueId}, custom-name mutation. Uses
 * {@link #unwrap()} for anything beyond this surface.
 *
 * <p>Deferred cross-cutting concern: Bukkit entity metadata ({@code get/set/has/removeMetadata},
 * the single largest slice of entity usage, ~50 refs) has no vanilla equivalent and is designed
 * separately (transient side-table keyed by entity, or Fabric data-attachment) — see memory
 * {@code phase-2-adapter-layer}.
 */
public final class PlatformLivingEntity {

    private final LivingEntity handle;

    public PlatformLivingEntity(@NotNull LivingEntity handle) {
        this.handle = handle;
    }

    public @NotNull LivingEntity unwrap() {
        return handle;
    }

    // --- Type identity (Bukkit getType() -> EntityType comparisons) ----------

    public @NotNull EntityType<?> getType() {
        return handle.getType();
    }

    /** Registry id of the entity type, for name-based comparisons (e.g. {@code minecraft:zombie}). */
    public @NotNull Identifier getTypeId() {
        return BuiltInRegistries.ENTITY_TYPE.getKey(handle.getType());
    }

    // --- State --------------------------------------------------------------

    /** Bukkit {@code isValid()}: alive and present in the world. */
    public boolean isValid() {
        return handle.isAlive();
    }

    public float getHealth() {
        return handle.getHealth();
    }

    /**
     * Write health directly, bypassing the damage pipeline. This is Bukkit {@code setHealth}'s role
     * in mcMMO: Rupture's damage-over-time is "pure" (see {@code advanced.yml}) and must not trigger
     * knockback, invulnerability frames, hurt animation or death attribution the way
     * {@link LivingEntity#damage} would.
     */
    public void setHealth(float health) {
        handle.setHealth(health);
    }

    public float getMaxHealth() {
        return handle.getMaxHealth();
    }

    public @NotNull UUID getUniqueId() {
        return handle.getUUID();
    }

    /**
     * Put out a burning entity. Ports Bukkit {@code setFireTicks(0)} — Taming's Thick Fur snuffs the
     * flames on a burning wolf. Vanilla's own {@code extinguish()} is exactly that assignment.
     */
    public void extinguish() {
        handle.clearFire();
    }

    // --- Status effects (Bukkit addPotionEffect/getPotionEffect) ------------

    /**
     * Whether this entity currently has the Slowness effect. Ports the
     * {@code target.getPotionEffect(SLOWNESS) != null} guard Maces Cripple uses to avoid stacking
     * Cripple on an already-slowed target.
     */
    public boolean hasSlowness() {
        return handle.hasEffect(MobEffects.SLOWNESS);
    }

    /**
     * Apply the Slowness effect for {@code durationTicks} at the given {@code amplifier}. Ports
     * Bukkit {@code addPotionEffect(SLOWNESS.createEffect(duration, amplifier))} — Maces Cripple.
     *
     * @param durationTicks effect duration in ticks
     * @param amplifier     effect level, zero-based (Bukkit's amplifier, so {@code 1} is Slowness II)
     */
    public void applySlowness(int durationTicks, int amplifier) {
        handle.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, durationTicks,
                amplifier));
    }

    // --- Equipment (Bukkit EntityEquipment#getArmorContents) ----------------

    /**
     * The entity's worn armor, as mcMMO counts it: the stacks in the four humanoid armor slots that
     * {@link ItemUtils#isArmor} recognises. Ports Bukkit's
     * {@code getEquipment().getArmorContents()} filtered by the {@code armor != null &&
     * ItemUtils.isArmor(armor)} test every legacy caller wraps it in ({@code Axes.hasArmor},
     * {@code AxesManager#impactCheck}).
     *
     * <p>Restricted to {@link EquipmentSlot.Type#HUMANOID_ARMOR} (helmet/chestplate/leggings/boots)
     * because that is exactly what {@code getArmorContents()} returned; the modern {@code BODY} and
     * {@code SADDLE} slots (wolf/horse armor) were not part of that array and their items are not in
     * the {@code MaterialMapStore} armor set either, so including them would both deviate and be inert.
     *
     * <p><b>These wrap the entity's live stacks, not copies</b> — a {@link PlatformItem#setDurability}
     * on a returned piece damages the armor the entity is actually wearing, which is what Armor Impact
     * needs. (Bukkit's {@code getArmorContents()} copy-vs-mirror semantics vary by entity type; going
     * through the live stack here makes the behaviour explicit rather than incidental.)
     *
     * @return the worn armor pieces, empty if the entity wears none or cannot hold equipment
     */
    public @NotNull List<PlatformItem> getArmorPieces() {
        final List<PlatformItem> pieces = new ArrayList<>(4);
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            if (slot.getType() != EquipmentSlot.Type.HUMANOID_ARMOR) {
                continue;
            }
            final ItemStack stack = handle.getItemBySlot(slot);
            if (!stack.isEmpty() && ItemUtils.isArmor(stack)) {
                pieces.add(new PlatformItem(stack));
            }
        }
        return pieces;
    }

    /**
     * Whether all four humanoid armor slots are empty — the single gate the whole Unarmored skill
     * hangs off (its XP, its Iron Skin armor points and its Thorny Skin reflect).
     *
     * <p><b>Deliberately stricter than {@link #getArmorPieces()}, which sits directly above it.</b>
     * That method filters by {@link ItemUtils#isArmor} because its callers (Axes' Armor Impact) need
     * pieces they can actually damage. This one counts an <em>occupied slot</em>, armor or not, so a
     * carved pumpkin, an elytra or a mob head all disable the skill. Two reasons, and the first is
     * the important one:
     * <ul>
     *   <li>Anything else is an exploit surface. "Free diamond-grade armor as long as mcMMO does not
     *       recognise what you are wearing" is a rule that rewards finding the one head-slot item
     *       outside the material store, and every future item added to the game is another lottery
     *       ticket. "Wearing nothing" has no such edge.</li>
     *   <li>It is the rule a player can state without reading the source: the four slots are empty,
     *       or the skill is off.</li>
     * </ul>
     *
     * <p>Static because the three call sites hold a raw entity — the damage seam is handed the victim
     * by vanilla and the attribute sweep iterates live players — and wrapping one per hit, per tick,
     * to ask a question with no state behind it would be allocation for its own sake.
     */
    public static boolean isUnarmored(@NotNull LivingEntity entity) {
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR
                    && !entity.getItemBySlot(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    // --- Velocity -----------------------------------------------------------

    /**
     * Fling this entity along {@code source}'s look direction, scaled by {@code multiplier}. Ports
     * Bukkit's {@code target.setVelocity(player.getLocation().getDirection().normalize()
     * .multiply(m))} — Axes' Greater Impact knockback (the source is the attacking player).
     *
     * <p>Unlike {@code LivingEntity#takeKnockback} this overwrites the velocity outright and ignores
     * knockback resistance, matching what {@code setVelocity} did. {@code velocityDirty} is raised so
     * the change is sent to clients this tick rather than only surfacing as position drift.
     */
    public void setVelocityAlongLookDirection(@NotNull PlatformPlayer source, double multiplier) {
        flingAlong(source.unwrap(), multiplier);
    }

    /**
     * As {@link #setVelocityAlongLookDirection(PlatformPlayer, double)} but flung along another
     * <em>living entity</em>'s look direction — Taming's Pummel, where the source is the owner's wolf
     * (a non-player) rather than the player. Legacy {@code target.setVelocity(wolf.getLocation()
     * .getDirection().normalize().multiply(m))}.
     */
    public void setVelocityAlongLookDirection(@NotNull PlatformLivingEntity source, double multiplier) {
        flingAlong(source.handle, multiplier);
    }

    private void flingAlong(@NotNull Entity source, double multiplier) {
        handle.setDeltaMovement(source.getLookAngle().normalize().scale(multiplier));
        handle.needsSync = true;
    }

    // --- Damage (Bukkit LivingEntity#damage(double, Entity)) -----------------

    /**
     * Hurt this entity as {@code attacker}'s attack, without mcMMO re-processing the hit as a swing
     * ({@link CombatUtils#safeDealDamage}): armour applies, it can kill, and the kill is the
     * player's. Swords' Rupture explosion (owner ruling 27). A player who has left the world (their
     * vanilla object removed) deals nothing: the bleed outlived them.
     *
     * @param attacker the player the hit is attributed to
     * @param amount the damage before armour
     */
    public void damageBy(@NotNull PlatformPlayer attacker, double amount) {
        final ServerPlayer player = attacker.unwrap();
        if (player.isRemoved()) {
            LogUtils.debug("mcMMO: " + amount + " damage to " + handle.getUUID() + " was not dealt: "
                    + player.getScoreboardName() + " is no longer in the world");
            return;
        }
        CombatUtils.safeDealDamage(handle, amount, player);
    }

    // --- Teleport (Bukkit Entity#teleport) ----------------------------------

    /**
     * Teleport this entity to {@code owner}'s current world and position, keeping its own facing.
     * Ports Bukkit {@code teleport(owner.getLocation())} — Taming's Environmentally Aware yanks a
     * wolf out of harm's way and back to its owner. Uses the absolute-position form (no relative
     * flags), so it also relocates the wolf across dimensions if the owner is in another, exactly as
     * teleporting to the owner's full {@code Location} did.
     */
    public void teleportTo(@NotNull PlatformPlayer owner) {
        final Vec3 dest = owner.getPos();
        handle.teleportTo(owner.getWorld(), dest.x, dest.y, dest.z,
                EnumSet.noneOf(Relative.class), handle.getYRot(), handle.getXRot(), false);
    }

    // --- World / position (Bukkit getLocation/getWorld) ---------------------

    public @NotNull Level getWorld() {
        return handle.level();
    }

    public @NotNull BlockPos getBlockPos() {
        return handle.blockPosition();
    }

    public @NotNull Vec3 getPos() {
        return handle.position();
    }

    // --- Custom name --------------------------------------------------------

    public @Nullable Component getCustomName() {
        return handle.getCustomName();
    }

    public void setCustomName(@Nullable Component name) {
        handle.setCustomName(name);
    }

    public void setCustomNameVisible(boolean visible) {
        handle.setCustomNameVisible(visible);
    }
}
