package conventionsfixture.invalid.utilswithoutsuffix.model.sales.value.utils;

/**
 * Invalid sample: a helper of the values without the suffix Utils.
 */
public final class SaleNumbers {

    private SaleNumbers() {
    }

    public static boolean isSaleNumber(String text) {
        return text != null && text.startsWith("OP-");
    }
}
