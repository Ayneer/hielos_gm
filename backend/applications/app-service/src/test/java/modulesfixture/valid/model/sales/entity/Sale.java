package modulesfixture.valid.model.sales.entity;

import modulesfixture.valid.model.shared.value.MoneyValue;

/**
 * Sample entity of the module sales.
 */
public record Sale(String id, MoneyValue total) {
}
