package conventionsfixture.invalid.utilsnotfinal.model.sales.value.utils;

/**
 * Invalid sample: a helper of the values that is not final.
 */
public class SaleNumberUtils {

    private SaleNumberUtils() {
    }

    public static boolean isSaleNumber(String text) {
        return text != null && text.startsWith("OP-");
    }
}
