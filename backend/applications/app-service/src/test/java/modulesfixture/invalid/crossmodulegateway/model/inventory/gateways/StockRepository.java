package modulesfixture.invalid.crossmodulegateway.model.inventory.gateways;

import modulesfixture.invalid.crossmodulegateway.model.inventory.Stock;

/**
 * Gateway of the module inventory.
 */
public interface StockRepository {

    Stock find(String productId);
}
