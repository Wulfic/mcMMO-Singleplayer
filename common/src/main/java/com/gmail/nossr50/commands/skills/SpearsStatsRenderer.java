package com.gmail.nossr50.commands.skills;

import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.skills.spears.SpearsManager;
import com.gmail.nossr50.util.skills.RankUtils;
import java.util.ArrayList;
import java.util.List;

/**
 * {@code /mcstats spears} — port of legacy {@code SpearsCommand}. Shows Spear Mastery bonus damage
 * and Momentum (apply chance + duration), and Skewer's length (88.E E.5; legacy declared a Spears
 * super and never built it). Limit Break omitted (dropped from the port).
 */
public final class SpearsStatsRenderer extends SkillStatsRenderer {

    private boolean canMomentum;
    private String momentumChanceToApply;
    private String momentumDuration;
    private boolean canSkewer;
    private String skewerLength;

    public SpearsStatsRenderer() {
        super(PrimarySkillType.SPEARS);
    }

    @Override
    protected void dataCalculations(float skillValue) {
        canMomentum = hasUnlocked(SubSkillType.SPEARS_MOMENTUM);
        if (canMomentum) {
            final int momentumRank = RankUtils.getRank(mmoPlayer, SubSkillType.SPEARS_MOMENTUM);
            momentumDuration =
                    String.valueOf(SpearsManager.getMomentumTickDuration(momentumRank) / 20.0D);
            momentumChanceToApply =
                    McMMOMod.getAdvancedConfig().getMomentumChanceToApplyOnHit(momentumRank) + "%";
        }
        canSkewer = hasUnlocked(SubSkillType.SPEARS_SKEWER);
        if (canSkewer) {
            skewerLength = calculateLength(skillValue);
        }
    }

    @Override
    protected List<StatLine> statsDisplay(float skillValue) {
        final List<StatLine> messages = new ArrayList<>();

        if (hasUnlocked(SubSkillType.SPEARS_SPEAR_MASTERY)) {
            messages.add(getStatMessage(SubSkillType.SPEARS_SPEAR_MASTERY, String.format("%.2f",
                    mmoPlayer.getSpearsManager().getSpearMasteryBonusDamage())));
        }
        if (canMomentum) {
            messages.add(getStatMessage(SubSkillType.SPEARS_MOMENTUM, momentumChanceToApply));
            messages.add(getStatMessage(true, true, SubSkillType.SPEARS_MOMENTUM, momentumDuration));
        }
        if (canSkewer) {
            messages.add(getStatMessage(SubSkillType.SPEARS_SKEWER, skewerLength));
        }

        return messages;
    }
}
