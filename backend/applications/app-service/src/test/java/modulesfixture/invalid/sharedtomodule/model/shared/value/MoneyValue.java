package modulesfixture.invalid.sharedtomodule.model.shared.value;

import modulesfixture.invalid.sharedtomodule.model.sales.entity.Sale;

/**
 * The module shared depends on a business module.
 */
public record MoneyValue(Sale sale) {
}
