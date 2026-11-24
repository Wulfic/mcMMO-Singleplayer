package com.gmail.nossr50.clientsmoke.scenario;

import java.util.ArrayList;
import java.util.List;

/** Every scenario gate 15 runs, in order (TODO.md §87). */
public final class ScenarioRegistry {

    /**
     * How many scenarios a run must execute. 🔑 {@code ScenarioRegistryTest} holds {@link #all()} to it and
     * {@code scripts/client-world-check.sh --scenarios} reads it from this line, so a scenario that is dropped, or a
     * run that stops early, fails one of the two (a floor over the declared list alone is blind to a loop that never
     * ran). Change it with the list.
     */
    public static final int EXPECTED_COUNT = 237;

    private ScenarioRegistry() {
    }

    /** Built fresh per call: steps carry their own progress. */
    public static List<Scenario> all() {
        final List<Scenario> all = new ArrayList<>(MiningScenarios.all());
        all.addAll(GatheringScenarios.all());
        all.addAll(HerbalismScenarios.all());
        all.addAll(CombatScenarios.all());
        all.addAll(RangedScenarios.all());
        all.addAll(TamingScenarios.all());
        all.addAll(FishingScenarios.all());
        all.addAll(HusbandryScenarios.all());
        all.addAll(AnvilScenarios.all());
        all.addAll(KitchenScenarios.all());
        all.addAll(AlchemyScenarios.all());
        all.addAll(MovementScenarios.all());
        all.addAll(AbilityScenarios.all());
        all.addAll(CombatAbilityScenarios.all());
        all.addAll(ItemAbilityScenarios.all());
        all.addAll(BlastAndLeafScenarios.all());
        all.addAll(KitchenBonusScenarios.all());
        all.addAll(RepairAlchemyBonusScenarios.all());
        all.addAll(FishingBonusScenarios.all());
        all.addAll(DietRaiderAthleteScenarios.all());
        all.addAll(HusbandryBreedScenarios.all());
        all.addAll(HusbandryHarvestScenarios.all());
        all.addAll(FlyingSwimmingScenarios.all());
        all.addAll(LandPassiveScenarios.all());
        all.addAll(TamingCombatScenarios.all());
        all.addAll(TamingSummonScenarios.all());
        all.addAll(TamingPetScenarios.all());
        all.addAll(MeleeSubSkillScenarios.all());
        all.addAll(AxesSubSkillScenarios.all());
        all.addAll(MacesSpearsPassiveScenarios.all());
        all.addAll(RangedSubSkillScenarios.all());
        all.addAll(HerbalismSubSkillScenarios.all());
        all.addAll(LimitBreakScenarios.all());
        all.addAll(CompatScenarios.all());
        // §93 L1. Each changes the client's language; ScenarioContext.reset puts it back before the next scenario.
        all.addAll(LocaleScenarios.all());
        // 🔑 LAST: it kills the player, and a run that stops before the respawn leaves every later reset refusing.
        all.addAll(RespawnScenarios.all());
        return List.copyOf(all);
    }
}
