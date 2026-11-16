package com.gmail.nossr50.skills.tridents;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.datatypes.skills.SuperAbilityType;
import com.gmail.nossr50.datatypes.skills.ToolType;
import com.gmail.nossr50.skills.SkillManager;
import com.gmail.nossr50.util.Permissions;
import com.gmail.nossr50.util.skills.RankUtils;

public class TridentsManager extends SkillManager {
    /**
     * The Loyalty level a trident thrown while Tempest is on comes back with (88.E E.4): vanilla's highest, so it flies
     * straight back. A trident already enchanted higher keeps its own.
     */
    public static final byte TEMPEST_LOYALTY = 3;

    public TridentsManager(McMMOPlayer mmoPlayer) {
        super(mmoPlayer, PrimarySkillType.TRIDENTS);
    }

    /**
     * Whether this throw may turn Tempest on (88.E E.4): the trident was readied by a sneaking right-click. The rank,
     * cooldown and "already on" gates are {@code checkAbilityActivation}'s.
     */
    public boolean canActivateAbility() {
        return mmoPlayer.getToolPreparationMode(ToolType.TRIDENTS);
    }

    /** Whether Tempest is unlocked and on, so the trident being thrown strikes with lightning and comes back. */
    public boolean canUseTempest() {
        if (!RankUtils.hasUnlockedSubskill(mmoPlayer, SubSkillType.TRIDENTS_TEMPEST)) {
            return false;
        }
        return mmoPlayer.getAbilityMode(SuperAbilityType.TEMPEST);
    }

    /** The Loyalty a Tempest trident flies with: {@link #TEMPEST_LOYALTY}, or its own when that is higher. */
    public static byte tempestLoyalty(byte own) {
        return (byte) Math.max(own, TEMPEST_LOYALTY);
    }

    /**
     * Whether Impale may boost this player's trident damage. Mirrors the
     * {@code SkillUtils.canUseSubskill(player, TRIDENTS_IMPALE)} gate legacy
     * {@code CombatUtils#processTridentCombat*} checks before adding {@link #impaleDamageBonus()}.
     */
    public boolean canImpale() {
        if (!RankUtils.hasUnlockedSubskill(mmoPlayer, SubSkillType.TRIDENTS_IMPALE)) {
            return false;
        }

        return Permissions.isSubSkillEnabled(getPlayer(), SubSkillType.TRIDENTS_IMPALE);
    }

    public double impaleDamageBonus() {
        int rank = RankUtils.getRank(getPlayer(), SubSkillType.TRIDENTS_IMPALE);

        if (rank > 1) {
            return (1.0D + (rank * .5D));
        } else if (rank == 1) {
            return 1.0D;
        }

        return 0.0D;
    }
}
