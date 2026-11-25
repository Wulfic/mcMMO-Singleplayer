package com.gmail.nossr50.clientsmoke.scenario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Gate 15's verdict line (TODO.md §96): the notes a scenario left go on EVERY verdict. They once went on a PASS line
 * only, so the INCONCLUSIVE {@code fishing.ice_fishing} runs (the lines that needed them) never said where their hooks
 * stopped. {@code client-world-check.sh} reads the {@code <KIND> <id> <ms> } prefix, so that must not move either.
 */
class ScenarioRunnerLineTest {

    private static final List<String> NOTES = List.of("cast 1: the hook never settled", "cast 2: the hook never settled");

    @Test
    void everyKindKeepsTheNotesInOrder() {
        for (Verdict.Kind kind : Verdict.Kind.values()) {
            final String line = ScenarioRunner.line(kind, "fishing.ice_fishing", 1234L, "no cast settled", NOTES);
            assertEquals(kind + " fishing.ice_fishing 1234 no cast settled; cast 1: the hook never settled; cast 2: the"
                    + " hook never settled", line, kind + " lost or reordered its notes");
        }
    }

    @Test
    void noNotesLeavesTheReasonAlone() {
        assertEquals("PASS mining.xp 812 every check held",
                ScenarioRunner.line(Verdict.Kind.PASS, "mining.xp", 812L, "every check held", List.of()));
    }

    @Test
    void aNewlineInTheReasonOrANoteStaysOnOneLine() {
        final String line = ScenarioRunner.line(Verdict.Kind.INCONCLUSIVE, "fishing.ice_fishing", 5L, "two\r\nlines",
                List.of("a note\nthat wraps"));
        assertEquals("INCONCLUSIVE fishing.ice_fishing 5 two lines; a note that wraps", line);
        assertTrue(line.matches("^(PASS|FAIL|INCONCLUSIVE) [a-z][a-z_.]* [0-9]+ .*"),
                "client-world-check.sh's verdict pattern no longer reads " + line);
    }

    @Test
    void theKindsAreTheThreeTheGateReads() {
        assertEquals(3, Verdict.Kind.values().length, "a new kind needs client-world-check.sh's pattern too: "
                + List.of(Verdict.Kind.values()));
    }
}
