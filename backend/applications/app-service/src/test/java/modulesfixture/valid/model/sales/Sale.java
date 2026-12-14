package modulesfixture.valid.model.sales;

import modulesfixture.valid.model.shared.Money;

/**
 * Sample entity of the module sales.
 */
public record Sale(String id, Money total) {
}
