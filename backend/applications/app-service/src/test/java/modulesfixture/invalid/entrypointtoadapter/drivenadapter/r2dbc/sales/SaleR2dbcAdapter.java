package modulesfixture.invalid.entrypointtoadapter.drivenadapter.r2dbc.sales;

import modulesfixture.invalid.entrypointtoadapter.model.sales.Sale;
import modulesfixture.invalid.entrypointtoadapter.model.sales.gateways.SaleRepository;

/**
 * Adapter of the module sales.
 */
public class SaleR2dbcAdapter implements SaleRepository {

    @Override
    public Sale save(Sale sale) {
        return sale;
    }
}
