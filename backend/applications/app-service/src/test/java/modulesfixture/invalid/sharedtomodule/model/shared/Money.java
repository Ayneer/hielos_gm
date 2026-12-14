package modulesfixture.invalid.sharedtomodule.model.shared;

import modulesfixture.invalid.sharedtomodule.model.sales.Sale;

/**
 * The module shared depends on a business module.
 */
public record Money(Sale sale) {
}
