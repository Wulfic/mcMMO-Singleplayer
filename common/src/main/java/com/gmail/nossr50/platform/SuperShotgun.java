package com.gmail.nossr50.platform;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.mc.mixin.CrossbowItemInvoker;
import com.gmail.nossr50.skills.crossbows.CrossbowsManager;
import com.gmail.nossr50.util.LogUtils;
import com.gmail.nossr50.util.player.UserManager;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * Crossbows' <b>Super Shotgun</b> (TODO.md 88.E E.3, an owner-approved design: upstream never designed this ability).
 * While it is on, every crossbow shot also fires extra bolts in a fan.
 *
 * <h2>The two halves, around vanilla's one firing method</h2>
 * {@code CrossbowSuperShotgunMixin} brackets {@code CrossbowItem#performShooting}, the only place a crossbow fires
 * (HEAD and TAIL).
 * <ol>
 *   <li><b>HEAD</b> ({@link #beginShot}): a player's loaded crossbow is about to fire. What the extras need is kept for
 *       this thread: the weapon (a copy: the shot can break it), one copy of the first loaded stack, how many were
 *       loaded.</li>
 *   <li><b>TAIL</b> ({@link #endShot}): reached only past vanilla's shot (every early return, NeoForge's and Forge's
 *       cancelled arrow-loose event included, is a shot that did not happen), and checked once more: the crossbow's
 *       charge must be gone. Then a readied crossbow turns the ability on, and only while it is on are the extras
 *       fired.</li>
 * </ol>
 *
 * <h2>The extras</h2>
 * Copies of what was loaded (arrow, tipped, spectral or firework rocket, as Multishot copies it; owner, session 111),
 * made and aimed by vanilla's own {@code createProjectile} / {@code shootProjectile} and spawned through
 * {@code Projectile#spawnProjectile}, so mcMMO's launch marks and every later hit rule apply to each as to any crossbow
 * shot: Powered Shot, Trick Shot, Crossbows' per-hit XP times its range. They cost no ammo and no durability, and each
 * carries {@code INTANGIBLE_PROJECTILE}, so its arrow cannot be picked up. The fan sits outside vanilla's own (see
 * {@link #extraAngles}), so it stacks with Multishot.
 */
public final class SuperShotgun {

    /** The shot being fired on this thread: set at HEAD of {@code performShooting}, read and cleared at its TAIL
     * (or by the next HEAD, after a shot that returned early). */
    private static final ThreadLocal<Volley> CURRENT = new ThreadLocal<>();

    /** What the extras of one shot are made from. */
    private record Volley(@NotNull ServerPlayer shooter, @NotNull ItemStack weapon, @NotNull ItemStack ammo,
            int loaded) {
    }

    private SuperShotgun() {
    }

    /** HEAD of {@code performShooting}: remember a player's loaded crossbow shot. */
    public static void beginShot(@NotNull Level level, @NotNull LivingEntity shooter, @NotNull ItemStack weapon) {
        CURRENT.remove();
        if (!(level instanceof ServerLevel) || !(shooter instanceof ServerPlayer player)) {
            return; // the client's half, or a mob's crossbow.
        }
        final ChargedProjectiles charged = weapon.get(DataComponents.CHARGED_PROJECTILES);
        if (charged == null || charged.isEmpty()) {
            return; // vanilla fires nothing either.
        }
        // items(), not itemCopies(): the latter is a List on 26.1.2 / 26.2 and a Stream on 26.3 (javap).
        final ItemStack ammo = charged.items().getFirst().create();
        if (ammo.isEmpty()) {
            return;
        }
        final ItemStack weaponCopy = weapon.copy();
        weaponCopy.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
        final ItemStack template = ammo.copyWithCount(1);
        template.set(DataComponents.INTANGIBLE_PROJECTILE, Unit.INSTANCE);
        CURRENT.set(new Volley(player, weaponCopy, template, charged.items().size()));
    }

    /**
     * TAIL of {@code performShooting}: if the shot happened, a readied crossbow turns Super Shotgun on, and while it
     * is on the extras are fired.
     */
    public static void endShot(@NotNull CrossbowItem crossbow, @NotNull Level level, @NotNull ItemStack weapon,
            float velocity, float inaccuracy) {
        final Volley volley = CURRENT.get();
        CURRENT.remove();
        if (volley == null || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!weapon.isEmpty() && CrossbowItem.isCharged(weapon)) {
            LogUtils.debug(McMMOMod.LOGGER, "Super Shotgun: " + volley.shooter().getScoreboardName()
                    + "'s crossbow shot was cancelled before it fired; no extras");
            return;
        }
        final McMMOPlayer mmoPlayer = UserManager.getPlayer(volley.shooter().getUUID());
        if (mmoPlayer == null) {
            LogUtils.debug(McMMOMod.LOGGER, "Super Shotgun: " + volley.shooter().getScoreboardName()
                    + "'s profile is not loaded; no extras");
            return;
        }
        final CrossbowsManager crossbows = mmoPlayer.getCrossbowsManager();
        if (crossbows == null) {
            LogUtils.debug(McMMOMod.LOGGER, "Super Shotgun: " + volley.shooter().getScoreboardName()
                    + " has no Crossbows manager; no extras");
            return;
        }
        if (crossbows.canActivateAbility()) {
            mmoPlayer.checkAbilityActivation(PrimarySkillType.CROSSBOWS);
        }
        if (!crossbows.canUseSuperShotgun()) {
            return;
        }
        fire(crossbow, serverLevel, volley, velocity, inaccuracy);
    }

    private static void fire(CrossbowItem crossbow, ServerLevel level, Volley volley, float velocity,
            float inaccuracy) {
        final float edge = volley.loaded() > 1
                ? EnchantmentHelper.processProjectileSpread(level, volley.weapon(), volley.shooter(), 0.0F) : 0.0F;
        final float[] angles = extraAngles(McMMOMod.getAdvancedConfig().getSuperShotgunExtraBolts(), edge,
                McMMOMod.getAdvancedConfig().getSuperShotgunSpreadDegrees());
        final CrossbowItemInvoker invoker = (CrossbowItemInvoker) crossbow;
        for (int k = 0; k < angles.length; k++) {
            final int index = volley.loaded() + k;
            final float angle = angles[k];
            // A fresh stack per bolt: an arrow's constructor removes the intangible mark from the stack it is given.
            final Projectile bolt = invoker.mcmmo$createProjectile(level, volley.shooter(), volley.weapon(),
                    volley.ammo().copy(), true);
            Projectile.spawnProjectile(bolt, level, volley.ammo(), spawned -> invoker.mcmmo$shootProjectile(
                    volley.shooter(), spawned, index, velocity, inaccuracy, angle, null));
        }
    }

    /**
     * The extras' angles, in degrees off the aim: alternating sides, each pair {@code step} further out, starting one
     * {@code step} beyond {@code edge}, vanilla's own outermost bolt (0 with one loaded, Multishot's spread with
     * three). So with no Multishot four extras fly at 10, -10, 20, -20, and with Multishot at 20, -20, 30, -30.
     */
    static float @NotNull [] extraAngles(int extras, float edge, float step) {
        final float[] angles = new float[Math.max(extras, 0)];
        for (int k = 0; k < angles.length; k++) {
            final float out = edge + step * (k / 2 + 1);
            angles[k] = k % 2 == 0 ? out : -out;
        }
        return angles;
    }
}
