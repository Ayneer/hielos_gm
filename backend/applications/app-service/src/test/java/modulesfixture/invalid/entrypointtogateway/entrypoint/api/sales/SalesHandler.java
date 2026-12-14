package modulesfixture.invalid.entrypointtogateway.entrypoint.api.sales;

import modulesfixture.invalid.entrypointtogateway.model.sales.Sale;
import modulesfixture.invalid.entrypointtogateway.model.sales.gateways.SaleRepository;

/**
 * A handler that skips the use case and uses the gateway.
 */
public class SalesHandler {

    private final SaleRepository sales;

    public SalesHandler(SaleRepository sales) {
        this.sales = sales;
    }

    Sale register(String id) {
        return sales.save(new Sale(id));
    }
}
