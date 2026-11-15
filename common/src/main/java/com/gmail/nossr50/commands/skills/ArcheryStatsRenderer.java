package com.gmail.nossr50.commands.skills;

import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.skills.archery.Archery;
import com.gmail.nossr50.util.random.ProbabilityUtil;
import java.util.ArrayList;
import java.util.List;

/**
 * {@code /mcstats archery} — port of legacy {@code ArcheryCommand}. Shows the Arrow Retrieval chance
 * and the Skill Shot damage bonus, and Explosive Shot's length (88.E E.2; legacy had no Archery super). Limit Break
 * omitted (dropped from the port).
 *
 * <p>No Daze line, unlike legacy (owner ruling 16, TODO.md §87.E0 E-M3): upstream dazes only another
 * {@code Player}, and the port dropped it with the rest of PvP ({@code ArcheryManager}), so in
 * singleplayer it never fires. A "Daze Chance" here would quote odds for something no shot can do.
 * {@link SkillStatsRenderer} leaves it out of the sub-skill list for the same reason.
 */
public final class ArcheryStatsRenderer extends SkillStatsRenderer {

    private boolean canRetrieve;
    private boolean canSkillShot;

    private String retrieveChance;
    private String skillShotBonus;
    private boolean canExplosiveShot;
    private String explosiveShotLength;

    public ArcheryStatsRenderer() {
        super(PrimarySkillType.ARCHERY);
    }

    @Override
    protected void dataCalculations(float skillValue) {
        canRetrieve = hasUnlocked(SubSkillType.ARCHERY_ARROW_RETRIEVAL);
        canSkillShot = hasUnlocked(SubSkillType.ARCHERY_SKILL_SHOT);

        if (canRetrieve) {
            retrieveChance = ProbabilityUtil.getRNGDisplayValues(mmoPlayer,
                    SubSkillType.ARCHERY_ARROW_RETRIEVAL)[0];
        }
        if (canSkillShot) {
            skillShotBonus = percent.format(Archery.getDamageBonusPercent(mmoPlayer.getPlayer()));
        }
        canExplosiveShot = hasUnlocked(SubSkillType.ARCHERY_EXPLOSIVE_SHOT);
        if (canExplosiveShot) {
            explosiveShotLength = calculateLength(skillValue);
        }
    }

    @Override
    protected List<StatLine> statsDisplay(float skillValue) {
        final List<StatLine> messages = new ArrayList<>();

        if (canRetrieve) {
            messages.add(getStatMessage(SubSkillType.ARCHERY_ARROW_RETRIEVAL, retrieveChance));
        }
        if (canSkillShot) {
            messages.add(getStatMessage(SubSkillType.ARCHERY_SKILL_SHOT, skillShotBonus));
        }
        if (canExplosiveShot) {
            messages.add(getStatMessage(SubSkillType.ARCHERY_EXPLOSIVE_SHOT, explosiveShotLength));
        }

        return messages;
    }
}
