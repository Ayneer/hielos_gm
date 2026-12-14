package fixture;

/**
 * NFR-TST-001 fixture: one line and six branches.
 */
public final class Flags {

    private Flags() {
    }

    public static boolean all(boolean first, boolean second, boolean third) {
        return first && second && third;
    }
}
