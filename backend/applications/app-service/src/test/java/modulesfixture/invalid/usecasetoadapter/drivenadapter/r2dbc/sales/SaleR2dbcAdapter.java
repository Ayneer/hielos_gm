package modulesfixture.invalid.usecasetoadapter.drivenadapter.r2dbc.sales;

import modulesfixture.invalid.usecasetoadapter.model.sales.Sale;
import modulesfixture.invalid.usecasetoadapter.model.sales.gateways.SaleRepository;

/**
 * Adapter of the module sales.
 */
public class SaleR2dbcAdapter implements SaleRepository {

    @Override
    public Sale save(Sale sale) {
        return sale;
    }
}
