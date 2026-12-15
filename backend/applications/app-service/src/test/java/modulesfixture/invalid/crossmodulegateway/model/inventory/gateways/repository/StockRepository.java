package modulesfixture.invalid.crossmodulegateway.model.inventory.gateways.repository;

import modulesfixture.invalid.crossmodulegateway.model.inventory.entity.Stock;

/**
 * Gateway of the module inventory.
 */
public interface StockRepository {

    Stock find(String productId);
}
