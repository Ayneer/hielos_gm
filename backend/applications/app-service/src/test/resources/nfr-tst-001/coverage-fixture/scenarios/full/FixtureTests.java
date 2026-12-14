package fixture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * NFR-TST-001 fixture scenario: every line and branch is covered (100 %).
 */
class FixtureTests {

    @Test
    void coversEveryGrade() {
        assertEquals("A", Grade.of(95));
        assertEquals("B", Grade.of(85));
        assertEquals("C", Grade.of(75));
        assertEquals("D", Grade.of(65));
        assertEquals("F", Grade.of(50));
    }

    @Test
    void coversFlags() {
        assertTrue(Flags.all(true, true, true));
        assertFalse(Flags.all(false, true, true));
        assertFalse(Flags.all(true, false, true));
        assertFalse(Flags.all(true, true, false));
    }

    @Test
    void coversLabels() {
        assertEquals("first", Labels.first());
        assertEquals("second", Labels.second());
        assertEquals("third", Labels.third());
        assertEquals("fourth", Labels.fourth());
        assertEquals("fifth", Labels.fifth());
    }
}
