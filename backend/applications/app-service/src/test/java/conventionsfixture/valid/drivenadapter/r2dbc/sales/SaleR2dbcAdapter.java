package conventionsfixture.valid.drivenadapter.r2dbc.sales;

import conventionsfixture.valid.model.sales.Sale;
import conventionsfixture.valid.model.sales.gateways.SaleRepository;

/**
 * Sample persistence adapter.
 */
public class SaleR2dbcAdapter implements SaleRepository {

    @Override
    public Sale save(Sale sale) {
        return new SaleRow(sale.id()).toSale();
    }
}
