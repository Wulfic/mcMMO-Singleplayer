package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.datatypes.skills.SuperAbilityType;
import com.gmail.nossr50.datatypes.skills.ToolType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.MetadataStore;
import com.gmail.nossr50.runnables.skills.RuptureTask;
import com.gmail.nossr50.util.skills.RankUtils;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/**
 * 87.D2 (TODO.md §87.D2): the three combat super abilities. A readied sword / axe / empty hand turns its ability on by
 * hitting a creature (D2-M1). Serrated Strikes and Skull Splitter then strike up to the weapon's tier of creatures near
 * the one hit, each for the hit's unboosted damage divided by advanced.yml's modifier (D2-M2, D2-M3); Berserk adds half
 * again to a punch (D2-M4). Every creature has no AI, no armour (so a hit deals the attack's own damage), 100 health (no
 * kill, so no Hunter) and fire resistance. The others stand 1.0 - 2.5 blocks from the struck one's box: inside the AoE,
 * outside vanilla's sword sweep (D2-M5). Rolls OFF unless a step forces them ON. Each scenario's first claim about mcMMO
 * is a FAIL, so none passes under the unhooked control. Each ends with {@link Abilities#settle}.
 */
final class CombatAbilityScenarios {

    private static final SuperAbilityType SERRATED = SuperAbilityType.SERRATED_STRIKES;
    private static final SuperAbilityType SKULL = SuperAbilityType.SKULL_SPLITTER;
    private static final SuperAbilityType BERSERK = SuperAbilityType.BERSERK;
    /** Air between the struck creature's box and each other's: over the sweep's 1.0, under the AoE's 2.5 (D2-M5). */
    private static final double AOE_GAP = 1.7D;
    /** Where the others stand around the struck one, as multiples of the centre distance; never toward the player. */
    private static final double[][] RING = {{1.0D, 0.0D}, {0.0D, 1.0D}, {0.0D, -1.0D}, {1.0D, 1.0D}, {1.0D, -1.0D},
            {1.0D, 0.5D}, {1.0D, -0.5D}};
    /** The main scenarios' others: fewer than a netherite weapon's 5, so every one of them must be struck. */
    private static final int FEW = 3;
    /** The tier sweeps' others: more than the highest tier, so the cap shows. */
    private static final int MANY = RING.length;
    private static final float STURDY_HEALTH = 100.0F;
    private static final double DAMAGE_TOLERANCE = 1.0E-3D;
    /** A tier sweep: one activation per weapon, each a ready, a swing, the ability's length and the lower task. */
    private static final int TIERS_TIMEOUT_TICKS = 20 * 60 * 5;
    private static final String HIT = CombatScenarios.HIT;

    private CombatAbilityScenarios() {
    }

    static List<Scenario> all() {
        return List.of(serratedStrikes(), serratedStrikesTiers(), skullSplitter(), skullSplitterTiers(),
                berserkDamage(), shockwave(), skewer());
    }

    // --- the arena ------------------------------------------------------------------------------------------------

    /** A grass block of the floor, beside the player: a sword, an axe and an empty hand ready on it and do nothing. */
    private static BlockPos ground(ScenarioContext ctx) {
        return ctx.at(1, -1, 1);
    }

    /** Server thread: no AI, no armour, 100 health, fire resistance. */
    private static LivingEntity sturdy(LivingEntity living) {
        if (living instanceof Mob mob) {
            mob.setNoAi(true);
            mob.setPersistenceRequired();
        }
        require(living.getAttribute(Attributes.MAX_HEALTH) != null, Mobs.name(living.getType()) + " has no health");
        living.getAttribute(Attributes.MAX_HEALTH).setBaseValue(STURDY_HEALTH);
        living.setHealth(STURDY_HEALTH);
        if (living.getAttribute(Attributes.ARMOR) != null) {
            living.getAttribute(Attributes.ARMOR).setBaseValue(0.0D);
        }
        living.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 60, 0, false, false));
        return living;
    }

    /** Server thread: a natural {@code type} standing at {@code ring} around {@code struck}, {@link #AOE_GAP} apart. */
    private static LivingEntity around(ScenarioContext ctx, LivingEntity struck, EntityType<?> type, double[] ring) {
        return around(ctx, struck, type, ring, AOE_GAP);
    }

    /** As above, with {@code gap} blocks of air between the two boxes along {@code ring}'s main axis. */
    private static LivingEntity around(ScenarioContext ctx, LivingEntity struck, EntityType<?> type, double[] ring,
            double gap) {
        final Entity entity = type.create(ctx.level(), EntitySpawnReason.NATURAL);
        require(entity instanceof LivingEntity, "this world creates no living " + Mobs.name(type));
        final LivingEntity living = (LivingEntity) entity;
        final double apart = struck.getBbWidth() / 2.0D + gap + living.getBbWidth() / 2.0D;
        living.snapTo(struck.getX() + ring[0] * apart, struck.getY(), struck.getZ() + ring[1] * apart, 90.0F, 0.0F);
        require(ctx.level().addFreshEntity(living), "the world refused to add " + Mobs.name(type));
        return sturdy(living);
    }

    /** One swing's creatures: the one struck, the others around it, and the player's own wolf (or none). */
    private record Ring(LivingEntity struck, List<LivingEntity> others, @Nullable Wolf pet) {
    }

    /** Server thread: the arena emptied, a struck zombie at melee reach and {@code count} zombies (+ a pet) around it. */
    private static Ring ring(ScenarioContext ctx, int count, boolean pet) {
        Mobs.clear(ctx);
        final LivingEntity struck = sturdy(Mobs.spawn(ctx, Mobs.type("zombie"), EntitySpawnReason.NATURAL));
        final List<LivingEntity> others = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            others.add(around(ctx, struck, Mobs.type("zombie"), RING[i]));
        }
        Wolf wolf = null;
        if (pet) {
            final LivingEntity living = around(ctx, struck, Mobs.type("wolf"), RING[count]);
            require(living instanceof Wolf, "a wolf is not a Wolf here");
            wolf = (Wolf) living;
            wolf.tame(ctx.player());
            require(wolf.isOwnedBy(ctx.player()), "the wolf did not take the player as its owner");
            // Taming sets a wolf's health (vanilla's side effects); sturdy again after it.
            sturdy(wolf);
        }
        return new Ring(struck, others, wolf);
    }

    /** Health each of {@code others} lost, in order. */
    private static List<Float> losses(List<LivingEntity> others) {
        final List<Float> lost = new ArrayList<>();
        for (LivingEntity other : others) {
            lost.add(STURDY_HEALTH - other.getHealth());
        }
        return lost;
    }

    /**
     * Server thread, after the swing: what each struck other must have lost, restated (D2-M2): the attack's damage (the
     * player's {@code ATTACK_DAMAGE}: vanilla's figure for a full-charge hit on an unarmoured creature, before any of
     * mcMMO's bonuses) divided by advanced.yml's modifier, times the swing's charge for Skull Splitter, never under 1.
     */
    private static double cleave(ScenarioContext ctx, SuperAbilityType ability) {
        final double attack = ctx.player().getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (ability == SERRATED) {
            return Math.max(attack / McMMOMod.getAdvancedConfig().getSerratedStrikesModifier(), 1.0D);
        }
        final double charge = ctx.mmo().getAttackStrength();
        require(charge >= 0.999D, "the swing was not at a full charge (" + charge + ")");
        return Math.max(attack / McMMOMod.getAdvancedConfig().getSkullSplitterModifier() * charge, 1.0D);
    }

    /** The skill whose ability {@code ability} is, and the tool that readies it. */
    private static PrimarySkillType skillOf(SuperAbilityType ability) {
        return ability == SERRATED ? PrimarySkillType.SWORDS
                : ability == SKULL ? PrimarySkillType.AXES : PrimarySkillType.UNARMED;
    }

    private static ToolType toolOf(SuperAbilityType ability) {
        return ability == SERRATED ? ToolType.SWORD : ability == SKULL ? ToolType.AXE : ToolType.FISTS;
    }

    /**
     * Server thread, once per scenario: hostile creatures stay, gains are not throttled, the skill at the ability's
     * unlock (or the lowest level above it where one hit of {@code weapon} on a zombie completes no level), rolls OFF.
     */
    /** Server thread: no ability on, no tool readied, no cooldown: what {@link ScenarioContext#reset} leaves. */
    private static void fresh(ScenarioContext ctx) {
        ctx.mmo().resetAbilityMode();
        for (ToolType tool : ToolType.values()) {
            ctx.mmo().setToolPreparationMode(tool, false);
        }
        ctx.mmo().resetCooldowns();
    }

    private static void setUp(ScenarioContext ctx, SuperAbilityType ability, ItemStack weapon) {
        CombatScenarios.arena(ctx);
        final PrimarySkillType skill = skillOf(ability);
        CombatScenarios.requirePve(skill);
        ctx.holdInMainHand(weapon);
        final LivingEntity probe = sturdy(Mobs.spawn(ctx, Mobs.type("zombie"), EntitySpawnReason.NATURAL));
        Abilities.levelHolding(ctx, skill, Abilities.unlock(ability), Mobs.mostOneHitPays(skill, probe));
        probe.discard();
        Rolls.set(Rolls.Mode.OFF);
    }

    /**
     * One scored swing at {@code ring}'s struck creature (the {@link Actions#attack} packet, at a full charge): the
     * skill gains legacy's figure for the health the struck one lost and nothing else moves
     * ({@link CombatScenarios#scoreHit}: the cleaved pay nothing), and the player took no damage.
     */
    private static Step scoredSwing(String what, Ring[] ring, SuperAbilityType ability) {
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final float[] health = new float[1];
        return Step.sequence(what, List.of(
                Step.server(what + ": no XP into the level, the skills and the player's health before", ctx -> {
                    // ctx.xp is the XP into the current level: an earlier swing's must not count as this one's.
                    ctx.setLevel(skillOf(ability), ctx.skillLevel(skillOf(ability)));
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                    health[0] = ctx.player().getHealth();
                }),
                Actions.attack(what + ": swing", HIT, ctx -> ring[0].struck()),
                Step.server(what + ": paid for the struck one only; the player untouched", ctx -> {
                    CombatScenarios.scoreHit(ctx, ring[0].struck(), EntitySpawnReason.NATURAL, skillOf(ability), before,
                            EnumSet.noneOf(PrimarySkillType.class));
                    check(ctx.player().getHealth() == health[0], what + ": the player went from " + health[0] + " to "
                            + ctx.player().getHealth() + " health");
                })));
    }

    /** Server: none of {@code ring}'s others (nor its pet) lost any health. */
    private static Step nobodyCleaved(String what, Ring[] ring) {
        return Step.server(what + ": nobody else struck", ctx -> {
            check(losses(ring[0].others()).stream().allMatch(lost -> lost == 0.0F), what + ": the others lost "
                    + losses(ring[0].others()));
            if (ring[0].pet() != null) {
                check(ring[0].pet().getHealth() == STURDY_HEALTH, what + ": the player's own wolf lost "
                        + (STURDY_HEALTH - ring[0].pet().getHealth()));
            }
        });
    }

    /**
     * Server: {@code ability} is on, exactly {@code count} of the others lost the restated cleave and the rest nothing,
     * and the player's own wolf nothing.
     */
    private static void cleaved(ScenarioContext ctx, String what, Ring ring, SuperAbilityType ability, int count) {
        check(ctx.mmo().getAbilityMode(ability), what + ": the readied swing did not turn " + ability + " on");
        final double expected = cleave(ctx, ability);
        final List<Float> lost = losses(ring.others());
        int struck = 0;
        for (float one : lost) {
            if (one != 0.0F) {
                struck++;
                check(Math.abs(one - expected) <= DAMAGE_TOLERANCE, what + ": a creature struck by " + ability + " lost "
                        + one + ", not the restated " + expected + " (all: " + lost + ")");
            }
        }
        check(struck == count, what + ": " + ability + " struck " + struck + " of the " + lost.size()
                + " creatures around the one hit, not " + count + " (" + lost + ", each should lose " + expected + ")");
        if (ring.pet() != null) {
            check(ring.pet().getHealth() == STURDY_HEALTH, what + ": " + ability + " struck the player's own wolf ("
                    + (STURDY_HEALTH - ring.pet().getHealth()) + ")");
        }
        ctx.note(what + ": " + struck + " struck, " + expected + " each");
    }

    // --- Serrated Strikes and Skull Splitter ----------------------------------------------------------------------

    /**
     * (1) Not readied: a netherite swing at a zombie with three zombies and the player's own wolf around it cleaves
     * nobody, and pays only the struck one's figure. (2) Readied on the floor, the same swing turns the ability on and
     * strikes all three for the restated cleave, never the wolf, and still pays only the struck one. For Serrated
     * Strikes, (3) rolls ON, readied again: each of the three carries a Rupture, the wolf none.
     */
    private static Scenario cleaver(String id, SuperAbilityType ability, Supplier<ItemStack> weapon) {
        final Ring[] ring = new Ring[1];
        final List<Step> steps = new ArrayList<>(List.of(
                Step.server("set up: the arena, the weapon, the level", ctx -> setUp(ctx, ability, weapon.get())),
                Step.server("(1) a struck zombie, three around it, the player's own wolf", ctx -> ring[0] =
                        ring(ctx, FEW, true)),
                scoredSwing("(1) not readied", ring, ability),
                Step.server("(1) nothing on", ctx -> check(!ctx.mmo().getAbilityMode(ability), "(1) a swing with no "
                        + "ready turned " + ability + " on")),
                nobodyCleaved("(1) not readied", ring),
                Step.server("(2) the same again, fresh", ctx -> ring[0] = ring(ctx, FEW, true)),
                Abilities.readies("(2) ready the " + toolOf(ability) + " on the floor", CombatAbilityScenarios::ground,
                        Direction.UP, toolOf(ability)),
                scoredSwing("(2) readied", ring, ability),
                Step.server("(2) on, all three struck, the wolf not", ctx -> cleaved(ctx, "(2)", ring[0], ability,
                        FEW)),
                Step.server("(2) no Rupture with rolls OFF", ctx -> {
                    for (LivingEntity other : ring[0].others()) {
                        check(MetadataStore.get(other, RuptureTask.RUPTURE_KEY) == null, "(2) a creature "
                                + ability + " struck bleeds with every roll OFF");
                    }
                }),
                Abilities.ends(ability)));
        if (ability == SERRATED) {
            steps.addAll(List.of(
                    Abilities.cooldownPassed(ability),
                    Abilities.settle(),
                    Step.server("(3) rolls ON, Rupture unlocked, fresh creatures", ctx -> {
                        final int rupture = RankUtils.getRankUnlockLevel(SubSkillType.SWORDS_RUPTURE, 1);
                        require(rupture >= 0, "Rupture has no rank 1 in skillranks.yml");
                        if (ctx.skillLevel(PrimarySkillType.SWORDS) < rupture) {
                            ctx.setLevel(PrimarySkillType.SWORDS, rupture);
                        }
                        ring[0] = ring(ctx, FEW, true);
                        Rolls.set(Rolls.Mode.ON);
                    }),
                    Abilities.readies("(3) ready the sword again", CombatAbilityScenarios::ground, Direction.UP,
                            ToolType.SWORD),
                    Actions.attack("(3) swing", HIT, ctx -> ring[0].struck()),
                    Step.server("(3) every one struck bleeds, the wolf does not", ctx -> {
                        Rolls.set(Rolls.Mode.NATURAL);
                        check(ctx.mmo().getAbilityMode(SERRATED), "(3) the readied swing did not turn Serrated "
                                + "Strikes on");
                        int bleeding = 0;
                        for (LivingEntity other : ring[0].others()) {
                            if (MetadataStore.get(other, RuptureTask.RUPTURE_KEY) != null) {
                                bleeding++;
                            }
                        }
                        check(bleeding == FEW, "(3) with every roll ON, " + bleeding + " of the " + FEW + " creatures "
                                + "Serrated Strikes struck bleed, not all of them");
                        check(MetadataStore.get(ring[0].pet(), RuptureTask.RUPTURE_KEY) == null, "(3) the player's "
                                + "own wolf bleeds");
                        Mobs.clear(ctx);
                    }),
                    Abilities.ends(ability)));
        }
        steps.add(Abilities.settle());
        return new Scenario(id, "the unhooked control: a swing nobody hooks pays nothing and turns nothing on", steps);
    }

    static Scenario serratedStrikes() {
        return cleaver("swords.serrated_strikes", SERRATED, () -> new ItemStack(Items.NETHERITE_SWORD));
    }

    static Scenario skullSplitter() {
        return cleaver("axes.skull_splitter", SKULL, () -> new ItemStack(Items.NETHERITE_AXE));
    }

    // --- how many, per material ------------------------------------------------------------------------------------

    /**
     * D2-M3 restated: how many creatures a weapon of each material cleaves (legacy's ladder; copper = stone, owner ruling
     * 14). By the item's own path, so a material Minecraft adds has no row here and FAILs: it must be ruled, never
     * defaulted.
     */
    static int restatedTier(Item item, String kind) {
        final String path = BuiltInRegistries.ITEM.getKey(item).getPath();
        check(path.endsWith(kind), path + " is tagged as a " + kind.substring(1) + " but is not named like one");
        return switch (path.substring(0, path.length() - kind.length())) {
            case "wooden", "golden" -> 1;
            case "stone", "copper" -> 2;
            case "iron" -> 3;
            case "diamond" -> 4;
            case "netherite" -> 5;
            default -> {
                check(false, path + ": a material with no ruled cleave count (TODO.md §87.D2, D2-M3)");
                yield 0;
            }
        };
    }

    /** Every item this Minecraft tags {@code tag}: the weapons the sweep tries. */
    private static List<Item> tagged(TagKey<Item> tag) {
        final List<Item> items = new ArrayList<>();
        for (Item item : Vanilla.items()) {
            if (new ItemStack(item).is(tag)) {
                items.add(item);
            }
        }
        return items;
    }

    /**
     * Every sword (axe) this Minecraft tags, one activation each: a struck zombie with seven around it, and exactly the
     * restated count of them struck for the restated cleave. Seven is over the highest tier, so the cap shows.
     */
    private static Scenario tiers(String id, SuperAbilityType ability, TagKey<Item> tag, String kind) {
        final Ring[] ring = new Ring[1];
        return new Scenario(id, "the unhooked control: no ready, so nothing turns on", TIERS_TIMEOUT_TICKS, List.of(
                Step.server("set up: the arena, the level", ctx -> setUp(ctx, ability, new ItemStack(Items.STICK))),
                Step.each(kind.substring(1), ctx -> {
                    final List<Item> items = tagged(tag);
                    require(items.size() >= 7, "only " + items.size() + " items are tagged " + tag.location());
                    return items;
                }, item -> BuiltInRegistries.ITEM.getKey(item).getPath(), item -> tierActivation(
                        BuiltInRegistries.ITEM.getKey(item).getPath(), ability, ctx -> new ItemStack(item),
                        ctx -> restatedTier(item, kind), ring)),
                Abilities.settle()));
    }

    /**
     * One activation of {@code ability} with {@code weapon}: ready it, swing at a struck zombie with seven around it,
     * and exactly {@code count} of them struck for the restated cleave. Both are read when the steps run.
     */
    private static Step tierActivation(String name, SuperAbilityType ability,
            Function<ScenarioContext, ItemStack> weapon, ToIntFunction<ScenarioContext> count, Ring[] ring) {
        return Step.sequence(name, List.of(
                Step.server(name + ": in hand, a struck zombie and seven around it", ctx -> {
                    // A material that failed never reached its cooldownPassed: without this, every material after
                    // the first red reads "did not ready" and goes unmeasured (§87.D2).
                    fresh(ctx);
                    ctx.holdInMainHand(weapon.apply(ctx));
                    ring[0] = ring(ctx, MANY, false);
                }),
                Abilities.readies(name + ": ready", CombatAbilityScenarios::ground, Direction.UP, toolOf(ability)),
                Actions.attack(name + ": swing", HIT, ctx -> ring[0].struck()),
                Step.server(name + ": the restated count struck", ctx -> cleaved(ctx, name, ring[0], ability,
                        count.applyAsInt(ctx))),
                Abilities.ends(ability),
                Abilities.cooldownPassed(ability),
                Abilities.settle()));
    }

    /**
     * Serrated Strikes with one weapon the vanilla sweep does not hold (TODO.md 88.C C.6b, {@code compat.weapon_tier}):
     * the same activation, {@code count} stated by the caller.
     */
    static Scenario serratedStrikesWith(String id, String converse, Function<ScenarioContext, ItemStack> weapon,
            ToIntFunction<ScenarioContext> count) {
        final Ring[] ring = new Ring[1];
        return new Scenario(id, converse, TIERS_TIMEOUT_TICKS, List.of(
                Step.server("set up: the arena, the level", ctx -> setUp(ctx, SERRATED, new ItemStack(Items.STICK))),
                tierActivation("the weapon", SERRATED, weapon, count, ring),
                Abilities.settle()));
    }

    static Scenario serratedStrikesTiers() {
        return tiers("swords.serrated_strikes.tiers", SERRATED, ItemTags.SWORDS, "_sword");
    }

    static Scenario skullSplitterTiers() {
        return tiers("axes.skull_splitter.tiers", SKULL, ItemTags.AXES, "_axe");
    }

    // --- Berserk's damage ------------------------------------------------------------------------------------------

    /**
     * D2-M4: bare-fisted at Berserk's unlock, with Limit Break off. (1) Not readied, a punch loses {@code d0}. (2)
     * Readied on the floor, a punch turns Berserk on and that punch loses 1.5 x {@code d0} (the activating punch is
     * itself buffed, legacy's order). (3) After it ends, a punch loses {@code d0} again. Unarmed pays legacy's figure for
     * each.
     */
    static Scenario berserkDamage() {
        final Ring[] ring = new Ring[1];
        final float[] plain = new float[1];
        return new Scenario("unarmed.berserk.damage", "the unhooked control: a punch nobody hooks pays nothing", List.of(
                Step.server("set up: the arena, empty hands, the level, Limit Break off", ctx -> {
                    setUp(ctx, BERSERK, ItemStack.EMPTY);
                    require(!McMMOMod.getAdvancedConfig().canApplyLimitBreakPVE(), "advanced.yml applies Limit Break "
                            + "to mobs: its flat bonus lands after Berserk's, so the 1.5 ratio is not the restatement");
                    require(ctx.mainHand().isEmpty(), "the main hand is not empty");
                    ring[0] = ring(ctx, 0, false);
                }),
                scoredSwing("(1) not readied", ring, BERSERK),
                Step.server("(1) d0", ctx -> {
                    check(!ctx.mmo().getAbilityMode(BERSERK), "(1) a punch with no ready turned Berserk on");
                    plain[0] = ctx.recallFloat(HIT + ".before") - ctx.recallFloat(HIT + ".after");
                    require(plain[0] > 0.0F, "(1) the punch landed no damage");
                    ring[0] = ring(ctx, 0, false);
                }),
                Abilities.readies("(2) ready the fists on the floor", CombatAbilityScenarios::ground, Direction.UP,
                        ToolType.FISTS),
                scoredSwing("(2) readied", ring, BERSERK),
                Step.server("(2) on, and that punch took half again", ctx -> {
                    check(ctx.mmo().getAbilityMode(BERSERK), "(2) the readied punch did not turn Berserk on");
                    final float lost = ctx.recallFloat(HIT + ".before") - ctx.recallFloat(HIT + ".after");
                    check(Math.abs(lost - 1.5F * plain[0]) <= DAMAGE_TOLERANCE, "(2) the punch that turned Berserk on "
                            + "took " + lost + ", not 1.5 x " + plain[0]);
                    ctx.note("punch " + plain[0] + ", under Berserk " + lost);
                }),
                Abilities.ends(BERSERK),
                Step.server("(3) a fresh zombie", ctx -> ring[0] = ring(ctx, 0, false)),
                scoredSwing("(3) after it ended", ring, BERSERK),
                Step.server("(3) d0 again", ctx -> {
                    final float lost = ctx.recallFloat(HIT + ".before") - ctx.recallFloat(HIT + ".after");
                    check(Math.abs(lost - plain[0]) <= DAMAGE_TOLERANCE, "(3) a punch after Berserk ended took " + lost
                            + ", not " + plain[0]);
                    Mobs.clear(ctx);
                }),
                Abilities.settle()));
    }

    // --- Shockwave (TODO.md 88.E E.1) ------------------------------------------------------------------------------

    private static final SuperAbilityType SHOCKWAVE = SuperAbilityType.SHOCKWAVE;
    /** Air between the struck zombie's box and the far one's: over Shockwave's shipped 3.0 radius. */
    private static final double BEYOND_GAP = 4.0D;

    /** Shockwave's arena: three zombies inside the radius, one beyond it, a cow and the player's own wolf inside it. */
    private record Wave(LivingEntity struck, List<LivingEntity> inside, LivingEntity beyond, LivingEntity cow,
            Wolf pet) {

        /** Every creature but the struck one, in a fixed order, for a loss report. */
        List<LivingEntity> others() {
            final List<LivingEntity> all = new ArrayList<>(inside);
            all.add(beyond);
            all.add(cow);
            all.add(pet);
            return all;
        }
    }

    /** Server thread: the arena emptied and {@link Wave}'s creatures placed, all sturdy, the wolf tamed. */
    private static Wave wave(ScenarioContext ctx) {
        Mobs.clear(ctx);
        final LivingEntity struck = sturdy(Mobs.spawn(ctx, Mobs.type("zombie"), EntitySpawnReason.NATURAL));
        final List<LivingEntity> inside = new ArrayList<>();
        for (int i = 0; i < FEW; i++) {
            inside.add(around(ctx, struck, Mobs.type("zombie"), RING[i]));
        }
        final LivingEntity beyond = around(ctx, struck, Mobs.type("zombie"), RING[0], BEYOND_GAP);
        final LivingEntity cow = around(ctx, struck, Mobs.type("cow"), RING[3]);
        final LivingEntity wolfLiving = around(ctx, struck, Mobs.type("wolf"), RING[4]);
        require(wolfLiving instanceof Wolf, "a wolf is not a Wolf here");
        final Wolf wolf = (Wolf) wolfLiving;
        wolf.tame(ctx.player());
        require(wolf.isOwnedBy(ctx.player()), "the wolf did not take the player as its owner");
        // Taming sets a wolf's health (vanilla's side effects); sturdy again after it.
        sturdy(wolf);
        require(McMMOMod.getAdvancedConfig().getShockwaveRadius() < BEYOND_GAP, "advanced.yml's Shockwave radius ("
                + McMMOMod.getAdvancedConfig().getShockwaveRadius() + ") reaches the zombie placed beyond it");
        return new Wave(struck, inside, beyond, cow, wolf);
    }

    /** Server thread: what the struck one lost to the swing, as {@link Actions#attack} recorded it. */
    private static float struckLoss(ScenarioContext ctx) {
        return ctx.recallFloat(HIT + ".before") - ctx.recallFloat(HIT + ".after");
    }

    /**
     * Server thread, after a swing: Maces gained legacy's per-hit figure for every creature in {@code paid} (each from
     * 100 health to what it has now) and no other skill moved; the player took no damage.
     */
    private static void scoreWave(ScenarioContext ctx, String what, List<LivingEntity> paid,
            Map<PrimarySkillType, String> before, float playerHealth) {
        final List<String> stray = new ArrayList<>();
        for (String line : ctx.movedSince(before)) {
            if (PrimarySkillType.valueOf(line.substring(0, line.indexOf(' '))) != PrimarySkillType.MACES) {
                stray.add(line);
            }
        }
        check(stray.isEmpty(), what + ": the swing moved " + stray);
        float low = 0.0F;
        float high = 0.0F;
        for (LivingEntity one : paid) {
            final float[] xp = Mobs.legacyHitXp(PrimarySkillType.MACES, one, EntitySpawnReason.NATURAL, STURDY_HEALTH,
                    one.getHealth());
            low += xp[0];
            high += xp[1];
        }
        final float gained = ctx.xp(PrimarySkillType.MACES);
        check(gained >= low - 0.001F && gained <= high + 0.001F, what + ": Maces gained " + gained + " XP; legacy's "
                + "per-hit figure for the " + paid.size() + " creature(s) struck says " + low + " to " + high);
        check(ctx.player().getHealth() == playerHealth, what + ": the player went from " + playerHealth + " to "
                + ctx.player().getHealth() + " health");
    }

    /**
     * 88.E E.1, as approved: a mace at Shockwave's unlock, rolls OFF. (1) Not readied: a hit on a zombie with three
     * zombies, a cow and the player's wolf inside the radius and a zombie beyond it strikes nobody else and pays Maces
     * for the struck one only. (2) Readied on the floor: the same hit turns Shockwave on; each zombie inside loses
     * Damage_Fraction of what the struck one lost; the zombie beyond, the cow and the wolf lose nothing; Maces is paid
     * for the struck one and each zombie inside. Every creature has 100 health, no armour and no AI: nothing dies (no
     * Hunter). Not covered here, stated in TODO.md: the smash radius (a unit test) and the knockback.
     */
    static Scenario shockwave() {
        final Wave[] wave = new Wave[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final float[] health = new float[1];
        return new Scenario("maces.shockwave", "the unhooked control: a mace hit nobody hooks pays nothing", List.of(
                Step.server("set up: the arena, a mace, the level", ctx -> {
                    CombatScenarios.arena(ctx);
                    CombatScenarios.requirePve(PrimarySkillType.MACES);
                    ctx.holdInMainHand(new ItemStack(Items.MACE));
                    final LivingEntity probe = sturdy(Mobs.spawn(ctx, Mobs.type("zombie"), EntitySpawnReason.NATURAL));
                    // The struck one and every zombie inside pay: hold that many full hits without a level-up.
                    Abilities.levelHolding(ctx, PrimarySkillType.MACES, Abilities.unlock(SHOCKWAVE),
                            Mobs.mostOneHitPays(PrimarySkillType.MACES, probe) * (FEW + 1));
                    probe.discard();
                    Rolls.set(Rolls.Mode.OFF);
                    fresh(ctx);
                    wave[0] = wave(ctx);
                }),
                waveSnapshot("(1)", before, health),
                Actions.attack("(1) not readied: swing", HIT, ctx -> wave[0].struck()),
                Step.server("(1) nothing on, nobody else struck, the struck one paid", ctx -> {
                    check(struckLoss(ctx) > 0.0F, "(1) the mace hit landed no damage");
                    scoreWave(ctx, "(1)", List.of(wave[0].struck()), before, health[0]);
                    check(!ctx.mmo().getAbilityMode(SHOCKWAVE), "(1) a hit with no ready turned Shockwave on");
                    check(losses(wave[0].others()).stream().allMatch(lost -> lost == 0.0F), "(1) creatures around "
                            + "lost " + losses(wave[0].others()));
                    wave[0] = wave(ctx);
                }),
                Abilities.readies("(2) ready the mace on the floor", CombatAbilityScenarios::ground, Direction.UP,
                        ToolType.MACES),
                waveSnapshot("(2)", before, health),
                Actions.attack("(2) readied: swing", HIT, ctx -> wave[0].struck()),
                Step.server("(2) on; inside lost the fraction; beyond, cow and wolf untouched; Maces paid", ctx -> {
                    check(ctx.mmo().getAbilityMode(SHOCKWAVE), "(2) the readied hit did not turn Shockwave on");
                    final float hit = struckLoss(ctx);
                    final double fraction = McMMOMod.getAdvancedConfig().getShockwaveDamageFraction();
                    final List<Float> inside = losses(wave[0].inside());
                    for (float lost : inside) {
                        check(Math.abs(lost - hit * fraction) <= DAMAGE_TOLERANCE, "(2) a zombie inside the radius "
                                + "lost " + lost + ", not " + fraction + " x the hit's " + hit + " (all inside: " + inside
                                + ")");
                    }
                    check(wave[0].beyond().getHealth() == STURDY_HEALTH, "(2) the zombie beyond the radius lost "
                            + (STURDY_HEALTH - wave[0].beyond().getHealth()));
                    check(wave[0].cow().getHealth() == STURDY_HEALTH, "(2) Shockwave struck a cow (lost "
                            + (STURDY_HEALTH - wave[0].cow().getHealth()) + ")");
                    check(wave[0].pet().getHealth() == STURDY_HEALTH, "(2) Shockwave struck the player's own wolf "
                            + "(lost " + (STURDY_HEALTH - wave[0].pet().getHealth()) + ")");
                    final List<LivingEntity> paid = new ArrayList<>();
                    paid.add(wave[0].struck());
                    paid.addAll(wave[0].inside());
                    scoreWave(ctx, "(2)", paid, before, health[0]);
                    ctx.note("hit " + hit + ", inside " + inside);
                    Mobs.clear(ctx);
                }),
                Abilities.ends(SHOCKWAVE),
                Abilities.settle()));
    }

    /** Server: no XP into the level, then the skills and the player's health before the swing. */
    private static Step waveSnapshot(String what, Map<PrimarySkillType, String> before, float[] health) {
        return Step.server(what + ": no XP into the level, the skills and the player's health before", ctx -> {
            ctx.setLevel(PrimarySkillType.MACES, ctx.skillLevel(PrimarySkillType.MACES));
            before.clear();
            before.putAll(ctx.skillSnapshot());
            health[0] = ctx.player().getHealth();
        });
    }

    // --- Skewer (TODO.md 88.E E.5) ---------------------------------------------------------------------------------

    private static final SuperAbilityType SKEWER = SuperAbilityType.SKEWER;
    /**
     * Where Skewer's arena stands each creature: its centre this many blocks along +x from the player's. The struck
     * zombie's box (4.3 - 4.9) is inside a spear's 2 - 4.5 reach, so the jab strikes it; every other box starts past
     * 4.625 (the reach plus the spear's 0.125 margin), so vanilla's jab reaches none of them. Skewer's line runs from
     * 4.9 to 7.9: the villager (5.1 - 5.7) and the zombies at 6.2 and 7.0 are in it, 0.2 apart; the zombie at 9.0
     * (8.7 - 9.3) is 0.675 past its end, the margin included.
     */
    private static final double SKEWER_STRUCK_AT = 4.6D;
    private static final double SKEWER_VILLAGER_AT = 5.4D;
    private static final double[] SKEWER_LINE_AT = {6.2D, 7.0D};
    private static final double SKEWER_PAST_AT = 9.0D;
    /** The level look along the arena's +x lane that every Skewer jab is made with. */
    private static final float LEVEL = 0.0F;
    /** Looking well up into the sky: the sneaking right-click that readies aims at no creature and no block. */
    private static final float SKY = -60.0F;
    /** Ticks the use key is held for the sneaking right-click: the press is what readies; the charge is let go. */
    private static final int READY_HOLD_TICKS = 3;
    /** Ticks after the jab before the score: Skewer fires at the end of the tick the jab landed in. */
    private static final int SKEWER_SETTLE_TICKS = 5;

    /** Skewer's arena: the zombie the jab strikes, the villager and zombies in the line behind it, one past its end. */
    private record Line(LivingEntity struck, LivingEntity villager, List<LivingEntity> inLine, LivingEntity past) {

        /** Every creature but the struck one, in a fixed order, for a loss report. */
        List<LivingEntity> others() {
            final List<LivingEntity> all = new ArrayList<>();
            all.add(villager);
            all.addAll(inLine);
            all.add(past);
            return all;
        }
    }

    /** Server thread: the arena emptied and {@link Line}'s creatures placed down the +x lane, all sturdy. */
    private static Line skewerLine(ScenarioContext ctx) {
        Mobs.clear(ctx);
        final LivingEntity struck = sturdy(Mobs.spawnAt(ctx, Mobs.type("zombie"), EntitySpawnReason.NATURAL,
                SKEWER_STRUCK_AT));
        final LivingEntity villager = sturdy(Mobs.spawnAt(ctx, Mobs.type("villager"), EntitySpawnReason.NATURAL,
                SKEWER_VILLAGER_AT));
        final List<LivingEntity> inLine = new ArrayList<>();
        for (double at : SKEWER_LINE_AT) {
            inLine.add(sturdy(Mobs.spawnAt(ctx, Mobs.type("zombie"), EntitySpawnReason.NATURAL, at)));
        }
        final LivingEntity past = sturdy(Mobs.spawnAt(ctx, Mobs.type("zombie"), EntitySpawnReason.NATURAL,
                SKEWER_PAST_AT));
        final double range = McMMOMod.getAdvancedConfig().getSkewerRange();
        require(struck.getBoundingBox().maxX - ctx.player().getX() + range < SKEWER_PAST_AT - 0.3D - 0.125D,
                "advanced.yml's Skewer range (" + range + ") reaches the zombie placed past the line");
        require(SKEWER_LINE_AT.length < McMMOMod.getAdvancedConfig().getSkewerMaxTargets() + 1,
                "advanced.yml's Skewer Max_Targets is below the zombies placed in the line");
        return new Line(struck, villager, inLine, past);
    }

    /**
     * Client: the look along the arena's +x lane, level, and the server shown to see it (INCONCLUSIVE when it never
     * does). A spear strikes along the look the SERVER holds, so the line is the server's to agree to.
     */
    private static Step faceTheLane(String what) {
        return Step.sequence(what, List.of(
                Step.client("look along +x, level", ctx -> Ranged.aim(ctx, LEVEL)),
                Step.untilServer("the server sees the level +x look", ctx -> {
                    Ranged.aim(ctx, LEVEL);
                    return Math.abs(Mth.wrapDegrees(ctx.player().getYRot() + 90.0F)) < 0.5F
                            && Math.abs(ctx.player().getXRot() - LEVEL) < 0.5F;
                }, 40, Verdict.Kind.INCONCLUSIVE)));
    }

    /** Server: no XP into the level and the skills, before a jab. */
    private static Step skewerSnapshot(String what, Map<PrimarySkillType, String> before) {
        return Step.server(what + ": no XP into the level, the skills", ctx -> {
            ctx.setLevel(PrimarySkillType.SPEARS, ctx.skillLevel(PrimarySkillType.SPEARS));
            before.clear();
            before.putAll(ctx.skillSnapshot());
        });
    }

    /** Server thread, after a jab: Spears gained legacy's per-hit figure for every creature in {@code paid}, nothing else. */
    private static void scoreLine(ScenarioContext ctx, String what, List<LivingEntity> paid,
            Map<PrimarySkillType, String> before) {
        final List<String> stray = new ArrayList<>();
        for (String line : ctx.movedSince(before)) {
            if (PrimarySkillType.valueOf(line.substring(0, line.indexOf(' '))) != PrimarySkillType.SPEARS) {
                stray.add(line);
            }
        }
        check(stray.isEmpty(), what + ": the jab moved " + stray);
        float low = 0.0F;
        float high = 0.0F;
        for (LivingEntity one : paid) {
            final float[] xp = Mobs.legacyHitXp(PrimarySkillType.SPEARS, one, EntitySpawnReason.NATURAL,
                    STURDY_HEALTH, one.getHealth());
            low += xp[0];
            high += xp[1];
        }
        final float gained = ctx.xp(PrimarySkillType.SPEARS);
        check(gained >= low - 0.001F && gained <= high + 0.001F, what + ": Spears gained " + gained + " XP; legacy's "
                + "per-hit figure for the " + paid.size() + " creature(s) struck says " + low + " to " + high);
    }

    /**
     * 88.E E.5, as approved (owner, session 113: the jab and the charge both pierce). An iron spear at Skewer's unlock,
     * rolls OFF, the player looking level along +x; sturdy NoAI creatures down the lane (see {@link #SKEWER_STRUCK_AT}).
     * (1) A plain jab: only the struck zombie loses health, nothing is readied or on, Spears is paid for it alone.
     * (2) Fresh creatures; a sneaking right-click aimed at the sky readies the spear; the same jab turns Skewer on; each
     * zombie in the line loses what the struck one lost; the villager in the line and the zombie past its end lose
     * nothing; Spears is paid for the three zombies. Not covered here, stated in TODO.md: the charge (it reaches the same
     * seam arm), the cap (a unit test: the line holds two zombies).
     */
    static Scenario skewer() {
        final Line[] line = new Line[1];
        final float[] plainLoss = new float[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        return new Scenario("spears.skewer", "the unhooked control: a spear jab nobody hooks pays nothing", List.of(
                Step.server("set up: the arena, a spear, the level", ctx -> {
                    CombatScenarios.arena(ctx);
                    CombatScenarios.requirePve(PrimarySkillType.SPEARS);
                    ctx.holdInMainHand(new ItemStack(Items.IRON_SPEAR));
                    final LivingEntity probe = sturdy(Mobs.spawn(ctx, Mobs.type("zombie"), EntitySpawnReason.NATURAL));
                    // The struck zombie and both in the line pay: hold that many full hits without a level-up.
                    Abilities.levelHolding(ctx, PrimarySkillType.SPEARS, Abilities.unlock(SKEWER),
                            Mobs.mostOneHitPays(PrimarySkillType.SPEARS, probe) * (SKEWER_LINE_AT.length + 1));
                    probe.discard();
                    Rolls.set(Rolls.Mode.OFF);
                    fresh(ctx);
                    line[0] = skewerLine(ctx);
                }),
                faceTheLane("(1) face the lane"),
                skewerSnapshot("(1)", before),
                Actions.attack("(1) not readied: jab", HIT, ctx -> line[0].struck()),
                Step.waitTicks(SKEWER_SETTLE_TICKS),
                Step.server("(1) nothing readied or on, nobody behind struck, the struck one paid", ctx -> {
                    plainLoss[0] = struckLoss(ctx);
                    check(plainLoss[0] > 0.0F, "(1) the jab landed no damage");
                    check(!ctx.mmo().getToolPreparationMode(ToolType.SPEARS), "(1) a plain jab readied the spear");
                    check(!ctx.mmo().getAbilityMode(SKEWER), "(1) a jab with no ready turned Skewer on");
                    check(losses(line[0].others()).stream().allMatch(lost -> lost == 0.0F), "(1) creatures behind "
                            + "lost " + losses(line[0].others()));
                    scoreLine(ctx, "(1)", List.of(line[0].struck()), before);
                    line[0] = skewerLine(ctx);
                }),
                Abilities.withShift("(2) sneaking", Ranged.holdUse("(2) a sneaking right-click with the spear",
                        ctx -> READY_HOLD_TICKS, ctx -> Ranged.aim(ctx, SKY))),
                Ranged.letGo(),
                Abilities.letGoOfShift(),
                Step.server("(2) the spear is ready, Skewer not yet on", ctx -> {
                    check(ctx.mmo().getToolPreparationMode(ToolType.SPEARS), "(2) the sneaking right-click did not "
                            + "ready the spear");
                    check(!ctx.mmo().getAbilityMode(SKEWER), "(2) readying the spear turned Skewer on before a hit");
                }),
                faceTheLane("(2) face the lane"),
                skewerSnapshot("(2)", before),
                Actions.attack("(2) readied: jab", HIT, ctx -> line[0].struck()),
                Step.waitTicks(SKEWER_SETTLE_TICKS),
                Abilities.on(SKEWER, "(2) the readied jab"),
                Step.server("(2) the line lost the hit; the villager and the zombie past it untouched; Spears paid",
                        ctx -> {
                    final float hit = struckLoss(ctx);
                    final List<Float> inLine = losses(line[0].inLine());
                    for (float lost : inLine) {
                        check(Math.abs(lost - hit) <= DAMAGE_TOLERANCE, "(2) a zombie in the line lost " + lost
                                + ", not the hit's " + hit + " (all in the line: " + inLine + ")");
                    }
                    check(line[0].villager().getHealth() == STURDY_HEALTH, "(2) Skewer struck the villager in the line "
                            + "(lost " + (STURDY_HEALTH - line[0].villager().getHealth()) + ")");
                    check(line[0].past().getHealth() == STURDY_HEALTH, "(2) the zombie past the line's end lost "
                            + (STURDY_HEALTH - line[0].past().getHealth()));
                    final List<LivingEntity> paid = new ArrayList<>();
                    paid.add(line[0].struck());
                    paid.addAll(line[0].inLine());
                    scoreLine(ctx, "(2)", paid, before);
                    ctx.note("(1) the struck zombie lost " + plainLoss[0] + "; (2) it lost " + hit + ", the line "
                            + inLine);
                    Mobs.clear(ctx);
                }),
                Abilities.ends(SKEWER),
                Abilities.settle()));
    }
}
