package conventionsfixture.valid.model.sales.gateways;

import conventionsfixture.valid.model.sales.Sale;

/**
 * Sample repository gateway.
 */
public interface SaleRepository {

    Sale save(Sale sale);
}
