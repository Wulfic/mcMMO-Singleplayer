package com.gmail.nossr50.commands.skills;

import com.gmail.nossr50.datatypes.skills.SubSkillType;
import java.util.Objects;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * One line of a skill screen's stats section, and the sub-skill whose value it shows (TODO.md 88.D).
 *
 * <p>The owner is what lets {@code /mining blast-mining} print Blast Mining's current values from the same
 * {@code statsDisplay} that {@code /mining} prints, so the two screens cannot disagree on a number. A line owned by no
 * sub-skill ({@code null}: Hunter's Mob Mastery table, Cooking's hourly cap) is a property of the skill and appears on
 * the skill screen only.
 *
 * <p>⚠️ The owner is the sub-skill whose <b>unlock gates the line</b>, which is usually but not always the sub-skill
 * whose locale key it is built from: Mining's blast radius uses Blast Mining's {@code .Stat.Extra} key and is shown
 * once Bigger Bombs unlocks, so it is {@link #ownedBy re-owned} by Bigger Bombs. {@code SubSkillPageRendererTest}
 * checks, at every level, that no line is shown for an owner the player has not unlocked.
 *
 * @param owner the sub-skill this value belongs to, or {@code null} for a line about the whole skill
 * @param text the line, in the locale's {@code &} or {@code §} colour codes
 */
public record StatLine(@Nullable SubSkillType owner, @NotNull String text) {

    public StatLine {
        Objects.requireNonNull(text, "text");
    }

    /** A line about the whole skill, owned by no sub-skill. */
    public static @NotNull StatLine skillWide(@NotNull String text) {
        return new StatLine(null, text);
    }

    /** The same text, owned by {@code newOwner}: for a line keyed to one sub-skill and gated by another. */
    public @NotNull StatLine ownedBy(@NotNull SubSkillType newOwner) {
        return new StatLine(Objects.requireNonNull(newOwner, "newOwner"), text);
    }
}
