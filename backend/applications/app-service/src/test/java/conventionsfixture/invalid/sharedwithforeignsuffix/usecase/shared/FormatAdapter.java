package conventionsfixture.invalid.sharedwithforeignsuffix.usecase.shared;

/**
 * A shared helper of the use cases that takes the suffix of the driven adapters.
 */
public final class FormatAdapter {

    private FormatAdapter() {
    }

    public static String trimmed(String text) {
        return text.strip();
    }
}
