package modulesfixture.invalid.adaptertousecase.model.sales.gateways.repository;

import modulesfixture.invalid.adaptertousecase.model.sales.entity.Sale;

/**
 * Gateway of the module sales.
 */
public interface SaleRepository {

    Sale save(Sale sale);
}
