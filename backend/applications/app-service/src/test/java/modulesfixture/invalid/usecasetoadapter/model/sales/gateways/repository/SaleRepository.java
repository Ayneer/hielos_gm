package modulesfixture.invalid.usecasetoadapter.model.sales.gateways.repository;

import modulesfixture.invalid.usecasetoadapter.model.sales.entity.Sale;

/**
 * Gateway of the module sales.
 */
public interface SaleRepository {

    Sale save(Sale sale);
}
