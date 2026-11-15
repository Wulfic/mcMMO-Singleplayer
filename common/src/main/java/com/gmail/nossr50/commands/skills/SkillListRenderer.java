package com.gmail.nossr50.commands.skills;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.util.skills.SkillGating;
import com.gmail.nossr50.util.skills.SkillTools;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.jetbrains.annotations.NotNull;

/**
 * Renders the bare {@code /mcstats} screen: one line per skill, the power level, and a pointer to
 * {@code /mcstats <skill>}.
 *
 * <p>Minecraft-free for the same reason as {@link SkillStatsRenderer}: every line leaves as a
 * {@code §}-coded string into a {@code Consumer<String>}, and the command turns it into vanilla text.
 * That is what lets {@code SkillListRendererTest} walk the real output against
 * {@link PrimarySkillType#values()}.
 *
 * <p><b>Every skill is listed, child skills included</b> (TODO.md 88.B). The list used to loop
 * {@link SkillTools#NON_CHILD_SKILLS}, so Salvage and Smelting never appeared although
 * {@code /mcstats salvage} worked. The list now walks {@link PrimarySkillType#values()}, which is
 * declared alphabetically, so a child sits in place among the others. A child's line carries no XP
 * figure: it earns no XP of its own (its level is the mean of its parents'), and {@code 0/0 XP} would
 * read as broken. It names its parents instead, from {@link SkillTools#getChildSkillParents}.
 *
 * <p>The power level is {@link McMMOPlayer#getPowerLevel()}, which sums the non-child skills only.
 * Counting a child would count its parents' levels a second time.
 */
public final class SkillListRenderer {

    static final String HEADER = "§6--- mcMMO Stats ---";

    private SkillListRenderer() {
    }

    /** Render the whole list for {@code mmoPlayer} into {@code out}, one message per line. */
    public static void render(@NotNull McMMOPlayer mmoPlayer, @NotNull Consumer<String> out) {
        final SkillTools skillTools = McMMOMod.getSkillTools();
        out.accept(HEADER);

        for (PrimarySkillType skill : PrimarySkillType.values()) {
            // GitHub #10: a skill the player switched off is not listed at all. Their level is still
            // stored and a non-child one still counts toward the power level below (disabling is a
            // pause, not a reset), but a line reading "Mining: Lv.412" for a skill that pays nothing
            // and procs nothing is exactly the half-disabled state the issue warns about. A child
            // answers to its own switch, as /mcstats <child> does.
            if (!SkillGating.isSkillEnabled(skill)) {
                continue;
            }
            out.accept(skillLine(mmoPlayer, skillTools, skill));
        }

        out.accept("§6Power Level: §a" + mmoPlayer.getPowerLevel());
        out.accept("§7Use §e/mcstats <skill>§7 for a skill's full details.");
    }

    private static String skillLine(McMMOPlayer mmoPlayer, SkillTools skillTools, PrimarySkillType skill) {
        final String start = "§e" + skillTools.getLocalizedSkillName(skill) + ": §aLv."
                + mmoPlayer.getSkillLevel(skill);
        if (SkillTools.isChildSkill(skill)) {
            final List<PrimarySkillType> parents = skillTools.getChildSkillParents(skill);
            return start + " §7(child of " + parents.stream()
                    .map(skillTools::getLocalizedSkillName)
                    .collect(Collectors.joining(" + ")) + ")";
        }
        return start + " §7(" + mmoPlayer.getProfile().getSkillXpLevel(skill) + "/"
                + mmoPlayer.getProfile().getXpToLevel(skill) + " XP)";
    }
}
