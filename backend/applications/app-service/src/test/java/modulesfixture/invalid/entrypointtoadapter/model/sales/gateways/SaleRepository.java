package modulesfixture.invalid.entrypointtoadapter.model.sales.gateways;

import modulesfixture.invalid.entrypointtoadapter.model.sales.Sale;

/**
 * Gateway of the module sales.
 */
public interface SaleRepository {

    Sale save(Sale sale);
}
