package com.gmail.nossr50.mc.client.settings;

import com.gmail.nossr50.config.CoreSkillsConfig;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.skills.movement.MovementXpSettings;
import com.gmail.nossr50.skills.stealth.StealthXpSettings;
import com.gmail.nossr50.util.skills.SkillTools;
import com.gmail.nossr50.util.text.StringUtils;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The curated catalogue of mcMMO config options exposed by the ModMenu config screen.
 *
 * <p>This is intentionally a hand-picked subset of the ~hundreds of keys across mcMMO's dozen YAML
 * files — the settings a singleplayer player is most likely to want to change (XP rates, ability
 * toggles/cooldowns, skill level caps, sounds), spanning {@code config.yml}, {@code experience.yml},
 * {@code advanced.yml} and {@code coreskills.yml}. Every {@link ConfigSetting#path()} here must exist
 * in the bundled default of its file with a matching type; {@code McMMOSettingsTest} asserts exactly
 * that, so a typo can never ship as a silent no-op.
 *
 * <p>The one family that is <em>not</em> hand-picked is the Skills tab: those rows are generated from
 * {@code PrimarySkillType.values()}, so a skill added later cannot ship without its master switch.
 * See the comment on that block for why the curated approach was not repeated there.
 *
 * <p>Minecraft-free by design — the Cloth Config UI reads this list, but the list itself needs no
 * game classes and is fully unit-testable.
 */
public final class McMMOSettings {

    public static final String CONFIG_YML = "config.yml";
    public static final String EXPERIENCE_YML = "experience.yml";
    public static final String ADVANCED_YML = "advanced.yml";
    public static final String CORESKILLS_YML = "coreskills.yml";

    // Category (Cloth tab) display names.
    private static final String CAT_GENERAL = "General";
    private static final String CAT_SKILLS = "Skills";
    private static final String CAT_XP = "Experience";
    private static final String CAT_XP_SKILL = "XP Multipliers";
    private static final String CAT_ABILITIES = "Abilities";
    private static final String CAT_CAPS = "Skill Level Caps";
    private static final String CAT_EXPLOITS = "Anti-Cheat";
    private static final String CAT_EFFECTS = "Effects";

    /**
     * Category → its section in {@code settings.toml} (TODO.md 85.R-am). A stable key like
     * {@link ConfigSetting#id()}: a player's values live under it, so it is never renamed when a tab's
     * display name changes. {@code SettingsIdStabilityTest} holds the committed list.
     */
    private static final Map<String, String> SECTION_IDS = Map.of(
            CAT_GENERAL, "general",
            CAT_SKILLS, "skills",
            CAT_XP, "experience",
            CAT_XP_SKILL, "xp_multipliers",
            CAT_ABILITIES, "abilities",
            CAT_CAPS, "level_caps",
            CAT_EXPLOITS, "anti_cheat",
            CAT_EFFECTS, "effects");

    /**
     * Skills that have an {@code Experience_Formula.Skill_Multiplier.<name>} key.
     *
     * <p>⚠️ <b>Child skills must never appear here</b> (Salvage, Smelting). A child earns no XP of
     * its own, so both XP paths split the gain to its parents and return before the multiplier is
     * read — a slider for one is a control that cannot do anything. The retired {@code Agility} was
     * offered exactly that way; Salvage and Smelting never were, and that asymmetry is what gave it
     * away. {@code ExperienceConfigKeyAgreementTest} now pins both directions.
     */
    private static final String[] XP_MULTIPLIER_SKILLS = {
        "Alchemy", "Archery", "Axes", "Cooking", "Crossbows", "Excavation", "Fishing",
        "Flying", "Herbalism", "Hunter", "Husbandry", "Maces", "Mining", "Parkour", "Repair",
        "Spears", "Stealth", "Swimming", "Swords", "Taming", "Tridents", "Unarmed", "Unarmored",
        "Woodcutting"
    };

    /**
     * Skills that have a {@code Skills.<name>.Level_Cap} key.
     *
     * <p>⚠️ {@code Agility} was dropped on 2026-08-17 when the skill was retired. The key is
     * derived from the enum name, so the row was offering a cap on a skill that no longer exists —
     * a control that writes to a path nothing reads, which is the exact defect
     * {@code CatalogueKeysReachCodeTest} exists to catch.
     */
    private static final String[] LEVEL_CAP_SKILLS = {
        "Alchemy", "Archery", "Axes", "Cooking", "Crossbows", "Excavation", "Fishing",
        "Flying", "Herbalism", "Hunter", "Husbandry", "Maces", "Mining", "Parkour", "Repair",
        "Salvage", "Smelting", "Spears", "Stealth", "Swimming", "Swords", "Taming", "Tridents",
        "Unarmed", "Unarmored", "Woodcutting"
    };

    /**
     * Super-abilities with an {@code Abilities.Cooldowns.<name>} key.
     *
     * <p>⚠️ <b>Must list every such key in {@code config.yml}</b>, which is what
     * {@code McMMOSettingsTest#everyCooldownKeyInConfigIsOffered} pins. A new super ability whose
     * cooldown key ships but never reaches this array simply has no slider — invisible, because the
     * catalogue's other guard only proves that declared keys <em>exist</em>, never the converse.
     * {@code Herdsmans_Call} was missed exactly that way when Husbandry landed.
     */
    private static final String[] COOLDOWN_ABILITIES = {
        "Berserk", "Blast_Mining", "Giga_Drill_Breaker", "Green_Terra", "Herdsmans_Call",
        "Second_Wind", "Serrated_Strikes", "Skull_Splitter", "Smoke_Bomb", "Super_Breaker",
        "Tree_Feller"
    };

    private static final List<ConfigSetting> ALL = buildCatalogue();

    /**
     * {@code coreskills.yml} path → the skill whose master switch lives there, for the Skills tab.
     *
     * <p>Built from the same loop that builds the rows, so the two cannot disagree — the screen asks
     * this to decide whether a row needs the version lock, and a hand-kept second copy of the mapping
     * is precisely the shape that has already shipped wrong twice here (see {@code XP_MULTIPLIER_SKILLS}).
     */
    private static final Map<String, PrimarySkillType> MASTER_SWITCH_BY_PATH = buildMasterSwitchMap();

    private McMMOSettings() {
    }

    /**
     * The skill whose master switch {@code setting} toggles, or {@code null} when the setting is not
     * a Skills-tab row at all.
     *
     * <p>Minecraft-free on purpose: the screen needs it to ask {@code SkillAvailability} about the
     * row, but the mapping itself is testable with no game bootstrap.
     */
    public static @Nullable PrimarySkillType masterSwitchSkill(@NotNull ConfigSetting setting) {
        return CORESKILLS_YML.equals(setting.file())
                ? MASTER_SWITCH_BY_PATH.get(setting.path())
                : null;
    }

    /**
     * Whether {@code setting}'s row must be rendered read-only because this Minecraft version cannot
     * furnish the skill (owner ruling S-3, 2026-08-18).
     *
     * <p>{@code SkillAvailability} force-disables such a skill whatever {@code coreskills.yml} says,
     * so an editable toggle would be a control that cannot do anything — the "lying switch" shape the
     * catalogue guards exist to catch. The caller passes the availability predicate rather than this
     * class reaching for it, which keeps the decision unit-testable and this class Minecraft-free.
     *
     * <p>⚠️ A locked row must also not be <em>written</em>. Rewriting a value the player never
     * touched, in a file they may have hand-edited, is worse than the missing control; the screen
     * gives a locked row a no-op save consumer.
     *
     * @param setting   the catalogue row being rendered
     * @param supported answers whether this Minecraft version can furnish a given skill
     * @return {@code true} only for a Skills-tab row whose skill this version cannot furnish
     */
    public static boolean isLockedByVersion(@NotNull ConfigSetting setting,
            @NotNull Predicate<PrimarySkillType> supported) {
        final PrimarySkillType skill = masterSwitchSkill(setting);
        return skill != null && !supported.test(skill);
    }

    /** The sentence appended to a locked row's tooltip, saying why it cannot be changed. */
    public static @NotNull String unsupportedNotice(@NotNull PrimarySkillType skill) {
        return "⚠ This version of Minecraft does not have the items " + displayName(skill)
                + " works on, so it stays off however this file is set. Your level is saved.";
    }

    private static @NotNull Map<String, PrimarySkillType> buildMasterSwitchMap() {
        final Map<String, PrimarySkillType> map = new LinkedHashMap<>();
        for (PrimarySkillType skill : PrimarySkillType.values()) {
            map.put(CoreSkillsConfig.enabledPath(skill), skill);
        }
        return Map.copyOf(map);
    }

    /** The {@code settings.toml} section a category's settings live in. */
    public static @NotNull String sectionId(@NotNull String category) {
        final String section = SECTION_IDS.get(category);
        if (section == null) {
            throw new IllegalArgumentException("Category '" + category + "' has no settings.toml section");
        }
        return section;
    }

    /** A skill's part of a generated setting id: the enum name, lower-case, never a display name. */
    private static @NotNull String skillId(@NotNull PrimarySkillType skill) {
        return skill.name().toLowerCase(Locale.ROOT);
    }

    /** A skill's name as the yml spells it — deliberately the config key, not a localized name. */
    private static @NotNull String displayName(@NotNull PrimarySkillType skill) {
        return StringUtils.getCapitalized(skill.toString());
    }

    /**
     * The tooltip on a Skills-tab row.
     *
     * <p>Says all three of the things a player has to know before flipping it, because none of them
     * is guessable from a toggle labelled with a skill name:
     *
     * <ol>
     *   <li><b>"Disabled" is total</b> — the six consequences move together, by design.</li>
     *   <li><b>The level is kept.</b> Without this a player reasonably fears they are deleting
     *       hundreds of levels, which is the opposite of what happens.</li>
     *   <li><b>⚠️ It applies on the next world load</b> (owner ruling S-1, 2026-08-18). This screen
     *       edits the yml on disk; nothing re-reads it mid-session. A player toggling from the pause
     *       menu and seeing XP keep arriving would otherwise file it as a bug — the same "silent
     *       no-op" that makes a dead switch worse than a missing one.</li>
     * </ol>
     *
     * <p>A child skill says so and names its parents, because "Salvage: off" while its level keeps
     * climbing from Repair and Fishing is confusing until you know a child's level is derived.
     */
    private static @NotNull String masterSwitchTooltip(@NotNull PrimarySkillType skill) {
        final StringBuilder text = new StringBuilder()
                .append("Off = this skill stops existing for you: no XP from any source, no "
                        + "sub-skill procs, no super ability, no XP bar, no /mcstats line and no "
                        + "milestone plaques. Your level and XP are kept — switching it back on "
                        + "returns you exactly where you left off, so this cannot be used to "
                        + "respec. ⚠ Takes effect on the next world load.");
        if (SkillTools.isChildSkill(skill)) {
            text.append(" ").append(displayName(skill))
                    .append(" is a child skill: its level is derived from ")
                    .append(parentNames(skill))
                    .append(" and keeps rising while it is off — what the switch stops is its "
                            + "procs and its /mcstats line.");
        }
        return text.toString();
    }

    /**
     * A child skill's parents, spelled out.
     *
     * <p>Reads {@code SkillTools}' own parent lists rather than naming Repair/Fishing/Mining here, so
     * a re-parenting (as Agility was re-parented in Pass 2) updates this tooltip from the same edit.
     *
     * <p>⚠️ The switch duplicates the <em>shape</em> of {@code SkillTools#getChildSkillParents}
     * because that method is an instance member, and this runs during the catalogue's static init —
     * constructing a {@code SkillTools} there would drag in the locale loader and the service
     * locator, which is exactly the Minecraft-free property this class is kept for. It therefore
     * copies that method's contract too, {@code throw} included: a third child skill added without
     * a branch here fails loudly the first time the catalogue is built (i.e. in every unit test),
     * rather than quietly attributing it to the wrong parents.
     */
    private static @NotNull String parentNames(@NotNull PrimarySkillType child) {
        final List<PrimarySkillType> parents = switch (child) {
            case SALVAGE -> List.copyOf(SkillTools.SALVAGE_PARENTS);
            case SMELTING -> List.copyOf(SkillTools.SMELTING_PARENTS);
            default -> throw new IllegalStateException(
                    "SkillTools calls " + child + " a child skill but this tooltip has no parents "
                            + "for it — add a branch, or the Skills tab describes it wrongly");
        };
        final List<String> names = new ArrayList<>();
        parents.forEach(parent -> names.add(displayName(parent)));
        return String.join(" and ", names);
    }

    /** The full, ordered catalogue of editable settings. */
    public static @NotNull List<ConfigSetting> all() {
        return ALL;
    }

    /** Category (tab) names in display order. */
    public static @NotNull List<String> categories() {
        final Set<String> ordered = new LinkedHashSet<>();
        for (ConfigSetting s : ALL) {
            ordered.add(s.category());
        }
        return List.copyOf(ordered);
    }

    /** The settings under one category, in catalogue order. */
    public static @NotNull List<ConfigSetting> byCategory(@NotNull String category) {
        final List<ConfigSetting> out = new ArrayList<>();
        for (ConfigSetting s : ALL) {
            if (s.category().equals(category)) {
                out.add(s);
            }
        }
        return out;
    }

    private static @NotNull List<ConfigSetting> buildCatalogue() {
        final List<ConfigSetting> list = new ArrayList<>();

        // ---- General (config.yml) --------------------------------------------------------------
        list.add(ConfigSetting.bool("general_retro_mode_enabled", CAT_GENERAL, CONFIG_YML, "General.RetroMode.Enabled", true,
                "Retro Mode (1–1000 scaling)",
                "Scales every level requirement/bonus ×10 for the classic mcMMO feel. Changing "
                        + "this on an existing world is disruptive — set it before starting a "
                        + "new world."));
        // A "Level-Up Chat Broadcasts" switch used to sit here, writing to
        // General.Level_Up_Chat_Broadcasts.Enabled -- a key with no getter anywhere in the port. The
        // whole upstream section governs which OTHER players see your level-up, so it was culled
        // from config.yml rather than wired (see the note there). Do not re-add it.
        list.add(ConfigSetting.bool("general_level_up_sounds", CAT_GENERAL, CONFIG_YML, "General.LevelUp_Sounds", true,
                "Level-Up Sounds", null));
        list.add(ConfigSetting.bool("general_show_profile_loaded", CAT_GENERAL, CONFIG_YML, "General.Show_Profile_Loaded", false,
                "Show \"Profile Loaded\" Message", null));
        list.add(ConfigSetting.integer("general_save_interval", CAT_GENERAL, CONFIG_YML, "General.Save_Interval", 10, 1, 60,
                "Autosave Interval (minutes)", null));
        list.add(ConfigSetting.integer("general_power_level_cap", CAT_GENERAL, CONFIG_YML, "General.Power_Level_Cap", 0, 0,
                100000, "Power Level Cap", "0 disables the power-level cap."));
        list.add(ConfigSetting.bool("general_milestone_advancements_enabled", CAT_GENERAL, CONFIG_YML,
                "General.Milestone_Advancements.Enabled", true, "Milestone Plaque Advancements",
                "Grant a hidden advancement at skill milestones so the Advancement Plaques mod "
                        + "shows a plaque (or, without it, a normal toast). mcMMO does not require "
                        + "the mod."));
        list.add(ConfigSetting.integer("general_milestone_advancements_level_interval", CAT_GENERAL, CONFIG_YML,
                "General.Milestone_Advancements.Level_Interval", 100, 1, 1000,
                "Milestone Level Interval",
                "A round-level plaque fires each time a skill crosses a multiple of this value."));
        list.add(ConfigSetting.decimal("sounds_master_volume", CAT_GENERAL, CONFIG_YML, "Sounds.MasterVolume", 1.0, 0.0, 1.0,
                "Master Sound Volume", "mcMMO sound volume. 1.0 = full, 0.0 = muted."));
        list.add(ConfigSetting.bool("skills_fishing_drops_enabled", CAT_GENERAL, CONFIG_YML, "Skills.Fishing.Drops_Enabled", true,
                "Fishing: Treasure Drops", null));
        list.add(ConfigSetting.bool("skills_fishing_override_vanilla_treasures", CAT_GENERAL, CONFIG_YML,
                "Skills.Fishing.Override_Vanilla_Treasures", true,
                "Fishing: Override Vanilla Loot", null));
        list.add(ConfigSetting.bool("skills_herbalism_prevent_afk_leveling", CAT_GENERAL, CONFIG_YML, "Skills.Herbalism.Prevent_AFK_Leveling",
                true, "Herbalism: Prevent AFK Leveling",
                "Blocks Herbalism XP from crops harvested while riding (anti-AFK-farm)."));

        // ---- Skills: the per-skill master switches (coreskills.yml) ----------------------------
        // GitHub #10 shipped the switch and its enforcement (SkillGating) but never a control, so
        // until now turning a skill off meant finding and hand-editing a YAML file. This is that
        // control, and it is the whole of it: there is no per-sub-skill switch (CoreSkillsConfig
        // documents why that finer surface was deliberately not revived).
        //
        // ⚠️⚠️ GENERATED FROM PrimarySkillType.values(), never a transcribed array, and that is not
        // a style preference. Three hand-kept rosters live in this file and two of them have already
        // shipped wrong: Cooking reached neither XP_MULTIPLIER_SKILLS nor LEVEL_CAP_SKILLS, and
        // Herdsmans_Call shipped a working ability with a live cooldown key and no slider. Both were
        // found by an audit, not by the suite. A skill added tomorrow gets its switch here for free.
        //
        // ⚠️ The path comes from CoreSkillsConfig.enabledPath -- the same method /mcstats <skill>
        // quotes at a player when it tells them where to switch a skill back on. One source, so the
        // screen and the message cannot drift apart.
        //
        // ⚠️ SALVAGE and SMELTING DO get rows, unlike the XP Multipliers tab where a child skill's
        // slider would be dead. A child earns no XP of its own, but SkillGating gates its procs and
        // its /mcstats line like any other skill, so the switch here genuinely does something.
        for (PrimarySkillType skill : PrimarySkillType.values()) {
            list.add(ConfigSetting.bool(skillId(skill) + "_enabled", CAT_SKILLS, CORESKILLS_YML,
                    CoreSkillsConfig.enabledPath(skill), true, displayName(skill),
                    masterSwitchTooltip(skill)));
            // GitHub #15: a show/hide for that skill's XP bar, directly under its master switch.
            // Same shape as #10 -- experience.yml has carried Experience_Bars.<Skill>.Enable all
            // along and ExperienceBarManager has always enforced it, but the only way to reach it
            // was to hand-edit YAML.
            //
            // ⚠️ The path comes from ExperienceConfig.experienceBarEnabledPath, the same method
            // the reader uses, so this row cannot address a key the manager never consults.
            //
            // ⚠️ SKIPPED for child skills, unlike the master switch above. Every surviving child
            // (Salvage, Smelting) is in ExperienceBarManager's `disabledBars` and its bar is
            // suppressed before this key is ever read -- a row here would be a switch that does
            // nothing, which is the dead-knob class this catalogue has shipped twice before.
            if (!SkillTools.isChildSkill(skill)) {
                list.add(ConfigSetting.bool(skillId(skill) + "_xp_bar", CAT_SKILLS, EXPERIENCE_YML,
                        ExperienceConfig.experienceBarEnabledPath(skill), true,
                        displayName(skill) + " XP Bar",
                        "Show the XP bar for " + displayName(skill)
                                + ". The skill still earns XP when its bar is hidden."));
            }
        }

        // ---- Effects: particles, fireworks and the anvil/Tree-Feller feedback (config.yml) ------
        // GitHub-audit item 4(c). Every switch on this tab was a DEAD KEY until it was wired: the
        // port had no particle system at all (legacy's ParticleEffectUtils was never carried over),
        // and the two anvil hints plus the Tree Feller sound were each recorded as "deferred, needs
        // a notification/sound adapter" long after both adapters shipped.
        //
        // ⚠️ The five firework knobs were dead in UPSTREAM too, not just here — legacy's
        // fireworkParticleShower is commented out and names a metadata key that no longer exists on
        // its own mcMMO class, so the fragment would not even compile. They are wired here for the
        // first time; see ParticleEffectUtils#spawnFirework for why a firework needs a mixin to stop
        // it damaging the player it is congratulating.
        list.add(ConfigSetting.bool("particles_bleed", CAT_EFFECTS, CONFIG_YML, "Particles.Bleed", true,
                "Rupture Bleed Particles", "Blood puff on each tick of a Swords Rupture bleed."));
        list.add(ConfigSetting.bool("particles_cripple", CAT_EFFECTS, CONFIG_YML, "Particles.Cripple", true,
                "Cripple Particles", "Anvil-shard burst when Maces' Cripple procs."));
        list.add(ConfigSetting.bool("particles_dodge", CAT_EFFECTS, CONFIG_YML, "Particles.Dodge", true,
                "Dodge Particles", "Smoke puff when Parkour dodges a hit."));
        list.add(ConfigSetting.bool("particles_greater_impact", CAT_EFFECTS, CONFIG_YML, "Particles.Greater_Impact", true,
                "Greater Impact Particles",
                "Explosion puff when Axes' Greater Impact or a wolf's Pummel sends a mob flying."));
        list.add(ConfigSetting.bool("particles_call_of_the_wild", CAT_EFFECTS, CONFIG_YML, "Particles.Call_of_the_Wild", true,
                "Call of the Wild Particles", "Flame burst around a freshly summoned Taming pet."));
        // GitHub #17.8: one control, not two. This was a "(on)" row and a "(off)" row, each with
        // its own switch, which read as two unrelated features instead of one firework setting.
        // ⚠️ Both config keys survive and are still read independently by GeneralConfig -- only
        // the SCREEN collapsed. Someone hand-editing config.yml keeps green-on-without-red-off.
        list.add(ConfigSetting.boolMirrored("particles_ability_activation", CAT_EFFECTS, CONFIG_YML, "Particles.Ability_Activation",
                false, "Super Ability Fireworks",
                "Launch a firework when a super ability starts and when it ends — green on, red "
                        + "off. Harmless — mcMMO's own fireworks deal no damage.",
                List.of("Particles.Ability_Deactivation")));
        list.add(ConfigSetting.bool("particles_level_up_enabled", CAT_EFFECTS, CONFIG_YML, "Particles.LevelUp_Enabled", true,
                "Milestone Firework", "Launch a blue firework on milestone skill levels."));
        list.add(ConfigSetting.integer("particles_level_up_tier", CAT_EFFECTS, CONFIG_YML, "Particles.LevelUp_Tier", 100, 1,
                1000, "Milestone Firework Interval",
                "A firework fires each time a skill crosses a multiple of this many levels."));
        list.add(ConfigSetting.bool("particles_large_fireworks", CAT_EFFECTS, CONFIG_YML, "Particles.LargeFireworks", true,
                "Large Firework Bursts", "Off = small bursts instead of large ones."));
        list.add(ConfigSetting.bool("skills_repair_anvil_messages", CAT_EFFECTS, CONFIG_YML, "Skills.Repair.Anvil_Messages", true,
                "Repair: Anvil Placed Message",
                "One-shot hint the first time you place a Repair anvil (an iron block)."));
        list.add(ConfigSetting.bool("skills_repair_anvil_placed_sounds", CAT_EFFECTS, CONFIG_YML, "Skills.Repair.Anvil_Placed_Sounds",
                true, "Repair: Anvil Placed Sound", null));
        list.add(ConfigSetting.bool("skills_salvage_anvil_messages", CAT_EFFECTS, CONFIG_YML, "Skills.Salvage.Anvil_Messages", true,
                "Salvage: Anvil Placed Message",
                "One-shot hint the first time you place a Salvage anvil (a gold block)."));
        list.add(ConfigSetting.bool("skills_salvage_anvil_placed_sounds", CAT_EFFECTS, CONFIG_YML, "Skills.Salvage.Anvil_Placed_Sounds",
                true, "Salvage: Anvil Placed Sound", null));
        list.add(ConfigSetting.bool("skills_woodcutting_tree_feller_sounds", CAT_EFFECTS, CONFIG_YML, "Skills.Woodcutting.Tree_Feller_Sounds",
                true, "Tree Feller Sound", "Hiss each time Tree Feller drops a tree."));

        // ---- Experience (experience.yml) -------------------------------------------------------
        list.add(ConfigSetting.decimal("experience_formula_multiplier_global", CAT_XP, EXPERIENCE_YML, "Experience_Formula.Multiplier.Global",
                1.0, 0.0, 100.0, "Global XP Multiplier",
                "Multiplies XP gained in every skill. 2.0 = double XP, 0.5 = half."));
        // The description states the cutoff on purpose: the boost applies only while a skill is
        // still at level 0 (upstream's own getEarlyGameCutoff is a hard-coded 1 -- see
        // PlayerLevelUtils). "Faster leveling at low levels" oversold a first-level-only mechanic.
        list.add(ConfigSetting.bool("early_game_boost_enabled", CAT_XP, EXPERIENCE_YML, "EarlyGameBoost.Enabled", true,
                "Early Game XP Boost",
                "While a skill is still at level 0, every gain in it also grants 5% of a level, so "
                        + "the first level of a brand-new skill arrives quickly. The XP bar turns "
                        + "yellow while it applies."));
        list.add(ConfigSetting.bool("experience_formula_cumulative_curve", CAT_XP, EXPERIENCE_YML, "Experience_Formula.Cumulative_Curve",
                false, "Cumulative XP Curve",
                "Level cost scales with total power level instead of per-skill level."));

        // Agility movement XP. The baseline is the one knob a player actually wants; the reference
        // speeds and per-medium weights are balance internals that only make sense as a set, so they
        // stay YAML-only rather than being three sliders that quietly break each other's ratios.
        // The default here MUST match experience.yml's shipped value. It was left at 30.0 when the
        // YAML was halved to 15.0, so the editor was offering to "reset to default" a value that had
        // not been the default for some time — the same class of silent balance bug as a config
        // fallback that disagrees with the class it feeds.
        list.add(ConfigSetting.decimal("experience_values_movement_travel_baseline_xp_per_second", CAT_XP, EXPERIENCE_YML,
                "Experience_Values.Movement.Travel.Baseline_Xp_Per_Second",
                MovementXpSettings.DEFAULT_BASELINE_XP_PER_SECOND, 0.0, 1000.0,
                "Movement XP per Second",
                "XP per second of sprinting, swimming or gliding. Each medium's payout is "
                        + "normalised against its own top speed, so a faster medium does not level "
                        + "faster — raise this to level Parkour, Swimming and Flying faster."));

        // Stealth sneak XP, same shape and same reasoning: the baseline is the knob a player wants,
        // while the reference speed is a balance internal that only means anything alongside it.
        list.add(ConfigSetting.decimal("experience_values_stealth_sneak_baseline_xp_per_second", CAT_XP, EXPERIENCE_YML,
                "Experience_Values.Stealth.Sneak.Baseline_Xp_Per_Second",
                StealthXpSettings.DEFAULT_BASELINE_XP_PER_SECOND, 0.0, 1000.0,
                "Stealth: Sneak XP per Second",
                "XP per second spent sneaking on the ground. Payout is normalised against sneaking "
                        + "speed, so Padfoot makes you cover ground faster without levelling you "
                        + "faster."));

        // ---- Per-skill XP multipliers (experience.yml) -----------------------------------------
        for (String skill : XP_MULTIPLIER_SKILLS) {
            list.add(ConfigSetting.decimal("xp_multiplier_" + skill.toLowerCase(Locale.ROOT), CAT_XP_SKILL,
                    EXPERIENCE_YML, "Experience_Formula.Skill_Multiplier." + skill, 1.0, 0.0, 100.0,
                    skill + " XP Multiplier", null));
        }

        // ---- Abilities (config.yml) ------------------------------------------------------------
        list.add(ConfigSetting.bool("abilities_enabled", CAT_ABILITIES, CONFIG_YML, "Abilities.Enabled", true,
                "Super Abilities Enabled", null));
        // The one advanced.yml key in the catalogue, and the first entry from a third file -- the
        // session opens a document per distinct file name, so nothing else had to change.
        //
        // Ships OFF, and off means invisible: no damage, no /mcstats line, no rank plaques. The
        // tooltip is doing real work here rather than decorating -- this is a large, un-nerfed
        // damage increase and the NPC caveat is a genuine consequence of how the mechanic decides
        // who counts as a player, so a switch offering it without saying so would be its own kind
        // of dishonest surface.
        list.add(ConfigSetting.bool("skills_general_limit_break_allow_pve", CAT_ABILITIES, ADVANCED_YML,
                "Skills.General.LimitBreak.AllowPVE", false,
                "Limit Break (bonus damage vs mobs)",
                "Adds flat bonus damage to all 8 combat skills — +1 at rank 1 (level 100) rising "
                        + "to +10 at rank 10 (level 1000). That is more than a diamond sword's "
                        + "base damage, so it is a big power increase; it is off by default and "
                        + "hidden from /mcstats while off. ⚠ The bonus applies to every "
                        + "non-player entity, so mods that add humanoid NPCs will have those NPCs "
                        + "take the full bonus too."));
        list.add(ConfigSetting.bool("abilities_messages", CAT_ABILITIES, CONFIG_YML, "Abilities.Messages", true,
                "Ability Messages", null));
        list.add(ConfigSetting.bool("abilities_activation_only_activate_when_sneaking", CAT_ABILITIES, CONFIG_YML,
                "Abilities.Activation.Only_Activate_When_Sneaking", false,
                "Only Activate When Sneaking", null));
        // Ships OFF, unlike upstream. The tooltip has to explain the whole mechanic because turning
        // this on does not restrict one ability -- it switches every super ability in the mod off
        // for anyone who mines with a torch in the off hand, which is how mining is normally done.
        list.add(ConfigSetting.bool("abilities_activation_offhand_blocks_readying", CAT_ABILITIES, CONFIG_YML,
                "Abilities.Activation.Offhand_Blocks_Readying", false,
                "Off-Hand Item Blocks Readying",
                "Upstream mcMMO refuses to ready a tool while you hold anything in your OFF hand, "
                        + "unless you are sneaking or riding something. Readying is the first half "
                        + "of every super ability, so turning this on switches them ALL off "
                        + "whenever your off hand is occupied - a torch included. Off by default; "
                        + "turn it on only if you want upstream's behaviour."));
        list.add(ConfigSetting.integer("abilities_limits_tree_feller_threshold", CAT_ABILITIES, CONFIG_YML,
                "Abilities.Limits.Tree_Feller_Threshold", 1000, 1, 100000,
                "Tree Feller Block Limit", null));
        list.add(ConfigSetting.integer("abilities_tools_durability_loss", CAT_ABILITIES, CONFIG_YML, "Abilities.Tools.Durability_Loss",
                1, 0, 100, "Extra Tool Durability Loss",
                "Extra durability used per block while an ability is active. 0 disables it."));
        for (String ability : COOLDOWN_ABILITIES) {
            final int def = ability.equals("Blast_Mining") ? 60 : 240;
            list.add(ConfigSetting.integer("cooldown_" + ability.toLowerCase(Locale.ROOT), CAT_ABILITIES,
                    CONFIG_YML, "Abilities.Cooldowns." + ability, def, 0, 6000,
                    ability.replace('_', ' ') + " Cooldown (sec)", null));
        }

        // ---- Taming: pet combat mode -----------------------------------------------------------
        // Added with the feature rather than after it — a knob with no entry here is the
        // audit-item-1-3 "dead ModMenu switch" shape in reverse: live config the player cannot see.
        //
        // ⚠️ Pet_Combat_Mode.Toggle_Item is deliberately ABSENT, and that is a limitation of this
        // screen rather than an oversight: ConfigSetting.Kind has BOOLEAN/INT/DOUBLE and no string
        // kind, so no item-name knob can be offered here. Second_Wind_Item, Smoke_Bomb_Item and
        // Herdsmans_Call_Item are missing for exactly the same reason. Changing it means editing
        // config.yml.
        list.add(ConfigSetting.bool("skills_taming_pet_combat_mode_enabled", CAT_ABILITIES, CONFIG_YML,
                "Skills.Taming.Pet_Combat_Mode.Enabled", true, "Pet Combat Mode",
                "Sneak + right-click a pet holding a bone to switch your pets between passive "
                        + "(they fight what you fight) and aggressive (they pick their own fights). "
                        + "Off also restores vanilla pet pathing."));
        list.add(ConfigSetting.decimal("skills_taming_pet_combat_mode_aggressive_radius", CAT_ABILITIES, CONFIG_YML,
                "Skills.Taming.Pet_Combat_Mode.Aggressive_Radius", 32.0, 1.0, 64.0,
                "Pets: Aggressive Search Radius",
                "How far from YOU an aggressive pet looks for a fight, in blocks. Measured from "
                        + "you, not from each pet, so the pack fights near you."));
        list.add(ConfigSetting.decimal("skills_taming_pet_combat_mode_engage_range", CAT_ABILITIES, CONFIG_YML,
                "Skills.Taming.Pet_Combat_Mode.Engage_Range", 32.0, 16.0, 64.0,
                "Pets: Chase Range",
                "How far a pet will chase a target it already has. A wolf's natural limit is 16, "
                        + "which is why pets ignore what you shoot at bow range. Raise with care — "
                        + "path search cost grows with the cube of this number."));
        list.add(ConfigSetting.integer("skills_taming_pet_combat_mode_sweep_interval_ticks", CAT_ABILITIES, CONFIG_YML,
                "Skills.Taming.Pet_Combat_Mode.Sweep_Interval_Ticks", 20, 1, 200,
                "Pets: Aggressive Check Interval (ticks)",
                "How often aggressive pets look for a new fight. 20 ticks is one second."));

        // ---- Anti-cheat / exploit gates (experience.yml) ---------------------------------------
        // GitHub #9. Every switch below is verified to reach live code by
        // ExperienceConfigKeyAgreementTest (the getter reads the shipped key) and
        // McMMOSettingsTest#everyExploitFixKeyIsOffered (no shipped gate is missing from this tab).
        //
        // ⚠️ Half of these guarded nothing when the tab was written: eight ExploitFix gates and all
        // four spawn-origin multipliers had no caller anywhere in the port, so the file promised
        // protection it never delivered. They were wired first, precisely because a settings screen
        // is the one place a dead mechanic becomes an active lie — a player reads "on" and believes
        // they are covered. Do not add a toggle here without first proving its gate has a caller.
        list.add(ConfigSetting.bool("exploit_fix_placed_blocks", CAT_EXPLOITS, EXPERIENCE_YML, "ExploitFix.PlacedBlocks", true,
                "Track Hand-Placed Blocks",
                "Blocks you place by hand give no gathering rewards when you mine them again. This "
                        + "is the biggest anti-farm gate in the mod — with it off, one stack of ore "
                        + "is infinite Mining XP. It is also the master switch for the lava, snow "
                        + "golem and piston gates below, which share its bookkeeping. Crops are "
                        + "unaffected: they pay on maturity instead."));
        list.add(ConfigSetting.bool("exploit_fix_lava_stone_and_cobble_farming", CAT_EXPLOITS, EXPERIENCE_YML,
                "ExploitFix.LavaStoneAndCobbleFarming", true, "Lava Generator Blocks Give No XP",
                "Stone, cobblestone and basalt made by lava meeting water pay no Mining XP. A "
                        + "basalt generator is otherwise 40 XP a block, forever, unattended. "
                        + "Obsidian is exempt — making it costs the lava source."));
        list.add(ConfigSetting.bool("exploit_fix_snow_golem_excavation", CAT_EXPLOITS, EXPERIENCE_YML, "ExploitFix.SnowGolemExcavation",
                true, "Snow Golem Trails Give No XP",
                "Snow laid down by a snow golem pays no Excavation XP. A penned golem over an "
                        + "auto-breaker is otherwise an income you can leave running."));
        list.add(ConfigSetting.bool("exploit_fix_piston_cheating", CAT_EXPLOITS, EXPERIENCE_YML, "ExploitFix.PistonCheating", true,
                "Pistons Carry Placed-Block Flags",
                "A block a piston moves keeps its hand-placed flag. Without this, place → push → "
                        + "mine turns a block you placed back into one that rewards you."));
        list.add(ConfigSetting.bool("exploit_fix_enderman_endermite_farms", CAT_EXPLOITS, EXPERIENCE_YML,
                "ExploitFix.EndermanEndermiteFarms", true, "Endermite-Lured Endermen Give No XP",
                "An enderman that has been aggro'd by an endermite pays no combat XP — the "
                        + "signature of an enderman grinder."));
        list.add(ConfigSetting.bool("exploit_fix_cotw_breeding", CAT_EXPLOITS, EXPERIENCE_YML, "ExploitFix.COTWBreeding", true,
                "Summoned Animals Cannot Be Bred For XP",
                "Breeding your own Call of the Wild summons pays no Husbandry XP, so Taming "
                        + "cannot be turned into a Husbandry tap."));
        list.add(ConfigSetting.bool("exploit_fix_prevent_armor_stand_interaction", CAT_EXPLOITS, EXPERIENCE_YML,
                "ExploitFix.PreventArmorStandInteraction", true, "Armour Stands Are Not Opponents",
                "Hitting an armour stand trains no combat skill."));
        list.add(ConfigSetting.bool("exploit_fix_prevent_mannequin_interaction", CAT_EXPLOITS, EXPERIENCE_YML,
                "ExploitFix.PreventMannequinInteraction", true, "Mannequins Are Not Opponents",
                "Hitting a mannequin trains no combat skill."));
        list.add(ConfigSetting.bool("exploit_fix_fishing", CAT_EXPLOITS, EXPERIENCE_YML, "ExploitFix.Fishing", true,
                "Fishing Anti-Exploit", "Limits rapid re-casting in the same spot."));
        list.add(ConfigSetting.integer("fishing_exploit_fix_options_move_range", CAT_EXPLOITS, EXPERIENCE_YML,
                "Fishing_ExploitFix_Options.MoveRange", 3, 0, 64, "Fishing: Move Range (blocks)",
                "How far you must move before fishing the same spot counts again."));
        list.add(ConfigSetting.integer("fishing_exploit_fix_options_over_fish_limit", CAT_EXPLOITS, EXPERIENCE_YML,
                "Fishing_ExploitFix_Options.OverFishLimit", 10, 0, 1000, "Fishing: Over-Fish Limit",
                "Casts in one spot before the catch quality starts dropping."));
        list.add(ConfigSetting.bool("exploit_fix_movement", CAT_EXPLOITS, EXPERIENCE_YML, "ExploitFix.Movement", true,
                "Movement Anti-Exploit",
                "Blocks self-inflicted damage from feeding fall and dodge XP."));
        list.add(ConfigSetting.bool("exploit_fix_tree_feller_reduced_xp", CAT_EXPLOITS, EXPERIENCE_YML, "ExploitFix.TreeFellerReducedXP",
                true, "Tree Feller Pays Reduced XP",
                "Felling a whole tree at once pays less per log than cutting it by hand."));
        list.add(ConfigSetting.bool("exploit_fix_limit_tall_plant_farming", CAT_EXPLOITS, EXPERIENCE_YML,
                "ExploitFix.LimitTallPlantFarming", true, "Limit Bone-Meal Plant Farming",
                "Caps XP from unnaturally tall plants, such as bone-mealed sugar cane."));
        list.add(ConfigSetting.bool("exploit_fix_unsafe_enchantments", CAT_EXPLOITS, EXPERIENCE_YML, "ExploitFix.UnsafeEnchantments",
                false, "Allow Unsafe Enchantments",
                "⚠️ Reversed: ON permits above-vanilla enchantment levels through Repair and "
                        + "Salvage. Off is the safe setting."));
        list.add(ConfigSetting.bool("exploit_fix_combat_xp_ceiling_enabled", CAT_EXPLOITS, EXPERIENCE_YML,
                "ExploitFix.Combat.XPCeiling.Enabled", true, "Cap XP From One Huge Hit",
                "Stops an enormous-health modded mob paying its whole health bar in one blow."));
        list.add(ConfigSetting.integer("exploit_fix_combat_xp_ceiling_damage_limit", CAT_EXPLOITS, EXPERIENCE_YML,
                "ExploitFix.Combat.XPCeiling.Damage_Limit", 100, 1, 10000,
                "Combat: Damage Counted Per Hit",
                "The most damage a single hit may be paid for. Nothing in vanilla reaches 100."));
        list.add(ConfigSetting.bool("exploit_fix_stealth_require_movement_input", CAT_EXPLOITS, EXPERIENCE_YML,
                "ExploitFix.Stealth.Require_Movement_Input", true,
                "Stealth: Require Real Movement Input",
                "Sneak XP needs you actually holding a movement key, so a taped-down shift on a "
                        + "boat or a piston loop earns nothing."));
        list.add(ConfigSetting.bool("exploit_fix_unarmored_require_living_attacker", CAT_EXPLOITS, EXPERIENCE_YML,
                "ExploitFix.Unarmored.Require_Living_Attacker", true,
                "Unarmored: Require A Living Attacker",
                "Only damage from a mob or player pays. Off, a cactus or a drowning pool does."));
        list.add(ConfigSetting.integer("exploit_fix_unarmored_max_awards_per_attacker", CAT_EXPLOITS, EXPERIENCE_YML,
                "ExploitFix.Unarmored.Max_Awards_Per_Attacker", 20, 0, 1000,
                "Unarmored: Max Awards Per Attacker",
                "How often one mob can pay you before it stops counting. 0 disables the cap."));
        list.add(ConfigSetting.integer("exploit_fix_cooking_max_cooks_per_hour", CAT_EXPLOITS, EXPERIENCE_YML,
                "ExploitFix.Cooking.Max_Cooks_Per_Hour", 1200, 0, 20000,
                "Cooking: Max Paid Cooks Per Hour",
                "How many cooked or crafted items pay XP each hour. Counts items, not crafts. "
                        + "1200 is two non-stop smokers. 0 disables the cap."));
        list.add(ConfigSetting.integer("exploit_fix_husbandry_harvest_cooldown_seconds", CAT_EXPLOITS, EXPERIENCE_YML,
                "ExploitFix.Husbandry.Harvest_Cooldown_Seconds", 300, 0, 3600,
                "Husbandry: Harvest Cooldown (sec)",
                "How long one animal waits before milking or brushing it pays again. 0 disables."));
        list.add(ConfigSetting.integer("exploit_fix_husbandry_breed_xp_awards_per_window", CAT_EXPLOITS, EXPERIENCE_YML,
                "ExploitFix.Husbandry.Breed_Xp_Awards_Per_Window", 8, 0, 100,
                "Husbandry: Paid Breedings Per Window",
                "How many breedings pay XP inside one window. 0 disables the cap."));
        list.add(ConfigSetting.integer("exploit_fix_husbandry_breed_xp_award_window_seconds", CAT_EXPLOITS, EXPERIENCE_YML,
                "ExploitFix.Husbandry.Breed_Xp_Award_Window_Seconds", 30, 0, 600,
                "Husbandry: Breeding Window (sec)",
                "The window the cap above counts in. 30s is vanilla's own love duration — "
                        + "shortening it silently doubles the effective cap."));
        list.add(ConfigSetting.decimal("experience_formula_mobspawners_multiplier", CAT_EXPLOITS, EXPERIENCE_YML,
                "Experience_Formula.Mobspawners.Multiplier", 0.0, 0.0, 10.0,
                "XP From Spawner Mobs (×)",
                "Combat XP multiplier for mobs from a monster or trial spawner. 0 = a grinder "
                        + "pays nothing."));
        list.add(ConfigSetting.decimal("experience_formula_eggs_multiplier", CAT_EXPLOITS, EXPERIENCE_YML,
                "Experience_Formula.Eggs.Multiplier", 0.0, 0.0, 10.0,
                "XP From Spawn-Egg Mobs (×)",
                "Combat XP multiplier for mobs placed by a spawn egg or /summon."));
        list.add(ConfigSetting.decimal("experience_formula_nether_portal_multiplier", CAT_EXPLOITS, EXPERIENCE_YML,
                "Experience_Formula.Nether_Portal.Multiplier", 0.0, 0.0, 10.0,
                "XP From Portal / Structure Mobs (×)",
                "Combat XP multiplier for mobs spawned by a nether portal or placed by structure "
                        + "generation."));
        list.add(ConfigSetting.decimal("experience_formula_breeding_multiplier", CAT_EXPLOITS, EXPERIENCE_YML,
                "Experience_Formula.Breeding.Multiplier", 1.0, 0.0, 10.0,
                "XP From Bred Mobs (×)",
                "Combat XP multiplier for animals born from breeding."));
        // Diminished returns. Half-built since Phase 11 — the rolling per-skill totals were being
        // maintained and expired every 60 ticks and NOTHING consulted them — until TODO 4(b) wired
        // McMMOPlayer#applyDiminishedReturns. The switch is offered only now that the gate is live.
        list.add(ConfigSetting.bool("diminished_returns_enabled", CAT_EXPLOITS, EXPERIENCE_YML, "Diminished_Returns.Enabled", false,
                "Diminishing XP Returns",
                "Grinding one skill hard pays less and less. Past its threshold below, a skill's XP "
                        + "is scaled down in proportion to how far over it you already are, until "
                        + "you stop and the window clears. ⚠️ Ships OFF: continuous skills "
                        + "(Parkour, Swimming, Flying, Stealth) pay fast enough that the default "
                        + "thresholds will throttle ordinary long-distance travel, not just farms. "
                        + "Raise their per-skill thresholds in experience.yml before turning it on."));
        list.add(ConfigSetting.integer("diminished_returns_time_interval", CAT_EXPLOITS, EXPERIENCE_YML, "Diminished_Returns.Time_Interval",
                10, 1, 120, "Diminishing Returns: Window (min)",
                "How long a gain counts towards the threshold before it expires. A longer window "
                        + "means the throttle bites sooner and takes longer to recover from. "
                        + "Per-skill thresholds live in experience.yml."));
        list.add(ConfigSetting.decimal("diminished_returns_guaranteed_minimum_percentage", CAT_EXPLOITS, EXPERIENCE_YML,
                "Diminished_Returns.Guaranteed_Minimum_Percentage", 0.05, 0.0, 1.0,
                "Diminishing Returns: Minimum Payout (×)",
                "The floor a throttled gain can never fall below, as a fraction of what it would "
                        + "have paid. 0.05 = you always keep 5%. 1.0 = full XP, which disables the "
                        + "throttle entirely. 0 removes the floor, so a hard-farmed skill can be "
                        + "scaled all the way to nothing."));

        // ---- Skill level caps (config.yml) -----------------------------------------------------
        for (String skill : LEVEL_CAP_SKILLS) {
            list.add(ConfigSetting.integer("level_cap_" + skill.toLowerCase(Locale.ROOT), CAT_CAPS, CONFIG_YML,
                    "Skills." + skill + ".Level_Cap", 0,
                    0, 100000, skill + " Level Cap", "0 = no cap."));
        }

        return List.copyOf(list);
    }
}
