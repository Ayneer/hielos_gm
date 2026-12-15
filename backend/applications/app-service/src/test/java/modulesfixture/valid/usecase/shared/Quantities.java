package modulesfixture.valid.usecase.shared;

/**
 * Helper shared by the use cases of every module; it only uses Java.
 */
public final class Quantities {

    private Quantities() {
    }

    public static int atLeastOne(int quantity) {
        return Math.max(1, quantity);
    }
}
