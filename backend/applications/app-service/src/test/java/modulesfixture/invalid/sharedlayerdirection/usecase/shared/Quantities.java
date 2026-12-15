package modulesfixture.invalid.sharedlayerdirection.usecase.shared;

/**
 * Helper shared by the use cases.
 */
public final class Quantities {

    private Quantities() {
    }

    public static long atLeastOne(long quantity) {
        return Math.max(1, quantity);
    }
}
