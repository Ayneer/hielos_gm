package conventionsfixture.valid.usecase.shared;

/**
 * Helper shared by the use cases of every module: it needs no suffix of the layer.
 */
public final class TextFormat {

    private TextFormat() {
    }

    public static String trimmed(String text) {
        return text.strip();
    }
}
