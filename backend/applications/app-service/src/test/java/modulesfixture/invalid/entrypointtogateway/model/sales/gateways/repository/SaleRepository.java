package modulesfixture.invalid.entrypointtogateway.model.sales.gateways.repository;

import modulesfixture.invalid.entrypointtogateway.model.sales.entity.Sale;

/**
 * Gateway of the module sales.
 */
public interface SaleRepository {

    Sale save(Sale sale);
}
