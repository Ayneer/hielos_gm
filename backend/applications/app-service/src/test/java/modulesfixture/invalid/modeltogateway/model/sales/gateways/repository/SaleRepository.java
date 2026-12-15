package modulesfixture.invalid.modeltogateway.model.sales.gateways.repository;

import modulesfixture.invalid.modeltogateway.model.sales.entity.Sale;

/**
 * Gateway of the module sales.
 */
public interface SaleRepository {

    Sale save(Sale sale);
}
