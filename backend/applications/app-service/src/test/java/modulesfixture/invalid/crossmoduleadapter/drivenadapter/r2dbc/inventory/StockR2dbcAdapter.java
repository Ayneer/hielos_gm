package modulesfixture.invalid.crossmoduleadapter.drivenadapter.r2dbc.inventory;

import modulesfixture.invalid.crossmoduleadapter.model.inventory.Stock;
import modulesfixture.invalid.crossmoduleadapter.model.inventory.gateways.StockRepository;

/**
 * Adapter of the module inventory.
 */
public class StockR2dbcAdapter implements StockRepository {

    @Override
    public Stock find(String productId) {
        return new Stock(productId);
    }
}
