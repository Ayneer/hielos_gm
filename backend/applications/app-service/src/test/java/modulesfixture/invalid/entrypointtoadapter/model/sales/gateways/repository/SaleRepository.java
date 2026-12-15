package modulesfixture.invalid.entrypointtoadapter.model.sales.gateways.repository;

import modulesfixture.invalid.entrypointtoadapter.model.sales.entity.Sale;

/**
 * Gateway of the module sales.
 */
public interface SaleRepository {

    Sale save(Sale sale);
}
