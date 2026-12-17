package conventionsfixture.invalid.utilswithinstancemethod.model.sales.value.utils;

/**
 * Invalid sample: a helper of the values with a public constructor and an instance method.
 */
public final class SaleNumberUtils {

    public boolean isSaleNumber(String text) {
        return text != null && text.startsWith("OP-");
    }
}
