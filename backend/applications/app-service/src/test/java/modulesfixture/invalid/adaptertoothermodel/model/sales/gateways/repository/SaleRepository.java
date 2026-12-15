package modulesfixture.invalid.adaptertoothermodel.model.sales.gateways.repository;

import modulesfixture.invalid.adaptertoothermodel.model.sales.entity.Sale;

/**
 * Gateway of the module sales.
 */
public interface SaleRepository {

    Sale save(Sale sale);
}
