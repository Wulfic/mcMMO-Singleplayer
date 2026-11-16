package com.gmail.nossr50.commands.skills;

import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import java.util.ArrayList;
import java.util.List;

/**
 * {@code /mcstats tridents} — port of legacy {@code TridentsCommand}. Shows the Impale damage bonus,
 * and Tempest's length (88.E E.4; legacy declared a Tridents super and never built it). Limit Break
 * omitted (dropped from the port).
 */
public final class TridentsStatsRenderer extends SkillStatsRenderer {

    public TridentsStatsRenderer() {
        super(PrimarySkillType.TRIDENTS);
    }

    private boolean canTempest;
    private String tempestLength;

    @Override
    protected void dataCalculations(float skillValue) {
        // Impale damage is read from the manager in statsDisplay.
        canTempest = hasUnlocked(SubSkillType.TRIDENTS_TEMPEST);
        if (canTempest) {
            tempestLength = calculateLength(skillValue);
        }
    }

    @Override
    protected List<StatLine> statsDisplay(float skillValue) {
        final List<StatLine> messages = new ArrayList<>();

        if (hasUnlocked(SubSkillType.TRIDENTS_IMPALE)) {
            messages.add(getStatMessage(SubSkillType.TRIDENTS_IMPALE,
                    String.valueOf(mmoPlayer.getTridentsManager().impaleDamageBonus())));
        }
        if (canTempest) {
            messages.add(getStatMessage(SubSkillType.TRIDENTS_TEMPEST, tempestLength));
        }

        return messages;
    }
}
