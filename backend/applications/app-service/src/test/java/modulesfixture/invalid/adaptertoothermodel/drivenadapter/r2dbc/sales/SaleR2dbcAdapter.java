package modulesfixture.invalid.adaptertoothermodel.drivenadapter.r2dbc.sales;

import modulesfixture.invalid.adaptertoothermodel.model.inventory.entity.Stock;
import modulesfixture.invalid.adaptertoothermodel.model.sales.entity.Sale;
import modulesfixture.invalid.adaptertoothermodel.model.sales.gateways.repository.SaleRepository;

/**
 * An adapter that reads the model of another module, whose tables it does not own.
 */
public class SaleR2dbcAdapter implements SaleRepository {

    @Override
    public Sale save(Sale sale) {
        return new Sale(new Stock(sale.id()).productId());
    }
}
