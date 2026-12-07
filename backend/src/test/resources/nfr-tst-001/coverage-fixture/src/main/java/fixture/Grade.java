package fixture;

/**
 * NFR-TST-001 fixture: nine lines and eight branches.
 */
public final class Grade {

    private Grade() {
    }

    public static String of(int score) {
        if (score >= 90) {
            return "A";
        }
        if (score >= 80) {
            return "B";
        }
        if (score >= 70) {
            return "C";
        }
        if (score >= 60) {
            return "D";
        }
        return "F";
    }
}
