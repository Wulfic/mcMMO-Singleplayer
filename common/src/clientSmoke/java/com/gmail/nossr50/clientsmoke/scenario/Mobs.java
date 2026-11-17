package com.gmail.nossr50.clientsmoke.scenario;

import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The creatures the combat scenarios hit (TODO.md §87.C3), and the two rules they are scored against, restated here
 * from legacy and from advanced.yml and NOT read from mcMMO's own {@code CombatXp} / {@code MobTiers}: a scenario that
 * holds mcMMO to a figure mcMMO computed would be mcMMO grading itself.
 */
final class Mobs {

    /** Air between the player's side and the creature's near side: inside the attack range of a sword and a spear. */
    private static final double GAP = 1.5D;
    /** Every creature and dropped item this far from the arena goes before the next one is spawned. */
    private static final double CLEAR_RADIUS = 24.0D;
    /** One damage either side of a measured health loss: float subtraction can land a hair off the damage dealt. */
    private static final double LOSS_SLACK = 1.0E-4D;

    private Mobs() {
    }

    /** A vanilla entity type by its path ("zombie"), the same on every node (the constants moved class at 26.2). */
    static EntityType<?> type(String path) {
        final Identifier id = Identifier.withDefaultNamespace(path);
        return BuiltInRegistries.ENTITY_TYPE.getOptional(id)
                .orElseThrow(() -> new Verdict.Inconclusive("this Minecraft registers no " + id));
    }

    static String name(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
    }

    /**
     * Server thread: every entity type this Minecraft registers that is a living creature, bar the player, in id order.
     * Found by creating one of each, so a type added in a later Minecraft joins the sweep with no list to update.
     */
    static List<EntityType<?>> livingTypes(ScenarioContext ctx) {
        final List<EntityType<?>> living = new ArrayList<>();
        for (EntityType<?> type : Vanilla.entityTypes()) {
            if ("player".equals(name(type))) {
                continue;
            }
            final Entity probe = type.create(ctx.level(), EntitySpawnReason.NATURAL);
            if (probe instanceof LivingEntity) {
                living.add(type);
            }
            if (probe != null) {
                probe.discard();
            }
        }
        living.sort(Comparator.comparing(Mobs::name));
        return living;
    }

    /** Server thread: no creature (but the player) and no dropped item near the arena. */
    static void clear(ScenarioContext ctx) {
        final AABB box = new AABB(Vec3.atCenterOf(ctx.origin()), Vec3.atCenterOf(ctx.origin())).inflate(CLEAR_RADIUS);
        for (Entity entity : ctx.level().getEntitiesOfClass(Entity.class, box,
                entity -> entity instanceof ItemEntity || (entity instanceof LivingEntity && entity != ctx.player()))) {
            entity.discard();
        }
    }

    /**
     * Server thread: a {@code type} created with {@code reason} (which stamps mcMMO's spawn origin, §87.C3 C3-M5) and
     * without {@code finalizeSpawn} (no random armour, no baby, no jockey), standing on the arena floor in front of
     * the player, facing them, with no AI, so it neither moves nor fights back. A type that is not a living creature
     * here is a sweep skip.
     */
    static LivingEntity spawn(ScenarioContext ctx, EntityType<?> type, EntitySpawnReason reason) {
        return spawnAt(ctx, type, reason, -1.0D);
    }

    /**
     * As {@link #spawn}, with the creature's centre {@code range} blocks along +x from the player's (TODO.md §87.C4: a
     * shot's range); a negative range stands it at melee reach, {@link #GAP} from the player.
     */
    static LivingEntity spawnAt(ScenarioContext ctx, EntityType<?> type, EntitySpawnReason reason, double range) {
        final Entity entity = type.create(ctx.level(), reason);
        Verdict.testableOnlyIf(entity instanceof LivingEntity, "this world creates no living " + name(type));
        final LivingEntity living = (LivingEntity) entity;
        stand(ctx, living, range);
        Verdict.require(ctx.level().addFreshEntity(living), "the world refused to add " + name(type));
        return living;
    }

    /**
     * Server thread: {@code living}, put in the world by a route the scenario does not build itself (a command, a spawn
     * egg, a dispenser: TODO.md §87.F), stood where {@link #spawn} stands a creature it made: off any mount, no
     * passengers, no AI, at melee reach in front of the player and facing them. Its spawn origin is the route's.
     */
    static void pin(ScenarioContext ctx, LivingEntity living) {
        living.stopRiding();
        living.ejectPassengers();
        living.setDeltaMovement(Vec3.ZERO);
        stand(ctx, living, -1.0D);
    }

    /** Server thread: every creature of {@code type} within {@code radius} of the centre of {@code pos}. */
    static List<LivingEntity> near(ScenarioContext ctx, EntityType<?> type, BlockPos pos, double radius) {
        return ctx.level().getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(radius),
                entity -> entity.getType() == type);
    }

    /** No AI, and {@code range} blocks along +x from the player's centre (negative: melee reach), facing the player. */
    private static void stand(ScenarioContext ctx, LivingEntity living, double range) {
        if (living instanceof Mob mob) {
            mob.setNoAi(true);
            mob.setPersistenceRequired();
        }
        final BlockPos origin = ctx.origin();
        final double x = origin.getX() + 0.5D + (range >= 0.0D ? range
                : ctx.player().getBbWidth() / 2.0D + GAP + living.getBbWidth() / 2.0D);
        living.snapTo(x, origin.getY(), origin.getZ() + 0.5D, 90.0F, 0.0F);
    }

    /**
     * Server thread: the shooting lane ({@link Ranged#lane}) empty of creatures (but the player), dropped items and
     * projectiles, so a stray arrow from an earlier shot can neither strike nor be counted as the next one.
     */
    static void clearLane(ScenarioContext ctx) {
        clear(ctx);
        for (Entity entity : ctx.level().getEntitiesOfClass(Entity.class, Ranged.lane(ctx),
                entity -> entity instanceof ItemEntity || entity instanceof Projectile
                        || (entity instanceof LivingEntity && entity != ctx.player()))) {
            entity.discard();
        }
    }

    // --- legacy's per-hit combat XP (C3-M2), restated ---------------------------------------------------------------

    /**
     * Legacy {@code ExperienceConfig#getConfigEntityTypeString}: the type's name, each word capitalised, joined by
     * underscores ({@code wither_skeleton} -> {@code Wither_Skeleton}), the key form of experience.yml's
     * {@code Combat.Multiplier} table and advanced.yml's {@code Hunter.Tiers.Overrides}.
     */
    static String configKey(EntityType<?> type) {
        final StringBuilder key = new StringBuilder();
        for (String word : name(type).split("_")) {
            if (key.length() > 0) {
                key.append('_');
            }
            key.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return key.toString();
    }

    /**
     * Legacy {@code CombatUtils#processCombatXP}'s base for {@code target}, before its x 10: an animal's own row else
     * {@code Animals}; a monster's own row else 0; anything else its own row else 1.0, except a player-made iron golem,
     * which pays nothing.
     */
    static double legacyBase(LivingEntity target) {
        final ExperienceConfig experience = McMMOMod.getExperienceConfig();
        final String key = configKey(target.getType());
        if (target instanceof Animal) {
            return experience.getAnimalsXP(key);
        }
        if (target instanceof Monster) {
            return experience.getCombatXP(key);
        }
        if (!experience.hasCombatXP(key)) {
            return 1.0D;
        }
        if (target instanceof IronGolem golem && golem.isPlayerCreated()) {
            return 0.0D;
        }
        return experience.getCombatXP(key);
    }

    /**
     * The experience.yml multiplier for how a creature came to be, as the scenario created it, then a tamed one's
     * (C3-M5, and the owner's ruling on tamed creatures). Legacy's {@code else if} order: an origin decides first.
     */
    static double originMultiplier(EntitySpawnReason reason, LivingEntity target) {
        final ExperienceConfig experience = McMMOMod.getExperienceConfig();
        return switch (reason) {
            case SPAWNER, TRIAL_SPAWNER -> experience.getSpawnedMobXpMultiplier();
            case SPAWN_ITEM_USE, COMMAND, DISPENSER -> experience.getEggXpMultiplier();
            case STRUCTURE -> experience.getNetherPortalXpMultiplier();
            case BREEDING -> experience.getBredMobXpMultiplier();
            default -> target instanceof OwnableEntity pet && pet.getOwnerReference() != null
                    ? experience.getTamedMobXpMultiplier() : 1.0D;
        };
    }

    /**
     * The XP legacy pays {@code skill} for one hit that took {@code target} from {@code before} to {@code after} health
     * ({@code AwardCombatXpTask}: the health it lost, capped at the XP ceiling, times the base x 10 x the origin's
     * multiplier, truncated), after {@code skill}'s and the global modifier. Two figures, the loss less and more
     * {@link #LOSS_SLACK}: they differ only where the product sits on a whole number.
     */
    static float[] legacyHitXp(PrimarySkillType skill, LivingEntity target, EntitySpawnReason reason, float before,
            float after) {
        return legacyHitXp(skill, target, reason, before, after, 1.0D, 1.0D);
    }

    /**
     * As above for a shot (TODO.md §87.C4, C4-M3): legacy's {@code processCombatXP(..., multiplier)} scales the base by
     * the shot's range and draw before the truncation. The multiplier is known to lie in {@code [low, high]} (the range
     * is measured to a tolerance); the XP rises with it and with the loss, so the two ends bound every figure between.
     */
    static float[] legacyHitXp(PrimarySkillType skill, LivingEntity target, EntitySpawnReason reason, float before,
            float after, double low, double high) {
        return hitXpForBase(skill, legacyBase(target) * originMultiplier(reason, target), before, after, low, high);
    }

    /**
     * Legacy's per-hit figure for a target whose combat multiplier the caller states ({@code multiplier}, before the
     * x 10), as {@link #legacyHitXp}: for a creature no experience.yml row names (TODO.md 88.C C.6b, a modded monster).
     */
    static float[] hitXpForBase(PrimarySkillType skill, double multiplier, float before, float after, double low,
            double high) {
        final ExperienceConfig experience = McMMOMod.getExperienceConfig();
        final double base = multiplier * 10.0D;
        final double loss = (double) before - (double) after;
        return new float[] {once(skill, experience, base * low, loss - LOSS_SLACK),
                once(skill, experience, base * high, loss + LOSS_SLACK)};
    }

    private static float once(PrimarySkillType skill, ExperienceConfig experience, double base, double loss) {
        double credited = loss;
        if (experience.useCombatHPCeiling()) {
            credited = Math.min(credited, experience.getCombatHPCeiling());
        }
        if (credited <= 0.0D || base <= 0.0D) {
            return 0.0F;
        }
        return BlockSweeps.scaledXp(skill, (int) (credited * base));
    }

    /** The most one hit on {@code target} can pay {@code skill}: its whole health, under the ceiling. */
    static float mostOneHitPays(PrimarySkillType skill, LivingEntity target) {
        final ExperienceConfig experience = McMMOMod.getExperienceConfig();
        double health = target.getMaxHealth();
        if (experience.useCombatHPCeiling()) {
            health = Math.min(health, experience.getCombatHPCeiling());
        }
        return BlockSweeps.scaledXp(skill, health * Math.max(legacyBase(target), 0.0D) * 10.0D) + 1.0F;
    }

    // --- Hunter's tier (C3-M6), restated from advanced.yml's own table ----------------------------------------------

    /**
     * advanced.yml {@code Skills.Hunter.Tiers}: an override first; else T1 anything that is not a monster (T2 at 60
     * health or more), T2 a monster, T3 a monster with 30 health or 6 attack damage, T4 a monster with 150 health. The
     * health and attack are the creature's base attributes (no {@code finalizeSpawn} ran, so no random roll moved them
     * off the type's defaults).
     */
    static int hunterTier(LivingEntity victim) {
        final EntityType<?> type = victim.getType();
        final int override = McMMOMod.getAdvancedConfig().getHunterTierOverride(configKey(type));
        if (override >= 1 && override <= 4) {
            return override;
        }
        final double health = victim.getAttributeBaseValue(Attributes.MAX_HEALTH);
        final double attack = victim.getAttribute(Attributes.ATTACK_DAMAGE) == null ? 0.0D
                : victim.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
        if (type.getCategory() != MobCategory.MONSTER) {
            return health >= 60.0D ? 2 : 1;
        }
        if (health >= 150.0D) {
            return 4;
        }
        return health >= 30.0D || attack >= 6.0D ? 3 : 2;
    }

    /** What one kill of {@code victim} pays Hunter: its tier's price, after Hunter's and the global modifier. */
    static float hunterKillXp(LivingEntity victim) {
        return BlockSweeps.scaledXp(PrimarySkillType.HUNTER,
                McMMOMod.getExperienceConfig().getHunterXpForTier(hunterTier(victim)));
    }

    /**
     * Hunter's gates as the skill's design states them (C3-M6), for a creature the scenario created NATURAL and the
     * player killed: not a golem a player builds (snow, copper; iron when player-made), and not tamed.
     */
    static boolean huntersKill(LivingEntity victim) {
        final String path = name(victim.getType());
        if ("snow_golem".equals(path) || "copper_golem".equals(path)) {
            return false;
        }
        if (victim instanceof IronGolem golem && golem.isPlayerCreated()) {
            return false;
        }
        return !(victim instanceof OwnableEntity pet && pet.getOwnerReference() != null);
    }
}
