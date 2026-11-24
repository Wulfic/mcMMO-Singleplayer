package com.gmail.nossr50.commands.skills;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.datatypes.skills.SuperAbilityType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.locale.McLocale;
import com.gmail.nossr50.skills.LimitBreak;
import com.gmail.nossr50.util.skills.RankUtils;
import com.gmail.nossr50.util.skills.SkillTools;
import com.gmail.nossr50.util.text.StringUtils;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import org.jetbrains.annotations.NotNull;

/**
 * Renders the full-detail {@code /mcstats <skill>} screen for one skill — the singleplayer port of
 * mcMMO's per-skill {@code SkillCommand} tree ({@code MiningCommand}, {@code SwordsCommand}, …).
 *
 * <p>Legacy had one {@code CommandExecutor} subclass per skill; this port keeps that shape (one
 * {@link SkillStatsRenderer} subclass per skill) but strips everything that was multiplayer- or
 * Adventure-specific: the clickable/hover sub-skill guide, the scoreboard toggle, the URL footer, and
 * the {@code lucky}/{@code endurance} perk suffixes (singleplayer has no perks — {@link
 * com.gmail.nossr50.util.skills.PerksUtils#handleActivationPerks} takes no player, so those branches
 * are always {@code false}). What remains is the informative core: the header (skill name, XP-gain
 * method, level/XP), the sub-skill list with ranks, and the bespoke per-skill effect stats.
 *
 * <p>Rendering is to a {@code Consumer<String>} sink rather than straight to a player, so the output
 * can be captured and asserted in unit tests. Every line leaves here as a legacy section-coded
 * ({@code §}) string — a near verbatim port of each skill's {@code statsDisplay} — and is rendered
 * to a vanilla {@code Text} by whoever owns the sink, on the Minecraft side of the platform
 * boundary. That keeps this class and all 28 of its subclasses Minecraft-free.
 */
public abstract class SkillStatsRenderer {

    protected final PrimarySkillType skill;

    protected final DecimalFormat percent =
            new DecimalFormat("##0.00%", DecimalFormatSymbols.getInstance(Locale.US));
    protected final DecimalFormat decimal =
            new DecimalFormat("##0.00", DecimalFormatSymbols.getInstance(Locale.US));

    /** Set for the duration of a {@link #render} call so the subclass hooks can read it. */
    protected McMMOPlayer mmoPlayer;

    /** {@link #mmoPlayer}'s language, set with it: every line of the screen is in it (TODO.md §93). Unset before the
     * first {@link #statLines}, deliberately: a hook reading it early fails loudly instead of rendering English. */
    protected McLocale locale;

    protected SkillStatsRenderer(@NotNull PrimarySkillType skill) {
        this.skill = skill;
    }

    /**
     * The renderer for {@code skill}: its dedicated subclass if one has been ported, otherwise a
     * {@link GenericSkillStatsRenderer} (header + sub-skill list, no bespoke effect lines). Add a case
     * here as each skill's detailed renderer lands.
     */
    public static @NotNull SkillStatsRenderer forSkill(@NotNull PrimarySkillType skill) {
        return switch (skill) {
            case MINING -> new MiningStatsRenderer();
            case WOODCUTTING -> new WoodcuttingStatsRenderer();
            case EXCAVATION -> new ExcavationStatsRenderer();
            case HERBALISM -> new HerbalismStatsRenderer();
            case SWORDS -> new SwordsStatsRenderer();
            case AXES -> new AxesStatsRenderer();
            case UNARMED -> new UnarmedStatsRenderer();
            case ARCHERY -> new ArcheryStatsRenderer();
            case CROSSBOWS -> new CrossbowsStatsRenderer();
            case TRIDENTS -> new TridentsStatsRenderer();
            case MACES -> new MacesStatsRenderer();
            case SPEARS -> new SpearsStatsRenderer();
            case TAMING -> new TamingStatsRenderer();
            case ALCHEMY -> new AlchemyStatsRenderer();
            case REPAIR -> new RepairStatsRenderer();
            case SALVAGE -> new SalvageStatsRenderer();
            case SMELTING -> new SmeltingStatsRenderer();
            case COOKING -> new CookingStatsRenderer();
            case FISHING -> new FishingStatsRenderer();
            case HUNTER -> new HunterStatsRenderer();
            case HUSBANDRY -> new HusbandryStatsRenderer();
            case STEALTH -> new StealthStatsRenderer();
            case UNARMORED -> new UnarmoredStatsRenderer();
            case PARKOUR -> new ParkourStatsRenderer();
            // The three movement skills render their own effects. The 2026-08-10 re-parenting gave
            // them the single-medium sub-skills; retiring Agility on 2026-08-17 gave them Fleet
            // Footed and Second Wind as well, and AgilityStatsRenderer was deleted with the skill --
            // there is no longer a cross-medium screen because there is no longer a cross-medium
            // level. Before 2026-08-10, SWIMMING and FLYING owned nothing and fell through here.
            case SWIMMING -> new SwimmingStatsRenderer();
            case FLYING -> new FlyingStatsRenderer();
            default -> new GenericSkillStatsRenderer(skill);
        };
    }

    /**
     * Render the whole screen for {@code mmoPlayer} into {@code out}, one message per line.
     */
    public final void render(@NotNull McMMOPlayer mmoPlayer, @NotNull Consumer<String> out) {
        final List<StatLine> stats = statLines(mmoPlayer);
        final float skillValue = mmoPlayer.getSkillLevel(skill);

        sendHeader(out, skillValue);
        sendSubSkillList(out);
        sendStats(out, stats);
    }

    /**
     * This skill's current effect values for {@code mmoPlayer}, each tagged with the sub-skill it belongs to: the
     * stats section of {@link #render}, and the source of a sub-skill page's values (TODO.md 88.D), so the two
     * screens print the same numbers.
     */
    public final @NotNull List<StatLine> statLines(@NotNull McMMOPlayer mmoPlayer) {
        this.mmoPlayer = mmoPlayer;
        this.locale = mmoPlayer.locale();
        final float skillValue = mmoPlayer.getSkillLevel(skill);
        dataCalculations(skillValue);
        return List.copyOf(statsDisplay(skillValue));
    }

    // --- shared header ------------------------------------------------------

    private void sendHeader(Consumer<String> out, float skillValue) {
        final String skillName = McMMOMod.getSkillTools().getLocalizedSkillName(locale, skill);
        out.accept(LocaleLoader.getString(locale, "Skills.Overhaul.Header", skillName));

        if (!SkillTools.isChildSkill(skill)) {
            out.accept(LocaleLoader.getString(locale, "Commands.XPGain.Overhaul", LocaleLoader.getString(locale,
                    "Commands.XPGain." + StringUtils.getCapitalized(skill.toString()))));
            out.accept(LocaleLoader.getString(locale, "Effects.Level.Overhaul", (int) skillValue,
                    mmoPlayer.getProfile().getSkillXpLevel(skill),
                    mmoPlayer.getProfile().getXpToLevel(skill)));
            return;
        }

        // Child skill: show the parent levels instead of an XP-gain method (child skills earn no XP
        // directly — their level is derived from their parents).
        final StringBuilder parents = new StringBuilder();
        final List<PrimarySkillType> parentList =
                new ArrayList<>(McMMOMod.getSkillTools().getChildSkillParents(skill));
        for (int i = 0; i < parentList.size(); i++) {
            parents.append(LocaleLoader.getString(locale, "Effects.Child.ParentList",
                    McMMOMod.getSkillTools().getLocalizedSkillName(locale, parentList.get(i)),
                    mmoPlayer.getSkillLevel(parentList.get(i))));
            if (i + 1 < parentList.size()) {
                parents.append("&7, ");
            }
        }
        out.accept(LocaleLoader.getString(locale, "Commands.XPGain.Overhaul",
                LocaleLoader.getString(locale, "Commands.XPGain.Child")));
        out.accept(LocaleLoader.getString(locale, "Effects.Child.Overhaul", (int) skillValue,
                parents.toString()));
    }

    // --- shared sub-skill list ----------------------------------------------

    /**
     * List every sub-skill of this skill with its rank / unlock state. Legacy rendered a clickable
     * guide list here; singleplayer has no guide links, so this shows the more useful rank info
     * instead (the effect values follow in the stats section).
     */
    private void sendSubSkillList(Consumer<String> out) {
        final List<SubSkillType> subSkills =
                new ArrayList<>(McMMOMod.getSkillTools().getSubSkills(skill));
        // Limit Break is opt-in and ships off. While it is off it adds no damage, so listing it here
        // — with an unlock level and a rank, as though it were doing something — would be the exact
        // defect TODO.md item 3.1 exists to close, just relocated from "never implemented" to
        // "implemented but switched off". Nothing advertises a mechanic the player has not enabled.
        subSkills.removeIf(subSkill -> LimitBreak.isLimitBreak(subSkill) && !LimitBreak.isEnabled());
        // Daze, for the same reason with no switch to turn it on (owner ruling 16, TODO.md §87.E0
        // E-M3): upstream dazes only another Player, so in singleplayer it never fires.
        subSkills.remove(SubSkillType.ARCHERY_DAZE);
        if (subSkills.isEmpty()) {
            return;
        }
        subSkills.sort(Comparator.comparing(subSkill -> subSkill.getLocaleName(locale),
                String.CASE_INSENSITIVE_ORDER));

        out.accept(LocaleLoader.getString(locale, "Skills.Overhaul.Header",
                LocaleLoader.getString(locale, "Effects.SubSkills.Overhaul")));

        for (SubSkillType subSkill : subSkills) {
            out.accept(toLine(subSkillLine(subSkill)));
        }
    }

    /**
     * Normalises one renderer-built line to section-sign ({@code §}) codes.
     *
     * <p>Load-bearing, and easy to mistake for a no-op: the {@code Text} parser at the platform
     * boundary understands <em>only</em> {@code §} codes, but renderer-built lines are written with
     * the simplified {@code &} codes the locale files use. Without this pass they reach the player as
     * the literal text "{@code &8Clean Cuts}". Lines that came from the locale bundle were already
     * normalised by {@link LocaleLoader#getString}, and {@link LocaleLoader#addColors} is idempotent
     * over them (it rewrites {@code &} codes and {@code [[TOKEN]]}s, never {@code §}), so the second
     * pass costs nothing and covers both sources.
     */
    static @NotNull String toLine(@NotNull String legacy) {
        return LocaleLoader.addColors(legacy);
    }

    /**
     * One sub-skill's line: name, rank-or-locked, and what it actually does.
     *
     * <p>GitHub #17.3 asked for descriptions because, in game, most sub-skills appeared to have
     * none. They all did — every {@code SubSkillType} has a one-sentence {@code .Description} in the
     * locale, and {@code SkillLocaleCompletenessTest} has been asserting that all along. Nothing was
     * ever missing from the data; this screen simply never printed it, so the text existed where no
     * player could read it. The fix is to render what is already written, not to write more.
     *
     * <p>The description is shown for a LOCKED sub-skill too, and deliberately: that is the line
     * that tells you what the level you are working toward actually buys.
     */
    private String subSkillLine(SubSkillType subSkill) {
        final String name = subSkill.getLocaleName(locale);
        final String description = subSkill.getLocaleDescription(locale);
        // Descriptions are authored without trailing punctuation in most rows but not all, so the
        // separator carries the structure rather than relying on the sentence to end cleanly.
        final String state;
        if (!RankUtils.hasUnlockedSubskill(mmoPlayer, subSkill)) {
            state = LocaleLoader.getString(locale, "Stats.SubSkill.Locked", name,
                    String.valueOf(RankUtils.getRankUnlockLevel(subSkill, 1)));
        } else if (RankUtils.getHighestRank(subSkill) > 1) {
            state = LocaleLoader.getString(locale, "Stats.SubSkill.Rank", name,
                    String.valueOf(RankUtils.getRank(mmoPlayer, subSkill)),
                    String.valueOf(RankUtils.getHighestRank(subSkill)));
        } else {
            state = LocaleLoader.getString(locale, "Stats.SubSkill.Unlocked", name);
        }
        return description == null || description.isBlank()
                ? state
                : LocaleLoader.getString(locale, "Stats.SubSkill.Description", state, description);
    }

    // --- shared stats section -----------------------------------------------

    private void sendStats(Consumer<String> out, List<StatLine> statsMessages) {
        if (statsMessages.isEmpty()) {
            return;
        }
        out.accept(LocaleLoader.getString(locale, "Skills.Overhaul.Header",
                LocaleLoader.getString(locale, "Commands.Stats.Self.Overhaul")));
        for (StatLine message : statsMessages) {
            out.accept(toLine(message.text()));
        }
    }

    // --- helpers shared by skill subclasses (ported from legacy SkillCommand) ----

    /**
     * Build a "{@code <stat label>: <value>}" line for a sub-skill via the {@code Ability.Generic}
     * template, exactly like legacy {@code SkillCommand#getStatMessage}. {@code vars} fill the stat
     * description's placeholders (or, for {@code isCustom}, the description itself is the single
     * template argument). The line is owned by {@code subSkillType} (TODO.md 88.D); see {@link StatLine#ownedBy} for a
     * line gated by a different sub-skill than the one its key belongs to.
     */
    protected StatLine getStatMessage(SubSkillType subSkillType, String... vars) {
        return getStatMessage(false, false, subSkillType, vars);
    }

    protected StatLine getStatMessage(boolean isExtra, boolean isCustom,
            @NotNull SubSkillType subSkillType, String... vars) {
        return new StatLine(subSkillType, statText(isExtra, isCustom, subSkillType, vars));
    }

    private String statText(boolean isExtra, boolean isCustom,
            @NotNull SubSkillType subSkillType, String... vars) {
        final String templateKey =
                isCustom ? "Ability.Generic.Template.Custom" : "Ability.Generic.Template";
        final String statDescriptionKey = !isExtra
                ? subSkillType.getLocaleKeyStatDescription()
                : subSkillType.getLocaleKeyStatExtraDescription();

        if (isCustom) {
            return LocaleLoader.getString(locale, templateKey,
                    LocaleLoader.getString(locale, statDescriptionKey, (Object[]) vars));
        }
        // {0} = the stat label, {1..} = vars (legacy prepended the label to the vars array).
        final Object[] merged = new Object[vars.length + 1];
        merged[0] = LocaleLoader.getString(locale, statDescriptionKey);
        System.arraycopy(vars, 0, merged, 1, vars.length);
        return LocaleLoader.getString(locale, templateKey, merged);
    }

    /** {@code min(level, maxLevel) / rankChangeLevel} — legacy {@code SkillCommand#calculateRank}. */
    protected int calculateRank(float skillValue, int maxLevel, int rankChangeLevel) {
        return Math.min((int) skillValue, maxLevel) / rankChangeLevel;
    }

    /**
     * Whether the current player has unlocked {@code subSkill}. Singleplayer's stand-in for legacy's
     * {@code RankUtils.hasUnlockedSubskill(player, …) && Permissions.x(player)} pair — permissions are
     * always granted in singleplayer, so the unlock check is the whole gate.
     */
    protected boolean hasUnlocked(@NotNull SubSkillType subSkill) {
        return RankUtils.hasUnlockedSubskill(mmoPlayer, subSkill);
    }

    /**
     * The displayed length (seconds) of this skill's super ability at {@code skillValue}. Legacy
     * {@code calculateLengthDisplayValues} also returned an "endurance" value; singleplayer has no
     * activation perks, so only the base length remains.
     */
    protected String calculateLength(float skillValue) {
        return calculateLength(skillValue, McMMOMod.getSkillTools().getSuperAbility(skill));
    }

    /**
     * The same length, for a named super ability rather than this skill's own.
     *
     * <p>⚠️ <b>Needed because one super ability can belong to more than one skill's screen.</b> Second
     * Wind fires in all three movement mediums and is rendered by Parkour, Swimming and Flying alike,
     * but {@code getSuperAbility(skill)} is a one-to-one map and answers {@code null} for two of the
     * three — which would not fail here, it would {@code NullPointerException} inside
     * {@code getSuperAbilityMaxLength} the moment a swimmer opened their stats screen.
     */
    protected String calculateLength(float skillValue, SuperAbilityType ability) {
        final int maxLength = McMMOMod.getSkillTools().getSuperAbilityMaxLength(ability);
        final int abilityLengthVar = McMMOMod.getAdvancedConfig().getAbilityLength();
        final int abilityLengthCap = McMMOMod.getAdvancedConfig().getAbilityLengthCap();

        int length = abilityLengthCap <= 0
                ? 2 + (int) (skillValue / abilityLengthVar)
                : 2 + (int) (Math.min(abilityLengthCap, skillValue) / abilityLengthVar);

        if (maxLength != 0) {
            length = Math.min(length, maxLength);
        }
        // GitHub #17.6: this used to return a bare number, so the screen read "Duration: 5" and left
        // the player to guess the unit. Every one of the ten callers is a super-ability length in
        // seconds, so the unit is applied here rather than in ten call sites and ten locale strings.
        return LocaleLoader.getString(locale, "Ability.Generic.Template.Seconds", String.valueOf(length));
    }

    // --- per-skill hooks ----------------------------------------------------

    /** Pre-compute any values the stats lines need (legacy {@code dataCalculations}). */
    protected abstract void dataCalculations(float skillValue);

    /**
     * The bespoke effect lines for this skill (legacy {@code statsDisplay}), each owned by the sub-skill whose unlock
     * gates it (TODO.md 88.D), or {@link StatLine#skillWide skill-wide}.
     */
    protected abstract List<StatLine> statsDisplay(float skillValue);
}
