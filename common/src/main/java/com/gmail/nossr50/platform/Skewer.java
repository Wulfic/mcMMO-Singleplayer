package com.gmail.nossr50.platform;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.skills.spears.SkewerLine;
import com.gmail.nossr50.util.LogUtils;
import com.gmail.nossr50.util.player.UserManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/**
 * Spears' <b>Skewer</b> (TODO.md 88.E E.5, an owner-approved design: upstream never designed this ability). While it is
 * on, a spear hit runs on past the farthest mob it struck and hits up to {@code Max_Targets} more hostile mobs in a
 * line {@code Range} blocks long, each for the damage the hit dealt and each paying Spears' per-hit XP.
 *
 * <h2>Once per attack, not once per mob</h2>
 * A spear's jab and its charge (owner, session 113: both) strike <em>every</em> mob along the look inside the reach,
 * and mcMMO's damage seam runs once for each. So the seam only {@link #recordHit records} each hit, keyed by the
 * player and the game tick; the first record of a tick schedules one {@link #fire} for after vanilla has finished
 * striking, which draws the line from the farthest of them and never strikes one of them twice. The geometry and the
 * pick are {@link SkewerLine}'s.
 *
 * <p>An open attack holds only boxes, vectors and entity ids, never an entity or a level, so a world that closes with
 * one open (the scheduler is cleared at server stop) keeps nothing of that world alive.
 */
public final class Skewer {

    /** One attack's hits so far: everything {@link #fire} needs, as plain data. */
    private static final class Attack {
        final long tick;
        final Vec3 eye;
        final Vec3 look;
        final double margin;
        final List<SkewerLine.Box> struckBoxes = new ArrayList<>();
        final Set<Integer> struckIds = new HashSet<>();
        /** The damage the farthest struck mob took, after mcMMO's own bonuses: what each skewered mob takes. */
        double damage;
        double farthest = Double.NEGATIVE_INFINITY;

        Attack(long tick, Vec3 eye, Vec3 look, double margin) {
            this.tick = tick;
            this.eye = eye;
            this.look = look;
            this.margin = margin;
        }
    }

    /** The open attack per player. Server thread only. */
    private static final Map<UUID, Attack> OPEN = new HashMap<>();

    private Skewer() {
    }

    /**
     * From the damage seam's spear arm, while Skewer is on: {@code attacker}'s spear is striking {@code target} for
     * {@code damage} right now. The first hit of a tick opens the attack (the attacker's eye and look, and the spear's
     * hitbox margin, as vanilla struck with them) and schedules its {@link #fire}.
     */
    public static void recordHit(@NotNull ServerPlayer attacker, @NotNull LivingEntity target, double damage) {
        final long tick = attacker.level().getGameTime();
        Attack attack = OPEN.get(attacker.getUUID());
        if (attack == null || attack.tick != tick) {
            attack = new Attack(tick, attacker.getEyePosition(), attacker.getLookAngle(),
                    attacker.getAttackRangeWith(attacker.getMainHandItem()).hitboxMargin());
            OPEN.put(attacker.getUUID(), attack);
            final Attack open = attack;
            McMMOMod.getScheduler().runLater(() -> fire(attacker, open), 0);
        }
        final SkewerLine.Box box = box(target.getBoundingBox());
        final double far = box.farAlong(vec(attack.eye), vec(attack.look).unit());
        attack.struckBoxes.add(box);
        attack.struckIds.add(target.getId());
        if (far > attack.farthest) {
            attack.farthest = far;
            attack.damage = damage;
        }
    }

    /** After the attack: skewer the line behind the farthest mob it struck. Answers how many mobs it struck. */
    static int fire(@NotNull ServerPlayer attacker, @NotNull Attack attack) {
        OPEN.remove(attacker.getUUID(), attack);
        if (attacker.isRemoved() || !(attacker.level() instanceof ServerLevel level)) {
            LogUtils.debug(McMMOMod.LOGGER, "Skewer: the attacker left before the skewer fired; nothing struck");
            return 0;
        }
        final McMMOPlayer mmoPlayer = UserManager.getPlayer(attacker.getUUID());
        if (mmoPlayer == null) {
            LogUtils.debug(McMMOMod.LOGGER, "Skewer: no mcMMO profile for " + attacker.getUUID() + "; nothing struck");
            return 0;
        }
        final SkewerLine.Segment segment = SkewerLine.segment(vec(attack.eye), vec(attack.look), attack.struckBoxes,
                McMMOMod.getAdvancedConfig().getSkewerRange());
        if (segment == null) {
            return 0;
        }
        final AABB around = new AABB(point(segment.from()), point(segment.to())).inflate(attack.margin + 2.0D);
        final List<SkewerLine.Candidate<LivingEntity>> near = new ArrayList<>();
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, around, entity -> true)) {
            near.add(new SkewerLine.Candidate<>(living, living.getId(), box(living.getBoundingBox()),
                    CombatUtils.isHostileAbilityTarget(attacker, living)));
        }
        final List<LivingEntity> skewered = SkewerLine.pick(segment, near, attack.struckIds, attack.margin,
                McMMOMod.getAdvancedConfig().getSkewerMaxTargets());
        for (LivingEntity living : skewered) {
            // XP first: processCombatXP reads the pre-hit health. safeDealDamage then passes mcMMO's own seam untouched,
            // so no bonus lands twice and no second XP is paid.
            CombatUtils.processCombatXP(mmoPlayer, living, PrimarySkillType.SPEARS, attack.damage);
            CombatUtils.safeDealDamage(living, attack.damage, attacker);
        }
        return skewered.size();
    }

    private static SkewerLine.Box box(AABB box) {
        return new SkewerLine.Box(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
    }

    private static SkewerLine.Vec vec(Vec3 vec) {
        return new SkewerLine.Vec(vec.x, vec.y, vec.z);
    }

    private static Vec3 point(SkewerLine.Vec vec) {
        return new Vec3(vec.x(), vec.y(), vec.z());
    }
}
