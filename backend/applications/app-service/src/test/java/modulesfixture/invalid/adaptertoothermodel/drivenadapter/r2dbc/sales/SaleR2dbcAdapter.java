package modulesfixture.invalid.adaptertoothermodel.drivenadapter.r2dbc.sales;

import modulesfixture.invalid.adaptertoothermodel.model.inventory.Stock;
import modulesfixture.invalid.adaptertoothermodel.model.sales.Sale;
import modulesfixture.invalid.adaptertoothermodel.model.sales.gateways.SaleRepository;

/**
 * An adapter that reads the model of another module, whose tables it does not own.
 */
public class SaleR2dbcAdapter implements SaleRepository {

    @Override
    public Sale save(Sale sale) {
        return new Sale(new Stock(sale.id()).productId());
    }
}
