package modulesfixture.valid.model.inventory.entity;

import modulesfixture.valid.model.shared.value.MoneyValue;

/**
 * Sample entity of the module inventory.
 */
public record Stock(String productId, int quantity, MoneyValue unitCost) {
}
