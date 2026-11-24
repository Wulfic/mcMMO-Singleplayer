package com.gmail.nossr50.commands.skills;

import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.util.random.ProbabilityUtil;
import com.gmail.nossr50.util.skills.RankUtils;
import java.util.ArrayList;
import java.util.List;

/**
 * {@code /mcstats swords} — port of legacy {@code SwordsCommand}. Shows Counter Attack chance,
 * Rupture (apply chance, duration, tick damage, explosion damage), Serrated Strikes duration, and
 * Stab damage.
 *
 * <p>Rupture's numbers are the ones against <b>mobs</b> only (owner ruling 28, TODO.md §87.E7a):
 * legacy printed each "vs Players" too, and nothing in singleplayer can rupture a player. The
 * explosion line is new with ruling 27 (the bleed now explodes).
 *
 * <p>Limit Break is intentionally omitted — it was dropped from the port for all weapons.
 */
public final class SwordsStatsRenderer extends SkillStatsRenderer {

    private boolean canCounter;
    private boolean canRupture;
    private boolean canSerratedStrike;

    private String counterChance;
    private String serratedStrikesLength;
    private String ruptureChanceToApply;
    private String ruptureLengthMobs;
    private String ruptureTickDamageMobs;
    private String ruptureExplosionDamageMobs;

    public SwordsStatsRenderer() {
        super(PrimarySkillType.SWORDS);
    }

    @Override
    protected void dataCalculations(float skillValue) {
        canCounter = hasUnlocked(SubSkillType.SWORDS_COUNTER_ATTACK);
        canRupture = hasUnlocked(SubSkillType.SWORDS_RUPTURE);
        canSerratedStrike = hasUnlocked(SubSkillType.SWORDS_SERRATED_STRIKES);

        if (canCounter) {
            counterChance = ProbabilityUtil.getRNGDisplayValues(mmoPlayer,
                    SubSkillType.SWORDS_COUNTER_ATTACK)[0];
        }
        if (canRupture) {
            final int ruptureRank = RankUtils.getRank(mmoPlayer, SubSkillType.SWORDS_RUPTURE);
            ruptureLengthMobs = String.valueOf(
                    McMMOMod.getAdvancedConfig().getRuptureDurationSeconds(false));
            ruptureTickDamageMobs = String.valueOf(
                    McMMOMod.getAdvancedConfig().getRuptureTickDamage(false, ruptureRank));
            ruptureExplosionDamageMobs = String.valueOf(
                    McMMOMod.getAdvancedConfig().getRuptureExplosionDamage(false, ruptureRank));
            ruptureChanceToApply =
                    McMMOMod.getAdvancedConfig().getRuptureChanceToApplyOnHit(ruptureRank) + "%";
        }
        if (canSerratedStrike) {
            serratedStrikesLength = calculateLength(skillValue);
        }
    }

    @Override
    protected List<StatLine> statsDisplay(float skillValue) {
        final List<StatLine> messages = new ArrayList<>();

        if (canCounter) {
            messages.add(getStatMessage(SubSkillType.SWORDS_COUNTER_ATTACK, counterChance));
        }
        if (canRupture) {
            messages.add(getStatMessage(SubSkillType.SWORDS_RUPTURE, ruptureChanceToApply));
            messages.add(getStatMessage(true, true, SubSkillType.SWORDS_RUPTURE,
                    ruptureLengthMobs));
            messages.add(new StatLine(SubSkillType.SWORDS_RUPTURE,
                    LocaleLoader.getString(locale, "Swords.SubSkill.Rupture.Stat.TickDamage",
                    ruptureTickDamageMobs)));
            messages.add(new StatLine(SubSkillType.SWORDS_RUPTURE,
                    LocaleLoader.getString(locale, "Swords.SubSkill.Rupture.Stat.ExplosionDamage",
                    ruptureExplosionDamageMobs)));
            messages.add(new StatLine(SubSkillType.SWORDS_RUPTURE,
                    LocaleLoader.getString(locale, "Swords.Combat.Rupture.Note.Update.One")));
        }
        if (canSerratedStrike) {
            messages.add(getStatMessage(SubSkillType.SWORDS_SERRATED_STRIKES, serratedStrikesLength));
        }
        if (hasUnlocked(SubSkillType.SWORDS_STAB)) {
            messages.add(getStatMessage(SubSkillType.SWORDS_STAB,
                    String.valueOf(mmoPlayer.getSwordsManager().getStabDamage())));
        }

        return messages;
    }
}
