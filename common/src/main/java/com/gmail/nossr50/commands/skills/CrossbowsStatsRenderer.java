package com.gmail.nossr50.commands.skills;

import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import java.util.ArrayList;
import java.util.List;

/**
 * {@code /mcstats crossbows} — port of legacy {@code CrossbowsCommand}. Shows Powered Shot damage
 * bonus and Trick Shot max bounce count, and Super Shotgun's length (88.E E.3; legacy declared the
 * ability and never built it). No Limit Break line: it ships off, and off is invisible
 * (wiki Differences-from-mcMMO).
 */
public final class CrossbowsStatsRenderer extends SkillStatsRenderer {

    public CrossbowsStatsRenderer() {
        super(PrimarySkillType.CROSSBOWS);
    }

    private boolean canSuperShotgun;
    private String superShotgunLength;

    @Override
    protected void dataCalculations(float skillValue) {
        // Powered Shot and Trick Shot are read straight from the manager in statsDisplay.
        canSuperShotgun = hasUnlocked(SubSkillType.CROSSBOWS_SUPER_SHOTGUN);
        if (canSuperShotgun) {
            superShotgunLength = calculateLength(skillValue);
        }
    }

    @Override
    protected List<StatLine> statsDisplay(float skillValue) {
        final List<StatLine> messages = new ArrayList<>();

        if (hasUnlocked(SubSkillType.CROSSBOWS_POWERED_SHOT)) {
            messages.add(getStatMessage(SubSkillType.CROSSBOWS_POWERED_SHOT, percent.format(
                    mmoPlayer.getCrossbowsManager().getDamageBonusPercent(mmoPlayer.getPlayer()))));
        }
        if (hasUnlocked(SubSkillType.CROSSBOWS_TRICK_SHOT)) {
            messages.add(getStatMessage(SubSkillType.CROSSBOWS_TRICK_SHOT, String.valueOf(
                    mmoPlayer.getCrossbowsManager().getTrickShotMaxBounceCount())));
        }
        if (canSuperShotgun) {
            messages.add(getStatMessage(SubSkillType.CROSSBOWS_SUPER_SHOTGUN, superShotgunLength));
        }

        return messages;
    }
}
