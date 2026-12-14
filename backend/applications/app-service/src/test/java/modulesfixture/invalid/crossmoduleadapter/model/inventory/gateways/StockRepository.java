package modulesfixture.invalid.crossmoduleadapter.model.inventory.gateways;

import modulesfixture.invalid.crossmoduleadapter.model.inventory.Stock;

/**
 * Gateway of the module inventory.
 */
public interface StockRepository {

    Stock find(String productId);
}
