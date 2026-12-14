package modulesfixture.invalid.usecasetoadapter.model.sales.gateways;

import modulesfixture.invalid.usecasetoadapter.model.sales.Sale;

/**
 * Gateway of the module sales.
 */
public interface SaleRepository {

    Sale save(Sale sale);
}
