package com.gmail.nossr50.commands.skills;

import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.jetbrains.annotations.NotNull;

/**
 * The word a player types for a sub-skill in {@code /mcstats mining blast-mining} and {@code /mining blast-mining}
 * (TODO.md 88.D).
 *
 * <p>The token is the enum name after its skill prefix, lowercased, with {@code _} turned into {@code -}:
 * {@code MINING_BLAST_MINING} → {@code blast-mining}. It is the same in every language, so a command written down
 * anywhere works for everyone.
 *
 * <p>⚠️ A doubled prefix is kept on purpose: {@code ARCHERY_ARCHERY_LIMIT_BREAK} → {@code archery-limit-break}.
 * Stripping it would also turn {@code REPAIR_REPAIR_MASTERY} into {@code mastery}. Tab completion offers the token, so
 * nobody has to type it out.
 */
public final class SubSkillTokens {

    private SubSkillTokens() {
    }

    /** The token for {@code subSkill}: {@code MINING_BLAST_MINING} → {@code blast-mining}. */
    public static @NotNull String token(@NotNull SubSkillType subSkill) {
        final String name = subSkill.name();
        // Every skill's enum name is one word, so the prefix ends at the first underscore.
        return name.substring(name.indexOf('_') + 1).toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /** Every sub-skill of {@code skill}, in token order: what tab completion offers. */
    public static @NotNull List<SubSkillType> subSkillsOf(@NotNull PrimarySkillType skill) {
        final List<SubSkillType> subSkills = new ArrayList<>(McMMOMod.getSkillTools().getSubSkills(skill));
        subSkills.sort(Comparator.comparing(SubSkillTokens::token));
        return subSkills;
    }

    /**
     * The sub-skill of {@code skill} that {@code typed} names, ignoring case and accepting {@code _} for {@code -}
     * ({@code Blast_Mining} finds Blast Mining). Empty when {@code skill} has no such sub-skill.
     */
    public static @NotNull Optional<SubSkillType> match(@NotNull PrimarySkillType skill, @NotNull String typed) {
        final String wanted = typed.toLowerCase(Locale.ROOT).replace('_', '-');
        return subSkillsOf(skill).stream().filter(subSkill -> token(subSkill).equals(wanted)).findFirst();
    }
}
