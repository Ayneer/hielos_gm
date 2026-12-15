package modulesfixture.invalid.usecasesharedtomodule.usecase.shared;

import modulesfixture.invalid.usecasesharedtomodule.model.sales.entity.Sale;

/**
 * The shared package of the use cases depends on a business module.
 */
public final class SaleTotals {

    private SaleTotals() {
    }

    public static String id(Sale sale) {
        return sale.id();
    }
}
