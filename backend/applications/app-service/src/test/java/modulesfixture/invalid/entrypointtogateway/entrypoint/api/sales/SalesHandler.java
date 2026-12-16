package modulesfixture.invalid.entrypointtogateway.entrypoint.api.sales;

import modulesfixture.invalid.entrypointtogateway.model.sales.entity.Sale;
import modulesfixture.invalid.entrypointtogateway.model.sales.gateways.repository.SaleRepository;

/**
 * A handler that skips the use case and uses the gateway.
 */
public class SalesHandler {

    private final SaleRepository salesRepository;

    public SalesHandler(SaleRepository salesRepository) {
        this.salesRepository = salesRepository;
    }

    Sale register(String id) {
        return salesRepository.save(new Sale(id));
    }
}
