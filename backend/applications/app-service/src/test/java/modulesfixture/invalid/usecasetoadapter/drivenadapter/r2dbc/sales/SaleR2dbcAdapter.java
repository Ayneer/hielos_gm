package modulesfixture.invalid.usecasetoadapter.drivenadapter.r2dbc.sales;

import modulesfixture.invalid.usecasetoadapter.model.sales.entity.Sale;
import modulesfixture.invalid.usecasetoadapter.model.sales.gateways.repository.SaleRepository;

/**
 * Adapter of the module sales.
 */
public class SaleR2dbcAdapter implements SaleRepository {

    @Override
    public Sale save(Sale sale) {
        return sale;
    }
}
