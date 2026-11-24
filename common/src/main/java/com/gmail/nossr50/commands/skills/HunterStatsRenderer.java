package com.gmail.nossr50.commands.skills;

import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.platform.Entities;
import com.gmail.nossr50.skills.hunter.HunterManager;
import com.gmail.nossr50.util.random.ProbabilityUtil;
import com.gmail.nossr50.util.skills.RankUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * {@code /mcstats hunter} — D-HU7's answer to the skill's central usability problem: <b>three mastery
 * thresholds across every creature in the game is a great deal of invisible state.</b> Until this
 * screen existed, a player could kill 499 zombies and have nothing at all to show they were 499 of
 * the way somewhere.
 *
 * <p>The two axes are shown as what they are. The <b>vertical</b> one is ordinary — Trophy Hunter's
 * chance and the mob tier its rank reaches, exactly like any other sub-skill's stats. The
 * <b>horizontal</b> one has no equivalent anywhere else in the mod: it is an open-ended per-creature
 * counter, so it renders as a short league table rather than as a number.
 *
 * <h2>Why only the top few creatures</h2>
 * A dedicated player's kill map holds dozens of entries and the profile allows 4,096. D-HU7 asks for
 * "the top N most-killed mobs, not all 120", and {@link #TOP_CREATURES} is that N. The complete
 * per-creature answer is Quarry Sense's job, in front of the creature, where the player is actually
 * asking the question.
 *
 * <p>The entries show the <b>mastery</b> tier rather than the creature's Hunter tier. On this screen
 * the question is "how is my mastery coming along", and the kill count is meaningless without the
 * tier it has bought; a creature's own tier is a fact about the creature, which Quarry Sense answers
 * where it matters.
 *
 * @see <a href="file:../../../../../../../plans/new-skills/hunter.md">plans/new-skills/hunter.md</a>
 */
public final class HunterStatsRenderer extends SkillStatsRenderer {

    /**
     * How many creatures the mastery league table lists.
     *
     * <p>Three, because the section has to stay readable underneath the header and sub-skill list on
     * a chat screen that cannot scroll far, and because the entries below third place are a long tail
     * — the interesting question is which creatures the player is close to mastering.
     */
    static final int TOP_CREATURES = 3;

    private HunterManager hunter;

    private boolean canTrophyHunt;
    private String trophyChance;
    private int trophyTier;

    public HunterStatsRenderer() {
        super(PrimarySkillType.HUNTER);
    }

    @Override
    protected void dataCalculations(float skillValue) {
        hunter = mmoPlayer.getHunterManager();

        canTrophyHunt = hasUnlocked(SubSkillType.HUNTER_TROPHY_HUNTER);
        if (canTrophyHunt) {
            trophyChance = ProbabilityUtil.getRNGDisplayValues(
                    mmoPlayer, SubSkillType.HUNTER_TROPHY_HUNTER)[0];
            // The rank number IS the mob tier (see HunterManager#canTrophyHunt), so the rank the
            // player has reached is literally the highest tier they may trophy-hunt. Read off
            // RankUtils rather than re-derived from the level, so it cannot drift from the gate.
            trophyTier = RankUtils.getRank(mmoPlayer, SubSkillType.HUNTER_TROPHY_HUNTER);
        }
    }

    @Override
    protected List<StatLine> statsDisplay(float skillValue) {
        final List<StatLine> messages = new ArrayList<>();
        if (hunter == null) {
            return messages; // Profile not loaded; the header and sub-skill list still render.
        }

        addMasteryStats(messages);

        if (canTrophyHunt) {
            messages.add(getStatMessage(SubSkillType.HUNTER_TROPHY_HUNTER, trophyChance));
            messages.add(getStatMessage(true, false, SubSkillType.HUNTER_TROPHY_HUNTER,
                    trophyTier + "/" + HunterManager.MAX_TIER));
        }
        if (hunter.canQuarrySense()) {
            messages.add(getStatMessage(SubSkillType.HUNTER_QUARRY_SENSE,
                    LocaleLoader.getString(locale, "Hunter.SubSkill.QuarrySense.Stat.Extra")));
        }

        return messages;
    }

    /**
     * The horizontal axis: how much of the bestiary this player has worked through, then the league
     * table.
     *
     * <p>Built from raw locale keys rather than {@link #getStatMessage}, because Mob Mastery has no
     * {@link SubSkillType} constant and deliberately never will — it unlocks on a per-creature kill
     * counter, which no rank config can express (see {@code HunterManager}'s class javadoc). This is
     * the same shape {@code TamingStatsRenderer} uses for its bespoke-keyed lines.
     */
    private void addMasteryStats(List<StatLine> messages) {
        final Map<String, Integer> allKills = hunter.getAllKills();
        if (allKills.isEmpty()) {
            // Worth a line of its own: an empty stats block reads as a broken screen, and a first-time
            // Hunter looking here is exactly the player who most needs telling the counters are live.
            messages.add(StatLine.skillWide(LocaleLoader.getString(locale, "Hunter.SubSkill.MobMastery.Stat.Nothing")));
            return;
        }

        messages.add(StatLine.skillWide(LocaleLoader.getString(locale, "Ability.Generic.Template",
                LocaleLoader.getString(locale, "Hunter.SubSkill.MobMastery.Stat"), allKills.size())));
        messages.add(StatLine.skillWide(LocaleLoader.getString(locale, "Ability.Generic.Template",
                LocaleLoader.getString(locale, "Hunter.SubSkill.MobMastery.Stat.Extra"),
                hunter.masteredCreatureCount())));

        for (Map.Entry<String, Integer> entry : hunter.topKills(TOP_CREATURES)) {
            final int kills = entry.getValue();
            final int tier = hunter.masteryTier(kills);
            messages.add(StatLine.skillWide(LocaleLoader.getString(locale, "Hunter.SubSkill.MobMastery.Stat.Entry",
                    creatureName(entry.getKey()), kills,
                    tier <= 0
                            ? LocaleLoader.getString(locale, "Hunter.SubSkill.MobMastery.Stat.Unmastered")
                            : LocaleLoader.getString(locale, "Hunter.SubSkill.MobMastery.Stat.Mastered",
                                    tier, String.valueOf(hunter.masteryDamageBonus(kills))))));
        }
    }

    /**
     * A stored kill-counter key rendered as a creature name, falling back to the raw id.
     *
     * <p>The registry lookup — and the {@code DefaultedRegistry} trap that makes an unknown id render
     * as "Pig" unless it is handled — lives in {@link Entities#displayName}, on the Minecraft side of
     * the platform boundary. See that method before changing anything here.
     */
    private static String creatureName(String mobId) {
        return Entities.displayName(mobId);
    }
}
