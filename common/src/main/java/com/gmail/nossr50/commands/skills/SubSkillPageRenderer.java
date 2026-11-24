package com.gmail.nossr50.commands.skills;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.locale.McLocale;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.skills.LimitBreak;
import com.gmail.nossr50.util.skills.RankUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.jetbrains.annotations.NotNull;

/**
 * The detail page for one sub-skill: {@code /mcstats mining blast-mining} and {@code /mining blast-mining}
 * (TODO.md 88.D).
 *
 * <p>The page shows the description, the player's state (rank, unlocked, locked, or rank-less), the whole rank ladder
 * with each rank's unlock level, what unlocks next, the current values, and why the sub-skill is off when it is.
 *
 * <p>⚠️ <b>The values are not computed here.</b> They are the lines of the skill's own {@link SkillStatsRenderer} that
 * this sub-skill {@link StatLine owns}, so the skill screen and this page always print the same numbers.
 *
 * <p>A disabled or version-gated <em>skill</em> never reaches this class: the command answers that first, word for
 * word as {@code /mcstats <skill>} does. Like {@link SkillStatsRenderer}, every line leaves here §-coded and
 * Minecraft-free.
 */
public final class SubSkillPageRenderer {

    /**
     * Sub-skills that exist but can never fire in singleplayer, and the locale key that says why. The skill screen
     * leaves Daze out of its list for the same reason (owner ruling 16); this page is where a player who asks for it
     * by name finds out. Written as literals so {@code grep} finds the keys.
     */
    private static final Map<SubSkillType, String> NEVER_FIRES = Map.of(
            SubSkillType.ARCHERY_DAZE, "Commands.SubSkill.Off.Daze");

    private SubSkillPageRenderer() {
    }

    /**
     * Render {@code subSkill}'s page for {@code mmoPlayer} into {@code out}, one line per call.
     *
     * @param limitBreakSwitch where Limit Break is switched on (a {@code settings.toml} key). It is passed in by the
     *     command layer, which owns the settings catalogue, so the key is never spelled twice.
     */
    public static void render(@NotNull McMMOPlayer mmoPlayer, @NotNull SubSkillType subSkill,
            @NotNull String limitBreakSwitch, @NotNull Consumer<String> out) {
        final PrimarySkillType skill = subSkill.getParentSkill();
        final McLocale locale = mmoPlayer.locale();
        final String skillName = McMMOMod.getSkillTools().getLocalizedSkillName(locale, skill);
        // The level RankUtils reads for this sub-skill: a child skill's is derived from its parents.
        final int level = mmoPlayer.getSkillLevel(skill);

        out.accept(LocaleLoader.getString(locale, "Skills.Overhaul.Header",
                LocaleLoader.getString(locale, "Commands.SubSkill.Title", subSkill.getLocaleName(locale), skillName)));
        final String description = subSkill.getLocaleDescription(locale);
        if (description != null && !description.isBlank()) {
            out.accept(LocaleLoader.getString(locale, "Commands.SubSkill.Description", description));
        }

        final String neverFires = NEVER_FIRES.get(subSkill);
        if (neverFires != null) {
            out.accept(LocaleLoader.getString(locale, neverFires));
        }
        if (LimitBreak.isLimitBreak(subSkill) && !LimitBreak.isEnabled()) {
            out.accept(LocaleLoader.getString(locale, "Commands.SubSkill.Off.LimitBreak", limitBreakSwitch));
        }

        sendRanks(mmoPlayer, locale, subSkill, level, out);

        if (!RankUtils.hasUnlockedSubskill(mmoPlayer, subSkill)) {
            return;
        }
        final List<String> values = new ArrayList<>();
        for (StatLine line : SkillStatsRenderer.forSkill(skill).statLines(mmoPlayer)) {
            if (line.owner() == subSkill) {
                values.add(line.text());
            }
        }
        if (values.isEmpty()) {
            return;
        }
        out.accept(LocaleLoader.getString(locale, "Skills.Overhaul.Header",
                LocaleLoader.getString(locale, "Commands.Stats.Self.Overhaul")));
        for (String value : values) {
            out.accept(SkillStatsRenderer.toLine(value));
        }
    }

    /** The player's state, then (for a sub-skill with more than one rank) the ladder and what unlocks next. */
    private static void sendRanks(McMMOPlayer mmoPlayer, McLocale locale, SubSkillType subSkill, int level, Consumer<String> out) {
        final int highest = RankUtils.getHighestRank(subSkill);
        if (highest == 0) {
            // numRanks = 0: RankUtils reads -1, "always unlocked" (Roll, Second Smelt, Hylian Luck, ...).
            out.accept(LocaleLoader.getString(locale, "Commands.SubSkill.State.Always"));
            return;
        }
        final int rank = RankUtils.getRank(mmoPlayer, subSkill);
        if (rank < 1) {
            out.accept(LocaleLoader.getString(locale, "Commands.SubSkill.State.Locked",
                    String.valueOf(RankUtils.getRankUnlockLevel(subSkill, 1)), String.valueOf(level)));
        } else if (highest == 1) {
            out.accept(LocaleLoader.getString(locale, "Commands.SubSkill.State.Unlocked",
                    String.valueOf(RankUtils.getRankUnlockLevel(subSkill, 1))));
        } else {
            out.accept(LocaleLoader.getString(locale, "Commands.SubSkill.State.Rank",
                    String.valueOf(rank), String.valueOf(highest)));
        }
        if (highest == 1) {
            return;
        }

        final StringBuilder ladder = new StringBuilder();
        for (int r = 1; r <= highest; r++) {
            if (r > 1) {
                ladder.append("&7, ");
            }
            ladder.append(r <= rank ? "&a" : "&8").append(LocaleLoader.getString(locale, "Commands.SubSkill.Ranks.Entry",
                    String.valueOf(r), String.valueOf(RankUtils.getRankUnlockLevel(subSkill, r))));
        }
        out.accept(SkillStatsRenderer.toLine(LocaleLoader.getString(locale, "Commands.SubSkill.Ranks", ladder.toString())));

        if (rank >= highest) {
            out.accept(LocaleLoader.getString(locale, "Commands.SubSkill.Max"));
        } else if (rank >= 1) {
            // A locked sub-skill's next rank is rank 1, which the state line already names.
            out.accept(LocaleLoader.getString(locale, "Commands.SubSkill.Next", String.valueOf(rank + 1),
                    String.valueOf(RankUtils.getRankUnlockLevel(subSkill, rank + 1)), String.valueOf(level)));
        }
    }
}
