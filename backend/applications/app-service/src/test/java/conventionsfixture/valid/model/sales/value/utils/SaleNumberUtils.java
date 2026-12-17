package conventionsfixture.valid.model.sales.value.utils;

/**
 * Sample helper of the values: a final class, named with Utils, with only static methods.
 */
public final class SaleNumberUtils {

    private SaleNumberUtils() {
    }

    public static boolean isSaleNumber(String text) {
        return text != null && text.startsWith("OP-");
    }
}
