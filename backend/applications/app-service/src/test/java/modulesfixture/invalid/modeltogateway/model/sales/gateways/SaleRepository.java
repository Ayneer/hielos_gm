package modulesfixture.invalid.modeltogateway.model.sales.gateways;

import modulesfixture.invalid.modeltogateway.model.sales.Sale;

/**
 * Gateway of the module sales.
 */
public interface SaleRepository {

    Sale save(Sale sale);
}
