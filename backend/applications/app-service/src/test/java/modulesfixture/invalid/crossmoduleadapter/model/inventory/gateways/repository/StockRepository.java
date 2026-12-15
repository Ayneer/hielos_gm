package modulesfixture.invalid.crossmoduleadapter.model.inventory.gateways.repository;

import modulesfixture.invalid.crossmoduleadapter.model.inventory.entity.Stock;

/**
 * Gateway of the module inventory.
 */
public interface StockRepository {

    Stock find(String productId);
}
