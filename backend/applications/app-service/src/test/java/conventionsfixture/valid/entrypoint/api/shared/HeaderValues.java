package conventionsfixture.valid.entrypoint.api.shared;

/**
 * Helper shared by the handlers of every module: it needs no suffix of the layer.
 */
public final class HeaderValues {

    private HeaderValues() {
    }

    public static String firstOrEmpty(String value) {
        return value == null ? "" : value;
    }
}
