package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.configuredChance;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/**
 * The Axes sub-skills (TODO.md §87.E7a-2): Axe Mastery, Critical Strikes, Greater Impact and Armor Impact. Every number
 * is read from the loaded advanced.yml / skillranks.yml, and every damage bonus is measured as the difference to <b>the
 * same hit one level below the unlock</b>. Creatures are sturdy NoAI <b>husks</b> (100 health, fire resistance, no
 * armour points of their own): a zombie in daylight wears its helmet by {@code random.nextInt(2)} every tick instead of
 * burning ({@code Mob#burnUndead}, fire resistance or not), which smoke 1 read as a stray 0 – 1 point on the head piece;
 * a husk is not sun-sensitive. All four armour slots are emptied before each round (a natural one may spawn dressed,
 * E7a2-M8), then dressed as the round needs. Swings are the client's attack packet with a netherite axe at a full charge
 * ({@link Actions#attack}).
 *
 * <p>The axe chain draws in a fixed order (E7a2-M1): one Armor Impact draw per worn piece in {@link EquipmentSlot}
 * order, or one Greater Impact draw, then one Critical Strikes draw; Axe Mastery never draws. Rounds pin that order
 * with {@link Rolls#sequence} and read {@link Rolls#forcedDraws()} around the swing to prove it stayed aligned. Under
 * the unhooked control the damage seam is cut ({@code ControlDamageProbeMixin}): no bonus, no fling, no wear, so every
 * scenario has a half that FAILS.
 */
final class AxesSubSkillScenarios {

    private static final double TOLERANCE = 1e-3D;
    /** A velocity read is exact to this (Pummel's knockback, E6a: measured exact to 1e-4). */
    private static final double SPEED_TOLERANCE = 1e-3D;
    private static final float STURDY_HEALTH = 100.0F;
    /** Vanilla's knockback after the hit keeps half the velocity it finds (Pummel's measured shape, E6a). */
    private static final double KNOCKBACK_KEEPS = 0.5D;
    /** The Unbreaking level the Axes 1000 round's chestplate carries. */
    private static final int UNBREAKING = 3;
    /** A draw every forced roll wins: the smallest positive double (0.0 lets p = 0 succeed, §87.A). */
    private static final double WIN = Double.MIN_VALUE;
    /** A draw every roll loses. */
    private static final double LOSE = 1.0D;
    private static final int TIMEOUT_TICKS = 20 * 60 * 3;
    private static final String HIT = CombatScenarios.HIT;

    private AxesSubSkillScenarios() {
    }

    static List<Scenario> all() {
        return List.of(axeMastery(), criticalStrikes(), greaterImpact(), armorImpact());
    }

    private static AdvancedConfig advanced() {
        return McMMOMod.getAdvancedConfig();
    }

    /** A rank's unlock, read when the round runs (the registry is built before a config loads: E5a smoke 1). */
    private static int unlock(SubSkillType subSkill, int rank) {
        return Anvils.unlockLevel(subSkill, rank);
    }

    /** The highest rank of {@code subSkill} unlocked at {@code level}, from skillranks.yml. */
    private static int rankAt(SubSkillType subSkill, int level) {
        int rank = 0;
        for (int r = 1; r <= subSkill.getNumRanks(); r++) {
            if (unlock(subSkill, r) <= level) {
                rank = r;
            }
        }
        return rank;
    }

    /** The four humanoid armour slots in {@link EquipmentSlot#VALUES} order: the order Armor Impact draws in. */
    private static List<EquipmentSlot> armourSlots() {
        final List<EquipmentSlot> slots = new ArrayList<>(4);
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                slots.add(slot);
            }
        }
        require(slots.size() == 4, "this Minecraft has " + slots.size() + " humanoid armour slots, not 4");
        return slots;
    }

    /** Server thread: hostile creatures stay, gains unthrottled, every roll OFF, Limit Break off, no regeneration. */
    private static void arena(ScenarioContext ctx) {
        CombatScenarios.arena(ctx);
        ctx.server().getGameRules().set(GameRules.NATURAL_HEALTH_REGENERATION, false, ctx.server());
        CombatScenarios.requirePve(PrimarySkillType.AXES);
        require(!advanced().canApplyLimitBreakPVE(), "advanced.yml applies Limit Break to mobs: its flat bonus would "
                + "land on every hit measured here");
        Rolls.set(Rolls.Mode.OFF);
    }

    /** Server thread: the arena emptied, a natural husk at melee reach, no AI, 100 health, nothing worn. */
    private static LivingEntity sturdy(ScenarioContext ctx) {
        Mobs.clear(ctx);
        final LivingEntity living = Mobs.spawn(ctx, Mobs.type("husk"), EntitySpawnReason.NATURAL);
        if (living instanceof Mob mob) {
            mob.setNoAi(true);
            mob.setPersistenceRequired();
        }
        living.getAttribute(Attributes.MAX_HEALTH).setBaseValue(STURDY_HEALTH);
        living.setHealth(STURDY_HEALTH);
        living.getAttribute(Attributes.ARMOR).setBaseValue(0.0D);
        living.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 60, 0, false, false));
        for (EquipmentSlot slot : armourSlots()) {
            living.setItemSlot(slot, ItemStack.EMPTY);
        }
        return living;
    }

    // --- one swing ----------------------------------------------------------------------------------------------

    /**
     * A fresh sturdy husk, {@code dress} puts on what the round needs, Axes at {@code level}, a netherite axe; {@code
     * pin} pins the swing's draws; one swing at a full charge. Then: Axes did not level and was paid, no other skill
     * moved, the swing was at a full charge. Remembers {@code key.lost}, {@code key.v} (the husk's velocity in the poll
     * that read the hit), {@code key.draws}, and per armour slot {@code key.dmg.<slot>} (damage taken, -1 = nothing
     * there) and {@code key.max.<slot>}.
     */
    private static Step round(String what, String key, ToIntFunction<ScenarioContext> level,
            Consumer<ScenarioContext> pin, Dress dress) {
        final LivingEntity[] target = new LivingEntity[1];
        final int[] at = new int[1];
        final int[] draws = new int[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final float[] xp = new float[1];
        return Step.sequence(what, List.of(
                Step.server(what + ": a husk, dressed, the level, the axe", ctx -> {
                    target[0] = sturdy(ctx);
                    dress.on(ctx, target[0]);
                    at[0] = level.applyAsInt(ctx);
                    ctx.setLevel(PrimarySkillType.AXES, at[0]);
                    ctx.holdInMainHand(new ItemStack(Items.NETHERITE_AXE));
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                    xp[0] = ctx.xp(PrimarySkillType.AXES);
                    draws[0] = Rolls.forcedDraws();
                    pin.accept(ctx);
                }),
                Actions.attack(what + ": swing", HIT, ctx -> target[0]),
                Step.server(what + ": scored", ctx -> {
                    ctx.remember(key + ".draws", Rolls.forcedDraws() - draws[0]);
                    Rolls.set(Rolls.Mode.OFF);
                    final float lost = ctx.recallFloat(HIT + ".before") - ctx.recallFloat(HIT + ".after");
                    ctx.remember(key + ".lost", lost);
                    ctx.remember(key + ".v", ctx.recall(HIT + ".v", Vec3.class));
                    final StringBuilder worn = new StringBuilder();
                    for (EquipmentSlot slot : armourSlots()) {
                        final ItemStack piece = target[0].getItemBySlot(slot);
                        ctx.remember(key + ".dmg." + slot.getName(), piece.isEmpty() ? -1 : piece.getDamageValue());
                        ctx.remember(key + ".max." + slot.getName(), piece.getMaxDamage());
                        if (!piece.isEmpty()) {
                            worn.append(' ').append(slot.getName()).append(' ').append(piece.getDamageValue())
                                    .append('/').append(piece.getMaxDamage());
                        }
                    }
                    require(ctx.mmo().getAttackStrength() >= 0.999F, key + ": the swing was not at a full charge ("
                            + ctx.mmo().getAttackStrength() + ")");
                    require(ctx.skillLevel(PrimarySkillType.AXES) == at[0], key + ": Axes levelled on the hit");
                    check(ctx.xp(PrimarySkillType.AXES) > xp[0], key + ": the hit paid no Axes XP");
                    final List<String> moved = new ArrayList<>(ctx.movedSince(before));
                    moved.removeIf(line -> line.startsWith(PrimarySkillType.AXES + " "));
                    check(moved.isEmpty(), key + ": skills that must not move did: " + moved);
                    ctx.note(String.format("%s: Axes %d, the hit took %.4f, %d draws, v %s,%s", key, at[0], lost,
                            ctx.recallInt(key + ".draws"), ctx.recall(key + ".v", Vec3.class),
                            worn.length() == 0 ? " nothing worn" : worn));
                })));
    }

    /** What a round's husk wears. */
    @FunctionalInterface
    private interface Dress {
        void on(ScenarioContext ctx, LivingEntity living);
    }

    private static final Dress BARE = (ctx, living) -> {
    };

    private static final Dress IRON_HELMET = (ctx, living) -> living.setItemSlot(EquipmentSlot.HEAD,
            new ItemStack(Items.IRON_HELMET));

    private static final Dress FULL_IRON = (ctx, living) -> {
        living.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        living.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        living.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        living.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
    };

    /** A leather helmet (rank 20's wear is more than it holds), a diamond chestplate with Unbreaking III, iron below. */
    private static final Dress MIXED = (ctx, living) -> {
        living.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        final ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chest.enchant(ctx.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.UNBREAKING), UNBREAKING);
        living.setItemSlot(EquipmentSlot.CHEST, chest);
        living.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        living.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
    };

    private static final Dress TURTLE = (ctx, living) -> living.setItemSlot(EquipmentSlot.HEAD,
            new ItemStack(Items.TURTLE_HELMET));

    private static float lost(ScenarioContext ctx, String key) {
        return ctx.recallFloat(key + ".lost");
    }

    private static int draws(ScenarioContext ctx, String key) {
        return ctx.recallInt(key + ".draws");
    }

    /** Server thread: {@code key.lost} is {@code below.lost} plus {@code bonus}. */
    private static void scoreBonus(ScenarioContext ctx, String below, String key, double bonus, String name) {
        final float base = lost(ctx, below);
        final float with = lost(ctx, key);
        require(base > 0.0F, below + ": the hit one level below took nothing");
        check(Math.abs(with - (base + bonus)) <= TOLERANCE, String.format("%s: %.4f one level below, %.4f at it; "
                + "expected +%s = %.4f", name, base, with, bonus, base + bonus));
        ctx.note(String.format("%s: %.4f -> %.4f (+%s)", name, base, with, bonus));
    }

    /** Server thread: {@code key}'s draws are {@code expected}. */
    private static void scoreDraws(ScenarioContext ctx, String key, int expected) {
        check(draws(ctx, key) == expected, key + ": the swing drew " + draws(ctx, key) + " rolls, not " + expected);
    }

    // --- Axe Mastery ----------------------------------------------------------------------------------------------

    private static double masteryAt(int rank) {
        return rank * advanced().getAxeMasteryRankDamageMultiplier();
    }

    /** Rolls OFF: one level below Axe Mastery, at rank 1 and at its last rank: + rank × RankDamageMultiplier. */
    static Scenario axeMastery() {
        final SubSkillType mastery = SubSkillType.AXES_AXE_MASTERY;
        final Consumer<ScenarioContext> off = ctx -> Rolls.set(Rolls.Mode.OFF);
        return new Scenario("axes.axe_mastery", "under the control the axe hit takes the same at every level",
                TIMEOUT_TICKS, List.of(
                        Step.server("the arena", AxesSubSkillScenarios::arena),
                        round("one level below Axe Mastery", "am.below", ctx -> unlock(mastery, 1) - 1, off, BARE),
                        round("rank 1", "am.rank1", ctx -> unlock(mastery, 1), off, BARE),
                        round("the last rank", "am.last", ctx -> unlock(mastery, mastery.getNumRanks()), off, BARE),
                        Step.server("score", ctx -> {
                            require(unlock(mastery, mastery.getNumRanks()) < unlock(SubSkillType.AXES_GREATER_IMPACT, 1),
                                    "Greater Impact unlocks at or below Axe Mastery's last rank: its roll would draw");
                            scoreBonus(ctx, "am.below", "am.rank1", masteryAt(1), "Axe Mastery rank 1");
                            scoreBonus(ctx, "am.below", "am.last", masteryAt(mastery.getNumRanks()),
                                    "Axe Mastery rank " + mastery.getNumRanks());
                            Mobs.clear(ctx);
                        })));
    }

    // --- Critical Strikes -----------------------------------------------------------------------------------------

    /** One level below Greater Impact: the crit is the only draw there. */
    private static int belowGreaterImpact() {
        return unlock(SubSkillType.AXES_GREATER_IMPACT, 1) - 1;
    }

    private static double critP(int level) {
        return configuredChance(SubSkillType.AXES_CRITICAL_STRIKES, level);
    }

    /**
     * One level below Critical Strikes, rolls ON: no draw. One level below Greater Impact (the crit the only draw): a
     * draw above p takes B, a draw below p takes B × PVE_Modifier, 1 draw each.
     */
    static Scenario criticalStrikes() {
        final SubSkillType crit = SubSkillType.AXES_CRITICAL_STRIKES;
        return new Scenario("axes.critical_strikes", "under the control a won draw takes the same as a lost one",
                TIMEOUT_TICKS, List.of(
                        Step.server("the arena", AxesSubSkillScenarios::arena),
                        round("one level below Critical Strikes, rolls ON", "crit.locked", ctx -> unlock(crit, 1) - 1,
                                ctx -> Rolls.set(Rolls.Mode.ON), BARE),
                        round("a draw above p", "crit.lost", ctx -> belowGreaterImpact(),
                                ctx -> Rolls.force(critP(belowGreaterImpact()) + Rolls.BOUNDARY), BARE),
                        round("a draw below p", "crit.won", ctx -> belowGreaterImpact(),
                                ctx -> Rolls.force(critP(belowGreaterImpact()) - Rolls.BOUNDARY), BARE),
                        Step.server("score", ctx -> {
                            require(lost(ctx, "crit.locked") > 0.0F, "one level below Critical Strikes the hit took "
                                    + "nothing");
                            scoreDraws(ctx, "crit.locked", 0);
                            scoreDraws(ctx, "crit.lost", 1);
                            scoreDraws(ctx, "crit.won", 1);
                            final double modifier = advanced().getCriticalStrikesPVEModifier();
                            final float base = lost(ctx, "crit.lost");
                            require(base > 0.0F, "a lost crit's hit took nothing");
                            check(Math.abs(lost(ctx, "crit.won") - base * modifier) <= TOLERANCE, String.format(
                                    "a won crit took %.4f, expected %.4f x %s = %.4f", lost(ctx, "crit.won"), base,
                                    modifier, base * modifier));
                            ctx.note(String.format("Critical Strikes at Axes %d (p %.6f): %.4f -> %.4f",
                                    belowGreaterImpact(), critP(belowGreaterImpact()), base, lost(ctx, "crit.won")));
                            Mobs.clear(ctx);
                        })));
    }

    // --- Greater Impact -------------------------------------------------------------------------------------------

    private static double impactP() {
        return advanced().getGreaterImpactChance() / 100.0D;
    }

    /**
     * A draw Greater Impact wins and Critical Strikes loses at Greater Impact's unlock: halfway between the two chances
     * there. A won draw on the second roll then tells the two apart.
     */
    private static double between() {
        final double crit = critP(unlock(SubSkillType.AXES_GREATER_IMPACT, 1));
        require(crit < impactP(), "at Greater Impact's unlock the crit's chance " + crit + " is not below Greater "
                + "Impact's " + impactP());
        return (crit + impactP()) / 2.0D;
    }

    /** The horizontal part of {@code v}. */
    private static Vec3 flat(Vec3 v) {
        return new Vec3(v.x, 0.0D, v.z);
    }

    /**
     * One level below Greater Impact, the first draw {@link #between}: no fling (the draw is the crit's and loses), B.
     * At its unlock, first draw {@code between}: B + BonusDamage and a horizontal velocity gain of KnockbackModifier ×
     * the look × what vanilla keeps, 2 draws; first draw above p: B, no gain, 2 draws. An iron-helmeted husk at the
     * unlock and one level below, every draw won but the crit's: the same damage, no gain, 2 draws each (Armor Impact,
     * then the crit; Greater Impact never draws).
     */
    static Scenario greaterImpact() {
        final ToIntFunction<ScenarioContext> at = ctx -> unlock(SubSkillType.AXES_GREATER_IMPACT, 1);
        final ToIntFunction<ScenarioContext> below = ctx -> belowGreaterImpact();
        final Consumer<ScenarioContext> wins = ctx -> Rolls.sequence(LOSE, between());
        return new Scenario("axes.greater_impact", "under the control a won draw neither flings nor adds damage",
                TIMEOUT_TICKS, List.of(
                        Step.server("the arena", AxesSubSkillScenarios::arena),
                        round("one level below, a draw Greater Impact would win", "gi.below", below, wins, BARE),
                        round("at the unlock, the draw won", "gi.won", at, wins, BARE),
                        round("at the unlock, a draw above p", "gi.lost", at,
                                ctx -> Rolls.sequence(LOSE, impactP() + Rolls.BOUNDARY), BARE),
                        round("an iron helmet, one level below", "gi.armour.below", below,
                                ctx -> Rolls.sequence(LOSE, WIN, between()), IRON_HELMET),
                        round("an iron helmet, at the unlock", "gi.armour", at,
                                ctx -> Rolls.sequence(LOSE, WIN, between()), IRON_HELMET),
                        Step.server("score", ctx -> {
                            scoreDraws(ctx, "gi.below", 1);
                            scoreDraws(ctx, "gi.won", 2);
                            scoreDraws(ctx, "gi.lost", 2);
                            scoreDraws(ctx, "gi.armour.below", 2);
                            scoreDraws(ctx, "gi.armour", 2);
                            final Vec3 look = flat(ctx.player().getLookAngle());
                            require(look.length() > 0.5D, "the player looks nearly straight up or down (" + ctx.player()
                                    .getLookAngle() + "): a fling along it has no horizontal part to measure");
                            final Vec3 v0 = flat(ctx.recall("gi.below.v", Vec3.class));
                            final Vec3 expected = look.scale(advanced().getGreaterImpactModifier() * KNOCKBACK_KEEPS);
                            final Vec3 gain = flat(ctx.recall("gi.won.v", Vec3.class)).subtract(v0);
                            check(gain.subtract(expected).length() <= SPEED_TOLERANCE, String.format("a won Greater "
                                    + "Impact gained %s over the hit one level below, expected %s (look %s x %s x %s)",
                                    gain, expected, look, advanced().getGreaterImpactModifier(), KNOCKBACK_KEEPS));
                            check(flat(ctx.recall("gi.lost.v", Vec3.class)).subtract(v0).length() <= SPEED_TOLERANCE,
                                    "a lost Greater Impact moved the husk " + ctx.recall("gi.lost.v", Vec3.class)
                                            + ", vanilla alone " + v0);
                            scoreBonus(ctx, "gi.below", "gi.won", advanced().getGreaterImpactBonusDamage(),
                                    "Greater Impact");
                            scoreBonus(ctx, "gi.below", "gi.lost", 0.0D, "a lost Greater Impact");
                            scoreBonus(ctx, "gi.armour.below", "gi.armour", 0.0D, "Greater Impact on an armoured "
                                    + "husk");
                            check(flat(ctx.recall("gi.armour.v", Vec3.class)).subtract(
                                    flat(ctx.recall("gi.armour.below.v", Vec3.class))).length() <= SPEED_TOLERANCE,
                                    "Greater Impact flung an armoured husk: " + ctx.recall("gi.armour.v", Vec3.class)
                                            + " against " + ctx.recall("gi.armour.below.v", Vec3.class));
                            ctx.note(String.format("Greater Impact: v %s -> %s (gain %s)", v0,
                                    flat(ctx.recall("gi.won.v", Vec3.class)), gain));
                            Mobs.clear(ctx);
                        })));
    }

    // --- Armor Impact ---------------------------------------------------------------------------------------------

    /** The durability one won roll takes, restated (E7a2-M4): {@code (int) min(perRank × rank × (0.6 + 0.4 / (U + 1)), max)}. */
    private static int wear(int rank, int unbreaking, int max) {
        return (int) Math.min(advanced().getImpactDurabilityDamageMultiplier() * rank
                * (0.6D + 0.4D / (unbreaking + 1)), max);
    }

    private static int damageOf(ScenarioContext ctx, String key, EquipmentSlot slot) {
        return ctx.recallInt(key + ".dmg." + slot.getName());
    }

    /**
     * Server thread: each piece {@code key}'s husk wore took what its twin in {@code locked} took (vanilla's own wear),
     * plus {@code wear} for every slot in {@code won}, capped at the piece's max, and is still worn.
     */
    private static void scoreWear(ScenarioContext ctx, String locked, String key, Map<EquipmentSlot, Integer> won,
            String name) {
        final List<String> seen = new ArrayList<>();
        for (EquipmentSlot slot : armourSlots()) {
            final int vanilla = damageOf(ctx, locked, slot);
            final int now = damageOf(ctx, key, slot);
            if (vanilla < 0) {
                check(now < 0, name + ": the " + slot.getName() + " slot holds something its twin did not wear");
                continue;
            }
            // Vanilla never wears a mob's armour on a hit: LivingEntity#hurtArmor is empty and no Mob overrides it
            // (26.3 source, E7a-2 smoke 1). A twin that wore anything means something else touched the piece.
            check(vanilla == 0, name + ": the " + slot.getName() + " piece's twin, below the unlock, took " + vanilla);
            check(now >= 0, name + ": the " + slot.getName() + " piece is gone (broken?)");
            final int max = ctx.recallInt(key + ".max." + slot.getName());
            final int expected = Math.min(vanilla + won.getOrDefault(slot, 0), max);
            seen.add(slot.getName() + " " + vanilla + "->" + now + " (expected " + expected + ")");
            check(now == expected, String.format("%s: the %s piece has taken %d, expected %d (vanilla's %d + %d, max "
                    + "%d)", name, slot.getName(), now, expected, vanilla, won.getOrDefault(slot, 0), max));
        }
        ctx.note(name + ": " + seen);
    }

    /**
     * Four iron pieces: one level below Armor Impact, rolls ON, each piece takes vanilla's wear alone (its twin). At rank
     * 1, draws won / lost / won / lost in slot order then the crit's lost: the 1st and 3rd take the restated wear on top,
     * 5 draws. At the last rank, a leather helmet, a diamond chestplate with Unbreaking III and iron below, all won: the
     * helmet sits at its max and is still worn, the chestplate takes the Unbreaking-reduced wear. A turtle shell alone
     * at Greater Impact's unlock (owner ruling 29), every draw won but the crit's: worn by Armor Impact, not flung.
     */
    static Scenario armorImpact() {
        final SubSkillType impact = SubSkillType.AXES_ARMOR_IMPACT;
        final ToIntFunction<ScenarioContext> locked = ctx -> unlock(impact, 1) - 1;
        final ToIntFunction<ScenarioContext> last = ctx -> unlock(impact, impact.getNumRanks());
        final ToIntFunction<ScenarioContext> turtleAt = ctx -> unlock(SubSkillType.AXES_GREATER_IMPACT, 1);
        final Consumer<ScenarioContext> on = ctx -> Rolls.set(Rolls.Mode.ON);
        return new Scenario("axes.armor_impact", "under the control no piece takes more than vanilla's wear",
                TIMEOUT_TICKS, List.of(
                        Step.server("the arena", AxesSubSkillScenarios::arena),
                        round("four iron pieces, one level below, rolls ON", "ai.locked", locked, on, FULL_IRON),
                        round("four iron pieces, rank 1, won / lost / won / lost", "ai.rank1",
                                ctx -> unlock(impact, 1), ctx -> Rolls.sequence(LOSE, WIN, LOSE, WIN, LOSE), FULL_IRON),
                        round("mixed pieces, one level below, rolls ON", "ai.mixed.locked", locked, on, MIXED),
                        round("mixed pieces, the last rank, all won", "ai.last", last,
                                ctx -> Rolls.sequence(LOSE, WIN, WIN, WIN, WIN), MIXED),
                        round("a turtle shell, one level below, rolls ON", "ai.turtle.locked", locked, on, TURTLE),
                        round("a turtle shell, at Greater Impact's unlock, won", "ai.turtle", turtleAt,
                                ctx -> Rolls.sequence(LOSE, WIN), TURTLE),
                        Step.server("score", ctx -> {
                            // ai.locked is the baseline (vanilla's wear alone); its draws are critical_strikes' to
                            // count, so a crit that ignores its unlock fails there and only there.
                            scoreDraws(ctx, "ai.rank1", 5);
                            scoreDraws(ctx, "ai.last", 5);
                            scoreDraws(ctx, "ai.turtle", 2);
                            final List<EquipmentSlot> slots = armourSlots();
                            final Map<EquipmentSlot, Integer> rank1 = new EnumMap<>(EquipmentSlot.class);
                            rank1.put(slots.get(0), wear(1, 0, ctx.recallInt("ai.rank1.max." + slots.get(0).getName())));
                            rank1.put(slots.get(2), wear(1, 0, ctx.recallInt("ai.rank1.max." + slots.get(2).getName())));
                            scoreWear(ctx, "ai.locked", "ai.rank1", rank1, "rank 1, won / lost / won / lost");

                            final int top = impact.getNumRanks();
                            final Map<EquipmentSlot, Integer> all = new EnumMap<>(EquipmentSlot.class);
                            for (EquipmentSlot slot : slots) {
                                all.put(slot, wear(top, slot == EquipmentSlot.CHEST ? UNBREAKING : 0,
                                        ctx.recallInt("ai.last.max." + slot.getName())));
                            }
                            require(all.get(EquipmentSlot.HEAD) >= ctx.recallInt("ai.last.max.head"), "rank " + top
                                    + "'s wear " + all.get(EquipmentSlot.HEAD) + " no longer fills a leather helmet");
                            scoreWear(ctx, "ai.mixed.locked", "ai.last", all, "rank " + top + ", all won");

                            final int turtleRank = rankAt(impact, turtleAt.applyAsInt(ctx));
                            final Map<EquipmentSlot, Integer> turtle = new EnumMap<>(EquipmentSlot.class);
                            turtle.put(EquipmentSlot.HEAD, wear(turtleRank, 0, ctx.recallInt("ai.turtle.max.head")));
                            scoreWear(ctx, "ai.turtle.locked", "ai.turtle", turtle, "a turtle shell, rank " + turtleRank);
                            check(flat(ctx.recall("ai.turtle.v", Vec3.class)).subtract(flat(ctx.recall(
                                    "ai.turtle.locked.v", Vec3.class))).length() <= SPEED_TOLERANCE, "Greater Impact "
                                    + "flung a husk in a turtle shell: " + ctx.recall("ai.turtle.v", Vec3.class)
                                    + " against " + ctx.recall("ai.turtle.locked.v", Vec3.class));
                            Mobs.clear(ctx);
                        })));
    }
}
