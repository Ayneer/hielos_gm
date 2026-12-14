package modulesfixture.invalid.adaptertousecase.model.sales.gateways;

import modulesfixture.invalid.adaptertousecase.model.sales.Sale;

/**
 * Gateway of the module sales.
 */
public interface SaleRepository {

    Sale save(Sale sale);
}
