package modulesfixture.valid.model.inventory;

import modulesfixture.valid.model.shared.Money;

/**
 * Sample entity of the module inventory.
 */
public record Stock(String productId, int quantity, Money unitCost) {
}
