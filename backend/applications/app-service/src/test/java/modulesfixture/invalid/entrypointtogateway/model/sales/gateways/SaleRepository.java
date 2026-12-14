package modulesfixture.invalid.entrypointtogateway.model.sales.gateways;

import modulesfixture.invalid.entrypointtogateway.model.sales.Sale;

/**
 * Gateway of the module sales.
 */
public interface SaleRepository {

    Sale save(Sale sale);
}
