package modulesfixture.invalid.entrypointtoadapter.entrypoint.api.sales;

import modulesfixture.invalid.entrypointtoadapter.drivenadapter.r2dbc.sales.SaleR2dbcAdapter;
import modulesfixture.invalid.entrypointtoadapter.model.sales.entity.Sale;

/**
 * A handler that uses the adapter.
 */
public class SalesHandler {

    private final SaleR2dbcAdapter salesAdapter;

    public SalesHandler(SaleR2dbcAdapter salesAdapter) {
        this.salesAdapter = salesAdapter;
    }

    Sale register(String id) {
        return salesAdapter.save(new Sale(id));
    }
}
