package com.gmail.nossr50.commands.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The sub-skill tokens of {@code /mining blast-mining} (TODO.md 88.D). Walks {@code SubSkillType.values()}, so a new
 * sub-skill is covered the day it is declared.
 */
class SubSkillTokensTest {

    /** Brigadier's {@code StringArgumentType.word()} reads only these characters. */
    private static final String WORD = "[a-z0-9-]+";

    @Test
    void everySubSkillIsReachableUnderItsOwnSkillByItsToken() {
        final Set<SubSkillType> reached = EnumSet.noneOf(SubSkillType.class);
        for (PrimarySkillType skill : PrimarySkillType.values()) {
            final Set<String> seen = new HashSet<>();
            for (SubSkillType subSkill : SubSkillTokens.subSkillsOf(skill)) {
                final String token = SubSkillTokens.token(subSkill);
                assertTrue(token.matches(WORD), subSkill + "'s token '" + token + "' is not one Brigadier word");
                assertNotEquals("keep", token, subSkill + " would be shadowed by the keep literal");
                assertTrue(seen.add(token), skill + " has two sub-skills with the token " + token);
                assertEquals(Optional.of(subSkill), SubSkillTokens.match(skill, token), token + " does not round-trip");
                assertTrue(reached.add(subSkill), subSkill + " is listed under two skills");
            }
        }
        assertEquals(EnumSet.allOf(SubSkillType.class), reached, "sub-skills no command can reach");
        // 111 at 88.D, + MACES_SHOCKWAVE (88.E E.1), + ARCHERY_EXPLOSIVE_SHOT (E.2), + CROSSBOWS_SUPER_SHOTGUN (E.3),
        // + TRIDENTS_TEMPEST (E.4), + SPEARS_SKEWER (E.5).
        assertEquals(116, reached.size(), "the roster changed: update TODO.md 88's count and this floor");
    }

    @Test
    void theTokenIsTheEnumNameAfterTheSkillPrefixWithTheDoubledPrefixKept() {
        assertEquals("blast-mining", SubSkillTokens.token(SubSkillType.MINING_BLAST_MINING));
        assertEquals("roll", SubSkillTokens.token(SubSkillType.PARKOUR_ROLL));
        // Stripping a doubled prefix would make this one "mastery".
        assertEquals("repair-mastery", SubSkillTokens.token(SubSkillType.REPAIR_REPAIR_MASTERY));
        assertEquals("archery-limit-break", SubSkillTokens.token(SubSkillType.ARCHERY_ARCHERY_LIMIT_BREAK));
    }

    @Test
    void matchingIgnoresCaseAndAcceptsUnderscoresButNeverCrossesSkills() {
        assertEquals(Optional.of(SubSkillType.MINING_BLAST_MINING),
                SubSkillTokens.match(PrimarySkillType.MINING, "Blast_Mining"));
        assertEquals(Optional.of(SubSkillType.MINING_BLAST_MINING),
                SubSkillTokens.match(PrimarySkillType.MINING, "BLAST-MINING"));
        // Roll is Parkour's, and Fleet Footed exists under three skills: each answers only under its own.
        assertEquals(Optional.empty(), SubSkillTokens.match(PrimarySkillType.MINING, "roll"));
        assertEquals(Optional.of(SubSkillType.SWIMMING_FLEET_FOOTED),
                SubSkillTokens.match(PrimarySkillType.SWIMMING, "fleet-footed"));
        assertEquals(Optional.empty(), SubSkillTokens.match(PrimarySkillType.MINING, "blast"));
    }
}
