package conventionsfixture.valid.sales.adapter.persistence;

import conventionsfixture.valid.sales.model.Sale;
import conventionsfixture.valid.sales.port.out.SaleRepositoryPort;

/**
 * Sample persistence adapter.
 */
public class SaleR2dbcAdapter implements SaleRepositoryPort {

    @Override
    public Sale save(Sale sale) {
        return new SaleRow(sale.id()).toSale();
    }
}
