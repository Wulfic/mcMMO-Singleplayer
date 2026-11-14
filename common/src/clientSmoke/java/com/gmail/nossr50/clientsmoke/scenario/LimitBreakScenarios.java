package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The eight Limit Breaks (TODO.md §87.E9), which ship off ({@code Skills.General.LimitBreak.AllowPVE: false}) and are
 * switched on here in memory through {@link ConfigOverrides}, as D1 did. Melee: the same full-charge hit on a fresh
 * sturdy husk at the same level with the switch off, then on; whatever else the weapon adds is in both, so the
 * difference is Limit Break alone: its rank times the swing's charge. Ranged: the seam's figure for one shot with the
 * switch on, against E8's own formula for that weapon's bonus plus the rank, unscaled. Under the unhooked control the
 * damage seam returns no figure, so every round is INCONCLUSIVE or FAILS.
 */
final class LimitBreakScenarios {

    /** A melee pair's charges are each ≥ 0.999, so up to 0.001 × the other bonuses (≤ ~15) can differ between them. */
    private static final double PAIR_TOLERANCE = 0.02D;
    private static final int TIMEOUT_TICKS = 20 * 60 * 5;
    private static final String ALLOW_PVE = "Skills.General.LimitBreak.AllowPVE";

    private LimitBreakScenarios() {
    }

    static List<Scenario> all() {
        return List.of(melee(), ranged());
    }

    private static AdvancedConfig advanced() {
        return McMMOMod.getAdvancedConfig();
    }

    /** Server thread: Limit Break switched {@code on} for the rest of the scenario (undone by the scenario reset). */
    private static void allow(boolean on) {
        ConfigOverrides.setAdvanced(ALLOW_PVE, on, () -> advanced().canApplyLimitBreakPVE() == on);
    }

    /** A melee weapon, the skill it levels, and its Limit Break. */
    private record Weapon(String name, PrimarySkillType skill, Supplier<ItemStack> held, SubSkillType limitBreak) {
    }

    private static final List<Weapon> WEAPONS = List.of(
            new Weapon("a sword", PrimarySkillType.SWORDS, () -> new ItemStack(Items.IRON_SWORD),
                    SubSkillType.SWORDS_SWORDS_LIMIT_BREAK),
            new Weapon("an axe", PrimarySkillType.AXES, () -> new ItemStack(Items.IRON_AXE),
                    SubSkillType.AXES_AXES_LIMIT_BREAK),
            new Weapon("a mace", PrimarySkillType.MACES, () -> new ItemStack(Items.MACE),
                    SubSkillType.MACES_MACES_LIMIT_BREAK),
            new Weapon("a trident swing", PrimarySkillType.TRIDENTS, () -> new ItemStack(Items.TRIDENT),
                    SubSkillType.TRIDENTS_TRIDENTS_LIMIT_BREAK),
            new Weapon("a spear", PrimarySkillType.SPEARS, () -> new ItemStack(Items.IRON_SPEAR),
                    SubSkillType.SPEARS_SPEARS_LIMIT_BREAK),
            new Weapon("a fist", PrimarySkillType.UNARMED, () -> ItemStack.EMPTY,
                    SubSkillType.UNARMED_UNARMED_LIMIT_BREAK));

    /** {@code weapon}'s skill at {@code level} with the switch {@code on}; nothing sprinting or sneaking. */
    private static Consumer<ScenarioContext> setUp(Weapon weapon, ToIntFunction<ScenarioContext> level, boolean on) {
        return ctx -> {
            ctx.setLevel(weapon.skill(), level.applyAsInt(ctx));
            ctx.player().setSprinting(false);
            allow(on);
        };
    }

    /**
     * The same hit at {@code level} (read when the round runs: the registry is built before a config loads), the
     * switch off then on; keys {@code key.off} / {@code key.on}.
     */
    private static Step pair(String what, Weapon weapon, String key, ToIntFunction<ScenarioContext> level) {
        return Step.sequence(what, List.of(
                RangedSubSkillScenarios.meleeRound(what + ", Limit Break off", key + ".off", weapon.held(),
                        setUp(weapon, level, false)),
                RangedSubSkillScenarios.meleeRound(what + ", Limit Break on", key + ".on", weapon.held(),
                        setUp(weapon, level, true))));
    }

    /** {@code limitBreak}'s rank {@code rank} unlock, read when the round runs. */
    private static ToIntFunction<ScenarioContext> unlock(SubSkillType limitBreak, int rank) {
        return ctx -> Anvils.unlockLevel(limitBreak, rank);
    }

    /** Server thread: {@code key.on} left the seam {@code rank × its charge} above {@code key.off}, on the same hit. */
    private static void scorePair(ScenarioContext ctx, String key, int rank, String name) {
        final double inOff = ctx.recallFloat(key + ".off.in");
        final double inOn = ctx.recallFloat(key + ".on.in");
        require(Math.abs(inOff - inOn) <= 1e-3D, String.format("%s: the two hits came in at %.4f and %.4f, not the "
                + "same hit", name, inOff, inOn));
        final double gain = ctx.recallFloat(key + ".on.out") - ctx.recallFloat(key + ".off.out");
        final double want = rank * ctx.recallFloat(key + ".on.charge");
        check(Math.abs(gain - want) <= PAIR_TOLERANCE, String.format("%s: Limit Break on added %.4f, expected rank %d "
                + "x the charge = %.4f", name, gain, rank, want));
        ctx.note(String.format("%s: +%.4f with Limit Break on", name, gain));
    }

    /**
     * Each of the six melee weapons at its Limit Break's top rank: on adds the rank (× the charge) over off. A sword
     * one level below rank 1: on adds nothing; at rank 1: + 1.
     */
    static Scenario melee() {
        final Weapon sword = WEAPONS.get(0);
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena", ctx -> {
            RangedSubSkillScenarios.arena(ctx, PrimarySkillType.SWORDS);
            for (Weapon weapon : WEAPONS) {
                CombatScenarios.requirePve(weapon.skill());
            }
        }));
        for (Weapon weapon : WEAPONS) {
            steps.add(pair(weapon.name() + " at the top rank", weapon, "lb." + weapon.skill() + ".top",
                    unlock(weapon.limitBreak(), weapon.limitBreak().getNumRanks())));
        }
        steps.add(pair("a sword one level below rank 1", sword, "lb.below",
                ctx -> Anvils.unlockLevel(sword.limitBreak(), 1) - 1));
        steps.add(pair("a sword at rank 1", sword, "lb.rank1", unlock(sword.limitBreak(), 1)));
        steps.add(Step.server("score", ctx -> {
            for (Weapon weapon : WEAPONS) {
                scorePair(ctx, "lb." + weapon.skill() + ".top", weapon.limitBreak().getNumRanks(),
                        weapon.name() + " at Limit Break's top rank");
            }
            scorePair(ctx, "lb.below", 0, "a sword one level below Limit Break");
            scorePair(ctx, "lb.rank1", 1, "a sword at Limit Break rank 1");
            Mobs.clearLane(ctx);
        }));
        return new Scenario("limit_break.melee", "under the control no hit leaves the seam with a figure",
                TIMEOUT_TICKS, steps);
    }

    /**
     * A full-draw arrow, a crossbow bolt and a thrown trident at each skill's Limit Break top rank, the switch on: the
     * seam's figure is that weapon's own bonus (Skill Shot / Powered Shot / Impale at that level, E8's formulas) plus
     * the rank, unscaled. One arrow with the switch off: the bonus alone, so the pairing is shown on this path too.
     */
    static Scenario ranged() {
        final SubSkillType archeryLb = SubSkillType.ARCHERY_ARCHERY_LIMIT_BREAK;
        final SubSkillType crossbowsLb = SubSkillType.CROSSBOWS_CROSSBOWS_LIMIT_BREAK;
        final SubSkillType tridentsLb = SubSkillType.TRIDENTS_TRIDENTS_LIMIT_BREAK;
        final ToIntFunction<ScenarioContext> archery = unlock(archeryLb, archeryLb.getNumRanks());
        final ToIntFunction<ScenarioContext> crossbows = unlock(crossbowsLb, crossbowsLb.getNumRanks());
        final ToIntFunction<ScenarioContext> tridents = unlock(tridentsLb, tridentsLb.getNumRanks());
        // Each weapon's own bonus at the level the round ran at (E8's formulas), read at score time.
        final Function<Double, Double> skillShot = in -> RangedSubSkillScenarios.percentBonus(in,
                Anvils.rankAt(SubSkillType.ARCHERY_SKILL_SHOT, Anvils.unlockLevel(archeryLb, archeryLb.getNumRanks())),
                advanced().getSkillShotRankDamageMultiplier(), advanced().getSkillShotDamageMax());
        final Function<Double, Double> poweredShot = in -> RangedSubSkillScenarios.percentBonus(in,
                Anvils.rankAt(SubSkillType.CROSSBOWS_POWERED_SHOT,
                        Anvils.unlockLevel(crossbowsLb, crossbowsLb.getNumRanks())),
                advanced().getPoweredShotRankDamageMultiplier(), advanced().getPoweredShotDamageMax());
        final Function<Double, Double> impale = in -> in + RangedSubSkillScenarios.impaleAt(
                Anvils.rankAt(SubSkillType.TRIDENTS_IMPALE, Anvils.unlockLevel(tridentsLb, tridentsLb.getNumRanks())));
        return new Scenario("limit_break.ranged", "under the control no shot leaves the seam with a figure",
                TIMEOUT_TICKS, List.of(
                        Step.server("the arena", ctx -> RangedSubSkillScenarios.arena(ctx, PrimarySkillType.ARCHERY)),
                        RangedSubSkillScenarios.shotRound("an arrow, Limit Break off", "lbr.arrow.off",
                                PrimarySkillType.ARCHERY, archery, RangedSubSkillScenarios.bow(),
                                ctx -> allow(false)),
                        RangedSubSkillScenarios.shotRound("an arrow, Limit Break on", "lbr.arrow.on",
                                PrimarySkillType.ARCHERY, archery, RangedSubSkillScenarios.bow(),
                                ctx -> allow(true)),
                        RangedSubSkillScenarios.shotRound("a bolt, Limit Break on", "lbr.bolt.on",
                                PrimarySkillType.CROSSBOWS, crossbows,
                                Ranged.Launcher.crossbow("a crossbow", RangedSubSkillScenarios.arrows()),
                                ctx -> allow(true)),
                        RangedSubSkillScenarios.shotRound("a thrown trident, Limit Break on", "lbr.trident.on",
                                PrimarySkillType.TRIDENTS, tridents, Ranged.Launcher.trident("a trident"),
                                ctx -> allow(true)),
                        Step.server("score", ctx -> {
                            CombatScenarios.requirePve(PrimarySkillType.CROSSBOWS);
                            CombatScenarios.requirePve(PrimarySkillType.TRIDENTS);
                            RangedSubSkillScenarios.scoreSeam(ctx, "lbr.arrow.off", skillShot,
                                    "an arrow, Limit Break off");
                            RangedSubSkillScenarios.scoreSeam(ctx, "lbr.arrow.on",
                                    in -> skillShot.apply(in) + archeryLb.getNumRanks(), "an arrow, Limit Break on");
                            RangedSubSkillScenarios.scoreSeam(ctx, "lbr.bolt.on",
                                    in -> poweredShot.apply(in) + crossbowsLb.getNumRanks(), "a bolt, Limit Break on");
                            RangedSubSkillScenarios.scoreSeam(ctx, "lbr.trident.on",
                                    in -> impale.apply(in) + tridentsLb.getNumRanks(),
                                    "a thrown trident, Limit Break on");
                            Mobs.clearLane(ctx);
                        })));
    }
}
