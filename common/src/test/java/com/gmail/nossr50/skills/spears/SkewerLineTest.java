package com.gmail.nossr50.skills.spears;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.gmail.nossr50.skills.spears.SkewerLine.Box;
import com.gmail.nossr50.skills.spears.SkewerLine.Candidate;
import com.gmail.nossr50.skills.spears.SkewerLine.Segment;
import com.gmail.nossr50.skills.spears.SkewerLine.Vec;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Skewer's line (TODO.md 88.E E.5): where it starts, how far it runs, what is in it, and what it takes. The player stands
 * at the origin looking along +x from eye height 1.62; every mob is a zombie-sized box (0.6 wide, 1.95 tall) standing
 * on y = 0 with its centre on the x axis unless a test moves it.
 */
class SkewerLineTest {

    private static final Vec EYE = new Vec(0.0D, 1.62D, 0.0D);
    private static final Vec ALONG_X = new Vec(1.0D, 0.0D, 0.0D);
    /** A spear's own hitbox margin (vanilla's AttackRange). */
    private static final double MARGIN = 0.125D;
    private static final double RANGE = 3.0D;

    /** A zombie-sized box whose centre stands {@code x} blocks along +x and {@code z} to the side. */
    private static Box zombie(double x, double z) {
        return new Box(x - 0.3D, 0.0D, z - 0.3D, x + 0.3D, 1.95D, z + 0.3D);
    }

    private static Box zombie(double x) {
        return zombie(x, 0.0D);
    }

    private static Candidate<String> mob(String name, int id, Box box) {
        return new Candidate<>(name, id, box, true);
    }

    /** The line for an attack that struck {@code struck}, along +x. */
    private static Segment line(Box... struck) {
        final Segment segment = SkewerLine.segment(EYE, ALONG_X, List.of(struck), RANGE);
        assertNotNull(segment, "an attack that struck something drew no line");
        return segment;
    }

    @Test
    void anAttackThatStruckNothingDrawsNoLine() {
        assertNull(SkewerLine.segment(EYE, ALONG_X, List.of(), RANGE));
    }

    @Test
    void theLineStartsAtTheFarSideOfTheFarthestMobStruckAndRunsTheRange() {
        // Struck at 2.1 and 4.0 (both inside a spear's 4.5 reach): the line starts at 4.3, the far one's far side.
        final Segment segment = line(zombie(2.1D), zombie(4.0D));
        assertEquals(4.3D, segment.from().x(), 1.0E-9D, "the line did not start at the farthest struck mob");
        assertEquals(7.3D, segment.to().x(), 1.0E-9D, "the line did not run the range on");
        assertEquals(EYE.y(), segment.from().y(), 1.0E-9D, "the line left the eye's height on a level look");
    }

    @Test
    void theStruckOrderDoesNotMoveTheLine() {
        assertEquals(line(zombie(2.1D), zombie(4.0D)).from().x(), line(zombie(4.0D), zombie(2.1D)).from().x(), 1.0E-9D);
    }

    @Test
    void aMobInsideTheLineIsTakenAndOnePastItsEndIsNot() {
        final Segment segment = line(zombie(4.6D)); // 4.9 → 7.9
        final List<String> picked = SkewerLine.pick(segment, List.of(mob("inside", 1, zombie(7.0D)),
                mob("past", 2, zombie(9.0D))), Set.of(), MARGIN, 3);
        assertEquals(List.of("inside"), picked);
    }

    @Test
    void theRangeEndIsGrownByTheMargin() {
        // Line 4.9 → 7.9. A box starting 0.1 past the end is reached through the 0.125 margin; 0.2 past is not.
        final Segment segment = line(zombie(4.6D));
        assertEquals(List.of("just"), SkewerLine.pick(segment, List.of(mob("just", 1, zombie(8.3D))), Set.of(),
                MARGIN, 3));
        assertEquals(List.of(), SkewerLine.pick(segment, List.of(mob("beyond", 1, zombie(8.4D))), Set.of(), MARGIN,
                3));
    }

    @Test
    void aMobBesideTheLineIsNotInIt() {
        // 0.4 off the axis: its box's edge is 0.1 off the line, inside the margin. 0.6 off: 0.3 off, outside it.
        final Segment segment = line(zombie(4.6D));
        assertEquals(List.of("near"), SkewerLine.pick(segment, List.of(mob("near", 1, zombie(6.0D, 0.4D))),
                Set.of(), MARGIN, 3));
        assertEquals(List.of(), SkewerLine.pick(segment, List.of(mob("off", 1, zombie(6.0D, 0.6D))), Set.of(),
                MARGIN, 3));
    }

    @Test
    void aMobTheAttackAlreadyStruckIsNeverStruckAgain() {
        // The struck mob's own box touches the line's start: by id it is out, however the boxes sit.
        final Segment segment = line(zombie(4.6D));
        final List<String> picked = SkewerLine.pick(segment, List.of(mob("struck", 7, zombie(4.6D)),
                mob("behind", 8, zombie(6.0D))), Set.of(7), MARGIN, 3);
        assertEquals(List.of("behind"), picked);
    }

    @Test
    void anIneligibleMobIsSkippedAndDoesNotUseUpAPlace() {
        // A villager first in line: passed over, and the three zombies behind it are all taken.
        final Segment segment = line(zombie(4.0D)); // 4.3 → 7.3
        final List<Candidate<String>> near = new ArrayList<>();
        near.add(new Candidate<>("villager", 1, zombie(5.0D), false));
        near.add(mob("a", 2, zombie(5.7D)));
        near.add(mob("b", 3, zombie(6.4D)));
        near.add(mob("c", 4, zombie(7.1D)));
        assertEquals(List.of("a", "b", "c"), SkewerLine.pick(segment, near, Set.of(), MARGIN, 3));
    }

    @Test
    void theNearestAreTakenFirstUpToTheCap() {
        final Segment segment = line(zombie(4.0D)); // 4.3 → 7.3
        // Handed over far-first, so only a sort can put them right.
        final List<Candidate<String>> near = List.of(mob("d", 4, zombie(7.1D)), mob("c", 3, zombie(6.4D)),
                mob("b", 2, zombie(5.7D)), mob("a", 1, zombie(5.0D)));
        assertEquals(List.of("a", "b", "c"), SkewerLine.pick(segment, near, Set.of(), MARGIN, 3));
        assertEquals(List.of("a"), SkewerLine.pick(segment, near, Set.of(), MARGIN, 1));
        assertEquals(List.of("a", "b", "c", "d"), SkewerLine.pick(segment, near, Set.of(), MARGIN, 10));
    }

    @Test
    void theLineFollowsALookThatIsNotAlongAnAxis() {
        // Looking down 30 degrees along +x: the line starts at the struck box's far corner ALONG THAT LOOK (its bottom
        // far edge, not its far face's middle) and drops, so a low mob on the floor where the line reaches it is taken.
        final double pitch = Math.toRadians(30.0D);
        final Vec down = new Vec(Math.cos(pitch), -Math.sin(pitch), 0.0D);
        final Box struck = zombie(2.1D);
        final Segment segment = SkewerLine.segment(EYE, down, List.of(struck), RANGE);
        assertNotNull(segment);
        // The struck box's farthest corner along a downward look is its bottom far edge (2.4, 0).
        final double far = 2.4D * Math.cos(pitch) + (0.0D - 1.62D) * -Math.sin(pitch);
        assertEquals(far * Math.cos(pitch), segment.from().x(), 1.0E-9D);
        assertEquals(1.62D - far * Math.sin(pitch), segment.from().y(), 1.0E-9D);
        // Half a block on, the line is 0.07 under the floor: inside the low box grown by the margin.
        final double floorX = segment.from().x() + 0.5D * Math.cos(pitch);
        assertEquals(List.of("floor"), SkewerLine.pick(segment, List.of(mob("floor", 1,
                new Box(floorX - 0.3D, 0.0D, -0.3D, floorX + 0.3D, 0.3D, 0.3D))), Set.of(), MARGIN, 3));
    }
}
